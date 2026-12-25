/* =========================== Identité visuelle ===========================
   Alterra (la compagnie) et la mission Meridian III (E-M-03). Dessins originaux en SVG, paramétrés par les réglages
   de la page Branding (nom de mission, indicatif, devise, noms d'équipage). Couleurs fixes : les fichiers exportés
   doivent rendre pareil partout, hors de la console. */
const BRAND_PAL = {
  night: "#0b1320", navy: "#13233b", horizon: "#1f4e8c", sky: "#5fa8d9", ivory: "#f3efe4",
  ochre: "#c8813a", sand: "#e3b977", signal: "#62e6f2", ember: "#e2593a"
};
const BRAND_FONT = "'Chakra Petch', 'Arial Narrow', 'Helvetica Neue', Arial, sans-serif";
const BRAND_DEFAULT = { mission: "MERIDIAN III", code: "E-M-03", motto: "AD NOVAS TERRAS", crew: "", tagline: "Expéditions interstellaires" };
const brandOf = (b) => Object.assign({}, BRAND_DEFAULT, b || {});

function brandRng(seed) { let s = seed >>> 0 || 1; return () => (s = (s * 1664525 + 1013904223) >>> 0) / 4294967296; }
function brandStars(n, w, h, seed, max = 1.6, fill = BRAND_PAL.ivory) {
  const r = brandRng(seed); let g = "";
  for (let i = 0; i < n; i++) { const a = r(); g += `<circle cx="${(r() * w).toFixed(1)}" cy="${(r() * h).toFixed(1)}" r="${(0.3 + a * a * max).toFixed(2)}" fill="${fill}" opacity="${(0.35 + r() * 0.65).toFixed(2)}"/>`; }
  return g;
}
const brandEsc = (s) => String(s).replace(/[&<>"]/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" })[c]);
/* Étoile à quatre branches (l'éclat de l'arrivée). */
const brandSpark = (x, y, r, fill) => `<path d="M${x} ${y - r} Q${x + r * .16} ${y - r * .16} ${x + r} ${y} Q${x + r * .16} ${y + r * .16} ${x} ${y + r} Q${x - r * .16} ${y + r * .16} ${x - r} ${y} Q${x - r * .16} ${y - r * .16} ${x} ${y - r}Z" fill="${fill}"/>`;

/* Le vaisseau vu de profil : épine dorsale, trois anneaux tournants, bouclier avant, propulsion. */
function brandShip(x, y, s, col = BRAND_PAL.ivory, glow = BRAND_PAL.signal) {
  const k = (v) => (v * s).toFixed(2);
  return `<g transform="translate(${x} ${y}) rotate(-14)">
<ellipse cx="${k(-58)}" cy="0" rx="${k(26)}" ry="${k(5)}" fill="${glow}" opacity=".35"/><ellipse cx="${k(-50)}" cy="0" rx="${k(12)}" ry="${k(2.6)}" fill="${glow}"/>
<rect x="${k(-44)}" y="${k(-2)}" width="${k(84)}" height="${k(4)}" rx="${k(1)}" fill="${col}"/>
<path d="M${k(-44)} ${k(-7)} L${k(-34)} ${k(-5)} L${k(-34)} ${k(5)} L${k(-44)} ${k(7)} Z" fill="${col}"/>
${[-18, -2, 14].map(cx => `<ellipse cx="${k(cx)}" cy="0" rx="${k(3.2)}" ry="${k(13)}" fill="none" stroke="${col}" stroke-width="${k(2.2)}"/>`).join("")}
<path d="M${k(40)} ${k(-6)} Q${k(52)} 0 ${k(40)} ${k(6)} Z" fill="${col}"/>
</g>`;
}

/* ---------- Alterra : identité de compagnie ----------
   Un monogramme « A » sans barre, d'un seul trait épais, tranché par la ligne d'horizon qui file vers la droite :
   la compagnie qui pousse au-delà de l'horizon. Le nom est dessiné lettre par lettre (aucune police nécessaire),
   sur une grille de 40 unités de haut et un fût de 8. */
const ALTERRA_GLYPHS = {
  A: [40, `<path d="M15.5 0h9L40 40h-9.2L20 12.6 9.2 40H0z"/>`],
  L: [27, `<path d="M0 0h8v32h19v8H0z"/>`],
  T: [32, `<path d="M0 0h32v8H20v32h-8V8H0z"/>`],
  E: [28, `<path d="M0 0h28v8H8v8h17v8H8v8h20v8H0z"/>`],
  R: [33, `<path fill-rule="evenodd" d="M0 0h20c7.2 0 12 4.6 12 12 0 5.8-3 9.8-8 11.3L33 40h-9.2l-8.3-16H8v16H0zM8 8v8h12c2.6 0 4-1.5 4-4s-1.4-4-4-4z"/>`]
};
/* Le mot ALTERRA à la hauteur de capitale h, posé en (x, y = haut des lettres). */
function alterraWord(x, y, h, fill, track = 9) {
  const k = h / 40; let cx = 0, g = "";
  for (const ch of "ALTERRA") { const [w, p] = ALTERRA_GLYPHS[ch]; g += `<g transform="translate(${cx} 0)">${p}</g>`; cx += w + track; }
  const width = (cx - track) * k;
  return { width, svg: `<g transform="translate(${x} ${y}) scale(${k})" fill="${fill}">${g}</g>` };
}
const alterraWordWidth = (h, track = 9) => alterraWord(0, 0, h, "#000", track).width;

