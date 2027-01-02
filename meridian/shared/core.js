/* =====================================================================
   MERIDIAN · moteur commun
   Partagé à l'identique par le Worker (autorité) et la console (mode démo).
   Aucune dépendance. Toutes les fonctions qui modifient l'état le font en
   place et renvoient les commandes à transmettre au mod.
   ===================================================================== */

import NAV_JSON from "./nav-default.json";

export const PROTOCOL_VERSION = 1;
export const EJECT_COUNTDOWN_MS = 15000;
/* Éjection d'une pièce : deux codes personnels d'officiers de niveau ≥ 6, saisis depuis un terminal de la passerelle. */
export const OFFICER_LEVEL = 6;
/* Décret de colonisation : deux codes d’officiers différents, dès le niveau 3, depuis n’importe quel terminal. */
export const COLONY_LEVEL = 3;
export const COLONY_WAIT_MS = 30 * 60000;
export const EJECT_SEQUENCE_S = 32;   // alarme et évacuation, fermeture puis scellage des portes, détachement (côté mod)
export const EJECT_DRIFT_MIN = 25;
export const secGone = (s) => !!s && (s.state === "ejected" || s.state === "drifting");
function newOfficerCode(state) {
  const used = new Set(Object.values(state.officerCodes || {}));
  let c; do { c = String(100000 + Math.floor(Math.random() * 900000)); } while (used.has(c));
  return c;
}
/* Chaque officier (niveau ≥ 3, hors démo ; l’éjection demande le niveau 6) reçoit un code à six chiffres qui lui est propre ; il le perd s'il descend. */
export function ensureOfficerCodes(state) {
  if (!state.officerCodes) state.officerCodes = {};
  const codes = state.officerCodes;
  for (const p of Object.values(state.people)) {
    const off = (p.level | 0) >= COLONY_LEVEL && p.id !== "admin" && p.id !== "display";
    if (off && !codes[p.id]) codes[p.id] = newOfficerCode(state);
    if (!off && codes[p.id]) delete codes[p.id];
  }
  for (const id of Object.keys(codes)) if (!state.people[id]) delete codes[id];
}
function officerByCode(state, code, min = OFFICER_LEVEL) {
  const c = String(code || "").replace(/\D/g, "");
  if (c.length !== 6) return null;
  const id = Object.keys(state.officerCodes || {}).find(k => state.officerCodes[k] === c);
  const p = id && state.people[id];
  return p && (p.level | 0) >= min ? p : null;
}
export const isBridgeTerm = (state, term) => !!(term && state.terminals[term] && state.terminals[term].bridge);
export const LOG_MAX = 400;

export const LEVELS = [
  [0, "Non assigné"], [1, "Colon"], [2, "Travailleur"], [3, "Technicien · militaire"],
  [4, "Officier"], [5, "Chef de service"], [6, "Second"], [7, "Capitaine"]
];
export const GROUPS = ["Équipage", "Militaires", "Travailleurs", "Colons"];
export const TEAMS = ["jour", "nuit", "aucune"];

/* Pages de la console. Un terminal (bloc en jeu) n'ouvre que ses pages. */
export const PAGES = {
  home: "Accueil", plan: "Plan et pièces", doors: "Portes", energy: "Machines",
  crew: "Équipage", cameras: "Caméras", chat: "Messages", pa: "Alertes et annonces",
  galaxy: "Carte interstellaire", starmap: "Carte du système", procs: "Manuel et éjection", log: "Journal",
  admin: "Scènes", structure: "Réglages", craft: "Fabrication", screens: "Écrans", orga: "Ressources", branding: "Identité visuelle"
};
/* Pages réservées au poste admin. */
export const ADMIN_PAGES = ["admin", "screens", "craft", "branding", "orga"];
/* Pages retirées le 30/12/2026 et celle qui les remplace : les terminaux, adresses et relais déjà réglés continuent de marcher. */
export const PAGE_ALIAS = { overview: "home", alerts: "home", atmos: "plan", networks: "plan", vue3d: "plan", avaries: "energy", stocks: "energy", bord: "chat" };
export const pageOf = (k) => (PAGES[k] ? k : PAGE_ALIAS[k] || null);
/* Ce qu'un écran mural peut montrer : des tableaux en lecture seule, faits pour être lus de loin. */
export const SCREEN_PAGES = {
  overview: "Vue d’ensemble", alerts: "Alertes", plan: "Plan du vaisseau", atmos: "Air des pièces", energy: "Machines", avaries: "Pannes",
  stocks: "Réserves", crew: "Équipage", bord: "Horloge et canal général", galaxy: "Carte interstellaire", starmap: "Carte du système", log: "Journal"
};
const SCREEN_ALIAS = { networks: "plan", vue3d: "plan", doors: "plan", procs: "alerts", pa: "alerts", chat: "bord" };
export const screenPageOf = (k) => (SCREEN_PAGES[k] ? k : SCREEN_ALIAS[k] || "overview");

/* action : [libellé, niveau minimum par défaut, page qui porte l'action (« pc » : ordinateurs, « puce » : appareil en jeu)] */
export const ACTIONS = {
  "door.remote":    ["Ouvrir ou fermer une porte à distance", 3, "doors"],
  "door.lock":      ["Verrouiller une porte", 3, "doors"],
  "door.lockdown":  ["Sceller une porte (confinement)", 5, "doors"],
  "access.edit":    ["Modifier qui peut ouvrir une porte", 5, "doors"],
  "airlock.cycle":  ["Faire cycler un sas à distance", 3, "doors"],
  "airlock.lock":   ["Verrouiller un sas ou le réserver aux autorisés", 4, "doors"],
  "room.pressurize":["Remplir une pièce d’air", 3, "plan"],
  "air.mode":       ["Régler les bouches d’aération d’une pièce", 4, "plan"],
  "air.vent":       ["Fermer les grilles d’aération d’une pièce", 4, "plan"],
  "room.vent":      ["Vider l’air d’une pièce", 5, "plan"],
  "room.suppress":  ["Lancer l’extinction à l’azote d’une pièce", 2, "plan"],
  "room.alarm":     ["Déclencher l’alarme d’une pièce", 2, "plan"],
  "power.room":     ["Couper le courant d’une pièce entière", 4, "plan"],
  "thermal.set":    ["Régler la température d’une pièce", 3, "plan"],
  "deck.act":       ["Agir sur tout un pont, une section ou plusieurs portes", 5, "plan"],
  "alarm.ack":      ["Acquitter une alarme", 3, "home"],
  "damage.view":    ["Consulter les pannes et leur emplacement", 2, "energy"],
  "ship.hatch":     ["Ouvrir les trappes extérieures (combustible du réacteur)", 4, "energy"],
  "power.breaker":  ["Couper ou rétablir un pont ou une pièce au compteur", 4, "energy"],
  "power.device":   ["Éteindre ou rallumer un appareil à distance", 4, "energy"],
  "crew.vitals":    ["Voir l’état et la position de chacun", 3, "crew"],
  "crew.assign":    ["Affecter le personnel", 5, "crew"],
  "grades.edit":    ["Créer et organiser les grades", 6, "crew"],
  "cam.view":       ["Consulter les caméras de surveillance", 3, "cameras"],
  "cam.move":       ["Orienter les caméras", 3, "cameras"],
  "cam.screen":     ["Afficher une caméra sur un écran", 3, "cameras"],
  "info.general":   ["Publier sur le canal général", 5, "chat"],
  "info.crew":      ["Publier sur le canal de l’équipage", 4, "chat"],
  "alarm.general":  ["Déclarer une alerte sur le vaisseau", 5, "pa"],
  "announce":       ["Faire une annonce", 6, "pa"],
  "pa.play":        ["Diffuser un signal (quart, début ou fin de communication)", 4, "pa"],
  "mobilize":       ["Mobiliser l’équipage par la puce", 6, "pa"],
  "nav.jump":       ["Lancer un saut hyperespace", 6, "galaxy"],
  "comlink.rename": ["Renommer une navette", 4, "starmap"],
  "base.announce":  ["Parler à toute une base", 2, "starmap"],
  "base.manage":    ["Administrer une base : nom, ouverture, alerte, scellés", 3, "starmap"],
  "base.dismantle": ["Démonter un module de base", 5, "starmap"],
  "proc.eject":     ["Saisir un code d’officier pour éjecter une pièce (terminal de passerelle)", 0, "procs"],
  "structure.edit": ["Nommer ponts, pièces et sections", 5, "structure"],
  "schedule.edit":  ["Régler le déroulé de la séance et l’ambiance lumineuse", 6, "structure"],
  "perms.edit":     ["Changer les niveaux d’accès", 7, "structure"],
  "kb.write":       ["Publier un document dans la Bibliothèque (au-delà de ses notes)", 2, "pc"],
  "kb.procedure":   ["Publier une procédure technique (lisible par tous)", 3, "pc"],
  "switchboard":    ["Tenir le standard des appels", 3, "puce"],
  "vote.create":    ["Ouvrir un vote ou un sondage", 4, "puce"]
};

/* =========================== Mindows : ordinateurs, bibliothèque, Abysse =========================== */
export const PC_APPS = {
  meridian: { name: "Meridian", desc: "Console de bord du vaisseau.", system: true },
  store: { name: "BlocStore", desc: "Boutique d’applications.", system: true },
  archives: { name: "Bibliothèque", desc: "Notes, articles et fiches de l’équipage, selon votre accréditation." },
  abysse: { name: "Abysse", desc: "Réseau anonyme. Échanges d’informations et de photos. Personne ne sait qui vous êtes… en principe." },
  demineur: { name: "Démineur spatial", desc: "Déminez la ceinture d’astéroïdes." },
  serpent: { name: "Serpent orbital", desc: "Le classique, en apesanteur." },
  cameras: { name: "Surveillance", desc: "Caméras du bord (accréditation et poste requis) et caméras portatives avec leur code." },
  horloge: { name: "Horloge et quarts", desc: "L’heure de bord, la phase en cours, les suivantes et votre quart." },
  annuaire: { name: "Annuaire", desc: "Qui fait quoi à bord : recherche par nom, métier ou service (accès à la page Équipage requis)." },
  calculette: { name: "Calculette", desc: "Quatre opérations, pourcentages, et le ticket de vos calculs." },
  blochub: { name: "BlocHub", desc: "", hidden: true }
};
export const KB_CATS = { note: "Note", recherche: "Recherche", procedure: "Procédure technique", rapport: "Rapport" };
export const KB_PRIVATE = 99;
function hashStr(t) { let h = 2166136261; for (let i = 0; i < t.length; i++) { h ^= t.charCodeAt(i); h = Math.imul(h, 16777619); } return h >>> 0; }
/* Un ordinateur sur trois a « BlocHub » préinstallé (on ne sait pas qui l’a mis là). */
export function pcOf(state, key) {
  if (!state.computers) state.computers = {};
  key = String(key || "").slice(0, 24);
  if (!key) return null;
  if (!state.computers[key]) state.computers[key] = { apps: ["meridian", "store", "archives"].concat(hashStr(key) % 3 === 0 ? ["blochub"] : []), seen: 0 };
  return state.computers[key];
}
export function kbState(state) { if (!state.kb) state.kb = { articles: [], seq: 1 }; return state.kb; }
export function dwState(state) { if (!state.darkweb) state.darkweb = { posts: [], alias: {}, seq: 1, salt: Math.random().toString(36).slice(2, 8) }; return state.darkweb; }
export function dwAlias(state, pid) {
  const d = dwState(state);
  if (d.alias[pid]) return d.alias[pid];
  const W = ["Ombre", "Écho", "Spectre", "Rouille", "Néon", "Vide", "Corbeau", "Silice", "Fantôme", "Brume"];
  const h = hashStr(pid + d.salt);
  return W[h % W.length] + "-" + (h >>> 8).toString(16).slice(0, 4).toUpperCase();
}
/* Lecture d’un document : l’auteur, l’admin ; une procédure technique se lit librement ; sinon niveau suffisant. */
export function kbCanRead(state, actor, a) {
  if (!actor) return false;
  if (actor.admin || a.author === actor.id) return true;
  if (a.level === KB_PRIVATE) return false;
  if (a.cat === "procedure") return true;
  return levelOf(actor) >= (a.level | 0);
}

/* Postes de travail (bloc en jeu, terminal « WS-métier-… ») : pages ouvertes d'office pour ce métier. */
export const WS_PRESETS = {
  ingenieur: ["home", "energy", "plan", "procs", "log"],
  medecin: ["home", "crew", "plan", "log"],
  pilote: ["home", "galaxy", "starmap", "plan", "log"],
  securite: ["home", "doors", "cameras", "crew", "plan", "log"],
  chercheur: ["home", "galaxy", "starmap", "log"],
  commandement: ["home", "plan", "doors", "energy", "crew", "pa", "galaxy", "starmap", "procs", "log", "structure"],
  logistique: ["home", "energy", "plan", "log"],
  communications: ["home", "pa", "starmap", "log"],
  agronome: ["home", "plan", "energy", "log"]
};
export const POSTES = { commun: "Pour tous", commandement: "Commandement", ingenieur: "Ingénierie", medecin: "Médical", pilote: "Pilotage et navigation", securite: "Sécurité",
  chercheur: "Recherche", logistique: "Logistique", communications: "Communications", agronome: "Agronomie", admin: "Poste admin" };
/* Poste d'une personne : le poste de travail utilisé, sinon son métier, son rôle ou son groupe. */
export function posteOf(me) {
  if (!me) return "commun";
  if (me.ws && WS_PRESETS[me.ws]) return me.ws;
  const s = ((me.job || "") + " " + (me.role || "") + " " + (me.group || "")).toLowerCase();
  if (/ing[ée]n|tech|m[ée]can|maintenance|[ée]lectric/.test(s)) return "ingenieur";
  if (/m[ée]dec|infirm|soin|chirurg|sant/.test(s)) return "medecin";
  if (/pilot|navig|timon/.test(s)) return "pilote";
  if (/s[ée]curit|milit|soldat|garde|police/.test(s)) return "securite";
  if (/cherch|scien|labo|biolog|g[ée]olog|explor/.test(s)) return "chercheur";
  if (/logist|intend|soute|stock|quartier/.test(s)) return "logistique";
  if (/communic|radio|transm|presse/.test(s)) return "communications";
  if (/agro|serre|hydropon|cultiv|agricult/.test(s)) return "agronome";
  if (/capit|command|officier|amiral|second/.test(s) || (me.level | 0) >= 5) return "commandement";
  return "commun";
}
export const WS_NAMES = { ingenieur: "Poste ingénierie", medecin: "Poste médical", pilote: "Poste de pilotage", securite: "Poste de sécurité", chercheur: "Poste de recherche",
  commandement: "Poste de commandement", logistique: "Poste logistique", communications: "Poste communications", agronome: "Poste agronomie" };
export function wsJob(term) { const m = /^WS-([a-z]+)-/.exec(term || ""); return m && WS_PRESETS[m[1]] ? m[1] : null; }
/* Pages d'un terminal : terminal configuré, ou poste de travail (préréglage), sinon toutes. */
export function termPages(state, term) {
  if (term && state.terminals[term]) return state.terminals[term].pages;
  const j = wsJob(term);
  if (j) return WS_PRESETS[j].concat(["chat"]);
  return Object.keys(PAGES);
}

/* Réseaux : état propre au site (consignes, calibres, sas) — la télémétrie arrive à part. */
export function netState(state) {
  if (!state.power) state.power = { ratings: {}, telem: null, events: [] };
  if (!Array.isArray(state.power.roomsOff)) state.power.roomsOff = [];
  if (!state.thermal) state.thermal = {};
  if (!state.airlocks) state.airlocks = { cfg: {}, list: [] };
  if (!state.sansSoins) {   // système de soin retiré du mod le 27/12/2026 : on efface ce qu'il avait laissé
    delete state.diseases; delete state.dzv; if (Array.isArray(state.faults)) state.faults = state.faults.filter(f => f.key !== "bio.pathogen");
    if (state.kb && Array.isArray(state.kb.articles)) for (const a of state.kb.articles) if (a.cat === "pathologie") a.cat = "recherche";
    if (state.inv) for (const k of ["real", "err", "ref"]) if (state.inv[k]) delete state.inv[k].meds;
    state.sansSoins = 1;
  }
  if (!state.simple) {   // 28/12/2026 : une avarie par machine, plus de réglage du réacteur ni de systèmes à couper ; séances de 21 h à 23 h 30
    if (Array.isArray(state.faults)) state.faults = state.faults.filter(f => FAULT_INDEX[f.key]);
    for (const d of Object.values(state.doors || {})) delete d.broken;
    if (state.perms) { delete state.perms["power.reactor"]; delete state.perms["power.system"]; }
    if (state.schedule && Array.isArray(state.schedule.slots) && state.schedule.slots.map(x => x[1]).join() === "19:00,19:10,20:30,20:45,22:20,22:30") state.schedule.slots = scheduleDefault().slots;
    delete state.life; state.power.telem = null;
    state.simple = 1;
  }
  if (state.simple < 2) {   // 28/12/2026 (soir) : plus de brouillage à déclencher, les communications dépendent de la distance ; l'extinction est à la portée de l'équipage
    if (Array.isArray(state.faults)) state.faults = state.faults.filter(f => FAULT_INDEX[f.key]);
    if (state.perms && state.perms["room.suppress"] === 3) state.perms["room.suppress"] = 2;
    state.simple = 2;
  }
  if (state.simple < 3) {   // 30/12/2026 : console refaite, 26 pages ramenées à 18 ; les terminaux déjà réglés gardent l'équivalent, les vannes n'ont jamais existé en jeu
    for (const t of Object.values(state.terminals || {})) t.pages = [...new Set((t.pages || []).map(pageOf).filter(Boolean))];
    if (state.screens) for (const box of [state.screens.cfg, state.screens.groups]) for (const c of Object.values(box || {})) if (c && c.mode === "page") c.page = screenPageOf(c.page);
    if (state.perms) delete state.perms["valve.set"];
    delete state.valves; delete state.networks;
    state.simple = 3;
  }
  return state;
}
export const defaultPerms = () => Object.fromEntries(Object.entries(ACTIONS).map(([k, v]) => [k, v[1]]));

/* Catalogue des avaries (poste admin uniquement). Deux avaries seulement : une machine en panne, une paroi abîmée. Le reste est de la mise en scène.
   target : machine (une machine, une pièce, ou au hasard) | hull (une pièce, ou au hasard) | room | ship */
export const FAULTS = [
  ["Avaries", [
    ["machine.fail", "Panne de machine", "machine", "La machine s’arrête et fume. Rien n’empire. Réparation : trousse à outils et un lot de pièces de rechange"],
    ["hull.breach", "Dommage de coque", "hull", "Une paroi se creuse et l’air fuit : la réserve d’oxygène se vide en une heure et demie de jeu. Même réparation"]]],
  ["Scènes", [
    ["fuses.blow", "Plombs sautés", "ship", "Courant de secours, et toutes les portes s’ouvrent, sauf les sas, celles qui donnent sur le vide et les biométriques. L’équipage réarme au réacteur à fusion, sur place"],
    ["fire", "Incendie", "hull", "Allume trois foyers dans une pièce, choisie ou au hasard. Les bouches d’aération le détectent ; l’équipage doit lancer l’extinction"],
    ["computer.reboot", "Rébellion de l’ordinateur de bord", "ship", "À jouer par l’ordinateur de bord. L’équipage peut l’éteindre en débranchant les six modules de sa mémoire, à son noyau (bloc « Noyau A.T.L.A.S. ») : il lui reste alors 3 minutes, puis consoles muettes et portes en manuel pendant le redémarrage"]]]
];
export const FAULT_INDEX = Object.fromEntries(FAULTS.flatMap(([cat, l]) => l.map(f => [f[0], { key: f[0], name: f[1], target: f[2], effect: f[3], cat }])));

/* ------------------------------------------------------------------ */
const uid = (p) => p + Math.random().toString(36).slice(2, 8);
const clone = (o) => JSON.parse(JSON.stringify(o));
export const envDefault = () => ({ p: 101.3, o2: 20.9, co2: 0.04, t: 21, g: 1.0, power: true });

export function emptyShip(name = "Meridian") {
  return {
    v: PROTOCOL_VERSION,
    ship: { name, demo: false, alert: null, lastStructure: null, modOnline: false },
    decks: [], rooms: {}, doors: {}, sections: {}, terminals: {},
    accessGroups: {}, people: {}, perms: defaultPerms(),
    procs: [], faults: [], acks: [], log: [],
    computer: { refuse: false, message: "" },
    stocks: { fuel: 100, water: 100, food: 100, o2: 100, parts: 100 },
    nav: navEmpty(),
    screens: screensEmpty(),
    pa: paEmpty(),
    craft: craftEmpty(),
    computers: {}, kb: { articles: [], seq: 1 }, darkweb: { posts: [], alias: {}, seq: 1, salt: "" },
    seq: 1
  };
}

/* ============================ Navigation ============================= */
/* Catalogue (systèmes, planètes, champs de météorites) : même JSON que le mod (meridian/shared/nav-default.json).
   Le Worker fait autorité sur le catalogue ; le mod fait autorité sur la position réelle (système, carburant, saut). */
export const NAV_DEFAULT = NAV_JSON;
export const PLANET_STYLES = ["earth", "titan", "io", "lava", "lava_methane", "ocean", "ocean_ice", "ocean_cold", "tidal", "ice_white", "ice_blue",
  "ice_cyan", "ice_grey", "rocky_grey", "rocky_dark", "desert_red", "toxic_yellow", "gas_orange", "gas_pale", "gas_purple", "gas_blue"];
export const RETHIUM_DIM = "rebirth:rethium";
export const JUMP_INTRO_MS = 3000;
export function navEmpty() {
  return { catalog: clone(NAV_JSON), system: NAV_JSON.start, fuel: 0, fuelMode: "tanks", tanks: 0, jump: null, comlinks: [], analyses: {}, depart: null, at: 0 };
}
/* Durée d'un saut (s). Pensée pour un événement en séances de 2 h 30 : un saut de 10 al dure environ 25 min,
   le temps de vivre la traversée à bord ; plafonnée (1 h par défaut) pour qu'un saut tienne dans une session. */
export function navSeconds(J, dist) {
  const s = (J.baseSeconds ?? 300) + (J.secondsPerLy ?? 120) * dist;
  return Math.round(Math.min(J.maxSeconds || 3600, s));
}
/* Anciennes règles de saut (30 s + 6 s/al, pensées pour les tests) : passage aux durées de l'événement. */
export function navMigrate(state) {
  const J = state.nav && state.nav.catalog && state.nav.catalog.jump;
  if (J && J.baseSeconds === 30 && J.secondsPerLy === 6) Object.assign(J, { baseSeconds: 300, secondsPerLy: 120, maxSeconds: 3600 });
  if (J && !J.maxSeconds) J.maxSeconds = 3600;
}
export function navSystem(cat, id) { return (cat.systems || []).find(s => s.id === id) || null; }
/* Couloirs sans Rethium : un saut en suit un. Un système ajouté à la main, sans aucun couloir, n'obéit qu'à la distance. */
export function navNeighbours(cat, id) { return (cat.routes || []).filter(r => r[0] === id || r[1] === id).map(r => r[0] === id ? r[1] : r[0]); }
/* Le départ manqué : le plan de vol tient en un saut, du système de départ au but. Tant que le vaisseau n'est pas parti, c'est le seul saut possible ;
   il sera dévié, et le système de départ, noyé dans le Rethium, ne se rejoint plus. */
export function navOrigin(cat, id) { return !!(cat.prevu && cat.prevu.length === 2 && cat.prevu[0] === id); }
export function navPlanned(cat, a, b) { return navOrigin(cat, a) && cat.prevu[1] === b; }
export function navAdrift(nav) { const c = nav.catalog; return !!(c.prevu && c.prevu.length === 2) && nav.system !== c.prevu[0]; }
export function navCharge(nav, now = Date.now()) {
  const d = nav.depart || {}; if (navAdrift(nav)) return { charge: 1, reste: 0, monte: false };
  if (!d.total) return { charge: d.charge ?? .02, reste: 0, monte: false };
  const reste = Math.max(0, d.reste - (now - (d.at || now)) / 1000), x = 1 - reste / d.total; return { charge: .02 + .98 * (Math.exp(4 * x) - 1) / (Math.exp(4) - 1), reste, monte: true, total: d.total };
}
/* Nombre de sauts d'un système à un autre, le long des couloirs ; −1 : aucun chemin. */
export function navHops(cat, a, b) {
  const vu = { [a]: 0 }, f = [a]; for (const q of f) { if (q === b) return vu[q]; for (const n of navNeighbours(cat, q)) if (!(n in vu)) { vu[n] = vu[q] + 1; f.push(n); } } return -1;
}
/* Relevé de terrain : ce qu'il en coûte de vivre sur un monde ne se sait qu'une fois l'analyseur posé là-bas. */
export function navSurveyed(nav, planet) { return !!(nav.analyses || {})[planet]; }
export function navLinked(cat, a, b) { const n = navNeighbours(cat, a); return n.includes(b) || !n.length || !navNeighbours(cat, b).length; }
/* Ce que l'on sait d'un système : tout de ceux où l'on est passé, et de leurs voisins ; des autres, le nom et le nombre de mondes. */
export function navKnown(nav, id) {
  const cat = nav.catalog, vu = [nav.system, ...(nav.visited || [])];
  return !(cat.routes || []).length || vu.includes(id) || vu.some(v => navNeighbours(cat, v).includes(id)) || !navNeighbours(cat, id).length;
}
export function navDistance(a, b) { return a && b ? Math.hypot(a.x - b.x, a.y - b.y) : Infinity; }
/* Peut-on sauter vers ce système ? { ok, why, dist, fuel, seconds } */
export function navReach(state, id) {
  const n = state.nav, cat = n.catalog, from = navSystem(cat, n.system), to = navSystem(cat, id), J = cat.jump || {};
  if (!to) return { ok: false, why: "Système inconnu." };
  const plan = from && navPlanned(cat, from.id, id), dist = plan && to.real ? to.real : navDistance(from, to), presse = plan && navCharge(n).monte, fuel = dist * (J.fuelPerLy ?? 0.5), seconds = navSeconds(J, dist);
  let why = null;
  if (n.jump) why = "Un saut est déjà en cours.";
  else if (from && from.id === to.id) why = "Le vaisseau est déjà dans ce système.";
  else if (from && navOrigin(cat, from.id) && !plan) why = `Le plan de vol tient en un saut : ${(navSystem(cat, cat.prevu[1]) || {}).name}. Partout ailleurs, le Rethium ferme le passage.`;
  else if (presse) why = null;
  else if (navOrigin(cat, to.id)) why = "La charge en Rethium y est hors échelle : plus aucun passage ne mène au système solaire.";
  else if (from && !plan && !navLinked(cat, from.id, to.id)) {
    const via = navNeighbours(cat, from.id).filter(q => navNeighbours(cat, q).includes(to.id)).map(q => (navSystem(cat, q) || {}).name).filter(Boolean);
    why = "Le Rethium ferme le passage." + (via.length ? ` Passez par ${via.join(" ou ")}.` : " Aucun couloir ne mène à ce système depuis ici.");
  }
  else if (dist > (J.maxLy ?? 12) + 1e-6) why = `Hors de portée : ${dist.toFixed(1)} al (saut maximal ${J.maxLy ?? 12} al).`;
  else if ((n.fuel || 0) + 1e-9 < fuel) why = `Matière noire insuffisante : ${fuel.toFixed(2)} g requis, ${(+n.fuel || 0).toFixed(2)} g disponibles.`;
  return { ok: !why, why, dist, fuel, seconds };
}
/* Message « nav » du mod : position réelle du vaisseau. */
/* BlocHub piloté par les animateurs (commandes du mod) : nom forcé, installation, popup à la prochaine ouverture d’application. */
export function applyBlocHub(state, m, now = Date.now()) {
  if (!state.bh) state.bh = {};
  const who = String(m.uuid || "");
  const e = who ? (state.bh[who] = state.bh[who] || { names: [], pop: [] }) : null;
  switch (m.op) {
    case "name": if (e) { const n = clean(m.name || "", 40); if (m.clear) e.names = []; else if (n && !e.names.includes(n)) e.names.push(n); e.names = e.names.slice(-8); } break;
    case "popup": if (e) { e.pop.push({ t: now, text: clean(m.text || "", 200), name: clean(m.name || "", 40) }); e.pop = e.pop.slice(-5); } break;
    case "install": if (m.pc) { const pc = pcOf(state, String(m.pc)); if (pc && !pc.apps.includes("blochub")) pc.apps.push("blochub"); } break;
  }
}

