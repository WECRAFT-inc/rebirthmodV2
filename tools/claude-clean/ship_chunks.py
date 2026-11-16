import sys, json, time, argparse, numpy as np
sys.path.insert(0, "/home/claude/rebirthmod/tools/claude-clean")
import clean as C
G0 = np.load("/tmp/sc/G.npy"); H0 = json.load(open("/tmp/sc/H.json"))
P = 8   # marge d'air autour de la boîte : le bord du scan n'est pas un mur
G = np.pad(G0, P); del G0
E3 = C.exterior_open(G != 0, 3)
H = dict(H0, min=[H0["min"][0] - P, H0["min"][1] - P, H0["min"][2] - P], size=[G.shape[2], G.shape[0], G.shape[1]])
smooth = float(sys.argv[1])
a = argparse.Namespace(smooth=smooth, bias=0.0, seal=3, band=4, sym="z", mirror=None, keep="min", plane=114.5,
                       debris=16, reach=4, shape_only=True, title="")
SX = G.shape[2]; CORE = 160; OV = 24
out = G.copy(); pal = list(H["palette"]); logs = []
t = time.time()
for c0 in range(0, SX, CORE):
    c1 = min(SX, c0 + CORE); a0 = max(0, c0 - OV); a1 = min(SX, c1 + OV)
    h = dict(H, min=[H["min"][0] + a0, H["min"][1], H["min"][2]], size=[a1 - a0, H["size"][1], H["size"][2]])
    log = []
    new, p = C.clean(h, G[:, :, a0:a1], a, log, E0=E3[:, :, a0:a1], chunk_axis=2)
    assert p[:len(pal)] == pal[:len(p)] or len(p) == len(pal)
    out[:, :, c0:c1] = new[:, :, c0 - a0:c0 - a0 + (c1 - c0)]
    logs.append((c0, log)); print(f"tranche x {c0}-{c1} ok ({round(time.time() - t)} s)", flush=True)
out = out[P:-P, P:-P, P:-P]
np.save(f"/tmp/sc/new_{smooth}.npy", out); json.dump(logs, open(f"/tmp/sc/logs_{smooth}.json", "w"), ensure_ascii=False)
