/* =====================================================================
   MERIDIAN · moteur commun
   Partagé à l'identique par le Worker (autorité) et la console (mode démo).
   Aucune dépendance. Toutes les fonctions qui modifient l'état le font en
   place et renvoient les commandes à transmettre au mod.
   ===================================================================== */

import NAV_JSON from "./nav-default.json";
import MALADIES_JSON from "./maladies.json";

export const PROTOCOL_VERSION = 1;
export const EJECT_COUNTDOWN_MS = 15000;
/* Éjection d'une pièce : deux codes personnels d'officiers de niveau ≥ 6, saisis depuis un terminal de la passerelle. */
export const OFFICER_LEVEL = 6;
export const EJECT_SEQUENCE_S = 32;   // alarme et évacuation, fermeture puis scellage des portes, détachement (côté mod)
export const EJECT_DRIFT_MIN = 25;
export const secGone = (s) => !!s && (s.state === "ejected" || s.state === "drifting");
function newOfficerCode(state) {
  const used = new Set(Object.values(state.officerCodes || {}));
  let c; do { c = String(100000 + Math.floor(Math.random() * 900000)); } while (used.has(c));
  return c;
}
/* Chaque officier (niveau ≥ 6, hors démo) reçoit un code à six chiffres qui lui est propre ; il le perd s'il descend. */
export function ensureOfficerCodes(state) {
  if (!state.officerCodes) state.officerCodes = {};
  const codes = state.officerCodes;
  for (const p of Object.values(state.people)) {
    const off = (p.level | 0) >= OFFICER_LEVEL && p.id !== "admin" && p.id !== "display";
    if (off && !codes[p.id]) codes[p.id] = newOfficerCode(state);
    if (!off && codes[p.id]) delete codes[p.id];
  }
  for (const id of Object.keys(codes)) if (!state.people[id]) delete codes[id];
}
function officerByCode(state, code) {
  const c = String(code || "").replace(/\D/g, "");
  if (c.length !== 6) return null;
  const id = Object.keys(state.officerCodes || {}).find(k => state.officerCodes[k] === c);
  const p = id && state.people[id];
  return p && (p.level | 0) >= OFFICER_LEVEL ? p : null;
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
  home: "Accueil", overview: "Vue d’ensemble", alerts: "Alertes", plan: "Plan du vaisseau", atmos: "Air",
  doors: "Portes et accès", crew: "Équipage", procs: "Procédures", starmap: "Carte stellaire",
  galaxy: "Carte interstellaire", vue3d: "Vue 3D", chat: "Discussion", log: "Journal", structure: "Structure", screens: "Écrans", pa: "Diffusion", craft: "Fabrication", branding: "Identité visuelle", admin: "Ordinateur de bord",
  energy: "Électricité", networks: "Réseaux", medical: "Médical", diseases: "Maladies", bord: "Vie de bord", stocks: "Réserves et soute", cameras: "Caméras", avaries: "Avaries", orga: "Ressources orga"
};
/* Pages réservées au poste admin. */
export const ADMIN_PAGES = ["admin", "screens", "craft", "branding", "diseases", "orga"];

/* action : [libellé, niveau minimum par défaut, page qui porte l'action] */
export const ACTIONS = {
  "door.remote":    ["Ouvrir ou fermer une porte à distance", 3, "doors"],
  "door.lock":      ["Verrouiller une porte", 3, "doors"],
  "door.lockdown":  ["Sceller une porte (confinement)", 5, "doors"],
  "access.edit":    ["Modifier les règles d’accès", 5, "doors"],
  "valve.set":      ["Manœuvrer une vanne", 4, "atmos"],
  "room.pressurize":["Pressuriser une pièce", 3, "atmos"],
  "room.suppress":  ["Déclencher l’extinction à l’azote d’une pièce", 3, "atmos"],
  "room.vent":      ["Vider l’air d’une pièce", 5, "atmos"],
  "room.alarm":     ["Alarme de pièce", 2, "plan"],
  "deck.act":       ["Agir sur un pont ou une section d’anneau entière", 5, "plan"],
  "alarm.general":  ["Alerte générale", 5, "overview"],
  "alarm.ack":      ["Acquitter une alarme", 3, "log"],
  "proc.eject":     ["Saisir un code d’officier pour éjecter une pièce (terminal de passerelle)", 0, "procs"],
  "crew.vitals":    ["Voir la santé et la position", 3, "crew"],
  "grades.edit":    ["Créer et organiser les grades", 6, "crew"],
  "crew.assign":    ["Affecter le personnel", 5, "crew"],
  "structure.edit": ["Nommer ponts, pièces et sections", 5, "structure"],
  "perms.edit":     ["Changer les niveaux requis", 7, "structure"],
  "announce":       ["Annonce générale", 6, "overview"],
  "pa.play":        ["Diffuser un signal (quart, début/fin de communication)", 4, "pa"],
  "nav.jump":       ["Lancer un saut hyperespace", 6, "galaxy"],
  "comlink.rename": ["Renommer une liaison com (navette)", 4, "starmap"],
  "power.breaker":  ["Réarmer ou ouvrir les plombs (pièce, pont)", 4, "energy"],
  "power.device":   ["Éteindre ou rallumer un appareil à distance", 4, "energy"],
  "power.room":     ["Couper le courant d’une pièce entière", 4, "networks"],
  "air.vent":       ["Fermer les grilles d’aération d’une pièce (couper l’air)", 4, "networks"],
  "air.mode":       ["Régler les bouches d’une pièce (normal, pause, vidage, remplissage)", 4, "atmos"],
  "power.reactor":  ["Régler la puissance du réacteur", 5, "energy"],
  "power.system":   ["Couper ou rétablir un système électrique (priorités)", 4, "energy"],
  "thermal.set":    ["Régler la consigne de température d’une pièce", 3, "atmos"],
  "airlock.cycle":  ["Faire cycler un sas à distance", 3, "doors"],
  "airlock.lock":   ["Verrouiller un sas ou le réserver aux autorisés", 4, "doors"],
  "med.view":       ["Consulter les dossiers médicaux", 3, "medical"],
  "med.order":      ["Ordonner un traitement ou lever une quarantaine (site)", 6, "medical"],
  "kb.write":       ["Publier un document dans la bibliothèque (au-delà de ses notes)", 2, "overview"],
  "kb.procedure":   ["Publier une procédure technique (lisible par tous)", 3, "overview"],
  "kb.pathology":   ["Publier une fiche de pathologie", 4, "overview"],
  "info.general":   ["Publier sur le canal général (passerelle)", 5, "bord"],
  "damage.view":    ["Consulter les avaries et leur emplacement", 2, "avaries"],
  "cam.view":       ["Consulter les caméras de surveillance", 3, "cameras"],
  "cam.move":       ["Orienter les caméras", 3, "cameras"],
  "cam.screen":     ["Afficher une caméra sur un écran", 3, "cameras"],
  "info.crew":      ["Publier sur le canal de l’équipage", 4, "bord"],
  "mobilize":       ["Mobiliser par alerte de puce", 6, "bord"],
  "schedule.edit":  ["Régler le déroulé de session et l’ambiance lumineuse", 6, "bord"],
  "switchboard":    ["Tenir le standard des appels de puce", 3, "bord"],
  "vote.create":    ["Ouvrir un vote ou un sondage (puce)", 4, "bord"]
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
export const KB_CATS = { note: "Note", recherche: "Recherche", pathologie: "Pathologie", procedure: "Procédure technique", rapport: "Rapport" };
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
  ingenieur: ["overview", "avaries", "energy", "networks", "atmos", "plan", "procs", "alerts", "log"],
  medecin: ["overview", "medical", "crew", "plan", "alerts", "log"],
  pilote: ["overview", "starmap", "galaxy", "vue3d", "alerts", "log"],
  securite: ["overview", "cameras", "doors", "crew", "plan", "alerts", "log"],
  chercheur: ["overview", "medical", "starmap", "galaxy", "log"],
  commandement: ["overview", "avaries", "bord", "stocks", "alerts", "plan", "vue3d", "atmos", "energy", "networks", "doors", "crew", "medical", "procs", "pa", "starmap", "galaxy", "log", "structure"],
  logistique: ["overview", "stocks", "plan", "networks", "energy", "log"],
  communications: ["overview", "bord", "pa", "alerts", "starmap", "log"],
  agronome: ["overview", "atmos", "networks", "log"]
};
/* Postes du bord : une section de la console par poste, avec les pages qui lui servent. « commun » = tout le monde. */
export const POSTES = [
  ["commun", "Pour tous", ["home", "overview", "alerts", "plan", "chat", "procs", "bord", "log"]],
  ["commandement", "Commandement", ["crew", "pa", "avaries", "stocks", "doors", "galaxy", "energy", "structure"]],
  ["ingenieur", "Ingénierie", ["energy", "networks", "atmos", "avaries", "vue3d", "stocks"]],
  ["medecin", "Médical", ["medical", "crew", "atmos"]],
  ["pilote", "Pilotage et navigation", ["galaxy", "starmap", "vue3d"]],
  ["securite", "Sécurité", ["cameras", "doors", "crew", "avaries"]],
  ["chercheur", "Recherche", ["medical", "starmap", "galaxy"]],
  ["logistique", "Logistique", ["stocks", "networks", "energy"]],
  ["communications", "Communications", ["pa", "bord", "starmap"]],
  ["agronome", "Agronomie", ["atmos", "networks", "stocks"]],
  ["admin", "Poste admin", ["admin", "screens", "craft", "branding", "diseases", "structure"]],
  ["orga", "Ressources admin orga", ["orga"]]
];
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