/* Position d'une planète sur son orbite (même calcul que NavCatalog.Orbit côté mod), t en secondes de jeu */
export function planetPos(p, t) {
  const o = p.orbit; if (!o || !isFinite(t)) return p.pos;
  const a = (o.phase + 360 * t / Math.max(0.01, o.periodHours * 3600)) * Math.PI / 180, i = (o.incl || 0) * Math.PI / 180;
  return [o.center[0] + o.radius * Math.cos(a), o.center[1] + o.radius * Math.sin(a) * Math.sin(i), o.center[2] + o.radius * Math.sin(a) * Math.cos(i)];
}
export function navTime(n, now = Date.now()) { return isFinite(n && n.t) ? n.t + (now - (n.tAt || now)) / 1000 * (isFinite(n.tf) ? n.tf : 1) : NaN; }

export function applyNav(state, m, now = Date.now()) {
  const n = state.nav || (state.nav = navEmpty());
  if (m.system && navSystem(n.catalog, m.system)) n.system = m.system;
  if (m.fuel !== undefined) n.fuel = +m.fuel;
  for (const k of ["visited"]) if (Array.isArray(m[k])) n[k] = m[k].slice(0, 200).map(x => String(x).slice(0, 60));
  if (n.system && !(n.visited || (n.visited = [])).includes(n.system)) n.visited.push(n.system);
  if (m.analyses && typeof m.analyses === "object") n.analyses = Object.fromEntries(Object.entries(m.analyses).slice(0, 300).map(([k, v]) => [clean(k, 60), clean(v, 60)]));
  if (m.decrets && typeof m.decrets === "object") n.decrets = Object.fromEntries(Object.entries(m.decrets).slice(0, 300).map(([k, v]) => [clean(k, 60), clean(v, 120)]));
  if (m.colonies && typeof m.colonies === "object") n.colonies = Object.fromEntries(Object.entries(m.colonies).slice(0, 100).map(([k, v]) => [clean(k, 60), { nom: clean(v.nom || "", 40), jour: +v.jour || 0, ouverte: !!v.ouverte }]));
  if (m.depart && typeof m.depart === "object") n.depart = { charge: +m.depart.charge || 0, reste: +m.depart.reste || 0, total: +m.depart.total || 0, vers: clean(m.depart.vers || "", 60), at: now };
  if (m.fuelMode) n.fuelMode = m.fuelMode;
  if (m.tanks !== undefined) n.tanks = m.tanks | 0;
  n.jump = m.jump ? { to: m.jump.to, seconds: m.jump.seconds | 0, startAt: now - (+m.jump.elapsedMs || 0) } : null;
  /* Départ annoncé : des personnes sont hors du vaisseau, le mod attend jusqu'à cinq minutes */
  n.call = m.call && m.call.to ? { to: String(m.call.to), at: now + (+m.call.left || 0) * 1000, out: (Array.isArray(m.call.out) ? m.call.out : []).slice(0, 40).map(x => clean(x, 40)) } : null;
  if (Array.isArray(m.comlinks)) n.comlinks = m.comlinks.slice(0, 200);
  /* Position réelle du vaisseau dans le système (il se déplace) et horloge des orbites */
  if (m.ship && isFinite(+m.ship.x)) n.ship = { x: +m.ship.x, y: +m.ship.y || 0, z: +m.ship.z, yaw: +m.ship.yaw || 0, speed: +m.ship.speed || 0 };
  if (isFinite(+m.t)) { n.t = +m.t; n.tAt = now; n.tf = isFinite(+m.tf) ? +m.tf : 1; }
  n.at = now;
}
function cleanPlanet(p, old) {
  const num = (v, d) => isFinite(+v) ? +v : d;
  const out = {
    id: clean(p.id || (old && old.id) || (String(p.name || "planete").normalize("NFD").replace(/[\u0300-\u036f]/g, "").slice(0, 24) + "_" + Math.random().toString(36).slice(2, 5)), 40).replace(/[^a-z0-9_]/gi, "_").toLowerCase(),
    name: clean(p.name, 60) || "Planète", style: PLANET_STYLES.includes(p.style) ? p.style : "rocky_grey",
    atmosphere: /^#[0-9a-f]{6}$/i.test(p.atmosphere || "") ? p.atmosphere : "#aaccff",
    spin: num(p.spin, 0.4), size: Math.max(16, Math.min(4096, num(p.size, 160))),
    pos: [num((p.pos || [])[0], 0), num((p.pos || [])[1], 100), num((p.pos || [])[2], 0)],
    dimension: clean(p.dimension, 80) || RETHIUM_DIM, ring: !!p.ring,
    info: (p.info || []).filter(i => i && (i.k || i.v)).slice(0, 30).map(i => ({ k: clean(i.k, 40), v: clean(i.v, 320), show: i.show !== false, ...(i.sol ? { sol: true } : {}) }))
  };
  const fi = p.fiche !== undefined ? p.fiche : old && old.fiche;
  if (fi && typeof fi === "object") out.fiche = { titre: clean(fi.titre, 60), note: Math.max(0, Math.min(5, num(fi.note, 0))), vie: !!fi.vie, prix: clean(fi.prix, 200), abonde: clean(fi.abonde, 200), manque: clean(fi.manque, 200) };
  out.rethium = out.dimension === RETHIUM_DIM || (p.rethium !== undefined ? !!p.rethium : !!(old && old.rethium));
  const o = p.orbit !== undefined ? p.orbit : old && old.orbit;
  if (o && Array.isArray(o.center)) out.orbit = { center: [0, 1, 2].map(i => num(o.center[i], i === 1 ? 100 : 0)), radius: Math.max(0, num(o.radius, 1000)), periodHours: Math.max(0.01, num(o.periodHours, 48)), phase: num(o.phase, 0), incl: num(o.incl, 0) };
  if (p.env && !out.rethium) {
    const atm = {};
    for (const [k, v] of Object.entries(p.env.atm || {})) if (["O2", "N2", "CO2", "H2", "CH4", "NH3"].includes(k) && isFinite(+v)) atm[k] = Math.max(0, +v);
    out.env = { g: Math.max(0, Math.min(12, num(p.env.g, 1))), t: num(p.env.t, 15), atm };
  }
  return out;
}

/* =========================== Écrans ===========================
   Les écrans (bloc, écran plat, écran transparent) sont déclarés par le mod.
   Contenu affiché, du plus prioritaire au moins prioritaire :
   1. relais en jeu (ordinateur : recopie ou écran précis), sauf mode « par défaut » ;
   2. réglage admin de l'écran ; 3. réglage admin de son groupe ; 4. écran d'état. */
