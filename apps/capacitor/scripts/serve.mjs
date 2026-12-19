#!/usr/bin/env node
// Tiny dependency-free static server for www/ (npm run serve).
// The app loads data with fetch(), so file:// does not work; any static
// server over www/ after `npm run prepare` is equivalent.
// Binds to 127.0.0.1 only: this is a local development server, not
// something to expose on the network.
import { createServer } from "node:http";
import { readFile } from "node:fs/promises";
import { dirname, extname, join, normalize, sep } from "node:path";
import { fileURLToPath } from "node:url";

const www = join(dirname(fileURLToPath(import.meta.url)), "..", "www");
const port = Number(process.env.PORT || 8080);
const MIME = {
  ".html": "text/html; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".mp3": "audio/mpeg",
  ".svg": "image/svg+xml",
  ".png": "image/png",
  ".ico": "image/x-icon",
};

createServer(async (req, res) => {
  try {
    let path = decodeURIComponent(new URL(req.url, "http://x").pathname);
    if (path === "/") path = "/index.html";
    const file = normalize(join(www, path));
    // Require the separator so a sibling like "www-algo" cannot pass
    // a plain startsWith(www) check.
    if (file !== www && !file.startsWith(www + sep)) {
      throw new Error("outside www");
    }
    const body = await readFile(file);
    res.writeHead(200, {
      "Content-Type": MIME[extname(file)] || "application/octet-stream",
      "Cache-Control": "no-cache",
      "X-Content-Type-Options": "nosniff",
    });
    res.end(body);
  } catch (e) {
    res.writeHead(404, {
      "Content-Type": "text/plain",
      "X-Content-Type-Options": "nosniff",
    });
    res.end("not found");
  }
}).listen(port, "127.0.0.1", () =>
  console.log(`Lletres màgiques: L'aventura d'aprendre a escriure → http://127.0.0.1:${port}`));