/* Le monogramme, dans un carré de 120 unités. */
function alterraMarkG(fg, accent, id) {
  return `<defs><mask id="${id}"><rect width="120" height="120" fill="#fff"/><rect x="0" y="63" width="120" height="17" fill="#000"/></mask></defs>
<path mask="url(#${id})" d="M50 12h20l42 96H89.5L60 38.5 30.5 108H8z" fill="${fg}"/>
<rect x="36" y="67" width="84" height="9" fill="${accent}"/>`;
}
function alterraMark(size = 120, opts = {}) {
  const fg = opts.fg || BRAND_PAL.ivory, accent = opts.accent || BRAND_PAL.ochre, id = "am" + Math.random().toString(36).slice(2, 7);
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 120" width="${size}" height="${size}" role="img" aria-label="Monogramme Alterra">${alterraMarkG(fg, accent, id)}</svg>`;
}
/* Logotype horizontal : monogramme, nom, « CORPORATION ». ratio = largeur / hauteur. */
function alterraLockup(opts = {}) {
  const dark = opts.dark !== false, ratio = opts.ratio || 3.2, H = 200, W = Math.round(H * ratio);
  const bg = dark ? BRAND_PAL.night : BRAND_PAL.ivory, fg = dark ? BRAND_PAL.ivory : BRAND_PAL.night, acc = BRAND_PAL.ochre, sub = dark ? BRAND_PAL.sand : BRAND_PAL.horizon;
  const word = alterraWord(0, 0, 50, fg, 10), markS = 116, gap = 30, total = markS + gap + word.width, x0 = (W - total) / 2, id = "al" + Math.random().toString(36).slice(2, 7);
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${W} ${H}" role="img" aria-label="Alterra Corporation">
<rect width="${W}" height="${H}" fill="${bg}"/>
<g transform="translate(${x0} ${(H - markS) / 2 - 2}) scale(${markS / 120})">${alterraMarkG(fg, acc, id)}</g>
${alterraWord(x0 + markS + gap, 62, 50, fg, 10).svg}
<rect x="${x0 + markS + gap}" y="124" width="${word.width}" height="2.5" fill="${acc}"/>
<text x="${x0 + markS + gap + word.width}" y="150" text-anchor="end" font-family="${BRAND_FONT}" font-weight="600" font-size="15" letter-spacing="9.5" fill="${sub}">CORPORATION</text>
</svg>`;
}
function alterraStacked(opts = {}) {
  const B = brandOf(opts.brand), id = "as" + Math.random().toString(36).slice(2, 7), w = alterraWordWidth(40, 9);
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 400" role="img" aria-label="Alterra, logotype vertical">
<rect width="400" height="400" fill="${BRAND_PAL.horizon}"/>
<g transform="translate(125 52) scale(${150 / 120})">${alterraMarkG(BRAND_PAL.ivory, BRAND_PAL.sand, id)}</g>
${alterraWord((400 - w) / 2, 236, 40, BRAND_PAL.ivory, 9).svg}
<rect x="${(400 - w) / 2}" y="292" width="${w}" height="2" fill="${BRAND_PAL.sand}"/>
<text x="200" y="322" text-anchor="middle" font-family="${BRAND_FONT}" font-weight="600" font-size="13" letter-spacing="7" fill="${BRAND_PAL.sand}">CORPORATION</text>
<text x="200" y="352" text-anchor="middle" font-family="${BRAND_FONT}" font-size="12" letter-spacing="4" fill="${BRAND_PAL.ivory}" opacity=".75">${brandEsc(B.tagline.toUpperCase())}</text>
</svg>`;
}

/* ---------- Écusson de mission ----------
   Dans l'esprit des écussons Apollo et Artemis : un disque brodé, l'indicatif en couronne, une scène au centre.
   La trajectoire part du Soleil (petit disque à gauche), coupe le méridien et file vers l'étoile d'arrivée ;
   les trois étoiles comptent la troisième expédition. */
