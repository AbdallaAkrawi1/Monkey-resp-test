import { App as CapacitorApp } from "@capacitor/app";
import { Capacitor } from "@capacitor/core";
import { registerSW } from "virtual:pwa-register";
import "./style.css";
import { locationTracker } from "./location";
import { navigate, onRouteChange, type ScreenId } from "./router";
import { renderFuelLog } from "./screens/fuelLog";
import { renderSettings } from "./screens/settings";
import { renderTimeline } from "./screens/timeline";

const app = document.querySelector<HTMLDivElement>("#app");
if (!app) throw new Error("#app root element is missing");

app.innerHTML = `
  <div class="shell">
    <header class="topbar">
      <span class="brand">⛽ Fuel Tracker</span>
    </header>
    <main id="screen" class="screen"></main>
    <nav class="tabbar">
      <button data-tab="timeline" type="button">Timeline</button>
      <button data-tab="fuel" type="button">Fuel Log</button>
      <button data-tab="settings" type="button">Settings</button>
    </nav>
  </div>
`;

const screenEl = app.querySelector<HTMLElement>("#screen")!;
const tabButtons = [...app.querySelectorAll<HTMLButtonElement>(".tabbar button")];

for (const btn of tabButtons) {
  btn.addEventListener("click", () => navigate(btn.dataset.tab as ScreenId));
}

const renderers: Record<ScreenId, (el: HTMLElement) => void | Promise<void>> = {
  timeline: renderTimeline,
  fuel: renderFuelLog,
  settings: renderSettings
};

onRouteChange((screen) => {
  for (const btn of tabButtons) btn.classList.toggle("active", btn.dataset.tab === screen);
  void renderers[screen](screenEl);
});

// Pull in whatever the native background service collected while the app was closed or backgrounded.
void locationTracker.syncNow();

if (Capacitor.isNativePlatform()) {
  void CapacitorApp.addListener("resume", () => {
    void locationTracker.syncNow();
  });
} else if ("serviceWorker" in navigator) {
  registerSW({ immediate: true });
}
