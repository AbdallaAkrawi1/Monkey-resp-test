import L from "leaflet";
import "leaflet/dist/leaflet.css";
import { listAllPings } from "../db";
import { formatCoord, formatDayLabel, formatDistanceKm, formatDuration, formatTime } from "../format";
import { buildTimeline, groupPingsByLocalDay } from "../location/timeline";
import type { LocationPing, TimelineSegment } from "../types";

let map: L.Map | undefined;

export async function renderTimeline(container: HTMLElement): Promise<void> {
  const pings = await listAllPings();

  if (pings.length === 0) {
    container.innerHTML = `
      <div class="empty-state">
        <p>No location history yet.</p>
        <p class="muted">Turn on background tracking in Settings and Fuel Tracker will start building your timeline, the same way Google Maps does.</p>
        <a href="#/settings" class="button">Go to Settings</a>
      </div>
    `;
    return;
  }

  const dayGroups = groupPingsByLocalDay(pings);
  let dayIndex = 0;
  const mapLayers: L.Layer[] = [];

  container.innerHTML = `
    <div class="day-nav">
      <button id="prev-day" aria-label="Previous day">&lsaquo;</button>
      <span id="day-label" class="day-label"></span>
      <button id="next-day" aria-label="Next day">&rsaquo;</button>
    </div>
    <div id="map" class="map"></div>
    <ul id="segment-list" class="segment-list"></ul>
  `;

  const dayLabel = container.querySelector<HTMLSpanElement>("#day-label")!;
  const prevBtn = container.querySelector<HTMLButtonElement>("#prev-day")!;
  const nextBtn = container.querySelector<HTMLButtonElement>("#next-day")!;
  const mapEl = container.querySelector<HTMLDivElement>("#map")!;
  const listEl = container.querySelector<HTMLUListElement>("#segment-list")!;

  if (map) {
    map.remove();
    map = undefined;
  }
  map = L.map(mapEl, { zoomControl: true });
  L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
    attribution: "&copy; OpenStreetMap contributors",
    maxZoom: 19
  }).addTo(map);

  function drawSegments(segments: TimelineSegment[], dayPings: LocationPing[]): void {
    if (!map) return;
    for (const layer of mapLayers) map.removeLayer(layer);
    mapLayers.length = 0;

    for (const seg of segments) {
      if (seg.kind === "stop") {
        const marker = L.circleMarker([seg.lat, seg.lng], {
          radius: 9,
          color: "#38bdf8",
          fillColor: "#38bdf8",
          fillOpacity: 0.9,
          weight: 2
        }).bindPopup(`Stop &middot; ${formatDuration(seg.endTs - seg.startTs)}`);
        marker.addTo(map);
        mapLayers.push(marker);
      } else {
        const line = L.polyline(
          seg.points.map((p) => [p.lat, p.lng]),
          { color: "#f97316", weight: 4, opacity: 0.85 }
        ).bindPopup(`Trip &middot; ${formatDistanceKm(seg.distanceM)}`);
        line.addTo(map);
        mapLayers.push(line);
      }
    }

    const bounds = L.latLngBounds(dayPings.map((p) => [p.lat, p.lng] as [number, number]));
    if (bounds.isValid()) map.fitBounds(bounds.pad(0.2));
  }

  function renderDay(): void {
    const group = dayGroups[dayIndex];
    dayLabel.textContent = formatDayLabel(group.dayKey);
    prevBtn.disabled = dayIndex >= dayGroups.length - 1;
    nextBtn.disabled = dayIndex <= 0;

    const segments = buildTimeline(group.pings);
    drawSegments(segments, group.pings);
    listEl.innerHTML = segments.length
      ? segments.map(segmentToListItem).join("")
      : `<li class="muted">Only scattered points today &mdash; not enough to build stops or trips yet.</li>`;
  }

  prevBtn.addEventListener("click", () => {
    if (dayIndex < dayGroups.length - 1) {
      dayIndex++;
      renderDay();
    }
  });
  nextBtn.addEventListener("click", () => {
    if (dayIndex > 0) {
      dayIndex--;
      renderDay();
    }
  });

  renderDay();
  // The map is measured on creation, before layout has necessarily settled; nudge it once.
  setTimeout(() => map?.invalidateSize(), 0);
}

function segmentToListItem(seg: TimelineSegment): string {
  if (seg.kind === "stop") {
    return `
      <li class="segment">
        <span class="segment-icon">📍</span>
        <div class="segment-grow">
          <div class="segment-title">Stop &middot; ${formatDuration(seg.endTs - seg.startTs)}</div>
          <div class="segment-sub">${formatTime(seg.startTs)} – ${formatTime(seg.endTs)} &middot; ${formatCoord(seg.lat, seg.lng)}</div>
        </div>
      </li>`;
  }
  return `
    <li class="segment">
      <span class="segment-icon">🚗</span>
      <div class="segment-grow">
        <div class="segment-title">Trip &middot; ${formatDistanceKm(seg.distanceM)}</div>
        <div class="segment-sub">${formatTime(seg.startTs)} – ${formatTime(seg.endTs)}</div>
      </div>
    </li>`;
}