function missionPatch(opts = {}) {
  const B = brandOf(opts.brand), id = "mp" + Math.random().toString(36).slice(2, 7);
  const crew = String(B.crew || "").split(/[,;\n]/).map(s => s.trim()).filter(Boolean).slice(0, 6);
  const bottom = crew.length ? crew.join(" · ").toUpperCase() : B.code + " · ALTERRA";
  const P = BRAND_PAL;
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 400" role="img" aria-label="Écusson de la mission ${brandEsc(B.mission)}">
<defs>
<radialGradient id="${id}s" cx="50%" cy="38%" r="70%"><stop offset="0" stop-color="#1b3358"/><stop offset=".7" stop-color="${P.night}"/></radialGradient>
<linearGradient id="${id}p" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="${P.sand}"/><stop offset=".25" stop-color="${P.ochre}"/><stop offset="1" stop-color="#7a4520"/></linearGradient>
<clipPath id="${id}c"><circle cx="200" cy="200" r="132"/></clipPath>
<path id="${id}t" d="M 52 200 A 148 148 0 0 1 348 200"/>
<path id="${id}b" d="M 32 200 A 168 168 0 0 0 368 200"/>
</defs>
<circle cx="200" cy="200" r="196" fill="${P.ivory}"/>
<circle cx="200" cy="200" r="188" fill="${P.navy}"/>
<circle cx="200" cy="200" r="138" fill="${P.ivory}"/>
<g clip-path="url(#${id}c)">
<rect width="400" height="400" fill="url(#${id}s)"/>
${brandStars(90, 400, 400, 303, 1.4)}
<ellipse cx="200" cy="200" rx="58" ry="132" fill="none" stroke="${P.sky}" stroke-width="1.6" stroke-dasharray="3 5" opacity=".7"/>
<circle cx="200" cy="470" r="200" fill="url(#${id}p)"/>
<path d="M0 290 Q200 262 400 290" fill="none" stroke="${P.sand}" stroke-width="2" opacity=".6"/>
<circle cx="98" cy="150" r="13" fill="${P.sand}"/><circle cx="98" cy="150" r="20" fill="${P.sand}" opacity=".18"/>
<path d="M110 158 C170 190 230 150 286 112" fill="none" stroke="${P.signal}" stroke-width="2.4" stroke-dasharray="1 7" stroke-linecap="round"/>
${brandShip(214, 156, 1.05)}
${brandSpark(296, 104, 22, P.signal)}${brandSpark(264, 78, 6, P.ivory)}${brandSpark(312, 140, 5, P.ivory)}${brandSpark(326, 92, 4, P.ivory)}
<text x="200" y="302" text-anchor="middle" font-family="${BRAND_FONT}" font-size="${Math.min(13, Math.max(8, (170 / Math.max(1, B.motto.length) - 2.5) / 0.66)).toFixed(1)}" font-weight="700" letter-spacing="2.5" fill="${P.night}">${brandEsc(B.motto.toUpperCase())}</text>
</g>
<text font-family="${BRAND_FONT}" font-weight="700" font-size="${Math.min(34, Math.max(14, (360 / Math.max(1, B.mission.length) - 5) / 0.68)).toFixed(1)}" letter-spacing="6" fill="${P.ivory}"><textPath href="#${id}t" startOffset="50%" text-anchor="middle">${brandEsc(B.mission.toUpperCase())}</textPath></text>
<text font-family="${BRAND_FONT}" font-weight="600" font-size="${Math.min(19, Math.max(9, (400 / Math.max(1, bottom.length) - 3) / 0.64)).toFixed(1)}" letter-spacing="3" fill="${P.sand}"><textPath href="#${id}b" startOffset="50%" text-anchor="middle">${brandEsc(bottom)}</textPath></text>
${brandSpark(30, 200, 8, P.signal)}${brandSpark(370, 200, 8, P.signal)}
</svg>`;
}

/* ---------- Écussons d'épaule par service ---------- */
const BRAND_SERVICES = [
  ["commandement", "Commandement", "CMD", "#e0b94a"],
  ["ingenierie", "Ingénierie", "ING", "#e07a2a"],
  ["medical", "Médical", "MED", "#d23a3a"],
  ["pilotage", "Pilotage", "NAV", "#62e6f2"],
  ["exploration", "Exploration", "EXP", "#8fd07a"],
  ["securite", "Sécurité et armée", "SEC", "#c8333f"],
  ["colons", "Colons", "COL", "#c9b48a"],
  ["sciences", "Sciences", "SCI", "#4aa3ff"],
  ["recherche", "Recherche", "RCH", "#a88dff"],
  ["intendance", "Intendance", "INT", "#e0a060"],
  ["communications", "Communications", "COM", "#e8d24a"],
  ["administration", "Administration", "ADM", "#9fb3c8"],
  ["secours", "Secours et incendie", "SOS", "#ef5a2a"],
  ["travaux", "Travaux et extraction", "TRV", "#e8b13a"]
];
function serviceIcon(k, c) {
  switch (k) {
    case "commandement": return brandSpark(60, 62, 22, c) + `<ellipse cx="60" cy="62" rx="9" ry="22" fill="none" stroke="${c}" stroke-width="2.5"/>`;
    case "ingenierie": {
      let t = ""; for (let i = 0; i < 8; i++) { const a = i * Math.PI / 4; t += `<rect x="56" y="36" width="8" height="10" fill="${c}" transform="rotate(${i * 45} 60 62)"/>`; void a; }
      return t + `<circle cx="60" cy="62" r="18" fill="${c}"/><circle cx="60" cy="62" r="8" fill="${BRAND_PAL.navy}"/>`;
    }
    case "medical": return `<path d="M52 40h16v14h14v16H68v14H52V70H38V54h14z" fill="${c}"/>`;
    case "pilotage": return `<path d="M60 40 L84 80 L60 70 L36 80 Z" fill="${c}"/><path d="M28 60 H46 M74 60 H92" stroke="${c}" stroke-width="3"/>`;
    case "exploration": return `<circle cx="60" cy="62" r="22" fill="none" stroke="${c}" stroke-width="2.5"/><path d="M60 38 L66 62 L60 86 L54 62Z" fill="${c}"/><path d="M36 62 L60 57 L84 62 L60 67Z" fill="${c}" opacity=".55"/>`;
    case "securite": return `<path d="M60 38 L82 46 V62 Q82 80 60 88 Q38 80 38 62 V46 Z" fill="none" stroke="${c}" stroke-width="3"/>` + brandSpark(60, 62, 12, c);
    case "colons": return `<path d="M60 86 V58" stroke="${c}" stroke-width="3.5"/><path d="M60 62 Q40 60 38 42 Q56 42 60 62Z M60 56 Q78 52 82 36 Q64 36 60 56Z" fill="${c}"/><path d="M36 86 H84" stroke="${c}" stroke-width="3"/>`;
    case "sciences": return `<ellipse cx="60" cy="62" rx="24" ry="9" fill="none" stroke="${c}" stroke-width="2.5"/><ellipse cx="60" cy="62" rx="24" ry="9" fill="none" stroke="${c}" stroke-width="2.5" transform="rotate(60 60 62)"/><ellipse cx="60" cy="62" rx="24" ry="9" fill="none" stroke="${c}" stroke-width="2.5" transform="rotate(-60 60 62)"/><circle cx="60" cy="62" r="5" fill="${c}"/>`;
    case "recherche": return `<circle cx="56" cy="58" r="15" fill="none" stroke="${c}" stroke-width="4"/><path d="M66 69 L82 86" stroke="${c}" stroke-width="6" stroke-linecap="round"/><circle cx="56" cy="58" r="5" fill="${c}"/>`;
    case "intendance": return `<path d="M44 40 V60 M38 40 V54 Q38 60 44 60 Q50 60 50 54 V40 M44 60 V86" stroke="${c}" stroke-width="3.5" fill="none" stroke-linecap="round"/><path d="M74 40 Q84 52 76 64 V86" stroke="${c}" stroke-width="4" fill="none" stroke-linecap="round"/>`;
    case "communications": return `<path d="M60 86 L52 58 H68 Z" fill="${c}"/><circle cx="60" cy="52" r="5" fill="${c}"/><path d="M48 40 Q40 52 48 64 M72 40 Q80 52 72 64 M40 34 Q28 52 40 70 M80 34 Q92 52 80 70" stroke="${c}" stroke-width="3" fill="none" stroke-linecap="round"/>`;
    case "secours": return `<path d="M60 36 Q74 52 70 64 Q78 58 78 50 Q88 64 80 78 Q72 90 60 90 Q48 90 40 78 Q32 64 42 50 Q42 58 50 64 Q46 50 60 36Z" fill="${c}"/><path d="M55 64h10v8h8v10h-8v8H55v-8h-8V72h8z" fill="${BRAND_PAL.navy}"/>`;
    case "travaux": return `<path d="M38 50 Q60 32 82 50 L78 54 Q60 42 42 54Z" fill="${c}"/><path d="M58 46 H62 L66 88 H54Z" fill="${c}"/><path d="M36 86 H84" stroke="${c}" stroke-width="3"/>`;
    case "administration": return `<path d="M40 38 H70 L80 48 V86 H40 Z" fill="none" stroke="${c}" stroke-width="3.5"/><path d="M48 56 H72 M48 66 H72 M48 76 H64" stroke="${c}" stroke-width="3"/>`;
  }
  return "";
}
function servicePatch(k, opts = {}) {
  const s = BRAND_SERVICES.find(x => x[0] === k) || BRAND_SERVICES[0], B = brandOf(opts.brand), P = BRAND_PAL;
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 120 150" role="img" aria-label="Écusson ${brandEsc(s[1])}">
<path d="M6 8 H114 V92 Q114 128 60 146 Q6 128 6 92 Z" fill="${P.ivory}"/>
<path d="M12 14 H108 V90 Q108 122 60 139 Q12 122 12 90 Z" fill="${P.navy}"/>
<rect x="12" y="14" width="96" height="16" fill="${s[3]}"/>
<text x="60" y="26.5" text-anchor="middle" font-family="${BRAND_FONT}" font-weight="700" font-size="11" letter-spacing="3" fill="${P.night}">${brandEsc(B.code)}</text>
${serviceIcon(s[0], s[3])}
<text x="60" y="110" text-anchor="middle" font-family="${BRAND_FONT}" font-weight="700" font-size="15" letter-spacing="4" fill="${P.ivory}">${s[2]}</text>
</svg>`;
}

