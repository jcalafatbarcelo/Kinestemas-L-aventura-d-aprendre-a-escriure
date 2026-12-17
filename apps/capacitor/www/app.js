"use strict";
/* Kinestemas web/Capacitor version. Same data as the native Kotlin app:
   data/letters.json + data/glyphs.json (synced from ../../shared by
   scripts/prepare.mjs) and audio/*.mp3 decoded from the shared base64.
   Profiles/progress live in localStorage; no network, no accounts. */

const $ = (sel, el = document) => el.querySelector(sel);
const app = typeof document !== "undefined" ? $("#app") : null;
const AVATARS = ["dragon-m","dragon-f","fox-m","fox-f","owl","cat-f","catbad-m","cat2-f","dog-m","dog-f","eagle-m","eagle-f","rabbit-f","bear","penguin","unicorn","knight-m","knight-f","wizard-m","wizard-f","elf-m","elf-f","pirate-m","pirate-f"];
const avatarId=a=>({"🐉":"dragon-m","🦊":"fox-m","🐱":"cat-f","🦉":"owl","🦄":"unicorn"}[a]||(AVATARS.includes(a)?a:"dragon-m"));
const avatarImg=(a,cls="avatar-img")=>`<img class="${cls}" src="img/avatar-${avatarId(a)}.webp" alt="">`;
const AVATAR_PALETTES={fox:["#e07b2a","#fbe3c8","#9a4e12"],dragon:["#1f9e8e","#d3f0e8","#14665c"],cat:["#8e5aa8","#ebdff5","#5e3a73"],catbad:["#8e5aa8","#ebdff5","#5e3a73"],cat2:["#8e5aa8","#ebdff5","#5e3a73"],dog:["#b07a3f","#f3e2c8","#75501f"],owl:["#7a6aa8","#e4def5","#4e4370"],eagle:["#7a6aa8","#e4def5","#4e4370"],rabbit:["#d96c9e","#fbe0ec","#96456b"],unicorn:["#d96c9e","#fbe0ec","#96456b"],bear:["#9a6a42","#f0dfc9","#66452a"],penguin:["#3e7fa8","#d8ebf5","#28536e"],knight:["#c24e3a","#f9dcd4","#82301f"],wizard:["#3e8e4f","#ddf0df","#2e6b3a"],elf:["#3e8e4f","#ddf0df","#2e6b3a"],pirate:["#b03a48","#f7d9dc","#75262f"]};
const avatarStyle=a=>{const c=AVATAR_PALETTES[avatarId(a).split("-")[0]]||["#d9a441","#fff3d6","#7a4e24"];return `--acc:${c[0]};--soft:${c[1]};--deep:${c[2]}`};
const sliderArrowSvg=left=>`<svg width="26" height="26" viewBox="0 0 26 26" aria-hidden="true"><path d="${left?"M20 3L6 13l14 10z":"M6 3l14 10L6 23z"}" fill="#fff3d6" stroke="#5e3a17" stroke-width="2" stroke-linejoin="round"/></svg>`;
const DIR_COLORS = { down: "#1565c0", right: "#2e9e4f", diagonal: "#8e44ad", curve: "#d32f2f", detail: "#f06292" };

/* Difficulty levels, approved rules:
   - easy   🌱 numbered circles + direction arrows
   - medium ⚔️ numbered circles, no arrows
   - hard   🐉 no arrows and no numbered circles
   The aids only teach the order: tracing is free, with no guide star or
   rail while playing. Medium unlocks per challenge/profile/language with
   3 stars on easy, hard with 3 stars on medium. Each level keeps its own
   best stars, while every attempt is recorded with its real stars. */
const LEVELS = ["easy", "medium", "hard"];
const LEVEL_ICONS = { easy: "🌱", medium: "⚔️", hard: "🐉" };
const levelName = lv => ({
  easy: t("Fàcil", "Fácil"), medium: t("Mitjà", "Medio"), hard: t("Difícil", "Difícil"),
}[lv]);

/* localStorage may be unavailable (Node tests, odd webviews): fall back to
   an in-memory store so the pure logic stays importable and testable. */
const store = (() => {
  try {
    if (typeof localStorage !== "undefined") {
      localStorage.getItem("kinestemas.probe");
      return localStorage;
    }
  } catch (e) { /* fall through */ }
  const mem = new Map();
  return {
    getItem: k => (mem.has(k) ? mem.get(k) : null),
    setItem: (k, v) => mem.set(k, String(v)),
  };
})();

let DATA = null;      // letters.json
let GLYPHS = null;    // glyphs.json
let lang = store.getItem("kinestemas.lang") || "ca";
let players = [];
try { players = JSON.parse(store.getItem("kinestemas.players") || "[]"); } catch (e) { players = []; }
if (!Array.isArray(players)) players = [];
players = players.map(normalizePlayer).filter(Boolean);
let currentId = Number(store.getItem("kinestemas.current") || -1);

/* Old saves have progress keys "lang:MISSION:item" and attempts without a
   level: those are the easy level and are kept exactly as they are. */
function normalizePlayer(p) {
  if (!p || typeof p !== "object" || p.id == null) return null;
  p.name = String(p.name || "?");
  p.avatar = avatarId(p.avatar);
  if (!p.progress || typeof p.progress !== "object") p.progress = {};
  if (!Array.isArray(p.attempts)) p.attempts = [];
  if (!LEVELS.includes(p.level)) p.level = "easy";
  return p;
}
let screen = { name: players.some(p => p.id === currentId) ? "home" : "profiles" };

const t = (ca, es) => (lang === "ca" ? ca : es);
const player = () => players.find(p => p.id === currentId) || null;
function persist() {
  store.setItem("kinestemas.players", JSON.stringify(players));
  store.setItem("kinestemas.current", String(currentId));
  store.setItem("kinestemas.lang", lang);
}
function esc(s) {
  return String(s).replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}
function totalStars(p, lg, level = null) {
  return Object.entries(p.progress)
    .filter(([k]) => k.startsWith(lg + ":"))
    .filter(([k]) => level === null || keyLevel(k) === level)
    .reduce((a, [, v]) => a + (Number(v) || 0), 0);
}
/* Easy keeps the legacy key without suffix, so progress saved before
   difficulty existed is preserved as easy. Medium/hard add ":level". */
function progressKey(lg, mission, item, level = "easy") {
  return level === "easy"
    ? `${lg}:${mission}:${item}`
    : `${lg}:${mission}:${item}:${level}`;
}
function keyLevel(key) {
  const last = key.split(":").pop();
  return LEVELS.includes(last) && last !== "easy" ? last : "easy";
}
function starsAt(p, lg, mission, item, level = "easy") {
  return Number(p.progress[progressKey(lg, mission, item, level)]) || 0;
}
function starsFor(p, mission, item, level = "easy") {
  return starsAt(p, lang, mission, item, level);
}
/* Unlock is per challenge + profile + language: 3 stars on the previous
   level of this very item. Easy is always open. */
