#!/usr/bin/env node
// Lightweight logic checks without a browser (npm run check).
// Imports the pure logic exported by www/app.js and exercises the
// difficulty rules, legacy-progress migration, badge non-overlap and
// glyph coverage against the real shared data (run prepare first).
import assert from "node:assert/strict";
import { createRequire } from "node:module";
import { readFileSync, existsSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "..");
const require = createRequire(import.meta.url);
const app = require(join(root, "www", "app.js"));

const dataPath = join(root, "www", "data", "letters.json");
const glyphsPath = join(root, "www", "data", "glyphs.json");
assert.ok(existsSync(dataPath) && existsSync(glyphsPath),
  "www/data missing: run `npm run prepare` first");
const DATA = JSON.parse(readFileSync(dataPath, "utf8"));
const GLYPHS = JSON.parse(readFileSync(glyphsPath, "utf8"));
app._setData(DATA, GLYPHS);

// --- difficulty: legacy progress is easy, unlock is per item/lang/profile
const legacy = app.normalizePlayer({
  id: 1, name: "Test", avatar: "🐉",
  progress: { "ca:UPPER:A": 3, "ca:UPPER:B": 2, "es:UPPER:A": 1 },
  attempts: [{ lang: "ca", mission: "UPPER", item: "A", stars: 3, epochMs: 1 }],
});
assert.equal(app.progressKey("ca", "UPPER", "A", "easy"), "ca:UPPER:A");
assert.equal(app.progressKey("ca", "UPPER", "A", "medium"), "ca:UPPER:A:medium");
assert.equal(app.starsAt(legacy, "ca", "UPPER", "A", "easy"), 3);
assert.equal(app.isUnlocked(legacy, "ca", "UPPER", "A", "medium"), true,
  "3 stars on easy unlocks medium for that item");
assert.equal(app.isUnlocked(legacy, "ca", "UPPER", "B", "medium"), false,
  "2 stars do not unlock");
assert.equal(app.isUnlocked(legacy, "es", "UPPER", "A", "medium"), false,
  "unlock does not leak across languages");
assert.equal(app.isUnlocked(legacy, "ca", "UPPER", "A", "hard"), false,
  "hard needs 3 stars on medium, not on easy");
legacy.progress[app.progressKey("ca", "UPPER", "A", "medium")] = 3;
legacy.progress[app.progressKey("ca", "UPPER", "A", "hard")] = 2;
assert.equal(app.isUnlocked(legacy, "ca", "UPPER", "A", "hard"), true);
assert.equal(app.highestUnlocked(legacy, "ca", "UPPER", "A"), "hard");
assert.equal(app.totalStars(legacy, "ca", "easy"), 5);
assert.equal(app.totalStars(legacy, "ca", "medium"), 3);
assert.equal(app.totalStars(legacy, "ca"), 10, "total sums every level");
assert.equal(legacy.level, "easy", "old profiles get a default level");

// --- letters: Ç/Ñ and accented word letters resolve to a kinestema panel
assert.equal(app.letterInfo("ç").letter, "Ç");
assert.equal(app.letterInfo("ñ").letter, "Ñ");
assert.equal(app.letterInfo("à").letter, "A");
assert.ok(app.letterInfo("Ç").audio_ca, "Ç has Catalan audio name");
assert.ok(app.letterInfo("Ñ").audio_es, "Ñ has Spanish audio name");
for (const ch of [...DATA.order_ca, ...DATA.order_es]) {
  const info = app.letterInfo(ch);
  assert.ok(info, `letterInfo ${ch}`);
  assert.ok(info.gesture_ca && info.gesture_es, `gestures ${ch}`);
  assert.ok(info.audio_ca || info.audio_es, `some audio ${ch}`);
}
assert.ok(DATA.order_ca.includes("Ç") && DATA.order_es.includes("Ñ"));