/* ---------- Bannière de mission (format large, 3:1) ---------- */
function missionBanner(opts = {}) {
  const B = brandOf(opts.brand), P = BRAND_PAL, id = "mb" + Math.random().toString(36).slice(2, 7);
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1500 500" role="img" aria-label="Bannière ${brandEsc(B.mission)}">
<defs>
<linearGradient id="${id}g" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="${P.night}"/><stop offset=".75" stop-color="#14284a"/><stop offset="1" stop-color="#1f3d66"/></linearGradient>
<radialGradient id="${id}h" cx="50%" cy="100%" r="60%"><stop offset="0" stop-color="${P.sky}" stop-opacity=".45"/><stop offset="1" stop-color="${P.sky}" stop-opacity="0"/></radialGradient>
<linearGradient id="${id}p" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="${P.sand}"/><stop offset=".2" stop-color="${P.ochre}"/><stop offset="1" stop-color="#4a2a14"/></linearGradient>
</defs>
<rect width="1500" height="500" fill="url(#${id}g)"/>
${brandStars(320, 1500, 420, 77, 1.7)}
<ellipse cx="1100" cy="250" rx="140" ry="420" fill="none" stroke="${P.sky}" stroke-width="1.4" stroke-dasharray="3 7" opacity=".5"/>
<rect y="300" width="1500" height="200" fill="url(#${id}h)"/>
<ellipse cx="1100" cy="1180" rx="1050" ry="760" fill="url(#${id}p)"/>
<path d="M60 380 C560 350 900 280 1330 128" fill="none" stroke="${P.signal}" stroke-width="2.5" stroke-dasharray="1 9" stroke-linecap="round"/>
${brandShip(1170, 196, 2.1)}
${brandSpark(1352, 112, 34, P.signal)}${brandSpark(1410, 64, 8, P.ivory)}${brandSpark(1290, 58, 6, P.ivory)}${brandSpark(1440, 160, 7, P.ivory)}
<g transform="translate(70 76) scale(${44 / 120})">${alterraMarkG(P.ivory, P.ochre, id + "m")}</g>
${alterraWord(130, 86, 24, P.ivory, 8).svg}
<text x="${130 + alterraWordWidth(24, 8) + 22}" y="108" font-family="${BRAND_FONT}" font-size="17" font-weight="600" letter-spacing="7" fill="${P.sand}">· PROGRAMME D’EXPÉDITION</text>
<text x="66" y="248" font-family="${BRAND_FONT}" font-size="${Math.min(110, 820 / Math.max(1, B.mission.length) / 0.72).toFixed(0)}" font-weight="700" letter-spacing="10" fill="${P.ivory}">${brandEsc(B.mission.toUpperCase())}</text>
<rect x="70" y="276" width="96" height="6" fill="${P.signal}"/>
<text x="186" y="286" font-family="${BRAND_FONT}" font-size="30" font-weight="600" letter-spacing="10" fill="${P.sand}">MISSION ${brandEsc(B.code)}</text>
<text x="70" y="456" font-family="${BRAND_FONT}" font-size="20" letter-spacing="8" fill="${P.ivory}" opacity=".8">${brandEsc(B.motto.toUpperCase())}</text>
</svg>`;
}

/* ---------- Oriflamme verticale ----------
   Largeur fixe de 300 unités, hauteur selon le rapport (r = hauteur / largeur) : la mise en page se resserre ou
   s'aère, et les éléments secondaires disparaissent quand la place manque. pointed : pointe en bas (planche) ;
   sinon rectangle plein avec frange (toile accrochée en jeu). */
function missionPennant(opts = {}) {
  const B = brandOf(opts.brand), P = BRAND_PAL, r = opts.ratio || 8 / 3, W = 300, H = Math.round(W * r), pointed = opts.pointed !== false;
  const id = "pn" + Math.random().toString(36).slice(2, 7), words = B.mission.toUpperCase().split(" "), big = words.slice(1).join(" "), first = words[0];
  const tail = pointed ? 80 : 46, avail = H - 22 - tail;
  const markS = Math.max(120, Math.min(200, avail * 0.3));
  const items = [["mark", markS], ["word", 26], ["rule", 3], ["mission", 34]];
  if (big) items.push(["big", 52]);
  items.push(["code", 20]);
  if (avail > 640) items.push(["spark", 70]);
  const fixed = items.reduce((s, x) => s + x[1], 0), gap = Math.max(10, (avail - fixed) / (items.length + 1));
  let y = 22 + gap, g = "";
  for (const [k, h] of items) {
    if (k === "mark") g += `<g transform="translate(${(W - h) / 2} ${y}) scale(${h / 120})">${alterraMarkG(P.ivory, P.ochre, id + "m")}</g>`;
    if (k === "word") { const w = alterraWordWidth(h, 7); g += alterraWord((W - w) / 2, y, h, P.ivory, 7).svg; }
    if (k === "rule") g += `<rect x="${W / 2 - 40}" y="${y}" width="80" height="3" fill="${P.signal}"/>`;
    if (k === "mission") g += `<text x="${W / 2}" y="${y + h * 0.85}" text-anchor="middle" font-family="${BRAND_FONT}" font-size="${Math.min(h * 1.1, 330 / Math.max(1, first.length) / 0.75).toFixed(1)}" font-weight="700" letter-spacing="5" fill="${P.ivory}">${brandEsc(first)}</text>`;
    if (k === "big") g += `<text x="${W / 2}" y="${y + h * 0.88}" text-anchor="middle" font-family="${BRAND_FONT}" font-size="${h * 1.05}" font-weight="700" letter-spacing="6" fill="${P.sand}">${brandEsc(big)}</text>`;
    if (k === "code") g += `<text x="${W / 2}" y="${y + h * 0.85}" text-anchor="middle" font-family="${BRAND_FONT}" font-size="${h * 1.1}" letter-spacing="8" fill="${P.signal}">${brandEsc(B.code)}</text>`;
    if (k === "spark") g += `<path d="M${W / 2} ${y} V${y + h - 20}" stroke="${P.ivory}" stroke-width="1.5" opacity=".5"/>${brandSpark(W / 2, y + h - 10, 12, P.signal)}`;
    y += h + gap;
  }
  const shape = pointed ? `<path d="M0 0 H${W} V${H - 80} L${W / 2} ${H} L0 ${H - 80} Z" fill="${P.navy}"/>`
    : `<rect width="${W}" height="${H}" fill="${P.navy}"/><rect y="${H - 34}" width="${W}" height="34" fill="${P.ochre}"/>${Array.from({ length: 15 }, (_, i) => `<rect x="${i * 20 + 4}" y="${H - 34}" width="12" height="34" fill="${P.sand}" opacity=".55"/>`).join("")}<rect y="${H - 40}" width="${W}" height="6" fill="${P.sand}"/>`;
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${W} ${H}" role="img" aria-label="Oriflamme ${brandEsc(B.mission)}">
${shape}<rect width="${W}" height="22" fill="${P.ochre}"/><rect x="14" y="22" width="2" height="${H - tail - 26}" fill="${P.ochre}" opacity=".6"/><rect x="${W - 16}" y="22" width="2" height="${H - tail - 26}" fill="${P.ochre}" opacity=".6"/>
${brandStars(Math.round(70 * r / 2.7), W, H - tail, 9, 1.3)}
${g}
</svg>`;
}

