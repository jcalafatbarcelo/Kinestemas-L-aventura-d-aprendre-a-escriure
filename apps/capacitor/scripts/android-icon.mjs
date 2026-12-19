#!/usr/bin/env node
// Synchronize launcher resources after generating the ignored Android project.
import { copyFileSync, existsSync, mkdirSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const res = join(root, "android", "app", "src", "main", "res");
const art = join(root, "..", "..", "app", "src", "main", "res", "drawable-nodpi", "ic_launcher_art.png");
if (!existsSync(res)) throw new Error("Android project missing: run npm run cap:add:android first.");
if (!existsSync(art)) throw new Error("Android launcher artwork is missing.");

for (const density of ["mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"]) {
  const dir = `mipmap-${density}`;
  mkdirSync(join(res, dir), { recursive: true });
  for (const name of ["ic_launcher.png", "ic_launcher_round.png"])
    copyFileSync(join(root, "resources", "android", dir, name), join(res, dir, name));
}
mkdirSync(join(res, "drawable-nodpi"), { recursive: true });
copyFileSync(art, join(res, "drawable-nodpi", "kinestemas_launcher_art.png"));
mkdirSync(join(res, "values"), { recursive: true });
writeFileSync(join(res, "values", "kinestemas_launcher_color.xml"),
  '<?xml version="1.0" encoding="utf-8"?>\n<resources><color name="kinestemas_launcher_background">#F5BB5E</color></resources>\n');
const adaptive = '<?xml version="1.0" encoding="utf-8"?>\n' +
  '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n' +
  '    <background android:drawable="@color/kinestemas_launcher_background" />\n' +
  '    <foreground android:drawable="@drawable/kinestemas_launcher_art" />\n' +
  '</adaptive-icon>\n';
mkdirSync(join(res, "mipmap-anydpi-v26"), { recursive: true });
for (const name of ["ic_launcher.xml", "ic_launcher_round.xml"])
  writeFileSync(join(res, "mipmap-anydpi-v26", name), adaptive);
console.log("Android launcher icons synchronized.");
