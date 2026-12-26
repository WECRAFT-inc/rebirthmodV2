"""Fabrique d'avance, sur tous les cœurs, les formes qui manquent : python3 prefaire.py [monde…]. genese.py les trouvera toutes faites."""
import os, sys, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import genese, actifs as AC, formes, vivants, roches, variable, titans  # noqa: F401
def une(q):
    t = time.time()
    try: AC.forme(*q[0], **q[1]); return q[0][0], AC._c[q[0][0]], time.time() - t, None
    except Exception as e: return q[0][0], None, time.time() - t, repr(e)
if __name__ == "__main__":
    import multiprocessing as mp
    genese.charger(); L = []; vraie = AC.forme; AC.forme = lambda nom, fam, h, th, gr=0, **o: (L.append(((nom, fam, h, th, gr), o)), nom)[1]; sortie, garder = genese.json.dump, AC.garder; AC.garder = lambda: None; genese.json.dump = lambda *a, **k: None
    ouvre = open; genese.open = lambda *a, **k: ouvre(os.devnull, "w")
    for id in (sys.argv[1:] or list(genese.MONDES)): genese.ecrire(genese.MONDES[id])
    AC.forme, genese.json.dump, AC.garder = vraie, sortie, garder; import hashlib, json, fin
    def cle(q): (nom, fam, h, th, gr), o = q; return hashlib.md5(json.dumps([fam, h, th, gr, o, AC.VERSION.get(fam, 0), AC.PASSE, *([AC.GROS] if h >= fin.GRAND else [])], sort_keys=True, default=str).encode()).hexdigest()
    vus, F = set(), []
    for q in L:
        n = q[0][0]
        if n not in vus and (AC._c.get(n) != cle(q) or not os.path.exists(os.path.join(AC.SORTIE, n + ".act"))): F.append(q)
        vus.add(n)
    F.sort(key=lambda q: -q[0][2]); print(len(F), "formes à faire sur", len(vus), flush=True); t0 = time.time(); fin_ = {}
    with mp.get_context("fork").Pool(int(os.environ.get("FILS", os.cpu_count()))) as P:
        for k, (n, c, t, e) in enumerate(P.imap_unordered(une, F)):
            if e: print("ÉCHEC", n, e, flush=True)
            else: fin_[n] = c; AC._c[n] = c
            if t > 40: print("lent", n, round(t), "s", flush=True)
            if k % 100 == 99: AC.garder(); print(k + 1, round(time.time() - t0), "s", flush=True)
    AC.garder(); print("fait", len(fin_), round(time.time() - t0), "s")
