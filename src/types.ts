export interface FuelEntry {
  id: string;
  /** Epoch millis */
  timestamp: number;
  liters: number;
  totalCost: number;
  odometerKm?: number;
  notes?: string;
  lat?: number;
  lng?: number;
}

export interface LocationPing {
  id: string;
  /** Epoch millis */
  timestamp: number;
  lat: number;
  lng: number;
  accuracyM?: number;
  speedMps?: number;
  source: "web" | "native";
}

export interface Stop {
  kind: "stop";
  startTs: number;
  endTs: number;
  lat: number;
  lng: number;
}

export interface Trip {
  kind: "trip";
  startTs: number;
  endTs: number;
  distanceM: number;
  points: Array<{ lat: number; lng: number; ts: number }>;
}

export type TimelineSegment = Stop | Trip;

export type TrackingState = "stopped" | "starting" | "running" | "denied" | "unsupported";

export type PermissionState = "granted" | "denied" | "prompt" | "unknown" | "not-applicable";

export interface PermissionStatus {
  foreground: PermissionState;
  background: PermissionState;
}
