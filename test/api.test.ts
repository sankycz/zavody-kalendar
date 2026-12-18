import { describe, expect, it } from "vitest";
import { EventsQuery, getEvent, handleApi, listEvents, listRegions, pragueHour, todayInPrague } from "../src/api.ts";
import { processExtraction } from "../src/pipeline/run.ts";
import { ANDROID_RELEASE } from "../web/src/apps.ts";
import { upsertEvents } from "../src/pipeline/upsert.ts";
import { createTestDb } from "./d1shim.ts";

const item = (name: string, date_from: string, date_to: string | null, discipline: string, level: string, loc: string) => ({
  name, date_from, date_to, discipline, level, location_name: loc, series: null, region: null, country: "CZ",
  organizer: null, website_url: null, description: null, status: "planned", raw_excerpt: name,
});

async function seeded() {
  const { d1, raw } = createTestDb();
  const { events } = processExtraction(
    [
      item("Past", "2026-03-01", null, "slalom", "regionalni", "Brno"),
      item("Running now", "2026-05-01", "2026-05-03", "rally", "mcr", "Klatovy"),
      item("Hill", "2026-06-06", null, "vrch", "mcr", "Šternberk"),
      item("Cross", "2026-07-10", null, "autocross", "volny", "Přerov"),
    ],
    2026,
  );
  await upsertEvents(d1, { id: "autoklub-cal-pdf-2026", provider: "autoklub-cal", url: "https://x.example/", priority: 10 }, events, new Map());
  return { d1, raw };
}

describe("listEvents", () => {
  it("returns upcoming and running events sorted by date, with source count", async () => {
    const { d1 } = await seeded();
    const r = await listEvents(d1, {}, "2026-05-02");
    expect(r.events.map((e) => e.name)).toEqual(["Running now", "Hill", "Cross"]);
    expect(r.events[0]!.source_count).toBe(1);
  });

  it("lists the seasons that have races in CZ, whatever the filter", async () => {
    const { d1, raw } = await seeded();
    raw.exec("UPDATE events SET date_from = '2027-03-01', date_to = NULL WHERE name = 'Cross'");
    raw.exec("UPDATE events SET date_from = '2028-03-01', date_to = NULL, country = 'AT' WHERE name = 'Hill'");
    expect((await listEvents(d1, { discipline: ["rally"] }, "2026-05-02")).seasons).toEqual([2026, 2027]);
  });

  it("lists only races in the Czech Republic", async () => {
    const { d1, raw } = await seeded();
    raw.exec("UPDATE events SET country = 'DE' WHERE name = 'Hill'");
    const r = await listEvents(d1, {}, "2026-05-02");
    expect(r.events.map((e) => e.name)).toEqual(["Running now", "Cross"]);
  });

  it("filters by discipline, level and date range", async () => {
    const { d1 } = await seeded();
    const q = EventsQuery.parse({ discipline: "vrch,autocross", level: "mcr", to: "2026-12-31" });
    expect((await listEvents(d1, q, "2026-01-01")).events.map((e) => e.name)).toEqual(["Hill"]);
  });

  it("reports last ingest time", async () => {
    const { d1, raw } = await seeded();
    expect((await listEvents(d1, {}, "2026-01-01")).last_ingest_at).toBeNull();
    raw.exec("UPDATE sources SET last_fetched_at = '2026-09-28T03:17:00.000Z' WHERE id = 'edda-2026'");
    expect((await listEvents(d1, {}, "2026-01-01")).last_ingest_at).toBe("2026-09-28T03:17:00.000Z");
  });
});

describe("handleApi", () => {
  it("rejects invalid filters with 400", async () => {
    const { d1 } = await seeded();
    const res = await handleApi(new Request("https://x/api/events?discipline=motokros"), d1);
    expect(res.status).toBe(400);
  });

  it("is read-only", async () => {
    const { d1 } = await seeded();
    expect((await handleApi(new Request("https://x/api/events", { method: "POST" }), d1)).status).toBe(405);
  });
});

