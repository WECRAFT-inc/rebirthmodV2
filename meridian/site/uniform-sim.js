/* =====================================================================
   Ressources orga : simulateur d'uniformes.
   Port fidèle de UniformPainter (mod) : mêmes textures, mêmes insignes, même ceinture, mêmes écussons.
   Les textures viennent de sim/hd (mod) et sim/basic (pack « uniformes basiques »).
   ===================================================================== */
const UP = (() => {
  const A = (c) => c >>> 24;
  const mk = (a, r, g, b) => (((a & 255) << 24) | ((r & 255) << 16) | ((g & 255) << 8) | (b & 255)) >>> 0;
  class Img {
    constructor(w, h, px) { this.w = w; this.h = h; this.px = px || new Uint32Array(w * h); }
    get(x, y) { return x < 0 || y < 0 || x >= this.w || y >= this.h ? 0 : this.px[y * this.w + x]; }
    set(x, y, c) { if (x >= 0 && y >= 0 && x < this.w && y < this.h) this.px[y * this.w + x] = c >>> 0; }
    copy() { return new Img(this.w, this.h, new Uint32Array(this.px)); }
  }
  const TIER = { leather: 0xFF7A4A2A, chainmail: 0xFF9A9A9A, iron: 0xFFDCDCDC, gold: 0xFFE8C04A, diamond: 0xFF4EE0E0, netherite: 0xFF5A4A63, turtle: 0xFF3FA34A };
  const tierColor = (t) => (TIER[t] || 0) >>> 0;
  function shade(c, f) {
    const r = Math.min(255, Math.floor(((c >>> 16) & 255) * f)), g = Math.min(255, Math.floor(((c >>> 8) & 255) * f)), b = Math.min(255, Math.floor((c & 255) * f));
    return mk(A(c), r, g, b);
  }
  function blend(dst, src) {
    const a = A(src);
    if (a === 0) return dst;
    if (a === 255 || A(dst) === 0) return src;
    const t = a / 255;
    return mk(255, Math.floor(((src >>> 16) & 255) * t + ((dst >>> 16) & 255) * (1 - t)), Math.floor(((src >>> 8) & 255) * t + ((dst >>> 8) & 255) * (1 - t)), Math.floor((src & 255) * t + (dst & 255) * (1 - t)));
  }
  function fillOpaque(im, x0, y0, w, h, c) { for (let x = x0; x < x0 + w; x++) for (let y = y0; y < y0 + h; y++) if (A(im.get(x, y)) !== 0) im.set(x, y, c); }
  function braid(im, x0, y0, w, h, c) { for (let k = 0; k < h; k++) fillOpaque(im, x0, y0 + k, w, 1, k === 0 ? shade(c, 1.3) : k === h - 1 ? shade(c, 0.65) : c); }
  const idiv = (a, b) => Math.trunc(a / b);

  function paintLayer1(im, template, kind, count, color, tier, name, patch, left, unitPatchD, eva) {
    const S = idiv(im.w, 64);
    if (!eva) belt(im, tier);
    const n = kind === "none" ? 0 : Math.max(0, Math.min(5, count));
    const ax = 40 * S, ay = 20 * S, aw = 16 * S, faceH = 12 * S, u = idiv(S, 8) === 0 ? 1 : idiv(S, 8);
    if (kind === "bar") for (let i = 0; i < n; i++) braid(im, ax, ay + faceH - 16 * u - i * 7 * u, aw, 4 * u, color);
    if (kind === "star") {
      braid(im, ax, ay + faceH - 20 * u, aw, 7 * u, color);
      const k3 = Math.min(n, 3);
      for (let i = 0; i < k3; i++) for (let f = 0; f < 4; f++) star(im, ax + f * 4 * S + 16 * u - (k3 - 1) * 5 * u + i * 10 * u, ay + faceH - 30 * u, 4 * u, color);
    }
    if (kind === "chevron" && !left) for (let i = 0; i < n; i++) {
      const top = ay + 44 * u + i * 8 * u, t = 4 * u;
      line(im, ax + u, top, ax + 16 * u, top + 10 * u, t, color);
      line(im, ax + 16 * u, top + 10 * u, ax + 31 * u, top, t, color);
    }
    const fx = 20 * S, fy = 20 * S;
    if (n > 0 && !eva) for (let side = 0; side < 2; side++) {
      const x0 = side === 0 ? fx + 5 * u : fx + 64 * u - 18 * u, y0 = fy + u, w = 13 * u, h = 8 * u;
      for (let x = 0; x < w; x++) for (let y = 0; y < h; y++) {
        const edge = x === 0 || y === 0 || x === w - 1 || y === h - 1;
        im.set(x0 + x, y0 + y, edge ? color : y === 1 ? shade(color, 0.5) : shade(color, 0.32));
      }
      const k = Math.min(n, 3);
      for (let i = 0; i < k; i++) {
        const cx = x0 + idiv(w, 2) - idiv((k - 1) * 4 * u, 2) + i * 4 * u, cy = y0 + 4 * u;
        if (kind === "bar") { for (let b = -2 * u; b <= 2 * u; b++) { im.set(cx, cy + b, shade(color, 1.3)); im.set(cx + 1, cy + b, color); } }
        else if (kind === "star") star(im, cx, cy, 2 * u, color);
        else { im.set(cx - 1, cy - 1, color); im.set(cx, cy, color); im.set(cx + 1, cy - 1, color); im.set(cx, cy + 1, shade(color, 0.7)); }
      }
    }
    if (!eva && name && name.trim() && backName(template)) {
      const parts = clean(name).trim().split(/\s+/);
      const l2 = parts[parts.length - 1];
      const bx = 32 * S, by = 20 * S + 12 * u, bw = 8 * S;
      const nm = fitText(l2, 12);
      const scale = textWidth(nm) * 2 + 2 <= 54 ? 2 : 1;
      const tw = textWidth(nm) * scale * u, bh = (5 * scale + 4) * u;
      for (let x = 4 * u; x < bw - 4 * u; x++) for (let y = 0; y < bh; y++) im.set(bx + x, by + y, y === 0 || y === bh - 1 ? 0xFF0B0E12 : 0xFF161B22);
      text(im, bx + idiv(bw - tw, 2), by + 2 * u, nm, 0xFFE9EDF0, scale * u);
    }
    if (patch) {
      const px0 = ax + idiv(4 * S - patch.w, 2), py0 = ay + 7 * u;
      for (let x = 0; x < patch.w; x++) for (let y = 0; y < patch.h; y++) {
        const src = patch.get(left ? patch.w - 1 - x : x, y), dx = px0 + x, dy = py0 + y;
        if (A(im.get(dx, dy)) !== 0) im.set(dx, dy, blend(im.get(dx, dy), src));
      }
    }
    if (left && unitPatchD) {
      const up = unitPatch(unitPatchD, 26 * u, 30 * u);
      const px0 = ax + idiv(4 * S - up.w, 2), py0 = ay + 42 * u;
      for (let x = 0; x < up.w; x++) for (let y = 0; y < up.h; y++) {
        const dx = px0 + x, dy = py0 + y;
        if (A(im.get(dx, dy)) !== 0) im.set(dx, dy, blend(im.get(dx, dy), up.get(up.w - 1 - x, y)));
      }
    }
  }
  const BACK = new Set(["equipage", "armee", "securite", "pilote", "ingenieur", "explorateur", "logistique", "communications", "chercheur", "technicien", "pompier", "mineur", "raffineur", "constructeur", "entretien"]);
  const backName = (t) => BACK.has(t);

  function belt(im, tier) {
    const base = tierColor(tier);
    if (base === 0) return;
    const S = idiv(im.w, 64), u = Math.max(1, idiv(S, 8)), y0 = 30 * S, x0 = 16 * S, x1 = 40 * S, bh = S;
    const bx0 = 20 * S + 27 * u, bx1 = 20 * S + 37 * u;
    for (let x = x0; x < x1; x++) for (let k = 0; k < bh; k++) {
      const y = y0 + k;
      if (A(im.get(x, y)) === 0) continue;
      let c = shade(base, k === 0 ? 1.3 : k === bh - 1 ? 0.6 : 1.0);
      const lx = x - x0;
      switch (tier) {
        case "leather": if (k === idiv(bh, 2) && lx % 3 === 0) c = shade(base, 1.7); break;
        case "chainmail": if (k > 0 && k < bh - 1) c = ((idiv(lx, u) + idiv(k, u)) % 2 === 0) ? shade(base, 1.25) : shade(base, 0.7); break;
        case "iron": if (lx % (6 * u) === 0) c = shade(base, 0.62); else if (k === 2 && lx % (6 * u) === 3 * u) c = 0xFF6E6E6E; break;
        case "gold": if ((lx + k * 2) % (9 * u) < 2 * u) c = 0xFFFFF2B0; break;
        case "diamond": { const m = lx % (8 * u); if (k >= 2 && k <= bh - 3 && m >= 3 * u && m < 5 * u) c = (k === 2 && m === 3 * u) ? 0xFFFFFFFF : 0xFF8FF8F8; else if (k > 0 && k < bh - 1) c = 0xFF2E6E78; break; }
        case "netherite": if (k === idiv(bh, 2)) c = 0xFFE0602A; break;
        case "turtle": if (k > 0 && k < bh - 1 && (idiv(lx, 2 * u) + idiv(k, 2 * u)) % 2 === 0) c = shade(base, 1.3); break;
      }
      if (x >= bx0 && x < bx1) c = buckle(tier, x - bx0, k, bx1 - bx0, bh);
      im.set(x, y, c);
    }
  }
  function buckle(tier, x, y, w, h) {
    const metal = { leather: 0xFFB08A3A, gold: 0xFFF6D25A, diamond: 0xFFBFF6F6, netherite: 0xFF4A3F52, turtle: 0xFF9AC08A }[tier] || 0xFFC9CFD4;
    const frame = x < 1 || y < 1 || x >= w - 1 || y >= h - 1 || x === idiv(w, 2);
    if (tier === "diamond" && x >= idiv(w, 2) - 1 && x <= idiv(w, 2) && y >= idiv(h, 2) - 1 && y <= idiv(h, 2)) return 0xFF7FF2F2;
    return frame ? (y === 0 ? shade(metal, 1.25) : metal) : shade(metal, 0.55);
  }

  const FONT_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-.' ";
  const FONT = ["010101111101101", "110101110101110", "011100100100011", "110101101101110", "111100110100111", "111100110100100",
    "011100101101011", "101101111101101", "111010010010111", "001001001101010", "101101110101101", "100100100100111",
    "101111101101101", "110101101101101", "010101101101010", "110101110100100", "010101101110011", "110101110101101",
    "011100010001110", "111010010010010", "101101101101111", "101101101101010", "101101111111101", "101101010101101",
    "101101010010010", "111001010100111", "111101101101111", "010110010010111", "110001010100111", "110001010001110",
    "101101111001001", "111100110001110", "011100111101111", "111001010010010", "111101111101111", "111101111001110",
    "000000111000000", "000000000000010", "010010000000000", "000000000000000"];
  function clean(s) { return [...String(s || "").normalize("NFD").replace(/\p{M}/gu, "").toUpperCase()].filter(c => FONT_CHARS.includes(c)).join(""); }
  function fitText(s, max) { s = clean(s); return s.length <= max ? s : s.slice(0, max - 1) + "."; }
  const textWidth = (s) => Math.max(0, s.length * 4 - 1);
  function text(im, x, y, s, c, px) {
    for (const ch of s) {
      const idx = FONT_CHARS.indexOf(ch);
      if (idx >= 0) { const g = FONT[idx]; for (let r = 0; r < 5; r++) for (let col = 0; col < 3; col++) if (g[r * 3 + col] === "1") for (let a = 0; a < px; a++) for (let b = 0; b < px; b++) im.set(x + col * px + a, y + r * px + b, c); }
      x += 4 * px;
    }
  }

  const SHAPES = ["shield", "circle", "square", "diamond"];
  const ICONS = ["star", "gear", "cross", "wings", "compass", "sprout", "atom", "skull", "anchor", "bolt", "eye", "planet", "sword", "wrench", "flame"];
  const ICON_BITS = ["0001000000100011111110111110001110001101101000001", "0101010111111101101101100011011011011111110101010",
    "0011100001110011111111111111111111100111000011100", "0000000100000111000111111111011111000111000001000",
    "0001000000100000111001110111001110000010000001000", "1100011111011101101100011100000100000010000111110",
    "0110110100100101010100011100010101010010010110110", "0111110111111110010011111111011111001010100000000",
    "0011100000100001111100001000100100101010100011100", "0000110000110000110000111110000110000110000110000",
    "0000000011111011000111001001110001101111100000000", "0001110001111111111110111110111111101111100011100",
    "0000001000001000001001001000011000001100001001000", "0110000100100010010000110100000001000000010000000",
    "0001000001100000111000111100011111011101110111110"];
  const hex = (s, d) => /^[0-9a-fA-F]{6}$/.test(s || "") ? s.toLowerCase() : d;
  function cleanPatch(d) {
    if (!d) return "";
    const p = d.split(";");
    if (p.length < 6) return "";
    return [SHAPES.includes(p[0]) ? p[0] : "shield", hex(p[1], "13233b"), hex(p[2], "e0b94a"), ICONS.includes(p[3]) ? p[3] : "star", hex(p[4], "e0b94a"), fitText(p[5], 4).replace(/\./g, "")].join(";");
  }
  function inside(shape, x, y, w, h) {
    const cx = w / 2, dx = Math.abs(x - cx) / cx, dy = (y - h / 2) / (h / 2);
    if (shape === "circle") return dx * dx + dy * dy <= 1;
    if (shape === "diamond") return dx + Math.abs(dy) <= 1;
    if (shape === "square") { const r = 0.18, ex = Math.max(0, dx - (1 - r)), ey = Math.max(0, Math.abs(dy) - (1 - r)); return ex * ex + ey * ey <= r * r; }
    const t = (y - h * 0.5) / (h * 0.5);
    return y < h * 0.5 ? true : dx <= Math.sqrt(Math.max(0, 1 - t * t));
  }
  function unitPatch(design, w, h) {
    const im = new Img(w, h), d = cleanPatch(design);
    if (!d) return im;
    const p = d.split(";");
    const bg = (0xFF000000 | parseInt(p[1], 16)) >>> 0, bd = (0xFF000000 | parseInt(p[2], 16)) >>> 0, fg = (0xFF000000 | parseInt(p[4], 16)) >>> 0;
    const b = Math.max(1, idiv(w, 13));
    for (let x = 0; x < w; x++) for (let y = 0; y < h; y++) {
      const cx = x + .5, cy = y + .5;
      if (!inside(p[0], cx, cy, w, h)) continue;
      const edge = !inside(p[0], cx - b, cy, w, h) || !inside(p[0], cx + b, cy, w, h) || !inside(p[0], cx, cy - b, w, h) || !inside(p[0], cx, cy + b, w, h);
      im.set(x, y, edge ? (y < idiv(h, 3) ? shade(bd, 1.15) : bd) : (((x + y) & 1) === 0 ? shade(bg, 1.05) : bg));
    }
    const bits = ICON_BITS[Math.max(0, ICONS.indexOf(p[3]))], hasText = p[5] !== "";
    const s = Math.max(1, Math.min(idiv(w - 4 * b, 7), idiv(h - (hasText ? 10 : 4) * b, 7)));
    const ix = idiv(w - 7 * s, 2), iy = hasText ? Math.max(2 * b, idiv(h, 2) - 7 * s + b) : idiv(h - 7 * s, 2) - (p[0] === "shield" ? b : 0);
    for (let r = 0; r < 7; r++) for (let c = 0; c < 7; c++) if (bits[r * 7 + c] === "1") for (let a = 0; a < s; a++) for (let e = 0; e < s; e++) im.set(ix + c * s + a, iy + r * s + e, a === 0 && e === 0 ? shade(fg, 1.25) : fg);
    if (hasText) { const ts = Math.max(1, idiv(s, 2)), tw = textWidth(p[5]) * ts; text(im, idiv(w - tw, 2), iy + 7 * s + Math.max(1, idiv(s, 2)), p[5], fg, ts); }
    return im;
  }
  function paintParts(im, kind, count, color) {
    const S = idiv(im.w, 64), n = kind === "none" ? 0 : Math.max(0, Math.min(4, count));
    if (n > 0) for (let x = 0; x < 40 * S; x++) for (let k = 0; k < S; k++) im.set(x, 29 * S + k, k === 0 ? shade(color, 1.35) : (x % 3 === 0 ? shade(color, 0.7) : color));
    for (const uu of [5, 25]) {
      const x0 = uu * S, y0 = 24 * S, sz = 5 * S;
      if (kind === "bar") for (let i = 0; i < n; i++) braid(im, x0 + idiv(sz, 2) - idiv((n - 1) * 7 * S, 16) + idiv(i * 7 * S, 8) - idiv(S, 4), y0 + idiv(7 * S, 8), Math.max(2, idiv(3 * S, 8)), idiv(26 * S, 8), color);
      else if (kind === "star") for (let i = 0; i < n; i++) star(im, x0 + idiv(sz, 2) - idiv((n - 1) * 9 * S, 16) + idiv(i * 9 * S, 8), y0 + idiv(sz, 2), Math.max(3, idiv(4 * S, 8)), color);
      else if (kind === "chevron") for (let i = 0; i < n; i++) braid(im, x0 + idiv(6 * S, 8), y0 + idiv(8 * S, 8) + idiv(i * 6 * S, 8), sz - idiv(12 * S, 8), Math.max(2, idiv(2 * S, 8)), color);
    }
  }
  function line(im, x0, y0, x1, y1, t, c) {
    const steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
    for (let k = 0; k <= steps; k++) {
      const x = x0 + idiv((x1 - x0) * k, Math.max(1, steps)), y = y0 + idiv((y1 - y0) * k, Math.max(1, steps));
      for (let j = 0; j < t; j++) if (A(im.get(x, y + j)) !== 0) im.set(x, y + j, j === 0 ? shade(c, 1.3) : j === t - 1 ? shade(c, 0.7) : c);
    }
  }
  function star(im, cx, cy, r, c) {
    const xs = [], ys = [];
    for (let i = 0; i < 10; i++) { const a = -Math.PI / 2 + i * Math.PI / 5, rr = i % 2 === 0 ? r : r * 0.45; xs.push(cx + rr * Math.cos(a)); ys.push(cy + rr * Math.sin(a)); }
    for (let x = cx - r - 1; x <= cx + r + 1; x++) for (let y = cy - r - 1; y <= cy + r + 1; y++) {
      let inn = false;
      for (let i = 0, j = 9; i < 10; j = i++) if ((ys[i] > y + .5) !== (ys[j] > y + .5) && x + .5 < (xs[j] - xs[i]) * (y + .5 - ys[i]) / (ys[j] - ys[i]) + xs[i]) inn = !inn;
      if (inn) im.set(x, y, y < cy ? shade(c, 1.2) : c);
    }
  }
  const SERVICE = { ia_bord: "ia", officier: "commandement", armee: "securite", armee_officier: "securite", securite: "securite", colon: "colons", ingenieur: "ingenierie", medecin: "medical", pilote: "pilotage", explorateur: "exploration", scientifique: "sciences", chercheur: "recherche", agronome: "colons", cuisinier: "intendance", logistique: "intendance", communications: "communications", administration: "administration", accueil: "administration", technicien: "ingenierie", medecin_bord: "medical", infirmier: "medical", pompier: "secours", mineur: "travaux", raffineur: "travaux", constructeur: "travaux", entretien: "travaux" };
  const servicePatch = (t) => SERVICE[t] || "alterra";
  const cap = (t) => ["officier", "armee_officier", "securite"].includes(t);
  const epaulettes = (t) => ["equipage", "officier", "armee_officier", "securite", "pilote", "communications", "administration", "medecin_bord", "accueil", "ia_bord"].includes(t);
  const holster = (t) => ["armee", "armee_officier", "securite"].includes(t);
  const pouch = (t) => ["ingenieur", "explorateur", "armee", "colon", "agronome", "logistique", "technicien", "mineur", "constructeur", "entretien", "pompier"].includes(t);
  const pack = (t) => t === "explorateur";
  return { Img, paintLayer1, paintParts, unitPatch, cleanPatch, servicePatch, cap, epaulettes, holster, pouch, pack, SHAPES, ICONS, backName, clean };
})();

