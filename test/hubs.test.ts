import { describe, expect, it } from "vitest";
import { hubBySlug, hubIndexHtml, hubPageHtml, hubRaces, hubsOfRace, liveHubs, MIN_RACES, seasonText, type HubRace } from "../src/hubs.ts";
import { eventSeoHtml, sitemapXml } from "../src/seo.ts";

const ORIGIN = "https://www.zavody-aut.cz";
const TODAY = "2026-12-23";

let n = 0;
const race = (o: Partial<HubRace>): HubRace => ({
  id: (n++).toString(16).padStart(32, "0"),
  name: `Závod ${n}`,
  date_from: "2027-04-10",
  date_to: null,
  discipline: "rally",
  location_name: "Cínovec",
  region: "Ústecký kraj",
  country: "CZ",
  status: "planned",
  ...o,
});

const races = [
  race({ name: "Rallye Šumava", date_from: "2027-04-16", date_to: "2027-04-17", region: "Plzeňský kraj", location_name: "Klatovy" }),
  race({ name: "Rallye Miriquidi", date_from: "2027-10-15" }),
  race({ name: "Rally Bohemia", date_from: "2026-07-10", region: "Středočeský kraj", location_name: "Mladá Boleslav" }),
  race({ name: "Zrušená rally", date_from: "2027-05-01", status: "cancelled" }),
  race({ name: "Stará rally", date_from: "2024-05-01" }),
  race({ name: "Autokros Sosnová", discipline: "autocross", region: "Liberecký kraj" }),
  race({ name: "Slovenská rally", country: "SK", region: "Banskobystrický kraj" }),
];

describe("overview pages", () => {
  it("lists upcoming by date and recent finished ones, without cancelled and old races", () => {
    const r = hubRaces(hubBySlug("rally")!, races, TODAY);
    expect(r.upcoming.map((x) => x.name)).toEqual(["Slovenská rally", "Rallye Šumava", "Rallye Miriquidi"]);
    expect(r.past.map((x) => x.name)).toEqual(["Rally Bohemia"]);
    expect(seasonText(r)).toBe("2027");
  });

  it("region pages take only Czech races of the region", () => {
    const r = hubRaces(hubBySlug("ustecky-kraj")!, races, TODAY);
    expect(r.upcoming.map((x) => x.name)).toEqual(["Rallye Miriquidi"]);
  });

  it(`a page needs at least ${MIN_RACES} races`, () => {
    const live = liveHubs(races, TODAY).map((h) => h.hub.slug);
    expect(live).toEqual(["rally"]);
  });

  it("race links to the overview of its discipline and region", () => {
    expect(hubsOfRace({ discipline: "vrch", region: "Kraj Vysočina", country: "CZ" }).map((h) => h.slug)).toEqual(["zavody-do-vrchu", "vysocina"]);
    expect(hubsOfRace({ discipline: "jiny", region: null, country: "DE" })).toEqual([]);
  });

  it("page: heading with the season, races by month, calendar filter, structured data", () => {
    const live = liveHubs(races, TODAY);
    const rally = live[0]!;
    const html = hubPageHtml(rally.hub, rally.races, live.map((h) => h.hub), ORIGIN);
    expect(html).toContain("<h1>Rally v Česku 2027</h1>");
    expect(html).toContain(`<link rel="canonical" href="${ORIGIN}/zavody/rally">`);
    expect(html).toContain("<h3>Duben 2027</h3>");
    expect(html).toContain('href="/kalendar?discipline=rally"');
    expect(html).toContain("16.–17. dubna 2027 · Klatovy, Plzeňský kraj");
    expect(html).toContain('"@type":"ItemList"');
    expect(html).toContain('"@type":"BreadcrumbList"');
    expect(html).not.toContain("Zrušená rally");
    expect(html).toContain("play.google.com/store/apps/details?id=cz.zavodyaut.app");
  });

  it("region page links the calendar with the region filter and escapes names", () => {
    const hub = hubBySlug("ustecky-kraj")!;
    const html = hubPageHtml(hub, { upcoming: [race({ name: "A <b>&</b>" })], past: [] }, [hub], ORIGIN);
    expect(html).toContain('href="/kalendar?region=%C3%9Asteck%C3%BD%20kraj"');
    expect(html).toContain("A &#60;b&#62;&#38;&#60;/b&#62;");
    expect(html).toContain("<h1>Závody aut v Ústeckém kraji 2027</h1>");
  });

  it("index lists the live overviews", () => {
    const html = hubIndexHtml(liveHubs(races, TODAY), ORIGIN);
    expect(html).toContain('<a href="/zavody/rally">Rally</a>');
    expect(html).not.toContain("/zavody/autokros");
  });

  it("sitemap and race page link the overviews", () => {
    const xml = sitemapXml(ORIGIN, [], ["rally"]);
    expect(xml).toContain(`<loc>${ORIGIN}/zavody</loc>`);
    expect(xml).toContain(`<loc>${ORIGIN}/zavody/rally</loc>`);
    expect(sitemapXml(ORIGIN, [])).not.toContain("/zavody<");
    const page = eventSeoHtml('<html><head></head><body><div id="root"></div></body></html>', races[1]!, "u", ORIGIN);
    expect(page).toContain('<a href="/zavody/rally">Rally</a> · <a href="/zavody/ustecky-kraj">Ústecký kraj</a>');
  });
});