/* ---------- Meridian : identité du vaisseau ----------
   Le globe coupé par son méridien, percé par la flèche du vaisseau (même tracé que sur les cartes d'identité).
   Motif de la famille : la ligne de méridien graduée, qui court du haut au bas de chaque toile. */
function meridianMarkG(fg, accent, id) {
  return `<defs><mask id="${id}k"><rect x="-10" y="-10" width="140" height="140" fill="#fff"/><path d="M60 -4 L79.5 79.5 L60 65 L40.5 79.5 Z" fill="#000"/></mask><clipPath id="${id}g"><circle cx="60" cy="68.4" r="43.2"/></clipPath></defs>
<g mask="url(#${id}k)"><circle cx="60" cy="68.4" r="43.2" fill="none" stroke="${fg}" stroke-width="7.2"/><g clip-path="url(#${id}g)" fill="none" stroke="${fg}"><ellipse cx="60" cy="68.4" rx="19.4" ry="43.2" stroke-width="4.4"/><path d="M16 68.4 H104" stroke-width="3.8"/></g></g>
<path d="M60 3.6 L74.4 74.4 L60 62.4 L45.6 74.4 Z" fill="${accent}"/>`;
}
const mrId = () => "mr" + Math.random().toString(36).slice(2, 7);
/* Le nom, étiré à la largeur voulue : jamais plus large que la place donnée. */
const mrText = (x, y, size, txt, fill, sp = 0, anchor = "middle", w = 700, extra = "") => `<text x="${x}" y="${y}" text-anchor="${anchor}" font-family="${BRAND_FONT}" font-size="${size}" font-weight="${w}" letter-spacing="${sp}" fill="${fill}" ${extra}>${brandEsc(txt)}</text>`;
/* Graduation de longitude : un trait tous les dix degrés, plus long tous les trente. */
const mrTicks = (x, y0, y1, dir, col, step = 14) => { let g = ""; for (let i = 0, y = y0; y <= y1 + .1; y += step, i++) g += `<path d="M${x} ${y.toFixed(1)} h${dir * (i % 3 ? 6 : 13)}" stroke="${col}" stroke-width="${i % 3 ? 1.6 : 2.4}"/>`; return g; };
const mrGlobe = (cx, cy, r, col, op = .3) => { let g = `<circle cx="${cx}" cy="${cy}" r="${r}" fill="none" stroke="${col}" stroke-width="2.4"/>`; for (const k of [.24, .5, .74, .92]) g += `<ellipse cx="${cx}" cy="${cy}" rx="${r * k}" ry="${r}" fill="none" stroke="${col}" stroke-width="1.6"/>`; for (const a of [-.75, -.5, -.25, 0, .25, .5, .75]) { const h = Math.sqrt(1 - a * a) * r; g += `<path d="M${cx - h} ${cy + a * r} H${cx + h}" stroke="${col}" stroke-width="1.6"/>`; } return `<g opacity="${op}">${g}</g>`; };

