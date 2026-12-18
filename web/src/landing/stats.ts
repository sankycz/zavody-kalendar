import type { Discipline, EventListItem } from "../../../src/shared/types.ts";
import { DISCIPLINE_LABEL } from "../labels.ts";

// What the landing page shows from the calendar: how many races are coming, the dots
// on the map, the busiest region and the next race (by date – the landing never asks
// for the visitor's position).

export type LngLat = [number, number];

export interface LandingStats {
  count: number;
  points: { lng: number; lat: number; discipline: Discipline }[];
  topRegion: { name: string; center: LngLat } | null;
  next: { id: string; name: string; date_from: string; center: LngLat } | null;
  disciplines: Discipline[];
}

/** The whole Czech Republic. */
export const CZ_VIEW = { center: [15.4, 49.8] as LngLat, zoom: 6.3 };

const located = (e: EventListItem): e is EventListItem & { lat: number; lng: number } => e.lat != null && e.lng != null;

export function landingStats(events: EventListItem[], today: string): LandingStats {
  const upcoming = events.filter((e) => (e.date_to ?? e.date_from) >= today && e.status !== "cancelled");
  const withPoint = upcoming.filter(located);

  const byRegion = new Map<string, EventListItem[]>();
  for (const e of upcoming) {
    if (e.country !== "CZ" || !e.region) continue;
    byRegion.set(e.region, [...(byRegion.get(e.region) ?? []), e]);
  }
  let topRegion: LandingStats["topRegion"] = null;
  let best = 0;
  for (const [name, list] of byRegion) {
    const pts = list.filter(located);
    if (list.length <= best || pts.length === 0) continue;
    best = list.length;
    const mean = (k: "lng" | "lat") => pts.reduce((s, e) => s + e[k], 0) / pts.length;
    topRegion = { name, center: [mean("lng"), mean("lat")] };
  }

  const first = [...withPoint].sort((a, b) => a.date_from.localeCompare(b.date_from) || a.name.localeCompare(b.name, "cs"))[0];
  const present = new Set(upcoming.map((e) => e.discipline));

  return {
    count: upcoming.length,
    points: withPoint.map((e) => ({ lng: e.lng, lat: e.lat, discipline: e.discipline })),
    topRegion,
    next: first ? { id: first.id, name: first.name, date_from: first.date_from, center: [first.lng, first.lat] } : null,
    disciplines: (Object.keys(DISCIPLINE_LABEL) as Discipline[]).filter((d) => d !== "jiny" && present.has(d)),
  };
}