function isUnlocked(p, lg, mission, item, level) {
  const i = LEVELS.indexOf(level);
  if (i <= 0) return true;
  return starsAt(p, lg, mission, item, LEVELS[i - 1]) >= 3;
}
function highestUnlocked(p, lg, mission, item) {
  let best = "easy";
  for (const lv of LEVELS) if (isUnlocked(p, lg, mission, item, lv)) best = lv;
  return best;
}
function order() { return lang === "ca" ? DATA.order_ca : DATA.order_es; }
function letterInfo(ch) {
  const upper = ch.toUpperCase();
  const base = { À: "A", Á: "A", È: "E", É: "E", Ì: "I", Í: "I", Ò: "O", Ó: "O", Ù: "U", Ú: "U", Ü: "U", Ï: "I" }[upper] || upper;
  return DATA.letters.find(l => l.letter === base) || null;
}
function missionItems(mission) {
  if (mission === "UPPER") return order();
  if (mission === "LOWER") return order().map(s => s.toLowerCase());
  if (mission === "NUMBERS") return "0123456789".split("");
  return DATA.words[lang];
}
function missionSubtitle(mission) {
  return {
    UPPER: "O I A U E...", LOWER: "o i a u e...", NUMBERS: "0 1 2 3...",
    WORDS: t("gat, drac, lluna...", "gato, dragón, luna..."),
  }[mission];
}
function groupSubtitle(g) {
  return {
    vocales: t("sons llargs", "sonidos largos"),
    continuos: t("es poden allargar", "se pueden alargar"),
    forzados: t("surten amb força", "salen con fuerza"),
    breves: t("surten de cop", "salen de golpe"),
    especiales: t("sense so propi", "sin sonido propio"),
  }[g] || "";
}
function groupTitle(g) {
  return {
    vocales: t("Vocals", "Vocales"), continuos: t("Continuus", "Continuos"),
    forzados: t("Forçats", "Forzados"), breves: t("Breus", "Breves"),
    especiales: t("Especials", "Especiales"),
  }[g] || g;
}
function missionStats(p, mission) {
  const items = missionItems(mission);
  const done = items.filter(it => LEVELS.some(lv => starsFor(p, mission, it, lv) > 0)).length;
  const best = items.reduce((a, it) =>
    a + Math.max(...LEVELS.map(lv => starsFor(p, mission, it, lv))), 0);
  const filled = items.length ? Math.min(3, Math.round(best / items.length)) : 0;
  const diamonds = LEVELS.filter(lv =>
    items.some(it => starsFor(p, mission, it, lv) >= 3)).length;
  return { items, done, filled, diamonds };
}
function groupLabel(g) {
  return {
    vocales: t("Vocals", "Vocales"),
    continuos: t("Sons continus", "Sonidos continuos"),
    forzados: t("Sons forçats", "Sonidos forzados"),
    breves: t("Sons breus", "Sonidos breves"),
    especiales: t("Especials", "Especiales"),
  }[g] || g;
}

/* ---------------- glyph geometry (mirrors Glyphs.kt) ---------------- */
function glyphStrokes(ch) {
  if (GLYPHS[ch]) return GLYPHS[ch];
  const accents = { à: "a", á: "a", è: "e", é: "e", ì: "i", í: "i", ò: "o", ó: "o", ù: "u", ú: "u", ü: "u", ï: "i" };
  if (accents[ch]) {
    const grave = "àèìòù".includes(ch);
    return [...GLYPHS[accents[ch]], grave ? [[42, 6], [58, 16]] : [[58, 6], [42, 16]]];
  }
  return GLYPHS[ch.toUpperCase()] || [[[50, 15], [50, 85]]];
}
function pathLength(stroke) {
  let total = 0;
  for (let i = 1; i < stroke.length; i++)
    total += Math.hypot(stroke[i][0] - stroke[i - 1][0], stroke[i][1] - stroke[i - 1][1]);
  return total;
}
function sample(stroke, count) {
  if (stroke.length < 2 || count < 2) return stroke;
  const total = pathLength(stroke);
  if (!total) return Array.from({ length: count }, () => stroke[0]);
  const out = [];
  let seg = 1, segStart = 0;
  let segLen = Math.hypot(stroke[1][0] - stroke[0][0], stroke[1][1] - stroke[0][1]);
  for (let i = 0; i < count; i++) {
    const d = (total * i) / (count - 1);
    while (seg < stroke.length - 1 && segStart + segLen < d) {
      segStart += segLen; seg++;
      segLen = Math.hypot(stroke[seg][0] - stroke[seg - 1][0], stroke[seg][1] - stroke[seg - 1][1]);
    }
    const k = segLen ? Math.min(1, Math.max(0, (d - segStart) / segLen)) : 0;
    out.push([
      stroke[seg - 1][0] + (stroke[seg][0] - stroke[seg - 1][0]) * k,
      stroke[seg - 1][1] + (stroke[seg][1] - stroke[seg - 1][1]) * k,
    ]);
  }
  return out;
}
function direction(stroke) {
  if (stroke.length < 2) return "detail";
  const dx = stroke[stroke.length - 1][0] - stroke[0][0];
  const dy = stroke[stroke.length - 1][1] - stroke[0][1];
  const len = pathLength(stroke);
  const straight = Math.hypot(dx, dy);
  if (len > 1.45 * straight && len > 40) return "curve";
  if (len < 26) return "detail";
  if (dy > 18 && Math.abs(dy) > 1.8 * Math.abs(dx)) return "down";
  if (dx > 18 && Math.abs(dx) > 1.8 * Math.abs(dy)) return "right";
  return "diagonal";
}
function badgePositions(strokes) {
  const pts = strokes.map(s => [...s[0]]);
  for (let iter = 0; iter < 60; iter++) {
    for (let i = 0; i < pts.length; i++) {
      for (let j = i + 1; j < pts.length; j++) {
        const dx = pts[j][0] - pts[i][0], dy = pts[j][1] - pts[i][1];
        const d = Math.hypot(dx, dy);
        if (d < 16) {
          const push = (16 - d) / 2 + 0.1;
          const ux = d < 0.01 ? 1 : dx / d, uy = d < 0.01 ? 0 : dy / d;
          pts[i] = [clamp(pts[i][0] - ux * push, 8, 92), clamp(pts[i][1] - uy * push, 8, 92)];
          pts[j] = [clamp(pts[j][0] + ux * push, 8, 92), clamp(pts[j][1] + uy * push, 8, 92)];
        }
      }
    }
  }
  return pts;
}
const clamp = (v, a, b) => Math.min(b, Math.max(a, v));

/* Free-tracing score. The child's real ink is judged after the attempt:
   closeness/coverage, stroke order, stroke direction and extra travel.
   Points are resampled by arc length, so drawing slowly, stopping at the
   end of a stroke or continuing well into the next one is never punished
   merely for producing more pointer events. Starting with stroke 2 or
   reversing a stroke costs a star even when the geometry is perfect. */