export const SCREEN_TYPES = { screen: "Écran", flatscreen: "Écran plat", transparent: "Écran transparent" };
export const SCREEN_MODES = { status: "État du vaisseau", page: "Page Meridian", text: "Texte", url: "Adresse web", camera: "Caméra de surveillance" };
export function screensEmpty() { return { list: {}, meta: {}, cfg: {}, groups: {} }; }
export function cleanScreenCfg(c) {
  c = c || {};
  const mode = SCREEN_MODES[c.mode] ? c.mode : "status";
  const out = { mode };
  if (mode === "page") { out.page = screenPageOf(c.page); out.level = Math.max(0, Math.min(7, c.level | 0)); if (c.uuid) out.uuid = clean(c.uuid, 64); if (c.mirror) out.mirror = clean(String(c.mirror), 24); }
  if (mode === "text") { out.text = clean(c.text, 600); out.size = Math.max(1, Math.min(5, (c.size | 0) || 3)); out.color = /^#[0-9a-f]{6}$/i.test(c.color || "") ? c.color : "#62e6f2"; }
  if (mode === "url") { const u = String(c.url || "").trim().slice(0, 500); out.url = /^https:\/\//i.test(u) ? u : ""; }
  if (mode === "camera") out.cam = clean(c.cam, 24);
  return out;
}
/* Message « screens » du mod : liste complète des écrans posés. */
export function applyScreens(S, m, now = Date.now()) {
  const sc = S.screens || (S.screens = screensEmpty());
  if (!Array.isArray(m.list)) return;
  const list = {};
  for (const x of m.list.slice(0, 500)) {
    if (!x || !x.id) continue;
    const id = clean(x.id, 24);
    list[id] = { id, type: SCREEN_TYPES[x.type] ? x.type : "screen", dim: clean(x.dim, 80), x: +x.x || 0, y: +x.y || 0, z: +x.z || 0, w: Math.max(1, x.w | 0), h: Math.max(1, x.h | 0),
      relay: x.relay ? clean(x.relay, 24) : null, override: x.override && x.override.mode && x.override.mode !== "default" ? cleanScreenCfg(x.override) : null, seen: now };
  }
  sc.list = list;
}
export function screenEffective(S, id) {
  const sc = S.screens || screensEmpty(), s = sc.list[id], meta = sc.meta[id] || {};
  if (sc.cfg[id] && sc.cfg[id].mode === "camera") return Object.assign({}, sc.cfg[id], { src: "screen" });   // caméra par écran : prime sur le relais
  if (s && s.override) return Object.assign({}, s.override, { src: "relay" });
  if (sc.cfg[id]) return Object.assign({}, sc.cfg[id], { src: "screen" });
  if (meta.group && sc.groups[meta.group]) return Object.assign({}, sc.groups[meta.group], { src: "group" });
  return { mode: "status", src: "default" };
}
/* Vue d'un écran : lecture seule, au niveau d'accès choisi (ou de la personne suivie en recopie). */
export function displayView(S, id) {
  const cfg = screenEffective(S, id);
  let level = cfg.level | 0;
  if (cfg.uuid && S.people[cfg.uuid]) level = S.people[cfg.uuid].level | 0;
  const viewer = { id: "display", name: "ÉCRAN", level, role: "Écran", job: "", group: "", team: "aucune", tags: [], admin: false };
  const v = viewFor(S, viewer, null);
  for (const p of Object.values(v.people)) { p.vitals = null; p.room = null; }
  if (cfg.mode === "page" && cfg.page === "energy" && !can(S, viewer, "damage.view", null)) Object.assign(cfg, { mode: "status", denied: true });
  const sc = S.screens || screensEmpty();
  v.display = { id, cfg, screen: sc.list[id] || null, name: (sc.meta[id] || {}).name || id };
  v.me.perms = Object.fromEntries(Object.keys(v.me.perms).map(k => [k, false]));
  return v;
}

/* =========================== Diffusion (haut-parleurs) ===========================
   Haut-parleurs et micros déclarés par le mod. Alerte générale niveaux 1 à 5 (son en boucle sur les
   haut-parleurs ciblés), signaux ponctuels, messages enregistrés par l'admin joués par-dessus l'alarme. */
export const PA_LEVELS = {
  "1": ["Niveau 1 · rassemblement", "warn"], "2": ["Niveau 2 · dépressurisation ou manœuvre technique", "warn"],
  "3": ["Niveau 3 · pressurisation non garantie, verrouillage des portes imminent", "crit"],
  "4": ["Niveau 4 · incendie ou brèche, évacuez", "crit"], "5": ["Niveau 5 · évacuation vers une zone sécurisée", "crit"]
};
export const PA_SOUNDS = { shift_change: "Changement de quart", comm_start: "Début de communication", comm_end: "Fin de communication", big_door: "Bruit de grosse porte" };
export function paEmpty() { return { list: {}, mics: {}, meta: {}, msgs: {}, alert: null }; }
/* Message « speakers » du mod : liste complète des haut-parleurs et micros. */
export function applySpeakers(S, m, now = Date.now()) {
  const pa = S.pa || (S.pa = paEmpty());
  const one = (x) => ({ id: clean(x.id, 24), dim: clean(x.dim, 80), x: +x.x || 0, y: +x.y || 0, z: +x.z || 0, room: x.room ? clean(x.room, 60) : null, seen: now });
  if (Array.isArray(m.list)) { pa.list = {}; for (const x of m.list.slice(0, 1000)) if (x && x.id) { const o = one(x); pa.list[o.id] = o; } }
  if (Array.isArray(m.mics)) { pa.mics = {}; for (const x of m.mics.slice(0, 200)) if (x && x.id) { const o = one(x); o.onAir = x.onAir ? clean(x.onAir, 40) : null; pa.mics[o.id] = o; } }
}
const paMeta = (S, id) => (S.pa.meta[id] || {});
/* Cible → identifiants des haut-parleurs actifs. target : {kind:"all"} | {kind:"group", value} | {kind:"room", value} | {kind:"ids", value:[...]} */
export function paTargets(S, target) {
  const pa = S.pa || paEmpty(), t = target || { kind: "all" };
  return Object.values(pa.list).filter(sp => paMeta(S, sp.id).enabled !== false && (
    t.kind === "group" ? paMeta(S, sp.id).group === t.value :
    t.kind === "room" ? sp.room === t.value :
    t.kind === "ids" ? (t.value || []).includes(sp.id) : true)).map(sp => sp.id);
}
function cleanTarget(t) {
  t = t || {};
  const kind = ["all", "group", "room", "ids"].includes(t.kind) ? t.kind : "all";
  return kind === "ids" ? { kind, value: (Array.isArray(t.value) ? t.value : []).map(x => clean(x, 24)).slice(0, 500) } : kind === "all" ? { kind } : { kind, value: clean(t.value, 60) };
}
export function paTargetLabel(S, t) {
  if (!t || t.kind === "all") return "tout le vaisseau";
  if (t.kind === "group") return "groupe « " + t.value + " »";
  if (t.kind === "room") return (S.rooms[t.value] ? S.rooms[t.value].name : t.value);
  return (t.value || []).length + " haut-parleur(s)";
}
/* ============================ Fabrication ============================= */
/* Règles d'artisanat par objet : libre, interdit, ou réservé à des métiers / personnes ; recettes de remplacement
   (grille 3×3 d'identifiants d'objets) ouvertes à tous ou à certains seulement. Le mod applique les règles compilées
   dans l'ACL (liste des UUID autorisés). */
export const CRAFT_MODES = { all: "Libre (tout le monde)", restricted: "Réservé (métiers / personnes)", forbidden: "Interdit à tous" };
export function craftEmpty() { return { rules: {} }; }
const itemId = (v) => { const x = clean(v, 80).toLowerCase().replace(/\s+/g, ""); return /^[a-z0-9_.-]+:[a-z0-9_./-]+$/.test(x) ? x : (/^[a-z0-9_./-]+$/.test(x) ? "minecraft:" + x : ""); };
const strList = (a, n, max) => [...new Set((Array.isArray(a) ? a : []).map(x => clean(x, n)).filter(Boolean))].slice(0, max);
export function cleanCraftRule(r) {
  r = r || {};
  const mode = CRAFT_MODES[r.mode] ? r.mode : "all";
  const alts = (Array.isArray(r.alts) ? r.alts : []).slice(0, 8).map(a => {
    const grid = Array.from({ length: 9 }, (_, i) => itemId((a.grid || [])[i] || ""));
    const all = a.all !== false && !(a.jobs || []).length && !(a.people || []).length;
    return { grid, count: Math.max(1, Math.min(64, a.count | 0 || 1)), all, jobs: all ? [] : strList(a.jobs, 40, 30), people: all ? [] : strList(a.people, 64, 200) };
  }).filter(a => a.grid.some(Boolean));
  return { mode, jobs: mode === "restricted" ? strList(r.jobs, 40, 30) : [], people: mode === "restricted" ? strList(r.people, 64, 200) : [], alts, note: clean(r.note || "", 120) };
}
/* Personnes concernées par une liste métiers + personnes. */
export function craftAudience(S, jobs, people) {
  const js = new Set((jobs || []).map(j => j.toLowerCase()));
  return Object.values(S.people).filter(p => (people || []).includes(p.id) || (p.job && js.has(p.job.toLowerCase()))).map(p => p.id);
}
export function craftLabel(S, r) {
  if (r.mode === "forbidden") return "interdit à tous";
  if (r.mode === "all") return "libre";
  const parts = [];
  if (r.jobs.length) parts.push("métiers : " + r.jobs.join(", "));
  if (r.people.length) parts.push(r.people.map(id => (S.people[id] || {}).name || id.slice(0, 8)).join(", "));
  return "réservé à " + (parts.join(" · ") || "personne");
}
export function compileCraft(S) {
  const out = {};
  for (const [item, r] of Object.entries((S.craft || craftEmpty()).rules)) {
    out[item] = { mode: r.mode, allow: r.mode === "restricted" ? craftAudience(S, r.jobs, r.people) : [],
      alts: r.alts.map(a => ({ grid: a.grid, count: a.count, all: a.all, allow: a.all ? [] : craftAudience(S, a.jobs, a.people) })) };
  }
  return out;
}

/* État complet envoyé au mod (idempotent). */
export function paStateCmd(S) {
  const pa = S.pa || paEmpty(), a = pa.alert;
  const msg = a && pa.msgs[a.level] ? { id: pa.msgs[a.level].audio, interval: pa.msgs[a.level].interval } : null;
  const rooms = {};
  for (const r of Object.values(S.rooms)) if (r.alarm) rooms[r.id] = "4";
  const msgs = Object.fromEntries(Object.entries(pa.msgs).map(([lv, m]) => [lv, { id: m.audio, interval: m.interval }]));
  return { type: "pa.state", alert: a ? { level: a.level, speakers: paTargets(S, a.target), message: msg } : null, rooms, msgs,
    disabled: Object.keys(pa.list).filter(id => paMeta(S, id).enabled === false),
    mics: Object.fromEntries(Object.keys(pa.mics).map(id => [id, paTargets(S, (pa.meta[id] || {}).target || { kind: "all" })])) };
}
/* Simulation du saut en démo / sans mod. */
function navSimulate(S, now) {
  const n = S.nav; if (!n || !n.jump) return;
  if (now - n.jump.startAt >= JUMP_INTRO_MS + n.jump.seconds * 1000) { const parti = n.system, L = n.catalog.egares || [], egare = navPlanned(n.catalog, parti, n.jump.to) && ((n.depart && navSystem(n.catalog, n.depart.vers) && n.depart.vers) || L[Math.floor(Math.random() * L.length)]); n.system = egare || n.jump.to; n.jump = null; if (egare) n.depart = { charge: 1, reste: 0, total: 0, vers: "", at: now }; if (!(n.visited || (n.visited = [parti])).includes(n.system)) n.visited.push(n.system); log(S, "NAVIGATION", "Sortie d’hyperespace : système " + (navSystem(n.catalog, n.system) || {}).name + ".", "nav", now); }
}

export function log(state, who, text, kind = "info", now = Date.now()) {
  state.log.unshift({ t: now, who, text, kind });
  if (state.log.length > LOG_MAX) state.log.length = LOG_MAX;
}

/* ---------------------------- Permissions --------------------------- */
/* Ordinateur de bord incarné par un joueur : au-dessus du capitaine, mêmes droits que le poste admin. Il reste un membre
   d'équipage ordinaire dans le registre (contrairement à « admin », qui en est absent). */
export const AI_GRADE = "ia_bord", AI_OUTFITS = ["ia_bord", "ia_holo"];
/* Ordinateur de bord éteint (avarie jouée en jeu) : consoles muettes jusqu’au redémarrage. La marge couvre un mod qui se serait arrêté entre-temps. */
export const atlasOff = (state, now = Date.now()) => !!state.atlas && state.atlas.phase === "off" && now < state.atlas.until + 60000;
export const isAi = (p) => !!p && p.grade === AI_GRADE;
/* Niveau affiché : « MAX » pour l'ordinateur de bord. */
export const levelText = (p) => isAi(p) ? "MAX" : String(p ? p.level | 0 : 0);
export function levelOf(p) { return p ? (p.admin || isAi(p) ? 99 : (p.level | 0)) : -1; }

export function can(state, actor, action, term) {
  if (!actor) return false;
  if (atlasOff(state) && (isAi(actor) || !actor.admin)) return false;
  if (actor.admin) return true;
  if (state.computer.refuse) return false;
  const meta = ACTIONS[action];
  if (!meta) return false;
  if (term && (state.terminals[term] || wsJob(term)) && !termPages(state, term).includes(meta[2])) return false;
  return levelOf(actor) >= (state.perms[action] ?? meta[1]);
}

export function effectiveRule(state, door) {
  if (door.rule) return door.rule;
  if (door.group && state.accessGroups[door.group]) return state.accessGroups[door.group].rule || null;
  return null;
}

export function clauseMatch(c, p) {
  switch (c.t) {
    case "min": return levelOf(p) >= c.v;
    case "lv": return (c.v || []).includes(p.level | 0);
    case "p": return p.id === c.v;
    case "role": return (p.role || "") === c.v;
    case "job": return (p.job || "") === c.v;
    case "grp": return (p.group || "") === c.v;
    case "team": return (p.team || "") === c.v;
    case "tag": return (p.tags || []).includes(c.v);
    case "none": return false;
    default: return false;
  }
}

/* Peut-on ouvrir cette porte avec sa puce ? */
export function canOpenDoor(state, p, door) {
  if (!p || !door) return { ok: false, why: "Inconnu" };
  if (p.admin || isAi(p)) return { ok: true, why: p.admin ? "Admin" : "Ordinateur de bord" };
  if (p.vitals && p.vitals.alive === false) return { ok: false, why: "Puce inactive" };
  if (door.broken) return { ok: false, why: "Lecteur hors service" };
  if (door.state.lockdown) return { ok: false, why: "Porte scellée" };
  if (door.state.locked) return { ok: false, why: "Verrouillée" };
  if ((door.managers || []).includes(p.id)) return { ok: true, why: "Gestionnaire" };
  if ((door.grants || []).includes(p.id)) return { ok: true, why: "Autorisation spéciale" };
  const r = effectiveRule(state, door);
  if (!r || !r.any || !r.any.length) return { ok: true, why: "Accès libre" };
  return r.any.some(c => clauseMatch(c, p)) ? { ok: true, why: "Règle" } : { ok: false, why: "Accès refusé" };
}

export function ruleText(state, rule) {
  if (!rule || !rule.any || !rule.any.length) return "Accès libre";
  return rule.any.map(c => {
    switch (c.t) {
      case "min": return "niv. " + c.v + " et plus";
      case "lv": return "niv. " + (c.v || []).join(", ");
      case "p": return state.people[c.v] ? state.people[c.v].name : "personne inconnue";
      case "role": return "rôle « " + c.v + " »";
      case "job": return "métier « " + c.v + " »";
      case "grp": return c.v;
      case "team": return "équipe de " + c.v;
      case "tag": return "#" + c.v;
      case "none": return "personne (gestionnaires seulement)";
      default: return "?";
    }
  }).join(" · ou ");
}

/* Liste d'accès compilée, envoyée au mod pour un contrôle local instantané. */
export function compileAcl(state) {
  const people = Object.values(state.people);
  const doors = {};
  for (const d of Object.values(state.doors)) {
    const r = effectiveRule(state, d);
    doors[d.id] = {
      locked: !!d.state.locked, lockdown: !!d.state.lockdown, broken: !!d.broken,
      public: !r || !r.any || !r.any.length,
      allow: people.filter(p => !p.admin && !isAi(p) && canOpenDoor(state, p, d).ok).map(p => p.id)
    };
  }
  netState(state);
  const sections = {};
  for (const r of Object.values(state.rooms)) if (r.section) sections[r.id] = r.section;
  return { type: "acl", admins: people.filter(p => p.admin || isAi(p)).map(p => p.id), doors, craft: compileCraft(state), uniforms: compileUniforms(state),
    power: { sections, roomsOff: state.power.roomsOff }, thermal: state.thermal, airlocks: state.airlocks.cfg, chip: compileChip(state) };
}

/* ------------------------------ Alertes ----------------------------- */
export function roomStatus(state, r) {
  if (!r) return "ok";
  const sec = r.section && state.sections[r.section];
  if (secGone(sec)) return "gone";
  const e = r.env || {};
  if (r.flags && r.flags.fire) return "fire";
  if ((r.flags && r.flags.breach) || e.p < 60 || r.mode === "vent") return "vac";
  if (r.alarm || e.o2 < 18 || e.co2 > 1 || e.t < 5 || e.t > 40 || e.power === false || (r.flags && r.flags.alarm)) return "warn";
  return "ok";
}

export function computeAlerts(state, withSilent = false) {
  const out = [];
  if (state.comms && state.comms.jammer) out.push({ key: "jammer", lvl: "crit", text: "Brouillage des communications d’origine inconnue", room: null });
  if (state.ship.alert) out.push({ key: "ship", lvl: (PA_LEVELS[state.ship.alert] || [0, "warn"])[1], text: "Alerte générale · " + (PA_LEVELS[state.ship.alert] ? PA_LEVELS[state.ship.alert][0] : state.ship.alert), room: null });
  for (const b of Object.values(state.bases || {})) if (b.alerte) out.push({ key: "base:" + b.id, lvl: b.alerte > 1 ? "crit" : "warn", text: `${b.nom} : ${b.alerte > 1 ? "évacuation ordonnée" : "vigilance"}`, room: null });
  const S = state.life;
  if (S) {   // le vaisseau lui-même : courant, air, réserves
    if (S.mode === "plombs") out.push({ key: "life:plombs", lvl: "crit", text: "Plombs sautés, portes ouvertes", room: null });
    else if (S.mode === "secours") out.push({ key: "life:secours", lvl: "crit", text: "Aucun réacteur en marche, courant de secours", room: null });
    if (S.air === false) out.push({ key: "life:air", lvl: "crit", text: "Air non produit, le vaisseau vit sur sa réserve", room: null });
    if (S.reactors && S.fuel < .1) out.push({ key: "life:fuel", lvl: "warn", text: "Combustible du réacteur sous 10 %", room: null });
    if (S.waterCap && S.water / S.waterCap < .1) out.push({ key: "life:eau", lvl: "warn", text: "Réserve d’eau sous 10 %", room: null });
    if (S.reactors && S.wear != null && S.wear < (S.fireAt ?? .4)) out.push({ key: "life:usure", lvl: "warn", text: `Réacteur à ${Math.round(S.wear * 100)} % de son état, départs de feu possibles`, room: null });
  }
  for (const r of Object.values(state.rooms)) {
    const st = roomStatus(state, r), e = r.env || {};
    if (st === "gone") continue;
    if (r.flags && r.flags.fire) out.push({ key: "fire:" + r.id, lvl: "crit", text: "Incendie", room: r.id });
    if ((r.flags && r.flags.breach) || e.p < 60) out.push({ key: "vac:" + r.id, lvl: "crit", text: "Dépressurisation · " + Math.round(e.p) + " kPa", room: r.id });
    if (r.mode === "vent") out.push({ key: "vent:" + r.id, lvl: "warn", text: "Vidage en cours", room: r.id });
    if (e.o2 < 18) out.push({ key: "o2:" + r.id, lvl: e.o2 < 15 ? "crit" : "warn", text: "Oxygène bas · " + (+e.o2).toFixed(1) + " %", room: r.id });
    if (e.t < 5) out.push({ key: "cold:" + r.id, lvl: "warn", text: "Température · " + Math.round(e.t) + " °C", room: r.id });
    if (e.power === false) out.push({ key: "pwr:" + r.id, lvl: "warn", text: "Hors alimentation", room: r.id });
    if (r.alarm) out.push({ key: "man:" + r.id, lvl: "warn", text: "Alarme manuelle", room: r.id });
  }
  for (const f of state.faults) if (f.active && (withSilent || !f.silent) && f.target && f.target.kind === "door")
    out.push({ key: "f:" + f.id, lvl: "warn", text: FAULT_INDEX[f.key]?.name || f.key, room: null, door: f.target.id });
  for (const p of Object.values(state.people)) if (p.vitals && p.vitals.alive === false && !p.vitals.reported)
    out.push({ key: "dead:" + p.id, lvl: "crit", text: "Signal vital perdu · " + p.name, room: p.room || null });
  for (const r of (state.security && state.security.intrusions) || []) if (r.detected && (r.status === "running" || (r.ended && Date.now() - r.ended < 600000)))
    out.push({ key: "intr:" + r.id, lvl: "crit", text: r.status === "running" ? "Intrusion informatique en cours" : "Intrusion informatique", room: r.room || null });
  out.forEach(a => a.ack = state.acks.includes(a.key));
  return out;
}

/* =========================== Grades et uniformes ===========================
   Chaque grade a une catégorie, un insigne (barrettes, chevrons, étoiles) et un modèle d'uniforme.
   Le mod dessine l'uniforme par-dessus le skin et à la place des armures ; un seul détail (la ceinture)
   prend la couleur de l'armure portée. */
export const UNIFORM_TEMPLATES = {
  equipage: "Équipage", officier: "Officier d’équipage", armee: "Armée", armee_officier: "Officier de l’armée", securite: "Sécurité",
  colon: "Colon", ingenieur: "Ingénieur", medecin: "Médecin", pilote: "Pilote", explorateur: "Explorateur", scientifique: "Scientifique (laboratoire)", chercheur: "Chercheur (recherche)", agronome: "Agronome · hydroponie", cuisinier: "Cuisine · intendance",
  logistique: "Logistique · soute", communications: "Communications", administration: "Administration · RH",
  technicien: "Technicien (équipage)", medecin_bord: "Médecin de bord", accueil: "Personnel de bord · accueil",
  infirmier: "Infirmier", pompier: "Pompier-secouriste", mineur: "Mineur", raffineur: "Raffineur", constructeur: "Constructeur d’avant-poste", entretien: "Entretien de l’habitat",
  ia_bord: "Ordinateur de bord", ia_holo: "Ordinateur de bord · hologramme",
  civil: "Tenue civile (aucun uniforme)"
};
/* Couleurs de chaque uniforme (identiques aux textures du mod). sleeves : "full" ou "short" (avant-bras nus). */
export const UNIFORM_LOOK = {
  equipage:       { main: "#2a3b55", trim: "#9fb3c8", accent: "#62e6f2", pants: "#232f44", boots: "#16181c", belt: "#3a4150", sleeves: "full" },
  officier:       { main: "#1b2638", trim: "#e0b94a", accent: "#f2f4f6", pants: "#151d2b", boots: "#0f1012", belt: "#2a2f3a", sleeves: "full" },
  armee:          { main: "#3d4a35", trim: "#2b3326", accent: "#8a9a6a", pants: "#353f2f", boots: "#1d1f19", belt: "#2b2f25", sleeves: "full" },
  armee_officier: { main: "#2f3a2a", trim: "#e0b94a", accent: "#7a1f2b", pants: "#283223", boots: "#141510", belt: "#22261d", sleeves: "full" },
  securite:       { main: "#25272b", trim: "#c8333f", accent: "#c8333f", pants: "#1d1f22", boots: "#0e0e10", belt: "#141518", sleeves: "full" },
  colon:          { main: "#8a7354", trim: "#5f4d36", accent: "#c9b48a", pants: "#5a4a35", boots: "#3a2c1f", belt: "#3f3122", sleeves: "short" },
  ingenieur:      { main: "#c8681e", trim: "#d9e04a", accent: "#2b2b2b", pants: "#b45c19", boots: "#2a2420", belt: "#3a3a3a", sleeves: "full" },
  medecin:        { main: "#e8eef0", trim: "#2fb3c2", accent: "#d23a3a", pants: "#cfd8dc", boots: "#d6dde0", belt: "#9aa7ad", sleeves: "full" },
  pilote:         { main: "#55605a", trim: "#e07a2a", accent: "#2b2b2b", pants: "#4a5450", boots: "#1c1d1c", belt: "#2b2b2b", sleeves: "full" },
  explorateur:    { main: "#b8bec2", trim: "#e07a2a", accent: "#4d5a63", pants: "#a2a9ad", boots: "#3b3f42", belt: "#4d5a63", sleeves: "full" },
  scientifique:   { main: "#eef3f6", trim: "#4aa3ff", accent: "#4aa3ff", pants: "#3a4a5e", boots: "#1c2026", belt: "#c3ccd2", sleeves: "full" },
  chercheur:      { main: "#2e2f3a", trim: "#a88dff", accent: "#e8eef0", pants: "#272832", boots: "#1a1b20", belt: "#3a3b46", sleeves: "full" },
  agronome:       { main: "#5b7a3a", trim: "#c9b48a", accent: "#e0b94a", pants: "#4e6a32", boots: "#3a2c1f", belt: "#4a3a28", sleeves: "short" },
  cuisinier:      { main: "#eeeae2", trim: "#2b2b2b", accent: "#c8333f", pants: "#2b2b2b", boots: "#1c1c1c", belt: "#5a5a5a", sleeves: "full" },
  logistique:     { main: "#4f5660", trim: "#e8d24a", accent: "#e07a2a", pants: "#3f454d", boots: "#22252a", belt: "#2b2b2b", sleeves: "full" },
  communications: { main: "#2a3b55", trim: "#e8d24a", accent: "#62e6f2", pants: "#232f44", boots: "#16181c", belt: "#3a4150", sleeves: "full" },
  administration: { main: "#2b2f36", trim: "#c9d3d8", accent: "#7a1f2b", pants: "#24272d", boots: "#121214", belt: "#1a1c20", sleeves: "full" },
  technicien:     { main: "#2a3b55", trim: "#e07a2a", accent: "#e07a2a", pants: "#3a4150", boots: "#1c1d1f", belt: "#2b2b2b", sleeves: "full" },
  medecin_bord:   { main: "#1f2c42", trim: "#e8eef0", accent: "#d23a3a", pants: "#1a2436", boots: "#111316", belt: "#2a2f3a", sleeves: "full" },
  accueil:        { main: "#3b5f8a", trim: "#e0b94a", accent: "#f2f4f6", pants: "#24344c", boots: "#16181c", belt: "#2a2f3a", sleeves: "full" },
  infirmier:      { main: "#5fb8b0", trim: "#e8eef0", accent: "#d23a3a", pants: "#55a8a0", boots: "#e2e8ea", belt: "#3f7f79", sleeves: "short" },
  pompier:        { main: "#2a2c30", trim: "#e8d24a", accent: "#ef5a2a", pants: "#26282c", boots: "#121314", belt: "#3a2a20", sleeves: "full" },
  mineur:         { main: "#5a4a3a", trim: "#f08a24", accent: "#d9e04a", pants: "#3f3a35", boots: "#2a221c", belt: "#2b241e", sleeves: "full" },
  raffineur:      { main: "#6b7078", trim: "#e8b13a", accent: "#3a3d42", pants: "#55595f", boots: "#24262a", belt: "#3a3a3a", sleeves: "full" },
  constructeur:   { main: "#d8a62a", trim: "#e8eef0", accent: "#2b2b2b", pants: "#4a4f57", boots: "#2a2420", belt: "#3a3a3a", sleeves: "short" },
  ia_bord:        { main: "#e8eff5", trim: "#40dcff", accent: "#40dcff", pants: "#26303e", boots: "#141b25", belt: "#141b25", sleeves: "full" },
  ia_holo:        { main: "#2a86c8", trim: "#9cecff", accent: "#d6faff", pants: "#2274b4", boots: "#1c62a0", belt: "#5cc8f0", sleeves: "full" },
  entretien:      { main: "#4a5a52", trim: "#c9d3d8", accent: "#8fd07a", pants: "#3f4c45", boots: "#22252a", belt: "#2b2f2c", sleeves: "full" },
};
/* Couleur de la ceinture selon l'armure portée : le seul détail qui trahit l'armure. */
export const ARMOR_TIERS = { none: ["Sans armure", null], leather: ["Cuir", "#7a4a2a"], chainmail: ["Mailles", "#9a9a9a"], iron: ["Fer", "#dcdcdc"], gold: ["Or", "#e8c04a"], diamond: ["Diamant", "#4ee0e0"], netherite: ["Netherite", "#5a4a63"], turtle: ["Carapace", "#3fa34a"] };
export const GRADE_CATEGORIES = { equipage: "Équipage", armee: "Armée", travailleur: "Travailleurs", colon: "Colons", civil: "Civils" };
export const INSIGNIA_KINDS = { none: "Aucun", bar: "Barrettes", chevron: "Chevrons", star: "Étoiles" };
export function gradesDefault() {
  const g = (id, name, abbr, category, level, template, kind, count, color) => ({ id, name, abbr, category, level, template, insignia: { kind, count, color } });
  const SILVER = "#c9d3d8", GOLD = "#e0b94a";
  return [
    g("matelot", "Matelot", "MAT", "equipage", 1, "equipage", "bar", 1, SILVER),
    g("qm", "Quartier-maître", "QM", "equipage", 2, "equipage", "bar", 2, SILVER),
    g("enseigne", "Enseigne", "ENS", "equipage", 3, "officier", "bar", 1, GOLD),
    g("lieutenant", "Lieutenant", "LT", "equipage", 4, "officier", "bar", 2, GOLD),
    g("capcorvette", "Capitaine de corvette", "CC", "equipage", 5, "officier", "bar", 3, GOLD),
    g("second", "Second", "2ND", "equipage", 6, "officier", "star", 1, GOLD),
    g("capitaine", "Capitaine", "CPT", "equipage", 7, "officier", "star", 2, GOLD),
    g(AI_GRADE, "Ordinateur de bord", "IA", "equipage", 7, "ia_bord", "star", 3, "#40dcff"),
    g("soldat", "Soldat", "SDT", "armee", 2, "armee", "none", 0, SILVER),
    g("caporal", "Caporal", "CPL", "armee", 2, "armee", "chevron", 1, SILVER),
    g("sergent", "Sergent", "SGT", "armee", 3, "armee", "chevron", 2, SILVER),
    g("adjudant", "Adjudant", "ADJ", "armee", 3, "armee", "chevron", 3, GOLD),
    g("souslt", "Sous-lieutenant", "SLT", "armee", 4, "armee_officier", "bar", 1, GOLD),
    g("capitaine_armee", "Capitaine (armée)", "CNE", "armee", 5, "armee_officier", "bar", 3, GOLD),
    g("commandant_armee", "Commandant (armée)", "CDT", "armee", 6, "armee_officier", "star", 1, GOLD),
    g("travailleur", "Travailleur", "TRV", "travailleur", 2, "entretien", "none", 0, SILVER),
    g("chef_travailleur", "Chef d’équipe", "CHF", "travailleur", 3, "entretien", "chevron", 1, GOLD),
    g("colon", "Colon", "COL", "colon", 1, "colon", "none", 0, SILVER),
    g("chef_equipe", "RSG (représentant syndical)", "RSG", "colon", 2, "colon", "bar", 1, SILVER),
  ].map((x, i) => Object.assign(x, { order: i }));
}
export function gradesOf(state) {
  if (!Array.isArray(state.grades)) state.grades = gradesDefault();
  /* Nouveaux grades par défaut ajoutés après coup : on les ajoute sans toucher aux grades réglés. */
  if (!state.gradesV || state.gradesV < 3) {
    const have = new Set(state.grades.map(g => g.id));
    /* Déjà en version 2 : seul l'ordinateur de bord est nouveau (ne pas ressusciter un grade supprimé exprès). */
    for (const g of gradesDefault()) if (!have.has(g.id) && (!state.gradesV || g.id === AI_GRADE)) state.grades.push(g);
    /* L'ordinateur de bord se range juste après le capitaine. */
    const cap = state.grades.find(g => g.id === "capitaine"), ia = state.grades.find(g => g.id === AI_GRADE);
    if (ia && cap && !have.has(AI_GRADE)) { ia.order = cap.order + 1; for (const g of state.grades) if (g !== ia && g !== cap && g.order > cap.order) g.order++; }
    const rsg = state.grades.find(g => g.id === "chef_equipe");
    if (rsg && rsg.name === "Chef d’équipe" && rsg.category === "colon") { rsg.name = "RSG (représentant syndical)"; rsg.abbr = "RSG"; }
    state.gradesV = 3;
  }
  return state.grades.slice().sort((a, b) => (a.order | 0) - (b.order | 0));
}
function cleanGrade(g, old) {
  const ins = g.insignia || {};
  return {
    id: old ? old.id : clean(g.id || String(g.name || "grade").normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/[^a-z0-9]+/g, "_").slice(0, 24) + "_" + Math.random().toString(36).slice(2, 5), 40),
    name: clean(g.name, 40) || "Grade", abbr: clean(g.abbr, 6).toUpperCase(),
    category: GRADE_CATEGORIES[g.category] ? g.category : "equipage", level: Math.max(0, Math.min(7, g.level | 0)),
    template: UNIFORM_TEMPLATES[g.template] ? g.template : "equipage",
    insignia: { kind: INSIGNIA_KINDS[ins.kind] ? ins.kind : "none", count: Math.max(0, Math.min(4, ins.count | 0)), color: /^#[0-9a-f]{6}$/i.test(ins.color || "") ? ins.color : "#c9d3d8" },
    order: old ? old.order : 999
  };
}
/* Ce que le mod doit dessiner sur chaque personne : { uuid: { t, k, n, c, g } } */
export function compileUniforms(state) {
  const grades = Object.fromEntries(gradesOf(state).map(g => [g.id, g])), out = {};
  for (const p of Object.values(state.people)) {
    if (p.demo || p.id === "admin" || p.id === "intrus") continue;
    const g = p.grade && grades[p.grade];
    const post = postOf(p.job);
    const t = p.outfit || (isAi(p) ? g.template : null) || (post ? post[6] : null) || (g ? g.template : null);
    if (!t || t === "civil") { if (isAi(p)) out[p.id] = { t: "civil", k: "none", n: 0, c: "#40dcff", g: g.abbr, nm: String(p.name || "").slice(0, 40), ai: true }; continue; }
    out[p.id] = { t, k: g ? g.insignia.kind : "none", n: g ? g.insignia.count : 0, c: g ? g.insignia.color : "#c9d3d8", g: g ? g.abbr : "", nm: String(p.name || "").slice(0, 40), ...(isAi(p) ? { ai: true } : {}) };
  }
  return out;
}



/* =========================== Inventaire automatique ===========================
   Le mod compte les coffres et réservoirs du vaisseau. Les objets (vivres, pièces) peuvent être mal comptés :
   une erreur apparaît de temps en temps et reste jusqu’au recompte d’un magasinier ou du chef de soute. Les réservoirs
   (eau, ergols, O₂, matière noire) sont jaugés : jamais d’erreur. */
export const INV_RES = {
  food: ["Vivres", "pts", true], parts: ["Pièces de rechange", "u.", true],
  water: ["Eau", "m³", false], fuel: ["Ergols (carburant)", "m³", false], o2: ["Oxygène en cuves", "kg", false], am: ["Matière noire", "g", false]
};
export const INV_REF = { food: 4000, parts: 300, water: 256, fuel: 64, o2: 600, am: 100 };
const INV_ERR_P = 30 / 5400;   // ≈ une erreur par ressource toutes les 1 h 30 de jeu
export function invState(state) { if (!state.inv) state.inv = { real: null, err: {}, ref: Object.assign({}, INV_REF), t: 0, log: [] }; if (!state.inv.ref) state.inv.ref = Object.assign({}, INV_REF); if (!state.inv.err) state.inv.err = {}; return state.inv; }
export function invCounted(state) {
  const I = invState(state), r = I.real; if (!r) return null;
  const out = {};
  for (const [k, [, , items]] of Object.entries(INV_RES)) {
    const real = +r[k] || 0, e = items ? I.err[k] : null;
    out[k] = e ? Math.max(0, Math.round(real * (1 + e.f) + e.d)) : real;
  }
  out.rations = r.rations | 0; out.containers = r.containers | 0;
  out.cap = { water: +r.waterCap || 0, fuel: +r.fuelCap || 0, am: +r.amCap || 0 };
  return out;
}
export function applyInventory(state, m, now = Date.now(), rnd = Math.random) {
  const I = invState(state);
  I.real = m; I.t = now;
  for (const [k, [, , items]] of Object.entries(INV_RES)) {
    if (!items || I.err[k] || !(+m[k] > 0)) continue;
    if (rnd() < INV_ERR_P) I.err[k] = { f: (rnd() < .5 ? -1 : 1) * (0.06 + rnd() * 0.2), d: Math.round((rnd() - .5) * 12), since: now };
  }
  const c = invCounted(state), pct = (k, cap) => Math.max(0, Math.min(100, Math.round((c[k] / Math.max(1e-9, cap || I.ref[k] || 1)) * 100)));
  state.stocks = Object.assign(state.stocks || {}, { food: pct("food"), meds: pct("meds"), parts: pct("parts"), water: pct("water", c.cap.water), fuel: pct("fuel", c.cap.fuel), o2: pct("o2"), am: pct("am", c.cap.am) });
}

/* =========================== Postes du Meridian ===========================
   Organigramme de la campagne (300 participants, 9 sessions, deux quarts). Effectif = total sur la session
   (la moitié par quart, sauf « jour » ou « nuit » seul). Les effectifs de l’armée et des colons sont indicatifs :
   le jeu de rôle décide des postes réels. [groupe, service, poste, effectif, quart, grades, uniforme, doit, peut] */
export const POSTS = [
  ["Équipage", "Commandement", "Capitaine", 1, "jour", "capitaine", "officier", "Décisions majeures, annonces ; d’astreinte la nuit", "Convoquer le Conseil"],
  ["Équipage", "Commandement", "Second", 1, "nuit", "second", "officier", "Arriver en avance, point avec le capitaine, commander la nuit", "Appeler le capitaine si nécessaire"],
  ["Équipage", "Passerelle", "Astrogateur", 2, "", "capcorvette lieutenant", "officier", "Caps et fenêtres de saut", "Proposer un détour"],
  ["Équipage", "Passerelle", "Pilote de passerelle", 2, "", "enseigne", "pilote", "Manœuvres, freinage", "Manœuvre d’urgence"],
  ["Équipage", "Passerelle", "Opérateur capteurs", 2, "", "qm", "equipage", "Surveiller scans et dangers", "Douter d’un capteur"],
  ["Équipage", "Communications et drones", "Officier comms (standard)", 4, "", "enseigne qm", "communications", "Standard, annonces, canaux, antennes relais", "Retarder ou couper un canal"],
  ["Équipage", "Communications et drones", "Technicien réseau", 2, "", "qm", "communications", "Site de contrôle, journaux, pannes", "Détecter un piratage"],
  ["Équipage", "Communications et drones", "Opérateur de drone", 4, "", "matelot", "communications", "Piloter 2 drones chacun", "Reconfigurer un drone"],
  ["Équipage", "Ingénierie et techniciens", "Ingénieur énergie", 2, "", "enseigne", "ingenieur", "Combustible et plombs", "Ouvrir les trappes au bon moment"],
  ["Équipage", "Ingénierie et techniciens", "Ingénieur propulsion", 2, "", "enseigne", "ingenieur", "Calibrer le saut, carburant", "Tenter un saut instable"],
  ["Équipage", "Ingénierie et techniciens", "Chef mécanicien", 2, "", "capcorvette lieutenant", "ingenieur", "Liste d’avaries, binômes", "Proposer de sacrifier une section"],
  ["Équipage", "Ingénierie et techniciens", "Électricien", 2, "", "matelot", "technicien", "Disjoncteurs, câblage", "Monter une dérivation"],
  ["Équipage", "Ingénierie et techniciens", "Technicien coque et EVA", 4, "", "matelot", "technicien", "Colmater, souder, sorties EVA", "Renforcer un anneau"],
  ["Équipage", "Ingénierie et techniciens", "Technicien support vie", 4, "", "matelot", "technicien", "Oxygène, eau, gravité, recyclage", "Purger, quarantaine"],
  ["Équipage", "Ingénierie et techniciens", "Fabricant d’atelier", 4, "", "matelot", "technicien", "Fabriquer pièces et kits", "Prototyper une amélioration"],
  ["Équipage", "Sécurité intérieure", "Chef de sécurité", 2, "", "capcorvette lieutenant", "securite", "Accès, registre, cellules", "Arrêter, confiner"],
  ["Équipage", "Sécurité intérieure", "Agent de sécurité", 10, "", "matelot qm", "securite", "Patrouiller, alarmes, enquêtes", "Fouiller, arrêter"],
  ["Équipage", "Administration et justice", "Responsable RH et accès", 1, "jour", "lieutenant", "administration", "Badges, quarts, remplacements", "Révoquer un accès"],
  ["Équipage", "Administration et justice", "Officier juridique", 1, "jour", "enseigne", "administration", "Cadrer plaintes et procès", "Présider le tribunal"],
  ["Équipage", "Administration et justice", "Archiviste, journal de bord", 2, "", "qm", "administration", "Journal à chaque relève, preuves", "Reconstituer les faits"],
  ["Équipage", "Administration et justice", "Intendant stocks et rations", 2, "", "qm", "logistique", "Suivre stocks, distribuer rations", "Rationner, auditer"],
  ["Équipage", "Navettes", "Pilote de navette", 4, "", "qm", "pilote", "Piloter la mission de bout en bout", "Refuser une mission risquée"],
  ["Équipage", "Navettes", "Copilote de navette", 4, "", "matelot", "pilote", "Checklists, navigation, amarrage", "Former un candidat"],
  ["Équipage", "Soute", "Chef de soute", 2, "", "lieutenant", "logistique", "Inventaire, sorties de stock, recomptes", "Ordonner une saisie"],
  ["Équipage", "Soute", "Magasinier", 2, "", "qm", "logistique", "Kits de réparation, dotations, recomptes", "Relever un écart de stock"],
  ["Équipage", "Science et exploration", "Chef scientifique", 1, "jour", "lieutenant", "scientifique", "Cibles de scan, fiches planètes", "Défendre une planète"],
  ["Équipage", "Science et exploration", "Scientifique de labo", 2, "", "matelot", "scientifique", "Analyser les échantillons", "Découvrir un danger caché"],
  ["Équipage", "Science et exploration", "Chercheur (anneau Gamma)", 2, "", "qm", "chercheur", "Observatoire du rotor, archives", "Révéler du lore"],
  ["Équipage", "Science et exploration", "Explorateur", 2, "", "enseigne", "explorateur", "Mener les sorties de reconnaissance", "Baliser un site"],
  ["Équipage", "Personnel de bord", "Médecin de bord", 2, "", "enseigne qm", "medecin_bord", "Aptitudes au service et aux EVA, écoute de l’équipage", "Déclarer un membre inapte"],
  ["Équipage", "Personnel de bord", "Accueil et assistance des voyageurs", 4, "", "matelot", "accueil", "Accueillir, guider, guichet des requêtes", "Médiation, accompagner une évacuation"],
  ["Armée", "État-major", "Commandant de l’armée", 1, "", "commandant_armee", "armee_officier", "Commander, siéger au Conseil", "Proposer l’état d’alerte"],
  ["Armée", "État-major", "Officier de quart", 2, "", "capitaine_armee", "armee_officier", "Répartir les gardes, rapport de relève", "Donner le 2e code d’armurerie"],
  ["Armée", "Défense du vaisseau", "Garde de l’armurerie et des points sensibles", 12, "", "souslt sergent caporal soldat", "armee", "Armurerie à 2 codes, réacteur, hangar", "Refuser une sortie d’armes"],
  ["Armée", "Défense du vaisseau", "Armurier, logistique militaire", 6, "", "adjudant soldat", "armee", "Entretenir armes, munitions, inventaire", "Signaler un manque"],
  ["Armée", "Opérations extérieures", "Éclaireur de surface", 10, "", "sergent caporal soldat", "armee", "Sécuriser les sites, escorter les missions", "Poser des balises"],
  ["Armée", "Opérations extérieures", "Section d’intervention (Callisto)", 10, "", "souslt sergent soldat", "armee", "Embarquer, évacuer, escorter", "Renforcer une section en crise"],
  ["Armée", "Opérations extérieures", "Démineur, pyrotechnicien", 4, "", "sergent soldat", "armee", "Charges de largage, engins piégés", "Désamorcer un engin"],
  ["Travailleurs", "Santé", "Médecin", 4, "", "chef_travailleur travailleur", "medecin", "Dossiers, aptitudes, conseil au commandement", "Déclarer un membre inapte"],
  ["Travailleurs", "Santé", "Infirmier", 4, "", "travailleur", "infirmier", "Accueil de l’infirmerie, triage en incident", "Accompagner une évacuation"],
  ["Travailleurs", "Secours", "Pompier-secouriste", 10, "", "chef_travailleur travailleur", "pompier", "Incendie, brèche, évacuation", "Assister les techniciens"],
  ["Travailleurs", "Agriculture et cuisine", "Agronome", 2, "jour", "chef_travailleur travailleur", "agronome", "Sols, eau, récoltes", "Tester des cultures"],
  ["Travailleurs", "Agriculture et cuisine", "Fermier hydroponique", 6, "jour", "travailleur", "agronome", "Semer, récolter, livrer", "Variétés d’essai"],
  ["Travailleurs", "Agriculture et cuisine", "Cuisinier", 4, "jour", "chef_travailleur travailleur", "cuisinier", "Repas de la cantine, station de cuisine", "Menus spéciaux"],
  ["Travailleurs", "Extraction", "Mineur", 12, "", "chef_travailleur travailleur", "mineur", "Missions de collecte, minerai, glace", "Risquer un filon riche"],
  ["Travailleurs", "Extraction", "Raffineur", 6, "", "chef_travailleur travailleur", "raffineur", "Métal, eau, carburant", "Choisir quoi raffiner d’abord"],
  ["Travailleurs", "Habitat et construction", "Constructeur d’avant-poste", 6, "", "chef_travailleur travailleur", "constructeur", "Modules d’habitat, colonie", "Lancer un chantier"],
  ["Travailleurs", "Habitat et construction", "Agent d’entretien de l’habitat", 6, "", "chef_travailleur travailleur", "entretien", "Réparer cabines et lieux communs", "Signaler un sabotage"],
  ["Colons", "Représentation et justice", "RSG", 8, "", "chef_equipe", "colon", "Porter les revendications", "Pétition, grève, Conseil"],
  ["Colons", "Représentation et justice", "Défenseur civil", 4, "", "colon", "colon", "Défendre un colon au tribunal", "Constituer un dossier"],
  ["Colons", "Éducation et information", "Enseignant", 8, "", "colon", "colon", "Formations et certificats", "Cours public"],
  ["Colons", "Éducation et information", "Journaliste de bord", 6, "", "colon", "colon", "Un bulletin par session", "Révéler un scandale"],
  ["Colons", "Vie sociale et économie", "Barman", 4, "", "colon", "colon", "Tenir le bar du pont 3", "Accueillir des négociations"],
  ["Colons", "Vie sociale et économie", "Artiste, animateur", 6, "", "colon", "colon", "Spectacle ou tournoi", "Réunion de faction"],
  ["Colons", "Vie sociale et économie", "Prêtre, guide spirituel", 2, "", "colon", "colon", "Cérémonies, soutien moral", "Discours de crise"],
  ["Colons", "Vie sociale et économie", "Commerçant, troqueur", 10, "", "colon", "colon", "Tenir un stand, échanger", "Marché noir"],
  ["Colons", "Aménagement et avenir", "Bricoleur", 8, "", "colon", "colon", "Aménager cabines et lieux communs", "Lieu de réunion caché"],
  ["Colons", "Aménagement et avenir", "Urbaniste de la colonie", 6, "", "colon", "colon", "Plan de la future colonie pour le vote", "Défendre un site de pose"],
  ["Colons", "Relève", "Candidat à l’équipage", 16, "", "colon", "colon", "Poste de réserve, remplace les absents", "Passer l’examen de matelot"],
  ["Colons", "Relève", "Colon polyvalent", 36, "", "colon", "colon", "Contrats du RH, entraide", "Vie de faction, votes"],
];
const normJob = (t) => String(t || "").normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase().replace(/[^a-z]+/g, " ").trim();
export function postOf(job) { const j = normJob(job); if (!j) return null; return POSTS.find(p => normJob(p[2]) === j) || POSTS.find(p => j.startsWith(normJob(p[2]).split(" ").slice(0, 2).join(" "))) || null; }
/* Recompte des stocks de soute : magasinier, chef de soute (ou intendant), et l’admin. */
export function canRecount(p) { return !!p && (p.admin || /magasinier|chef de soute|intendant/.test(normJob(p.job)) || (p.tags || []).includes("soute")); }

/* Déroulé d’une session (heure de Paris). Chaque phase règle l’ambiance lumineuse du vaisseau. */
export const PHASES = { briefing: ["Briefing", "#ffd9a0"], jour: ["Quart de jour", "#f2f6ff"], releve: ["Relève", "#ffc27a"], nuit: ["Quart de nuit", "#4a6cff"], rapport: ["Rapport", "#ffb070"], hors: ["Hors session", "#9fb3c8"] };
export function scheduleDefault() { return { tz: "Europe/Paris", slots: [["briefing", "21:00"], ["jour", "21:10"], ["releve", "22:05"], ["nuit", "22:15"], ["rapport", "23:20"], ["hors", "23:30"]], force: null, cycle: 30 }; }
export function scheduleOf(state) { if (!state.schedule) state.schedule = scheduleDefault(); return state.schedule; }
function minutesIn(tz, now) {
  try { const f = new Intl.DateTimeFormat("fr-FR", { timeZone: tz, hour: "2-digit", minute: "2-digit", second: "2-digit", hourCycle: "h23" }).formatToParts(new Date(now)); const g = (t) => +(f.find(x => x.type === t) || { value: 0 }).value; return g("hour") * 60 + g("minute") + g("second") / 60; }
  catch { const d = new Date(now); return d.getUTCHours() * 60 + d.getUTCMinutes() + 60; }
}
const hm = (t) => { const [h, m] = String(t).split(":").map(Number); return (h | 0) * 60 + (m | 0); };
/* Phase courante, minutes restantes, et pour chaque quart les bornes. */
export function phaseNow(state, now = Date.now()) {
  const sc = scheduleOf(state), m = minutesIn(sc.tz, now), slots = sc.slots.map(([k, t]) => [k, hm(t)]);
  let cur = ["hors", 0, slots[0][1]];
  for (let i = 0; i < slots.length; i++) { const end = i + 1 < slots.length ? slots[i + 1][1] : slots[0][1] + 1440; if (m >= slots[i][1] && m < end) cur = [slots[i][0], slots[i][1], end]; }
  if (cur[0] === "hors" && m < slots[0][1]) cur = ["hors", slots[slots.length - 1][1] - 1440, slots[0][1]];
  const key = sc.force && PHASES[sc.force] ? sc.force : cur[0];
  const shift = (k) => { const s = slots.find(x => x[0] === k); const i = slots.indexOf(s); return s ? [s[1], i + 1 < slots.length ? slots[i + 1][1] : s[1]] : null; };
  return { key, name: PHASES[key][0], color: PHASES[key][1], forced: !!sc.force, left: Math.max(0, Math.round(cur[2] - m)), minute: m, day: shift("jour"), night: shift("nuit"), cycle: sc.cycle | 0 || 30 };
}


/* =========================== Puce : canaux, mobilisation, standard ===========================
   Le mod reçoit ces données avec la liste d’accès et les affiche dans l’interface de puce (touche dédiée). */
export const MOB_GROUPS = { "Équipage": "Équipage", "Militaires": "Armée", "Travailleurs": "Travailleurs", "Colons": "Colons volontaires" };
export const SERVICES = { passerelle: "Passerelle", securite: "Sécurité", medical: "Infirmerie", ingenierie: "Ingénierie", soute: "Soute", secours: "Pompiers-secouristes", accueil: "Accueil des voyageurs" };
export function bordState(state) {
  if (!state.bord) state.bord = { general: [], crew: [], mob: [], seq: 1, volunteers: [] };
  return state.bord;
}
const isCrew = (p) => !!p && (p.admin || p.group === "Équipage");
/* Message « chip » du mod : réponse à une mobilisation, volontariat, journal d’appel. */
export function applyChipMsg(state, m, now = Date.now()) {
  const B = bordState(state), p = state.people[m.uuid];
  if (m.op === "ack") { const x = B.mob.find(y => y.id === m.id && y.active); if (x && p && !x.acks.includes(p.id)) x.acks.push(p.id); }
  if (m.op === "volunteer" && p) { B.volunteers = (B.volunteers || []).filter(x => x !== p.id); if (m.on) B.volunteers.push(p.id); }
  if (m.op === "call" && p) log(state, "STANDARD", String(m.text || "").slice(0, 160), "info", now);
}
export function compileChip(state, now = Date.now()) {
  const B = bordState(state), sc = scheduleOf(state), people = {};
  for (const p of Object.values(state.people)) {
    if (p.demo || p.id === "admin" || p.id === "intrus") continue;
    const post = postOf(p.job);
    people[p.id] = { n: String(p.name || "").slice(0, 40), job: p.job || "", team: p.team || "aucune", grp: p.group || "", crew: isCrew(p),
      only: post && post[4] ? post[4] : "", op: can(state, p, "switchboard"), level: levelOf(p), vote: can(state, p, "vote.create"), vol: (B.volunteers || []).includes(p.id) };
  }
  const deckName = (id) => ((state.decks || []).find(d => d.id === id) || {}).name || "";
  const rooms = Object.values(state.rooms).filter(r => (r.named || r.name !== r.id) && !(r.section && state.sections[r.section] && secGone(state.sections[r.section])))
    .map(r => ({ id: r.id, n: r.name, d: deckName(r.deck) })).slice(0, 400);
  const alarms = { ship: state.ship.alert || null, rooms: Object.fromEntries(Object.values(state.rooms).filter(r => r.alarm).map(r => [r.id, "4"])) };
  /* Modèle 3D (le même que la vue 3D de la console) : ponts et pièces extrudées, pour le GPS de la puce. */
  const model = { decks: (state.decks || []).filter(d => d.y0 != null && d.kind !== "ring").map(d => [d.id, d.y0, d.y1]),
    rooms: Object.values(state.rooms).filter(r => r.rects && r.rects.length && !(r.section && state.sections[r.section] && secGone(state.sections[r.section])))
      .map(r => [r.id, r.deck, r.kind === "corridor" ? 1 : 0, r.rects.slice(0, 12)]) };
  return { sched: { tz: sc.tz, slots: sc.slots, force: sc.force, cycle: sc.cycle }, general: B.general.slice(-15), crew: B.crew.slice(-15), model,
    mob: B.mob.filter(m => m.active).map(m => ({ id: m.id, t: m.t, text: m.text, by: m.by, groups: m.groups, room: m.room || null, acks: m.acks || [] })),
    voteLevel: state.perms["vote.create"] ?? ACTIONS["vote.create"][1], people, rooms, alarms, services: SERVICES };
}

/* =========================== Sécurité informatique ===========================
   Intrusion par boîtier : durée et risque d'être repéré selon le pare-feu réglé par l'admin. */
export const FIREWALL = { "1": ["Faible", 120, 0.25], "2": ["Standard", 240, 0.5], "3": ["Renforcé", 420, 0.85] };
export function securityOf(state) {
  const s = state.security || (state.security = {});
  if (!s.firewall) s.firewall = "2";
  if (!s.hackLevel) s.hackLevel = 4;
  if (!Array.isArray(s.intrusions)) s.intrusions = [];
  return s;
}
export function intrusionStart(state, b, now = Date.now()) {
  const sec = securityOf(state), fw = FIREWALL[sec.firewall] || FIREWALL["2"];
  const seconds = fw[1], spotted = Math.random() < fw[2];
  const rec = { id: "INT-" + Math.random().toString(16).slice(2, 6).toUpperCase(), uuid: String(b.uuid || ""), name: clean(b.name, 40), room: b.room && state.rooms[b.room] ? b.room : null,
    pos: [b.x | 0, b.y | 0, b.z | 0], start: now, end: now + seconds * 1000, status: "running", detectAt: spotted ? now + Math.round((0.25 + Math.random() * 0.7) * seconds * 1000) : null, detected: false };
  sec.intrusions.unshift(rec);
  sec.intrusions = sec.intrusions.slice(0, 40);
  return { id: rec.id, seconds };
}
/* À chaque télémétrie : l'ordinateur repère-t-il une intrusion en cours ? */
export function intrusionCheck(state, now = Date.now()) {
  const sec = state.security; if (!sec || !sec.intrusions) return false;
  let hit = false;
  for (const r of sec.intrusions) if (r.status === "running" && !r.detected && r.detectAt && now >= r.detectAt) {
    r.detected = true; r.detectedAt = now; hit = true;
    const room = r.room && state.rooms[r.room];
    log(state, "A.T.L.A.S.", `Intrusion détectée sur un ordinateur de bord${room ? " (" + room.name + ")" : ""}. Origine inconnue.`, "crit", now);
  }
  return hit;
}
export function intrusionEnd(state, id, op, now = Date.now()) {
  const sec = securityOf(state), r = sec.intrusions.find(x => x.id === id);
  if (!r || r.status !== "running") return null;
  r.status = op === "done" ? "done" : "aborted"; r.ended = now;
  if (r.detected) log(state, "A.T.L.A.S.", op === "done" ? "L’intrusion repérée a abouti : des données ont été copiées." : "L’intrusion repérée s’est interrompue.", "crit", now);
  return r;
}
/* Fragment de données : ce que le boîtier a pu copier (registre, journal récent, accès). */
export function hackDump(state, now = Date.now()) {
  const ref = Math.random().toString(16).slice(2, 6).toUpperCase(), pages = [];
  const page = (t) => { pages.push(t.length > 1000 ? t.slice(0, 997) + "…" : t); };
  page(`DONNÉES MERIDIAN\nExtrait ${ref}\n${new Date(now).toISOString().slice(0, 16).replace("T", " ")}\n\nRegistre de l’équipage\nJournal de bord\nRègles d’accès\n\nSource : ordinateur de bord, accès non autorisé.`);
  const people = Object.values(state.people).filter(p => !p.demo && p.id !== "admin").sort((a, b) => (b.level | 0) - (a.level | 0));
  for (let i = 0; i < people.length; i += 6) page("REGISTRE\n\n" + people.slice(i, i + 6).map(p => `${p.name}\nniv. ${p.level | 0} · ${p.rank || p.role || "—"}${p.job ? " · " + p.job : ""}`).join("\n\n"));
  const logs = state.log.slice(0, 24);
  for (let i = 0; i < logs.length; i += 6) page("JOURNAL\n\n" + logs.slice(i, i + 6).map(l => `${new Date(l.t).toISOString().slice(11, 16)} ${l.who} : ${l.text}`).join("\n"));
  const doors = Object.values(state.doors).filter(d => { const r = effectiveRule(state, d); return r && r.any && r.any.length; }).slice(0, 30);
  for (let i = 0; i < doors.length; i += 8) page("ACCÈS RESTREINTS\n\n" + doors.slice(i, i + 8).map(d => { const r = effectiveRule(state, d); return `${d.name} : ${ruleText(state, r)}`; }).join("\n"));
  return { ref, title: "Données Meridian " + ref, pages: pages.slice(0, 60) };
}

/* ------------------------- Données du mod --------------------------- */
/* structure : { decks:[{id,name,kind,order,y0,y1}], rooms:[{id,name,deck,kind,rects:[[x1,z1,x2,z2]],volume}],
   doors:[{id,name,deck,x,z,rooms:[a,b],size,airtight}], 
   sections:[{id,name,ejectable,rooms:[]}], terminals:[{id,name,room}] } */
export function mergeStructure(state, s, now = Date.now()) {
  if (state.ship.demo) {
    const keepPerms = state.perms, admins = Object.values(state.people).filter(p => p.admin && !p.demo);
    const fresh = emptyShip(state.ship.name);
    Object.assign(state, fresh);
    state.perms = keepPerms;
    for (const a of admins) state.people[a.id] = a;
    log(state, "A.T.L.A.S.", "Première structure reçue du mod : la démo est remplacée.", "sys", now);
  }
  const keep = (old, neu, fields) => { if (old) for (const f of fields) if (old[f] !== undefined) neu[f] = old[f]; return neu; };
  const decks = [];
  for (const d of s.decks || []) {
    const old = state.decks.find(x => x.id === d.id);
    const n = { id: d.id, name: d.name || ("Pont " + d.id), kind: d.kind || "hull", order: d.order ?? decks.length, y0: d.y0, y1: d.y1 };
    if (d.ring) n.ring = d.ring;                       // anneau : axe, centre, rayons, sections (vue de face)
    if (old && old.named) { n.name = old.name; n.named = true; }
    decks.push(n);
  }
  state.decks = decks.sort((a, b) => a.order - b.order);

  const rooms = {};
  for (const r of s.rooms || []) {
    const old = state.rooms[r.id];
    const n = { id: r.id, name: r.name || r.id, deck: r.deck, kind: r.kind || "room", rects: r.rects || [], volume: r.volume || 0,
      env: old ? old.env : envDefault(), flags: old ? old.flags : {}, alarm: old ? old.alarm : false, mode: old ? old.mode : null, section: r.section || null };
    if (old && old.named) { n.name = old.name; n.named = true; }
    if (old && old.sectionSet) { n.section = old.section; n.sectionSet = true; }
    rooms[r.id] = n;
  }
  state.rooms = rooms;

  const doors = {};
  for (const d of s.doors || []) {
    const old = state.doors[d.id];
    const n = { id: String(d.id), name: d.name || ("Porte " + d.id), deck: d.deck, x: d.x, z: d.z, rooms: d.rooms || [], size: d.size || "",
      airtight: d.airtight !== false, state: old ? old.state : { open: false, locked: false, lockdown: false },
      rule: null, group: null, managers: [], grants: [], reader: d.reader || null };
    keep(old, n, ["rule", "group", "managers", "grants", "broken"]);
    if (old && old.named) { n.name = old.name; n.named = true; }
    doors[n.id] = n;
  }
  state.doors = doors;

  for (const sec of s.sections || []) {
    const old = state.sections[sec.id];
    state.sections[sec.id] = { id: sec.id, name: (old && old.named) ? old.name : (sec.name || sec.id), named: !!(old && old.named),
      ejectable: !!sec.ejectable, eject: !!sec.eject, state: sec.state || (old ? old.state : "attached"), fromMod: true, removeAt: sec.removeAt || null };
    if (sec.eject) for (const p of state.procs || []) if (p.target === sec.id && p.status === "running") {
      if (sec.state === "drifting" || sec.state === "ejected") p.status = "done";
      else if (sec.state === "attached" && now - (p.startedAt || 0) > 20000) { p.status = "cancelled"; p.endsAt = null; }
    }
    if (sec.ring) { state.sections[sec.id].ring = sec.ring; state.sections[sec.id].index = sec.index | 0; }
    for (const rid of sec.rooms || []) if (state.rooms[rid] && !state.rooms[rid].sectionSet) state.rooms[rid].section = sec.id;
  }
  for (const t of s.terminals || []) {
    const old = state.terminals[t.id];
    state.terminals[t.id] = { id: t.id, name: (old && old.named) ? old.name : (t.name || t.id), named: !!(old && old.named), room: t.room || null,
      pages: old ? old.pages : Object.keys(PAGES).filter(k => !ADMIN_PAGES.includes(k)), bridge: !!(old && old.bridge) };
  }
  state.ship.lastStructure = now;
  log(state, "A.T.L.A.S.", `Structure synchronisée : ${state.decks.length} ponts, ${Object.keys(rooms).length} pièces, ${Object.keys(doors).length} portes.`, "sys", now);
}

/* Un joueur a saisi son nom à la connexion. */
/* name : nom à bord choisi par le joueur. mcName : pseudo Minecraft, utilisé tant qu'aucun nom n'est choisi. */
/* Métier attribué par l'organisation (fichier attributions.json du serveur ou /rebirth metiers attribuer) :
   métier, niveau, étiquettes du métier, équipe de quart. La console ne le change pas. */
export function applyJobSet(state, m, now = Date.now()) {
  const p = state.people[m.uuid];
  if (!p) return { ok: false, error: "Personne inconnue de l'ordinateur de bord." };
  const job = clean(m.job || "", 40), before = p.job || "";
  p.job = job;
  if (!p.admin) p.level = Math.max(0, Math.min(6, (m.level | 0) || (job ? 1 : 1)));
  const tags = new Set(p.tags || []);
  for (const t of (Array.isArray(m.untag) ? m.untag : [])) tags.delete(String(t).slice(0, 30));
  for (const t of (Array.isArray(m.tags) ? m.tags : [])) tags.add(String(t).slice(0, 30));
  p.tags = [...tags].slice(0, 30);
  if (m.team === "jour" || m.team === "nuit") p.team = m.team;
  else if (!job) p.team = "aucune";
  if (!job && (p.role === before || !p.role)) p.role = "Non assigné";
  else if (job && (!p.role || p.role === "Non assigné" || p.role === before)) p.role = job;
  log(state, clean(m.by || "SYSTÈME", 40), job ? (before && before !== job ? `${p.name} change de poste : ${before} → ${job}.` : `${p.name} : ${job}.`) : `${p.name} n’a plus de poste (${before || "aucun"}).`, "crew", now);
  return { ok: true };
}

export function registerPlayer(state, { uuid, name, mcName }, now = Date.now()) {
  if (!uuid) return null;
  let p = state.people[uuid];
  if (!p) {
    p = state.people[uuid] = { id: uuid, name: name || mcName || "Inconnu", mcName: mcName || "", level: 0, rank: "", job: "", role: "Non assigné", group: "", team: "aucune", tags: [], online: true, room: null, vitals: null, joined: now };
    log(state, "A.T.L.A.S.", `Nouvel arrivant : ${p.name}. Affectation en attente.`, "crew", now);
  } else if (mcName && p.mcName !== mcName) p.mcName = mcName;
  if (p && name && p.name !== name) {
    log(state, "A.T.L.A.S.", `${p.name} s’identifie désormais comme ${name}.`, "crew", now);
    p.name = name;
  }
  return p;
}

/* Réinitialisation d'un joueur (poste admin ou menu admin en jeu) : retour à « nouvel arrivant ». */
export function resetPerson(state, uuid, now = Date.now()) {
  const p = state.people[uuid]; if (!p) return null;
  Object.assign(p, { name: p.mcName || "Inconnu", level: 0, rank: "", job: "", role: "Non assigné", group: "", team: "aucune", tags: [], notifyAi: false });
  delete p.chip; delete p.carriedBy;
  if (state.chats) delete state.chats[uuid];
  if (state.chatUnread) delete state.chatUnread[uuid];
  log(state, "A.T.L.A.S.", `Dossier de ${p.name} remis à zéro.`, "crew", now);
  return p;
}

/* Le courant du vaisseau : normal (un réacteur tourne), secours (aucun réacteur), plombs (les plombs ont sauté). */
export const POWER_MODES = {
  normal: ["Courant normal", "okc", "Un réacteur tourne : tout le vaisseau est alimenté."],
  secours: ["Courant de secours", "amb", "Aucun réacteur ne tourne : portes, ordinateurs, postes et bouches d’aération seulement."],
  plombs: ["Plombs sautés", "red", "Courant de secours, et les portes restent ouvertes. À réarmer sur place, au réacteur à fusion : clic droit maintenu."]
};
/* telemetry : { rooms:{id:{p,o2,co2,t,g,power,fire,breach}}, doors:{id:{open}}, players:[{uuid,name,room,vitals}], stocks:{} , full:true } */
export function applyTelemetry(state, m, now = Date.now()) {
  const cmds = [], fired = [];
  for (const [id, e] of Object.entries(m.rooms || {})) {
    const r = state.rooms[id]; if (!r) continue;
    const { fire, breach, ...env } = e;
    Object.assign(r.env, env);
    if (fire && !r.flags.fire) fired.push(r);
    if (fire !== undefined) r.flags.fire = !!fire;
    if (breach !== undefined) r.flags.breach = !!breach;
    if (r.mode === "pressurize" && r.env.p >= 100) r.mode = null;
    if (r.mode === "vent" && r.env.p <= 0.5) r.mode = null;
  }
  for (const [id, d] of Object.entries(m.doors || {})) if (state.doors[id]) Object.assign(state.doors[id].state, { open: !!d.open });
  if (m.players) {
    const seen = new Set();
    for (const pl of m.players) {
      const p = registerPlayer(state, pl, now); if (!p) continue;
      seen.add(p.id);
      const wasAlive = !p.vitals || p.vitals.alive !== false;
      p.online = pl.online !== false; p.room = pl.room || null; p.vitals = Object.assign(p.vitals || {}, pl.vitals || {});
      if (wasAlive && p.vitals.alive === false) log(state, "A.T.L.A.S.", `Signal vital perdu : ${p.name}${p.room && state.rooms[p.room] ? " (" + state.rooms[p.room].name + ")" : ""}.`, "crit", now);
      if (!wasAlive && p.vitals.alive !== false) { p.vitals.reported = false; log(state, "A.T.L.A.S.", `${p.name} est de nouveau en vie.`, "crew", now); }
    }
    if (m.full) for (const p of Object.values(state.people)) if (!seen.has(p.id) && !p.demo) p.online = false;
    // Puces : qui porte la puce de qui (visible du poste admin seulement)
    for (const pl of m.players) if (pl.chip !== undefined && state.people[pl.uuid]) state.people[pl.uuid].chip = pl.chip || null;
    for (const p of Object.values(state.people)) delete p.carriedBy;
    for (const p of Object.values(state.people))
      if (p.online && p.chip && p.chip !== p.id && state.people[p.chip]) state.people[p.chip].carriedBy = p.id;
  }
  if (m.stocks) Object.assign(state.stocks, m.stocks);
  if (m.inv) applyInventory(state, m.inv, now);
  if (Array.isArray(m.cams)) state.cameras = Object.fromEntries(m.cams.slice(0, 200).map(c => [String(c.id), { id: String(c.id), name: String(c.name || c.id).slice(0, 40), room: c.room || null, x: c.x, y: c.y, z: c.z, yaw: c.yaw, pitch: c.pitch, fov: c.fov }]));
  netState(state);
  if (Array.isArray(m.damage)) state.damage = m.damage.slice(0, 300);   // les événements arrivent déjà par le journal du mod
  if (m.power) {
    const prevMode = state.power.telem && state.power.telem.mode;
    state.power.telem = m.power;
    for (const e of m.power.events || []) { state.power.events.unshift({ t: now, text: e }); log(state, "RÉSEAU", e, "power", now); }
    if (state.power.events.length > 60) state.power.events.length = 60;
    if (prevMode && prevMode !== m.power.mode) log(state, "RÉSEAU", POWER_MODES[m.power.mode] ? POWER_MODES[m.power.mode][0] + "." : "Courant : " + clean(m.power.mode, 30) + ".", m.power.mode === "normal" ? "power" : "crit", now);
  }
  if (Array.isArray(m.bases)) state.bases = Object.fromEntries(m.bases.slice(0, 60).map(b => [String(b.id), { ...b, id: String(b.id), nom: clean(b.nom || b.monde || b.id, 40), gens: (b.gens || []).map(String) }]));
  if (m.air && typeof m.air === "object") state.airVents = m.air;
  if (m.life && typeof m.life === "object") state.life = m.life;
  if (typeof m.scorch === "number") state.scorch = m.scorch;
  if (m.comms && typeof m.comms === "object") state.comms = m.comms;
  if (m.airlocks) state.airlocks.list = m.airlocks;
  /* Incendie détecté : l'alarme de toute la section (ou de la pièce seule) se déclenche, l'alerte apparaît à la passerelle. */
  for (const r of fired) {
    const sec = r.section && state.sections[r.section];
    const zone = sec ? Object.values(state.rooms).filter(x => x.section === sec.id) : [r];
    for (const x of zone) if (!x.alarm) { x.alarm = true; x.alarmBy = "fire"; cmds.push({ type: "alarm.set", room: x.id, on: true, level: "4" }); }
    state.acks = state.acks.filter(k => k !== "fire:" + r.id);
    log(state, "A.T.L.A.S.", `Incendie détecté : ${r.name}. Alarme ${sec ? "de la section " + sec.name : "de la pièce"} déclenchée ; extinction à lancer.`, "crit", now);
  }
  if (fired.length) cmds.push(paStateCmd(state));
  intrusionCheck(state, now);
  return cmds;
}

/* Réserves du vaisseau réglables par l'orga : [libellé, champ de telemetry.life]. */
export const SHIP_STORES = { combustible: ["Combustible du réacteur", "fuel"], eau: ["Eau", "water"], oxygene: ["Oxygène", "o2"], azote: ["Azote", "n2"], reacteur: ["État du réacteur", "wear"] };

/* ------------------------------ Actions ----------------------------- */
const ERR = (error) => ({ ok: false, error, cmds: [] });

export function apply(state, actor, a, ctx = {}) {
  const now = ctx.now || Date.now(), term = ctx.term || null;
  if (!actor) return ERR("Session inconnue.");
  if (atlasOff(state, now) && (isAi(actor) || !actor.admin)) return ERR(`Ordinateur de bord éteint : redémarrage dans ${Math.max(1, Math.ceil((state.atlas.until - now) / 1000))} s.`);
  if (isAi(actor) && !actor.admin) actor = Object.assign({}, actor, { admin: true });
  if (!a || !a.type) return ERR("Action vide.");
  if (state.computer.refuse && !actor.admin) return ERR(state.computer.message || "A.T.L.A.S. : commande refusée.");
  const who = actor.name, cmds = [];
  const need = (perm) => { if (!can(state, actor, perm, term)) throw new Error("Niveau ou terminal insuffisant : " + ACTIONS[perm][0].toLowerCase() + "."); };
  const room = (id) => { const r = state.rooms[id]; if (!r) throw new Error("Pièce inconnue."); if (roomStatus(state, r) === "gone") throw new Error("Pièce éjectée."); return r; };
  const door = (id) => { const d = state.doors[id]; if (!d) throw new Error("Porte inconnue."); return d; };
  /* Une porte équipée d'un lecteur de carte délié échappe à la commande à distance. */
  const remote = (d) => { if (d.reader === "unlinked") throw new Error(`${d.name} : lecteur de carte délié, commande à distance impossible.`); return d; };
  const baseOf = (id) => { const b = (state.bases || {})[id]; if (!b) throw new Error("Base inconnue."); return b; };
  const person = (id) => { const p = state.people[id]; if (!p) throw new Error("Personne inconnue."); return p; };
  /* Un seul réglage d'air par pièce : le cycle affiché et le mode des bouches vont ensemble. */
  const airMode = (r, mode, force) => { r.mode = mode === "fill" ? "pressurize" : mode === "drain" ? "vent" : null; r.modeForce = !!force; if (state.airVents && state.airVents[r.id]) state.airVents[r.id].mode = mode; };
  const L = (t, k) => log(state, who, t, k, now);
  /* Code d'officier saisi à un terminal de la passerelle : 5 erreurs bloquent le terminal une minute. */
  const ejectCode = (code) => {
    if (!actor.admin && !isBridgeTerm(state, term)) throw new Error("Les codes d’éjection se saisissent depuis un terminal de la passerelle.");
    return officerCode(code, OFFICER_LEVEL, "d’éjection");
  };
  const officerCode = (code, min, quoi) => {
    ensureOfficerCodes(state);
    if (!state.codeFails) state.codeFails = {};
    const key = term || actor.id, f = state.codeFails[key] || { n: 0, until: 0 };
    if (f.until > now) throw new Error(`Terminal verrouillé après trop de codes erronés : réessayez dans ${Math.ceil((f.until - now) / 1000)} s.`);
    const o = officerByCode(state, code, min);
    if (!o) {
      f.n++; if (f.n >= 5) { f.n = 0; f.until = now + 60000; }
      state.codeFails[key] = f;
      log(state, "A.T.L.A.S.", `Code ${quoi} erroné saisi par ${who}${term && state.terminals[term] ? " au terminal " + state.terminals[term].name : ""}.`, "crit", now);
      throw new Error(`Code invalide : il faut celui d’un officier de niveau ${min} ou plus.`);
    }
    delete state.codeFails[key];
    return o;
  };
  try {
    switch (a.type) {
      /* Portes */
      case "door.open": {
        const d = remote(door(a.door)); need("door.remote");
        if (d.state.lockdown && !can(state, actor, "door.lockdown", term)) throw new Error("Porte scellée.");
        d.state.open = !!a.open; cmds.push({ type: "door.set", door: d.id, open: d.state.open });
        L(`${d.state.open ? "ouvre" : "ferme"} ${d.name}.`, "door"); break;
      }
      case "door.lock": {
        const d = remote(door(a.door));
        if (!(d.managers || []).includes(actor.id)) need("door.lock");
        d.state.locked = !!a.locked; if (a.locked) d.state.open = false;
        cmds.push({ type: "door.set", door: d.id, locked: d.state.locked, open: d.state.open });
        L(`${d.state.locked ? "verrouille" : "déverrouille"} ${d.name}.`, "door"); break;
      }
      case "door.lockdown": {
        need("door.lockdown");
        const ids = a.room ? Object.values(state.doors).filter(d => d.rooms.includes(a.room) && d.reader !== "unlinked").map(d => d.id) : [remote(door(a.door)).id];
        for (const id of ids) { const d = door(id); d.state.lockdown = !!a.on; if (a.on) d.state.open = false; cmds.push({ type: "door.set", door: d.id, lockdown: d.state.lockdown, open: d.state.open }); }
        L(`${a.on ? "scelle" : "lève le scellé de"} ${a.room ? "toutes les portes de " + state.rooms[a.room].name : state.doors[a.door].name}.`, "door"); break;
      }
      case "door.fav": {   // portes favorites : propres à chacun, rien au journal
        door(a.door); const f = state.favDoors || (state.favDoors = {}), l = (f[actor.id] || []).filter(x => x !== a.door && state.doors[x]);
        if (a.on) l.push(a.door);
        if (l.length) f[actor.id] = l.slice(-40); else delete f[actor.id];
        break;
      }
      case "doors.act": {   // même ordre pour plusieurs portes choisies à l'écran
        const OPS = { open: ["door.remote", "ouvre"], close: ["door.remote", "ferme"], lock: ["door.lock", "verrouille"], unlock: ["door.lock", "déverrouille"], lockdown: ["door.lockdown", "scelle"], unlockdown: ["door.lockdown", "lève le scellé de"] };
        const op = OPS[a.op]; if (!op) throw new Error("Action inconnue.");
        need("deck.act"); need(op[0]);
        const ids = [...new Set([].concat(a.doors || []).map(String))].slice(0, 1000), list = ids.map(id => state.doors[id]).filter(d => d && d.reader !== "unlinked");
        const seal = can(state, actor, "door.lockdown", term), done = [];
        for (const d of list) {
          if (a.op === "open" && d.state.lockdown && !seal) continue;
          if (a.op === "open") d.state.open = true;
          if (a.op === "close") d.state.open = false;
          if (a.op === "lock") { d.state.locked = true; d.state.open = false; }
          if (a.op === "unlock") d.state.locked = false;
          if (a.op === "lockdown") { d.state.lockdown = true; d.state.open = false; }
          if (a.op === "unlockdown") d.state.lockdown = false;
          cmds.push({ type: "door.set", door: d.id, open: d.state.open, locked: d.state.locked, lockdown: d.state.lockdown }); done.push(d.id);
        }
        if (!done.length) throw new Error("Aucune de ces portes ne se commande à distance.");
        L(`${op[1]} ${done.length} porte(s) : ${done.slice(0, 12).join(", ")}${done.length > 12 ? "…" : ""}.`, a.op === "lockdown" ? "crit" : "door"); break;
      }
      case "door.setRule": { const d = door(a.door); need("access.edit"); d.rule = sanitizeRule(a.rule); L(`règle de ${d.name} : ${ruleText(state, effectiveRule(state, d))}.`, "access"); break; }
      case "door.setGroup": { const d = door(a.door); need("access.edit"); if (a.group && !state.accessGroups[a.group]) throw new Error("Groupe inconnu."); d.group = a.group || null; L(`${d.name} → groupe ${a.group ? state.accessGroups[a.group].name : "aucun"}.`, "access"); break; }
      case "door.setManagers": { const d = door(a.door); need("access.edit"); d.managers = (a.managers || []).filter(id => state.people[id]); L(`gestionnaires de ${d.name} : ${d.managers.map(id => state.people[id].name).join(", ") || "aucun"}.`, "access"); break; }
      case "door.grant": {
        const d = door(a.door), p = person(a.person);
        if (!(d.managers || []).includes(actor.id)) need("access.edit");
        d.grants = (d.grants || []).filter(x => x !== p.id); if (a.on) d.grants.push(p.id);
        L(`${a.on ? "autorise" : "retire l’autorisation de"} ${p.name} sur ${d.name}.`, "access"); break;
      }
      case "door.rename": { const d = door(a.door); need("structure.edit"); d.name = clean(a.name, 40) || d.name; d.named = true; break; }
      case "group.save": {
        need("access.edit");
        const id = a.id && state.accessGroups[a.id] ? a.id : "g" + (state.seq++);
        const g = state.accessGroups[id] = { id, name: clean(a.name, 40) || "Groupe " + id, rule: sanitizeRule(a.rule) };
        const set = new Set((a.doors || []).map(String));
        for (const d of Object.values(state.doors)) { if (set.has(d.id)) d.group = id; else if (d.group === id) d.group = null; }
        L(`enregistre le groupe d’accès « ${g.name} » (${set.size} portes, ${ruleText(state, g.rule)}).`, "access"); break;
      }
      case "group.delete": {
        need("access.edit"); const g = state.accessGroups[a.id]; if (!g) throw new Error("Groupe inconnu.");
        for (const d of Object.values(state.doors)) if (d.group === a.id) d.group = null;
        delete state.accessGroups[a.id]; L(`supprime le groupe « ${g.name} ».`, "access"); break;
      }
      /* Atmosphère */
      case "room.pressurize": { need("room.pressurize"); const r = room(a.room); airMode(r, "fill", actor.admin); cmds.push({ type: "room.pressurize", room: r.id, force: !!actor.admin }); L(actor.admin ? `remplit d’air ${r.name}.` : `lance le remplissage rapide de ${r.name} depuis les réserves.`, "atmos"); break; }
      case "room.vent": { need("room.vent"); const r = room(a.room); airMode(r, "drain"); cmds.push({ type: "room.vent", room: r.id }); L(`lance le vidage de l’air de ${r.name}.`, "crit"); break; }
      case "room.suppress": { need("room.suppress"); const r = room(a.room); r.suppressUntil = now + 60000; cmds.push({ type: "room.suppress", room: r.id }); L(`déclenche l’extinction à l’azote de ${r.name}.`, "atmos"); break; }
      case "room.stop": { const r = room(a.room); need(r.mode === "vent" ? "room.vent" : "room.pressurize"); airMode(r, "normal"); cmds.push({ type: "room.stop", room: r.id }); L(`arrête le cycle d’air de ${r.name}.`, "atmos"); break; }
      case "room.alarm": { need("room.alarm"); const r = room(a.room); r.alarm = !!a.on; cmds.push({ type: "alarm.set", room: r.id, on: r.alarm, level: "4" }); cmds.push(paStateCmd(state)); if (!a.on) state.acks = state.acks.filter(k => k !== "man:" + r.id); L(`${a.on ? "déclenche" : "coupe"} l’alarme de ${r.name}.`, "alarm"); break; }
      case "room.rename": { need("structure.edit"); const r = state.rooms[a.room]; if (!r) throw new Error("Pièce inconnue."); r.name = clean(a.name, 40) || r.name; r.named = true; break; }
      case "room.setSection": { need("structure.edit"); const r = state.rooms[a.room]; if (!r) throw new Error("Pièce inconnue."); if (a.section && !state.sections[a.section]) throw new Error("Section inconnue."); r.section = a.section || null; r.sectionSet = true; break; }
      case "deck.rename": { need("structure.edit"); const d = state.decks.find(x => x.id === a.deck); if (!d) throw new Error("Pont inconnu."); d.name = clean(a.name, 40) || d.name; d.named = true; break; }
      case "section.save": {
        need("structure.edit");
        const id = a.id && state.sections[a.id] ? a.id : "s" + (state.seq++);
        const old = state.sections[id];
        state.sections[id] = Object.assign({}, old || {}, { id, name: clean(a.name, 40) || id, named: true, ejectable: !!(old && old.eject && old.ejectable), state: old ? old.state : "attached", fromMod: old ? old.fromMod : false });
        if (a.rooms) for (const r of Object.values(state.rooms)) { if (a.rooms.includes(r.id)) { r.section = id; r.sectionSet = true; } else if (r.section === id) { r.section = null; r.sectionSet = true; } }
        L(`enregistre la section « ${state.sections[id].name} ».`, "struct"); break;
      }
      case "terminal.save": { need("structure.edit"); const t = state.terminals[a.id]; if (!t) throw new Error("Terminal inconnu."); if (a.name) { t.name = clean(a.name, 40); t.named = true; } if (a.pages) t.pages = a.pages.filter(p => PAGES[p] && !ADMIN_PAGES.includes(p)); if (a.bridge !== undefined) t.bridge = !!a.bridge; L(`configure le terminal ${t.name}.`, "struct"); break; }
      case "perms.set": {
        need("perms.edit"); if (!ACTIONS[a.action]) throw new Error("Action inconnue.");
        const v = Math.max(0, Math.min(7, a.level | 0));
        if (!actor.admin && (v > levelOf(actor) || state.perms[a.action] > levelOf(actor))) throw new Error("Impossible de régler un niveau au-dessus du vôtre.");
        state.perms[a.action] = v; L(`« ${ACTIONS[a.action][0]} » exige désormais le niveau ${v}.`, "struct"); break;
      }
      /* Mindows : applications des ordinateurs */
      case "pc.install": case "pc.uninstall": {
        const pc = pcOf(state, a.pc); if (!pc) throw new Error("Ordinateur inconnu.");
        const app = PC_APPS[a.app]; if (!app || app.hidden) throw new Error("Application inconnue.");
        if (a.type === "pc.uninstall") { if (app.system) throw new Error("Application système : impossible de la désinstaller."); pc.apps = pc.apps.filter(x => x !== a.app); }
        else if (!pc.apps.includes(a.app)) pc.apps.push(a.app);
        break;   // pas de journal : ce qui se passe sur un ordinateur reste sur l’ordinateur
      }
      case "bh.ack": { const e = state.bh && actor && state.bh[actor.id]; if (e) e.pop.shift(); break; }
      case "pc.blochub.remove": {
        const pc = pcOf(state, a.pc); if (!pc) throw new Error("Ordinateur inconnu.");
        if (!actor.admin && Math.random() < 0.85) throw new Error("Impossible de désinstaller BlocHub : le logiciel est en cours d’utilisation par un autre utilisateur.");
        pc.apps = pc.apps.filter(x => x !== "blochub"); break;
      }
      case "kb.save": {
        const kb = kbState(state); const cat = KB_CATS[a.cat] ? a.cat : "note";
        let level = a.level === KB_PRIVATE || a.level === "prive" ? KB_PRIVATE : Math.max(0, Math.min(10, a.level | 0));
        if (level !== KB_PRIVATE && !actor.admin) {
          if (cat === "procedure") need("kb.procedure");
          else need("kb.write");
          if (level > levelOf(actor)) throw new Error("Vous ne pouvez pas classer un document au-dessus de votre niveau.");
        }
        if (cat === "procedure" && level !== KB_PRIVATE) level = 0;
        const title = clean(a.title, 120); if (!title) throw new Error("Titre requis.");
        const body = String(a.body || "").slice(0, 20000);
        let art = a.id ? kb.articles.find(x => x.id === a.id) : null;
        if (art && art.author !== actor.id && !actor.admin) throw new Error("Seul l’auteur peut modifier ce document.");
        if (!art) { art = { id: "K" + (kb.seq++), author: actor.id, created: now }; kb.articles.unshift(art); if (kb.articles.length > 400) kb.articles.length = 400; }
        Object.assign(art, { title, body, cat, level, t: now, authorName: actor.name });
        if (level !== KB_PRIVATE) L(`publie « ${title} » dans la bibliothèque (${KB_CATS[cat].toLowerCase()}${cat === "procedure" ? "" : ", niveau " + level}).`, "crew");
        break;
      }
      case "kb.delete": {
        const kb = kbState(state); const i = kb.articles.findIndex(x => x.id === a.id); if (i < 0) throw new Error("Document introuvable.");
        if (kb.articles[i].author !== actor.id && !actor.admin) throw new Error("Seul l’auteur peut supprimer ce document.");
        kb.articles.splice(i, 1); break;
      }
      case "dw.post": {
        const d = dwState(state); const text = String(a.text || "").replace(/[\u0000-\u0008]/g, "").slice(0, 2000).trim();
        if (!text && !a.img) throw new Error("Message vide.");
        const recent = d.posts.filter(x => x.aid === actor.id && now - x.t < 15000).length; if (recent >= 3) throw new Error("Doucement… le relais sature.");
        const post = { id: "D" + (d.seq++), t: now, aid: actor.id, alias: dwAlias(state, actor.id), text, img: a.img ? String(a.img).slice(0, 300000) : null, parent: a.parent && d.posts.some(x => x.id === a.parent) ? a.parent : null };
        d.posts.unshift(post); if (d.posts.length > 300) d.posts.length = 300; break;
      }
      case "dw.alias": {
        const d = dwState(state); const al = clean(a.alias || "", 24).replace(/[^\p{L}\p{N}_\-. ]/gu, "");
        if (al && Object.entries(d.alias).some(([k, v]) => k !== actor.id && v.toLowerCase() === al.toLowerCase())) throw new Error("Pseudonyme déjà pris.");
        if (al) d.alias[actor.id] = al; else delete d.alias[actor.id]; break;
      }
      case "dw.delete": {
        const d = dwState(state); const i = d.posts.findIndex(x => x.id === a.id); if (i < 0) throw new Error("Message introuvable.");
        if (d.posts[i].aid !== actor.id && !actor.admin) throw new Error("Ce n’est pas votre message.");
        d.posts.splice(i, 1); break;
      }
      /* Réseaux : énergie, conduites, sas, température */
      case "power.breaker": {
        netState(state); const id = String(a.breaker || ""); const b = state.power.telem && state.power.telem.breakers && state.power.telem.breakers[id];
        if (!b) throw new Error("Plomb inconnu.");
        if (!["reset", "open", "close", "repair"].includes(a.action)) throw new Error("Manœuvre inconnue.");
        need("power.breaker"); if (a.action === "repair" && !actor.admin) throw new Error("Une réparation se fait sur place, à la trousse à outils.");
        cmds.push({ type: "power.breaker", breaker: id, action: a.action });
        L(`${{ reset: "réarme", open: "coupe", close: "referme", repair: "répare" }[a.action]} le plomb ${b.name}.`, "power"); break;
      }
      case "power.device": { need("power.device"); cmds.push({ type: "power.device", device: String(a.device), off: !!a.off }); L(`${a.off ? "coupe" : "rétablit"} l’alimentation de ${clean(a.label || "un appareil", 60)}.`, "power"); break; }
      case "power.room": {
        need("power.room"); netState(state); const r = room(a.room); const off = !!a.off;
        state.power.roomsOff = state.power.roomsOff.filter(x => x !== r.id); if (off) state.power.roomsOff.push(r.id);
        cmds.push({ type: "power.room", room: r.id, off });
        L(`${off ? "coupe" : "rétablit"} le courant de ${r.name}.`, off ? "crit" : "power"); break;
      }
      case "air.modeDeck": {
        need("air.mode"); need("deck.act"); const mode = String(a.mode || "");
        if (!["normal", "pause", "fill"].includes(mode)) throw new Error("Mode de bouche inconnu pour un pont entier (vider un pont entier est interdit).");
        const list = Object.values(state.rooms).filter(r => r.deck === a.deck && state.airVents && state.airVents[r.id]);
        if (!list.length) throw new Error("Aucune bouche connue sur ce pont.");
        for (const r of list) { cmds.push({ type: "air.mode", room: r.id, mode }); airMode(r, mode); }
        L(`met les bouches de ${list.length} pièce(s) du pont ${a.deck} en mode ${{ normal: "normal", pause: "pause", fill: "remplissage rapide" }[mode]}.`, "atmos"); break;
      }
      case "air.mode": {
        need("air.mode"); const r = room(a.room); const mode = String(a.mode || "");
        if (!["normal", "pause", "drain", "fill"].includes(mode)) throw new Error("Mode de bouche inconnu.");
        if (mode === "drain" && !can(state, actor, "room.vent", term)) throw new Error("Vider une pièce demande l’autorisation « Vider l’air d’une pièce ».");
        cmds.push({ type: "air.mode", room: r.id, mode }); airMode(r, mode);
        L(`met les bouches de ${r.name} en mode ${{ normal: "normal", pause: "pause", drain: "vidage", fill: "remplissage rapide" }[mode]}.`, mode === "drain" ? "crit" : "atmos"); break;
      }
      /* Trappes extérieures : le combustible du réacteur remonte tout seul, au risque d'une panne ou des plombs. */
      case "ship.hatch": {
        need("ship.hatch"); const open = !!a.open, S = state.life;
        if (open && S && S.reactors === 0) throw new Error("Aucun réacteur à fusion à bord.");
        if (open && S && S.fuel > 0.995) throw new Error("Le combustible est déjà plein.");
        cmds.push({ type: "ship.hatch", open });
        if (S) S.hatch = open;
        L(`${open ? "ouvre" : "ferme"} les trappes extérieures.`, open ? "crit" : "power"); break;
      }
      case "ship.fuses": {
        if (!actor.admin) throw new Error("Les plombs se réarment au réacteur à fusion, sur place."); if (state.life && state.life.mode !== "plombs") throw new Error("Les plombs n’ont pas sauté.");
        cmds.push({ type: "ship.fuses", by: actor.name });
        if (state.ship.demo && state.life) { state.life.mode = "normal"; if (state.power.telem) state.power.telem.mode = "normal"; }
        L("réarme les plombs du vaisseau.", "power"); break;
      }
      case "admin.ship.set": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const what = String(a.what || ""), v = Math.max(0, Math.min(1, +a.value || 0));
        if (!SHIP_STORES[what]) throw new Error("Réserve inconnue.");
        cmds.push({ type: "ship.set", what, value: v });
        if (state.life) { const k = SHIP_STORES[what][1]; if (k === "water") state.life.water = Math.round((state.life.waterCap || 0) * v); else state.life[k] = v; }
        log(state, "A.T.L.A.S.", `règle la réserve « ${SHIP_STORES[what][0].toLowerCase()} » sur ${Math.round(v * 100)} %.`, "admin", now); break;
      }
      case "admin.ship.freeze": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        cmds.push({ type: "ship.freeze", on: !!a.on }); if (state.life) state.life.frozen = !!a.on;
        log(state, "A.T.L.A.S.", a.on ? "fige les réserves du vaisseau." : "relance l’usure des réserves.", "admin", now); break;
      }
      case "air.room": {
        need("air.vent"); const r = room(a.room); const closed = !!a.closed;
        if (!state.airClosed) state.airClosed = {};
        if (closed) state.airClosed[r.id] = true; else delete state.airClosed[r.id];
        cmds.push({ type: "air.room", room: r.id, closed });
        L(`${closed ? "ferme" : "rouvre"} les grilles d’aération de ${r.name}.`, closed ? "crit" : "atmos"); break;
      }
      case "thermal.set": {
        need("thermal.set"); netState(state); const r = room(a.room);
        if (a.value == null || a.value === "") delete state.thermal[r.id]; else state.thermal[r.id] = Math.max(5, Math.min(35, +a.value || 21));
        L(`règle la température de ${r.name} sur ${state.thermal[r.id] != null ? state.thermal[r.id] + " °C" : "la consigne par défaut"}.`, "atmos"); break;
      }
      case "airlock.cycle": { need("airlock.cycle"); cmds.push({ type: "airlock.set", id: String(a.id), cycle: a.side === "out" ? "out" : "in" }); L(`fait cycler le sas ${clean(a.id, 20)} vers ${a.side === "out" ? "l’extérieur" : "l’intérieur"}.`, "door"); break; }
      case "airlock.lock": {
        need("airlock.lock"); netState(state); const id = clean(a.id, 20); const c = state.airlocks.cfg[id] || (state.airlocks.cfg[id] = { locked: false, restricted: false });
        if (a.locked != null) c.locked = !!a.locked; if (a.restricted != null) c.restricted = !!a.restricted;
        cmds.push({ type: "airlock.set", id, locked: c.locked, restricted: c.restricted });
        L(`sas ${id} : ${c.locked ? "verrouillé" : c.restricted ? "réservé aux autorisés" : "libre"}.`, "door"); break;
      }
      /* Alertes */
      case "alarm.general": {
        need("alarm.general");
        const lv = a.level != null && PA_LEVELS[String(a.level)] ? String(a.level) : null;
        state.ship.alert = lv;
        if (!state.pa) state.pa = paEmpty();
        state.pa.alert = lv ? { level: lv, target: cleanTarget(a.target), since: now, by: actor.name } : null;
        cmds.push({ type: "alarm.set", room: null, on: !!lv, level: lv });
        cmds.push(paStateCmd(state));
        L(lv ? `déclare l’alerte de ${PA_LEVELS[lv][0].toLowerCase()} (${paTargetLabel(state, state.pa.alert.target)}).` : "lève l’alerte générale.", "alarm");
        break;
      }
      case "pa.play": {
        need("pa.play");
        const snd = PA_SOUNDS[a.sound] ? a.sound : null; if (!snd) throw new Error("Signal inconnu.");
        const t = cleanTarget(a.target);
        cmds.push({ type: "pa.play", sound: snd, speakers: paTargets(state, t) });
        L(`diffuse « ${PA_SOUNDS[snd]} » (${paTargetLabel(state, t)}).`, "alarm");
        break;
      }
      case "admin.pa.meta": case "admin.pa.msg.save": case "admin.pa.msg.delete": case "admin.pa.mic": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const pa = state.pa || (state.pa = paEmpty());
        if (a.type === "admin.pa.meta") {
          const ids = (Array.isArray(a.ids) ? a.ids : []).map(x => clean(x, 24)).filter(Boolean).slice(0, 1000);
          for (const id of ids) { const m = pa.meta[id] || (pa.meta[id] = {}); if (a.name !== undefined) m.name = clean(a.name, 40); if (a.group !== undefined) m.group = clean(a.group, 40); if (a.enabled !== undefined) m.enabled = !!a.enabled; }
          if (a.groupEnable !== undefined && a.group) for (const id of Object.keys(pa.list)) { if ((pa.meta[id] || {}).group === a.group) (pa.meta[id] || (pa.meta[id] = {})).enabled = !!a.groupEnable; }
          if (a.allEnable !== undefined) for (const id of Object.keys(pa.list)) (pa.meta[id] || (pa.meta[id] = {})).enabled = !!a.allEnable;
        } else if (a.type === "admin.pa.mic") {
          const id = clean(a.id, 24); (pa.meta[id] || (pa.meta[id] = {})).target = cleanTarget(a.target);
          if (a.name !== undefined) pa.meta[id].name = clean(a.name, 40);
        } else if (a.type === "admin.pa.msg.save") {
          const lv = PA_LEVELS[String(a.level)] ? String(a.level) : null; if (!lv) throw new Error("Niveau d’alerte inconnu.");
          if (!a.audio) throw new Error("Aucun enregistrement.");
          pa.msgs[lv] = { audio: clean(a.audio, 40), name: clean(a.name || "Message", 60), interval: Math.max(10, Math.min(600, a.interval | 0 || 30)), dur: Math.max(0, +a.dur || 0), at: now };
          L(`enregistre le message du niveau ${lv} (toutes les ${pa.msgs[lv].interval} s).`, "admin");
        } else {
          const lv = String(a.level); delete pa.msgs[lv]; L(`supprime le message du niveau ${lv}.`, "admin");
        }
        cmds.push(paStateCmd(state));
        break;
      }
      case "alarm.ack": {
        need("alarm.ack"); const keys = [...new Set([].concat(a.keys || a.key || []).map(String))].slice(0, 60); if (!keys.length) throw new Error("Alarme inconnue.");
        for (const k of keys) { if (!state.acks.includes(k)) state.acks.push(k); const p = k.startsWith("dead:") && state.people[k.slice(5)]; if (p && p.vitals) p.vitals.reported = true; }
        L(keys.length > 1 ? `acquitte ${keys.length} alarmes.` : "acquitte une alarme.", "alarm"); break;
      }
      case "announce": { need("announce"); const text = clean(a.text, 280); if (!text) throw new Error("Annonce vide."); cmds.push({ type: "announce", text, from: who }); L(`annonce : « ${text} »`, "announce"); break; }
      /* Procédures */
      case "proc.eject.start": {
        const s = state.sections[a.section];
        if (!s) throw new Error("Section inconnue.");
        if (!s.ejectable || !s.eject) throw new Error("Seules les pièces déclarées éjectables (commande /ejectable) peuvent être éjectées.");
        if (s.state !== "attached") throw new Error("Cette pièce n’est plus arrimée.");
        if (state.procs.some(p => p.target === s.id && (p.status === "wait" || p.status === "countdown" || p.status === "running"))) throw new Error("Une procédure est déjà en cours sur cette pièce.");
        const o = ejectCode(a.code);
        state.procs.unshift({ id: "pr" + (state.seq++), type: "eject", target: s.id, codes: [{ id: o.id, name: o.name, by: who, term: term && state.terminals[term] ? state.terminals[term].name : null, t: now }], need: 2, status: "wait", createdAt: now, endsAt: null });
        L(`saisit le code de ${o.name} (1/2) pour l’éjection de ${s.name}.`, "crit"); break;
      }
      case "proc.confirm": {
        const p = state.procs.find(x => x.id === a.id); if (!p || p.status !== "wait") throw new Error("Procédure introuvable ou close.");
        const s = state.sections[p.target]; if (!s || s.state !== "attached") throw new Error("Cette pièce n’est plus arrimée.");
        const o = ejectCode(a.code);
        if (p.codes.some(c => c.id === o.id)) throw new Error(`Le code de ${o.name} est déjà saisi : il faut celui d’un second officier.`);
        p.codes.push({ id: o.id, name: o.name, by: who, term: term && state.terminals[term] ? state.terminals[term].name : null, t: now });
        if (p.codes.length >= p.need) {
          p.status = "running"; p.startedAt = now; p.endsAt = now + EJECT_SEQUENCE_S * 1000; s.state = "ejecting";
          const rooms = Object.values(state.rooms).filter(r => r.section === s.id);
          cmds.push({ type: "section.eject", section: s.id, rooms: rooms.map(r => r.id) });
        }
        L(`saisit le code de ${o.name} (${p.codes.length}/2) pour l’éjection de ${s.name}.${p.status === "running" ? " Séquence d’éjection engagée." : ""}`, "crit"); break;
      }
      case "proc.cancel": {
        const p = state.procs.find(x => x.id === a.id); if (!p || !["wait", "countdown", "running"].includes(p.status)) throw new Error("Procédure introuvable ou close.");
        if (!actor.admin && !isBridgeTerm(state, term)) throw new Error("L’annulation se fait depuis un terminal de la passerelle.");
        if (p.status === "running" && !actor.admin) ejectCode(a.code);
        const s = state.sections[p.target];
        if (p.status === "running" || p.status === "countdown") cmds.push({ type: "countdown.cancel", target: p.target });
        if (s && s.state === "ejecting") s.state = "attached";
        p.status = "cancelled"; p.endsAt = null;
        L(`annule l’éjection de ${s ? s.name : p.target}.`, "crit"); break;
      }
      /* Colonisation : deux officiers décrètent un monde ; le mod remet alors le Cœur de colonie, une seule fois par monde. */
      case "colony.code": {
        const n = state.nav, id = clean(a.planet || "", 60); let pl = null; for (const y of n.catalog.systems) for (const q of y.planets || []) if (q.id === id) pl = q;
        if (!pl) throw new Error("Monde inconnu."); if (pl.rethium) throw new Error("Ce monde est pris par le Rethium.");
        n.decrets = n.decrets || {}; if (n.decrets[id]) throw new Error(`${pl.name} est déjà décrétée apte à la colonisation.`);
        const o = officerCode(a.code, COLONY_LEVEL, "de colonisation"), w = state.colonyWait || (state.colonyWait = {}); if (w[id] && now - w[id].t > COLONY_WAIT_MS) delete w[id];
        if (!w[id]) { w[id] = { id: o.id, name: o.name, t: now }; L(`saisit le code de ${o.name} (1/2) pour décréter ${pl.name} apte à la colonisation.`, "nav"); break; }
        if (w[id].id === o.id) throw new Error(`Le code de ${o.name} est déjà saisi : il faut celui d’un second officier.`);
        const par = `${w[id].name} et ${o.name}`; delete w[id]; n.decrets[id] = par; cmds.push({ type: "nav.decret", planet: id, by: par, to: actor.id });
        L(`saisit le code de ${o.name} (2/2) : ${pl.name} est décrétée apte à la colonisation.`, "nav"); break;
      }
      case "colony.cancel": { const id = clean(a.planet || "", 60); if (!state.colonyWait || !state.colonyWait[id]) throw new Error("Aucun code en attente."); delete state.colonyWait[id]; L("retire le premier code d’un décret de colonisation.", "nav"); break; }
      case "admin.colony.revoke": {
        if (!actor.admin) throw new Error("Réservé au poste admin."); const id = clean(a.planet || "", 60); if (!(state.nav.decrets || {})[id]) throw new Error("Aucun décret sur ce monde.");
        delete state.nav.decrets[id]; cmds.push({ type: "nav.decret", planet: id, on: false, by: who }); L("révoque un décret de colonisation.", "admin"); break;
      }
      /* Bases : l'ordre part au Cœur de colonie, l'état affiché suit tout de suite. */
      case "base.set": {
        need("base.manage"); const b = baseOf(a.base), c = { type: "base.set", base: b.id, by: who };
        if (a.nom !== undefined) { const n = clean(a.nom, 32); if (!n) throw new Error("Nom vide."); L(`rebaptise ${b.nom} : ${n}.`, "nav"); c.nom = b.nom = n; }
        if (a.ouverte !== undefined) { c.ouverte = b.ouverte = !!a.ouverte; b.par = b.ouverte ? who : ""; L(`${b.ouverte ? "déclare ouverte" : "ferme"} ${b.nom}.`, "nav"); }
        if (a.alerte !== undefined) { c.alerte = b.alerte = Math.max(0, Math.min(2, a.alerte | 0)); L(b.alerte ? `${b.alerte > 1 ? "ordonne l’évacuation de" : "met en vigilance"} ${b.nom}.` : `lève l’alerte de ${b.nom}.`, b.alerte > 1 ? "crit" : "info"); }
        cmds.push(c); break;
      }
      case "base.announce": { need("base.announce"); const b = baseOf(a.base), text = clean(a.text, 280); if (!text) throw new Error("Annonce vide."); cmds.push({ type: "base.annonce", base: b.id, text, by: who }); L(`annonce à ${b.nom} : ${text}`, "info"); break; }
      case "base.dismantle": { need("base.dismantle"); const b = baseOf(a.base), m = (b.modules || []).find(x => x.k === a.module); if (!m) throw new Error("Module introuvable."); if (m.id === "colonie_centre") throw new Error("La pièce centrale ne se démonte pas."); cmds.push({ type: "base.demonter", base: b.id, module: m.k, by: who }); L(`fait démonter ${m.nom} (${b.nom}).`, "nav"); break; }
      case "base.seal": {
        need("door.lockdown"); const b = baseOf(a.base), on = !!a.on, l = Object.values(state.doors).filter(d => String(d.deck).startsWith(b.id + "/") && d.reader !== "unlinked"); if (!l.length) throw new Error("Aucune porte à sceller dans cette base.");
        for (const d of l) { d.state.lockdown = on; if (on) d.state.open = false; cmds.push({ type: "door.set", door: d.id, lockdown: on, open: d.state.open }); }
        L(`${on ? "scelle" : "lève les scellés de"} toute la base ${b.nom} (${l.length} porte(s)).`, on ? "crit" : "door"); break;
      }
      case "officer.code.reset": {
        const p = person(a.person || actor.id);
        if (!actor.admin && p.id !== actor.id) throw new Error("Seul l’intéressé ou un administrateur peut changer ce code.");
        if ((p.level | 0) < COLONY_LEVEL) throw new Error(`Seuls les officiers de niveau ${COLONY_LEVEL} ou plus ont un code.`);
        ensureOfficerCodes(state); state.officerCodes[p.id] = newOfficerCode(state);
        L(`renouvelle le code d’officier de ${p.name}.`, "admin"); break;
      }
      /* Équipage */
      case "crew.assign": {
        need("crew.assign"); const p = person(a.person), f = a.fields || {};
        if (!actor.admin && p.id !== actor.id && levelOf(p) >= levelOf(actor)) throw new Error("Vous ne pouvez pas modifier un supérieur ou un égal.");
        if (f.level !== undefined) { const lv = Math.max(0, Math.min(7, f.level | 0)); if (!actor.admin && (lv >= levelOf(actor) || p.id === actor.id)) throw new Error("Niveau au-delà de vos droits."); p.level = lv; }
        for (const k of ["rank", "role", "group", "team"]) if (f[k] !== undefined) p[k] = clean(f[k], 40);
        if (f.grade !== undefined) {
          const g = gradesOf(state).find(x => x.id === f.grade);
          if (!actor.admin && (g && g.id === AI_GRADE) !== isAi(p)) throw new Error("Seul le poste admin attribue le grade d’ordinateur de bord.");
          p.grade = g ? g.id : null;
          if (g) p.rank = g.name;
          if (isAi(p)) p.level = 7;
        }
        if (f.outfit !== undefined) p.outfit = UNIFORM_TEMPLATES[f.outfit] ? f.outfit : null;
        if (f.tags) p.tags = f.tags.map(t => clean(t, 20)).filter(Boolean);
        if (f.name) p.name = clean(f.name, 32);
        L(`affecte ${p.name} : niv. ${p.level}, ${p.job || p.role || "sans poste"}${p.team && p.team !== "aucune" ? ", équipe de " + p.team : ""}.`, "crew"); break;
      }
      case "chip.reissue": {
        need("crew.assign"); const p = person(a.person);
        cmds.push({ type: "chip.reissue", person: p.id });
        L(`réémet la puce de ${p.name} ; l’ancienne est invalidée.`, "crew"); break;
      }
      case "grade.save": {
        need("grades.edit"); gradesOf(state);
        const old = a.grade && a.grade.id ? state.grades.find(g => g.id === a.grade.id) : null;
        const g = cleanGrade(a.grade || {}, old);
        if (g.id === AI_GRADE) { if (!actor.admin) throw new Error("Grade réservé au poste admin."); g.level = 7; }
        if (old) Object.assign(old, g); else { g.order = state.grades.length; state.grades.push(g); }
        for (const p of Object.values(state.people)) if (p.grade === g.id) p.rank = g.name;
        L(`${old ? "modifie" : "crée"} le grade « ${g.name} ».`, "crew"); break;
      }
      case "grade.delete": {
        need("grades.edit"); gradesOf(state);
        const g = state.grades.find(x => x.id === a.id); if (!g) throw new Error("Grade inconnu."); if (g.id === AI_GRADE) throw new Error("Ce grade fait partie du vaisseau : il ne se supprime pas.");
        state.grades = state.grades.filter(x => x.id !== a.id);
        for (const p of Object.values(state.people)) if (p.grade === a.id) p.grade = null;
        L(`supprime le grade « ${g.name} ».`, "crew"); break;
      }
      case "grade.move": {
        need("grades.edit");
        const list = gradesOf(state), i = list.findIndex(x => x.id === a.id), j = i + (a.dir < 0 ? -1 : 1);
        if (i < 0 || j < 0 || j >= list.length) break;
        [list[i], list[j]] = [list[j], list[i]];
        list.forEach((g, k) => { state.grades.find(x => x.id === g.id).order = k; });
        break;
      }
      case "brand.save": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const b = state.branding || (state.branding = {});
        for (const [k, n] of [["mission", 28], ["code", 16], ["motto", 40], ["tagline", 40], ["crew", 200]]) if (typeof a[k] === "string") b[k] = clean(a[k], n);
        L("met à jour l’identité visuelle de la mission.", "admin"); break;
      }
      case "admin.security": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const sec = securityOf(state);
        if (a.firewall && FIREWALL[a.firewall]) sec.firewall = a.firewall;
        if (a.hackLevel !== undefined) sec.hackLevel = Math.max(1, Math.min(6, a.hackLevel | 0));
        L(`règle le pare-feu sur « ${FIREWALL[sec.firewall][0]} » (session d’intrusion : niv. ${sec.hackLevel}).`, "admin"); break;
      }
      case "admin.player.reset": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const p = person(a.person), old = p.name;
        resetPerson(state, p.id, now);
        cmds.push({ type: "player.reset", uuid: p.id });
        L(`réinitialise le dossier de ${old}.`, "admin"); break;
      }
      /* Actions sur un pont ou une section d'anneau entière */
      case "group.act": {
        need("deck.act");
        let rooms, label;
        if (a.scope === "deck") {
          const d = state.decks.find(x => x.id === a.id); if (!d) throw new Error("Pont inconnu.");
          rooms = Object.values(state.rooms).filter(r => r.deck === d.id); label = d.name;
        } else if (a.scope === "section") {
          const sec = state.sections[a.id]; if (!sec) throw new Error("Section inconnue.");
          rooms = Object.values(state.rooms).filter(r => r.section === sec.id); label = sec.name;
        } else throw new Error("Portée inconnue.");
        rooms = rooms.filter(r => roomStatus(state, r) !== "gone");
        const ids = new Set(rooms.map(r => r.id));
        const doors = Object.values(state.doors).filter(d => d.rooms.some(x => ids.has(x)) || (a.scope === "deck" && d.deck === a.id));
        if (!rooms.length && !doors.length) throw new Error("Rien à faire : aucune pièce ni porte connue ici.");
        const on = !["unlockdown", "unlock", "alarmOff"].includes(a.op);
        switch (a.op) {
          case "lockdown": case "unlockdown":
            need("door.lockdown");
            for (const d of doors) { d.state.lockdown = on; if (on) d.state.open = false; cmds.push({ type: "door.set", door: d.id, lockdown: on, open: d.state.open }); }
            L(`${on ? "isole" : "lève l’isolement de"} ${label} (${doors.length} porte(s)).`, on ? "crit" : "door"); break;
          case "lock": case "unlock":
            need("door.lock");
            for (const d of doors) { d.state.locked = on; if (on) d.state.open = false; cmds.push({ type: "door.set", door: d.id, locked: on, open: d.state.open }); }
            L(`${on ? "verrouille" : "déverrouille"} les ${doors.length} porte(s) de ${label}.`, "door"); break;
          case "alarm": case "alarmOff":
            need("room.alarm");
            for (const r of rooms) { r.alarm = on; cmds.push({ type: "alarm.set", room: r.id, on, level: "4" }); if (!on) state.acks = state.acks.filter(k => k !== "man:" + r.id); }
            cmds.push(paStateCmd(state));
            L(`${on ? "déclenche" : "coupe"} l’alarme de ${label} (${rooms.length} pièce(s)).`, "alarm"); break;
          case "pressurize":
            need("room.pressurize");
            for (const r of rooms) { airMode(r, "fill", actor.admin); cmds.push({ type: "room.pressurize", room: r.id, force: !!actor.admin }); }
            L(`lance la pressurisation de ${label} (${rooms.length} pièce(s)).`, "atmos"); break;
          case "vent":
            need("room.vent");
            for (const r of rooms) { airMode(r, "drain"); cmds.push({ type: "room.vent", room: r.id }); }
            L(`lance le vidage de l’air de ${label} (${rooms.length} pièce(s)).`, "crit"); break;
          default: throw new Error("Action inconnue.");
        }
        break;
      }
      /* Discussion avec l'ordinateur de bord (le staff incarne l'ordinateur) */
      case "chat.send": {
        const text = clean(a.text, 500); if (!text) throw new Error("Message vide.");
        state.chats = state.chats || {}; state.chatUnread = state.chatUnread || {};
        if (actor.admin && a.to) {
          const p = person(a.to);
          (state.chats[p.id] = state.chats[p.id] || []).push({ t: now, from: "ai", text, who: actor.name });
          state.chatUnread[p.id] = false;
        } else {
          (state.chats[actor.id] = state.chats[actor.id] || []).push({ t: now, from: "p", text });
          state.chatUnread[actor.id] = true;
          const staff = Object.values(state.people).filter(p => p.notifyAi && !p.demo && p.id !== actor.id).map(p => p.id);
          if (staff.length) cmds.push({ type: "staff.notify", uuids: staff, title: "A.T.L.A.S. · " + who, text });
        }
        for (const k of Object.keys(state.chats)) if (state.chats[k].length > 200) state.chats[k].splice(0, state.chats[k].length - 200);
        break;
      }
      case "chat.read": { if (!actor.admin) throw new Error("Réservé au staff."); state.chatUnread = state.chatUnread || {}; state.chatUnread[a.to] = false; break; }
      case "chat.notify": {
        if (!actor.admin) throw new Error("Réservé au staff.");
        const p = state.people[actor.id]; if (!p) throw new Error("Identité inconnue.");
        p.notifyAi = !!a.on;
        L(`${a.on ? "active" : "coupe"} les notifications de la discussion avec l’ordinateur.`, "admin"); break;
      }
      case "crew.remove": { need("crew.assign"); const p = person(a.person); if (!actor.admin && levelOf(p) >= levelOf(actor)) throw new Error("Vous ne pouvez pas retirer un supérieur."); delete state.people[p.id]; for (const d of Object.values(state.doors)) { d.managers = d.managers.filter(x => x !== p.id); d.grants = d.grants.filter(x => x !== p.id); } L(`retire ${p.name} du registre.`, "crew"); break; }
      /* Admin */
      case "admin.fault": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const f = FAULT_INDEX[a.key]; if (!f) throw new Error("Avarie inconnue.");
        let target = a.target || { kind: "ship" };
        if ((f.target === "machine" || f.target === "hull") && !target.id) target = { kind: "any" };
        const fault = { id: "f" + (state.seq++), key: f.key, target, silent: !!a.silent, active: true, t: now };
        state.faults.unshift(fault); faultEffect(state, fault, true);
        cmds.push({ type: "fault", id: fault.id, key: f.key, target, on: true, silent: fault.silent });
        log(state, "A.T.L.A.S.", `avarie « ${f.name} »${targetName(state, target)}${fault.silent ? " (silencieuse)" : ""}.`, "admin", now); break;
      }
      case "admin.clearFault": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const fault = state.faults.find(x => x.id === a.id); if (!fault) throw new Error("Avarie inconnue.");
        fault.active = false; faultEffect(state, fault, false); cmds.push({ type: "fault", id: fault.id, key: fault.key, target: fault.target, on: false });
        log(state, "A.T.L.A.S.", `avarie « ${FAULT_INDEX[fault.key]?.name} » résolue.`, "admin", now); break;
      }
      case "admin.computer": { if (!actor.admin) throw new Error("Réservé au poste admin."); state.computer.refuse = !!a.refuse; state.computer.message = clean(a.message, 140); log(state, "A.T.L.A.S.", a.refuse ? "refuse désormais les commandes de l’équipage." : "obéit de nouveau à l’équipage.", "admin", now); break; }
      case "admin.setAdmin": { if (!actor.admin) throw new Error("Réservé au poste admin."); const p = person(a.person); p.admin = !!a.on; log(state, "A.T.L.A.S.", `${p.name} ${a.on ? "reçoit" : "perd"} l’accès admin.`, "admin", now); break; }
      case "admin.env": { if (!actor.admin) throw new Error("Réservé au poste admin."); const r = room(a.room); cmds.push({ type: "env.set", room: r.id, env: a.env }); Object.assign(r.env, a.env); log(state, "A.T.L.A.S.", `force l’environnement de ${r.name}.`, "admin", now); break; }
      case "cam.move": {
        need("cam.move"); const c = (state.cameras || {})[a.id]; if (!c) throw new Error("Caméra inconnue.");
        const k = { type: "cam.set", cam: c.id };
        for (const f of ["dyaw", "dpitch", "dfov"]) if (isFinite(+a[f]) && +a[f]) k[f] = Math.max(-90, Math.min(90, +a[f]));
        // Mise à jour immédiate (le mod renverra les valeurs réelles à la prochaine télémétrie).
        if (k.dyaw) c.yaw = Math.max(-80, Math.min(80, (+c.yaw || 0) + k.dyaw));
        if (k.dpitch) c.pitch = Math.max(-70, Math.min(30, (+c.pitch || 0) + k.dpitch));
        if (k.dfov) c.fov = Math.max(25, Math.min(100, (+c.fov || 70) + k.dfov));
        cmds.push(k); break;
      }
      case "damage.clear": { if (!actor.admin) throw new Error("Réservé au poste admin."); const d = (state.damage || []).find(x => x.id === a.id); if (!d) throw new Error("Avarie inconnue."); state.damage = state.damage.filter(x => x.id !== a.id); cmds.push({ type: "damage.clear", id: a.id, clear: true }); log(state, "A.T.L.A.S.", `lève l’avarie de ${d.label} (${d.room}).`, "admin", now); break; }
      case "cam.rename": { need("cam.move"); const c = (state.cameras || {})[a.id]; if (!c) throw new Error("Caméra inconnue."); c.name = clean(a.name, 40) || c.id; cmds.push({ type: "cam.set", cam: c.id, name: c.name }); L(`renomme la caméra ${c.id} : ${c.name}.`, "info"); break; }
      case "cam.screen": {
        need("cam.screen"); const sc = state.screens || (state.screens = screensEmpty());
        const ids = (Array.isArray(a.ids) ? a.ids : []).map(x => clean(x, 24)).filter(x => sc.list[x]).slice(0, 40);
        if (!ids.length) throw new Error("Aucun écran choisi.");
        if (a.cam) { if (!(state.cameras || {})[a.cam]) throw new Error("Caméra inconnue."); for (const id of ids) sc.cfg[id] = { mode: "camera", cam: a.cam }; L(`affiche la caméra ${state.cameras[a.cam].name} sur ${ids.length} écran(s).`, "info"); }
        else { for (const id of ids) if (sc.cfg[id] && sc.cfg[id].mode === "camera") delete sc.cfg[id]; L(`retire la caméra de ${ids.length} écran(s).`, "info"); }
        break;
      }
      case "info.post": {
        const ch = a.channel === "crew" ? "crew" : "general"; need(ch === "crew" ? "info.crew" : "info.general");
        const text = clean(a.text, 280); if (!text) throw new Error("Message vide.");
        const B = bordState(state); B[ch].push({ t: now, from: actor.name, text }); if (B[ch].length > 60) B[ch].splice(0, B[ch].length - 60);
        L(`publie sur le canal ${ch === "crew" ? "de l’équipage" : "général"} : « ${text.slice(0, 80)} ».`, "info"); break;
      }
      case "info.delete": {
        const ch = a.channel === "crew" ? "crew" : "general"; need(ch === "crew" ? "info.crew" : "info.general");
        const B = bordState(state); B[ch] = B[ch].filter(m => m.t !== a.t); break;
      }
      case "mob.start": {
        need("mobilize");
        const groups = (Array.isArray(a.groups) ? a.groups : []).filter(g => MOB_GROUPS[g]); if (!groups.length) throw new Error("Choisissez au moins un groupe.");
        const text = clean(a.text, 200) || "Rejoignez votre poste immédiatement.";
        const r = a.room && state.rooms[a.room] ? a.room : null;
        const B = bordState(state); const m = { id: "mob" + (B.seq++), t: now, text, groups, room: r, by: actor.name, active: true, acks: [] };
        B.mob.push(m); if (B.mob.length > 30) B.mob.splice(0, B.mob.length - 30);
        L(`MOBILISATION (${groups.map(g => MOB_GROUPS[g]).join(", ")}) : ${text}${r ? " · rendez-vous " + state.rooms[r].name : ""}`, "crit"); break;
      }
      case "mob.end": { need("mobilize"); const m = bordState(state).mob.find(x => x.id === a.id); if (!m) throw new Error("Mobilisation introuvable."); m.active = false; L(`lève la mobilisation « ${m.text.slice(0, 60)} » (${(m.acks || []).length} réponse(s)).`, "info"); break; }
      case "mob.volunteer": { const B = bordState(state); B.volunteers = (B.volunteers || []).filter(x => x !== actor.id); if (a.on) B.volunteers.push(actor.id); break; }
      case "schedule.set": {
        need("schedule.edit"); const sc = scheduleOf(state);
        if (Array.isArray(a.slots)) { const ok = a.slots.filter(x => Array.isArray(x) && PHASES[x[0]] && /^\d{1,2}:\d{2}$/.test(x[1])); if (ok.length >= 2) sc.slots = ok.map(([k, t]) => [k, t.padStart(5, "0")]).sort((x, y) => hm(x[1]) - hm(y[1])); }
        if (a.force !== undefined) sc.force = a.force && PHASES[a.force] ? a.force : null;
        if (a.cycle !== undefined) sc.cycle = Math.max(5, Math.min(120, a.cycle | 0));
        if (a.tz) sc.tz = clean(a.tz, 40);
        L(sc.force ? `impose l’ambiance « ${PHASES[sc.force][0]} ».` : "règle le déroulé de session.", "struct"); break;
      }
      case "stock.recount": {
        if (!canRecount(actor)) throw new Error("Recompte réservé aux magasiniers et au chef de soute.");
        const I = invState(state), k = a.res; if (!INV_RES[k]) throw new Error("Ressource inconnue.");
        if (!INV_RES[k][2]) throw new Error("Ressource jaugée en réservoir : pas de recompte manuel.");
        const before = invCounted(state); delete I.err[k]; const after = invCounted(state);
        const diff = before && after ? after[k] - before[k] : 0;
        L(`recompte ${INV_RES[k][0].toLowerCase()} : ${diff ? "écart de " + (diff > 0 ? "+" : "") + diff + " " + INV_RES[k][1] + " corrigé" : "aucun écart"}.`, "info");
        applyInventory(state, I.real || {}, now, () => 1); break;
      }
      case "stock.ref": { if (!actor.admin) throw new Error("Réservé au poste admin."); const I = invState(state); for (const k of Object.keys(INV_REF)) if (a.ref && +a.ref[k] > 0) I.ref[k] = +a.ref[k]; if (I.real) applyInventory(state, I.real, now, () => 1); break; }
      case "admin.stocks": { if (!actor.admin) throw new Error("Réservé au poste admin."); for (const k of Object.keys(state.stocks)) if (a.stocks && a.stocks[k] !== undefined) state.stocks[k] = Math.max(0, Math.min(100, +a.stocks[k])); cmds.push({ type: "stocks.set", stocks: state.stocks }); break; }
      /* Navigation */
      case "nav.jump": {
        need("nav.jump"); const r = navReach(state, a.system); if (!r.ok) throw new Error(r.why);
        const to = navSystem(state.nav.catalog, a.system);
        state.nav.jump = { to: to.id, seconds: r.seconds, startAt: now, pending: true };
        if (state.nav.fuelMode === "manual" || state.ship.demo) state.nav.fuel = Math.max(0, state.nav.fuel - r.fuel);
        cmds.push({ type: "nav.jump", system: to.id, by: who });
        L(`ordonne le saut vers ${to.name} (${r.dist.toFixed(1)} al, ${r.fuel.toFixed(2)} g de matière noire).`, "nav"); break;
      }
      case "nav.call": {
        need("nav.jump"); const c = state.nav.call; if (!c) throw new Error("Aucun départ annoncé.");
        const to = navSystem(state.nav.catalog, c.to);
        cmds.push({ type: a.now ? "nav.call.now" : "nav.call.cancel", by: who }); state.nav.call = null;
        L(a.now ? `ordonne le départ immédiat vers ${to ? to.name : c.to}${c.out.length ? ", sans attendre " + c.out.join(", ") : ""}.` : "annule le départ annoncé.", "nav"); break;
      }
      case "comlink.delete": {
        need("comlink.rename"); const i = (state.nav.comlinks || []).findIndex(x => x.id === a.id); if (i < 0) throw new Error("Liaison com inconnue.");
        const c = state.nav.comlinks.splice(i, 1)[0]; cmds.push({ type: "comlink.delete", id: c.id }); L(`retire la navette ${c.name || c.id} du suivi.`, "nav"); break;
      }
      case "comlink.rename": {
        need("comlink.rename"); const c = (state.nav.comlinks || []).find(x => x.id === a.id); if (!c) throw new Error("Liaison com inconnue.");
        c.name = clean(a.name, 40) || c.name; cmds.push({ type: "comlink.rename", id: c.id, name: c.name }); L(`renomme la navette ${c.id} : ${c.name}.`, "nav"); break;
      }
      case "admin.nav.force": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const to = navSystem(state.nav.catalog, a.system); if (!to) throw new Error("Système inconnu.");
        const seconds = a.seconds ? Math.max(1, Math.min(86400, a.seconds | 0)) : null;
        const dir = ["north", "south", "east", "west", "up", "down"].includes(a.direction) ? a.direction : null;
        state.nav.jump = { to: to.id, seconds: seconds || navReach(state, to.id).seconds || 30, startAt: now, pending: true };
        cmds.push({ type: "nav.force", system: to.id, seconds, direction: dir, by: who });
        log(state, "A.T.L.A.S.", `saut forcé vers ${to.name}${seconds ? " (" + seconds + " s)" : ""}.`, "admin", now); break;
      }
      case "admin.nav.set": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const to = navSystem(state.nav.catalog, a.system); if (!to) throw new Error("Système inconnu.");
        state.nav.system = to.id; state.nav.jump = null; cmds.push({ type: "nav.set", system: to.id });
        log(state, "A.T.L.A.S.", `place le vaisseau dans le système ${to.name}.`, "admin", now); break;
      }
      case "admin.nav.depart": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const n = state.nav, op = String(a.op || ""), min = Math.max(.2, Math.min(600, +a.minutes || 12)), vers = clean(a.vers || "", 60);
        if (!["monter", "calmer", "partir", "viser"].includes(op)) throw new Error("Ordre inconnu.");
        if (op !== "viser" && navAdrift(n)) throw new Error("Le vaisseau a déjà quitté le système de départ.");
        if (op === "viser" && vers && !navSystem(n.catalog, vers)) throw new Error("Système inconnu.");
        const d = n.depart || (n.depart = { charge: .02, reste: 0, total: 0, vers: "", at: now });
        if (op === "monter") Object.assign(d, { reste: min * 60, total: min * 60, at: now }); else if (op === "calmer") Object.assign(d, { reste: 0, total: 0, charge: .02, at: now }); else if (op === "viser") d.vers = vers;
        cmds.push({ type: "nav.depart", op, minutes: min, vers, by: who });
        log(state, "A.T.L.A.S.", { monter: `fait monter la charge en Rethium : départ forcé dans ${min} min.`, calmer: "fait retomber la charge en Rethium.", partir: "ordonne le départ précipité.", viser: vers ? `choisit où le saut dévié ressortira : ${navSystem(n.catalog, vers).name}.` : "laisse au hasard le point de sortie du saut dévié." }[op], "admin", now); break;
      }
      case "admin.nav.analyse": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const id = clean(a.planet || "", 60), on = a.on !== false, n = state.nav; let nom = ""; for (const s of n.catalog.systems) for (const p of s.planets || []) if (p.id === id) nom = p.name; if (!nom) throw new Error("Monde inconnu.");
        n.analyses = n.analyses || {}; if (on) n.analyses[id] = n.analyses[id] || who; else delete n.analyses[id];
        cmds.push({ type: "nav.analyse", planet: id, on, by: who }); log(state, "A.T.L.A.S.", on ? `révèle le relevé de terrain de ${nom}.` : `efface le relevé de terrain de ${nom}.`, "admin", now); break;
      }
      case "admin.nav.fuel": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const mode = a.mode === "manual" ? "manual" : "tanks"; const value = Math.max(0, +a.value || 0);
        state.nav.fuelMode = mode; if (mode === "manual") state.nav.fuel = value;
        cmds.push({ type: "nav.fuel", mode, value }); log(state, "A.T.L.A.S.", mode === "manual" ? `fixe le carburant à ${value} g.` : "calcule le carburant sur les cuves.", "admin", now); break;
      }
      case "admin.craft.save": case "admin.craft.delete": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const cr = state.craft || (state.craft = craftEmpty());
        const item = itemId(a.item); if (!item) throw new Error("Identifiant d’objet invalide (ex. minecraft:iron_ingot).");
        if (a.type === "admin.craft.delete") { delete cr.rules[item]; L(`rend la fabrication de ${item} libre (règle retirée).`, "admin"); break; }
        const r = cleanCraftRule(a.rule);
        if (r.mode === "all" && !r.alts.length) { delete cr.rules[item]; L(`rend la fabrication de ${item} libre.`, "admin"); break; }
        if (Object.keys(cr.rules).length >= 2000 && !cr.rules[item]) throw new Error("Trop de règles (2000 au plus).");
        cr.rules[item] = r;
        L(`règle la fabrication de ${item} : ${craftLabel(state, r)}${r.alts.length ? " + " + r.alts.length + " recette(s) de remplacement" : ""}.`, "admin");
        break;
      }
      case "admin.screen.set": case "admin.screen.reset": case "admin.screen.meta": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const sc = state.screens || (state.screens = screensEmpty());
        const ids = (Array.isArray(a.ids) ? a.ids : []).map(x => clean(x, 24)).filter(Boolean).slice(0, 500);
        const grp = a.group ? clean(a.group, 40) : null;
        if (a.type === "admin.screen.set") {
          const cfg = cleanScreenCfg(a.cfg);
          if (grp && !ids.length) sc.groups[grp] = cfg; else for (const id of ids) sc.cfg[id] = cfg;
          L(`règle ${grp && !ids.length ? "le groupe d’écrans « " + grp + " »" : ids.length + " écran(s)"} : ${SCREEN_MODES[cfg.mode].toLowerCase()}${cfg.page ? " · " + SCREEN_PAGES[cfg.page] : ""}.`, "admin");
        } else if (a.type === "admin.screen.reset") {
          if (a.all) { sc.cfg = {}; sc.groups = {}; L("remet tous les écrans par défaut.", "admin"); }
          else if (grp && !ids.length) { delete sc.groups[grp]; for (const [id, m] of Object.entries(sc.meta)) if (m.group === grp) delete sc.cfg[id]; L(`remet le groupe d’écrans « ${grp} » par défaut.`, "admin"); }
          else { for (const id of ids) delete sc.cfg[id]; L(`remet ${ids.length} écran(s) par défaut.`, "admin"); }
        } else {
          for (const id of ids) { const m = sc.meta[id] || (sc.meta[id] = {}); if (a.name !== undefined) m.name = clean(a.name, 40); if (a.group !== undefined) m.group = grp || ""; }
        }
        break;
      }
      case "admin.nav.system.save": case "admin.nav.system.delete": case "admin.nav.planet.save": case "admin.nav.planet.delete":
      case "admin.nav.field.save": case "admin.nav.field.delete": case "admin.nav.rules": case "admin.nav.catalog": case "admin.nav.reset": {
        if (!actor.admin) throw new Error("Réservé au poste admin.");
        const cat = state.nav.catalog;
        const sysOf = (id) => { const s = navSystem(cat, id); if (!s) throw new Error("Système inconnu."); return s; };
        const num = (v, d) => isFinite(+v) ? +v : d;
        switch (a.type) {
          case "admin.nav.system.save": {
            const x = a.sys || {}; let s = x.id && navSystem(cat, x.id);
            if (!s) { s = { id: clean(x.id || x.name || "sys" + state.seq++, 40).replace(/[^a-z0-9_]/gi, "_").toLowerCase(), planets: [], fields: [] }; if (navSystem(cat, s.id)) throw new Error("Identifiant déjà utilisé."); cat.systems.push(s); }
            Object.assign(s, { name: clean(x.name, 60) || s.name || s.id, x: num(x.x, s.x || 0), y: num(x.y, s.y || 0), star: clean(x.star, 60), color: /^#[0-9a-f]{6}$/i.test(x.color || "") ? x.color : (s.color || "#ffd080"), description: clean(x.description, 400) });
            if (Array.isArray(x.routes)) { const l = [...new Set(x.routes.map(String))].filter(q => q !== s.id && navSystem(cat, q)); cat.routes = (cat.routes || []).filter(q => q[0] !== s.id && q[1] !== s.id).concat(l.map(q => [s.id, q])); }
            log(state, "A.T.L.A.S.", `enregistre le système ${s.name}.`, "admin", now); break;
          }
          case "admin.nav.system.delete": {
            if (a.id === state.nav.system) throw new Error("Impossible de supprimer le système où se trouve le vaisseau.");
            const s = sysOf(a.id); cat.systems = cat.systems.filter(x => x !== s); cat.routes = (cat.routes || []).filter(q => q[0] !== s.id && q[1] !== s.id); if (cat.start === s.id) cat.start = state.nav.system;
            log(state, "A.T.L.A.S.", `supprime le système ${s.name}.`, "admin", now); break;
          }
          case "admin.nav.planet.save": {
            const s = sysOf(a.system); const old = (a.planet && a.planet.id) ? s.planets.find(p => p.id === a.planet.id) : null;
            const p = cleanPlanet(a.planet || {}, old);
            if (!old && cat.systems.some(sy => sy.planets.some(q => q.id === p.id))) throw new Error("Identifiant de planète déjà utilisé.");
            if (old) s.planets[s.planets.indexOf(old)] = p; else s.planets.push(p);
            log(state, "A.T.L.A.S.", `enregistre la planète ${p.name} (${s.name}).`, "admin", now); break;
          }
          case "admin.nav.planet.delete": { const s = sysOf(a.system); s.planets = s.planets.filter(p => p.id !== a.id); log(state, "A.T.L.A.S.", `retire une planète de ${s.name}.`, "admin", now); break; }
          case "admin.nav.field.save": {
            const s = sysOf(a.system), f = a.field || {}; const old = f.id && s.fields.find(x => x.id === f.id);
            const n = { id: old ? old.id : "f" + (state.seq++), name: clean(f.name, 60) || "Champ de météorites", pos: [num((f.pos || [])[0], 0), num((f.pos || [])[1], 0)],
              radius: Math.max(10, num(f.radius, 200)), density: ["faible", "moyenne", "forte"].includes(f.density) ? f.density : "moyenne", show: f.show !== false };
            if (old) s.fields[s.fields.indexOf(old)] = n; else s.fields.push(n);
            log(state, "A.T.L.A.S.", `enregistre le champ « ${n.name} » (${s.name}).`, "admin", now); break;
          }
          case "admin.nav.field.delete": { const s = sysOf(a.system); s.fields = s.fields.filter(f => f.id !== a.id); break; }
          case "admin.nav.rules": {
            const j = cat.jump || (cat.jump = {});
            for (const k of ["maxLy", "fuelPerLy", "baseSeconds", "secondsPerLy", "maxSeconds"]) if (a[k] !== undefined && isFinite(+a[k])) j[k] = Math.max(0, +a[k]);
            if (a.ship) cat.ship = { x: num(a.ship.x, 0), y: num(a.ship.y, 100), z: num(a.ship.z, 0) };
            log(state, "A.T.L.A.S.", "modifie les règles de saut.", "admin", now); break;
          }
          case "admin.nav.catalog": {
            const c = typeof a.catalog === "string" ? JSON.parse(a.catalog) : a.catalog;
            if (!c || !Array.isArray(c.systems) || !c.systems.length) throw new Error("Catalogue invalide.");
            c.systems.forEach(sy => { sy.planets = (sy.planets || []).map(p => cleanPlanet(p)); sy.fields = sy.fields || []; });
            state.nav.catalog = c; log(state, "A.T.L.A.S.", `importe un catalogue de ${c.systems.length} systèmes.`, "admin", now); break;
          }
          case "admin.nav.reset": state.nav.catalog = clone(NAV_JSON); log(state, "A.T.L.A.S.", "recharge le catalogue de navigation par défaut.", "admin", now); break;
        }
        cmds.push({ type: "nav.catalog", catalog: state.nav.catalog }); break;
      }
      default: return ERR("Action inconnue : " + a.type);
    }
  } catch (e) { return ERR(e.message); }
  ensureOfficerCodes(state);
  return { ok: true, cmds };
}

