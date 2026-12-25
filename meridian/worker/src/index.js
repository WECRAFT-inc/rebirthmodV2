/* =====================================================================
   MERIDIAN · Worker Cloudflare
   - Sert la console (dossier public/).
   - Un Durable Object « Ship » détient l'état du vaisseau : il fait autorité
     sur les permissions, reçoit la structure et la télémétrie du mod, et
     pousse les commandes vers le mod et l'état vers les consoles.
   Secrets : MOD_TOKEN, ADMIN_KEY, SESSION_SECRET (wrangler secret put …)
   ===================================================================== */
import { DurableObject } from "cloudflare:workers";
import * as C from "../../shared/core.js";

const SESSION_TTL = 8 * 3600 * 1000;
/* Poste admin « rester connecté » : adresse fixe, sans repasser par la clé à chaque fois. */
const ADMIN_TTL = 30 * 24 * 3600 * 1000;
const DISPLAY_TTL = 30 * 24 * 3600 * 1000;
const json = (o, status = 200) => new Response(JSON.stringify(o), { status, headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" } });

/* ---------- Jetons de session signés (HMAC-SHA256) ---------- */
const enc = new TextEncoder();
const b64u = (buf) => btoa(String.fromCharCode(...new Uint8Array(buf))).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
const unb64u = (s) => Uint8Array.from(atob(s.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((s.length + 3) % 4)), c => c.charCodeAt(0));
async function hmacKey(secret) { return crypto.subtle.importKey("raw", enc.encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["sign", "verify"]); }
export async function signToken(env, payload) {
  const body = b64u(enc.encode(JSON.stringify(payload)));
  const sig = await crypto.subtle.sign("HMAC", await hmacKey(env.SESSION_SECRET), enc.encode(body));
  return body + "." + b64u(sig);
}
export async function verifyToken(env, token) {
  if (!token || !token.includes(".")) return null;
  try {
    const [body, sig] = token.split(".");
    const ok = await crypto.subtle.verify("HMAC", await hmacKey(env.SESSION_SECRET), unb64u(sig), enc.encode(body));
    if (!ok) return null;
    const p = JSON.parse(new TextDecoder().decode(unb64u(body)));
    return p.exp > Date.now() ? p : null;
  } catch { return null; }
}
function safeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
  let r = 0; for (let i = 0; i < a.length; i++) r |= a.charCodeAt(i) ^ b.charCodeAt(i); return r === 0;
}
const bearer = (req) => (req.headers.get("authorization") || "").replace(/^Bearer\s+/i, "");

/* ---------- CORS : la console peut être hébergée sur un autre domaine (ALLOWED_ORIGINS) ---------- */
function corsHeaders(req, env) {
  const origin = req.headers.get("origin");
  const allowed = (env.ALLOWED_ORIGINS || "").split(",").map(s => s.trim()).filter(Boolean);
  if (!origin || !allowed.includes(origin)) return null;
  return { "access-control-allow-origin": origin, "access-control-allow-methods": "GET, POST, OPTIONS", "access-control-allow-headers": "content-type, authorization", "access-control-max-age": "86400", "vary": "origin" };
}

/* ---------- Routage ---------- */
export default {
  async fetch(req, env) {
    const cors = corsHeaders(req, env);
    if (req.method === "OPTIONS") return new Response(null, { status: cors ? 204 : 403, headers: cors || {} });
    const res = await route(req, env);
    if (!cors || res.status === 101 || res.webSocket) return res;
    const out = new Response(res.body, res);
    for (const [k, v] of Object.entries(cors)) out.headers.set(k, v);
    return out;
  }
};

async function route(req, env) {
  {
    const url = new URL(req.url), path = url.pathname;
    if (!path.startsWith("/api/")) return env.ASSETS.fetch(req);
    for (const k of ["MOD_TOKEN", "ADMIN_KEY", "SESSION_SECRET"]) if (!env[k]) return json({ error: `Secret ${k} manquant (wrangler secret put ${k}).` }, 500);
    const stub = env.SHIP.get(env.SHIP.idFromName(env.SHIP_ID || "meridian"));
    const fwd = (role, extra = {}) => {
      const h = new Headers(req.headers); h.set("x-role", role);
      for (const [k, v] of Object.entries(extra)) if (v != null) h.set(k, String(v));
      return stub.fetch(new Request(req, { headers: h }));
    };

    if (path === "/api/health") return json({ ok: true, protocol: C.PROTOCOL_VERSION });

    /* Côté mod : authentifié par MOD_TOKEN */
    if (path.startsWith("/api/mod/")) {
      if (!safeEqual(bearer(req), env.MOD_TOKEN)) return json({ error: "MOD_TOKEN invalide." }, 401);
      if (path === "/api/mod/session") {
        const b = await req.json();
        if (!b.uuid) return json({ error: "uuid requis" }, 400);
        await stub.fetch(new Request(req.url, { method: "POST", headers: { "x-role": "mod", "content-type": "application/json" }, body: JSON.stringify(b) }));
        const token = await signToken(env, { k: b.uuid, term: b.terminal || null, adm: !!b.admin, exp: Date.now() + SESSION_TTL });
        const base = (env.CONSOLE_URL || url.origin).replace(/\/+$/, "");
        return json({ token, url: `${base}/?t=${encodeURIComponent(token)}` });
      }
      /* Intrusion informatique : début, abandon, fin (la fin ouvre une session fantôme). */
      if (path === "/api/mod/hack") {
        const b = await req.json();
        const r = await stub.fetch(new Request(req.url, { method: "POST", headers: { "x-role": "mod", "content-type": "application/json" }, body: JSON.stringify(b) }));
        const out = await r.json();
        if (b.op === "done" && out.ok && b.uuid) {
          const minutes = 15;
          const token = await signToken(env, { k: "intrus:" + b.uuid, term: null, adm: false, hack: out.level || 4, exp: Date.now() + minutes * 60000 });
          const base = (env.CONSOLE_URL || url.origin).replace(/\/+$/, "");
          out.url = `${base}/?t=${encodeURIComponent(token)}`;
          out.minutes = minutes;
        }
        return json(out, r.status);
      }
      /* Écrans en jeu : un jeton de lecture seule, commun à tous les écrans du serveur. */
      if (path === "/api/mod/display") {
        const token = await signToken(env, { k: "display", disp: 1, exp: Date.now() + DISPLAY_TTL });
        const base = (env.CONSOLE_URL || url.origin).replace(/\/+$/, "");
        return json({ token, url: `${base}/?t=${encodeURIComponent(token)}`, exp: Date.now() + DISPLAY_TTL });
      }
      return fwd("mod");
    }

    /* Connexion admin hors jeu */
    if (path === "/api/admin/login" && req.method === "POST") {
      const b = await req.json().catch(() => ({}));
      if (!safeEqual(b.key || "", env.ADMIN_KEY)) return json({ error: "Clé admin refusée." }, 401);
      const exp = Date.now() + (b.remember ? ADMIN_TTL : SESSION_TTL);
      const token = await signToken(env, { k: "admin", term: null, adm: true, exp });
      await stub.fetch(new Request(url.origin + "/api/_ensureAdmin", { method: "POST", headers: { "x-role": "internal" } }));
      return json({ token, exp });
    }

    /* Côté console : jeton de session */
    const tok = url.searchParams.get("t") || bearer(req);
    const ses = await verifyToken(env, tok);
    if (!ses) return json({ error: "Session expirée. Reconnectez-vous depuis un terminal." }, 401);
    if (ses.disp) return fwd("console", { "x-actor": "display", "x-disp": "1", "x-adm": "0" });
    return fwd("console", { "x-actor": ses.k, "x-term": ses.term, "x-adm": ses.adm ? "1" : "0", "x-hack": String(ses.hack || 0) });
  }
}

/* =========================== Durable Object =========================== */
export class Ship extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env);
    this.state = null; this.outbox = []; this.lastSave = 0; this.bcTimer = null; this.saveTimer = null;
    ctx.blockConcurrencyWhile(async () => {
      this.state = (await ctx.storage.get("state")) || C.seedDemo();
      this.outbox = (await ctx.storage.get("outbox")) || [];
      /* Forme réelle du vaisseau (scan du mod), gardée à part : lourde et rarement modifiée. */
      this.hull = (await ctx.storage.get("hull")) || null;
      if (!this.state.nav) this.state.nav = C.navEmpty();
      C.navMigrate(this.state);
      C.gradesOf(this.state);
      if (!this.state.craft) this.state.craft = C.craftEmpty();
      // Catalogue d'origine plus récent que la copie gardée : on la remplace (le mod fait de même).
      if (this.state.nav.catalog?.version === 4 && C.NAV_DEFAULT.version === 5) C.navAdopt(this.state.nav.catalog);
      if ((this.state.nav.catalog?.version || 1) < (C.NAV_DEFAULT.version || 1)) this.state.nav.catalog = JSON.parse(JSON.stringify(C.NAV_DEFAULT));
      if (!C.navSystem(this.state.nav.catalog, this.state.nav.system)) this.state.nav.system = this.state.nav.catalog.start;
      if (!this.state.screens) this.state.screens = C.screensEmpty();
      if (!this.state.pa) this.state.pa = C.paEmpty();
    });
  }

  /* ----- persistance ----- */
  async saveNow() { clearTimeout(this.saveTimer); this.saveTimer = null; this.lastSave = Date.now(); await this.ctx.storage.put({ state: this.state, outbox: this.outbox }); }
  saveSoon(ms = 10000) { if (!this.saveTimer) this.saveTimer = setTimeout(() => this.saveNow(), ms); }

  /* ----- acteurs ----- */
  /* adm = session admin. as = personne incarnée par l'admin pour les tests en solo. */
  actor(id, adm, as, hack) {
    /* Session fantôme ouverte par un boîtier d'intrusion : identité inconnue, niveau fixé par le pare-feu. */
    if (hack && String(id).startsWith("intrus:")) return { id: "intrus", name: "ACCÈS INCONNU", level: +hack || 4, role: "—", job: "—", rank: "", group: "", team: "aucune", tags: [], intrus: true, online: true, vitals: null, room: null };
    if (adm && as && this.state.people[as] && !this.state.people[as].admin) return this.state.people[as];
    if (adm && id === "admin") return this.ensureAdmin();
    const p = this.state.people[id];
    if (p && adm && !p.admin) return Object.assign({}, p, { admin: true });
    return p || null;
  }
  ensureAdmin() {
    let a = this.state.people.admin;
    if (!a) a = this.state.people.admin = { id: "admin", name: "ORDINATEUR", level: 7, role: "Poste admin", job: "Poste admin", group: "", team: "aucune", tags: [], admin: true, online: true, vitals: null, room: null };
    return a;
  }

  viewOf(att) {
    if (att.disp) return C.displayView(this.state, att.screen || "");
    const v = C.viewFor(this.state, this.actor(att.k, att.adm, att.as, att.hack), att.term);
    if (att.adm && v.me) {
      v.me.realAdmin = true; v.me.as = att.as || null;
      v.me.roster = Object.values(this.state.people).filter(p => !p.admin).map(p => [p.id, p.name, p.level | 0]);
    }
    return v;
  }
  consoles() { return this.ctx.getWebSockets("console"); }

  /* Une seule alarme Durable Object : la plus proche entre compte à rebours et pas du simulateur. */
  async schedule() {
    const t = [];
    const cd = this.state.procs.filter(p => p.status === "countdown").map(p => p.endsAt);
    if (cd.length) t.push(Math.min(...cd));
    if (this.simActive()) t.push(Date.now() + 2000);
    if (t.length) await this.ctx.storage.setAlarm(Math.max(Date.now() + 50, Math.min(...t)));
  }
  simActive() { return !!this.state.ship.sim && this.modSockets().length === 0 && this.consoles().length > 0; }

  /* ----- vers le mod ----- */
  modSockets() { return this.ctx.getWebSockets("mod"); }
  dispatch(cmds) {
    for (const cmd of cmds) {
      /* Un catalogue de navigation remplace entièrement le précédent : inutile d'en garder plusieurs en attente. */
      if (cmd && (cmd.type === "nav.catalog" || cmd.type === "pa.state")) this.outbox = this.outbox.filter(c => !(c.cmd && c.cmd.type === cmd.type));
      const msg = { type: "cmd", id: "c" + Date.now().toString(36) + Math.random().toString(36).slice(2, 5), cmd };
      this.outbox.push(msg);
      for (const ws of this.modSockets()) try { ws.send(JSON.stringify(msg)); } catch {}
    }
    if (this.outbox.length > 500) this.outbox.splice(0, this.outbox.length - 500);
  }
  /* Union des caméras regardées : le mod ne calcule que celles-là. */
  updateCamWants() {
    const set = new Set();
    for (const c of this.consoles()) { const a = c.deserializeAttachment() || {}; for (const id of a.cams || []) set.add(id); }
    const ids = [...set].sort(), key = ids.join(",");
    if (key === this.camWantKey) return;
    this.camWantKey = key;
    const msg = JSON.stringify({ type: "cams.want", ids });
    for (const ws of this.modSockets()) try { ws.send(msg); } catch {}
  }

  pushAcl() { const acl = JSON.stringify(C.compileAcl(this.state)); for (const ws of this.modSockets()) try { ws.send(acl); } catch {} }

  /* ----- vers les consoles ----- */
  broadcast() {
    if (this.bcTimer) return;
    this.bcTimer = setTimeout(() => {
      this.bcTimer = null;
      this.state.ship.modOnline = this.modSockets().length > 0;
      const cache = new Map();
      for (const ws of this.ctx.getWebSockets("console")) {
        const att = ws.deserializeAttachment() || {};
        const key = att.disp ? "disp|" + (att.screen || "") : att.k + "|" + att.term + "|" + att.adm + "|" + (att.as || "");
        if (!cache.has(key)) cache.set(key, JSON.stringify({ type: "state", now: Date.now(), state: this.viewOf(att) }));
        try { ws.send(cache.get(key)); } catch {}
      }
    }, 150);
  }

  async changed({ access = false, important = true } = {}) {
    this.broadcast();
    if (access) this.pushAcl();
    await this.schedule();
    if (important) await this.saveNow(); else if (Date.now() - this.lastSave > 15000) this.saveSoon(1000);
  }

  async alarm() {
    const now = Date.now();
    if (this.simActive()) { C.simulate(this.state, Math.min(5, (now - (this.lastSim || now - 2000)) / 1000), now); this.lastSim = now; }
    const cmds = C.tick(this.state, now);
    if (cmds.length) { this.dispatch(cmds); await this.changed(); }
    else await this.changed({ important: false });
  }

  /* Outils de test réservés à une session admin (même en incarnant quelqu'un). */
  async adminTool(a) {
    const now = Date.now();
    if (a.type === "admin.sim") { this.state.ship.sim = !!a.on; C.log(this.state, "A.T.L.A.S.", a.on ? "simulateur d’environnement activé (tests sans mod)." : "simulateur d’environnement arrêté.", "admin", now); }
    if (a.type === "admin.resetDemo") { const sim = !!this.state.ship.sim; this.state = C.seedDemo(now); this.state.ship.sim = sim; this.outbox = []; this.ensureAdmin(); C.log(this.state, "A.T.L.A.S.", "vaisseau de démonstration rechargé.", "admin", now); }
    await this.changed({ access: true });
    return { ok: true };
  }

  runAction(actor, action, term) {
    const r = C.apply(this.state, actor, action, { now: Date.now(), term });
    if (r.ok) this.dispatch(r.cmds);
    return r;
  }

  /* ----- messages du mod ----- */
  async onMod(m, ws) {
    const s = this.state, now = Date.now();
    switch (m.type) {
      case "hull": {
        if (!m.hull || typeof m.hull !== "object") return { ok: false, error: "Coque vide." };
        this.hull = Object.assign({}, m.hull, { at: now });
        await this.ctx.storage.put("hull", this.hull);
        const msg = JSON.stringify({ type: "hull", hull: this.hull });
        for (const ws of this.consoles()) { try { ws.send(msg); } catch {} }
        C.log(s, "SYSTÈME", "Forme du vaisseau mise à jour par le scan de coque.", "sys", now); await this.changed({ important: false });
        return { ok: true };
      }
      case "hello":
        ws && ws.send(JSON.stringify({ type: "welcome", protocol: C.PROTOCOL_VERSION, ship: s.ship.name, demo: s.ship.demo, pending: this.outbox.length }));
        if (ws) { for (const c of this.outbox) ws.send(JSON.stringify(c)); ws.send(JSON.stringify(C.compileAcl(s))); this.camWantKey = null; }
        setTimeout(() => this.updateCamWants(), 500);
        C.log(s, "SYSTÈME", "Liaison avec le mod établie.", "sys", now); await this.changed({ important: false }); return null;
      case "structure": C.mergeStructure(s, m, now); await this.changed({ access: true }); return { ok: true };
      case "telemetry": { const cmds = C.applyTelemetry(s, m, now); if (cmds && cmds.length) this.dispatch(cmds); await this.changed({ important: !!(cmds && cmds.length) }); return { ok: true }; }
      case "player.reset": { C.resetPerson(s, m.uuid, now); await this.changed({ access: true }); return { ok: true }; }
      case "job.set": { const r = C.applyJobSet(s, m, now); if (r.ok) await this.changed({ access: true }); return r; }
      case "player.register": { const p = C.registerPlayer(s, m, now); await this.changed({ access: true }); return { ok: true, person: p && { id: p.id, level: p.level, role: p.role } }; }
      case "ack": {
        const sent = this.outbox.find(c => c.id === m.id); this.outbox = this.outbox.filter(c => c.id !== m.id);
        if (m.ok === false && sent && sent.cmd && sent.cmd.type === "fault" && sent.cmd.on && C.faultRefused(s, sent.cmd.id, m.msg)) await this.changed();
        if (m.ok === false) C.log(s, "SYSTÈME", `Le mod a refusé une commande : ${m.msg || "sans motif"}.`, "sys", now); this.saveSoon(); return { ok: true };
      }
      case "fault.done": if (C.faultDone(s, m, now)) await this.changed(); return { ok: true };
      case "atlas": C.applyAtlas(s, m); await this.changed({ access: true }); return { ok: true };
      case "door.check": { const d = s.doors[m.door], p = s.people[m.uuid]; const r = C.canOpenDoor(s, p, d); if (m.log !== false && d) C.log(s, p ? p.name : "Inconnu", `${r.ok ? "ouvre" : "se voit refuser"} ${d.name} (${r.why}).`, "badge", now); this.broadcast(); return { type: "door.decision", reqId: m.reqId, allow: r.ok, why: r.why }; }
      case "speakers": C.applySpeakers(s, m, now); await this.changed({ important: false }); return { ok: true };
      case "screens": {
        C.applyScreens(s, m, now); await this.changed({ important: false });
        if (this.mirrors) for (const d of this.consoles()) {
          const a = d.deserializeAttachment() || {}; if (!a.disp) continue;
          const cfg = C.screenEffective(s, a.screen || "");
          if (cfg.mirror && this.mirrors.has(cfg.mirror)) { try { d.send(JSON.stringify({ type: "mirror", ui: this.mirrors.get(cfg.mirror) })); } catch {} }
        }
        return { ok: true };
      }
      /* Objets fabricables du serveur (liste pour l'autocomplétion de la page Fabrication), gardée à part de l'état. */
      case "craft.items": {
        const items = (Array.isArray(m.items) ? m.items : []).slice(0, 20000).map(x => [String(x[0] || "").slice(0, 80), String(x[1] || "").slice(0, 60)]).filter(x => x[0]);
        await this.ctx.storage.put("craftItems", items);
        this.craftItems = items;
        return { ok: true, count: items.length };
      }
      case "nav": C.applyNav(s, m, now); await this.changed({ important: false }); return { ok: true };
      case "bh": C.applyBlocHub(s, m, now); await this.changed({ important: true }); return { ok: true };
      case "chip": C.applyChipMsg(s, m, now); await this.changed({ access: true, important: false }); return { ok: true };
      case "cam.frame": {
        const id = String(m.id || "").slice(0, 24);
        const msg = JSON.stringify({ type: "cam", id, w: m.w | 0, h: m.h | 0, f: String(m.f || "").slice(0, 8), d: String(m.d || "").slice(0, 400000), t: now });
        if (!this.camFrames) this.camFrames = new Map();
        this.camFrames.set(id, msg);
        for (const c of this.consoles()) { const a = c.deserializeAttachment() || {}; if (a.cams && a.cams.includes(id)) try { c.send(msg); } catch {} }
        return null;
      }
      case "event": C.log(s, m.who || "SYSTÈME", String(m.text || "").slice(0, 200), m.kind || "info", now); this.broadcast(); return { ok: true };
      default: return { ok: false, error: "Type inconnu : " + m.type };
    }
  }

  /* ----- HTTP et WebSocket ----- */
  async fetch(req) {
    const url = new URL(req.url), path = url.pathname, role = req.headers.get("x-role");
    const upgrade = req.headers.get("upgrade") === "websocket";

    if (role === "internal" && path === "/api/_ensureAdmin") { this.ensureAdmin(); await this.saveNow(); return json({ ok: true }); }

    if (role === "mod") {
      if (path === "/api/mod/ws" && upgrade) {
        const [client, server] = Object.values(new WebSocketPair());
        this.ctx.acceptWebSocket(server, ["mod"]);
        return new Response(null, { status: 101, webSocket: client });
      }
      if (path === "/api/mod/session") { const b = await req.clone().json(); C.registerPlayer(this.state, b, Date.now()); await this.changed({ access: true }); return json({ ok: true }); }
      if (path === "/api/mod/acl") return json(C.compileAcl(this.state));
      if (path === "/api/mod/outbox" && req.method === "GET") return json({ commands: this.outbox });
      if (path === "/api/mod/state") return json(this.state);
      /* Message enregistré (PCM 16 bits mono 16 kHz, base64), téléchargé par le mod au besoin. */
      if (path === "/api/mod/audio" && req.method === "GET") {
        const id = (url.searchParams.get("id") || "").slice(0, 40);
        const a = id ? await this.ctx.storage.get("audio:" + id) : null;
        return a ? json({ id, rate: 16000, pcm: a }) : json({ error: "Enregistrement introuvable." }, 404);
      }
      if (path === "/api/mod/hack" && req.method === "POST") {
        const b = await req.json(), now = Date.now();
        if (b.op === "start") { const r = C.intrusionStart(this.state, b, now); await this.changed({ important: true }); return json(r); }
        if (b.op === "abort") { C.intrusionEnd(this.state, b.id, "abort", now); await this.changed({ important: true }); return json({ ok: true }); }
        if (b.op === "done") { const r = C.intrusionEnd(this.state, b.id, "done", now); if (!r) return json({ ok: false }, 404); const dump = C.hackDump(this.state, now); await this.changed({ important: true }); return json({ ok: true, level: C.securityOf(this.state).hackLevel, ...dump }); }
        return json({ error: "op inconnue" }, 400);
      }
      const typeByPath = { "/api/mod/structure": "structure", "/api/mod/telemetry": "telemetry", "/api/mod/register": "player.register", "/api/mod/ack": "ack", "/api/mod/door-check": "door.check", "/api/mod/event": "event", "/api/mod/nav": "nav", "/api/mod/screens": "screens", "/api/mod/hull": "hull", "/api/mod/speakers": "speakers", "/api/mod/craft-items": "craft.items" };
      if (typeByPath[path] && req.method === "POST") { const b = await req.json(); return json(await this.onMod({ ...b, type: typeByPath[path] }, null)); }
      return json({ error: "Route mod inconnue." }, 404);
    }

    if (role === "console") {
      const k = req.headers.get("x-actor"), term = req.headers.get("x-term") || null, adm = req.headers.get("x-adm") === "1", hack = +(req.headers.get("x-hack") || 0);
      const term2 = term === "null" ? null : term;
      if (req.headers.get("x-disp") === "1") {
        const att = { k: "display", disp: true, screen: (url.searchParams.get("screen") || "").slice(0, 24) };
        if (path === "/api/ws" && upgrade) {
          const [client, server] = Object.values(new WebSocketPair());
          this.ctx.acceptWebSocket(server, ["console"]);
          server.serializeAttachment(att);
          server.send(JSON.stringify({ type: "state", now: Date.now(), state: this.viewOf(att) }));
          if (this.hull) server.send(JSON.stringify({ type: "hull", hull: this.hull }));
          const cfg = C.screenEffective(this.state, att.screen);
          if (cfg.mirror && this.mirrors && this.mirrors.has(cfg.mirror)) server.send(JSON.stringify({ type: "mirror", ui: this.mirrors.get(cfg.mirror) }));
          return new Response(null, { status: 101, webSocket: client });
        }
        if (path === "/api/state") return json({ now: Date.now(), state: this.viewOf(att) });
        return json({ error: "Écran en lecture seule." }, 403);
      }
      if (path === "/api/ws" && upgrade) {
        const [client, server] = Object.values(new WebSocketPair());
        this.ctx.acceptWebSocket(server, ["console"]);
        server.serializeAttachment({ k, term: term2, adm, as: null, hack });
        server.send(JSON.stringify({ type: "state", now: Date.now(), state: this.viewOf({ k, term: term2, adm, hack }) }));
        if (this.hull) server.send(JSON.stringify({ type: "hull", hull: this.hull }));
        this.ctx.waitUntil(this.schedule());
        return new Response(null, { status: 101, webSocket: client });
      }
      const actor = this.actor(k, adm, null, hack);
      if (!actor) return json({ error: "Identité inconnue du registre." }, 403);
      if (path === "/api/state") return json({ now: Date.now(), state: C.viewFor(this.state, actor, term2) });
      if (path === "/api/action" && req.method === "POST") {
        const r = this.runAction(actor, await req.json(), term2);
        if (r.ok) await this.changed({ access: true });
        return json({ ok: r.ok, error: r.error });
      }
    }
    return json({ error: "Route inconnue." }, 404);
  }

  async webSocketMessage(ws, raw) {
    let m; try { m = JSON.parse(raw); } catch { return; }
    const tags = this.ctx.getTags(ws);
    if (tags.includes("mod")) {
      const r = await this.onMod(m, ws);
      if (r && m.reqId) ws.send(JSON.stringify({ ...r, reqId: m.reqId, type: r.type || "reply" }));
      return;
    }
    if (m.type === "ping") return ws.send(JSON.stringify({ type: "pong", now: Date.now() }));
    /* Recopie : une console d'ordinateur publie ce qu'elle affiche ; les écrans qui la suivent le reçoivent. */
    if (m.type === "mirror") {
      const att = ws.deserializeAttachment() || {};
      if (att.disp || !m.key) return;
      const key = String(m.key).slice(0, 24), ui = m.ui && typeof m.ui === "object" ? m.ui : null;
      if (!ui || JSON.stringify(ui).length > 2000) return;
      (this.mirrors || (this.mirrors = new Map())).set(key, ui);
      const msg = JSON.stringify({ type: "mirror", ui });
      for (const d of this.consoles()) {
        const a = d.deserializeAttachment() || {};
        if (!a.disp) continue;
        const cfg = C.screenEffective(this.state, a.screen || "");
        if (cfg.mirror === key) { try { d.send(msg); } catch {} }
      }
      return;
    }
    /* Caméras regardées par cette console (page Caméras, écran en mode caméra). */
    if (m.type === "cam.watch") {
      const att = ws.deserializeAttachment() || {};
      /* Caméras fixes : accréditation requise. Caméras portatives (« pc:CODE ») : le code suffit. */
      const who = this.actor(att.k, att.adm, att.as, att.hack);
      const fixed = !!who && (att.adm || who.id === "display" || C.can(this.state, who, "cam.view", att.term));
      att.cams = (Array.isArray(m.ids) ? m.ids : []).map(x => String(x).slice(0, 24)).filter(x => x.startsWith("pc:") || fixed || att.disp).slice(0, 24);
      ws.serializeAttachment(att);
      for (const id of att.cams) { const f = this.camFrames && this.camFrames.get(id); if (f) try { ws.send(f); } catch {} }
      this.updateCamWants();
      return;
    }
    if (m.type === "img") {
      const att = ws.deserializeAttachment() || {};
      if (att.disp) return;
      const id = String(m.id || "").slice(0, 40);
      const data = id ? await this.ctx.storage.get("img:" + id) : null;
      ws.send(JSON.stringify({ type: "img", id, data: data || null }));
      return;
    }
    if (m.type === "craftItems") {
      const att = ws.deserializeAttachment() || {};
      if (att.disp || !att.adm) return;
      if (!this.craftItems) this.craftItems = (await this.ctx.storage.get("craftItems")) || [];
      ws.send(JSON.stringify({ type: "craftItems", items: this.craftItems }));
      return;
    }
    if (m.type === "screen") {
      const att = ws.deserializeAttachment() || {};
      if (!att.disp) return;
      att.screen = String(m.id || "").slice(0, 24); ws.serializeAttachment(att);
      ws.send(JSON.stringify({ type: "state", now: Date.now(), state: this.viewOf(att) }));
      return;
    }
    if (m.type === "as") {
      const att = ws.deserializeAttachment() || {};
      if (!att.adm) return;
      att.as = m.person && this.state.people[m.person] ? m.person : null;
      ws.serializeAttachment(att);
      ws.send(JSON.stringify({ type: "state", now: Date.now(), state: this.viewOf(att) }));
      return;
    }
    if (m.type === "action") {
      const att = ws.deserializeAttachment() || {};
      if (att.disp) return ws.send(JSON.stringify({ type: "result", reqId: m.reqId, ok: false, error: "Écran en lecture seule." }));
      if (att.adm && m.action && (m.action.type === "admin.sim" || m.action.type === "admin.resetDemo")) {
        const r = await this.adminTool(m.action);
        return ws.send(JSON.stringify({ type: "result", reqId: m.reqId, ok: r.ok }));
      }
      const actor = this.actor(att.k, att.adm, att.as, att.hack);
      // Message d'alerte enregistré : l'audio est rangé à part, l'état ne garde que son identifiant.
      if (m.action && m.action.type === "admin.pa.msg.save" && m.action.pcm) {
        if (!att.adm) return ws.send(JSON.stringify({ type: "result", reqId: m.reqId, ok: false, error: "Réservé au poste admin." }));
        const pcm = String(m.action.pcm);
        if (pcm.length > 900000) return ws.send(JSON.stringify({ type: "result", reqId: m.reqId, ok: false, error: "Enregistrement trop long (20 s au plus)." }));
        const id = "A" + Date.now().toString(36) + Math.random().toString(36).slice(2, 6);
        await this.ctx.storage.put("audio:" + id, pcm);
        const old = this.state.pa && this.state.pa.msgs[String(m.action.level)];
        if (old && old.audio) await this.ctx.storage.delete("audio:" + old.audio);
        m.action = Object.assign({}, m.action, { audio: id, dur: Math.round(pcm.length * 3 / 4 / 2 / 16000 * 10) / 10 });
        delete m.action.pcm;
      }
      // Photo de l’Abysse : rangée à part (comme l’audio), l’état ne garde que son identifiant.
      if (m.action && m.action.type === "dw.post" && m.action.img) {
        const img = String(m.action.img);
        if (!/^data:image\/(jpeg|png|webp);base64,/.test(img) || img.length > 300000) return ws.send(JSON.stringify({ type: "result", reqId: m.reqId, ok: false, error: "Image refusée (JPEG/PNG, 200 Ko au plus)." }));
        const id = "I" + Date.now().toString(36) + Math.random().toString(36).slice(2, 6);
        await this.ctx.storage.put("img:" + id, img);
        m.action = Object.assign({}, m.action, { img: id });
      }
      if (m.action && m.action.type === "dw.delete") {
        const post = (this.state.darkweb && this.state.darkweb.posts || []).find(x => x.id === m.action.id);
        if (post && post.img && !String(post.img).startsWith("data:")) this.ctx.waitUntil(this.ctx.storage.delete("img:" + post.img));
      }
      const r = actor ? this.runAction(actor, m.action, att.term) : { ok: false, error: "Identité inconnue du registre." };
      ws.send(JSON.stringify({ type: "result", reqId: m.reqId, ok: r.ok, error: r.error }));
      if (r.ok) await this.changed({ access: true });
    }
  }
  async webSocketClose(ws, code) {
    try { ws.close(code === 1005 ? 1000 : code); } catch {}
    if (this.ctx.getTags(ws).includes("mod")) { C.log(this.state, "SYSTÈME", "Liaison avec le mod perdue.", "sys", Date.now()); this.broadcast(); }
    else { try { const a = ws.deserializeAttachment() || {}; if (a.cams && a.cams.length) { a.cams = []; ws.serializeAttachment(a); } } catch {} this.updateCamWants(); }
  }
}