/* Oriflamme du vaisseau, droite ou en pointe : le logo, la ligne graduée, le nom à la verticale, le numéro. */
function meridianPennant(opts = {}) {
  const B = brandOf(opts.brand), P = BRAND_PAL, r = opts.ratio || 8 / 3, W = 300, H = Math.round(W * r), pointed = opts.pointed !== false, id = mrId();
  const words = B.mission.toUpperCase().split(" "), nom = words[0], num = words.slice(1).join(" "), bas = pointed ? 92 : 52, tall = r > 2.2;
  const mark = tall ? 190 : 150, top = tall ? 54 : 40, y0 = top + mark + (tall ? 34 : 22), y1 = H - bas - (tall ? 128 : 62), L = y1 - y0;
  const fond = pointed ? `M0 0 H${W} V${H - 92} L${W / 2} ${H} L0 ${H - 92} Z` : `M0 0 H${W} V${H} H0 Z`;
  let g = `<defs><clipPath id="${id}c"><path d="${fond}"/></clipPath><linearGradient id="${id}f" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0d1a2e"/><stop offset="1" stop-color="#16345e"/></linearGradient></defs>
<g clip-path="url(#${id}c)"><rect width="${W}" height="${H}" fill="url(#${id}f)"/>${mrGlobe(W / 2, H + 40, W * 1.02, P.sky, .28)}
<rect width="${W}" height="20" fill="${P.signal}"/><rect y="20" width="${W}" height="6" fill="${P.night}"/>
<path d="M13 40 V${H} M${W - 13} 40 V${H}" stroke="${P.signal}" stroke-width="3" opacity=".75"/>
<g transform="translate(${(W - mark) / 2} ${top}) scale(${mark / 120})">${meridianMarkG(P.ivory, P.signal, id)}</g>`;
  if (tall) {
    const fs = Math.min(104, L / (nom.length * .74)), sp = Math.max(4, (L - nom.length * fs * .64) / nom.length), cx = W / 2 + fs * .35;
    g += `${mrTicks(34, y0, y1, 1, P.sky)}${mrTicks(W - 34, y0, y1, -1, P.sky)}<g transform="translate(${cx} ${(y0 + y1) / 2 + sp / 2}) rotate(-90)">${mrText(0, 0, fs.toFixed(1), nom, P.ivory, sp.toFixed(1))}</g>`;
    if (num) g += `<path d="M${W / 2 - 62} ${y1 + 22} H${W / 2 + 62}" stroke="${P.signal}" stroke-width="4"/>` + mrText(W / 2 + 6, y1 + 92, 72, num, P.signal, 12);
  } else g += mrText(W / 2 + 3, y0 + 40, Math.min(52, 330 / nom.length), nom, P.ivory, 5) + (num ? mrText(W / 2 + 5, y0 + 104, 62, num, P.signal, 10) : "");
  if (!pointed) g += `<rect y="${H - 34}" width="${W}" height="34" fill="${P.horizon}"/>${Array.from({ length: 15 }, (_, i) => `<rect x="${i * 20 + 4}" y="${H - 34}" width="12" height="34" fill="${P.sky}" opacity=".7"/>`).join("")}<rect y="${H - 41}" width="${W}" height="7" fill="${P.signal}"/>`;
  else g += `<path d="M0 ${H - 92} L${W / 2} ${H} L${W} ${H - 92}" fill="none" stroke="${P.signal}" stroke-width="14"/>`;
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${W} ${H}" role="img" aria-label="Oriflamme du ${brandEsc(B.mission)}">${g}</g></svg>`;
}