function resampleStroke(stroke, spacing = 3) {
  if (!stroke.length) return [];
  if (stroke.length === 1) return [stroke[0]];
  return sample(stroke, Math.max(2, Math.round(pathLength(stroke) / spacing) + 1));
}
function scoreGlyph(strokes, userStrokes) {
  const cleanUser = userStrokes.filter(s => s && s.length);
  const rawUserPts = cleanUser.flat();
  const userLength = cleanUser.reduce((a, s) => a + pathLength(s), 0);
  const targetLength = strokes.reduce((a, s) => a + pathLength(s), 0);
  if (rawUserPts.length < 8 || userLength < 8 || !targetLength) return 0;

  const targetSamples = strokes.map(s =>
    sample(s, Math.max(8, Math.round(pathLength(s) / 3))));
  const userSamples = cleanUser.map(s => resampleStroke(s));
  const targetPts = targetSamples.flat();
  const userPts = userSamples.flat();
  const nearest = (p, pts) => Math.min(...pts.map(q => Math.hypot(p[0] - q[0], p[1] - q[1])));
  const coverage = targetPts.filter(p => nearest(p, userPts) <= 10).length / targetPts.length;
  const precision = userPts.filter(p => nearest(p, targetPts) <= 11).length / userPts.length;
  let score = 0.62 * coverage + 0.38 * precision;

  // Match each performed stroke to at most one guide stroke, best first.
  // This preserves the order in which the child actually drew them.
  const pairs = [];
  strokes.forEach((target, targetIndex) => {
    cleanUser.forEach((user, userIndex) => {
      const tPts = targetSamples[targetIndex];
      const uPts = userSamples[userIndex];
      const cov = tPts.filter(p => nearest(p, uPts) <= 10).length / tPts.length;
      const prec = uPts.filter(p => nearest(p, tPts) <= 11).length / uPts.length;
      const quality = 0.55 * cov + 0.45 * prec;
      if (quality < 0.30) return;
      const forward = Math.hypot(user[0][0] - target[0][0], user[0][1] - target[0][1]) +
        Math.hypot(user[user.length - 1][0] - target[target.length - 1][0],
          user[user.length - 1][1] - target[target.length - 1][1]);
      const backward = Math.hypot(user[0][0] - target[target.length - 1][0],
          user[0][1] - target[target.length - 1][1]) +
        Math.hypot(user[user.length - 1][0] - target[0][0],
          user[user.length - 1][1] - target[0][1]);
      const userDisplacement = Math.hypot(
        user[user.length - 1][0] - user[0][0],
        user[user.length - 1][1] - user[0][1]);
      const reversed = pathLength(target) >= 15 && userDisplacement >= 10 &&
        backward + 8 < forward;
      pairs.push({ targetIndex, userIndex, quality, reversed });
    });
  });
  pairs.sort((a, b) => b.quality - a.quality);
  const usedTargets = new Set();
  const usedUsers = new Set();
  const matched = [];
  for (const pair of pairs) {
    if (usedTargets.has(pair.targetIndex) || usedUsers.has(pair.userIndex)) continue;
    usedTargets.add(pair.targetIndex);
    usedUsers.add(pair.userIndex);
    matched.push(pair);
  }
  matched.sort((a, b) => a.userIndex - b.userIndex);

  let inversions = 0;
  let orderPairs = 0;
  for (let i = 0; i < matched.length; i++) {
    for (let j = i + 1; j < matched.length; j++) {
      orderPairs++;
      if (matched[i].targetIndex > matched[j].targetIndex) inversions++;
    }
  }
  if (inversions) score -= 0.22 + 0.04 * (inversions / Math.max(1, orderPairs));

  const reversedLength = matched
    .filter(p => p.reversed)
    .reduce((a, p) => a + pathLength(strokes[p.targetIndex]), 0);
  if (reversedLength) score -= 0.22 + 0.08 * (reversedLength / targetLength);

  const unmatchedLength = cleanUser
    .filter((_, i) => !usedUsers.has(i))
    .reduce((a, s) => a + pathLength(s), 0);
  score -= 0.18 * (unmatchedLength / Math.max(1, userLength));

  const extraRatio = userLength / targetLength;
  if (extraRatio > 1.35) score -= Math.min(0.25, (extraRatio - 1.35) * 0.25);
  return clamp(score, 0, 1);
}
const starsForScore = s => (s >= 0.8 ? 3 : s >= 0.6 ? 2 : s >= 0.4 ? 1 : 0);


const HAND={O:"👌",I:"☝️",A:"🖐️",U:"🤏",E:"🫲",M:"✋",S:"🐍",F:"🖐️",L:"☝️",N:"👃","Ç":"🪝","Ñ":"🌊",B:"🖐️",D:"👉",G:"✋",V:"🫳",Z:"🫨",J:"☝️",P:"✊",T:"👇",C:"🖐️",K:"✌️",Q:"👌",R:"🫨",H:"👻",X:"🤞",Y:"✌️",W:"🌊"};
const handEmoji=item=>HAND[String(item).toUpperCase()]||"✋";
function shieldSvg(level,size=26){
 if(level==="medium"||level==="hard")return `<img class="shield-icon" width="${size}" height="${size}" style="object-fit:contain" src="img/shield-${level}.webp" alt="">`;
 const c={easy:["#c68a4a","#7a4e24"],medium:["#d9a441","#8a5a12"],hard:["#b8c4ce","#5e6b76"]}[level]||["#d9a441","#8a5a12"];
 const extra=level==="easy"?'<path d="M15 6v26M25 6v26" stroke="#7a4e2488" stroke-width="2"/>':level==="hard"?'<path d="M20 7l11 4v10c0 7-5 11-11 14C14 32 9 28 9 21V11z" fill="none" stroke="#5e6b76" stroke-width="2"/><circle cx="20" cy="20" r="5" fill="#3e9bc4"/><circle cx="8" cy="10" r="2" fill="#5e6b76"/><circle cx="32" cy="10" r="2" fill="#5e6b76"/>':'<path d="M20 7l11 4v10c0 7-5 11-11 14C14 32 9 28 9 21V11z" fill="none" stroke="#8a5a12" stroke-width="2"/><circle cx="20" cy="20" r="3.5" fill="#8a5a12"/>';
 return `<svg class="shield-icon" width="${size}" height="${size}" viewBox="0 0 40 40" aria-hidden="true"><defs><linearGradient id="sg${level}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="${c[0]}" stop-opacity=".7"/><stop offset="1" stop-color="${c[0]}"/></linearGradient></defs><path d="M20 2l15 5v14c0 9-7 14-15 17C12 35 5 30 5 21V7z" fill="url(#sg${level})" stroke="${c[1]}" stroke-width="2.5"/>${extra}</svg>`;
}
const backArrowSvg='<svg width="42" height="42" viewBox="0 0 48 48" aria-hidden="true"><path d="M4 24L22 7v9h22v16H22v9z" fill="#8a5a2b"/><path d="M10 24l11-10v7h17v6H21v7z" fill="#fff3d6"/></svg>';
const starsSvg=(filled,size=18)=>[0,1,2].map(i=>`<svg width="${size}" height="${size}" viewBox="0 0 24 24"><path d="M12 2l2.9 6.3 6.9.8-5.1 4.7 1.4 6.8L12 17.2 5.9 20.6l1.4-6.8L2.2 9.1l6.9-.8z" fill="${i<filled?"#f2a93b":"#e5d9bd"}" stroke="${i<filled?"#b97a00":"#cbbd96"}" stroke-width="1.2"/></svg>`).join("");

/* ---------------- screens ---------------- */
function render() {
  ({ profiles: renderProfiles, home: renderHome, grid: renderGrid,
     trace: renderTrace, history: renderHistory, about: renderAbout }[screen.name])();
}
function go(name, extra = {}) { screen = { name, ...extra }; render(); window.scrollTo(0, 0); }

