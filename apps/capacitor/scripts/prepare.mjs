#!/usr/bin/env node
// Sync shared data into www/ for "Lletres màgiques: L'aventura d'aprendre a
// escriure" (web/Capacitor).
//
// Canonical structure (what this script prefers, in order):
//   ../../shared/letters.json
//   ../../shared/glyphs.json
//   ../../shared/audio-src/<name>.mp3.b64   (base64, decoded to www/audio/)
//   ../../shared/audio/<name>.mp3           (plain mp3, copied)
// Fallbacks while the native app still owns the files (first hit wins,
// later sources never overwrite an earlier one):
//   ../../app/audio-src/<name>.mp3.b64
//   ../../app/src/main/assets/letters.json
//   ../../app/src/main/assets/glyphs.json
//   ../../app/src/main/assets/audio/<name>.mp3
//
// Missing letter audios are reported as a warning (another front may
// still be generating them), missing JSON data is a hard error.
import {
  cpSync, existsSync, mkdirSync, readdirSync, readFileSync, rmSync,
  writeFileSync,
} from "node:fs";
import { dirname, join, relative } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "..");                 // apps/capacitor
const repo = join(root, "..", "..");           // monorepo root
const shared = join(repo, "shared");
const nativeAssets = join(repo, "app", "src", "main", "assets");
const www = join(root, "www");
const rel = p => relative(repo, p);

function firstExisting(candidates, label) {
  for (const c of candidates) if (existsSync(c)) return c;
  throw new Error(
    `prepare: ${label} not found. Looked in:\n  ` +
    candidates.map(rel).join("\n  "));
}

mkdirSync(join(www, "data"), { recursive: true });
mkdirSync(join(www, "audio"), { recursive: true });
mkdirSync(join(www, "img"), { recursive: true });

const lettersSrc = firstExisting(
  [join(shared, "letters.json"), join(nativeAssets, "letters.json")],
  "letters.json");
const glyphsSrc = firstExisting(
  [join(shared, "glyphs.json"), join(nativeAssets, "glyphs.json")],
  "glyphs.json");
cpSync(lettersSrc, join(www, "data", "letters.json"));
cpSync(glyphsSrc, join(www, "data", "glyphs.json"));
const letters = JSON.parse(readFileSync(lettersSrc, "utf8"));
JSON.parse(readFileSync(glyphsSrc, "utf8")); // validate JSON early
console.log(`prepare: data from ${rel(lettersSrc)} + ${rel(glyphsSrc)}`);
// Anime guild artwork: shared/art/*.webp.b64 decoded into www/img/.
// Clean stale artwork first so removals/renames upstream do not linger,
// and skip retired names even if a stale copy remains in the repository
// until it is deleted by hand.
for (const f of readdirSync(join(www, "img")))
  if (f.endsWith(".webp") || f.endsWith(".svg")) rmSync(join(www, "img", f));
const retiredArt = new Set([
  "guild-reception", "dragon-celebration", "mission-upper", "mission-lower",
  "mission-numbers", "mission-words", "icon", "logo-kinestemas", "avatar-cat-f",
]);
const artDir = join(shared, "art");
let artCount = 0;
if (existsSync(artDir)) {
  for (const file of readdirSync(artDir).sort()) {
    if (!file.endsWith(".webp.b64")) continue;
    if (retiredArt.has(file.slice(0, -".webp.b64".length))) continue;
    const b64 = readFileSync(join(artDir, file), "utf8").replace(/\s+/g, "");
    writeFileSync(join(www, "img", file.slice(0, -".b64".length)),
      Buffer.from(b64, "base64"));
    artCount++;
  }
}
console.log(`prepare: ${artCount} artwork files into www/img/`);

// Clean stale audios so renames/removals upstream do not linger in www/.
for (const f of readdirSync(join(www, "audio")))
  if (f.endsWith(".mp3")) rmSync(join(www, "audio", f));

const audioSources = [
  { dir: join(shared, "audio-src"), kind: "b64" },
  { dir: join(shared, "audio"), kind: "mp3" },
  { dir: join(repo, "app", "audio-src"), kind: "b64" },
  { dir: join(nativeAssets, "audio"), kind: "mp3" },
];
const written = new Map(); // filename -> source dir (first wins)
for (const { dir, kind } of audioSources) {
  if (!existsSync(dir)) continue;
  for (const file of readdirSync(dir).sort()) {
    const isB64 = file.endsWith(".mp3.b64");
    const isMp3 = file.endsWith(".mp3");
    if ((kind === "b64") !== isB64 || (kind === "mp3") !== isMp3) continue;
    const out = isB64 ? file.slice(0, -".b64".length) : file;
    if (written.has(out)) continue;
    if (isB64) {
      const b64 = readFileSync(join(dir, file), "utf8").replace(/\s+/g, "");
      writeFileSync(join(www, "audio", out), Buffer.from(b64, "base64"));
    } else {
      cpSync(join(dir, file), join(www, "audio", out));
    }
    written.set(out, dir);
  }
}
const usedDirs = [...new Set(written.values())].map(rel);
console.log(
  `prepare: ${written.size} audio files into www/audio/` +
  (usedDirs.length ? ` (from ${usedDirs.join(", ")})` : ""));

// Every letter should have a Catalan and a Spanish audio (Ç is ca-only
// and Ñ es-only in the data; the app falls back across languages).
const expected = new Set();
for (const l of letters.letters || []) {
  if (l.audio_ca) expected.add(`${l.audio_ca}.mp3`);
  if (l.audio_es) expected.add(`${l.audio_es}.mp3`);
}
const missing = [...expected].filter(f => !written.has(f)).sort();
if (missing.length) {
  console.warn(
    `prepare: WARNING ${missing.length}/${expected.size} letter audios ` +
    `still missing (speaker will show a notice for those):\n  ` +
    missing.join(", "));
} else {
  console.log(`prepare: all ${expected.size} letter audios present ✔`);
}
