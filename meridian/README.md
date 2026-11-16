# MERIDIAN · ordinateur de bord du Rebirth Project

```
shared/core.js        moteur commun : état, permissions, règles de portes, actions, avaries
site/console.html     la console (HUD) ; build.mjs y insère le moteur
worker/               Worker Cloudflare + Durable Object « Ship » (autorité, WebSocket mod et consoles)
mod-java/             classes à copier dans le mod NeoForge (liaison, liste d'accès, interface de contrôle)
PROTOCOL.md           tout le format des messages mod ↔ Worker
dist/console-demo.html  la console autonome en mode démo (aucun serveur requis)
```

## Déployer

```bash
cd worker
npm install
npx wrangler login
npx wrangler secret put MOD_TOKEN        # à recopier dans la config serveur du mod
npx wrangler secret put ADMIN_KEY        # ta clé pour la console admin
npx wrangler secret put SESSION_SECRET   # longue chaîne aléatoire
npm run deploy                           # assemble la console puis déploie
```

- Console admin hors jeu : `https://meridian-console.<ton-compte>.workers.dev/?admin=<ADMIN_KEY>`
- En jeu : le mod ouvre l'URL renvoyée par `/api/mod/session` (voir PROTOCOL.md §2.4).
- Tant que le mod n'a envoyé aucune structure, le Worker sert le vaisseau de démonstration.

## Développer en local

```bash
cd worker
cp .dev.vars.example .dev.vars
npm run dev                              # http://localhost:8787/?admin=change-moi-cle-admin
```

Tester sans le mod, avec curl :

```bash
curl -X POST localhost:8787/api/mod/structure -H "Authorization: Bearer change-moi-token-mod" \
  -H "content-type: application/json" -d @exemple-structure.json
curl localhost:8787/api/mod/outbox -H "Authorization: Bearer change-moi-token-mod"
```

## Modifier la console

Édite `site/console.html` ou `shared/core.js`, puis `node build.mjs`. Ouvre `dist/console-demo.html` dans un navigateur pour essayer sans serveur : le sélecteur « Puce » change d'identité (niveaux, doubles codes), « Terminal » simule un bloc qui n'ouvre que certaines pages.

## Coût

Un seul Durable Object (SQLite) et des WebSockets en hibernation : l'offre gratuite de Workers suffit pour un event de quelques centaines de joueurs. La télémétrie n'est écrite sur disque que toutes les 15 s environ ; les actions des joueurs le sont immédiatement.