/* Avarie réglée en jeu : celle dont m.id est l'identifiant, sinon la plus récente encore active de ce type. key : une ou plusieurs clés séparées par « | ». */
export function faultDone(state, m, now = Date.now()) {
  const keys = String(m.key || "").split("|"), act = state.faults.filter(f => f.active && keys.includes(f.key));
  const f = m.id ? act.find(x => x.id === m.id) : act.find(x => m.target && x.target && x.target.id === m.target) || (m.target ? null : act[0]);
  if (!f) return false;
  f.active = false; f.done = clean(m.how, 80); faultEffect(state, f, false);
  log(state, "A.T.L.A.S.", `avarie « ${FAULT_INDEX[f.key]?.name} » : ${f.done || "réglée en jeu"}.`, "power", now);
  return true;
}
/* Commande d’avarie refusée par le mod : elle n’a pas eu lieu. */
export function faultRefused(state, id, why) {
  const f = state.faults.find(x => x.id === id); if (!f || !f.active) return false;
  f.active = false; f.refused = clean(why, 140); faultEffect(state, f, false); return true;
}
/* Ordinateur de bord hors de contrôle, compte à rebours, éteint ou rétabli : m = { phase, until, modules }. */
export function applyAtlas(state, m) {
  const phase = ["hostile", "countdown", "off"].includes(m.phase) ? m.phase : "ok";
  state.atlas = phase === "ok" ? null : { phase, until: +m.until || 0, modules: Math.max(0, Math.min(6, m.modules | 0)) };
}

