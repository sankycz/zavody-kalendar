import type { Discipline, Status } from "./shared/types.ts";
import { DISCIPLINE_LABEL } from "../web/src/labels.ts";
import { eventDateText } from "./eventMeta.ts";
import { upcomingRaces } from "./shared/czech.ts";
import { CALENDAR_PATH } from "./shared/routes.ts";
import { IOS_APP_STORE_URL, PLAY_STORE_URL } from "../web/src/apps.ts";

// Overview pages for search engines and people who search "rally 2027" or "závody aut Ústecký kraj":
// /zavody (all overviews), /zavody/<discipline> and /zavody/<region>. Plain HTML from the Worker
// (not the SPA), built from the races in D1, so they stay current without editing. A page exists
// only with at least MIN_RACES races from the last ~13 months or ahead (thin pages hurt in search).

export const HUBS_PATH = "/zavody";
export const MIN_RACES = 3;
/** How far back finished races count and are listed. */
export const PAST_DAYS = 400;

export interface HubRace {
  id: string;
  name: string;
  date_from: string;
  date_to: string | null;
  discipline: Discipline;
  location_name: string | null;
  region: string | null;
  country: string;
  status: Status;
}

interface HubDef {
  slug: string;
  /** "Rally", "Ústecký kraj" */
  label: string;
  /** Heading without the year: "Rally v Česku", "Závody aut v Ústeckém kraji" */
  heading: string;
  intro: string;
  match: (r: HubRace) => boolean;
  /** Query of the calendar with the same filter. */
  calendarQuery: string;
  kind: "discipline" | "region";
}

/** label: when the app's DISCIPLINE_LABEL (singular) doesn't fit an overview. */
const DISCIPLINE_HUBS: { discipline: Discipline; slug: string; heading: string; intro: string; label?: string }[] = [
  {
    discipline: "rally",
    slug: "rally",
    heading: "Rally v Česku",
    intro:
      "Rally se jede na rychlostních zkouškách, uzavřených úsecích silnic. Auto řídí jezdec a trať mu předčítá spolujezdec. Tady jsou termíny rally v Česku a okolí, od mistrovství republiky po regionální soutěže, s místem na mapě a odkazem na pořadatele.",
  },
  {
    discipline: "rallysprint",
    slug: "rallysprint",
    heading: "Rallysprint v Česku",
    intro:
      "Rallysprint je kratší podoba rally, obvykle na jeden den a s menším počtem rychlostních zkoušek. Často na něm začínají noví jezdci. Termíny rallysprintů v Česku a okolí s místem a odkazem na pořadatele.",
  },
  {
    discipline: "vrch",
    slug: "zavody-do-vrchu",
    label: "Závody do vrchu",
    heading: "Závody do vrchu v Česku",
    intro:
      "Při závodech do vrchu jedou auta jednotlivě na čas po uzavřené silnici do kopce. Termíny závodů do vrchu v Česku a okolí, s místem na mapě a odkazem na pořadatele.",
  },
  {
    discipline: "autocross",
    slug: "autokros",
    heading: "Autokros v Česku",
    intro:
      "Autokros se jezdí na uzavřených tratích s převážně nezpevněným povrchem, v rozjížďkách několika aut najednou. Termíny autokrosových závodů v Česku a okolí, s místem a odkazem na pořadatele.",
  },
  {
    discipline: "slalom",
    slug: "autoslalom",
    heading: "Autoslalom v Česku",
    intro:
      "Autoslalom je jízda na čas mezi kužely na uzavřené ploše nebo silnici. Termíny autoslalomů v Česku a okolí, s místem a odkazem na pořadatele.",
  },
  {
    discipline: "okruh",
    slug: "okruhy",
    label: "Okruhy",
    heading: "Závody na okruzích v Česku",
    intro:
      "Závody a seriály na uzavřených okruzích, autodromech v Česku a okolí. Termíny, místo na mapě a odkaz na pořadatele.",
  },
  {
    discipline: "drift",
    slug: "drift",
    heading: "Drift v Česku",
    intro:
      "V driftu se hodnotí hlavně smyk: úhel, rychlost a styl jízdy. Termíny driftových závodů a exhibic v Česku a okolí, s místem a odkazem na pořadatele.",
  },
  {
    discipline: "regularity",
    slug: "regularity",
    heading: "Soutěže pravidelnosti v Česku",
    intro:
      "V soutěžích pravidelnosti (regularity) nejde o nejvyšší rychlost, ale o přesné dodržení předepsaného průměru a času. Termíny v Česku a okolí, s místem a odkazem na pořadatele.",
  },
  {
    discipline: "historic",
    slug: "historicka-vozidla",
    heading: "Závody historických vozidel v Česku",
    intro:
      "Rally, závody do vrchu a další soutěže historických automobilů. Termíny v Česku a okolí, s místem a odkazem na pořadatele.",
  },
];