let profileStart=0;
function renderProfiles() {
  const attempts=p=>(p.attempts||[]).length;
  const maxStart=Math.max(0,players.length-2);
  profileStart=Math.min(Math.max(0,profileStart),maxStart); // no loop
  const card=p=>`
      <article class="reception-card" data-pick="${p.id}" style="${avatarStyle(p.avatar)}">
        <span class="reception-avatar-wrap">${avatarImg(p.avatar,"reception-avatar")}</span>
        <strong>${esc(p.name)}</strong>
        <span class="reception-stars">★ ${totalStars(p,"ca")+totalStars(p,"es")} ${t("estrelles","estrellas")}</span>
        <small>${attempts(p)} ${t("reptes fets","retos hechos")}</small>
        <button class="play-btn">${t("Jugar ▶","Jugar ▶")}</button>
        <span class="reception-actions"><button data-edit="${p.id}" aria-label="edit">✏️</button><button data-del="${p.id}" aria-label="delete">🗑️</button></span>
      </article>`;
  app.innerHTML = `
  <section class="reception-full">
    <div class="reception-logo"><img class="logo-img" src="img/logo-kinestemas.webp" alt="Lletres màgiques"></div>
    <div class="reception-bottom">
    <section class="reception-slider">
      <div class="reception-viewport"><div class="reception-track ${players.length<=2?"few":""}" style="--start:${profileStart}">
      ${players.map(card).join("")}
      </div></div>
      ${players.length>2?`<button class="slider-arrow prev" id="prof-prev" aria-label="previous" ${profileStart===0?"disabled":""}><img src="img/btn-arrow-left.webp" alt=""></button>
      <button class="slider-arrow next" id="prof-next" aria-label="next" ${profileStart>=maxStart?"disabled":""}><img src="img/btn-arrow-right.webp" alt=""></button>`:""}
    </section>
    <article class="reception-card new-card" id="new-player">
        <span class="new-plus">+</span><span class="new-text"><strong>${t("Nou jugador","Nuevo jugador")}</strong>
        <small>📜 ${t("Crea el teu heroi","Crea tu héroe")}</small></span>
    </article>
    </div>
  </section>`;
  const prev=$("#prof-prev"),next=$("#prof-next");
  const slide=d=>{profileStart=Math.min(maxStart,Math.max(0,profileStart+d));
    const track=app.querySelector(".reception-track");if(track)track.style.setProperty("--start",profileStart);
    if(prev)prev.disabled=profileStart===0;if(next)next.disabled=profileStart>=maxStart;};
  if(prev)prev.addEventListener("click",()=>slide(-1));
  if(next)next.addEventListener("click",()=>slide(1));
  app.querySelectorAll("[data-pick]").forEach(el=>el.addEventListener("click",e=>{
    if(e.target.closest("[data-edit],[data-del]"))return;
    currentId=Number(el.dataset.pick);persist();go("home");
  }));
  app.querySelectorAll("[data-edit]").forEach(el=>el.addEventListener("click",()=>playerDialog(players.find(p=>p.id==el.dataset.edit))));
  app.querySelectorAll("[data-del]").forEach(el=>el.addEventListener("click",()=>{
    const victim=players.find(p=>p.id==el.dataset.del);
    if(victim&&!confirm(t(`Segur que vols esborrar ${victim.name} i les seves estrelles?`,`¿Seguro que quieres borrar a ${victim.name} y sus estrellas?`)))return;
    players=players.filter(p=>p.id!=el.dataset.del);if(currentId==el.dataset.del)currentId=-1;persist();render();
  }));
  $("#new-player").addEventListener("click",()=>playerDialog(null));
  if(!players.length)playerDialog(null);
}

function playerDialog(existing) {
  let avatar = existing ? avatarId(existing.avatar) : AVATARS[0];
  const back = document.createElement("div");
  back.className = "dialog-back";
  back.innerHTML = `
    <div class="sheet dialog">
      <h2>${existing ? t("Editar jugador", "Editar jugador") : t("Nou jugador", "Nuevo jugador")}</h2>
      <input type="text" id="p-name" placeholder="${t("Nom", "Nombre")}"
             value="${existing ? esc(existing.name) : ""}" maxlength="24">
      <div class="avatar-pick">
        ${AVATARS.map(a => `<button data-avatar="${a}" class="${a === avatar ? "on" : ""}">${avatarImg(a)}</button>`).join("")}
      </div>
      <div class="row">
        <button class="btn secondary" id="p-cancel" style="flex:1">${t("Cancel·la", "Cancelar")}</button>
        <button class="btn" id="p-save" style="flex:1">💾 ${t("Desa", "Guardar")}</button>
      </div>
    </div>`;
  document.body.appendChild(back);
  back.querySelectorAll("[data-avatar]").forEach(b =>
    b.addEventListener("click", () => {
      avatar = b.dataset.avatar;
      back.querySelectorAll("[data-avatar]").forEach(x => x.classList.toggle("on", x === b));
    }));
  $("#p-cancel", back).addEventListener("click", () => back.remove());
  $("#p-save", back).addEventListener("click", () => {
    const name = $("#p-name", back).value.trim();
    if (!name) return;
    if (existing) { existing.name = name; existing.avatar = avatar; }
    else {
      const p = { id: Date.now(), name, avatar, progress: {}, attempts: [], level: "easy" };
      players.push(p); currentId = p.id;
    }
    persist(); back.remove();
    if (existing) render(); else go("home");
  });
  $("#p-name", back).focus();
}

function renderHome() {
  const p = player();
  if (!p) return go("profiles");
  const missions = [
    ["UPPER", "A", t("Majúscules", "Mayúsculas")],
    ["LOWER", "a", t("Minúscules", "Minúsculas")],
    ["NUMBERS", "3", t("Números", "Números")],
    ["WORDS", "🐉", t("Paraules", "Palabras")],
  ];
  app.innerHTML = `
    <div class="home-top">
      <div class="lang-pill" role="group">
        <button class="${lang === "ca" ? "on" : ""}" data-lang="ca">Català</button>
        <button class="${lang === "es" ? "on" : ""}" data-lang="es">Español</button>
      </div>
      <div class="stars-pill">★ ${totalStars(p, lang)}</div>
      <button class="bell-btn" id="about" aria-label="about">🔔</button>
    </div>
    <div class="playing-row">
      <button class="playing-card" id="profiles">
        <span class="playing-avatar">${avatarImg(p.avatar)}</span>
        <span class="playing-text"><small>${t("JUGANT ARA", "JUGANDO AHORA")}</small><strong>${esc(p.name)}</strong></span>
        <span class="swap">⇄</span>
      </button>
      <button class="history-card" id="history"><span>📜</span><strong>${t("La meva<br>història", "Mi<br>historia")}</strong></button>
    </div>
    <section class="guild-card">
      <img class="guild-hero" src="img/guild-hero.webp" alt="">
      <div class="guild-greeting"><h1>${t("Hola, aventurer!", "¡Hola, aventurero!")}</h1>
      <p>${t("Tria una missió i traça amb el dit", "Elige una misión y traza con el dedo")}</p></div>
    </section>
    <section class="board">
      <div class="board-title"><span class="board-pin"></span>${t("Taulell de missions", "Tablón de misiones")}</div>
      <div class="mission-grid">
      ${missions.map(([m, badge, name]) => {
        const { items, done, filled, diamonds } = missionStats(p, m);
        return `<button class="sheet mission mission-${m.toLowerCase()}" data-mission="${m}">
          <span class="mission-art"><img src="img/${{UPPER:"hero-knight",LOWER:"hero-elf",NUMBERS:"hero-owl",WORDS:"hero-dragon"}[m]}.webp" alt=""><span class="mission-badge">${badge}</span></span>
          <span class="name">${name}</span>
          <span class="mission-subtitle">${missionSubtitle(m)}</span>
          <span class="reward">${starsSvg(filled,17)}
            <span class="diamonds">${"◆".repeat(diamonds)}${"◇".repeat(3 - diamonds)}</span></span>
          <span class="progress-row"><span class="progress-bar"><span style="width:${items.length ? Math.round(done / items.length * 100) : 0}%"></span></span>
          <span class="mission-progress">${done}/${items.length}</span></span>
        </button>`;
      }).join("")}
      </div>
    </section>
    <p style="text-align:center"><button class="reset-link" id="reset">${t("Tornar a començar", "Volver a empezar")}</button></p>
    <p style="text-align:center"><button class="chip" id="about2">ℹ️ ${t("Sobre l'app i llicències", "Sobre la app y licencias")}</button></p>`;
  app.querySelectorAll("[data-lang]").forEach(b =>
    b.addEventListener("click", () => { lang = b.dataset.lang; persist(); render(); }));
  app.querySelectorAll("[data-mission]").forEach(b =>
    b.addEventListener("click", () => go("grid", { mission: b.dataset.mission })));
  $("#profiles").addEventListener("click", () => go("profiles"));
  $("#history").addEventListener("click", () => go("history"));
  $("#about").addEventListener("click", () => go("about"));
  $("#about2").addEventListener("click", () => go("about"));
  $("#reset").addEventListener("click", () => {
    if (!confirm(t(
      `Tornar a començar? S'esborraran les estrelles i l'historial d'aquest idioma per a ${p.name}.`,
      `¿Volver a empezar? Se borrarán las estrellas y el historial de este idioma para ${p.name}.`))) return;
    Object.keys(p.progress).forEach(k => { if (k.startsWith(lang + ":")) delete p.progress[k]; });
    p.attempts = p.attempts.filter(a => a.lang !== lang);
    persist(); render();
  });
}