/* Écusson du vaisseau : une couronne de longitudes, le logo au centre, l'indicatif et la devise en couronne. */
function meridianCrest(opts = {}) {
  const B = brandOf(opts.brand), P = BRAND_PAL, id = mrId(); let t = "";
  for (let a = 0; a < 360; a += 5) { const l = a % 30 === 0 ? 13 : 7, c = Math.cos(a * Math.PI / 180), s = Math.sin(a * Math.PI / 180); t += `<path d="M${(200 + c * 140).toFixed(1)} ${(200 + s * 140).toFixed(1)} L${(200 + c * (140 - l)).toFixed(1)} ${(200 + s * (140 - l)).toFixed(1)}" stroke="${a % 30 ? P.sky : P.signal}" stroke-width="${a % 30 ? 2 : 4}"/>`; }
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 400" role="img" aria-label="Écusson du ${brandEsc(B.mission)}">
<defs><path id="${id}t" d="M 48 200 A 152 152 0 0 1 352 200"/><path id="${id}b" d="M 29 200 A 171 171 0 0 0 371 200"/><radialGradient id="${id}f" cx="50%" cy="45%" r="60%"><stop offset="0" stop-color="#1f4470"/><stop offset="1" stop-color="${P.night}"/></radialGradient></defs>
<circle cx="200" cy="200" r="197" fill="${P.signal}"/><circle cx="200" cy="200" r="190" fill="#0f2038"/><circle cx="200" cy="200" r="145" fill="${P.ivory}"/><circle cx="200" cy="200" r="140" fill="url(#${id}f)"/>
${t}<g transform="translate(98 84) scale(1.7)">${meridianMarkG(P.ivory, P.signal, id)}</g>
<text font-family="${BRAND_FONT}" font-weight="700" font-size="35" letter-spacing="7" fill="${P.ivory}"><textPath href="#${id}t" startOffset="50%" text-anchor="middle">${brandEsc(B.mission.toUpperCase())}</textPath></text>
<text font-family="${BRAND_FONT}" font-weight="700" font-size="18" letter-spacing="4" fill="${P.sky}"><textPath href="#${id}b" startOffset="50%" text-anchor="middle">${brandEsc(B.motto.toUpperCase())}</textPath></text>
<rect x="22" y="196" width="24" height="8" fill="${P.signal}"/><rect x="354" y="196" width="24" height="8" fill="${P.signal}"/></svg>`;
}

/* Bannière du vaisseau (3:1) : le globe en grand derrière, le logo sur son méridien, le nom et l'indicatif. */
function meridianBanner(opts = {}) {
  const B = brandOf(opts.brand), P = BRAND_PAL, id = mrId(), fs = Math.min(150, 940 / Math.max(1, B.mission.length) / .74);
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1500 500" role="img" aria-label="Bannière du ${brandEsc(B.mission)}">
<defs><linearGradient id="${id}f" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#0c182a"/><stop offset="1" stop-color="#1a3f6e"/></linearGradient><clipPath id="${id}c"><rect width="1500" height="500"/></clipPath></defs>
<g clip-path="url(#${id}c)"><rect width="1500" height="500" fill="url(#${id}f)"/>${mrGlobe(1240, 270, 430, P.sky, .34)}
<rect width="1500" height="16" fill="${P.signal}"/><rect y="484" width="1500" height="16" fill="${P.signal}"/>
<circle cx="1240" cy="262" r="186" fill="#12294a"/><g transform="translate(1066 58) scale(2.9)">${meridianMarkG(P.ivory, P.signal, id)}</g>
${mrText(84, 234, fs.toFixed(0), B.mission.toUpperCase(), P.ivory, 6, "start")}
<rect x="88" y="272" width="870" height="5" fill="${P.signal}"/>${Array.from({ length: 30 }, (_, i) => `<path d="M${90 + i * 30} 277 v${i % 5 ? 9 : 20}" stroke="${P.sky}" stroke-width="${i % 5 ? 2.5 : 4}"/>`).join("")}
${mrText(88, 362, 40, B.motto.toUpperCase(), P.sky, 9, "start", 600)}${mrText(964, 362, 40, B.code, P.signal, 6, "end")}
</g></svg>`;
}
/* Logotype horizontal, sombre ou clair. */
function meridianLockup(opts = {}) {
  const B = brandOf(opts.brand), P = BRAND_PAL, dark = opts.dark !== false, id = mrId(), nom = B.mission.toUpperCase().split(" ")[0], num = B.mission.toUpperCase().split(" ").slice(1).join(" ");
  const bg = dark ? "#0f2038" : P.ivory, fg = dark ? P.ivory : "#0f2038", ac = dark ? P.signal : P.horizon;
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 600 200" role="img" aria-label="${brandEsc(B.mission)}"><rect width="600" height="200" fill="${bg}"/>
<g transform="translate(26 26) scale(1.2)">${meridianMarkG(fg, ac, id)}</g>${mrText(190, 112, Math.min(num ? 56 : 74, (num ? 400 : 470) / nom.length), nom, fg, num ? 4 : 5, "start")}
<rect x="193" y="130" width="380" height="4" fill="${ac}"/>${num ? mrText(578, 112, Math.min(56, 400 / nom.length), num, ac, 4, "end") : ""}${mrText(193, 160, 17, B.motto.toUpperCase(), fg, 4.4, "start", 600)}</svg>`;
}
function meridianStacked(opts = {}) {
  const B = brandOf(opts.brand), P = BRAND_PAL, id = mrId(), w = B.mission.toUpperCase().split(" ");
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 400" role="img" aria-label="${brandEsc(B.mission)}, logotype vertical"><rect width="400" height="400" fill="#0f2038"/><rect x="10" y="10" width="380" height="380" fill="none" stroke="${P.horizon}" stroke-width="4"/>
<g transform="translate(100 30) scale(1.667)">${meridianMarkG(P.ivory, P.signal, id)}</g>${mrText(203, 304, Math.min(62, 480 / w[0].length), w[0], P.ivory, 6)}
<path d="M40 340 H150 M250 340 H360" stroke="${P.signal}" stroke-width="4"/>${mrText(203, 356, 46, w.slice(1).join(" ") || B.code, P.signal, 6)}</svg>`;
}

/* Fond plein (toiles en jeu, écussons isolés). */
function brandPlaque(inner, vw, vh, w, h, bg = BRAND_PAL.night, pad = 0.08) {
  const s = Math.min(w * (1 - 2 * pad) / vw, h * (1 - 2 * pad) / vh);
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${w} ${h}"><rect width="${w}" height="${h}" fill="${bg}"/><g transform="translate(${(w - vw * s) / 2} ${(h - vh * s) / 2}) scale(${s})">${inner.replace(/<svg[^>]*>|<\/svg>/g, "")}</g></svg>`;
}

