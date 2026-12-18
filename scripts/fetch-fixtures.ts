// Download real sample content of each source into fixtures/<provider>/.
// Respects robots.txt and spaces requests per host (same client as the Worker).
// Usage: CONTACT_EMAIL=you@example.com npm run fixtures:fetch [provider|source-id]
//        npm run fixtures:fetch -- --offline [provider|source-id]
//   --offline: don't download; regenerate <id>.txt from an <id>.html already in
//   fixtures/ (e.g. saved via Apify when the network here can't reach the source).
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { decodeHtml } from "../src/pipeline/decode.ts";
import { pageText } from "../src/pipeline/jsonToText.ts";
import { PoliteClient } from "../src/pipeline/http.ts";

const SOURCES = [
  { id: "autoklub-cal-pdf-2026", provider: "autoklub-cal", kind: "pdf", url: "https://www.autoklub.cz/wp-content/uploads/2026/01/cal-predbezny-26-v6.pdf" },
  { id: "autoklub-cal-html-2026", provider: "autoklub-cal", kind: "html", url: "https://www.autoklub.cz/205368-kalendar-automobiloveho-sportu-acr-2026/" },
  { id: "autokaleidoskop-2026", provider: "autokaleidoskop", kind: "html", url: "https://www.autokaleidoskop.cz/Kalendar/AKTUALIZACE:-Kalendar-automobilovych-zavodu-v-CR-2026/" },
  { id: "edda-2026", provider: "edda", kind: "html", url: "http://www.edda.cz/mscrdovrchu/index.php?m=trate" },
  { id: "cmpr-2026", provider: "cmpr", kind: "html", url: "https://cmpr.cz/souteze-poharu/" },
  { id: "triola-2026", provider: "triola", kind: "html", url: "http://www.triola-cup.cz/kalendar/" },
  { id: "krusnohorsky-pohar-2026", provider: "krusnohorsky-pohar", kind: "html", url: "https://www.krusnohorskypohar.cz/index.php/2025/12/01/kalendar-2026/" },
  { id: "autodrom-most-2026", provider: "autodrom-most", kind: "html", url: "https://www.autodrom-most.cz/kalendar-zavodu-c1423/" },
  { id: "automotodrom-brno-2026", provider: "automotodrom-brno", kind: "html", url: "https://www.automotodrombrno.cz/kalendar-akci/" },
  { id: "hillclimbers-2026", provider: "hillclimbers", kind: "html", url: "https://hillclimbers.eu/kalendar?year=2026&country=CZ" },
  { id: "autosport-2026", provider: "autosport", kind: "html", url: "http://www.autosport.cz/souteze/vsechny.php" },
  { id: "racingserie-2026", provider: "racingserie", kind: "html", url: "https://racingserie.com/" },
  // Content API of the page (JSON, saved as .json), see migrations/0019.
  { id: "semerad-2027", provider: "semerad", kind: "html", url: "https://www.semeradrally.cz/api/content" },
  // First page only (the source follows 7 pages of 15 events, see paging.ts).
  { id: "autoklub-podniky-2026", provider: "autoklub-podniky", kind: "html", url: "https://www.autoklub.cz/ostatni/kalendar-podniku/?id_sport=1212&termin_od=01.01.2026&termin_do=31.12.2026" },
  // The organizer's page of one race (scope 'event'), see migrations/0011.
  { id: "kbssped-2026", provider: "kbssped", kind: "html", url: "https://www.kbssped.cz/?page_id=34" },
] as const;

const args = process.argv.slice(2);
const offline = args.includes("--offline");
const only = args.find((a) => !a.startsWith("--"));
const selected = SOURCES.filter((s) => !only || s.id === only || s.provider === only);

if (offline) {
  for (const s of selected.filter((s) => s.kind === "html")) {
    const base = join(import.meta.dirname, "..", "fixtures", s.provider, s.id);
    const file = [`${base}.json`, `${base}.html`].find((f) => existsSync(f));
    if (!file) {
      console.error(`skip ${s.id}: ${base}.html not found`);
      continue;
    }
    const text = pageText(decodeHtml(new Uint8Array(readFileSync(file)), null), null, s.url);
    writeFileSync(`${base}.txt`, text);
    console.log(`ok   ${s.id} (${text.length} chars of text)`);
  }
  process.exit(0);
}

const contact = process.env.CONTACT_EMAIL;
if (!contact) throw new Error("Set CONTACT_EMAIL for the User-Agent");
const http = new PoliteClient({
  userAgent: `zavody-kalendar/0.1 (+https://github.com/sankycz/zavody-kalendar; ${contact})`,
  minIntervalMs: 5000,
});

for (const s of selected) {
  const dir = join(import.meta.dirname, "..", "fixtures", s.provider);
  mkdirSync(dir, { recursive: true });
  try {
    const res = await http.get(s.url);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const bytes = new Uint8Array(await res.arrayBuffer());
    const type = res.headers.get("Content-Type");
    const json = s.kind === "html" && /\bjson\b/i.test(type ?? "");
    writeFileSync(join(dir, `${s.id}.${json ? "json" : s.kind}`), bytes);
    if (s.kind === "html") {
      writeFileSync(join(dir, `${s.id}.txt`), pageText(decodeHtml(bytes, type), type, s.url));
    }
    console.log(`ok   ${s.id} (${bytes.length} B)`);
  } catch (err) {
    console.error(`fail ${s.id}: ${err instanceof Error ? err.message : String(err)}`);
  }
}
