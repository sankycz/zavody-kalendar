import { describe, expect, it } from "vitest";
import type { EventListItem } from "../src/shared/types.ts";
import { landingStats } from "../web/src/landing/stats.ts";

const base: Omit<EventListItem, "id" | "name" | "date_from" | "discipline" | "region" | "lat" | "lng"> = {
  date_to: null,
  series: null,
  level: "mcr",
  location_name: null,
  country: "CZ",
  status: "planned",
  source_count: 1,
  organizer_flag: null,
};
const ev = (e: Partial<EventListItem> & Pick<EventListItem, "id" | "date_from" | "discipline">): EventListItem =>
  ({ name: e.id, region: null, lat: null, lng: null, ...base, ...e }) as EventListItem;

const events = [
  ev({ id: "b", date_from: "2027-03-10", discipline: "rally", region: "Zlínský kraj", lat: 49.0, lng: 17.0 }),
  ev({ id: "c", date_from: "2027-04-01", discipline: "rally", region: "Zlínský kraj", lat: 49.4, lng: 17.6 }),
  ev({ id: "a", date_from: "2027-03-05", discipline: "vrch", region: "Jihomoravský kraj" }),
  ev({ id: "d", date_from: "2027-02-01", discipline: "okruh", region: "Jihomoravský kraj", lat: 49.2, lng: 16.4, status: "cancelled" }),
  ev({ id: "old", date_from: "2026-11-01", discipline: "drift", region: "Zlínský kraj", lat: 49.1, lng: 17.1 }),
];

describe("landing numbers", () => {
  it("counts upcoming races and finds the busiest region and the next race", () => {
    const s = landingStats(events, "2027-01-01");
    expect(s.count).toBe(3);
    expect(s.points).toHaveLength(2);
    expect(s.topRegion?.name).toBe("Zlínský kraj");
    expect(s.topRegion?.center[0]).toBeCloseTo(17.3);
    expect(s.topRegion?.center[1]).toBeCloseTo(49.2);
    expect(s.next).toMatchObject({ id: "b", date_from: "2027-03-10", center: [17.0, 49.0] });
    expect(s.disciplines).toEqual(["rally", "vrch"]);
  });

  it("works with nothing loaded (offline)", () => {
    const s = landingStats([], "2027-01-01");
    expect(s).toMatchObject({ count: 0, points: [], topRegion: null, next: null, disciplines: [] });
  });
});
