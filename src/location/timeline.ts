import type { LocationPing, TimelineSegment } from "../types";

/** Pings within this radius of a cluster's first point count as "still in the same place". */
const STOP_RADIUS_M = 150;
/** A cluster shorter than this is just a red light or GPS jitter, not a stop. */
const STOP_MIN_DURATION_MS = 5 * 60 * 1000;
/** Ignore near-zero movement between stops instead of showing a 0.01 km "trip". */
const MIN_TRIP_DISTANCE_M = 50;

interface Range {
  from: number;
  to: number;
}

function haversineM(a: { lat: number; lng: number }, b: { lat: number; lng: number }): number {
  const R = 6_371_000;
  const toRad = (d: number) => (d * Math.PI) / 180;
  const dLat = toRad(b.lat - a.lat);
  const dLng = toRad(b.lng - a.lng);
  const lat1 = toRad(a.lat);
  const lat2 = toRad(b.lat);
  const h = Math.sin(dLat / 2) ** 2 + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLng / 2) ** 2;
  return 2 * R * Math.asin(Math.min(1, Math.sqrt(h)));
}

function centroidOf(pings: LocationPing[], from: number, to: number): { lat: number; lng: number } {
  let lat = 0;
  let lng = 0;
  const n = to - from + 1;
  for (let i = from; i <= to; i++) {
    lat += pings[i].lat;
    lng += pings[i].lng;
  }
  return { lat: lat / n, lng: lng / n };
}

/**
 * Finds index ranges where consecutive pings stay within STOP_RADIUS_M of
 * the range's first point for at least STOP_MIN_DURATION_MS. Distance is
 * measured from the first point (not a running centroid) so a cluster can't
 * slowly drift as points are added.
 */
function findStopRanges(pings: LocationPing[]): Range[] {
  const ranges: Range[] = [];
  let start = 0;
  for (let i = 1; i <= pings.length; i++) {
    if (i < pings.length && haversineM(pings[start], pings[i]) <= STOP_RADIUS_M) {
      continue;
    }
    const end = i - 1;
    if (end > start) {
      const duration = pings[end].timestamp - pings[start].timestamp;
      if (duration >= STOP_MIN_DURATION_MS) {
        ranges.push({ from: start, to: end });
      }
    }
    start = i;
  }
  return ranges;
}

function addTripIfMeaningful(segments: TimelineSegment[], pings: LocationPing[], from: number, to: number): void {
  if (to <= from) return;
  const slice = pings.slice(from, to + 1);
  let distanceM = 0;
  for (let i = 1; i < slice.length; i++) distanceM += haversineM(slice[i - 1], slice[i]);
  if (distanceM < MIN_TRIP_DISTANCE_M) return;
  segments.push({
    kind: "trip",
    startTs: slice[0].timestamp,
    endTs: slice[slice.length - 1].timestamp,
    distanceM,
    points: slice.map((p) => ({ lat: p.lat, lng: p.lng, ts: p.timestamp }))
  });
}

/**
 * Groups a chronological list of pings into Stops (dwelling in one place)
 * and Trips (movement between stops) — a simplified version of what Google
 * Maps Timeline calls "visits" and "drives".
 */
export function buildTimeline(pingsAsc: LocationPing[]): TimelineSegment[] {
  if (pingsAsc.length === 0) return [];

  const stopRanges = findStopRanges(pingsAsc);
  const segments: TimelineSegment[] = [];

  let cursor = 0;
  for (const range of stopRanges) {
    addTripIfMeaningful(segments, pingsAsc, cursor, range.from);
    const centroid = centroidOf(pingsAsc, range.from, range.to);
    segments.push({
      kind: "stop",
      startTs: pingsAsc[range.from].timestamp,
      endTs: pingsAsc[range.to].timestamp,
      lat: centroid.lat,
      lng: centroid.lng
    });
    cursor = range.to;
  }
  addTripIfMeaningful(segments, pingsAsc, cursor, pingsAsc.length - 1);

  return segments;
}

/** Groups pings by calendar day in the viewer's local timezone, newest day first. */
export function groupPingsByLocalDay(pingsAsc: LocationPing[]): Array<{ dayKey: string; pings: LocationPing[] }> {
  const byDay = new Map<string, LocationPing[]>();
  for (const p of pingsAsc) {
    const d = new Date(p.timestamp);
    const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
    const list = byDay.get(key);
    if (list) list.push(p);
    else byDay.set(key, [p]);
  }
  return [...byDay.entries()].sort((a, b) => b[0].localeCompare(a[0])).map(([dayKey, pings]) => ({ dayKey, pings }));
}