/* ---------------------------------------------------------------- chargement des textures */
const SIM = {
  skin: null, skinName: "", slim: false, template: "equipage", grade: "", tier: "none", basic: false,
  name: "", patchOn: false, patch: { shape: "shield", bg: "13233b", bd: "e0b94a", icon: "star", fg: "e0b94a", txt: "ALPH" },
  yaw: -0.5, pitch: 0.12, gallery: null, busy: false, err: ""
};
const SIM_IMG = new Map();
function simLoad(url) {
  if (SIM_IMG.has(url)) return SIM_IMG.get(url);
  const p = new Promise((res) => {
    const im = new Image();
    im.onload = () => {
      const c = document.createElement("canvas"); c.width = im.width; c.height = im.height;
      const x = c.getContext("2d"); x.drawImage(im, 0, 0);
      const d = x.getImageData(0, 0, im.width, im.height).data, px = new Uint32Array(im.width * im.height);
      for (let i = 0; i < px.length; i++) px[i] = ((d[i * 4 + 3] << 24) | (d[i * 4] << 16) | (d[i * 4 + 1] << 8) | d[i * 4 + 2]) >>> 0;
      res(new UP.Img(im.width, im.height, px));
    };
    im.onerror = () => res(null);
    im.src = url;
  });
  SIM_IMG.set(url, p);
  return p;
}
/* Pack basique : sa texture si elle existe, sinon celle du mod. */
async function simBase(path) {
  if (SIM.basic) { const b = await simLoad("sim/basic/" + path + ".png"); if (b) return b; }
  return simLoad("sim/hd/" + path + ".png");
}
function simCanvas(img) {
  const c = document.createElement("canvas"); c.width = img.w; c.height = img.h;
  const x = c.getContext("2d"), id = x.createImageData(img.w, img.h), d = id.data;
  for (let i = 0; i < img.px.length; i++) { const v = img.px[i]; d[i * 4] = (v >>> 16) & 255; d[i * 4 + 1] = (v >>> 8) & 255; d[i * 4 + 2] = v & 255; d[i * 4 + 3] = v >>> 24; }
  x.putImageData(id, 0, 0);
  return c;
}
/* Skin par défaut : un personnage neutre dessiné ici (aucune texture Mojang). */
function simDefaultSkin() {
  const c = document.createElement("canvas"); c.width = 64; c.height = 64;
  const x = c.getContext("2d");
  const box = (u, v, w, h, d, col) => { x.fillStyle = col; x.fillRect(u, v, 2 * (w + d), d + h); };
  box(0, 0, 8, 8, 8, "#c99a74");                       // tête
  x.fillStyle = "#4a3326"; x.fillRect(8, 0, 8, 8); x.fillRect(0, 8, 32, 2);   // cheveux
  x.fillStyle = "#2b2b2b"; x.fillRect(10, 12, 1, 1); x.fillRect(13, 12, 1, 1); // yeux
  x.fillStyle = "#a8745a"; x.fillRect(11, 14, 2, 1);
  box(16, 16, 8, 12, 4, "#5f6b78"); box(40, 16, 4, 12, 4, "#c99a74"); box(32, 48, 4, 12, 4, "#c99a74");
  box(0, 16, 4, 12, 4, "#3a4150"); box(16, 48, 4, 12, 4, "#3a4150");
  return c;
}
function simSkinImg() { return SIM.skin || (SIM.skinDefault || (SIM.skinDefault = simDefaultSkin())); }