/** Czech regions as stored in events.region, with the slug and "v …" form. */
const REGION_HUBS: { region: string; slug: string; locative: string }[] = [
  { region: "Praha", slug: "praha", locative: "v Praze" },
  { region: "Středočeský kraj", slug: "stredocesky-kraj", locative: "ve Středočeském kraji" },
  { region: "Jihočeský kraj", slug: "jihocesky-kraj", locative: "v Jihočeském kraji" },
  { region: "Plzeňský kraj", slug: "plzensky-kraj", locative: "v Plzeňském kraji" },
  { region: "Karlovarský kraj", slug: "karlovarsky-kraj", locative: "v Karlovarském kraji" },
  { region: "Ústecký kraj", slug: "ustecky-kraj", locative: "v Ústeckém kraji" },
  { region: "Liberecký kraj", slug: "liberecky-kraj", locative: "v Libereckém kraji" },
  { region: "Královéhradecký kraj", slug: "kralovehradecky-kraj", locative: "v Královéhradeckém kraji" },
  { region: "Pardubický kraj", slug: "pardubicky-kraj", locative: "v Pardubickém kraji" },
  { region: "Kraj Vysočina", slug: "vysocina", locative: "na Vysočině" },
  { region: "Jihomoravský kraj", slug: "jihomoravsky-kraj", locative: "v Jihomoravském kraji" },
  { region: "Olomoucký kraj", slug: "olomoucky-kraj", locative: "v Olomouckém kraji" },
  { region: "Zlínský kraj", slug: "zlinsky-kraj", locative: "ve Zlínském kraji" },
  { region: "Moravskoslezský kraj", slug: "moravskoslezsky-kraj", locative: "v Moravskoslezském kraji" },
];

export const HUBS: HubDef[] = [
  ...DISCIPLINE_HUBS.map(
    (d): HubDef => ({
      slug: d.slug,
      label: d.label ?? DISCIPLINE_LABEL[d.discipline],
      heading: d.heading,
      intro: d.intro,
      match: (r) => r.discipline === d.discipline,
      calendarQuery: `discipline=${d.discipline}`,
      kind: "discipline",
    }),
  ),
  ...REGION_HUBS.map(
    (g): HubDef => ({
      slug: g.slug,
      label: g.region,
      heading: `Závody aut ${g.locative}`,
      intro: `Automobilové závody ${g.locative}: rally, závody do vrchu, autokros, autoslalom, okruhy a drift. Termíny, místo na mapě a odkaz na pořadatele.`,
      match: (r) => r.country === "CZ" && r.region === g.region,
      calendarQuery: `region=${encodeURIComponent(g.region)}`,
      kind: "region",
    }),
  ),
];

export function hubBySlug(slug: string): HubDef | undefined {
  return HUBS.find((h) => h.slug === slug);
}

/** Overview of a race's discipline and region (links from the race page). */
export function hubsOfRace(r: Pick<HubRace, "discipline" | "region" | "country">): HubDef[] {
  return HUBS.filter((h) => h.match({ ...r, id: "", name: "", date_from: "", date_to: null, location_name: null, status: "planned" }));
}