function faultEffect(state, f, on) {
  const r = f.target && f.target.kind === "room" ? state.rooms[f.target.id] : null;
  if (r && f.key === "fire") r.flags.fire = on;
  if (state.ship.demo && f.key === "fuses.blow" && state.life) { state.life.mode = on ? "plombs" : "normal"; if (state.power.telem) state.power.telem.mode = state.life.mode; }
}
function targetName(state, t) {
  if (!t || t.kind === "ship") return " sur tout le vaisseau";
  if (t.kind === "any") return " · au hasard";
  if (t.kind === "machine") { const m = ((state.life && state.life.machines) || []).find(x => x.id === t.id); return " · " + (m ? m.name : "machine"); }
  const o = t.kind === "room" ? state.rooms[t.id] : t.kind === "door" ? state.doors[t.id] : state.sections[t.id];
  return o ? " · " + o.name : "";
}
function clean(s, n) { return String(s ?? "").replace(/[<>]/g, "").trim().slice(0, n); }
function sanitizeRule(r) {
  if (!r || !Array.isArray(r.any) || !r.any.length) return null;
  const ok = ["min", "lv", "p", "role", "job", "grp", "team", "tag", "none"];
  const any = r.any.filter(c => c && ok.includes(c.t)).slice(0, 20).map(c => ({ t: c.t, v: c.t === "lv" ? [].concat(c.v).map(x => x | 0) : c.t === "min" ? c.v | 0 : c.t === "none" ? null : clean(c.v, 64) }));
  return any.length ? { any } : null;
}