/* Spécification de la tenue (comme compileUniforms + l'écusson et le nom). */
function simSpec(template) {
  const g = (MC.gradesOf(V) || []).find(x => x.id === SIM.grade);
  const ins = g ? g.insignia : { kind: "none", count: 0, color: "#c9d3d8" };
  const p = SIM.patch;
  return { t: template || SIM.template, kind: ins.kind, n: ins.count, color: (0xFF000000 | parseInt(String(ins.color).replace("#", ""), 16)) >>> 0,
    tier: SIM.tier, name: SIM.name, unit: SIM.patchOn ? UP.cleanPatch([p.shape, p.bg, p.bd, p.icon, p.fg, p.txt].join(";")) : "" };
}
/* Les quatre textures composées, exactement comme ClientUniforms.texture. */
async function simCompose(s) {
  if (s.t === "civil") return null;
  if (s.t === "ia_holo") return { t: s.t, holo: true };
  let t = s.t;
  if (!(await simBase(t + "_1"))) t = "equipage";
  const [l1, l2, parts, svc, mission] = await Promise.all([simBase(t + "_1"), simBase(t + "_2"), simBase("parts/" + t), simBase("patch/" + UP.servicePatch(t)), simBase("patch/mission")]);
  if (!l1) return null;
  const R = l1.copy(), L = l1.copy();
  UP.paintLayer1(R, t, s.kind, s.n, s.color, s.tier, s.name, svc, false, s.unit, false);
  UP.paintLayer1(L, t, s.kind, s.n, s.color, s.tier, s.name, mission, true, s.unit, false);
  let P = null;
  if (parts) { P = parts.copy(); UP.paintParts(P, s.kind, s.n, s.color); }
  return { t, R: simCanvas(R), L: simCanvas(L), L2: l2 ? simCanvas(l2) : null, P: P ? simCanvas(P) : null };
}