const end = (r: HubRace) => r.date_to ?? r.date_from;

export interface HubRaces {
  upcoming: HubRace[];
  past: HubRace[];
}

/** Races of a hub: upcoming by date, finished in the last PAST_DAYS newest first; no cancelled ones. */
export function hubRaces(hub: HubDef, races: HubRace[], today: string): HubRaces {
  const since = new Date(Date.parse(`${today}T00:00:00Z`) - PAST_DAYS * 86_400_000).toISOString().slice(0, 10);
  const mine = races.filter((r) => hub.match(r) && r.status !== "cancelled");
  const upcoming = mine.filter((r) => end(r) >= today).sort((a, b) => a.date_from.localeCompare(b.date_from) || a.name.localeCompare(b.name, "cs"));
  const past = mine.filter((r) => end(r) < today && end(r) >= since).sort((a, b) => b.date_from.localeCompare(a.date_from));
  return { upcoming, past };
}

/** Hubs worth a page (at least MIN_RACES races), in HUBS order. */
export function liveHubs(races: HubRace[], today: string): { hub: HubDef; races: HubRaces }[] {
  return HUBS.map((hub) => ({ hub, races: hubRaces(hub, races, today) })).filter(
    (h) => h.races.upcoming.length + h.races.past.length >= MIN_RACES,
  );
}

/** "2027", "2026–2027": years of the listed upcoming races (else of the finished ones). */
export function seasonText({ upcoming, past }: HubRaces): string {
  const list = upcoming.length ? upcoming : past;
  if (!list.length) return "";
  const years = list.map((r) => Number(r.date_from.slice(0, 4)));
  const a = Math.min(...years);
  const b = Math.max(...years);
  return a === b ? String(a) : `${a}–${b}`;
}

