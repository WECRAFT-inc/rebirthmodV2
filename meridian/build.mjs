// Assemble la console : insère shared/core.js dans site/console.html.
// Sorties : worker/public/index.html (servi par le Worker) et dist/console-demo.html (page autonome).
import { readFileSync, writeFileSync, mkdirSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = dirname(fileURLToPath(import.meta.url));
const nav = readFileSync(join(root, "shared/nav-default.json"), "utf8");
const maladies = readFileSync(join(root, "shared/maladies.json"), "utf8");
const core = readFileSync(join(root, "shared/core.js"), "utf8")
  .replace(/^import MALADIES_JSON from "\.\/maladies\.json";$/m, () => "const MALADIES_JSON = " + JSON.stringify(JSON.parse(maladies)) + ";")
  .replace(/^import NAV_JSON from "\.\/nav-default\.json";$/m, () => "const NAV_JSON = " + JSON.stringify(JSON.parse(nav)) + ";");
const names = [...core.matchAll(/^export\s+(?:const|function|let)\s+(\w+)/gm)].map(m => m[1]);
const inlined = `const MC = (() => {\n${core.replace(/^export\s+/gm, "")}\nreturn { ${names.join(", ")} };\n})();`;
import { readdirSync } from "node:fs";
const diagrams = Object.fromEntries(readdirSync(join(root, "site/diagrams")).filter(f => f.endsWith(".svg"))
  .map(f => [f.replace(/\.svg$/, ""), readFileSync(join(root, "site/diagrams", f), "utf8")]));
const manual = readFileSync(join(root, "site/manual.js"), "utf8") + "\n" + readFileSync(join(root, "site/branding.js"), "utf8") + "\nconst DIAGRAMS = " + JSON.stringify(diagrams) + ";"
  + "\nconst ORGA_MANUAL = " + JSON.stringify(readFileSync(join(root, "site/manuel-orga.md"), "utf8")) + ";\n" + readFileSync(join(root, "site/uniform-sim.js"), "utf8");
const page = readFileSync(join(root, "site/console.html"), "utf8").replace("/*__CORE__*/", () => inlined).replace("/*__MANUAL__*/", () => manual);

mkdirSync(join(root, "worker/public"), { recursive: true });
mkdirSync(join(root, "dist"), { recursive: true });
writeFileSync(join(root, "worker/public/index.html"),
  `<!doctype html>\n<html lang="fr">\n<head>\n<meta charset="utf-8">\n<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">\n<style>:root{padding-top:env(safe-area-inset-top,0px);padding-bottom:env(safe-area-inset-bottom,0px)}[hidden]{display:none!important}</style>\n</head>\n<body>\n${page}\n</body>\n</html>\n`);
writeFileSync(join(root, "dist/console-demo.html"), page);
console.log(`Console assemblée (${names.length} exports du moteur).`);

/* Textures du simulateur d'uniformes : copiées depuis le mod (version de base et pack « uniformes basiques »). */
import { copyFileSync, existsSync } from "node:fs";
const RES = join(root, "../src/main/resources");
const SRC = { hd: join(RES, "assets/rebirth/textures/uniform"), basic: join(RES, "resourcepacks/uniformes_basiques/assets/rebirth/textures/uniform") };
let copied = 0;
for (const [k, dir] of Object.entries(SRC)) {
  if (!existsSync(dir)) continue;
  for (const sub of ["", "parts", "patch"]) {
    const from = join(dir, sub);
    if (!existsSync(from)) continue;
    const to = join(root, "worker/public/sim", k, sub);
    mkdirSync(to, { recursive: true });
    for (const f of readdirSync(from)) {
      if (!f.endsWith(".png") || /^(eva|hazmat)_/.test(f)) continue;
      copyFileSync(join(from, f), join(to, f)); copied++;
    }
  }
}
/* Tenues en volume : les maillages et leurs deux textures. */
const relief = join(root, "worker/public/sim/relief");
mkdirSync(relief, { recursive: true });
for (const f of readdirSync(join(RES, "assets/rebirth/giant"))) if (/^(uniforme_\w+|armure_(eva|et|hazmat))\.rbm$/.test(f)) { copyFileSync(join(RES, "assets/rebirth/giant", f), join(relief, f)); copied++; }
for (const f of ["uniforme.png", "armure.png"]) { copyFileSync(join(RES, "assets/rebirth/textures/giant", f), join(relief, f)); copied++; }
console.log(`Simulateur d'uniformes : ${copied} fichiers copiés.`);
