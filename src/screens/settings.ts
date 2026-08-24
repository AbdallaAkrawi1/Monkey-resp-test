import { pingCount } from "../db";
import { locationTracker } from "../location";
import type { PermissionStatus, TrackingState } from "../types";

let stateEl: HTMLElement | null = null;
let toggleBtn: HTMLButtonElement | null = null;
let subscribed = false;

function formatState(state: TrackingState): string {
  switch (state) {
    case "running":
      return "Tracking";
    case "starting":
      return "Starting…";
    case "stopped":
      return "Stopped";
    case "denied":
      return "Permission denied";
    case "unsupported":
      return "Not supported on this device";
  }
}

function formatPermission(p: PermissionStatus["foreground"] | PermissionStatus["background"]): string {
  switch (p) {
    case "granted":
      return "Granted";
    case "denied":
      return "Denied";
    case "prompt":
      return "Not asked yet";
    case "not-applicable":
      return "Not applicable";
    default:
      return "Unknown";
  }
}

function applyState(state: TrackingState): void {
  if (!stateEl || !toggleBtn) return;
  stateEl.textContent = formatState(state);
  stateEl.className = `state-${state}`;
  toggleBtn.textContent = state === "running" || state === "starting" ? "Stop tracking" : "Start tracking";
  toggleBtn.disabled = state === "starting";
}

export async function renderSettings(container: HTMLElement): Promise<void> {
  const isNative = locationTracker.isNativePlatform;
  const permissions = await locationTracker.getPermissionStatus();
  const count = await pingCount();

  container.innerHTML = `
    <div class="card">
      <h2>Background location</h2>
      <p class="muted">${
        isNative
          ? "Running as an installed Android app, Fuel Tracker can keep recording your location even while the app is closed &mdash; the same way Google Maps builds its Timeline."
          : "Running in a browser tab, tracking only works while this page stays open. Install the Android app for always-on background tracking."
      }</p>
      <div class="row">
        <span>Status</span>
        <strong id="tracking-state"></strong>
      </div>
      <div class="row">
        <span>Foreground permission</span>
        <strong>${formatPermission(permissions.foreground)}</strong>
      </div>
      <div class="row">
        <span>Background permission</span>
        <strong>${formatPermission(permissions.background)}</strong>
      </div>
      <button id="toggle-tracking" class="button" type="button"></button>
      <p id="tracking-error" class="error"></p>
    </div>
    <div class="card">
      <h2>Data</h2>
      <div class="row">
        <span>Location points stored</span>
        <strong>${count}</strong>
      </div>
      <p class="muted">Everything is stored only on this device &mdash; there's no server, so nothing leaves your phone.</p>
    </div>
  `;

  stateEl = container.querySelector<HTMLElement>("#tracking-state");
  toggleBtn = container.querySelector<HTMLButtonElement>("#toggle-tracking");
  const errorEl = container.querySelector<HTMLElement>("#tracking-error")!;

  applyState(locationTracker.getState());
  if (!subscribed) {
    subscribed = true;
    locationTracker.subscribe(applyState);
  }

  toggleBtn?.addEventListener("click", async () => {
    errorEl.textContent = "";
    const current = locationTracker.getState();
    if (current === "running" || current === "starting") {
      await locationTracker.stop();
      return;
    }

    const granted = await locationTracker.requestPermissions();
    if (granted.foreground !== "granted") {
      errorEl.textContent =
        "Location permission was denied. Enable it in your browser or Android app settings to start tracking.";
      return;
    }
    if (isNative && granted.background !== "granted") {
      errorEl.textContent = "Background permission wasn't granted, so tracking will stop once the app is closed or backgrounded.";
    }
    await locationTracker.start();
  });
}
