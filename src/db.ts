import { openDB, type DBSchema, type IDBPDatabase } from "idb";
import type { FuelEntry, LocationPing } from "./types";

interface FuelTrackerDB extends DBSchema {
  fuelEntries: {
    key: string;
    value: FuelEntry;
    indexes: { "by-timestamp": number };
  };
  locationPings: {
    key: string;
    value: LocationPing;
    indexes: { "by-timestamp": number };
  };
}

let dbPromise: Promise<IDBPDatabase<FuelTrackerDB>> | undefined;

function getDb(): Promise<IDBPDatabase<FuelTrackerDB>> {
  if (!dbPromise) {
    dbPromise = openDB<FuelTrackerDB>("fuel-tracker", 1, {
      upgrade(db) {
        const fuel = db.createObjectStore("fuelEntries", { keyPath: "id" });
        fuel.createIndex("by-timestamp", "timestamp");

        const pings = db.createObjectStore("locationPings", { keyPath: "id" });
        pings.createIndex("by-timestamp", "timestamp");
      }
    });
  }
  return dbPromise;
}

function newId(): string {
  return crypto.randomUUID();
}

export async function addFuelEntry(entry: Omit<FuelEntry, "id">): Promise<FuelEntry> {
  const db = await getDb();
  const full: FuelEntry = { ...entry, id: newId() };
  await db.put("fuelEntries", full);
  return full;
}

export async function deleteFuelEntry(id: string): Promise<void> {
  const db = await getDb();
  await db.delete("fuelEntries", id);
}

export async function listFuelEntries(): Promise<FuelEntry[]> {
  const db = await getDb();
  const all = await db.getAllFromIndex("fuelEntries", "by-timestamp");
  return all.reverse();
}

export async function addLocationPing(ping: Omit<LocationPing, "id">): Promise<LocationPing> {
  const db = await getDb();
  const full: LocationPing = { ...ping, id: newId() };
  await db.put("locationPings", full);
  return full;
}

export async function addLocationPings(pings: Array<Omit<LocationPing, "id">>): Promise<void> {
  if (pings.length === 0) return;
  const db = await getDb();
  const tx = db.transaction("locationPings", "readwrite");
  await Promise.all([...pings.map((p) => tx.store.put({ ...p, id: newId() })), tx.done]);
}

export async function listPingsBetween(startTs: number, endTs: number): Promise<LocationPing[]> {
  const db = await getDb();
  const range = IDBKeyRange.bound(startTs, endTs);
  return db.getAllFromIndex("locationPings", "by-timestamp", range);
}

export async function listAllPings(): Promise<LocationPing[]> {
  const db = await getDb();
  return db.getAllFromIndex("locationPings", "by-timestamp");
}

export async function pingCount(): Promise<number> {
  const db = await getDb();
  return db.count("locationPings");
}
