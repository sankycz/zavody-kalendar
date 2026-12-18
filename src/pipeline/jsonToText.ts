// A source whose URL returns JSON (the content API behind a page that draws
// itself in the browser) goes to the model as text, the same way a page does.
// Generic: every string with its key, one object per block; no per-site rules.

import { htmlToText } from "./htmlToText.ts";

const PICTURE = /\.(?:jpe?g|png|gif|webp|avif|svg)(?:[?#].*)?$/i;

/** Plain text of a JSON document: "key: value" for each non-empty string, pictures left out. */
export function jsonToText(json: unknown, baseUrl: string): string {
  const blocks: string[][] = [[]];
  const walk = (value: unknown, key: string): void => {
    if (typeof value === "string") {
      const v = value.trim();
      if (!v || PICTURE.test(v)) return;
      blocks[blocks.length - 1]!.push(`${key}: ${absolute(v, baseUrl)}`);
    } else if (Array.isArray(value)) {
      for (const item of value) walk(item, key);
    } else if (value && typeof value === "object") {
      blocks.push([]);
      for (const [k, v] of Object.entries(value)) walk(v, k);
      blocks.push([]);
    }
  };
  walk(json, "");
  return blocks
    .filter((b) => b.length > 0)
    .map((b) => b.join("\n"))
    .join("\n\n");
}

/** "/api/media/x.pdf" → an address the model can copy into links. */
function absolute(value: string, baseUrl: string): string {
  if (!/^\/[^\s/]/.test(value)) return value;
  try {
    return new URL(value, baseUrl).href;
  } catch {
    return value;
  }
}

/** Text of a fetched source for the model: JSON (by Content-Type or shape) or HTML. */
export function pageText(body: string, contentType: string | null, url: string): string {
  const json = /\bjson\b/i.test(contentType ?? "") || /^\s*[[{]/.test(body) ? parseJson(body) : undefined;
  return json === undefined ? htmlToText(body, url) : jsonToText(json, url);
}

function parseJson(body: string): unknown {
  try {
    return JSON.parse(body) as unknown;
  } catch {
    return undefined;
  }
}