function gridCard(p, mission, item) {
  const info = letterInfo(item);
  const best = Math.max(...LEVELS.map(lv => starsFor(p, mission, item, lv)));
  const badge = LEVELS.indexOf(highestUnlocked(p, lang, mission, item)) + 1;
  const glyph = mission === "WORDS"
    ? `<span class="glyph word-glyph">${esc(item)}</span>`
    : `<canvas class="coloured-glyph" data-glyph="${esc(item)}" width="140" height="140" aria-label="${esc(item)}"></canvas>`;
  return `<button class="slot tile" data-item="${esc(item)}">
    ${glyph}
    ${info && mission !== "WORDS" ? `<span class="gesture-sound">${handEmoji(item)} ${esc(info.sound || "—")}</span>` : ""}
    <span class="tile-bottom">
      <span class="tile-stars">${starsSvg(best,17)}</span>
      <span class="level-badge">${shieldSvg(LEVELS[badge-1],25)}</span>
    </span>
  </button>`;
}
function drawColouredGlyphs() {
  app.querySelectorAll("canvas.coloured-glyph").forEach(canvas => {
    const ctx = canvas.getContext("2d");
    const scale = canvas.width / 100;
    const strokes = [...canvas.dataset.glyph].flatMap(ch => glyphStrokes(ch));
    strokes.forEach(stroke => {
      ctx.strokeStyle = DIR_COLORS[direction(stroke)];
      ctx.lineWidth = 7 * scale; ctx.lineCap = "round"; ctx.lineJoin = "round";
      ctx.beginPath();
      stroke.forEach((pt, i) => i ? ctx.lineTo(pt[0] * scale, pt[1] * scale)
        : ctx.moveTo(pt[0] * scale, pt[1] * scale));
      ctx.stroke();
    });
  });
}
function renderGrid() {
  const p = player();
  if (!p) return go("profiles");
  const mission = screen.mission;
  const titles = {
    UPPER: t("Majúscules", "Mayúsculas"), LOWER: t("Minúscules", "Minúsculas"),
    NUMBERS: t("Números", "Números"), WORDS: t("Paraules", "Palabras"),
  };
  const items = missionItems(mission);
  const { done } = missionStats(p, mission);
  const isLetters = mission === "UPPER" || mission === "LOWER";
  const groups = ["vocales", "continuos", "forzados", "breves", "especiales"];
  const board = inner => `<section class="board grid-board">${inner}</section>`;
  const gridOf = list => `<div class="grid ${mission === "WORDS" ? "words" : ""}">
    ${list.map(item => gridCard(p, mission, item)).join("")}</div>`;
  app.innerHTML = `
    <div class="home-top">
      <div class="lang-pill" role="group">
        <button class="${lang === "ca" ? "on" : ""}" data-lang="ca">Català</button>
        <button class="${lang === "es" ? "on" : ""}" data-lang="es">Español</button>
      </div>
      <div class="stars-pill">★ ${totalStars(p, lang)}</div>
      <button class="bell-btn" id="about" aria-label="about">🔔</button>
    </div>
    <div class="grid-head">
      <button class="castle-btn back-sprite" id="back" aria-label="back">${backArrowSvg}</button>
      <h2>${titles[mission]}</h2>
      <span class="done-pill">${done}/${items.length} ${t("fetes", "hechas")}</span>
    </div>
    ${isLetters ? `<p class="kinesteme-note">✋ ${t(
      "Adaptació inspirada en els kinestemes, no els gestos oficials: primer els sons llargs.",
      "Adaptación inspirada en los kinestemas, no los gestos oficiales: primero los sonidos largos.")}</p>` : ""}
    ${isLetters ? groups.map((group, index) => {
      const list = items.filter(it => letterInfo(it)?.group === group);
      if (!list.length) return "";
      return `<div class="group-head"><span class="group-num">${index + 1}</span>
        <h3>${groupTitle(group)}</h3><span>${groupSubtitle(group)}</span></div>
        ${board(gridOf(list))}`;
    }).join("") : board(`
      <div class="board-title"><span class="board-pin"></span>${t("Taulell de missions", "Tablón de misiones")} · ${titles[mission]}</div>
      ${gridOf(items)}`)}`;
  drawColouredGlyphs();
  app.querySelectorAll("[data-lang]").forEach(b =>
    b.addEventListener("click", () => { lang = b.dataset.lang; persist(); render(); }));
  $("#about").addEventListener("click", () => go("about"));
  $("#back").addEventListener("click", () => go("home"));
  app.querySelectorAll("[data-item]").forEach(b =>
    b.addEventListener("click", () => go("trace", { mission, item: b.dataset.item })));
}

