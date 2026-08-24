import { Capacitor } from "@capacitor/core";
import { addLocationPing, addLocationPings } from "../db";
import { BackgroundLocation, type NativePing } from "./nativePlugin";
import type { PermissionStatus, TrackingState } from "../types";

const NATIVE_INTERVAL_MS = 30_000;
const NATIVE_MIN_DISPLACEMENT_M = 25;
const NATIVE_DRAIN_INTERVAL_MS = 15_000;
const WEB_MAX_AGE_MS = 5_000;
const WEB_TIMEOUT_MS = 20_000;

type Listener = (state: TrackingState) => void;

/**
 * Single entry point for location tracking, used the same way by every
 * screen regardless of platform. Under Capacitor on Android it drives the
 * native foreground-service plugin (real background tracking, like Google
 * Maps Timeline). In a plain browser it falls back to the page-visible-only
 * Geolocation API, since browsers don't allow continuous GPS access once a
 * tab is backgrounded or closed.
 */
class LocationTracker {
  private readonly native = Capacitor.isNativePlatform();
  private state: TrackingState = "stopped";
  private readonly listeners = new Set<Listener>();
  private webWatchId: number | null = null;
  private drainTimer: number | null = null;

  get isNativePlatform(): boolean {
    return this.native;
  }

  getState(): TrackingState {
    return this.state;
  }

  /** Calls `listener` immediately with the current state, then on every change. Returns an unsubscribe function. */
  subscribe(listener: Listener): () => void {
    this.listeners.add(listener);
    listener(this.state);
    return () => this.listeners.delete(listener);
  }

  private setState(next: TrackingState): void {
    this.state = next;
    for (const listener of this.listeners) listener(next);
  }

  isSupported(): boolean {
    return this.native || "geolocation" in navigator;
  }

  async getPermissionStatus(): Promise<PermissionStatus> {
    if (this.native) {
      const res = await BackgroundLocation.checkPermissions();
      return { foreground: res.foreground, background: res.background };
    }
    if ("permissions" in navigator) {
      try {
        const status = await navigator.permissions.query({ name: "geolocation" as PermissionName });
        return { foreground: status.state as PermissionStatus["foreground"], background: "not-applicable" };
      } catch {
        // Some browsers (notably older Safari) don't support querying "geolocation".
      }
    }
    return { foreground: "unknown", background: "not-applicable" };
  }

  async requestPermissions(): Promise<PermissionStatus> {
    if (!this.native) {
      // The web Geolocation API has no standalone "request" call — asking
      // for a position is what triggers the browser's permission prompt.
      return new Promise((resolve) => {
        navigator.geolocation.getCurrentPosition(
          () => resolve({ foreground: "granted", background: "not-applicable" }),
          () => resolve({ foreground: "denied", background: "not-applicable" }),
          { timeout: WEB_TIMEOUT_MS }
        );
      });
    }
    const fg = await BackgroundLocation.requestForegroundPermission();
    if (fg.foreground !== "granted") {
      return { foreground: fg.foreground, background: "unknown" };
    }
    const bg = await BackgroundLocation.requestBackgroundPermission();
    return { foreground: fg.foreground, background: bg.background };
  }

  async start(): Promise<void> {
    if (!this.isSupported()) {
      this.setState("unsupported");
      return;
    }
    this.setState("starting");
    if (this.native) {
      try {
        const res = await BackgroundLocation.start({
          intervalMs: NATIVE_INTERVAL_MS,
          minDisplacementM: NATIVE_MIN_DISPLACEMENT_M
        });
        this.setState(res.started ? "running" : "denied");
        if (res.started) this.beginDrainLoop();
      } catch {
        this.setState("denied");
      }
      return;
    }
    this.startWebWatch();
  }

  async stop(): Promise<void> {
    if (this.native) {
      await BackgroundLocation.stop();
      this.stopDrainLoop();
    } else if (this.webWatchId !== null) {
      navigator.geolocation.clearWatch(this.webWatchId);
      this.webWatchId = null;
    }
    this.setState("stopped");
  }

  /**
   * Reconciles UI state with the native service (which may already be
   * running from a previous app session) and pulls any pings it collected
   * while the app was closed. Call on app launch/resume.
   */
  async syncNow(): Promise<number> {
    if (!this.native) return 0;
    try {
      const status = await BackgroundLocation.getStatus();
      if (status.running && this.state !== "running") {
        this.setState("running");
        this.beginDrainLoop();
        return 0;
      }
      if (!status.running && (this.state === "running" || this.state === "starting")) {
        this.setState("stopped");
        this.stopDrainLoop();
      }
    } catch {
      // Best-effort — fall back to a plain drain below.
    }
    return this.drainOnce();
  }

  private startWebWatch(): void {
    this.webWatchId = navigator.geolocation.watchPosition(
      (pos) => {
        this.setState("running");
        void addLocationPing({
          timestamp: pos.timestamp,
          lat: pos.coords.latitude,
          lng: pos.coords.longitude,
          accuracyM: pos.coords.accuracy ?? undefined,
          speedMps: pos.coords.speed ?? undefined,
          source: "web"
        });
      },
      (err) => {
        if (err.code === err.PERMISSION_DENIED) this.setState("denied");
      },
      { enableHighAccuracy: true, maximumAge: WEB_MAX_AGE_MS, timeout: WEB_TIMEOUT_MS }
    );
  }

  private beginDrainLoop(): void {
    this.stopDrainLoop();
    void this.drainOnce();
    this.drainTimer = window.setInterval(() => void this.drainOnce(), NATIVE_DRAIN_INTERVAL_MS);
  }

  private stopDrainLoop(): void {
    if (this.drainTimer !== null) {
      window.clearInterval(this.drainTimer);
      this.drainTimer = null;
    }
  }

  private async drainOnce(): Promise<number> {
    const { pings } = await BackgroundLocation.drainPings();
    if (pings.length === 0) return 0;
    await addLocationPings(
      pings.map((p: NativePing) => ({
        timestamp: p.ts,
        lat: p.lat,
        lng: p.lng,
        accuracyM: p.accuracyM,
        speedMps: p.speedMps,
        source: "native" as const
      }))
    );
    return pings.length;
  }
}

export const locationTracker = new LocationTracker();