/* Les planches de la page Branding : [clé, titre, usage, fonction de dessin]. */
const BRAND_BOARDS = [
  ["patch", "Écusson de mission", "Épaule gauche des uniformes, écrans d’accueil, documents officiels de la mission.", (b) => missionPatch({ brand: b })],
  ["banner", "Bannière de mission", "Écran du hangar, page d’accueil, en-tête de communiqué.", (b) => missionBanner({ brand: b })],
  ["lockup", "Alterra · logotype horizontal", "En-tête des documents de la compagnie, écrans des terminaux.", (b) => alterraLockup({ brand: b })],
  ["lockup-light", "Alterra · version claire", "Impression, fonds clairs.", (b) => alterraLockup({ brand: b, dark: false })],
  ["stacked", "Alterra · logotype vertical", "Avatar, icône, tampon.", (b) => alterraStacked({ brand: b })],
  ["pennant", "Oriflamme", "Couloirs, hangar, écrans en portrait. En jeu : 2, 3, 4, 5, 7 et 9 blocs de haut.", (b) => missionPennant({ brand: b })],
  ["mr-crest", "Meridian · écusson", "Équipage du vaisseau, sas, uniformes de bord.", (b) => meridianCrest({ brand: b })],
  ["mr-banner", "Meridian · bannière", "Passerelle, hangar, salle de réunion.", (b) => meridianBanner({ brand: b })],
  ["mr-lockup", "Meridian · logotype horizontal", "Écrans, documents de bord, panneaux.", (b) => meridianLockup({ brand: b })],
  ["mr-lockup-light", "Meridian · version claire", "Impression, fonds clairs.", (b) => meridianLockup({ brand: b, dark: false })],
  ["mr-stacked", "Meridian · logotype vertical", "Avatar, icône, tampon.", (b) => meridianStacked({ brand: b })],
  ["mr-pennant", "Meridian · oriflamme", "Coursives, quartiers. En jeu, droite ou en pointe : 2, 3, 4, 5, 7 et 9 blocs de haut.", (b) => meridianPennant({ brand: b })],
  ["mark", "Alterra · monogramme", "Petits formats, gravure sur les portes et les caisses.", () => brandPlaque(alterraMark(120), 120, 120, 400, 400, BRAND_PAL.night, 0.14)]
];

/* Toiles en jeu (tableaux du mod) : [nom, largeur, hauteur en blocs, dessin]. Rendues à 64 pixels par bloc. */
const BRAND_PAINTINGS = (b) => {
  const out = [];
  for (const h of [2, 3, 4, 5, 7, 9]) { const w = Math.max(1, Math.round(h * 0.375)); out.push([`oriflamme_${h}`, w, h, () => missionPennant({ brand: b, ratio: h / w, pointed: false })]); }
  for (const n of [1, 2, 3, 4]) out.push([`ecusson_mission_${n}`, n, n, () => brandPlaque(missionPatch({ brand: b }), 400, 400, 400, 400, BRAND_PAL.night, 0.03)]);
  for (const n of [1, 2, 3, 4, 5]) out.push([`banniere_mission_${n}`, 3 * n, n, () => missionBanner({ brand: b })]);
  for (const n of [1, 2, 3]) { out.push([`alterra_${n}`, 3 * n, n, () => alterraLockup({ brand: b, ratio: 3 })]); out.push([`alterra_clair_${n}`, 3 * n, n, () => alterraLockup({ brand: b, ratio: 3, dark: false })]); }
  for (const n of [1, 2, 3, 4]) out.push([`alterra_vertical_${n}`, n, n, () => alterraStacked({ brand: b })]);
  for (const n of [1, 2, 3]) out.push([`alterra_monogramme_${n}`, n, n, () => brandPlaque(alterraMark(120), 120, 120, 400, 400, BRAND_PAL.night, 0.14)]);
  for (const h of [2, 3, 4, 5, 7, 9]) { const w = Math.max(1, Math.round(h * 0.375)); out.push([`meridian_pointe_${h}`, w, h, () => meridianPennant({ brand: b, ratio: h / w })]); }
  for (const h of [2, 3, 4, 5, 7, 9]) { const w = Math.max(1, Math.round(h * 0.375)); out.push([`meridian_oriflamme_${h}`, w, h, () => meridianPennant({ brand: b, ratio: h / w, pointed: false })]); }
  for (const n of [1, 2, 3, 4]) out.push([`meridian_ecusson_${n}`, n, n, () => meridianCrest({ brand: b })]);
  for (const n of [1, 2, 3, 4, 5]) out.push([`meridian_banniere_${n}`, 3 * n, n, () => meridianBanner({ brand: b })]);
  for (const n of [1, 2, 3]) { out.push([`meridian_logo_${n}`, 3 * n, n, () => meridianLockup({ brand: b })]); out.push([`meridian_logo_clair_${n}`, 3 * n, n, () => meridianLockup({ brand: b, dark: false })]); }
  for (const n of [1, 2, 3, 4]) out.push([`meridian_vertical_${n}`, n, n, () => meridianStacked({ brand: b })]);
  for (const n of [1, 2, 3]) out.push([`meridian_monogramme_${n}`, n, n, () => brandPlaque(meridianMarkG(BRAND_PAL.ivory, BRAND_PAL.signal, mrId()), 120, 120, 400, 400, "#0f2038", 0.12)]);
  for (const [k] of BRAND_SERVICES) for (const n of [1, 2]) out.push([`service_${k}_${n}`, n, n, () => brandPlaque(servicePatch(k, { brand: b }), 120, 150, 400, 400, BRAND_PAL.night, 0.06)]);
  return out;
};
