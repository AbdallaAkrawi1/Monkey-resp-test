import { registerPlugin } from "@capacitor/core";
import type { PermissionState } from "../types";

export interface NativePing {
  ts: number;
  lat: number;
  lng: number;
  accuracyM?: number;
  speedMps?: number;
}

export type NativePermissionState = PermissionState;

export interface BackgroundLocationPlugin {
  /** Starts the foreground service that tracks location in the background. */
  start(options: { intervalMs: number; minDisplacementM: number }): Promise<{ started: boolean }>;
  /** Stops the foreground service. */
  stop(): Promise<{ stopped: boolean }>;
  getStatus(): Promise<{ running: boolean }>;
  checkPermissions(): Promise<{ foreground: NativePermissionState; background: NativePermissionState }>;
  requestForegroundPermission(): Promise<{ foreground: NativePermissionState }>;
  requestBackgroundPermission(): Promise<{ background: NativePermissionState }>;
  /** Pulls and clears whatever pings the native service has queued since the last drain. */
  drainPings(): Promise<{ pings: NativePing[] }>;
}

/**
 * Bridge to the custom "BackgroundLocation" Capacitor plugin implemented
 * natively for Android (see android/app/src/main/java/.../backgroundlocation).
 * On web this plugin isn't registered; callers must check
 * Capacitor.isNativePlatform() before using it (see location/index.ts).
 */
export const BackgroundLocation = registerPlugin<BackgroundLocationPlugin>("BackgroundLocation");