describe("event detail", () => {
  it("returns all fields and named source links", async () => {
    const { d1, raw } = await seeded();
    const { id } = raw.prepare("SELECT id FROM events WHERE name = 'Hill'").get() as { id: string };
    const e = await getEvent(d1, id);
    expect(e).toMatchObject({ name: "Hill", discipline: "vrch", organizer: null, source_count: 1 });
    expect(e!.updated_at).toMatch(/^\d{4}-\d{2}-\d{2}T/);
    expect(e!.sources).toEqual([
      { name: "Autoklub ČR – kalendář (PDF)", url: "https://x.example/", last_seen_at: expect.any(String) },
    ]);

    const res = await handleApi(new Request(`https://x/api/events/${id}`), d1);
    expect(res.status).toBe(200);
    expect(((await res.json()) as { name: string }).name).toBe("Hill");
  });

  it("puts a race on its track when the town has one for its discipline", async () => {
    const { d1, raw } = await seeded();
    raw.exec("UPDATE events SET lat = 49.45, lng = 17.45 WHERE location_name IN ('Přerov', 'Brno')");
    const ids = Object.fromEntries(
      (raw.prepare("SELECT name, id FROM events").all() as { name: string; id: string }[]).map((r) => [r.name, r.id]),
    );
    // Autocross in Přerov: the track in Čekyně, not the town centre.
    expect(await getEvent(d1, ids.Cross!)).toMatchObject({ venue: "Autokrosové závodiště Přerov", lat: 49.48438, lng: 17.43021 });
    // A slalom in Brno is not on Masarykův okruh: the town stays.
    expect(await getEvent(d1, ids.Past!)).toMatchObject({ venue: null, lat: 49.45, lng: 17.45 });

    const listed = (await listEvents(d1, {}, "2026-05-02")).events.find((e) => e.name === "Cross");
    expect(listed).toMatchObject({ venue: "Autokrosové závodiště Přerov", lat: 49.48438 });
    expect((await listEvents(d1, { q: "zavodiste" }, "2026-05-02")).events.map((e) => e.name)).toEqual(["Cross"]);

    const ics = await (await handleApi(new Request(`https://x/api/events/${ids.Cross}/ics`), d1)).text();
    expect(ics).toContain("LOCATION:Autokrosové závodiště Přerov\\, Přerov");
    expect(ics).toContain("GEO:49.48438;17.43021");
  });

  it("404 for unknown or malformed id", async () => {
    const { d1 } = await seeded();
    expect((await handleApi(new Request(`https://x/api/events/${"0".repeat(32)}`), d1)).status).toBe(404);
    expect((await handleApi(new Request("https://x/api/events/x'--"), d1)).status).toBe(404);
  });
});

describe("listRegions", () => {
  it("lists regions of upcoming events only", async () => {
    const { d1, raw } = await seeded();
    raw.exec("UPDATE events SET region = 'Jihomoravský kraj' WHERE name = 'Past'");
    raw.exec("UPDATE events SET region = 'Olomoucký kraj' WHERE name = 'Hill'");
    raw.exec("UPDATE events SET region = 'Olomoucký kraj' WHERE name = 'Cross'");
    expect(await listRegions(d1, "2026-05-02")).toEqual({ regions: ["Olomoucký kraj"] });
  });
});

describe("todayInPrague", () => {
  it("uses Czech time, not UTC", () => {
    expect(todayInPrague(new Date("2026-05-01T22:30:00Z"))).toBe("2026-05-02");
  });
});

describe("pragueHour", () => {
  it("follows Czech summer and winter time", () => {
    expect(pragueHour(new Date("2026-10-05T03:00:00Z"))).toBe(5); // Monday, CEST
    expect(pragueHour(new Date("2026-10-05T04:00:00Z"))).toBe(6);
    expect(pragueHour(new Date("2026-11-02T04:00:00Z"))).toBe(5); // Monday, CET
    expect(pragueHour(new Date("2026-11-02T03:00:00Z"))).toBe(4);
  });
});

describe("full-text search", () => {
  it("matches every word in name, place or discipline, without diacritics", async () => {
    const { d1 } = await seeded();
    const names = async (q: string) => (await listEvents(d1, { q }, "2026-01-01")).events.map((e) => e.name);
    expect(await names("sternberk")).toEqual(["Hill"]);
    expect(await names("autokros")).toEqual(["Cross"]);
    expect(await names("RALLY klatovy")).toEqual(["Running now"]);
    expect(await names("rally brno")).toEqual([]);
    expect(await names("  ")).toHaveLength(4);
  });

  it("is a query parameter of /api/events", async () => {
    const { d1 } = await seeded();
    const res = await handleApi(new Request("https://x.cz/api/events?from=2026-01-01&q=P%C5%99erov"), d1);
    expect(((await res.json()) as { events: { name: string }[] }).events.map((e) => e.name)).toEqual(["Cross"]);
    expect((await handleApi(new Request(`https://x.cz/api/events?q=${"x".repeat(101)}`), d1)).status).toBe(400);
  });
});

describe("GET /api/app/android", () => {
  it("tells the Android app which version is on the website", async () => {
    const { d1 } = createTestDb();
    const res = await handleApi(new Request("https://x/api/app/android"), d1);
    expect(res.status).toBe(200);
    expect(res.headers.get("Cache-Control")).toContain("max-age=");
    const body = (await res.json()) as Record<string, unknown>;
    expect(body).toEqual({ version: ANDROID_RELEASE!.version, version_code: ANDROID_RELEASE!.versionCode, page: "/android" });
    expect(Number.isInteger(body.version_code)).toBe(true);
  });
});
