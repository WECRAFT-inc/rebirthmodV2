"""Retire du mod les formes qu'aucune planète ne cite plus : python3 elaguer.py"""
import glob, json, os, re
G = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "data", "rebirth", "genese"); C = os.path.join(os.path.dirname(os.path.abspath(__file__)), "actifs.json")
cite = set().union(*(re.findall(r'"([a-z_0-9]+_\d+_[0-9a-f]{6}_\d+)"', open(f).read()) for f in glob.glob(G + "/**/*.json", recursive=True))); D = os.path.join(G, "actifs"); vus = [f for f in os.listdir(D) if f[:-4] not in cite]
assert len(cite) > 1000; [os.remove(os.path.join(D, f)) for f in vus]; c = json.load(open(C)); json.dump({k: v for k, v in sorted(c.items()) if k in cite}, open(C, "w"), indent=0); L = os.listdir(D); print(len(vus), "retirées,", len(L), "gardées,", sum(os.path.getsize(os.path.join(D, f)) for f in L) // 1024, "Ko")