/* Maladies par défaut (l'admin les modifie dans la page « Maladies »). */
export const SYMPTOMS = { toux: "Toux", fievre: "Fièvre", fatigue: "Fatigue", faiblesse: "Faiblesse musculaire", nausee: "Nausées", vertiges: "Vertiges",
  hemorragie: "Hémorragies", douleur: "Douleurs", hallucinations: "Hallucinations", dyspnee: "Essoufflement", eruption: "Éruption cutanée",
  frissons: "Frissons", somnolence: "Somnolence", crampes: "Crampes", acouphenes: "Bourdonnements d’oreille", luminescence: "Peau luminescente", rouille: "Peau qui se métallise", euphorie: "Euphorie", cecite: "Vue voilée", faim: "Faim insatiable", mort: "Défaillance (mortelle au terme du stade)" };
export const diseasesDefault = () => JSON.parse(JSON.stringify(MALADIES_JSON));
function cleanDisease(d) {
  const num = (v, a, b, def) => { v = +v; return isNaN(v) ? def : Math.max(a, Math.min(b, v)); };
  const out = { name: clean(d.name, 60) || "Maladie", bord: clean(d.bord || "", 20), pathogen: ["virus", "bactérie", "champignon", "parasite", "prion", "nanite"].includes(d.pathogen) ? d.pathogen : "virus",
    morphology: clean(d.morphology || "", 200), description: clean(d.description || "", 300),
    planets: (Array.isArray(d.planets) ? d.planets : []).map(x => clean(String(x), 40)).filter(Boolean).slice(0, 20),
    wound: num(d.wound, 0, 1, 0.1), air: num(d.air, 0, 1, 0.02), contact: num(d.contact, 0, 2, 1), lethal: !!d.lethal, cure: num(d.cure, 20, 36000, 300) | 0,
    stages: (Array.isArray(d.stages) ? d.stages : []).slice(0, 10).map(st => ({ name: clean(st.name || "", 40), duration: num(st.duration, 20, 86400, 600) | 0,
      symptoms: (st.symptoms || []).filter(x => SYMPTOMS[x]), contagion: num(st.contagion, 0, 1, 0) })) };
  if (!out.stages.length) out.stages.push({ name: "Stade 1", duration: 600, symptoms: [], contagion: 0 });
  return out;
}
/* Réseaux : état propre au site (consignes, calibres, sas) — la télémétrie arrive à part. */
export function netState(state) {
  if (!state.power) state.power = { ratings: {}, telem: null, events: [] };
  if (!Array.isArray(state.power.roomsOff)) state.power.roomsOff = [];
  if (!state.thermal) state.thermal = {};
  if (!state.airlocks) state.airlocks = { cfg: {}, list: [] };
  if (!state.diseases) state.diseases = diseasesDefault();
  if (!state.dzv) { state.diseases = { ...diseasesDefault(), ...state.diseases }; state.dzv = 2; }   // maladies intégrées ajoutées le 24/12/2026
  return state;
}
export const defaultPerms = () => Object.fromEntries(Object.entries(ACTIONS).map(([k, v]) => [k, v[1]]));

