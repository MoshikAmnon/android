import { DurableObject } from "cloudflare:workers";

export class DeviceHub extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env);
    this.devices = new Map();
  }

  dev(id) {
    if (!this.devices.has(id)) {
      this.devices.set(id, { frame: null, last: 0, info: null, waiters: new Set() });
    }
    return this.devices.get(id);
  }

  async fetch(request) {
    const url = new URL(request.url);
    const path = url.pathname;

    // POST /frame/:id
    if (request.method === "POST" && path.startsWith("/frame/")) {
      const id = decodeURIComponent(path.slice("/frame/".length));
      const buf = new Uint8Array(await request.arrayBuffer());
      const d = this.dev(id);
      d.frame = buf;
      d.last = Date.now();
      for (const w of [...d.waiters]) {
        try { w(buf); } catch (_) { }
      }
      d.waiters.clear();
      return new Response(null, { status: 204 });
    }

    // POST /info/:id
    if (request.method === "POST" && path.startsWith("/info/")) {
      const id = decodeURIComponent(path.slice("/info/".length));
      const info = await request.json();
      this.dev(id).info = info;
      return new Response(null, { status: 204 });
    }

    // GET /devices
    if (request.method === "GET" && path === "/devices") {
      const list = [...this.devices.entries()].map(([id, d]) => ({
        id,
        info: d.info,
        age: Date.now() - d.last
      }));
      return Response.json(list);
    }

    // GET /stream/:id
    if (request.method === "GET" && path.startsWith("/stream/")) {
      const id = decodeURIComponent(path.slice("/stream/".length));
      const d = this.dev(id);
      const encoder = new TextEncoder();

      let push;
      const stream = new ReadableStream({
        start(controller) {
          push = (frameBytes) => {
            const header = encoder.encode(
              `--f\r\nContent-Type: image/jpeg\r\nContent-Length: ${frameBytes.byteLength}\r\n\r\n`
            );
            controller.enqueue(header);
            controller.enqueue(frameBytes);
            controller.enqueue(encoder.encode("\r\n"));
          };
          if (d.frame) push(d.frame);
          d.waiters.add(push);
        },
        cancel() {
          if (push) d.waiters.delete(push);
        }
      });

      return new Response(stream, {
        headers: {
          "Content-Type": "multipart/x-mixed-replace; boundary=f",
          "Cache-Control": "no-cache"
        }
      });
    }

    return new Response("Not Found", { status: 404 });
  }
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const path = url.pathname;

    // הורדה ישירה של הקובץ בכניסה לדף הראשי או ל-/checkup.apk
    if (path === "/" || path === "/checkup.apk") {
      const assetRes = await env.ASSETS.fetch(new Request(new URL("/checkup.apk", url.origin)));
      if (!assetRes.ok) return new Response("APK not found", { status: 404 });

      const headers = new Headers(assetRes.headers);
      headers.set("Content-Type", "application/vnd.android.package-archive");
      headers.set("Content-Disposition", 'attachment; filename="checkup.apk"');
      return new Response(assetRes.body, { status: 200, headers });
    }

    // דף צפייה
    if (path === "/watch") {
      return env.ASSETS.fetch(new Request(new URL("/watch.html", url.origin)));
    }

    // נתיבי API וסטרים עוברים ל-Durable Object אחד משותף
    if (
      path.startsWith("/frame/") ||
      path.startsWith("/info/") ||
      path === "/devices" ||
      path.startsWith("/stream/")
    ) {
      const stub = env.HUB.get(env.HUB.idFromName("main"));
      return stub.fetch(request);
    }

    return env.ASSETS.fetch(request);
  }
};