// --- glyphs + numbered badges never overlap, for every glyph
for (const [ch, strokes] of Object.entries(GLYPHS)) {
  assert.ok(strokes.length >= 1, `strokes ${ch}`);
  const badges = app.badgePositions(strokes);
  for (let i = 0; i < badges.length; i++)
    for (let j = i + 1; j < badges.length; j++) {
      const d = Math.hypot(badges[i][0] - badges[j][0], badges[i][1] - badges[j][1]);
      assert.ok(d >= 13.9, `badges overlap on ${ch}: ${d.toFixed(1)}`);
    }
  // tracing the guide itself scores 3 stars (densified like a finger
  // would); scribbling far away scores 0
  const finger = strokes.map(s => {
    const pts = [];
    for (let i = 1; i < s.length; i++)
      for (let k = 0; k < 20; k++)
        pts.push([s[i - 1][0] + (s[i][0] - s[i - 1][0]) * k / 20,
                  s[i - 1][1] + (s[i][1] - s[i - 1][1]) * k / 20]);
    pts.push(s[s.length - 1]);
    return pts;
  });
  assert.equal(app.starsForScore(app.scoreGlyph(strokes, finger)), 3, `perfect trace ${ch}`);
}
assert.equal(app.starsForScore(app.scoreGlyph(GLYPHS.A, [[[1, 1], [2, 2]]])), 0);

// --- free tracing is judged, not railed: order and direction cost a star
const densify = strokes => strokes.map(stroke => {
  const pts = [];
  for (let i = 1; i < stroke.length; i++)
    for (let k = 0; k < 20; k++)
      pts.push([stroke[i - 1][0] + (stroke[i][0] - stroke[i - 1][0]) * k / 20,
                stroke[i - 1][1] + (stroke[i][1] - stroke[i - 1][1]) * k / 20]);
  pts.push(stroke[stroke.length - 1]);
  return pts;
});
for (const ch of ["A", "H", "i", "4"]) {
  const strokes = app.glyphStrokes(ch);
  assert.equal(app.starsForScore(app.scoreGlyph(strokes, densify(strokes))), 3,
    `correct free trace ${ch}`);
  if (strokes.length > 1) {
    const wrongOrder = densify([strokes[1], strokes[0], ...strokes.slice(2)]);
    assert.equal(app.starsForScore(app.scoreGlyph(strokes, wrongOrder)), 2,
      `starting with stroke 2 costs a star on ${ch}`);
  }
  const reversed = densify(strokes.map((stroke, i) =>
    i === 0 ? [...stroke].reverse() : stroke));
  assert.equal(app.starsForScore(app.scoreGlyph(strokes, reversed)), 2,
    `reversing the first stroke costs a star on ${ch}`);
}
const shakyH = densify(GLYPHS.H).map(stroke =>
  stroke.map(([x, y], i) => [x + (i % 2 ? 2 : -2), y + (i % 3 ? 1.5 : -1.5)]));
assert.equal(app.starsForScore(app.scoreGlyph(GLYPHS.H, shakyH)), 3,
  "a shaky but correct trace still earns 3 stars");
const scribble = [[[5, 5], [95, 20], [10, 45], [95, 70], [5, 95], [95, 95]]];
assert.ok(app.starsForScore(app.scoreGlyph(GLYPHS.H, scribble)) <= 1,
  "extra scribble travel is penalised");

// --- words in both languages only use traceable glyphs
for (const lang of ["ca", "es"])
  for (const word of DATA.words[lang])
    for (const ch of word)
      assert.ok(app.glyphStrokes(ch).length >= 1, `glyph ${ch} in ${word}`);

// --- validated menu artwork is prepared into www/img
for (const art of ["menu-bg", "mission-board", "mission-paper", "hero-knight", "hero-elf", "hero-owl", "hero-dragon", "mission-type-upper", "mission-type-lower", "mission-type-numbers", "mission-type-words"])
  assert.ok(existsSync(join(root, "www", "img", `${art}.webp`)), `validated artwork ${art}`);
console.log("check: difficulty, legacy progress, Ç/Ñ, badges and free-tracing scoring OK ✔");
