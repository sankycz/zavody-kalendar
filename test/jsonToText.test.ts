import { readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import type { MessagesClient } from "../src/pipeline/extract.ts";
import { PoliteClient } from "../src/pipeline/http.ts";
import { jsonToText, pageText } from "../src/pipeline/jsonToText.ts";
import { claudeModel } from "../src/pipeline/llm.ts";
import { runAll } from "../src/pipeline/run.ts";
import { createTestDb } from "./d1shim.ts";

describe("jsonToText", () => {
  const base = "https://www.example.cz/api/content";

  it("keeps every non-empty string with its key, one object per block", () => {
    const text = jsonToText(
      {
        racing: { title: "LIQUI MOLY\nRACING DAYS", note: "Aktuální termín 16.1.2027\nSosnová", empty: "" },
        racingNews: [{ title: "Mapa trati 16.1.2027", text: "" }, { title: "HARMONOGRAM 5.12.2026", count: 3, ok: true }],
      },
      base,
    );
    expect(text).toContain("title: LIQUI MOLY\nRACING DAYS");
    expect(text).toContain("note: Aktuální termín 16.1.2027\nSosnová");
    expect(text).toContain("title: Mapa trati 16.1.2027");
    expect(text).toContain("title: HARMONOGRAM 5.12.2026");
    expect(text).not.toContain("empty:");
    expect(text).not.toContain("count");
    expect(text.split("\n\n").length).toBeGreaterThanOrEqual(3);
  });

  it("drops pictures and makes site paths absolute", () => {
    const text = jsonToText({ image: "/api/media/a.jpg", logo: "https://x.cz/l.svg?v=2", file: "/api/media/b.pdf", url: "https://forms.gle/x" }, base);
    expect(text).not.toContain(".jpg");
    expect(text).not.toContain(".svg");
    expect(text).toContain("file: https://www.example.cz/api/media/b.pdf");
    expect(text).toContain("url: https://forms.gle/x");
  });

  it("returns an empty string for nothing readable", () => {
    expect(jsonToText(null, base)).toBe("");
    expect(jsonToText([1, 2, { a: "" }], base)).toBe("");
  });
});

describe("pageText", () => {
  it("reads JSON by Content-Type or by its shape, HTML otherwise", () => {
    expect(pageText('{"note":"Aktuální termín 16.1.2027"}', "application/json; charset=utf-8", "https://x.cz/api")).toBe("note: Aktuální termín 16.1.2027");
    expect(pageText(' {"note":"16.1.2027"}', null, "https://x.cz/api")).toBe("note: 16.1.2027");
    expect(pageText("<p>Závod 16.1.2027</p>", "text/html", "https://x.cz/")).toContain("Závod 16.1.2027");
    expect(pageText("{nejde o JSON", null, "https://x.cz/")).toContain("{nejde o JSON");
  });
});

describe("JSON source (Liqui Moly Racing Days)", () => {
  const BODY = readFileSync(join(import.meta.dirname, "..", "fixtures", "semerad", "semerad-2027.json"), "utf8");

  it("sends the content API's texts to the model, without pictures", async () => {
    const { d1, raw } = createTestDb();
    raw.exec("UPDATE sources SET enabled = CASE WHEN id = 'semerad-2027' THEN 1 ELSE 0 END");
    const http = new PoliteClient({
      userAgent: "test",
      minIntervalMs: 0,
      fetcher: async (url) =>
        url.endsWith("/robots.txt")
          ? new Response("", { status: 404 })
          : new Response(BODY, { headers: { "Content-Type": "application/json" } }),
    });
    const prompts: string[] = [];
    const claude = {
      messages: {
        stream: (req: { messages: { content: { text?: string }[] }[] }) => {
          prompts.push(req.messages[0]!.content.map((c) => c.text ?? "").join("\n"));
          return { finalMessage: async () => ({ stop_reason: "end_turn", parsed_output: { events: [] }, usage: { input_tokens: 1, output_tokens: 1 } }) };
        },
      },
    } as unknown as MessagesClient;
    const [report] = await runAll({ db: d1, http, geoHttp: http, llm: claudeModel(claude, "m") });
    expect(report).toMatchObject({ source: "semerad-2027", status: "ok" });
    expect(prompts[0]).toContain("Aktuální termín 16.1.2027");
    expect(prompts[0]).toContain("Driving Kemp Kooperativa Sosnová");
    expect(prompts[0]).not.toMatch(/\.jpe?g\b/);
  });
});