/* Simulateur d'environnement : sert la démo et les tests sans mod.
   En production, c'est le mod qui calcule la physique et envoie la télémétrie. */
export function simulate(S, dt, now = Date.now()) {
  navSimulate(S, now);
  for (const r of Object.values(S.rooms)) {
    const e = r.env, gone = roomStatus(S, r) === "gone";
    if (gone) { e.p = 0; e.o2 = 0; e.t = -120; continue; }
    const vent = r.mode === "vent", o2 = !(S.airClosed || {})[r.id];
    if (vent) e.p = Math.max(0, e.p - 9 * dt);
    else if (r.flags.breach) e.p = Math.max(0, e.p - 0.5 * dt);
    else if (r.mode === "pressurize") e.p = Math.min(101.3, e.p + (r.modeForce ? 7 : 1.2) * dt);
    else if (o2 && e.p < 101.3) e.p = Math.min(101.3, e.p + 0.25 * dt);
    if (r.suppressUntil && r.suppressUntil > Date.now()) { e.o2 = Math.max(12, e.o2 - 0.5 * dt); e.p = Math.min(140, e.p + 0.8 * dt); if (e.o2 < 15) r.flags.fire = false; }
    if (r.flags.fire && e.p > 30) { e.o2 = Math.max(9, e.o2 - 0.04 * dt); e.t = Math.min(85, e.t + 0.3 * dt); e.co2 = Math.min(4, e.co2 + 0.01 * dt); }
    else if (o2 && e.p > 40) { e.o2 += (20.9 - e.o2) * 0.03 * dt; e.co2 += (0.04 - e.co2) * 0.03 * dt; }
    else e.o2 = Math.max(0, e.o2 - 0.03 * dt);
    if (e.p < 2) e.o2 = 0;
    const tt = (r.flags.breach || e.p < 20) ? -30 : r.flags.fire ? e.t : 21;
    e.t += (tt - e.t) * 0.01 * dt;
    if (r.mode === "pressurize" && e.p >= 101) { r.mode = null; if (S.ship.demo && S.airVents && S.airVents[r.id]) S.airVents[r.id].mode = "normal"; }
    if (r.mode === "vent" && e.p <= 0.5) r.mode = null;
  }
  for (const p of Object.values(S.people)) {
    if (!p.vitals || p.vitals.alive === false || !p.room || !S.rooms[p.room]) continue;
    const r = S.rooms[p.room], e = r.env, v = p.vitals, gone = roomStatus(S, r) === "gone";
    const bad = gone || e.p < 45 || e.o2 < 13;
    v.o2 = bad ? Math.max(0, v.o2 - 6 * dt) : Math.min(100, v.o2 + 4 * dt);
    if (v.o2 <= 0 || r.flags.fire) v.hp = Math.max(0, v.hp - (gone ? 20 : 0.25) * dt);
    if (v.hp <= 0) { v.alive = false; log(S, "SYSTÈME", `Signal vital perdu : ${p.name} (${r.name}).`, "crit", now); }
  }
}