/* Catalogue des avaries (poste admin uniquement). target : room | section | door | ship */
export const FAULTS = [
  ["Énergie", [
    ["power.surge", "Surtension", "room", "Court-circuit sur une machine de la pièce : le plomb saute, pièces de rechange requises"],
    ["reactor.heat", "Réacteur en surchauffe", "ship", "La température monte et la puissance baisse. Ouvrir au moins deux des quatre vannes de purge autour de la dalle (clic droit maintenu, elles se referment au bout de 50 s). Sans purge : rupture et incendie après six minutes"],
    ["power.breaker", "Plomb de pièce qui saute", "room", "Le plomb du compteur de la pièce saute sans surcharge : à réarmer"],
    ["power.deck", "Plomb de pont qui saute", "room", "Le plomb du pont de cette pièce saute : tout le pont passe en survie jusqu’au réarmement"],
    ["power.fire", "Incendie électrique", "room", "Un compteur prend feu dans la pièce : éteindre, puis réparer le compteur (trousse + pièces)"],
    ["machine.short", "Court-circuit d’une machine", "room", "Une machine de la pièce fait sauter son plomb en boucle, étincelles, risque d’incendie"],
    ["machine.fail", "Panne d’une machine", "room", "Une machine de la pièce s’arrête, réparation à la trousse à outils"]]],
  ["Coque et structure", [
    ["hull.breach", "Brèche", "room", "Un bloc de paroi donnant sur le vide est arraché : décompression. Reboucher le trou, puis repressuriser"],
    ["hull.crack", "Fuite de coque", "room", "Trou visible dans une paroi, l’air fuit vers l’extérieur (aussi au hasard) ; colmatage à la trousse (1 lot de pièces)"],
    ["struct.beam", "Structure endommagée", "room", "Panneau extérieur à réparer en EVA ; des fissures apparaissent autour en attendant"],
    ["airlock.open", "Sas mal verrouillé", "door", "Le verrou lâche : la porte s’ouvre seule par à-coups, alarme et risque de décompression. La sceller en attendant, puis resserrer à la trousse (accroupi, 3 passes, 1 lot de pièces)"]]],
  ["Support vie", [
    ["o2.drop", "Chute d’oxygène", "room", "CO₂ qui monte, cuves à réparer"],
    ["vent.fail", "Ventilation en panne", "room", "Les bouches de la pièce restent fermées : l’air ne se renouvelle plus, le CO₂ monte. Bouche qui fume à réparer à la trousse (1 lot de pièces)"],
    ["vent.foul", "Ventilation encrassée", "room", "La bouche rejette de l’air vicié : l’O₂ baisse, le CO₂ monte en quelques minutes. Filtre à changer à la trousse (1 lot de pièces)"],
    ["pipe.leak", "Fuite de conduite", "room", "Un tuyau de gaz qui longe la pièce se vide dedans (ou dans le vide)"],
    ["fire", "Incendie", "room", "Allume 3 foyers : extincteur, diffuseur à l’azote ou vider l’air"],
    ["gravity.fault", "Gravité déréglée", "room", "Varie au hasard entre 0 et 3 g, avec des pics très brefs à 4 g"],
    ["gravity.off", "Gravité coupée", "room", "Plus de gravité du tout dans la pièce"]]],
  ["Propulsion et navigation", [
    ["fuel.leak", "Fuite de carburant", "ship", "Une cuve de matière noire fuit : le compteur baisse sans cause visible. Trouver la cuve qui siffle, réparer à la trousse"],
    ["engine.damage", "Moteur endommagé", "ship", "Panneau extérieur près du moteur à réparer en EVA ; saut impossible d’ici là"],
    ["sensor.lie", "Capteur menteur", "room", "Valeurs fausses affichées sur la console"]]],
  ["Informatique", [
    ["perms.corrupt", "Permissions corrompues", "door", "Badges refusés sur cette porte"],
    ["alarm.false", "Fausse alarme", "room", "Alarme sans cause réelle"],
    ["computer.reboot", "Ordinateur de bord hors de contrôle", "ship", "À jouer par l’ordinateur de bord. L’équipage peut l’éteindre en retirant les six modules de son noyau (bloc « Noyau A.T.L.A.S. ») : il lui reste alors 3 minutes, puis consoles muettes et portes en manuel pendant le redémarrage"]]],
  ["Communications", [
    ["comms.jam", "Brouillage réseau", "ship", "Appels hachés, coupés, un appel sur deux n’aboutit pas. Aussi provoqué par un boîtier d’intrusion (repéré au bout d’une minute)"],
    ["comms.down", "Panne réseau", "ship", "Plus aucun appel ni communication de puce possible"],
    ["comms.anomaly", "Anomalie réseau", "ship", "Les appels se mélangent : mauvais correspondant, conversations entendues par d’autres"],
    ["comms.shuttle", "Perte de liaison navette", "ship", "Plus d’appel avec les équipages hors du vaisseau (navettes, autres planètes)"]]],
  ["Anneaux", [
    ["ring.hull", "Dommage à la coque", "room", "Paroi enfoncée sur trois blocs, forte fuite. Module de coque à fabriquer à l’atelier, posé à la trousse. Laissée neuf minutes, elle cède et devient une brèche"],
    ["ring.crack", "Fissure d’anneau", "room", "Panneau extérieur de l’anneau à réparer en EVA ; fissures en attendant"],
    ["ring.mount", "Fixation d’anneau endommagée", "room", "Panneau extérieur à réparer en EVA ; gravité instable autour"]]],
  ["Santé", [
    ["bio.pathogen", "Virus à bord", "room", "La première personne présente ou qui entre dans la pièce contracte un virus, qui passe ensuite de l’un à l’autre. Isoler, analyser au laboratoire, soigner"]]]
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
    decks: [], rooms: {}, doors: {}, valves: {}, sections: {}, terminals: {},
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
/* Durée d'un saut (s). Pensée pour un événement en sessions de 3 h 30 : un saut de 10 al dure environ 25 min,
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
/* Ce que l'on sait d'un système : tout de ceux où l'on est passé, de leurs voisins et de ceux qu'une sonde a relevés ; des autres, le nom et le nombre de mondes. */
export function navKnown(nav, id) {
  const cat = nav.catalog, vu = [nav.system, ...(nav.visited || [])];
  return !(cat.routes || []).length || vu.includes(id) || (nav.probed || []).includes(id) || vu.some(v => navNeighbours(cat, v).includes(id)) || !navNeighbours(cat, id).length;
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
  for (const k of ["visited", "probed"]) if (Array.isArray(m[k])) n[k] = m[k].slice(0, 200).map(x => String(x).slice(0, 60));
  if (n.system && !(n.visited || (n.visited = [])).includes(n.system)) n.visited.push(n.system);
  if (m.analyses && typeof m.analyses === "object") n.analyses = Object.fromEntries(Object.entries(m.analyses).slice(0, 300).map(([k, v]) => [clean(k, 60), clean(v, 60)]));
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
    info: (p.info || []).filter(i => i && (i.k || i.v)).slice(0, 30).map(i => ({ k: clean(i.k, 40), v: clean(i.v, 200), show: i.show !== false, ...(i.sol ? { sol: true } : {}) }))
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
  if (mode === "page") { out.page = PAGES[c.page] && !ADMIN_PAGES.includes(c.page) ? c.page : "overview"; out.level = Math.max(0, Math.min(7, c.level | 0)); if (c.uuid) out.uuid = clean(c.uuid, 64); if (c.mirror) out.mirror = clean(String(c.mirror), 24); }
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
  if (cfg.mode === "page" && !v.me.pages.includes(cfg.page)) Object.assign(cfg, { mode: "status", denied: true });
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
    power: { sections, roomsOff: state.power.roomsOff }, thermal: state.thermal, airlocks: state.airlocks.cfg, diseases: { defs: state.diseases }, chip: compileChip(state) };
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
   Le mod compte les coffres et réservoirs du vaisseau. Les objets (vivres, médical, pièces) peuvent être mal comptés :
   une erreur apparaît de temps en temps et reste jusqu’au recompte d’un magasinier ou du chef de soute. Les réservoirs
   (eau, ergols, O₂, matière noire) sont jaugés : jamais d’erreur. */
export const INV_RES = {
  food: ["Vivres", "pts", true], meds: ["Fournitures médicales", "u.", true], parts: ["Pièces de rechange", "u.", true],
  water: ["Eau", "m³", false], fuel: ["Ergols (carburant)", "m³", false], o2: ["Oxygène en cuves", "kg", false], am: ["Matière noire", "g", false]
};
export const INV_REF = { food: 4000, meds: 80, parts: 300, water: 256, fuel: 64, o2: 600, am: 100 };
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
  ["Équipage", "Communications et drones", "Officier comms (standard)", 4, "", "enseigne qm", "communications", "Standard, annonces, canaux, brouillage", "Retarder ou couper un canal"],
  ["Équipage", "Communications et drones", "Technicien réseau", 2, "", "qm", "communications", "Site de contrôle, journaux, pannes", "Détecter un piratage"],
  ["Équipage", "Communications et drones", "Opérateur de drone", 4, "", "matelot", "communications", "Piloter 2 drones chacun", "Reconfigurer un drone"],
  ["Équipage", "Ingénierie et techniciens", "Ingénieur énergie", 2, "", "enseigne", "ingenieur", "Répartir la puissance", "Délester une section"],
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
  ["Équipage", "Personnel de bord", "Médecin de bord", 2, "", "enseigne qm", "medecin_bord", "Soigner l’équipage, aptitudes au service et aux EVA", "Déclarer un membre inapte"],
  ["Équipage", "Personnel de bord", "Accueil et assistance des voyageurs", 4, "", "matelot", "accueil", "Accueillir, guider, guichet des requêtes", "Médiation, accompagner une évacuation"],
  ["Armée", "État-major", "Commandant de l’armée", 1, "", "commandant_armee", "armee_officier", "Commander, siéger au Conseil", "Proposer l’état d’alerte"],
  ["Armée", "État-major", "Officier de quart", 2, "", "capitaine_armee", "armee_officier", "Répartir les gardes, rapport de relève", "Donner le 2e code d’armurerie"],
  ["Armée", "Défense du vaisseau", "Garde de l’armurerie et des points sensibles", 12, "", "souslt sergent caporal soldat", "armee", "Armurerie à 2 codes, réacteur, hangar", "Refuser une sortie d’armes"],
  ["Armée", "Défense du vaisseau", "Armurier, logistique militaire", 6, "", "adjudant soldat", "armee", "Entretenir armes, munitions, inventaire", "Signaler un manque"],
  ["Armée", "Opérations extérieures", "Éclaireur de surface", 10, "", "sergent caporal soldat", "armee", "Sécuriser les sites, escorter les missions", "Poser des balises"],
  ["Armée", "Opérations extérieures", "Section d’intervention (Callisto)", 10, "", "souslt sergent soldat", "armee", "Embarquer, évacuer, escorter", "Renforcer une section en crise"],
  ["Armée", "Opérations extérieures", "Démineur, pyrotechnicien", 4, "", "sergent soldat", "armee", "Charges de largage, engins piégés", "Désamorcer un engin"],
  ["Travailleurs", "Santé", "Médecin", 4, "", "chef_travailleur travailleur", "medecin", "Soigner, dossiers, aptitudes", "Décréter une quarantaine"],
  ["Travailleurs", "Santé", "Infirmier", 4, "", "travailleur", "infirmier", "Soins, triage en incident", "Suivre les malades"],
  ["Travailleurs", "Secours", "Pompier-secouriste", 10, "", "chef_travailleur travailleur", "pompier", "Incendie, brèche, évacuation, premiers soins", "Assister les techniciens"],
  ["Travailleurs", "Agriculture et cuisine", "Agronome", 2, "jour", "chef_travailleur travailleur", "agronome", "Sols, eau, contamination", "Tester des cultures"],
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
export function scheduleDefault() { return { tz: "Europe/Paris", slots: [["briefing", "19:00"], ["jour", "19:10"], ["releve", "20:30"], ["nuit", "20:45"], ["rapport", "22:20"], ["hors", "22:30"]], force: null, cycle: 30 }; }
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
   doors:[{id,name,deck,x,z,rooms:[a,b],size,airtight}], valves:[{id,name,room,kind}],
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

  const valves = {};
  for (const v of s.valves || []) {
    const old = state.valves[v.id];
    valves[v.id] = { id: v.id, name: (old && old.named) ? old.name : (v.name || v.id), named: !!(old && old.named), room: v.room, kind: v.kind || "gas", open: old ? old.open : !!v.open };
  }
  state.valves = valves;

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
/* Changement de poste décidé en jeu (offre acceptée, mutation, renvoi, démission) d'après le fichier des métiers
   du serveur : métier, niveau, étiquettes du métier, équipe de quart. */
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
  log(state, clean(m.by || "SYSTÈME", 40), job ? (before ? `mute ${p.name} : ${before} → ${job}.` : `embauche ${p.name} : ${job}.`) : `retire ${p.name} de son poste (${before || "aucun"}).`, "crew", now);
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
    if (prevMode && prevMode !== m.power.mode && m.power.mode !== "normal") log(state, "RÉSEAU", `Alimentation : ${m.power.mode}.`, "crit", now);
  }
  if (m.networks) state.networks = m.networks;
  if (m.air && typeof m.air === "object") state.airVents = m.air;
  if (m.life && typeof m.life === "object") state.life = m.life;
  if (typeof m.scorch === "number") state.scorch = m.scorch;
  if (m.comms && typeof m.comms === "object") state.comms = m.comms;
  if (m.airlocks) state.airlocks.list = m.airlocks;
  /* Détecteur incendie : l'alarme de toute la section (ou de la pièce seule) se déclenche, l'alerte apparaît à la passerelle. */
  for (const r of fired) {
    const sec = r.section && state.sections[r.section];
    const zone = sec ? Object.values(state.rooms).filter(x => x.section === sec.id) : [r];
    for (const x of zone) if (!x.alarm) { x.alarm = true; x.alarmBy = "fire"; cmds.push({ type: "alarm.set", room: x.id, on: true, level: "4" }); }
    state.acks = state.acks.filter(k => k !== "fire:" + r.id);
    log(state, "A.T.L.A.S.", `Détecteur incendie : ${r.name}. Alarme ${sec ? "de la section " + sec.name : "de la pièce"} déclenchée.`, "crit", now);
  }
  if (fired.length) cmds.push(paStateCmd(state));
  intrusionCheck(state, now);
  return cmds;
}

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
  const person = (id) => { const p = state.people[id]; if (!p) throw new Error("Personne inconnue."); return p; };
  const L = (t, k) => log(state, who, t, k, now);
  /* Code d'officier saisi à un terminal de la passerelle : 5 erreurs bloquent le terminal une minute. */
  const ejectCode = (code) => {
    if (!actor.admin && !isBridgeTerm(state, term)) throw new Error("Les codes d’éjection se saisissent depuis un terminal de la passerelle.");
    ensureOfficerCodes(state);
    if (!state.codeFails) state.codeFails = {};
    const key = term || actor.id, f = state.codeFails[key] || { n: 0, until: 0 };
    if (f.until > now) throw new Error(`Terminal verrouillé après trop de codes erronés : réessayez dans ${Math.ceil((f.until - now) / 1000)} s.`);
    const o = officerByCode(state, code);
    if (!o) {
      f.n++; if (f.n >= 5) { f.n = 0; f.until = now + 60000; }
      state.codeFails[key] = f;
      log(state, "A.T.L.A.S.", `Code d’éjection erroné saisi par ${who}${term && state.terminals[term] ? " au terminal " + state.terminals[term].name : ""}.`, "crit", now);
      throw new Error("Code d’officier invalide.");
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
      case "valve.set": {
        need("valve.set"); const v = state.valves[a.valve]; if (!v) throw new Error("Vanne inconnue."); room(v.room);
        v.open = !!a.open; cmds.push({ type: "valve.set", valve: v.id, open: v.open });
        L(`${v.open ? "ouvre" : "ferme"} la vanne ${v.name} (${state.rooms[v.room].name}).`, "atmos"); break;
      }
      case "room.pressurize": { need("room.pressurize"); const r = room(a.room); r.mode = "pressurize"; r.modeForce = !!actor.admin; cmds.push({ type: "room.pressurize", room: r.id, force: !!actor.admin }); L(actor.admin ? `remplit d’air ${r.name}.` : `lance le remplissage rapide de ${r.name} depuis les réserves.`, "atmos"); break; }
      case "room.vent": { need("room.vent"); const r = room(a.room); r.mode = "vent"; cmds.push({ type: "room.vent", room: r.id }); L(`lance le vidage de l’air de ${r.name}.`, "crit"); break; }
      case "room.suppress": { need("room.suppress"); const r = room(a.room); r.suppressUntil = now + 60000; cmds.push({ type: "room.suppress", room: r.id }); L(`déclenche l’extinction à l’azote de ${r.name}.`, "atmos"); break; }
      case "room.stop": { const r = room(a.room); need(r.mode === "vent" ? "room.vent" : "room.pressurize"); r.mode = null; cmds.push({ type: "room.stop", room: r.id }); L(`arrête le cycle d’air de ${r.name}.`, "atmos"); break; }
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
          else if (cat === "pathologie") need("kb.pathology");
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
        for (const r of list) { cmds.push({ type: "air.mode", room: r.id, mode }); state.airVents[r.id].mode = mode; }
        L(`met les bouches de ${list.length} pièce(s) du pont ${a.deck} en mode ${{ normal: "normal", pause: "pause", fill: "remplissage rapide" }[mode]}.`, "atmos"); break;
      }
      case "air.mode": {
        need("air.mode"); const r = room(a.room); const mode = String(a.mode || "");
        if (!["normal", "pause", "drain", "fill"].includes(mode)) throw new Error("Mode de bouche inconnu.");
        if (mode === "drain" && !can(state, actor, "room.vent", term)) throw new Error("Vider une pièce demande l’autorisation « Vider l’air d’une pièce ».");
        cmds.push({ type: "air.mode", room: r.id, mode });
        if (state.airVents && state.airVents[r.id]) state.airVents[r.id].mode = mode;
        L(`met les bouches de ${r.name} en mode ${{ normal: "normal", pause: "pause", drain: "vidage", fill: "remplissage rapide" }[mode]}.`, mode === "drain" ? "crit" : "atmos"); break;
      }
      case "power.reactor": {
        need("power.reactor"); const v = Math.max(0, Math.min(1.2, +a.value || 0));
        cmds.push({ type: "power.reactor", value: v });
        if (state.life) state.life.reactor = v;
        L(`règle le réacteur à ${Math.round(v * 100)} %.`, v > 1 ? "crit" : "power"); break;
      }
      case "power.system": {
        need("power.system"); const id = String(a.system || ""); const on = !!a.on;
        if (id === "SURVIE" && !on) throw new Error("La survie ne se coupe pas.");
        cmds.push({ type: "power.system", system: id, on });
        if (state.life) for (const x of state.life.systems || []) if (x.id === id) x.off = !on;
        L(`${on ? "rétablit" : "coupe"} le système ${id.toLowerCase()}.`, "power"); break;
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
      case "disease.save": {
        if (!actor.admin) throw new Error("Réservé au poste admin."); netState(state);
        const id = (clean(a.id || "", 32).toLowerCase().replace(/[^a-z0-9_]/g, "_")) || "maladie_" + (state.seq++);
        state.diseases[id] = cleanDisease(a.def || {}); L(`enregistre la maladie « ${state.diseases[id].name} ».`, "struct"); break;
      }
      case "disease.delete": { if (!actor.admin) throw new Error("Réservé au poste admin."); netState(state); delete state.diseases[a.id]; L(`supprime la maladie ${clean(a.id, 32)}.`, "struct"); break; }
      case "disease.reset": { if (!actor.admin) throw new Error("Réservé au poste admin."); state.diseases = diseasesDefault(); L("rétablit les maladies par défaut.", "struct"); break; }
      case "disease.cure": case "disease.infect": {
        if (a.type === "disease.infect" ? !actor.admin : !(actor.admin || can(state, actor, "med.order", term))) throw new Error("Niveau insuffisant.");
        const p = person(a.person); cmds.push({ type: a.type, uuid: p.id, disease: a.disease || "" });
        L(`${a.type === "disease.cure" ? "guérit" : "contamine"} ${p.name}${a.disease && state.diseases && state.diseases[a.disease] ? " (" + state.diseases[a.disease].name + ")" : ""}.`, a.type === "disease.cure" ? "crew" : "crit"); break;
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
      case "alarm.ack": { need("alarm.ack"); if (!state.acks.includes(a.key)) state.acks.push(a.key); if (a.key.startsWith("dead:") && state.people[a.key.slice(5)]) state.people[a.key.slice(5)].vitals.reported = true; L(`acquitte une alarme.`, "alarm"); break; }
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
      case "officer.code.reset": {
        const p = person(a.person || actor.id);
        if (!actor.admin && p.id !== actor.id) throw new Error("Seul l’intéressé ou un administrateur peut changer ce code.");
        if ((p.level | 0) < OFFICER_LEVEL) throw new Error(`Seuls les officiers de niveau ${OFFICER_LEVEL} ou plus ont un code d’éjection.`);
        ensureOfficerCodes(state); state.officerCodes[p.id] = newOfficerCode(state);
        L(`renouvelle le code d’éjection de ${p.name}.`, "admin"); break;
      }
      /* Équipage */
      case "crew.assign": {
        need("crew.assign"); const p = person(a.person), f = a.fields || {};
        if (!actor.admin && p.id !== actor.id && levelOf(p) >= levelOf(actor)) throw new Error("Vous ne pouvez pas modifier un supérieur ou un égal.");
        if (f.level !== undefined) { const lv = Math.max(0, Math.min(7, f.level | 0)); if (!actor.admin && (lv >= levelOf(actor) || p.id === actor.id)) throw new Error("Niveau au-delà de vos droits."); p.level = lv; }
        for (const k of ["rank", "job", "role", "group", "team"]) if (f[k] !== undefined) p[k] = clean(f[k], 40);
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
            for (const r of rooms) { r.mode = "pressurize"; r.modeForce = !!actor.admin; cmds.push({ type: "room.pressurize", room: r.id, force: !!actor.admin }); }
            L(`lance la pressurisation de ${label} (${rooms.length} pièce(s)).`, "atmos"); break;
          case "vent":
            need("room.vent");
            for (const r of rooms) { r.mode = "vent"; cmds.push({ type: "room.vent", room: r.id }); }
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
        const target = a.target || { kind: "ship" };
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
          L(`règle ${grp && !ids.length ? "le groupe d’écrans « " + grp + " »" : ids.length + " écran(s)"} : ${SCREEN_MODES[cfg.mode].toLowerCase()}${cfg.page ? " · " + PAGES[cfg.page] : ""}.`, "admin");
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

/* Avarie réglée en jeu (réparée, purgée…) : la plus récente encore active de ce type est close. key : une ou plusieurs clés séparées par « | ». */
export function faultDone(state, m, now = Date.now()) {
  const keys = String(m.key || "").split("|"), act = state.faults.filter(f => f.active && keys.includes(f.key));
  const f = act.find(x => m.target && x.target && x.target.id === m.target) || (m.target ? null : act[0]);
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
  const d = f.target && f.target.kind === "door" ? state.doors[f.target.id] : null;
  if (r) {
    if (f.key === "fire") r.flags.fire = on;
    if (f.key === "hull.breach" || f.key === "ring.hull") r.flags.breach = on;
    if (f.key === "power.surge" || f.key === "power.breaker") r.env.power = !on;
    if (f.key === "alarm.false" && !f.silent) r.flags.alarm = on;
  }
  if (d && (f.key === "perms.corrupt")) d.broken = on;
  if (d && f.key === "airlock.open") { d.state.open = on; d.state.locked = false; }
}
function targetName(state, t) {
  if (!t || t.kind === "ship") return " sur tout le vaisseau";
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
  const valveOpen = (rid, kind) => { const v = Object.values(S.valves).filter(x => x.room === rid && x.kind === kind); return v.length ? v.some(x => x.open) : kind === "o2"; };
  for (const r of Object.values(S.rooms)) {
    const e = r.env, gone = roomStatus(S, r) === "gone";
    if (gone) { e.p = 0; e.o2 = 0; e.t = -120; continue; }
    const vent = r.mode === "vent" || valveOpen(r.id, "vent"), o2 = valveOpen(r.id, "o2");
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
    if (r.mode === "pressurize" && e.p >= 101) r.mode = null;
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
  if (!adm && !perms["med.view"]) pages = pages.filter(p => p !== "medical");
  if (!adm && !perms["power.breaker"] && !perms["power.device"]) pages = pages.filter(p => p !== "energy");
  if (actor && !pages.includes("chat")) pages.push("chat");
  if (actor) { pages = pages.filter(p => p !== "home"); pages.unshift("home"); }
  if (!adm && !perms["structure.edit"] && !perms["perms.edit"]) pages = pages.filter(p => p !== "structure");
  if (!adm && !perms["alarm.general"] && !perms["pa.play"]) pages = pages.filter(p => p !== "pa");
  v.alerts = computeAlerts(state, adm);
  if (!adm) {
    v.faults = []; v.computer = { refuse: state.computer.refuse, message: state.computer.refuse ? state.computer.message : "" };
    for (const sf of state.faults) if (sf.active && sf.silent && sf.key === "sensor.lie" && sf.target.kind === "room" && v.rooms[sf.target.id]) Object.assign(v.rooms[sf.target.id].env, { p: 101.3, o2: 20.9, t: 21 });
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
    if (!perms["med.view"]) for (const p of Object.values(v.people)) if (p.id !== (actor && actor.id) && p.vitals) { delete p.vitals.body; delete p.vitals.diseases; delete p.vitals.symptoms; delete p.vitals.blood; }
    for (const p of Object.values(v.people)) if (p.vitals) delete p.vitals.infections;   // vue admin seulement
    if (!perms["power.breaker"] && v.power && v.power.telem) v.power = { telem: { mode: v.power.telem.mode, prod: v.power.telem.prod, demand: v.power.telem.demand } };
    if (v.power && !perms["power.breaker"]) delete v.power.events;
    /* Les maladies ne sont connues de l’équipage qu’à travers la bibliothèque (fiches publiées) et les diagnostics. */
    delete v.diseases;
    for (const p of Object.values(v.people)) if (p.id !== (actor && actor.id) && p.vitals) delete p.vitals.known;
    v.chats = { [actor ? actor.id : "_"]: ((state.chats || {})[actor && actor.id] || []).map(m => ({ t: m.t, from: m.from, text: m.text })) };
    delete v.chatUnread;
    for (const p of Object.values(v.people)) { delete p.chip; delete p.carriedBy; delete p.notifyAi; }
    delete v.officerCodes; delete v.codeFails;
  }
  if (!(actor && (adm || actor.id === "display" || can(state, actor, "cam.view")))) delete v.cameras;
  /* Inventaire : chiffres comptés (avec erreurs) pour tous ; vrais chiffres et erreurs pour l’admin. */
  delete v.inv;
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
  for (const r of Object.values(s.rooms)) if (r.kind !== "corridor") {
    s.valves["v-" + r.id + "-o2"] = { id: "v-" + r.id + "-o2", name: "Arrivée O₂", room: r.id, kind: "o2", open: true };
    s.valves["v-" + r.id + "-vent"] = { id: "v-" + r.id + "-vent", name: "Purge extérieure", room: r.id, kind: "vent", open: false };
  }
  const byName = (n) => Object.values(s.rooms).find(r => r.name === n).id;
  const doorOf = (n) => Object.values(s.doors).find(d => d.rooms[0] === byName(n)).id;
  s.terminals = {
    "T-PASS": { id: "T-PASS", name: "Console passerelle", room: byName("Passerelle"), pages: Object.keys(PAGES).filter(k => k !== "admin"), bridge: true },
    "T-ING": { id: "T-ING", name: "Poste ingénierie", room: byName("Salle des machines"), pages: ["overview", "plan", "atmos", "procs", "log"] },
    "T-RH": { id: "T-RH", name: "Bureau RH", room: byName("Bureau RH"), pages: ["overview", "doors", "crew", "log", "structure"] },
    "T-CAB": { id: "T-CAB", name: "Borne publique pont 3", room: "P3-cor", pages: ["overview", "doors", "log"] }
  };
  const P = (id, name, level, job, group, team, extra = {}) => { s.people[id] = Object.assign({ id, name, level, rank: "", job, role: job, group, team, tags: [], online: true, demo: true, room: null, vitals: { alive: true, hp: 20, maxHp: 20, food: 18, o2: 100, temp: 37 } }, extra); };
  P("p-vasseur", "Cdt Vasseur", 7, "Capitaine", "Équipage", "jour", { rank: "Commandant", room: byName("Passerelle") });
  P("p-roux", "Ilyan Roux", 6, "Second", "Équipage", "nuit", { rank: "Lieutenant-commandant", room: byName("Quartiers du commandement") });
  P("p-okafor", "Dr Okafor", 5, "Responsable RH et accès", "Équipage", "jour", { rank: "Lieutenant", room: byName("Bureau RH") });
  P("p-fabre", "Lina Fabre", 5, "Chef de sécurité", "Équipage", "jour", { rank: "Lieutenant", room: byName("Poste de sécurité") });
  P("p-moreau", "M. Moreau", 4, "Ingénieur énergie", "Équipage", "nuit", { rank: "Enseigne", room: byName("Salle des machines") });
  P("p-lopes", "Ana Lopes", 3, "Pilote de navette", "Équipage", "jour", { room: byName("Hangar des navettes") });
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
    { id: "f3", key: "fuel.leak", target: { kind: "ship" }, silent: true, active: true, t: now - 900000 }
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
  L(180000, "SYSTÈME", "Détecteur incendie : Cuisine, pont 4.", "crit");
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

  /* Réseaux de démonstration : électricité (compteurs de pont et de pièce), conduites, grilles, sas, fiches médicales */
  netState(s);
  const brk = {}, devices = [], net = { decks: {} }, air = {};
  let prodW = 2.5e6, dem = 0;
  const hullDecks = s.decks.filter(d => d.kind === "hull");
  for (const dk of hullDecks) {
    const N = net.decks[dk.id] = { gas: [], water: [], panels: [], devices: [] };
    const did = "deck:" + dk.id; let dl = 0, vl = 0;
    const rooms = Object.values(s.rooms).filter(r => r.deck === dk.id && r.kind !== "corridor");
    const first = rooms[0] && rooms[0].rects[0];
    if (first) N.panels.push([first[0] + 2, first[1] + 2, did, 0]);
    rooms.forEach((r, i) => {
      const [x0, z0, x1, z1] = r.rects[0];
      const hasMeter = i % 2 === 0, key = "minecraft:overworld|" + Math.round(x0 + 4) + "|" + (dk.y0 + 2) + "|" + Math.round(z0 < 80 ? z1 - 3 : z0 + 3);
      const tripped = dk.id === "P4" && i === 2, rid = hasMeter ? "room:" + key : did;
      let rl = 0, rv = 0;
      ["Éclairage", "Four", "Poste de travail"].slice(0, 1 + i % 3).forEach((lab, k) => {
        const dx = Math.min(x1 - 3, x0 + 10 + k * 12), dz = (z0 + z1) / 2 + (k - 1) * 8;
        const id = "minecraft:overworld|" + Math.round(dx) + "|" + dk.y0 + "|" + Math.round(dz);
        const w = k === 1 ? 1800 : k === 2 ? 350 : 120, vital = k !== 1, on = !tripped || vital;
        N.devices.push([dx, dz, rid, on && !tripped ? 1 : 0, lab + " · " + r.name, id]);
        devices.push({ id, label: lab + " · " + r.name, w, f: tripped ? 0 : 1, vital, panel: rid, cut: false, room: r.id, deck: dk.id });
        if (!tripped) { rl += w; if (vital) rv += w; }
      });
      if (hasMeter) {
        const px = x0 + 4, pz = z0 < 80 ? z1 - 3 : z0 + 3;
        brk[rid] = { name: "Compteur " + r.name, kind: "room", load: rl, vitalLoad: rv, closed: !tripped, open: false, tripped, shed: false, reason: tripped ? "saut sans surcharge" : "", health: 100, parent: did, room: r.id, deck: dk.id };
        N.panels.push([px, pz, rid, tripped ? 1 : 0]);
      }
      dl += rl; vl += rv;
      air[r.id] = { vents: 2 };
    });
    brk[did] = { name: "Pont " + dk.name, kind: "deck", load: dl, vitalLoad: vl, closed: true, open: false, tripped: false, shed: false, reason: "", health: 100, deck: dk.id, meter: true };
    dem += dl;
    for (let x = 6; x < 554; x++) N.gas.push([x, 78, x < 280 ? 5 : 4, "AIR", 0, "minecraft:overworld|" + x + "|" + (dk.y0 + 3) + "|78"]);
    if (dk.id === "P6") for (let z = 79; z > 4; z--) N.gas.push([60, z, 2, "O2", 0, "minecraft:overworld|60|" + (dk.y0 + 3) + "|" + z]);
    if (dk.id === "P6") for (let z = 79; z > 4; z--) N.gas.push([200, z, 3, "H2", 0, "minecraft:overworld|200|" + (dk.y0 + 3) + "|" + z]);
  }
  const p6 = Object.keys(brk).find(k => brk[k].kind === "deck" && brk[k].deck === "P6") || Object.keys(brk)[0];
  devices.push({ id: "minecraft:overworld|60|120|20", label: "Électrolyseur industriel", w: 290000, f: 1, vital: true, panel: p6, cut: false, deck: "P6" });
  devices.push({ id: "minecraft:overworld|70|120|30", label: "Générateur de gravité central", w: 300000, f: 1, vital: true, panel: p6, cut: false, deck: "P6" });
  dem += 590000; if (brk[p6]) { brk[p6].load += 590000; brk[p6].vitalLoad += 590000; }
  const cutRoom = Object.values(s.rooms).find(r => r.deck === "P3" && r.kind !== "corridor");
  if (cutRoom) s.power.roomsOff = [cutRoom.id];
  const closedRoom = Object.values(s.rooms).find(r => r.deck === "P2" && r.kind !== "corridor");
  if (closedRoom) { air[closedRoom.id] = { vents: 2, closed: 2 }; s.airClosed = { [closedRoom.id]: true }; }
  if (s.rooms["RB-4"]) air["RB-4"] = { vents: 2, locked: 2 };
  s.airVents = air;
  s.scorch = 14;
  s.power.telem = { mode: "normal", prod: prodW, demand: dem, vital: Math.round(dem * .7), delivered: dem, battery: Math.max(0, prodW - dem) * .5, batteryJ: 5.3e8, batteryCapJ: 7.2e8, lights: 412, breakers: brk, devices, roomsOff: s.power.roomsOff, events: [] };
  s.life = { reactor: 1, reactors: 1, systems: [["SURVIE", "Survie", .7], ["PORTES", "Portes et sécurité", .08], ["ECLAIRAGE", "Éclairage", .06], ["MACHINES", "Machines", .1], ["CONFORT", "Confort", .06]].map(([id, label, f]) => ({ id, label, w: Math.round(dem * f), off: false, shed: false })),
    air: { O2: { mol: 31200, cap: 60000 }, N2: { mol: 142000, cap: 200000 }, H2: { mol: 16800, cap: 40000 }, CO2: { mol: 2300, cap: 20000 }, water: 168000000, waterCap: 256000000, rooms: 52, starved: 0, supplied: 0.4 } };
  s.power.events = [{ t: now - 240000, text: "Plomb du compteur sauté sans surcharge : à réarmer." }, { t: now - 3600000, text: "Réacteur à fusion : montée en puissance terminée (2,5 MW)." }];
  s.networks = net;
  s.airlocks.list = [{ id: "SAS-1A2B3", phase: "idle", side: "in", kpa: 101.2, locked: false, restricted: true, doors: 2, vents: 2, deck: "P5", x: 520, z: 150 },
    { id: "SAS-4C5D6", phase: "to_outside", side: "in", kpa: 38.4, locked: false, restricted: false, doors: 2, vents: 1, deck: "RB", x: 100, z: 188 }];
  const fresh = () => [8, 14, 7, 7, 8, 8].map(m => ({ hp: m, max: m, bleed: 0, fracture: false, splint: false }));
  for (const p of Object.values(s.people)) if (p.vitals) { p.vitals.body = fresh(); p.vitals.blood = 5000; p.vitals.symptoms = []; p.vitals.diseases = []; p.vitals.infections = []; }
  const ek = s.people["p-ek"].vitals; ek.body[4] = { hp: 2.5, max: 8, bleed: 1, fracture: true, splint: false }; ek.body[1].hp = 9; ek.blood = 3400; ek.temp = 35.8;
  const mb = s.people["p-mbaye"].vitals; mb.temp = 38.9; mb.symptoms = ["Fièvre", "Fatigue"]; mb.diseases = [{ id: "fievre_kepler", name: "Fièvre de Kepler", stage: 2, stages: 4, treated: false }]; mb.infections = [{ id: "fievre_kepler", stage: 2, diagnosed: true }];
  const lp = s.people["p-lopes"].vitals; lp.infections = [{ id: "toux_grise", stage: 1, diagnosed: false }];
  s.people["p-brenner"].vitals.body[3] = { hp: 5, max: 7, bleed: 0, fracture: true, splint: true };
  /* Bibliothèque et Abysse de démonstration */
  const kb = kbState(s), dw = dwState(s); dw.salt = "demo42";
  const art = (author, title, cat, level, body, dt) => kb.articles.push({ id: "K" + (kb.seq++), author, authorName: (s.people[author] || {}).name || "?", title, cat, level, body, t: now - dt, created: now - dt });
  art("p-vasseur", "Réarmer un plomb de pont", "procedure", 0, "# Avant de réarmer\n\nVérifier sur la page Énergie quel plomb a sauté et pourquoi (surcharge, panne, défaut d’isolement).\n\n- Couper les gros consommateurs de la section en cause\n- Réarmer le plomb de pont, puis les sections une à une\n- Si le plomb ressaute aussitôt : ne pas insister, appeler l’équipe coque et avaries", 86400000);
  art("p-okafor", "Fièvre de Kepler — fiche clinique", "pathologie", 3, "Virus transmis par morsure ou griffure de la faune de Kepler-442b.\n\n# Évolution\n\nIncubation silencieuse (~15 min), puis fièvre et fatigue, puis phase aiguë avec nausées et vertiges. Guérison spontanée possible.\n\n# Conduite à tenir\n\nPrélèvement, analyse sanguine, traitement synthétisé (3 doses). Isoler pendant la phase aiguë.", 7200000);
  art("p-okafor", "Échantillons de spores — Trappist-1e", "recherche", 5, "Les spores grises prélevées sur la face jour germent en milieu humide à 30 °C. **Ne jamais ouvrir l’échantillon hors de la boîte à gants.**", 3600000);
  art("p-ek", "Choses à ne pas oublier", "note", KB_PRIVATE, "- rendre la clé à molette à Vasseur\n- ne PLUS jamais toucher au plomb de l’atelier", 1800000);
  const post = (aid, text, dt, parent) => { const p = { id: "D" + (dw.seq++), t: now - dt, aid, alias: dwAlias(s, aid), text, img: null, parent }; dw.posts.push(p); return p.id; };
  const t1 = post("p-ivo", "Quelqu’un sait pourquoi la soute 3 est fermée depuis deux jours ? Les rondes de sécurité y passent toutes les heures.", 5400000, null);
  post("p-mbaye", "Ils déplacent des caisses la nuit. Pas marquées. J’ai vu passer un chariot vers le hangar.", 5000000, t1);
  post("p-ek", "Vends 4 rations de café véritable contre une carte d’accès niveau 3. Pas de questions.", 2600000, null);
  dw.posts.sort((a, b) => b.t - a.t);
  s.damage = [
    { id: "demo|1", label: "Électrolyseur", kind: "short", kindName: "Court-circuit", cause: "court-circuit dans le câblage", room: "Support vie et recyclage", x: 412, y: 120, z: 31, since: now - 6 * 60000, repair: 0, parts: 1 },
    { id: "demo|2", label: "Hotte de cuisine", kind: "worn", kindName: "Panne d’usure", cause: "usure normale", room: "Cuisine", x: 288, y: 152, z: 74, since: now - 40 * 60000, repair: 34, parts: 0 },
    { id: "demo|3", label: "Paroi (Bloc de fer)", kind: "crack", kindName: "Fissure de coque", cause: "micro-météorite", room: "Hangar", x: 455, y: 131, z: -12, since: now - 3 * 60000, repair: 0, parts: 1, area: 0.0082 },
    { id: "demo|4", label: "Panneau de fixation d’anneau", kind: "ring", kindName: "Fixation d’anneau endommagée", cause: "fatigue des fixations", room: "coque extérieure", x: 610, y: 188, z: 96, since: now - 12 * 60000, repair: 0, parts: 2, ext: true, open: false }];
  // Caméras de démonstration (une par grande salle).
  s.cameras = {};
  Object.values(s.rooms).filter(r => r.kind === "room" && !/Coursive|Cabine/.test(r.name)).slice(0, 12).forEach((r, i) => {
    const id = "CAM-" + String(101 + i); s.cameras[id] = { id, name: r.name, room: r.id, yaw: 0, pitch: -15, fov: 70 };
  });
  return s;
}
