import { describe, expect, it } from "vitest";
import {
  ANDROID_PACKAGE,
  APP_SITE_ASSOCIATION_PATH,
  ASSET_LINKS_PATH,
  IOS_APP_ID,
  androidCertFingerprints,
  appSiteAssociation,
  assetLinks,
} from "../src/appLinks.ts";
import { canonicalUrl } from "../src/canonical.ts";

describe("apple-app-site-association", () => {
  it("links race pages to the iOS app", async () => {
    const res = appSiteAssociation();
    expect(res.headers.get("Content-Type")).toContain("application/json");
    const body = (await res.json()) as { applinks: { details: { appIDs: string[]; components: { "/": string }[] }[] } };
    expect(body.applinks.details[0]!.appIDs).toEqual([IOS_APP_ID]);
    expect(body.applinks.details[0]!.components.map((c) => c["/"])).toEqual(["/zavod/*"]);
  });

  it("is a path the canonical redirect would move on the bare domain, so it is answered before it", () => {
    expect(canonicalUrl(new URL(`https://zavody-aut.cz${APP_SITE_ASSOCIATION_PATH}`), "www.zavody-aut.cz")).not.toBeNull();
  });
});

describe("assetlinks.json", () => {
  const FP = Array.from({ length: 32 }, (_, i) => i.toString(16).padStart(2, "0").toUpperCase()).join(":");

  type Statement = { relation: string[]; target: { namespace: string; package_name: string; sha256_cert_fingerprints: string[] } };

  it("is an empty list until a signing certificate is configured", async () => {
    for (const value of [undefined, "", " , "]) {
      const res = assetLinks(value);
      expect(res.status).toBe(200);
      expect(res.headers.get("Content-Type")).toContain("application/json");
      expect(res.headers.get("Cache-Control")).toBe("public, max-age=3600");
      expect(await res.json()).toEqual([]);
    }
  });

  it("lets the Android app handle the site's links with the configured fingerprints", async () => {
    const other = FP.replace(/^00/, "FF");
    const body = (await assetLinks(`${FP}, ${other.toLowerCase()}`).json()) as Statement[];
    expect(body).toEqual([
      {
        relation: ["delegate_permission/common.handle_all_urls"],
        target: { namespace: "android_app", package_name: ANDROID_PACKAGE, sha256_cert_fingerprints: [FP, other] },
      },
    ]);
  });

  it("drops values that aren't SHA-256 fingerprints", () => {
    expect(androidCertFingerprints(`AB:CD, ${FP}, sha1`)).toEqual([FP]);
  });

  it("is answered before the canonical redirect, like the AASA", () => {
    expect(canonicalUrl(new URL(`https://zavody-aut.cz${ASSET_LINKS_PATH}`), "www.zavody-aut.cz")).not.toBeNull();
  });
});