/* ---------------------------------------------------------------- scène 3D (même géométrie que le jeu) */
function simTex(canvas) { const t = new THREE.CanvasTexture(canvas); t.magFilter = THREE.NearestFilter; t.minFilter = THREE.NearestFilter; t.generateMipmaps = false; return t; }
function simUV(g, u, v, w, h, d, tw, th, mirror) {
  const F = (x1, y1, x2, y2) => { if (mirror) [x1, x2] = [x2, x1]; return [[x1 / tw, 1 - y2 / th], [x2 / tw, 1 - y2 / th], [x2 / tw, 1 - y1 / th], [x1 / tw, 1 - y1 / th]]; };
  const top = F(u + d, v, u + w + d, v + d), bottom = F(u + w + d, v, u + w * 2 + d, v + d), left = F(u, v + d, u + d, v + d + h), front = F(u + d, v + d, u + w + d, v + d + h), right = F(u + w + d, v + d, u + w + 2 * d, v + h + d), back = F(u + w + 2 * d, v + d, u + 2 * w + 2 * d, v + h + d);
  let R = right, L = left; if (mirror) { R = left; L = right; }
  const o = [[R[3], R[2], R[0], R[1]], [L[3], L[2], L[0], L[1]], [top[3], top[2], top[0], top[1]], [bottom[0], bottom[1], bottom[3], bottom[2]], [front[3], front[2], front[0], front[1]], [back[3], back[2], back[0], back[1]]];
  const a = []; for (const f of o) for (const p of f) a.push(p[0], p[1]);
  g.attributes.uv.set(new Float32Array(a)); g.attributes.uv.needsUpdate = true;
}
function simCube(group, tex, tw, th, P, O, S, g, uv, mirror) {
  const [px, py, pz] = P, [ox, oy, oz] = O, [w, h, d] = S;
  const geo = new THREE.BoxGeometry(w + 2 * g, h + 2 * g, d + 2 * g); simUV(geo, uv[0], uv[1], w, h, d, tw, th, mirror);
  const m = new THREE.Mesh(geo, new THREE.MeshLambertMaterial({ map: tex, transparent: true, alphaTest: 0.1, side: THREE.DoubleSide }));
  m.position.set(px + ox + w / 2, 24 - (py + oy + h / 2), -(pz + oz + d / 2)); group.add(m);
}
/* Skin holographique : bleu translucide et lignes de balayage (en jeu, les rais défilent). */
function simHoloSkin(sk) {
  const k = 8, c = document.createElement("canvas"); c.width = sk.width * k; c.height = sk.height * k;
  const x = c.getContext("2d", { willReadFrequently: true }); x.imageSmoothingEnabled = false; x.drawImage(sk, 0, 0, c.width, c.height);
  const id = x.getImageData(0, 0, c.width, c.height), d = id.data;
  for (let i = 0; i < d.length; i += 4) {
    if (d[i + 3] < 10) continue;
    const l = Math.pow((d[i] * 0.3 + d[i + 1] * 0.59 + d[i + 2] * 0.11) / 255, 0.75), y = Math.floor(i / 4 / c.width), s = y % 6 === 0 ? 1.35 : 1;
    d[i] = Math.min(255, (24 + 150 * l * l) * s); d[i + 1] = Math.min(255, (78 + 178 * l) * s); d[i + 2] = Math.min(255, (150 + 127 * l) * s); d[i + 3] = 150 + 60 * l;
  }
  x.putImageData(id, 0, 0);
  return c;
}
function simModel(tx) {
  const grp = new THREE.Group(), sk = tx && tx.holo ? simHoloSkin(simSkinImg()) : simSkinImg(), legacy = sk.height * 2 === sk.width, S = simTex(sk), aw = SIM.slim ? 3 : 4;
  const C = (...a) => simCube(grp, S, 64, legacy ? 32 : 64, ...a);
  C([0, 0, 0], [-4, -8, -4], [8, 8, 8], 0, [0, 0]); C([0, 0, 0], [-4, 0, -2], [8, 12, 4], 0, [16, 16]);
  C([-5, 2, 0], [-(aw - 1), -2, -2], [aw, 12, 4], 0, [40, 16]);
  if (legacy) C([5, 2, 0], [-1, -2, -2], [aw, 12, 4], 0, [40, 16], true); else C([5, 2, 0], [-1, -2, -2], [aw, 12, 4], 0, [32, 48]);
  C([-1.9, 12, 0], [-2, 0, -2], [4, 12, 4], 0, [0, 16]);
  if (legacy) C([1.9, 12, 0], [-2, 0, -2], [4, 12, 4], 0, [0, 16], true); else C([1.9, 12, 0], [-2, 0, -2], [4, 12, 4], 0, [16, 48]);
  C([0, 0, 0], [-4, -8, -4], [8, 8, 8], 0.5, [32, 0]);
  if (!legacy) {
    C([0, 0, 0], [-4, 0, -2], [8, 12, 4], 0.25, [16, 32]); C([-5, 2, 0], [-(aw - 1), -2, -2], [aw, 12, 4], 0.25, [40, 32]); C([5, 2, 0], [-1, -2, -2], [aw, 12, 4], 0.25, [48, 48]);
    C([-1.9, 12, 0], [-2, 0, -2], [4, 12, 4], 0.25, [0, 32]); C([1.9, 12, 0], [-2, 0, -2], [4, 12, 4], 0.25, [0, 48]);
  }
  if (tx && !tx.holo) {
    const R = simTex(tx.R), L = simTex(tx.L), T2 = tx.L2 ? simTex(tx.L2) : null, P = tx.P ? simTex(tx.P) : null;
    if (T2) {
      simCube(grp, T2, 64, 32, [0, 0, 0], [-4, 0, -2], [8, 12, 4], 0.5, [16, 16]);
      simCube(grp, T2, 64, 32, [-1.9, 12, 0], [-2, 0, -2], [4, 12, 4], 0.5, [0, 16]); simCube(grp, T2, 64, 32, [1.9, 12, 0], [-2, 0, -2], [4, 12, 4], 0.5, [0, 16], true);
    }
    simCube(grp, R, 64, 32, [-5, 2, 0], [-3, -2, -2], [4, 12, 4], 0.5, [40, 16]); simCube(grp, L, 64, 32, [5, 2, 0], [-1, -2, -2], [4, 12, 4], 0.5, [40, 16], true);
    simCube(grp, R, 64, 32, [0, 0, 0], [-4, 0, -2], [8, 12, 4], 1, [16, 16]);
    simCube(grp, R, 64, 32, [-1.9, 12, 0], [-2, 0, -2], [4, 12, 4], 1, [0, 16]); simCube(grp, R, 64, 32, [1.9, 12, 0], [-2, 0, -2], [4, 12, 4], 1, [0, 16], true);
    if (P) {
      const PT = (Pv, O, Sz, g, uv) => simCube(grp, P, 64, 64, Pv, O, Sz, g, uv);
      const t = tx.t;
      if (UP.cap(t)) { PT([0, 0, 0], [-5, -11.2, -5], [10, 2, 10], 0.1, [0, 0]); PT([0, 0, 0], [-4.5, -9.6, -4.5], [9, 2, 9], 0.2, [0, 12]); PT([0, 0, 0], [-4, -7.9, -7.4], [8, 1, 3], 0, [40, 0]); }
      if (UP.epaulettes(t)) { PT([-5, 2, 0], [-4.3, -3.2, -2.5], [5, 1, 5], 0.18, [0, 24]); PT([5, 2, 0], [-0.7, -3.2, -2.5], [5, 1, 5], 0.18, [20, 24]); }
      if (UP.holster(t)) PT([0, 0, 0], [-6.3, 9.5, -1.5], [2, 4, 3], 0, [40, 24]);
      if (UP.pouch(t)) PT([0, 0, 0], [4.3, 9.5, -1.5], [2, 3, 3], 0, [50, 24]);
      if (UP.pack(t)) PT([0, 0, 0], [-3.5, 1, 3.1], [7, 8, 3], 0, [0, 32]);
    }
  }
  return grp;
}
function simScene(model) {
  const scene = new THREE.Scene();
  scene.add(new THREE.AmbientLight(0xffffff, 0.62));
  const d1 = new THREE.DirectionalLight(0xffffff, 0.55); d1.position.set(3, 6, 8); scene.add(d1);
  const d2 = new THREE.DirectionalLight(0xffffff, 0.25); d2.position.set(-6, 3, -8); scene.add(d2);
  scene.add(model);
  return scene;
}
function simCam(w, h, yaw, pitch, dist) {
  const cam = new THREE.PerspectiveCamera(35, w / h, 1, 300);
  const k = Math.max(1, (h / w) * 0.75);   // vue haute et étroite : on recule davantage
  cam.position.set(Math.sin(yaw) * dist * k, 17 + Math.sin(pitch) * dist * k, Math.cos(yaw) * dist * k); cam.lookAt(0, 17, 0);
  return cam;
}
function simDispose(o) { o.traverse(m => { if (m.geometry) m.geometry.dispose(); if (m.material) { if (m.material.map) m.material.map.dispose(); m.material.dispose(); } }); }