function renderTrace() {
  const p = player();
  const { mission, item } = screen;
  /* Start on the requested/preferred level when it is unlocked for this
     challenge, otherwise on the highest level already unlocked. */
  let level = [screen.level, p.level].find(lv =>
    LEVELS.includes(lv) && isUnlocked(p, lang, mission, item, lv))
    || highestUnlocked(p, lang, mission, item);
  const glyphs = [...item];
  let glyphIndex = 0;
  let userStrokes = [];
  let current = null;
  let scores = [];
  let finished = false;
  let demoStart = null;
  let audio = null;

  const itemsAll = missionItems(mission);
  const itemIndex = itemsAll.indexOf(item);
  const title = mission === "NUMBERS"
    ? `🔢 ${item} · ${DATA.digits[lang][Number(item)]}`
    : mission === "WORDS" ? `📚 ${esc(item)}`
    : `${handEmoji(item)} ${esc(item)} · ${esc(letterInfo(item)?.["example_" + lang] || "")}`;

  app.innerHTML = `
    <div class="trace-head">
      <button class="btn secondary back back-sprite" id="back" aria-label="back">${backArrowSvg}</button>
      <h2>${title}</h2>
      <span class="done-pill">${itemIndex + 1}/${itemsAll.length}</span>
    </div>
    <div id="panel"></div>
    <div class="level-picker" id="level-picker" role="group"
         aria-label="${t("Nivell de dificultat", "Nivel de dificultad")}"></div>
    <div class="word-progress" id="word-progress"></div>
    <canvas id="trace" width="700" height="700"></canvas>
    <p class="feedback" id="feedback"></p>
    <div class="trace-actions">
      <button class="img-btn" id="demo" aria-label="${t("Mira-ho", "Míralo")}"><img src="img/btn-grimori.webp" alt=""></button>
      <button class="img-btn" id="clear" aria-label="${t("Esborra", "Borra")}"><img src="img/btn-goma.webp" alt=""></button>
      <button class="img-btn done-btn" id="done" aria-label="${t("Llest", "Listo")}" disabled><img src="img/btn-check.webp" alt=""></button>
    </div>
    <div id="legend"></div>`;

  const canvas = $("#trace");
  const ctx = canvas.getContext("2d");
  const doneBtn = $("#done");

  function strokes() { return glyphStrokes(glyphs[glyphIndex]); }
  function renderLevelPicker() {
    $("#level-picker").innerHTML = LEVELS.map(lv => {
      const unlocked = isUnlocked(p, lang, mission, item, lv);
      const s = starsFor(p, mission, item, lv);
      return `<button class="level-btn ${lv === level ? "on" : ""} ${unlocked ? "" : "locked"}"
        data-level="${lv}" aria-pressed="${lv === level}">
        <span class="lv-top">${shieldSvg(lv,30)}<span class="lv-stars">${starsSvg(unlocked?s:0,16)}</span></span>
        <span class="lv-name">${levelName(lv)}</span>
        ${unlocked?"":'<img class="lv-lock" src="img/btn-lock.webp" alt="">'}
      </button>`;
    }).join("");
    app.querySelectorAll("[data-level]").forEach(b =>
      b.addEventListener("click", () => {
        const lv = b.dataset.level;
        if (!isUnlocked(p, lang, mission, item, lv)) {
          const prev = LEVELS[LEVELS.indexOf(lv) - 1];
          $("#feedback").textContent = t(
            `🔒 Aconsegueix 3 ⭐ en ${levelName(prev).toLowerCase()} per desbloquejar ${levelName(lv).toLowerCase()}!`,
            `🔒 ¡Consigue 3 ⭐ en ${levelName(prev).toLowerCase()} para desbloquear ${levelName(lv).toLowerCase()}!`);
          return;
        }
        if (lv === level) return;
        level = lv; p.level = lv; persist();
        glyphIndex = 0; userStrokes = []; current = null; scores = [];
        finished = false; demoStart = null;
        $("#feedback").textContent = "";
        updateChrome(); draw();
      }));
  }
  function updateChrome() {
    renderLevelPicker();
    $("#word-progress").innerHTML = glyphs.length > 1
      ? glyphs.map((c, i) =>
          `<span class="${i < glyphIndex ? "done" : i === glyphIndex ? "now" : "todo"}">${esc(c)}</span>`).join("")
      : "";
    // check button is image-only, nothing to translate
    doneBtn.disabled = finished || userStrokes.length === 0;
    renderPanel();
  }
  function renderPanel() {
    const info = letterInfo(glyphs[glyphIndex]);
    const panel = $("#panel");
    if (mission === "NUMBERS") {
      const n = Number(item);
      panel.innerHTML = `<p style="font-size:2rem;text-align:center">${"⭐".repeat(n) || "🚫⭐"}</p>`;
      return;
    }
    if (!info) { panel.innerHTML = ""; return; }
    const gesture = info["gesture_" + lang];
    panel.innerHTML = `
      <div class="sheet gest-panel">
        <div style="flex:1">
          <strong class="gest-title">${t("Gest", "Gesto")} {${esc(glyphs[glyphIndex].toLowerCase())}}
            <span>${esc(info.sound)}</span></strong>
          <p><span class="gest-chip">${groupTitle(info.group)} · ${t("mà esquerra", "mano izquierda")}</span></p>
          <p>${esc(gesture[0].toUpperCase() + gesture.slice(1))}.</p>
          <p><strong style="color:var(--leaf-dark)">${t("Exemple", "Ejemplo")}: ${esc(info["example_" + lang])}</strong></p>
        </div>
        <button class="btn gold speaker" id="speaker" aria-label="audio">🔊<small>${t("Escolta", "Escucha")}</small></button>
      </div>`;
    $("#legend").innerHTML = `
      <div class="legend">
        ${Object.entries(DIR_COLORS).map(([dir, color]) =>
          `<span><i style="background:${color}"></i>${{
            down: t("baixa", "baja"), right: t("dreta", "derecha"),
            diagonal: "diagonal", curve: t("corba", "curva"), detail: t("detall", "detalle"),
          }[dir]}</span>`).join("")}
      </div>
      <p class="muted">✋ ${t(
        "Gestos adaptats, inspirats en els principis públics del mètode LEK; no són els oficials de la seva guia impresa.",
        "Gestos adaptados, inspirados en los principios públicos del método LEK; no son los oficiales de su guía impresa.")}</p>`;
    $("#speaker").addEventListener("click", () => {
      /* Ç only has a Catalan audio and Ñ only a Spanish one: fall back to
         the other language so the speaker works for every letter. */
      const name = info["audio_" + lang] || info.audio_ca || info.audio_es;
      if (!name) return;
      if (audio && !audio.paused) { audio.pause(); $("#speaker").innerHTML = "🔊<small>" + t("Escolta", "Escucha") + "</small>"; return; }
      audio = new Audio(`audio/${name}.mp3`);
      const reset = () => { const b = $("#speaker"); if (b) b.innerHTML = "🔊<small>" + t("Escolta", "Escucha") + "</small>"; };
      audio.addEventListener("ended", reset);
      audio.addEventListener("error", () => {
        reset();
        $("#feedback").textContent = t(
          "🔇 Encara no hi ha àudio per a aquesta lletra.",
          "🔇 Todavía no hay audio para esta letra.");
      });
      audio.play().then(() => { $("#speaker").innerHTML = "⏹️<small>" + t("Para", "Para") + "</small>"; }).catch(() => {
        reset();
        $("#feedback").textContent = t(
          "🔇 Encara no hi ha àudio per a aquesta lletra.",
          "🔇 Todavía no hay audio para esta letra.");
      });
    });
  }

  function draw(now = performance.now()) {
    const W = canvas.width, scale = W / 100;
    const X = p => [p[0] * scale, p[1] * scale];
    ctx.clearRect(0, 0, W, W);
    const drawStroke = (pts, color, width, alpha = 1) => {
      if (pts.length < 2) return;
      ctx.save();
      ctx.globalAlpha = alpha;
      ctx.strokeStyle = color;
      ctx.lineWidth = width * scale;
      ctx.lineCap = "round"; ctx.lineJoin = "round";
      ctx.beginPath();
      pts.forEach((p, i) => { const [x, y] = X(p); i ? ctx.lineTo(x, y) : ctx.moveTo(x, y); });
      ctx.stroke();
      ctx.restore();
    };
    const sts = strokes();
    sts.forEach(stroke => {
      const color = DIR_COLORS[direction(stroke)];
      drawStroke(stroke, color, 11, 0.16);
      drawStroke(stroke, color, 2.2, 0.65);
      if (level !== "easy") return; // medium/hard: no direction arrows
      // direction arrow
      const samples = sample(stroke, 80);
      let idx = 1, travelled = 0;
      while (idx < samples.length - 2 && travelled < 15) {
        travelled += Math.hypot(samples[idx][0]-samples[idx-1][0], samples[idx][1]-samples[idx-1][1]);
        idx++;
      }
      const at = samples[idx], ahead = samples[idx + 1];
      const ang = Math.atan2(ahead[1] - at[1], ahead[0] - at[0]);
      const [tx, ty] = X(at);
      ctx.strokeStyle = color; ctx.lineWidth = 1.6 * scale; ctx.lineCap = "round";
      for (const side of [2.6, -2.6]) {
        ctx.beginPath();
        ctx.moveTo(tx, ty);
        ctx.lineTo(tx + 4.5 * scale * Math.cos(ang + side), ty + 4.5 * scale * Math.sin(ang + side));
        ctx.stroke();
      }
    });
    // Numbered start badges (non-overlapping): easy/medium only. They teach
    // the order but never constrain the finger; there is no guide star.
    const badges = level === "hard" ? [] : badgePositions(sts);
    badges.forEach((pos, i) => {
      const color = DIR_COLORS[direction(sts[i])];
      const [x, y] = X(pos);
      ctx.beginPath(); ctx.arc(x, y, 7 * scale, 0, Math.PI * 2);
      ctx.fillStyle = "#fff"; ctx.fill();
      ctx.lineWidth = 1.4 * scale; ctx.strokeStyle = color; ctx.stroke();
      const [sx, sy] = X(sts[i][0]);
      ctx.beginPath(); ctx.arc(sx, sy, 1.6 * scale, 0, Math.PI * 2);
      ctx.fillStyle = color; ctx.fill();
      ctx.fillStyle = color;
      ctx.font = `bold ${8.5 * scale}px system-ui`;
      ctx.textAlign = "center"; ctx.textBaseline = "middle";
      ctx.fillText(String(i + 1), x, y + 0.4 * scale);
    });
    // demo
    if (demoStart !== null) {
      const duration = 900 * sts.length;
      const progress = Math.min(1, (now - demoStart) / duration);
      let remaining = sts.reduce((a, s) => a + pathLength(s), 0) * progress;
      
      for (const stroke of sts) {
        if (remaining <= 0) break;
        const len = pathLength(stroke);
        const pts = sample(stroke, 60);
        const shown = pts.slice(0, Math.max(2, Math.round(pts.length * Math.min(1, remaining / len))));
        drawStroke(shown, "#6a4c93", 4.5);
        remaining -= len;
      }
      if (progress < 1) requestAnimationFrame(draw);
      else setTimeout(() => { demoStart = null; draw(); }, 400);
    }
    // child's strokes
    [...userStrokes, ...(current ? [current] : [])].forEach(s =>
      drawStroke(s, "rgba(106,76,147,.9)", 4.5));
  }

  function toGlyph(e) {
    const r = canvas.getBoundingClientRect();
    return [
      clamp(((e.clientX - r.left) / r.width) * 100, 0, 100),
      clamp(((e.clientY - r.top) / r.height) * 100, 0, 100),
    ];
  }
  canvas.addEventListener("pointerdown", e => {
    if (finished) return;
    canvas.setPointerCapture(e.pointerId);
    current = [toGlyph(e)];
    draw();
  });
  canvas.addEventListener("pointermove", e => {
    if (!current) return;
    const p = toGlyph(e);
    const last = current[current.length - 1];
    if (Math.hypot(p[0] - last[0], p[1] - last[1]) > 0.8) { current.push(p); draw(); }
  });
  const endStroke = () => {
    if (current && current.length > 1) userStrokes.push(current);
    current = null;
    updateChrome(); draw();
  };
  canvas.addEventListener("pointerup", endStroke);
  canvas.addEventListener("pointercancel", endStroke);

  $("#back").addEventListener("click", () => go("grid", { mission }));
  $("#clear").addEventListener("click", () => {
    userStrokes = []; current = null; $("#feedback").textContent = "";
    updateChrome(); draw();
  });
  $("#demo").addEventListener("click", () => { demoStart = performance.now(); draw(); });
  doneBtn.addEventListener("click", () => {
    const score = scoreGlyph(strokes(), userStrokes);
    const stars = starsForScore(score);
    if (stars === 0) {
      $("#feedback").textContent = level === "easy"
        ? t("Gairebé! Segueix els números i les fletxes ➤ i torna-ho a provar 💪",
            "¡Casi! Sigue los números y las flechas ➤ e inténtalo otra vez 💪")
        : level === "medium"
        ? t("Gairebé! Segueix els números en ordre i torna-ho a provar 💪",
            "¡Casi! Sigue los números en orden e inténtalo otra vez 💪")
        : t("Gairebé! Mira la varita 🪄 i torna-ho a provar 💪",
            "¡Casi! Mira la varita 🪄 e inténtalo otra vez 💪");
      return;
    }
    scores.push(score);
    if (glyphIndex < glyphs.length - 1) {
      glyphIndex++; userStrokes = []; current = null;
      $("#feedback").textContent = "";
      updateChrome(); draw();
      return;
    }
    finished = true;
    // The celebration always judges this attempt. A weaker repeat is
    // shown honestly, while the stored best below never goes down.
    let overall = Math.max(1, starsForScore(scores.reduce((a, b) => a + b, 0) / scores.length));
    if (overall === 3 && scores.some(score => score < 0.8)) overall = 2;
    const nextLevel = LEVELS[LEVELS.indexOf(level) + 1] || null;
    const wasLocked = nextLevel && !isUnlocked(p, lang, mission, item, nextLevel);
    const key = progressKey(lang, mission, item, level);
    const bestBefore = Number(p.progress[key]) || 0;
    if (overall > bestBefore) p.progress[key] = overall;
    const justUnlocked = wasLocked && isUnlocked(p, lang, mission, item, nextLevel)
      ? nextLevel : null;
    p.attempts.push({ lang, mission, item, level, stars: overall, epochMs: Date.now() });
    p.attempts = p.attempts.slice(-300);
    persist();
    updateChrome();
    const items = missionItems(mission);
    const next = items[items.indexOf(item) + 1];
    const back = document.createElement("div");
    back.className = "dialog-back";
    back.innerHTML = `
      <div class="sheet dialog celebration">
        <h2>🎉 ${t(`Molt bé, ${esc(p.name)}!`, `¡Muy bien, ${esc(p.name)}!`)}</h2>
        <p class="celebration-level">${shieldSvg(level,30)} ${levelName(level)}</p>
        <img class="hero-dragon" src="img/hero-dragon.webp" alt="">
        <div class="bigstars">${"⭐".repeat(overall)}${"☆".repeat(3 - overall)}</div>
        ${bestBefore > overall ? `<p class="best-mark">${t("La teva millor marca", "Tu mejor marca")}: ${"⭐".repeat(bestBefore)}${"☆".repeat(3 - bestBefore)}</p>` : ""}
        <p style="font-size:1.6rem;margin:.2em 0">🎊 ✨ 🐉 ✨ 🎊</p>
        ${justUnlocked ? `<p class="unlock-note">🔓 ${t(
          `Has desbloquejat el nivell ${levelName(justUnlocked).toLowerCase()}!`,
          `¡Has desbloqueado el nivel ${levelName(justUnlocked).toLowerCase()}!`)}</p>` : ""}
        ${justUnlocked ? `<button class="btn gold" id="dlg-level">${shieldSvg(justUnlocked,30)} ${levelName(justUnlocked)}</button>` : ""}
        <div class="row celebration-actions">
          <button class="img-btn" id="dlg-retry" aria-label="${t("Torna-ho a fer","Hazlo otra vez")}"><img src="img/btn-repeat.webp" alt=""></button>
          ${next ? `<button class="img-btn" id="dlg-next" aria-label="${t("Següent","Siguiente")}"><img src="img/btn-next.webp" alt=""></button>` : ""}
        </div>
        <button class="btn secondary celebration-back" id="dlg-back">${t("Torna a les missions", "Volver a las misiones")}</button>
      </div>`;
    document.body.appendChild(back);
    $("#dlg-back", back).addEventListener("click", () => { back.remove(); go("grid", { mission }); });
    $("#dlg-retry", back).addEventListener("click", () => {
      back.remove(); go("trace", { mission, item, level });
    });
    const levelBtn = $("#dlg-level", back);
    if (levelBtn) levelBtn.addEventListener("click", () => {
      back.remove(); go("trace", { mission, item, level: justUnlocked });
    });
    const nextBtn = $("#dlg-next", back);
    if (nextBtn) nextBtn.addEventListener("click", () => { back.remove(); go("trace", { mission, item: next, level }); });
  });

  updateChrome();
  draw();
}

