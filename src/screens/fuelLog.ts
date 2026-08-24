import { addFuelEntry, deleteFuelEntry, listAllPings, listFuelEntries } from "../db";
import { dayKeyOf, escapeHtml, formatCoord, formatDayLabel, formatTime, toLocalDatetimeInputValue } from "../format";
import type { FuelEntry } from "../types";

export async function renderFuelLog(container: HTMLElement): Promise<void> {
  container.innerHTML = `
    <form id="fuel-form" class="card form">
      <h2>Add fill-up</h2>
      <label>Date &amp; time
        <input type="datetime-local" name="when" required />
      </label>
      <label>Liters
        <input type="number" name="liters" min="0" step="0.01" required />
      </label>
      <label>Total cost
        <input type="number" name="cost" min="0" step="0.01" required />
      </label>
      <label>Odometer (km, optional)
        <input type="number" name="odometer" min="0" step="1" />
      </label>
      <label>Notes (optional)
        <input type="text" name="notes" maxlength="140" />
      </label>
      <button type="submit" class="button">Save fill-up</button>
    </form>
    <ul id="fuel-list" class="segment-list"></ul>
  `;

  const form = container.querySelector<HTMLFormElement>("#fuel-form")!;
  const listEl = container.querySelector<HTMLUListElement>("#fuel-list")!;
  const whenInput = form.elements.namedItem("when") as HTMLInputElement;
  whenInput.value = toLocalDatetimeInputValue(new Date());

  async function refreshList(): Promise<void> {
    const entries = await listFuelEntries();
    listEl.innerHTML = entries.length
      ? entries.map(entryToListItem).join("")
      : `<li class="muted">No fill-ups logged yet.</li>`;
    listEl.querySelectorAll<HTMLButtonElement>("[data-delete]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const id = btn.dataset.delete;
        if (!id) return;
        await deleteFuelEntry(id);
        await refreshList();
      });
    });
  }

  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const data = new FormData(form);
    const whenStr = String(data.get("when") ?? "");
    const liters = Number(data.get("liters"));
    const cost = Number(data.get("cost"));
    const odometerStr = String(data.get("odometer") ?? "");
    const notes = String(data.get("notes") ?? "").trim();

    const timestamp = whenStr ? new Date(whenStr).getTime() : Date.now();
    const pings = await listAllPings();
    const lastPing = pings.length ? pings[pings.length - 1] : undefined;

    await addFuelEntry({
      timestamp,
      liters,
      totalCost: cost,
      odometerKm: odometerStr ? Number(odometerStr) : undefined,
      notes: notes || undefined,
      lat: lastPing?.lat,
      lng: lastPing?.lng
    });

    form.reset();
    whenInput.value = toLocalDatetimeInputValue(new Date());
    await refreshList();
  });

  await refreshList();
}

function entryToListItem(entry: FuelEntry): string {
  const location = entry.lat != null && entry.lng != null ? ` &middot; ${formatCoord(entry.lat, entry.lng)}` : "";
  const odo = entry.odometerKm != null ? ` &middot; ${entry.odometerKm} km` : "";
  return `
    <li class="segment">
      <span class="segment-icon">⛽</span>
      <div class="segment-grow">
        <div class="segment-title">${entry.liters.toFixed(2)} L &middot; $${entry.totalCost.toFixed(2)}</div>
        <div class="segment-sub">${formatDayLabel(dayKeyOf(entry.timestamp))} ${formatTime(entry.timestamp)}${odo}${location}</div>
        ${entry.notes ? `<div class="segment-sub">${escapeHtml(entry.notes)}</div>` : ""}
      </div>
      <button class="icon-button" data-delete="${entry.id}" aria-label="Delete fill-up">✕</button>
    </li>`;
}
