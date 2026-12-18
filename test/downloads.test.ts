import { describe, expect, it } from "vitest";
import { handleDownload, type DownloadBucket } from "../src/downloads.ts";

const APK = new Uint8Array([0x50, 0x4b, 0x03, 0x04, 1, 2, 3]);

/** In-memory stand-in for the R2 binding with one object. */
function fakeBucket(key: string, data: Uint8Array): DownloadBucket & { calls: string[] } {
  const calls: string[] = [];
  const meta = { key, size: data.byteLength, httpEtag: '"abc123"' };
  return {
    calls,
    head: async (k: string) => {
      calls.push(`head ${k}`);
      return (k === key ? meta : null) as unknown as R2Object | null;
    },
    get: async (k: string) => {
      calls.push(`get ${k}`);
      return (k === key ? { ...meta, body: new Blob([data]).stream() } : null) as unknown as R2ObjectBody | null;
    },
  } as DownloadBucket & { calls: string[] };
}

const req = (path: string, method = "GET") => new Request(`https://www.zavody-aut.cz${path}`, { method });

describe("/download/<name>.apk", () => {
  it("serves the APK from R2 as an attachment", async () => {
    const res = await handleDownload(req("/download/zavody-aut.apk"), fakeBucket("zavody-aut.apk", APK));
    expect(res.status).toBe(200);
    expect(res.headers.get("Content-Type")).toBe("application/vnd.android.package-archive");
    expect(res.headers.get("Content-Disposition")).toBe('attachment; filename="zavody-aut.apk"');
    expect(res.headers.get("Content-Length")).toBe(String(APK.byteLength));
    expect(res.headers.get("ETag")).toBe('"abc123"');
    expect(res.headers.get("Cache-Control")).toBe("public, max-age=14400");
    expect(new Uint8Array(await res.arrayBuffer())).toEqual(APK);
  });

  it("answers HEAD from the metadata only (the download page checks it)", async () => {
    const bucket = fakeBucket("zavody-aut.apk", APK);
    const res = await handleDownload(req("/download/zavody-aut.apk", "HEAD"), bucket);
    expect(res.status).toBe(200);
    expect(res.headers.get("Content-Length")).toBe(String(APK.byteLength));
    expect(bucket.calls).toEqual(["head zavody-aut.apk"]);
  });

  it("is 404 without the binding, without the object and for other names", async () => {
    expect((await handleDownload(req("/download/zavody-aut.apk"), undefined)).status).toBe(404);
    const bucket = fakeBucket("zavody-aut.apk", APK);
    expect((await handleDownload(req("/download/jina.apk"), bucket)).status).toBe(404);
    for (const path of ["/download/Zavody.apk", "/download/zavody-aut.zip", "/download/../secret.apk", "/download/a/b.apk", "/download/"]) {
      expect((await handleDownload(req(path), bucket)).status).toBe(404);
    }
    expect(bucket.calls).toEqual(["get jina.apk"]);
  });

  it("refuses other methods", async () => {
    expect((await handleDownload(req("/download/zavody-aut.apk", "POST"), fakeBucket("zavody-aut.apk", APK))).status).toBe(405);
  });
});