/* Horloge : comptes à rebours des procédures. */
export function tick(state, now = Date.now()) {
  const cmds = [];
  for (const p of state.procs) {
    if (p.status === "countdown" && p.endsAt <= now) {
      const s = state.sections[p.target];
      p.status = "done"; s.state = "ejected";
      const rooms = Object.values(state.rooms).filter(r => r.section === s.id);
      const aboard = Object.values(state.people).filter(x => rooms.some(r => r.id === x.room));
      cmds.push({ type: "section.eject", section: s.id, rooms: rooms.map(r => r.id) });
      log(state, "A.T.L.A.S.", `Section ${s.name} éjectée${aboard.length ? " avec " + aboard.length + " personne(s) à bord" : ""}.`, "crit", now);
    }
  }
  /* Démo (sans mod) : la séquence se termine d'elle-même, la pièce dérive puis disparaît. */
  if (state.ship.demo) {
    for (const p of state.procs) if (p.status === "running" && p.endsAt <= now) {
      const s = state.sections[p.target]; p.status = "done";
      if (s) { s.state = "drifting"; s.removeAt = now + EJECT_DRIFT_MIN * 60000; log(state, "A.T.L.A.S.", `${s.name} est détachée et dérive hors du vaisseau.`, "crit", now); }
    }
    for (const s of Object.values(state.sections)) if (s.state === "drifting" && s.removeAt && s.removeAt <= now) { s.state = "ejected"; log(state, "A.T.L.A.S.", `${s.name} a été détruite.`, "crit", now); }
  }
  if (state.procs.length > 30) state.procs.length = 30;
  return cmds;
}
export const needsTick = (state) => state.procs.some(p => p.status === "countdown" || (state.ship.demo && p.status === "running")) || (state.ship.demo && Object.values(state.sections).some(s => s.state === "drifting"));

/* Vue filtrée pour une session donnée. */
export function viewFor(state, actor, term) {
  if (isAi(actor) && !actor.admin) actor = Object.assign({}, actor, { admin: true });
  ensureOfficerCodes(state);
  const v = clone(state);
  const adm = !!(actor && actor.admin);
  const perms = Object.fromEntries(Object.keys(ACTIONS).map(k => [k, can(state, actor, k, term)]));
  const tPages = termPages(state, term);
  let pages = Object.keys(PAGES).filter(p => adm || (tPages.includes(p) && !ADMIN_PAGES.includes(p)));
  if (actor && !pages.includes("chat")) pages.push("chat");
  if (actor) { pages = pages.filter(p => p !== "home"); pages.unshift("home"); }
  if (!adm && !perms["structure.edit"] && !perms["perms.edit"] && !perms["schedule.edit"]) pages = pages.filter(p => p !== "structure");
  if (!adm && !["alarm.general", "pa.play", "announce", "mobilize"].some(k => perms[k])) pages = pages.filter(p => p !== "pa");
  v.alerts = computeAlerts(state, adm);
  for (const b of Object.values(v.bases || {})) { b.n = b.gens.length; b.ici = !!actor && b.gens.includes(actor.id); if (!perms["crew.vitals"]) b.gens = b.gens.filter(id => actor && id === actor.id); }
  if (!adm) {
    v.faults = []; v.computer = { refuse: state.computer.refuse, message: state.computer.refuse ? state.computer.message : "" };
    if (!perms["crew.vitals"]) for (const p of Object.values(v.people)) { if (p.id !== (actor && actor.id)) { p.vitals = null; p.room = null; } }
    for (const p of Object.values(v.people)) if (p.id !== (actor && actor.id)) delete p.joined;
    if (v.nav && v.nav.depart) delete v.nav.depart.vers;
    if (v.nav) for (const sys of v.nav.catalog.systems || []) {
      for (const pl of sys.planets || []) { const su = navSurveyed(v.nav, pl.id); pl.info = (pl.info || []).filter(i => i.show !== false && (su || !i.sol)); delete pl.env; if (!su) delete pl.fiche; }
      sys.fields = (sys.fields || []).filter(f => f.show !== false);
    }
    delete v.screens;
    delete v.craft;
    delete v.security;
    const muettes = (state.damage || []).filter(d => d.silent);   // avaries silencieuses : l'équipage les découvre sur place
    if (muettes.length) {
      const ids = new Set(muettes.map(d => d.id));
      v.damage = v.damage && v.damage.filter(d => !d.silent);
      if (v.life && v.life.machines) v.life = { ...v.life, machines: v.life.machines.map(x => ids.has(x.id) && x.st === "panne" ? { ...x, st: "arret" } : x) };
    }
    if (!perms["power.breaker"] && v.power && v.power.telem) v.power = { telem: { mode: v.power.telem.mode } };
    if (v.power && !perms["power.breaker"]) delete v.power.events;
    for (const p of Object.values(v.people)) if (p.id !== (actor && actor.id) && p.vitals) delete p.vitals.known;
    v.chats = { [actor ? actor.id : "_"]: ((state.chats || {})[actor && actor.id] || []).map(m => ({ t: m.t, from: m.from, text: m.text })) };
    delete v.chatUnread;
    for (const p of Object.values(v.people)) { delete p.chip; delete p.carriedBy; delete p.notifyAi; }
    delete v.officerCodes; delete v.codeFails;
  }
  if (!(actor && (adm || actor.id === "display" || can(state, actor, "cam.view")))) delete v.cameras;
  /* Inventaire : chiffres comptés (avec erreurs) pour tous ; vrais chiffres et erreurs pour l’admin. */
  delete v.inv; delete v.favDoors;
  if (state.inv && state.inv.real) v.inv = { t: state.inv.t, ref: state.inv.ref, counted: invCounted(state), recount: canRecount(actor), ...(adm ? { real: state.inv.real, err: state.inv.err } : {}) };
  /* Vie de bord : canal de l’équipage réservé à l’équipage. */
  if (state.bord) { v.bord = clone(state.bord); if (!adm && !isCrew(actor)) v.bord.crew = []; v.bord.volunteer = !!actor && (state.bord.volunteers || []).includes(actor.id); delete v.bord.volunteers; }
  v.bh = actor && state.bh && state.bh[actor.id] ? clone(state.bh[actor.id]) : { names: [], pop: [] };
  /* Bibliothèque : seulement ce que l’on a le droit de lire. Abysse : pseudonymes seulement. */
  v.kb = { articles: (state.kb ? state.kb.articles : []).filter(a => kbCanRead(state, actor, a)).map(a => Object.assign({}, a, { mine: !!actor && a.author === actor.id })) };
  v.darkweb = { posts: (state.darkweb ? state.darkweb.posts : []).map(p => { const o = { id: p.id, t: p.t, alias: p.alias, text: p.text, img: p.img, parent: p.parent, mine: !!actor && p.aid === actor.id }; if (adm) o.real = (state.people[p.aid] || {}).name || p.aid; return o; }),
    me: actor ? dwAlias(state, actor.id) : "" };
  v.me = actor ? {
    id: actor.id, name: actor.name, level: actor.level | 0, admin: adm, ai: isAi(actor), intrus: !!actor.intrus, role: actor.role, job: actor.job, rank: actor.rank, group: actor.group, team: actor.team,
    perms, pages, term: term || null, ws: wsJob(term), bridge: isBridgeTerm(state, term),
    officerCode: (state.officerCodes || {})[actor.id] || null,
    doors: Object.values(state.doors).filter(d => canOpenDoor(state, actor, d).ok).map(d => d.id),
    favs: ((state.favDoors || {})[actor.id] || []).filter(id => state.doors[id]),
    manages: Object.values(state.doors).filter(d => (d.managers || []).includes(actor.id)).map(d => d.id)
  } : null;
  return v;
}