function renderHistory() {
  const p = player();
  if (!p) return go("profiles");
  app.innerHTML = `
    <div class="topbar">
      <button class="btn secondary back back-sprite" id="back" aria-label="back">${backArrowSvg}</button>
      <h2 style="margin:0">📜 ${t("La meva història", "Mi historia")}</h2>
    </div>
    <div class="sheet">
      <strong style="font-size:1.5rem">${avatarImg(p.avatar,"history-avatar")} ${esc(p.name)}</strong>
      <p>Català: ⭐ ${totalStars(p, "ca")} · Español: ⭐ ${totalStars(p, "es")}</p>
      <p>${LEVELS.map(lv =>
        `${LEVEL_ICONS[lv]} ${levelName(lv)}: ⭐ ${totalStars(p, lang, lv)}`).join(" · ")}</p>
      ${[["UPPER", t("Majúscules", "Mayúsculas")], ["LOWER", t("Minúscules", "Minúsculas")],
         ["NUMBERS", t("Números", "Números")], ["WORDS", t("Paraules", "Palabras")]].map(([m, label]) => {
        const items = missionItems(m);
        const perLevel = LEVELS.map(lv => {
          const s = items.reduce((a, it) => a + starsFor(p, m, it, lv), 0);
          const done = items.filter(it => starsFor(p, m, it, lv) > 0).length;
          return `${LEVEL_ICONS[lv]} ${done}/${items.length} · ⭐ ${s}`;
        }).join(" &nbsp; ");
        return `<p class="muted"><strong>${label}</strong><br>${perLevel}</p>`;
      }).join("")}
    </div>
    ${p.attempts.length === 0
      ? `<p>${t("Encara no hi ha reptes. A jugar! 🐉", "Todavía no hay retos. ¡A jugar! 🐉")}</p>`
      : [...p.attempts].reverse().slice(0, 100).map(a => {
          const lv = LEVELS.includes(a.level) ? a.level : "easy"; // old attempts = easy
          return `
        <div class="history-row">
          <strong style="flex:1;font-size:1.3rem">${esc(a.item)}</strong>
          <span title="${levelName(lv)}">${LEVEL_ICONS[lv]} ${levelName(lv)}</span>
          <span>${"⭐".repeat(a.stars)}${"☆".repeat(Math.max(0, 3 - a.stars))}</span>
          <span class="muted">${new Date(a.epochMs).toLocaleString()}</span>
        </div>`;
        }).join("")}`;
  $("#back").addEventListener("click", () => go("home"));
}

