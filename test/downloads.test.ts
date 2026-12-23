import { describe, expect, it } from "vitest";
import { handleDownload } from "../src/downloads.ts";

const req = (path: string, method = "GET") => new Request(`https://www.zavody-aut.cz${path}`, { method });

describe("/download/<name>.apk", () => {
  it.each(["GET", "HEAD"])("%s of the old APK link leads to the Android page", (method) => {
    const res = handleDownload(req("/download/zavody-aut.apk?v=1", method));
    expect(res.status).toBe(302);
    expect(res.headers.get("Location")).toBe("/android");
    expect(res.headers.get("Cache-Control")).toBe("no-store");
  });

  it("is 404 for other names", () => {
    for (const path of ["/download/jina.apk", "/download/zavody-aut.zip", "/download/a/b.apk", "/download/"]) {
      expect(handleDownload(req(path)).status).toBe(404);
    }
  });

  it("refuses other methods", () => {
    expect(handleDownload(req("/download/zavody-aut.apk", "POST")).status).toBe(405);
  });
});