/* =========================== Démo Meridian =========================== */
/* Vaisseau d'exemple tant que le mod n'a envoyé aucune structure. */
export function seedDemo(now = Date.now()) {
  const s = emptyShip("Meridian"); s.ship.demo = true;
  let door = 1; const D = (o) => { const id = String(door++); s.doors[id] = Object.assign({ id, name: "Porte " + id, state: { open: false, locked: false, lockdown: false }, rule: null, group: null, managers: [], grants: [], airtight: true }, o); return id; };
  const R = (o) => { s.rooms[o.id] = Object.assign({ env: envDefault(), flags: {}, alarm: false, mode: null, section: null, kind: "room" }, o); };
  const HULL = [
    ["Commandement", [["Passerelle", "n", 3], ["Salle com et drones", "n", 2], ["Salle du Conseil", "n", 2], ["Quartiers du commandement", "s", 2], ["Salle de briefing", "s", 2], ["Bureau du capitaine", "s", 1], ["Ascenseurs avant", "s", 1]]],
    ["Sécurité, justice et santé", [["Poste de sécurité", "n", 2], ["Armurerie", "n", 1], ["Cellules", "n", 2], ["Tribunal", "n", 2], ["Bureau RH", "s", 2], ["Intendance et archives", "s", 2], ["Infirmerie", "s", 3], ["Quarantaine", "s", 1]]],
    ["Habitat et vie sociale", [["Cabine 301", "n", 1], ["Cabine 302", "n", 1], ["Cabine 303", "n", 1], ["Cabine 304", "n", 1], ["Cabine 305", "n", 1], ["Cabine 306", "n", 1], ["Dortoir colons", "n", 2], ["Bar", "s", 2], ["Lieu de culte", "s", 1], ["Marché et troc", "s", 2], ["Salle des factions", "s", 2], ["Scène", "s", 1]]],
    ["Production", [["Serres hydroponiques", "n", 3], ["Cuisine", "n", 2], ["Cantine", "n", 2], ["Atelier de fabrication", "s", 3], ["Raffinerie", "s", 2], ["Stock atelier", "s", 1]]],
    ["Logistique et navettes", [["Soute principale", "n", 3], ["Soute vivres", "n", 2], ["Soute carburant", "n", 2], ["Hangar des navettes", "s", 4], ["Baie des drones SOL", "s", 2], ["Sas d’évacuation", "s", 1]]],
    ["Machines", [["Salle des machines", "n", 3], ["Réacteur", "n", 3], ["Équipe coque et avaries", "s", 2], ["Support vie et recyclage", "s", 3], ["Batteries", "s", 1]]]
  ];
  const LEN = 560;
  HULL.forEach(([dname, list], di) => {
    const did = "P" + (di + 1);
    s.decks.push({ id: did, name: dname, kind: "hull", order: di * 2, y0: 200 - di * 16, y1: (di === 1 || di === 4 ? 213 : 215) - di * 16 });
    if (di === 1 || di === 4) {   // coursives d'entretien entre deux ponts
      const mid = "C-P" + (di + 2) + "-P" + (di + 1);
      s.decks.push({ id: mid, name: "Coursives P" + (di + 1) + " / P" + (di + 2), kind: "maintenance", order: di * 2 + 1, y0: 214 - di * 16, y1: 215 - di * 16 });
      R({ id: mid + "-c", name: "Coursive d’entretien", deck: mid, kind: "room", rects: [[20, 76, LEN - 20, 84]] });
    }
    R({ id: did + "-cor", name: "Coursive pont " + (di + 1), deck: did, kind: "corridor", rects: [[0, 72, LEN, 88]] });
    for (const side of ["n", "s"]) {
      const items = list.filter(x => x[1] === side), tot = items.reduce((a, x) => a + x[2], 0);
      let x = 0;
      items.forEach((it, k) => {
        const w = Math.round(LEN * it[2] / tot), x2 = k === items.length - 1 ? LEN : x + w, id = did + "-" + side + k;
        R({ id, name: it[0], deck: did, rects: [side === "n" ? [x, 0, x2, 72] : [x, 88, x2, 160]] });
        D({ deck: did, x: (x + x2) / 2, z: side === "n" ? 72 : 88, rooms: [id, did + "-cor"], size: it[0].startsWith("Cabine") ? "1×2" : "3×3", name: it[0] });
        x = x2;
      });
    }
  });
  const RINGS = [["Alpha", "Anneau Alpha · habitat", ["Quartier résidentiel N", "Promenade", "Quartier résidentiel E", "Serre panoramique", "Cabines S1", "Cabines S2", "Salle commune", "Sas principal"]],
    ["Beta", "Anneau Bêta · industrie", ["Couloirs de canalisation", "Station de pompage", "Recyclage de l’eau", "Recyclage de l’air", "Maintenance extérieure", "Atelier lourd", "Stock de pièces", "Sas de service"]],
    ["Gamma", "Anneau Gamma · recherche", ["Laboratoire", "Analyse planétaire", "Archives scellées", "Cryogénie", "Observatoire du rotor", "Salle des capteurs", "Bureau scientifique", "Sas de recherche"]]];
  const RECT = [[0, 0, 100, 24], [100, 0, 200, 24], [176, 24, 200, 100], [176, 100, 200, 176], [100, 176, 200, 200], [0, 176, 100, 200], [0, 100, 24, 176], [0, 24, 24, 100]];
  const DOORS = [[100, 12], [188, 24], [188, 100], [188, 176], [100, 188], [12, 176], [12, 100], [12, 24]];
  const SIDES = ["Nord", "Est", "Sud", "Ouest"];
  RINGS.forEach(([rk, rname, rooms], ri) => {
    const did = "R" + rk[0];
    s.decks.push({ id: did, name: rname, kind: "ring", order: 20 + ri, ring: { axis: "x", a0: 180 + ri * 90, a1: 200 + ri * 90, c1: 160, c2: 80, r0: 110 + ri * 12, r1: 128 + ri * 12, sections: 4 } });
    SIDES.forEach((sd, k) => { s.sections[did + "-" + k] = { id: did + "-" + k, name: rk + " " + sd, named: true, ejectable: ri === 0 && k === 0, eject: ri === 0 && k === 0, state: "attached", ring: did, index: k }; });
    rooms.forEach((n, k) => R({ id: did + "-" + k, name: n, deck: did, rects: [RECT[k]], section: did + "-" + Math.floor(k / 2) }));
    rooms.forEach((n, k) => D({ deck: did, x: DOORS[k][0], z: DOORS[k][1], rooms: [did + "-" + k, did + "-" + ((k + 1) % 8)], size: "3×3", name: rk + " " + (k + 1) + "→" + ((k + 1) % 8 + 1) }));
  });
  /* Une base sur Mars : pièce centrale, quatre modules, un dôme. */
  s.decks.push({ id: "mars/Y64", name: "Pont Y 64–79 · mars", kind: "hull", order: 60, y0: 64, y1: 79 });
  const MB = [["colonie_centre", "Colonie : pièce centrale", 0, 0, 21, 21], ["base_sas", "Base : sas d’entrée", 0, 14, 7, 8], ["base_mess", "Base : réfectoire", 18, 0, 16, 13], ["base_labo", "Base : laboratoire", -16, 0, 13, 13], ["base_vie", "Base : support de vie", 0, -17, 21, 14], ["dome_jardin", "Dôme : jardin", 34, 0, 17, 17]];
  MB.forEach(([k, n, x, z, w, d], i) => { const id = "mars:" + k; R({ id, name: n.split(" : ")[1].replace(/^./, c => c.toUpperCase()), deck: "mars/Y64", rects: [[1200 + x - (w >> 1) + 1, 840 + z - (d >> 1) + 1, 1200 + x + (w >> 1), 840 + z + (d >> 1)]] }); if (i) D({ deck: "mars/Y64", x: 1200 + (x ? Math.sign(x) * 10 : 0) + (k === "dome_jardin" ? 16 : 0), z: 840 + (z ? Math.sign(z) * 10 : 0), rooms: [id, k === "dome_jardin" ? "mars:base_mess" : "mars:colonie_centre"], size: "3×3", name: "" }); });
  s.bases = { mars: { id: "mars", nom: "Arès", monde: "Mars", titre: "Le désert rouge", jour: 12, ouverte: true, par: "Cdt Vasseur", rayon: 28, ess: 1, alerte: 0, x: 1200, y: 65, z: 840, heure: 14, nuit: false, pluie: false, dehors: { t: -58, g: .38, p: .6 }, danger: "Tempêtes de poussière", conseil: "Rentrez avant le mur de sable.", note: 2, travail: "Base : serre", reste: 340, total: 700,
    gens: ["p-lopes", "p-ivo"], modules: MB.map(([k, n, x, z, w, d], i) => ({ k: "m" + i, id: k, nom: n, pct: i === 4 ? 62 : 100, qui: "Ana Lopes", x: 1200 + x, z: 840 + z, w, d })),
    machines: [{ id: "rebirth:mars|1200|65|823", name: "Recycleur d’air", room: "", st: "marche" }, { id: "rebirth:mars|1206|65|823", name: "Réservoir d’eau", room: "", st: "marche" }, { id: "rebirth:mars|1194|65|823", name: "Électrolyseur", room: "", st: "panne" }], reserves: { coffres: 9, Repas: 214, Fer: 380, Quartz: 96, Verre: 144, "Poudre lumineuse": 40, Cuivre: 61, Redstone: 25 } } };
  const byName = (n) => Object.values(s.rooms).find(r => r.name === n).id;
  const doorOf = (n) => Object.values(s.doors).find(d => d.rooms[0] === byName(n)).id;
  s.terminals = {
    "T-PASS": { id: "T-PASS", name: "Console passerelle", room: byName("Passerelle"), pages: Object.keys(PAGES).filter(k => !ADMIN_PAGES.includes(k)), bridge: true },
    "T-ING": { id: "T-ING", name: "Poste ingénierie", room: byName("Salle des machines"), pages: ["home", "plan", "energy", "procs", "log"] },
    "T-RH": { id: "T-RH", name: "Bureau RH", room: byName("Bureau RH"), pages: ["home", "doors", "crew", "log", "structure"] },
    "T-CAB": { id: "T-CAB", name: "Borne publique pont 3", room: "P3-cor", pages: ["home", "doors", "log"] }
  };
  const P = (id, name, level, job, group, team, extra = {}) => { s.people[id] = Object.assign({ id, name, level, rank: "", job, role: job, group, team, tags: [], online: true, demo: true, room: null, vitals: { alive: true, hp: 20, maxHp: 20, food: 18, o2: 100, temp: 37 } }, extra); };
  P("p-vasseur", "Cdt Vasseur", 7, "Capitaine", "Équipage", "jour", { rank: "Commandant", room: byName("Passerelle") });
  P("p-roux", "Ilyan Roux", 6, "Second", "Équipage", "nuit", { rank: "Lieutenant-commandant", room: byName("Quartiers du commandement") });
  P("p-okafor", "Dr Okafor", 5, "Responsable RH et accès", "Équipage", "jour", { rank: "Lieutenant", room: byName("Bureau RH") });
  P("p-fabre", "Lina Fabre", 5, "Chef de sécurité", "Équipage", "jour", { rank: "Lieutenant", room: byName("Poste de sécurité") });
  P("p-moreau", "M. Moreau", 4, "Ingénieur énergie", "Équipage", "nuit", { rank: "Enseigne", room: byName("Salle des machines") });
  P("p-lopes", "Ana Lopes", 3, "Pilote de navette", "Équipage", "jour", { room: "mars:colonie_centre" });
  P("p-haddad", "Noor Haddad", 3, "Standardiste", "Équipage", "nuit", { room: byName("Salle com et drones") });
  P("p-ek", "Tomas Ek", 3, "Technicien coque", "Équipage", "jour", { room: s.rooms["RB-4"].id, vitals: { alive: true, hp: 9, maxHp: 20, food: 12, o2: 41, temp: 35.8 } });
  P("p-brenner", "Sgt Brenner", 3, "Sergent de patrouille", "Militaires", "nuit", { tags: ["armurerie"], room: byName("Armurerie") });
  P("p-sato", "Kenji Sato", 2, "Fermier hydroponique", "Travailleurs", "jour", { room: byName("Serres hydroponiques") });
  P("p-mbaye", "Awa Mbaye", 2, "Cuisinière", "Travailleurs", "jour", { room: byName("Cuisine"), vitals: { alive: true, hp: 14, maxHp: 20, food: 16, o2: 100, temp: 38.1 } });
  P("p-elit", "Elit Varga", 1, "Médecin assistant", "Colons", "aucune", { room: byName("Infirmerie") });
  P("p-0417", "Colon 0417", 1, "Passager", "Colons", "aucune", { room: byName("Cabine 302") });
  P("p-ivo", "Ivo Kral", 2, "Mineur d’astéroïdes", "Travailleurs", "nuit", { online: false, room: byName("Soute principale"), vitals: { alive: false, hp: 0, maxHp: 20, food: 0, o2: 0, temp: 22 } });
  P("p-new", "Pyrrhus", 0, "", "", "aucune", { role: "Non assigné", room: "P3-cor" });
  P("admin", "ORDINATEUR", 7, "Poste admin", "", "aucune", { admin: true, demo: false, vitals: null, room: null });

  s.accessGroups = {
    g1: { id: "g1", name: "Commandement", rule: { any: [{ t: "min", v: 4 }] } },
    g2: { id: "g2", name: "Armurerie et cellules", rule: { any: [{ t: "lv", v: [3, 5, 6] }, { t: "grp", v: "Militaires" }] } },
    g3: { id: "g3", name: "Machines", rule: { any: [{ t: "min", v: 3 }, { t: "grp", v: "Travailleurs" }] } }
  };
  for (const d of Object.values(s.doors)) {
    if (d.deck === "P1" && d.rooms[0] !== "P1-cor") d.group = "g1";
    if (d.deck === "P6") d.group = "g3";
  }
  s.doors[doorOf("Armurerie")].group = "g2"; s.doors[doorOf("Cellules")].group = "g2";
  s.doors[doorOf("Quarantaine")].rule = { any: [{ t: "p", v: "p-elit" }, { t: "min", v: 5 }] };
  s.doors[doorOf("Bureau du capitaine")].rule = { any: [{ t: "p", v: "p-vasseur" }] };
  const cab = s.doors[doorOf("Cabine 302")]; cab.rule = { any: [{ t: "none" }] }; cab.managers = ["p-0417"]; cab.grants = ["p-elit"]; cab.state.locked = false;
  s.doors[doorOf("Cabine 301")].rule = { any: [{ t: "none" }] }; s.doors[doorOf("Cabine 301")].managers = ["p-sato"];

  s.rooms[byName("Cuisine")].flags.fire = true;
  s.rooms["RB-4"].env = { p: 64, o2: 14.2, co2: 0.6, t: -4, g: 1, power: true };
  s.rooms["RB-4"].flags.breach = true;
  s.rooms[byName("Hangar des navettes")].env.t = 9;
  s.faults = [
    { id: "f1", key: "fire", target: { kind: "room", id: byName("Cuisine") }, silent: false, active: true, t: now - 180000 },
    { id: "f2", key: "hull.breach", target: { kind: "room", id: "RB-4" }, silent: false, active: true, t: now - 420000 },
    { id: "f3", key: "machine.fail", target: { kind: "machine", id: "minecraft:overworld|140|120|40" }, silent: false, active: true, t: now - 900000 }
  ];
  s.stocks = { fuel: 81, water: 74, food: 68, o2: 88, parts: 42 };
  applyInventory(s, { food: 2710, rations: 642, meds: 51, parts: 128, water: 189.5, waterCap: 256, fuel: 41.2, fuelCap: 64, o2: 512.4, am: 62.5, amCap: 100, containers: 37 }, now, () => 1);
  s.inv.err.food = { f: -0.14, d: -3, since: now - 900000 };
  applyInventory(s, s.inv.real, now, () => 1);
  bordState(s).general.push({ t: now - 1800000, from: "Cdt Varga", text: "Briefing terminé. Quart de jour : priorité à la réparation du pont 4." }, { t: now - 600000, from: "Lt Okafor", text: "Fenêtre de saut estimée à 21 h 40. Arrimez les charges en soute." });
  bordState(s).crew.push({ t: now - 900000, from: "Cdt Varga", text: "Équipage : relève à 20 h 30, le second fait le point à la passerelle." });
  s.pa = paEmpty();
  [["SPK-1A20", 120, 70, -6, "Passerelle"], ["SPK-2B31", 136, 70, 4, "Passerelle"], ["SPK-3C42", 60, 54, 10, "Habitat"], ["SPK-4D53", 40, 38, 20, "Machines"], ["SPK-5E64", 90, 38, -12, "Machines"], ["SPK-6F75", 10, 54, -4, ""]].forEach(([id, x, y, z, g], k) => {
    const rid = Object.keys(s.rooms)[k * 7 % Object.keys(s.rooms).length];
    s.pa.list[id] = { id, dim: "minecraft:overworld", x, y, z, room: rid, seen: now };
    s.pa.meta[id] = { name: (g || "Coursive") + " " + (k + 1), group: g, enabled: id !== "SPK-6F75" };
  });
  s.pa.mics = { "MIC-9A01": { id: "MIC-9A01", dim: "minecraft:overworld", x: 128, y: 70, z: 0, room: null, onAir: null, seen: now } };
  s.pa.meta["MIC-9A01"] = { name: "Micro passerelle", target: { kind: "all" } };
  s.craft = { rules: {
    "minecraft:tnt": cleanCraftRule({ mode: "forbidden" }),
    "minecraft:iron_sword": cleanCraftRule({ mode: "restricted", jobs: ["Chef de sécurité", "Sergent de patrouille"] }),
    "minecraft:bread": cleanCraftRule({ mode: "restricted", jobs: ["Cuisinière"], alts: [{ grid: ["", "", "", "minecraft:wheat", "minecraft:wheat", "minecraft:wheat", "minecraft:wheat", "minecraft:wheat", "minecraft:wheat"], count: 2, all: false, jobs: ["Fermier hydroponique"] }] }),
    "minecraft:golden_apple": cleanCraftRule({ mode: "forbidden", alts: [{ grid: ["minecraft:gold_ingot", "minecraft:gold_ingot", "minecraft:gold_ingot", "minecraft:gold_ingot", "minecraft:apple", "minecraft:gold_ingot", "minecraft:gold_ingot", "minecraft:gold_ingot", "minecraft:gold_ingot"], count: 1 }] })
  } };
  s.screens = screensEmpty();
  [["SCR-4A1C", "screen", 4, 2, 120, 66, -8], ["SCR-7B20", "flatscreen", 2, 1, 132, 66, -4], ["SCR-90D3", "transparent", 3, 2, 104, 67, 2], ["SCR-B2E8", "flatscreen", 1, 1, 60, 66, 0]].forEach(([id, type, w, h, x, y, z]) => { s.screens.list[id] = { id, type, dim: "minecraft:overworld", x, y, z, w, h, relay: null, override: null, seen: now }; });
  s.screens.meta = { "SCR-4A1C": { name: "Passerelle · grand écran", group: "Passerelle" }, "SCR-7B20": { name: "Passerelle · console", group: "Passerelle" }, "SCR-90D3": { name: "Hublot navigation", group: "" }, "SCR-B2E8": { name: "Cantine", group: "Habitat" } };
  s.screens.groups = { Passerelle: { mode: "page", page: "starmap", level: 1 } };
  s.screens.cfg = { "SCR-B2E8": { mode: "text", text: "Repas servi de 12 h à 14 h.\nPensez à badger.", size: 3, color: "#62e6f2" } };
  s.nav = navEmpty(); s.nav.system = s.nav.catalog.start; s.nav.fuel = 14.5; s.nav.tanks = 3;
  { // démo : le vaisseau croise près de la Terre
    const sys = navSystem(s.nav.catalog, s.nav.system), home = sys && (sys.planets.find(p => p.id === "terre") || sys.planets[0]);
    s.nav.t = 3600; s.nav.tAt = now;
    if (home) { const q = planetPos(home, 3600); s.nav.ship = { x: Math.round(q[0] + home.size * 3), y: 100, z: Math.round(q[2] + home.size * 2), yaw: 250, speed: 40 }; }
  }
  s.nav.comlinks = [
    { id: "COM-1A2F", name: "Navette Hirondelle", dim: "minecraft:overworld", x: 640, y: 120, z: -310, seen: now, shuttle: true },
    { id: "COM-7B03", name: "Navette Grue", dim: "rebirth:rethium", x: 12, y: 80, z: -4, seen: now, shuttle: true }];
  s.seq = 10;
  const L = (dt, who, t, k) => s.log.push({ t: now - dt, who, text: t, kind: k });
  L(60000, "Lina Fabre", "scelle toutes les portes de Cuisine.", "door");
  L(180000, "SYSTÈME", "Incendie détecté : Cuisine, pont 4.", "crit");
  L(300000, "Dr Okafor", "autorise Elit Varga sur Cabine 302.", "access");
  L(420000, "SYSTÈME", "Chute de pression : Maintenance extérieure, anneau Bêta.", "crit");
  L(600000, "Cdt Vasseur", "annonce : « Relève de nuit dans trente minutes. »", "announce");
  L(900000, "SYSTÈME", "Mode démonstration : aucun mod connecté.", "sys");
  for (const id of Object.values(s.doors).filter(d => d.rooms[0] === byName("Cuisine")).map(d => d.id)) s.doors[id].state.lockdown = true;
  // Grades et tenues de démonstration
  s.grades = gradesDefault();
  const byLv = { 7: "capitaine", 6: "second", 5: "capcorvette", 4: "lieutenant", 3: "sergent", 2: "qm", 1: "colon" };
  for (const p of Object.values(s.people)) {
    if (p.admin) continue;
    const job = (p.job || "").toLowerCase();
    p.grade = byLv[p.level] || null;
    if (/m[ée]dec|infirm/.test(job)) p.outfit = "medecin";
    else if (/ing|tech|m[ée]can/.test(job)) p.outfit = "ingenieur";
    else if (/pilot|navig/.test(job)) p.outfit = "pilote";
    else if (/s[ée]cur|garde/.test(job)) p.outfit = "securite";
    const g = s.grades.find(x => x.id === p.grade); if (g) p.rank = g.name;
  }

  /* Réseaux de démonstration : électricité (compteurs de pont et de pièce), conduites, grilles, sas */
  netState(s);
  const brk = {}, devices = [], air = {};
  const hullDecks = s.decks.filter(d => d.kind === "hull");
  for (const dk of hullDecks) {
    const did = "deck:" + dk.id;
    const rooms = Object.values(s.rooms).filter(r => r.deck === dk.id && r.kind !== "corridor");
    rooms.forEach((r, i) => {
      const [x0, z0, x1, z1] = r.rects[0];
      const hasMeter = i % 2 === 0, key = "minecraft:overworld|" + Math.round(x0 + 4) + "|" + (dk.y0 + 2) + "|" + Math.round(z0 < 80 ? z1 - 3 : z0 + 3);
      const cut = dk.id === "P4" && i === 2, rid = hasMeter ? "room:" + key : did;
      ["Éclairage", "Four", "Poste de travail"].slice(0, 1 + i % 3).forEach((lab, k) => {
        const dx = Math.min(x1 - 3, x0 + 10 + k * 12), dz = (z0 + z1) / 2 + (k - 1) * 8;
        const id = "minecraft:overworld|" + Math.round(dx) + "|" + dk.y0 + "|" + Math.round(dz);
        devices.push({ id, label: lab + " · " + r.name, f: cut ? 0 : 1, vital: k !== 1, panel: rid, cut: false, room: r.id, deck: dk.id });
      });
      if (hasMeter) {
        brk[rid] = { name: "Compteur " + r.name, kind: "room", closed: !cut, open: cut, health: 100, parent: did, room: r.id, deck: dk.id };
      }
      air[r.id] = { vents: 2 };
    });
    brk[did] = { name: "Pont " + dk.name, kind: "deck", closed: true, open: false, health: 100, deck: dk.id };
  }
  const p6 = Object.keys(brk).find(k => brk[k].kind === "deck" && brk[k].deck === "P6") || Object.keys(brk)[0];
  devices.push({ id: "minecraft:overworld|60|120|20", label: "Électrolyseur industriel", f: 1, vital: true, panel: p6, cut: false, deck: "P6" });
  devices.push({ id: "minecraft:overworld|70|120|30", label: "Générateur de gravité central", f: 1, vital: true, panel: p6, cut: false, deck: "P6" });
  const cutRoom = Object.values(s.rooms).find(r => r.deck === "P3" && r.kind !== "corridor");
  if (cutRoom) s.power.roomsOff = [cutRoom.id];
  const closedRoom = Object.values(s.rooms).find(r => r.deck === "P2" && r.kind !== "corridor");
  if (closedRoom) { air[closedRoom.id] = { vents: 2, closed: 2 }; s.airClosed = { [closedRoom.id]: true }; }
  if (s.rooms["RB-4"]) air["RB-4"] = { vents: 2, locked: 2 };
  s.airVents = air;
  s.scorch = 14;
  s.comms = { jammer: false, out: [{ uuid: "p-0417", n: "Colon 0417", q: 95, via: "antenne", at: "sur Luyten b" }, { uuid: "d1", n: "Ada Okafor", q: 62, via: "espace", at: "dans l'espace" }, { uuid: "d2", n: "Noé Brun", q: 7, via: "faible", at: "sur Luyten c" }] };
  s.power.telem = { mode: "normal", blown: false, why: "", backup: true, breakers: brk, devices, roomsOff: s.power.roomsOff };
  const mroom = (n) => (Object.values(s.rooms).filter(r => r.deck === "P6" && r.kind !== "corridor")[n % 6] || {}).id || "";
  s.life = { mode: "normal", why: "", reactor: true, reactors: 1, fuel: .58, fuelMin: 418, hatch: false, wear: .52, fireAt: .4, fires: [], air: true, oxy: true, co2: true, leaks: 1, o2: .88, o2Min: 79, o2Why: "Une paroi fuit", rooms: 52, starved: 0,
    water: 189000, waterCap: 256000, waterMin: 398, ergol: 41000, ergolCap: 64000, am: 14.5, amCap: 30, n2: .91, frozen: false, played: 5400,
    machines: [["Réacteur à fusion", 20, "marche"], ["Électrolyseur industriel", 60, "marche"], ["Recycleur atmosphérique", 70, "marche"], ["Générateur de gravité central", 90, "marche"], ["Climatisation centrale", 110, "marche"], ["Moteur de saut", 120, "marche"], ["Condenseur de matière noire", 130, "arret"], ["Unité d’ergol cryogénique", 135, "marche"], ["Craqueur d’ammoniac", 140, "panne"], ["Cuve à biomasse", 150, "marche"], ["Compacteur de déchets", 155, "arret"], ["Banc de batteries", 160, "marche"], ["Projecteur de champ de force", 170, "eteinte"]].map(([name, x, st], i) => ({ id: "minecraft:overworld|" + x + "|120|40", name, room: mroom(i), st })) };
  s.damage = [{ id: "minecraft:overworld|140|120|40", label: "Craqueur d’ammoniac", kind: "panne", kindName: "Panne", cause: "panne soudaine", room: mroom(8), since: now - 900000, repair: 40, fault: "f3", x: 140, y: 120, z: 40 },
    { id: "minecraft:overworld|96|70|188", label: "Coque", kind: "hull", kindName: "Dommage de coque", cause: "micrométéorite", room: "RB-4", since: now - 420000, repair: 0, fault: "f2", x: 96, y: 70, z: 188 }];
  s.power.events = [{ t: now - 240000, text: "Trappes extérieures fermées : combustible à 58 %." }, { t: now - 3600000, text: "Craqueur d’ammoniac en panne." }];
  s.airlocks.list = [{ id: "SAS-1A2B3", phase: "idle", side: "in", kpa: 101.2, locked: false, restricted: true, doors: 2, vents: 2, deck: "P5", x: 520, z: 150 },
    { id: "SAS-4C5D6", phase: "to_outside", side: "in", kpa: 38.4, locked: false, restricted: false, doors: 2, vents: 1, deck: "RB", x: 100, z: 188 }];
  /* Bibliothèque et Abysse de démonstration */
  const kb = kbState(s), dw = dwState(s); dw.salt = "demo42";
  const art = (author, title, cat, level, body, dt) => kb.articles.push({ id: "K" + (kb.seq++), author, authorName: (s.people[author] || {}).name || "?", title, cat, level, body, t: now - dt, created: now - dt });
  art("p-vasseur", "Avant d’ouvrir les trappes extérieures", "procedure", 0, "# Avant d’ouvrir\n\nLe combustible remonte tout seul, mais le réacteur est exposé.\n\n- Un technicien au réacteur, trousse à outils et pièces de rechange en main\n- Un autre près d’un compteur, pour réarmer si les plombs sautent\n- La sécurité prévenue : toutes les portes peuvent s’ouvrir d’un coup\n\nRefermer dès que le niveau suffit : un plein complet n’est pas obligatoire.", 86400000);
  art("p-okafor", "Échantillons de spores — Trappist-1e", "recherche", 5, "Les spores grises prélevées sur la face jour germent en milieu humide à 30 °C. **Ne jamais ouvrir l’échantillon hors de la boîte à gants.**", 3600000);
  art("p-ek", "Choses à ne pas oublier", "note", KB_PRIVATE, "- rendre la clé à molette à Vasseur\n- ne PLUS jamais toucher au compteur de l’atelier", 1800000);
  const post = (aid, text, dt, parent) => { const p = { id: "D" + (dw.seq++), t: now - dt, aid, alias: dwAlias(s, aid), text, img: null, parent }; dw.posts.push(p); return p.id; };
  const t1 = post("p-ivo", "Quelqu’un sait pourquoi la soute 3 est fermée depuis deux jours ? Les rondes de sécurité y passent toutes les heures.", 5400000, null);
  post("p-mbaye", "Ils déplacent des caisses la nuit. Pas marquées. J’ai vu passer un chariot vers le hangar.", 5000000, t1);
  post("p-ek", "Vends 4 rations de café véritable contre une carte d’accès niveau 3. Pas de questions.", 2600000, null);
  dw.posts.sort((a, b) => b.t - a.t);
  // Caméras de démonstration (une par grande salle).
  s.cameras = {};
  Object.values(s.rooms).filter(r => r.kind === "room" && !/Coursive|Cabine/.test(r.name)).slice(0, 12).forEach((r, i) => {
    const id = "CAM-" + String(101 + i); s.cameras[id] = { id, name: r.name, room: r.id, yaw: 0, pitch: -15, fov: 70 };
  });
  return s;
}
