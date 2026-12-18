import { describe, expect, it } from "vitest";
import { entryRedirect, legacyListRedirect } from "../src/shared/routes.ts";

const seen = { landingSeen: true, standalone: false, lastList: "" };
const fresh = { landingSeen: false, standalone: false, lastList: "" };

describe("landing and calendar addresses", () => {
  it("old filter links go to the calendar", () => {
    expect(legacyListRedirect(new URL("https://x.cz/?discipline=rally&view=map"))).toBe("/kalendar?discipline=rally&view=map");
    expect(legacyListRedirect(new URL("https://x.cz/"))).toBeNull();
    expect(legacyListRedirect(new URL("https://x.cz/?fbclid=abc&utm_source=ig"))).toBeNull();
    expect(legacyListRedirect(new URL("https://x.cz/?uvod&discipline=rally"))).toBeNull();
    expect(legacyListRedirect(new URL("https://x.cz/zavod/" + "a".repeat(32) + "?x=1"))).toBeNull();
  });

  it("landing once, then the calendar", () => {
    expect(entryRedirect("/", "", fresh)).toBeNull();
    expect(entryRedirect("/", "", seen)).toBe("/kalendar");
    expect(entryRedirect("/", "", { ...seen, lastList: "discipline=rally" })).toBe("/kalendar?discipline=rally");
    expect(entryRedirect("/", "", { ...fresh, standalone: true })).toBe("/kalendar");
    expect(entryRedirect("/", "?uvod", seen)).toBeNull();
    expect(entryRedirect("/", "?fbclid=1", fresh)).toBeNull();
    expect(entryRedirect("/", "?q=", fresh)).toBe("/kalendar?q=");
    expect(entryRedirect("/kalendar", "", fresh)).toBeNull();
    expect(entryRedirect("/kalendar", "", { ...fresh, lastList: "view=map" })).toBe("/kalendar?view=map");
    expect(entryRedirect("/kalendar", "?q=", { ...fresh, lastList: "view=map" })).toBeNull();
  });
});