let SIMR = null;
/* Recompose et redessine la vue principale. */
async function simRefresh() {
  const host = document.getElementById("simv");
  if (!host || !window.THREE) return;
  if (!SIMR || !host.contains(SIMR.renderer.domElement)) {
    const r = new THREE.WebGLRenderer({ antialias: true, alpha: true, preserveDrawingBuffer: true });
    r.setPixelRatio(Math.min(2, window.devicePixelRatio || 1));
    host.innerHTML = ""; host.appendChild(r.domElement);
    SIMR = { renderer: r, model: null, scene: null };
    simDrag(host);
  }
  const spec = simSpec(), key = JSON.stringify([spec, SIM.slim, SIM.basic, SIM.skinName, !!SIM.skin]);
  if (SIMR.key === key && SIMR.scene) { simDraw(); return; }
  SIMR.key = key;
  const seq = (SIMR.seq = (SIMR.seq || 0) + 1);
  SIM.busy = true;
  const tx = await simCompose(spec);
  if (seq !== SIMR.seq) return;
  SIM.busy = false;
  if (SIMR.model) simDispose(SIMR.model);
  SIMR.model = simModel(tx); SIMR.scene = simScene(SIMR.model); SIMR.tx = tx;
  simDraw();
}
function simDraw() {
  const host = document.getElementById("simv");
  if (!host || !SIMR || !SIMR.scene) return;
  const w = host.clientWidth || 360, h = host.clientHeight || 480;
  SIMR.renderer.setSize(w, h, false);
  SIMR.renderer.domElement.style.width = "100%"; SIMR.renderer.domElement.style.height = "100%";
  SIMR.renderer.render(SIMR.scene, simCam(w, h, SIM.yaw, SIM.pitch, 76));
}
function simDrag(host) {
  let last = null;
  host.addEventListener("pointerdown", (e) => { last = [e.clientX, e.clientY]; host.setPointerCapture(e.pointerId); });
  host.addEventListener("pointermove", (e) => { if (!last) return; SIM.yaw -= (e.clientX - last[0]) * 0.012; SIM.pitch = Math.max(-0.6, Math.min(0.9, SIM.pitch + (e.clientY - last[1]) * 0.008)); last = [e.clientX, e.clientY]; simDraw(); });
  host.addEventListener("pointerup", () => { last = null; });
}
/* Galerie : chaque modèle d'uniforme vu de 3/4, avec le grade, l'écusson et le nom choisis. */
async function simGallery() {
  if (!window.THREE) return;
  SIM.gallery = []; render();
  const r = new THREE.WebGLRenderer({ antialias: true, alpha: true, preserveDrawingBuffer: true }); r.setSize(180, 260);
  for (const t of Object.keys(MC.UNIFORM_TEMPLATES).filter(k => k !== "civil")) {
    const tx = await simCompose(simSpec(t)), m = simModel(tx), sc = simScene(m);
    r.render(sc, simCam(180, 260, -0.55, 0.12, 70));
    SIM.gallery.push([t, r.domElement.toDataURL("image/png")]);
    simDispose(m);
    render();
  }
  r.dispose();
}