function esc(s: string): string {
  return s.replace(/[&<>"]/g, (c) => `&#${c.charCodeAt(0)};`);
}

function jsonLd(data: unknown): string {
  return `<script type="application/ld+json">${JSON.stringify(data).replace(/</g, "\\u003c")}</script>`;
}

const monthYear = new Intl.DateTimeFormat("cs-CZ", { month: "long", year: "numeric", timeZone: "UTC" });

function monthHeading(iso: string): string {
  const s = monthYear.format(new Date(`${iso.slice(0, 7)}-01T00:00:00Z`));
  return s.charAt(0).toUpperCase() + s.slice(1);
}

function raceItem(r: HubRace, hub: HubDef): string {
  const place = [r.location_name, hub.kind === "discipline" && r.region && r.region !== r.location_name ? r.region : null]
    .filter(Boolean)
    .join(", ");
  const extra = hub.kind === "region" ? DISCIPLINE_LABEL[r.discipline] : "";
  const meta = [eventDateText(r.date_from, r.date_to), place, extra].filter(Boolean).join(" · ");
  return `<li><a href="/zavod/${r.id}">${esc(r.name)}</a><br><span class="muted">${esc(meta)}</span></li>`;
}

function byMonth(races: HubRace[], hub: HubDef): string {
  const groups = new Map<string, HubRace[]>();
  for (const r of races) {
    const key = r.date_from.slice(0, 7);
    groups.set(key, [...(groups.get(key) ?? []), r]);
  }
  return [...groups.entries()]
    .map(([month, list]) => `<h3>${esc(monthHeading(month))}</h3><ul>${list.map((r) => raceItem(r, hub)).join("")}</ul>`)
    .join("");
}

const STYLE = `:root{color-scheme:light dark;--bg:#eef0f5;--fg:#111318;--muted:#5a5f6b;--card:#fff;--accent:#e11d2e;--line:rgb(15 23 42/.1)}
@media (prefers-color-scheme:dark){:root{--bg:#06070b;--fg:#eef0f5;--muted:#9aa0ad;--card:#12141b;--accent:#ff4757;--line:rgb(255 255 255/.1)}}
body{margin:0;background:var(--bg);color:var(--fg);font:16px/1.6 system-ui,-apple-system,"Segoe UI",Roboto,sans-serif}
main{max-width:720px;margin:0 auto;padding:24px 16px 64px}
nav.crumbs{font-size:.9rem;color:var(--muted)}
h1{font-size:2rem;line-height:1.2;margin:8px 0 8px}
h2{font-size:1.15rem;margin:20px 0 4px}
h3{font-size:1rem;margin:16px 0 4px;color:var(--muted)}
section{background:var(--card);border-radius:18px;padding:4px 20px 16px;margin-top:16px}
ul{padding-left:20px;margin:4px 0}
li+li{margin-top:8px}
.muted{color:var(--muted)}
a{color:var(--accent)}
.btn{display:inline-flex;align-items:center;min-height:44px;padding:0 18px;border-radius:12px;background:var(--accent);color:#fff;text-decoration:none;font-weight:600}
.links{display:flex;flex-wrap:wrap;gap:8px 16px;padding:0;list-style:none}
.links li+li{margin-top:0}`;

function page(o: { title: string; description: string; canonical: string; body: string; ld: unknown[] }): string {
  return `<!doctype html>
<html lang="cs">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${esc(o.title)}</title>
<meta name="description" content="${esc(o.description)}">
<link rel="canonical" href="${esc(o.canonical)}">
<meta property="og:type" content="website">
<meta property="og:title" content="${esc(o.title)}">
<meta property="og:description" content="${esc(o.description)}">
<meta property="og:url" content="${esc(o.canonical)}">
<link rel="icon" href="/favicon.svg" type="image/svg+xml">
<style>${STYLE}</style>
${o.ld.map(jsonLd).join("\n")}
</head>
<body>
<main>
${o.body}
</main>
</body>
</html>
`;
}

function appsSection(): string {
  const ios = IOS_APP_STORE_URL ? ` a pro iPhone, iPad a Mac <a href="${IOS_APP_STORE_URL}">v App Storu</a>` : "";
  return (
    `<section><h2>Kalendář v telefonu</h2><p>Aplikace Závody aut je zdarma pro Android <a href="${PLAY_STORE_URL}">na Google Play</a>${ios}. ` +
    `Mapa závodů, filtry, oblíbené závody a řazení podle vzdálenosti.</p></section>`
  );
}

function otherHubs(live: HubDef[], current?: HubDef): string {
  const list = (kind: HubDef["kind"]) =>
    live
      .filter((h) => h.kind === kind && h !== current)
      .map((h) => `<li><a href="${HUBS_PATH}/${h.slug}">${esc(h.label)}</a></li>`)
      .join("");
  const disciplines = list("discipline");
  const regions = list("region");
  return (
    `<section><h2>Další přehledy</h2>` +
    (disciplines ? `<h3>Podle druhu závodu</h3><ul class="links">${disciplines}</ul>` : "") +
    (regions ? `<h3>Podle kraje</h3><ul class="links">${regions}</ul>` : "") +
    `</section>`
  );
}

function breadcrumbs(origin: string, items: { name: string; path: string }[]): unknown {
  return {
    "@context": "https://schema.org",
    "@type": "BreadcrumbList",
    itemListElement: items.map((it, i) => ({ "@type": "ListItem", position: i + 1, name: it.name, item: `${origin}${it.path}` })),
  };
}

/** /zavody/<slug> */
export function hubPageHtml(hub: HubDef, races: HubRaces, live: HubDef[], origin: string): string {
  const season = seasonText(races);
  const h1 = `${hub.heading}${season ? ` ${season}` : ""}`;
  const canonical = `${origin}${HUBS_PATH}/${hub.slug}`;
  const calendar = `${CALENDAR_PATH}?${hub.calendarQuery}`;
  const count = races.upcoming.length;
  const description =
    `${h1}: ${count > 0 ? `${upcomingRaces(count)} s termínem, místem` : "termíny, místo"} a odkazem na pořadatele. ` +
    `Kalendář automobilových závodů s mapou, zdarma i v aplikaci.`;
  const body = [
    `<nav class="crumbs"><a href="/">Závody aut</a> › <a href="${HUBS_PATH}">Přehledy</a> › ${esc(hub.label)}</nav>`,
    `<h1>${esc(h1)}</h1>`,
    `<p>${esc(hub.intro)}</p>`,
    `<p><a class="btn" href="${esc(calendar)}">Otevřít v kalendáři s mapou</a></p>`,
    `<section><h2>Nadcházející závody</h2>`,
    count > 0
      ? `<p class="muted">V kalendáři je ${upcomingRaces(count)}.</p>${byMonth(races.upcoming, hub)}`
      : `<p class="muted">Pořadatelé zatím nové termíny nevypsali. Kalendář se doplňuje každý den.</p>`,
    `</section>`,
    races.past.length ? `<section><h2>Proběhlé závody</h2><ul>${races.past.map((r) => raceItem(r, hub)).join("")}</ul></section>` : "",
    appsSection(),
    otherHubs(live, hub),
    `<p class="muted">Termíny přebíráme od pořadatelů a z kalendářů svazů, před cestou je ověřte na webu pořadatele. Chybí tu závod? <a href="https://jsvisuals.cz">Ozvěte se</a>.</p>`,
  ].join("\n");
  const itemList = {
    "@context": "https://schema.org",
    "@type": "ItemList",
    name: h1,
    itemListElement: races.upcoming.map((r, i) => ({ "@type": "ListItem", position: i + 1, url: `${origin}/zavod/${r.id}`, name: r.name })),
  };
  return page({
    title: `${h1} – kalendář | Závody aut`,
    description,
    canonical,
    body,
    ld: [
      breadcrumbs(origin, [
        { name: "Závody aut", path: "/" },
        { name: "Přehledy", path: HUBS_PATH },
        { name: hub.label, path: `${HUBS_PATH}/${hub.slug}` },
      ]),
      ...(races.upcoming.length ? [itemList] : []),
    ],
  });
}

/** /zavody */
export function hubIndexHtml(live: { hub: HubDef; races: HubRaces }[], origin: string): string {
  const list = (kind: HubDef["kind"]) =>
    live
      .filter((h) => h.hub.kind === kind)
      .map(({ hub, races }) => {
        const n = races.upcoming.length;
        return `<li><a href="${HUBS_PATH}/${hub.slug}">${esc(hub.label)}</a> <span class="muted">${n > 0 ? esc(upcomingRaces(n)) : "zatím bez nových termínů"}</span></li>`;
      })
      .join("");
  const body = [
    `<nav class="crumbs"><a href="/">Závody aut</a> › Přehledy</nav>`,
    `<h1>Závody aut v Česku podle druhu a kraje</h1>`,
    `<p>Rally, závody do vrchu, autokros, autoslalom, okruhy a drift. Vyberte druh závodu nebo kraj a uvidíte nadcházející termíny s místem a odkazem na pořadatele.</p>`,
    `<p><a class="btn" href="${CALENDAR_PATH}">Celý kalendář s mapou</a></p>`,
    `<section><h2>Podle druhu závodu</h2><ul>${list("discipline")}</ul></section>`,
    `<section><h2>Podle kraje</h2><ul>${list("region")}</ul></section>`,
    appsSection(),
  ].join("\n");
  return page({
    title: "Závody aut v Česku podle druhu a kraje | Závody aut",
    description: "Přehledy automobilových závodů v Česku: rally, závody do vrchu, autokros, autoslalom, okruhy a drift podle druhu závodu a kraje.",
    canonical: `${origin}${HUBS_PATH}`,
    body,
    ld: [breadcrumbs(origin, [{ name: "Závody aut", path: "/" }, { name: "Přehledy", path: HUBS_PATH }])],
  });
}
