// Files to download from the website (the Android app's signed APK, distributed outside
// Google Play), stored in R2 (bucket zavody-kalendar-downloads, binding DOWNLOADS).

export const DOWNLOAD_PREFIX = "/download/";

const APK_NAME = /^[a-z0-9-]+\.apk$/;
const APK_TYPE = "application/vnd.android.package-archive";

/** The part of the R2 binding the route uses. */
export type DownloadBucket = Pick<R2Bucket, "get" | "head">;

function notFound(): Response {
  return new Response("Not Found", { status: 404, headers: { "Cache-Control": "no-store" } });
}

/**
 * GET/HEAD /download/<name>.apk from R2 as an attachment. 404 for other names, a missing
 * object or a missing binding (bucket not set up yet), so the download page shows "Připravujeme".
 */
export async function handleDownload(request: Request, bucket: DownloadBucket | undefined): Promise<Response> {
  if (request.method !== "GET" && request.method !== "HEAD") {
    return new Response("Method Not Allowed", { status: 405, headers: { Allow: "GET, HEAD" } });
  }
  const name = new URL(request.url).pathname.slice(DOWNLOAD_PREFIX.length);
  if (!APK_NAME.test(name) || !bucket) return notFound();

  if (request.method === "HEAD") {
    const object = await bucket.head(name);
    return object ? new Response(null, { headers: apkHeaders(name, object) }) : notFound();
  }
  const object = await bucket.get(name);
  return object ? new Response(object.body, { headers: apkHeaders(name, object) }) : notFound();
}

function apkHeaders(name: string, object: R2Object): Headers {
  return new Headers({
    "Content-Type": APK_TYPE,
    "Content-Disposition": `attachment; filename="${name}"`,
    "Content-Length": String(object.size),
    ETag: object.httpEtag,
    "Cache-Control": "public, max-age=14400",
  });
}