function renderAbout() {
  app.innerHTML = `
    <div class="topbar">
      <button class="btn secondary back back-sprite" id="back" aria-label="back">${backArrowSvg}</button>
      <h2 style="margin:0">ℹ️ ${t("Sobre l'app", "Sobre la app")}</h2>
    </div>
    <div class="sheet">
      <p>${t(
        "Lletres màgiques: L'aventura d'aprendre a escriure. App infantil de traçat de lletres, números i paraules en català i espanyol, sense internet ni comptes: els perfils i el progrés es guarden només en aquest dispositiu.",
        "Lletres màgiques: L'aventura d'aprendre a escriure. App infantil de trazado de letras, números y palabras en catalán y español, sin internet ni cuentas: los perfiles y el progreso se guardan solo en este dispositivo.")}</p>
      <p>${t(
        "Nivells: 🌱 fàcil amb cercles numerats i fletxes; ⚔️ mitjà sense fletxes; 🐉 difícil sense cercles numerats. Sense estrella guia en jugar: el traçat és lliure. Cada repte desbloqueja el nivell següent en aconseguir 3 ⭐, i cada nivell té les seves pròpies estrelles.",
        "Niveles: 🌱 fácil con círculos numerados y flechas; ⚔️ medio sin flechas; 🐉 difícil sin círculos numerados. Sin estrella guía al jugar: el trazado es libre. Cada reto desbloquea el siguiente nivel al conseguir 3 ⭐, y cada nivel tiene sus propias estrellas.")}</p>
      <p>${t(
        "Mètode LEK: els gestos són una adaptació inspirada en els principis públics del mètode LEK (Lectura y escritura por kinestemas), no els gestos oficials exactes de la seva guia impresa.",
        "Método LEK: los gestos son una adaptación inspirada en los principios públicos del método LEK (Lectura y escritura por kinestemas), no los gestos oficiales exactos de su guía impresa.")}</p>
      <p>${t(
        "Veu en català: audiodescripcions generades amb Matxa-TTS v2 (Barcelona Supercomputing Center / Projecte Aina), veu balear femenina. Matxa és d'ús no comercial: aquests àudios no estan coberts per la llicència del codi i cal substituir-los per a un ús comercial.",
        "Voz en catalán: audiodescripciones generadas con Matxa-TTS v2 (Barcelona Supercomputing Center / Projecte Aina), voz balear femenina. Matxa es de uso no comercial: estos audios no están cubiertos por la licencia del código y deben sustituirse para un uso comercial.")}</p>
      <p>${t(
        "Codi obert amb llicència MIT. Vegeu LICENSE i NOTICE al repositori.",
        "Código abierto con licencia MIT. Véase LICENSE y NOTICE en el repositorio.")}</p>
    </div>`;
  $("#back").addEventListener("click", () => go("home"));
}

async function boot() {
  try {
    [DATA, GLYPHS] = await Promise.all([
      fetch("data/letters.json").then(r => r.json()),
      fetch("data/glyphs.json").then(r => r.json()),
    ]);
    render();
  } catch (e) {
    app.innerHTML = `<div class="sheet"><h2>⚠️</h2>
      <p>No s'han pogut carregar les dades. Executa <code>npm run prepare</code> i serveix la carpeta <code>www</code> per HTTP.</p>
      <p>No se han podido cargar los datos. Ejecuta <code>npm run prepare</code> y sirve la carpeta <code>www</code> por HTTP.</p></div>`;
  }
}
if (typeof document !== "undefined") boot();

/* Pure-logic exports for Node checks (npm run check); unused in browser. */
if (typeof module !== "undefined" && module.exports) {
  module.exports = {
    LEVELS, progressKey, keyLevel, starsAt, totalStars, isUnlocked,
    highestUnlocked, normalizePlayer, badgePositions, scoreGlyph,
    starsForScore, direction, glyphStrokes, letterInfo,
    _setData: (data, glyphs) => { DATA = data; GLYPHS = glyphs; },
  };
}