/* ---------------------------------------------------------------- manuel (markdown → HTML) */
function orgaMd(md) {
  const inl = (s) => esc(s).replace(/\*\*([^*]+)\*\*/g, "<b>$1</b>").replace(/\*([^*]+)\*/g, "<i>$1</i>").replace(/`([^`]+)`/g, "<code>$1</code>");
  const out = [], lines = md.split("\n"), toc = [];
  let i = 0, list = null;
  const close = () => { if (list) { out.push(list === "ol" ? "</ol>" : "</ul>"); list = null; } };
  while (i < lines.length) {
    const l = lines[i];
    let m;
    if (/^\s*$/.test(l)) { close(); i++; continue; }
    if ((m = l.match(/^\[\[schema:([\w-]+)\]\]$/))) { close(); if (typeof DIAGRAMS !== "undefined" && DIAGRAMS[m[1]]) out.push(`<div class="schema">${DIAGRAMS[m[1]]}</div>`); i++; continue; }
    if ((m = l.match(/^(#{1,3})\s+(.*)$/))) {
      close();
      const lv = m[1].length, id = "om-" + toc.length;
      if (lv === 1) { i++; continue; }
      if (lv === 2) toc.push([id, m[2]]);
      out.push(`<h${lv + 1} id="${id}" class="om-h${lv}">${inl(m[2])}</h${lv + 1}>`); i++; continue;
    }
    if (l.startsWith("|")) {
      close();
      const rows = [];
      while (i < lines.length && lines[i].startsWith("|")) { rows.push(lines[i]); i++; }
      const cells = (r) => r.replace(/^\|/, "").replace(/\|\s*$/, "").split("|").map(c => c.trim());
      const head = cells(rows[0]), body = rows.slice(2).map(cells);
      out.push(`<div class="tw"><table><thead><tr>${head.map(c => `<th>${inl(c)}</th>`).join("")}</tr></thead><tbody>${body.map(r => `<tr>${r.map(c => `<td>${inl(c)}</td>`).join("")}</tr>`).join("")}</tbody></table></div>`);
      continue;
    }
    if ((m = l.match(/^- \[( |x)\] (.*)$/))) { if (list !== "ul") { close(); out.push('<ul class="om-check">'); list = "ul"; } out.push(`<li><span class="box">${m[1] === "x" ? "✔" : ""}</span>${inl(m[2])}</li>`); i++; continue; }
    if ((m = l.match(/^- (.*)$/))) { if (list !== "ul") { close(); out.push("<ul>"); list = "ul"; } out.push(`<li>${inl(m[1])}</li>`); i++; continue; }
    if ((m = l.match(/^\d+\. (.*)$/))) { if (list !== "ol") { close(); out.push("<ol>"); list = "ol"; } out.push(`<li>${inl(m[1])}</li>`); i++; continue; }
    close(); out.push(`<p>${inl(l)}</p>`); i++;
  }
  close();
  return { html: out.join("\n"), toc };
}

/* ---------------------------------------------------------------- page « Ressources orga » */
function orgaPage() {
  const tab = ui.orgaTab || "manuel";
  const tabs = `<div class="tabs" style="margin-bottom:14px">${[["manuel", "Manuel du vaisseau"], ["sim", "Simulateur d’uniformes"]].map(([k, l]) => `<button class="b sm ${tab === k ? "solid" : "ghost"}" data-fn="orgaTab" data-arg="${k}">${l}</button>`).join("")}</div>`;
  if (tab === "sim") return tabs + orgaSim();
  const md = ORGA_MANUAL_HTML || (ORGA_MANUAL_HTML = orgaMd(ORGA_MANUAL));
  const toc = md.toc.map(([id, t], i) => `<a class="vrow" href="#${id}" data-fn="orgaToc" data-arg="${id}" style="cursor:pointer;text-decoration:none;color:inherit"><span>${esc(t)}</span><span class="m dim">${String(i + 1).padStart(2, "0")}</span></a>`).join("");
  return tabs + `<div class="grid" style="grid-template-columns:minmax(200px,260px) minmax(0,1fr);gap:14px">${panel("Sommaire", "ORG.MAN", toc + `<p class="note">Réservé aux admins et à l’organisation. Ce manuel décrit tout le fonctionnement du vaisseau et l’inventaire du mod.</p>`)}${panel("Meridian III — manuel de fonctionnement", "ORG.DOC", `<div class="omd">${md.html}</div>`)}</div>`;
}
let ORGA_MANUAL_HTML = null;

const SIM_ICON = { star: "Étoile", gear: "Engrenage", cross: "Croix", wings: "Ailes", compass: "Boussole", sprout: "Pousse", atom: "Atome", skull: "Crâne", anchor: "Ancre", bolt: "Éclair", eye: "Œil", planet: "Planète", sword: "Épée", wrench: "Clé", flame: "Flamme" };
function orgaSim() {
  if (!window.THREE) { load3d(); queueMicrotask(() => { if (window.THREE) simRefresh(); }); }
  else queueMicrotask(simRefresh);
  const grades = MC.gradesOf(V) || [];
  const opt = (v, l, cur) => `<option value="${esc(v)}" ${v === cur ? "selected" : ""}>${esc(l)}</option>`;
  const p = SIM.patch;
  const tpl = Object.entries(MC.UNIFORM_TEMPLATES).map(([k, l]) => opt(k, l, SIM.template)).join("");
  const gr = opt("", "Aucun grade (pas d’insigne)", SIM.grade) + grades.map(g => opt(g.id, `${g.name} · ${g.abbr}`, SIM.grade)).join("");
  const tiers = Object.entries(MC.ARMOR_TIERS).map(([k, [l]]) => opt(k, l, SIM.tier)).join("");
  const patchEd = SIM.patchOn ? `<div class="grid" style="grid-template-columns:1fr 1fr;gap:8px;margin-top:8px">
    <label class="fl"><span>Forme</span><select data-fn="simSet" data-arg="patch.shape">${UP.SHAPES.map(s => opt(s, { shield: "Écu", circle: "Rond", square: "Carré", diamond: "Losange" }[s], p.shape)).join("")}</select></label>
    <label class="fl"><span>Motif</span><select data-fn="simSet" data-arg="patch.icon">${UP.ICONS.map(s => opt(s, SIM_ICON[s] || s, p.icon)).join("")}</select></label>
    <label class="fl"><span>Fond</span><input type="color" data-fn="simSet" data-arg="patch.bg" value="#${p.bg}"></label>
    <label class="fl"><span>Bordure</span><input type="color" data-fn="simSet" data-arg="patch.bd" value="#${p.bd}"></label>
    <label class="fl"><span>Motif (couleur)</span><input type="color" data-fn="simSet" data-arg="patch.fg" value="#${p.fg}"></label>
    <label class="fl"><span>Texte (4 lettres)</span><input type="text" maxlength="4" data-fn="simText" data-arg="patch.txt" value="${esc(p.txt)}"></label></div>` : "";
  const ctl = `<div class="stack" style="gap:10px">
    <label class="fl"><span>Skin (PNG 64×64 ou 64×32)</span><input type="file" accept="image/png" data-fn="simSkin"></label>
    <div class="row" style="gap:8px;flex-wrap:wrap">${SIM.skin ? `<span class="pill cy">${esc((SIM.skinName || "skin chargé").replace(/ · \d+$/, ""))}</span>${btn("Skin neutre", null, { fn: "simNoSkin", cls: "sm ghost" })}` : `<span class="mu" style="font-size:12px">Skin neutre par défaut</span>`}
      <label class="row" style="gap:6px;font-size:13px"><input type="checkbox" data-fn="simSet" data-arg="slim" ${SIM.slim ? "checked" : ""}> Bras fins (modèle Alex)</label></div>
    <label class="fl"><span>Grade</span><select data-fn="simSet" data-arg="grade">${gr}</select></label>
    <label class="fl"><span>Uniforme</span><select data-fn="simSet" data-arg="template">${tpl}</select></label>
    <label class="fl"><span>Armure portée (ceinture)</span><select data-fn="simSet" data-arg="tier">${tiers}</select></label>
    <label class="row" style="gap:8px;font-size:13px"><input type="checkbox" data-fn="simSet" data-arg="basic" ${SIM.basic ? "checked" : ""}> Pack de ressources « uniformes basiques »</label>
    <div class="btns">${btn(SIM.patchOn ? "Retirer l’écusson d’unité" : "Ajouter un écusson d’unité", null, { fn: "simPatch", cls: "sm " + (SIM.patchOn ? "ghost" : "") })}</div>${patchEd}
    <label class="fl"><span>Nom RP (inscrit au dos, comme en jeu)</span><input type="text" maxlength="40" data-fn="simText" data-arg="name" value="${esc(SIM.name)}" placeholder="Prénom Nom"></label>
    <p class="note">Comme en jeu, seul le dernier mot du nom est inscrit, et seulement sur les tenues de travail, de l’armée et de la sécurité. Les insignes viennent du grade ; l’écusson d’unité se porte sous l’écusson de mission (bras gauche).</p>
  </div>`;
  const viewer = `<div id="simv" data-keep style="position:relative;height:min(64vh,560px);background:radial-gradient(circle at 50% 35%,rgba(98,230,242,.08),transparent 60%),var(--bg2);border:1px solid var(--ln);touch-action:none;cursor:grab">${window.THREE ? "" : `<p class="empty" style="padding:20px">${esc(V3.err || "Chargement du moteur 3D…")}</p>`}</div>
    <div class="btns" style="margin-top:10px">${[["face", "Face", -0.5], ["dos", "Dos", Math.PI - 0.5], ["profil", "Profil", Math.PI / 2], ["autre", "Autre profil", -Math.PI / 2]].map(([k, l, y]) => btn(l, null, { fn: "simView", arg: String(y), cls: "sm ghost" })).join("")}${btn("Galerie de tous les uniformes", null, { fn: "simGallery", cls: "sm" })}</div>
    <p class="note">Glisser pour tourner. Le rendu reprend les textures et le dessin du mod : ce que vous voyez est ce que le jeu affichera.</p>`;
  const gal = SIM.gallery ? panel("Galerie des uniformes", "UNI." + SIM.gallery.length, `<div class="simgal">${SIM.gallery.map(([t, url]) => `<figure data-fn="simPick" data-arg="${t}"><img src="${url}" alt="${esc(MC.UNIFORM_TEMPLATES[t])}"><figcaption>${esc(MC.UNIFORM_TEMPLATES[t])}</figcaption></figure>`).join("")}${SIM.gallery.length < Object.keys(MC.UNIFORM_TEMPLATES).length - 1 ? `<p class="mu">Rendu en cours…</p>` : ""}</div>`) : "";
  return `<div class="grid" style="grid-template-columns:minmax(260px,340px) minmax(0,1fr);gap:14px">${panel("Tenue", "UNI.SET", ctl)}${panel("Aperçu en jeu", "UNI.3D", viewer)}</div>${gal}`;
}

/* Actions du simulateur (branchées dans FN par la console). */
function orgaFns() {
  const setDeep = (k, v) => { if (k.startsWith("patch.")) SIM.patch[k.slice(6)] = v; else SIM[k] = v; };
  return {
    orgaTab: (el) => { ui.orgaTab = el.dataset.arg; render(); },
    orgaToc: (el) => { const t = document.getElementById(el.dataset.arg); if (t) t.scrollIntoView({ behavior: "smooth", block: "start" }); },
    simSet: (el) => {
      const k = el.dataset.arg;
      let v = el.type === "checkbox" ? el.checked : el.value;
      if (el.type === "color") v = el.value.replace("#", "").toLowerCase();
      setDeep(k, v);
      if (k === "grade") { const g = (MC.gradesOf(V) || []).find(x => x.id === v); if (g) SIM.template = g.template; }
      if (k === "basic") SIM_IMG.clear();
      render(); simRefresh();
    },
    simText: (el) => { setDeep(el.dataset.arg, el.value); clearTimeout(SIM.tt); SIM.tt = setTimeout(simRefresh, 150); },
    simSkin: (el) => {
      const f = el.files && el.files[0]; if (!f) return;
      const im = new Image();
      im.onload = () => {
        if (im.width !== 64 || (im.height !== 64 && im.height !== 32)) { toast("Un skin Minecraft fait 64×64 (ou 64×32) pixels."); return; }
        const c = document.createElement("canvas"); c.width = 64; c.height = im.height; c.getContext("2d").drawImage(im, 0, 0);
        SIM.skin = c; SIM.skinName = f.name + " · " + Date.now(); if (SIMR) SIMR.key = ""; render(); simRefresh();
      };
      im.src = URL.createObjectURL(f);
    },
    simNoSkin: () => { if (SIMR) SIMR.key = ""; SIM.skin = null; SIM.skinName = ""; render(); simRefresh(); },
    simPatch: () => { SIM.patchOn = !SIM.patchOn; render(); simRefresh(); },
    simView: (el) => { SIM.yaw = +el.dataset.arg; SIM.pitch = 0.12; simDraw(); },
    simGallery: () => { simGallery(); },
    simPick: (el) => { SIM.template = el.dataset.arg; render(); simRefresh(); document.getElementById("simv")?.scrollIntoView({ behavior: "smooth", block: "center" }); }
  };
}
