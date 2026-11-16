"""Analyse et nettoyage d'un scan de vaisseau (.rbscan) -> rapport, images et plan (.rbplan).

Utilisé par Claude, étape par étape, en regardant les images entre chaque étape :

    python3 clean.py analyse scan.rbscan out/            # rapport + vues (dessus, profil, coupes par pont)
    python3 clean.py plan scan.rbscan out/ [options]     # calcule le plan et ses vues avant/après

Étapes du nettoyage (chacune désactivable) :
  1. coque extérieure lissée : distance signée du volume du vaisseau, flou gaussien, re-voxelisée.
     Retire les marches en trop et comble les trous de la surface sans changer la silhouette.
  2. coque d'un bloc d'épaisseur : on garde la couche qui touche l'extérieur (6-voisins), étanche par
     construction ; la matière en trop côté intérieur (jusqu'à --band blocs) est retirée.
  3. sols et cloisons prolongés jusqu'à la nouvelle coque (pas de jour entre un pont et la paroi).
  4. symétrie (option --mirror x|z --keep min|max) : la moitié choisie est recopiée en miroir,
     blocs orientés retournés (facing, shape, côtés east/west…).
  5. pics et débris flottants retirés.
Jamais touchés : blocs à entité et blocs non pleins (escaliers, dalles, vitres…).
"""
import argparse
import json
import os
import re
import sys

import numpy as np
from scipy import ndimage as ndi

sys.path.insert(0, os.path.dirname(__file__))
from rbformat import read_scan, write_plan  # noqa: E402

N6 = ndi.generate_binary_structure(3, 1)
LIQ = re.compile(r"minecraft:(water|lava)|bubble_column")


def masks(h, g):
    pal = h["palette"]
    full = np.array(h.get("full", [True] * len(pal)), dtype=bool)
    be = np.array(h.get("blockEntity", [False] * len(pal)), dtype=bool)
    liquid = np.array([bool(LIQ.search(p)) for p in pal], dtype=bool)
    full[0] = False
    solid_p = ~liquid; solid_p[0] = False
    edit_p = full & ~be & ~liquid
    return solid_p[g], edit_p[g]


def ball(r):
    z, y, x = np.mgrid[-r:r + 1, -r:r + 1, -r:r + 1]
    return x * x + y * y + z * z <= r * r + 0.5


def exterior_open(solid, r):
    """Extérieur vu par une boule de rayon r : les ouvertures plus étroites que 2r+1 (portes, hangars) ne laissent
    pas entrer l'extérieur. Renvoie l'air extérieur (sans les cases que la boule ne peut pas atteindre)."""
    if r <= 0:
        return exterior(solid)
    p = r + 1
    air = np.pad(~solid, p, constant_values=True)
    core = ndi.binary_erosion(air, structure=ball(r), border_value=1)
    lab, _ = ndi.label(core, structure=N6)
    ext = ndi.binary_dilation(lab == lab[0, 0, 0], structure=ball(r)) & air
    return ext[p:-p, p:-p, p:-p]


def exterior(solid, seal=0):
    """Air relié aux bords de la boîte (6-connexe). seal>0 : bouche d'abord les ouvertures de seal blocs."""
    s = solid
    if seal:
        s = ndi.binary_closing(np.pad(solid, seal + 1), structure=N6, iterations=seal)[
            seal + 1:-seal - 1, seal + 1:-seal - 1, seal + 1:-seal - 1] | solid
    air = np.pad(~s, 1, constant_values=True)
    lab, _ = ndi.label(air, structure=N6)
    return (lab == lab[0, 0, 0])[1:-1, 1:-1, 1:-1]


def adjacent(mask):
    return ndi.binary_dilation(mask, structure=N6) & ~mask


# ------------------------------------------------------------------ symétrie

def mirror_axis(arr, axis, m):
    """Miroir de arr selon l'axe (0=y,1=z,2=x) autour du plan i -> m - i (m = 2 × position du plan)."""
    n = arr.shape[axis]
    out = np.zeros_like(arr)
    src = np.arange(n); dst = m - src
    ok = (dst >= 0) & (dst < n)
    sl_src = [slice(None)] * 3; sl_dst = [slice(None)] * 3
    sl_src[axis] = src[ok]; sl_dst[axis] = dst[ok]
    out[tuple(sl_dst)] = arr[tuple(sl_src)]
    return out


def best_mirror(solid, axis):
    """Plan de symétrie le plus probable sur un axe ; renvoie (m, score 0-1)."""
    coords = np.nonzero(solid)[axis]
    if coords.size == 0:
        return None, 0.0
    c = int(round(2 * coords.mean()))
    best = (c, -1.0)
    tot = solid.sum()
    for m in range(c - 40, c + 41):
        sc = (solid & mirror_axis(solid, axis, m)).sum() / tot
        if sc > best[1]:
            best = (m, float(sc))
    return best


MIRROR_PAIRS = {2: [("east", "west")], 1: [("north", "south")]}


def mirror_state(s, axis):
    """Retourne un état de bloc pour un miroir sur x (axis=2) ou z (axis=1)."""
    if "[" not in s:
        return s
    name, props = s[:-1].split("[", 1)
    kv = dict(p.split("=", 1) for p in props.split(","))
    a, b = MIRROR_PAIRS[axis][0]
    swap = {a: b, b: a}
    if "facing" in kv and kv["facing"] in swap:
        kv["facing"] = swap[kv["facing"]]
    if "shape" in kv:                       # escaliers
        kv["shape"] = {"inner_left": "inner_right", "inner_right": "inner_left",
                       "outer_left": "outer_right", "outer_right": "outer_left"}.get(kv["shape"], kv["shape"])
    if "hinge" in kv:
        kv["hinge"] = {"left": "right", "right": "left"}[kv["hinge"]]
    if a in kv and b in kv:                 # barrières, murets, vitres
        kv[a], kv[b] = kv[b], kv[a]
    if "rotation" in kv:                    # panneaux, bannières (0-15)
        r = int(kv["rotation"])
        kv["rotation"] = str((16 - r) % 16 if axis == 2 else (8 - r) % 16)
    return name + "[" + ",".join(f"{k}={v}" for k, v in kv.items()) + "]"


# ------------------------------------------------------------------ nettoyage

def nearest_block(g, source_mask, iterations=12):
    """Pour chaque case, l'identifiant d'un bloc éditable voisin (propagation sur quelques blocs), 0 sinon."""
    ids = np.where(source_mask, g, 0).astype(np.uint16)
    for _ in range(iterations):
        empty = ids == 0
        if not empty.any():
            break
        for ax in range(3):
            for sh in (1, -1):
                r = np.roll(ids, sh, axis=ax)
                take = empty & (r != 0)
                ids[take] = r[take]
                empty &= ~take
    return ids


def exterior_seeded(solid, seeds):
    """Air relié à des cases d'extérieur connues (traitement par tranches : les faces de la tranche ne sont pas l'extérieur)."""
    lab, _ = ndi.label(~solid, structure=N6)
    ok = np.unique(lab[seeds & ~solid]); ok = ok[ok > 0]
    return np.isin(lab, ok)


def clean(h, g, args, log, E0=None, chunk_axis=None):
    """E0 : extérieur déjà calculé sur tout le vaisseau (traitement par tranches) ; chunk_axis : axe découpé."""
    solid, edit = masks(h, g)
    E0_given = E0 is not None
    ext = (lambda m: exterior_seeded(m, E0)) if E0_given else exterior
    new = g.copy()
    pal = list(h["palette"])

    # 1. Coque extérieure lissée.
    if E0 is None:
        E0 = exterior_open(solid, args.seal)
        check_leak = True
    else:
        check_leak = False
    inside = ~E0
    # garde-fou : si l'extérieur entre dans le vaisseau (ouverture plus large que la boule), on s'arrête
    env = None
    if check_leak:
        env = ndi.binary_fill_holes(ndi.binary_closing(np.pad(solid, 10), structure=ball(6)))[10:-10, 10:-10, 10:-10]
        deep = ndi.binary_erosion(env, structure=ball(4))
        leak = (deep & E0).sum() / max(1, deep.sum())
        if leak > 0.05:
            raise SystemExit(f"ARRÊT : l'extérieur entre dans le vaisseau ({leak:.0%} du volume intérieur). "
                         f"Une ouverture est plus large que {2 * args.seal + 1} blocs : relancer avec --seal plus grand.")
    if args.smooth > 0 or args.sym:
        d = ndi.distance_transform_edt(inside).astype(np.float32)
        d -= ndi.distance_transform_edt(~inside).astype(np.float32)
        if args.sym:
            axis = {"x": 2, "z": 1}[args.sym]
            m = best_mirror(solid, axis)[0] if args.plane is None else int(round(2 * (args.plane - (h["min"][0] if axis == 2 else h["min"][2]))))
            dm = mirror_axis(d, axis, m)
            # petits écarts (décalages de voxelisation) : moyenne ; grands écarts (détail d'un seul côté) :
            # le détail est ajouté en face. La symétrie ne creuse donc jamais la coque.
            d = np.where(np.abs(d - dm) <= args.reach, (d + dm) * 0.5, np.maximum(d, dm))
            del dm
            log.append(f"Forme rendue symétrique sur {args.sym} (plan à {(h['min'][0] if axis == 2 else h['min'][2]) + m / 2:.1f}) "
                       f"en moyennant les deux côtés ; les types de blocs ne sont pas recopiés.")
        inside_s = (ndi.gaussian_filter(d, args.smooth) if args.smooth > 0 else d) > args.bias
        del d
        inside_s = ndi.binary_fill_holes(inside_s)
    else:
        inside_s = inside
    E = ext(inside_s)                             # nouvel extérieur (inside_s fait office de matière)
    if E0_given:
        # après reconstruction, une partie de l'ancien extérieur est passée à l'intérieur de la nouvelle coque :
        # les étapes suivantes partent du nouvel extérieur, jamais de l'ancien.
        far = E & ~ndi.binary_dilation(inside_s, structure=N6, iterations=2)
        ext = lambda m: exterior_seeded(m, far)
    near_surface = ndi.distance_transform_cdt(~E0, metric="taxicab") <= max(2, int(2 * args.smooth + 1)) + (args.reach if args.sym else 0)
    shell = ~E & ndi.binary_dilation(E, structure=N6)    # couche intérieure touchant l'extérieur
    near = nearest_block(g, edit)

    # coque : pose les blocs manquants
    add = shell & ~solid
    new[add] = near[add]
    # extérieur : retire ce qui dépasse (seulement les blocs éditables)
    cut = E & solid & edit & (near_surface | E0)        # rien de profond n'est retiré
    new[cut] = 0
    log.append(f"Coque lissée : {int(add.sum()):,} blocs posés, {int(cut.sum()):,} retirés à l'extérieur.")
    if (E & solid & ~edit).any():
        log.append(f"{int((E & solid & ~edit).sum()):,} blocs non pleins ou à entité dépassent de la coque : laissés en place.")

    # 2. Épaisseur d'un bloc : bande intérieure le long de la coque.
    if args.band > 0:
        dist_e = ndi.distance_transform_cdt(~E, metric="taxicab")
        cur_solid = masks(h, new)[0]
        # épaisseur en trop = matière dont le plus court chemin vers l'extérieur ne traverse que de la matière.
        # Un sol ou une plaque séparés de la coque par de l'air ne sont donc jamais concernés.
        geo = np.zeros(cur_solid.shape, dtype=bool)
        front = E.copy()
        massive = np.zeros_like(geo)
        for k in range(1, args.band + 2):
            front = ndi.binary_dilation(front, structure=N6) & cur_solid & ~geo & ~E
            geo |= front
            if k >= 2:
                massive |= front & (dist_e == k)
        thin = massive & masks(h, new)[1]
        # 3. sols et cloisons : lignes de matière qui arrivent de l'intérieur, prolongées jusqu'à la coque
        keep_solid = cur_solid & ~thin
        dist_eu = ndi.distance_transform_edt(~E).astype(np.float32)   # distance exacte : décroît vers une coque en pente
        restored = np.zeros_like(thin)
        for _ in range(64):                       # jusqu'à toucher la coque, quelle que soit la pente
            grow = np.zeros_like(thin)
            for ax in range(3):
                for sgn in (1, -1):
                    k1 = np.roll(keep_solid | restored, sgn, axis=ax)
                    k2 = np.roll(keep_solid | restored, 2 * sgn, axis=ax)
                    k3 = np.roll(keep_solid | restored, 3 * sgn, axis=ax)
                    outward = dist_eu < np.roll(dist_eu, sgn, axis=ax) - 0.05   # seulement en allant vers la coque
                    grow |= thin & k1 & k2 & k3 & (dist_e >= 2) & outward
            grow &= ~restored
            if not grow.any():
                break
            restored |= grow
        removed = thin & ~restored
        # jour entre un sol et la coque : ligne de sol, puis une suite de blocs retirés, puis la coque -> on la referme
        plate = keep_solid | restored
        shell_now = cur_solid & ndi.binary_dilation(E, structure=N6)
        close = np.zeros_like(removed)
        for ax in range(3):
            for sgn in (1, -1):
                line_end = plate & np.roll(plate, sgn, ax) & np.roll(plate, 2 * sgn, ax)
                fwd = removed & np.roll(line_end, sgn, ax)
                back = removed & np.roll(shell_now, -sgn, ax)
                for _ in range(args.band * 3):
                    fwd |= removed & np.roll(fwd, sgn, ax)
                    back |= removed & np.roll(back, -sgn, ax)
                close |= fwd & back
        if close.any():
            removed &= ~close
            restored |= close
        new[removed] = 0
        s_now = masks(h, new)[0]
        air_lab, _ = ndi.label(~s_now & ~E, structure=N6)
        sizes = np.bincount(air_lab.ravel())
        main = np.flatnonzero(sizes[1:] >= max(1, int(0.002 * sizes[1:].sum()))) + 1 if sizes.size > 1 else []
        pocket = (air_lab > 0) & ~np.isin(air_lab, main) & removed
        if pocket.any():
            new[pocket] = g[pocket]
            removed &= ~pocket
            log.append(f"{int(pocket.sum()):,} blocs gardés pleins pour ne pas créer de poches d'air fermées (bosses ou cloisons épaisses à revoir).")
        log.append(f"Coque amincie à un bloc : {int(removed.sum()):,} blocs retirés côté intérieur, "
                   f"{int(restored.sum()):,} gardés pour prolonger sols et cloisons jusqu'à la coque.")

    # 4. Symétrie.
    pal_full = list(h.get("full", [True] * len(h["palette"])))
    pal_be = list(h.get("blockEntity", [False] * len(h["palette"])))
    if args.mirror:
        axis = {"x": 2, "z": 1}[args.mirror]
        origin = h["min"][0] if axis == 2 else h["min"][2]
        m, score = best_mirror(masks(h, new)[0], axis)
        if args.plane is not None:
            m = int(round(2 * (args.plane - origin)))
        index = {s_: i for i, s_ in enumerate(pal)}
        mirrored_ids = np.zeros(len(pal), dtype=np.int64)
        for i in range(len(pal)):
            t = mirror_state(pal[i], axis)
            if t not in index:
                index[t] = len(pal); pal.append(t); pal_full.append(pal_full[i]); pal_be.append(pal_be[i])
            mirrored_ids[i] = index[t]
        edit_arr = np.array(pal_full, dtype=bool) & ~np.array(pal_be, dtype=bool)
        edit_arr[0] = False
        n = new.shape[axis]
        idx = np.arange(n).reshape([-1 if a == axis else 1 for a in range(3)])
        keep_side = np.broadcast_to((2 * idx <= m) if args.keep == "min" else (2 * idx >= m), new.shape)
        src = np.where(keep_side & (edit_arr[new] | (new == 0)), new, 0)
        mir = mirror_axis(mirrored_ids[src].astype(np.uint16), axis, m)
        valid = mirror_axis(np.ones(new.shape, dtype=bool), axis, m)
        target = ~keep_side & valid & ((new == 0) | edit_arr[new])
        if args.shape_only:
            # forme seulement : on retire ce qui manque en face, on pose ce qui manque avec le bloc voisin
            # du même côté ; les blocs déjà là gardent leur type.
            want = mir != 0
            have = new != 0
            local = nearest_block(new, (new != 0) & edit_arr[new] & ~keep_side)
            mir = np.where(want & have, new, np.where(want, local, 0)).astype(np.uint16)
        newm = np.where(target, mir, new).astype(np.uint16)
        changed = int((newm != new).sum())
        new = newm
        log.append(f"Symétrie sur {args.mirror} (plan à {origin + m / 2:.1f}, concordance avant : {score:.1%}) : "
                   f"forme de la moitié {'basse' if args.keep == 'min' else 'haute'} reportée en miroir{' (types de blocs conservés)' if args.shape_only else ''}, {changed:,} cases changées.")

    # 5. Pics et débris.
    full_pal = np.array(pal_full + [True] * (len(pal) - len(pal_full)), dtype=bool)
    be_pal = np.array(pal_be + [False] * (len(pal) - len(pal_be)), dtype=bool)
    removed_spikes = 0
    for _ in range(3):
        s_ = new != 0
        cnt = sum(np.roll(s_, d, a) for a in range(3) for d in (1, -1))
        # étanchéité : jamais retirer un bloc qui sépare l'extérieur d'un air intérieur
        E_now = ext(s_)
        inner_now = ~s_ & ~E_now
        sealing = ndi.binary_dilation(E_now, structure=N6) & ndi.binary_dilation(inner_now, structure=N6)
        spike = s_ & (cnt <= 1) & full_pal[new] & ~be_pal[new] & ~sealing
        if not spike.any():
            break
        removed_spikes += int(spike.sum())
        new[spike] = 0
    if removed_spikes:
        log.append(f"Pics retirés : {removed_spikes:,} blocs.")
    lab, n = ndi.label(new != 0, structure=N6)
    if n > 1:
        sizes = np.bincount(lab.ravel())
        small = np.flatnonzero(sizes <= args.debris); small = small[small > 0]
        deb = np.isin(lab, small) & full_pal[new] & ~be_pal[new]
        E_now = ext(new != 0)
        sealing_lab = np.unique(lab[ndi.binary_dilation(E_now, structure=N6) & ndi.binary_dilation(~(new != 0) & ~E_now, structure=N6) & (lab > 0)])
        deb &= ~np.isin(lab, sealing_lab)
        if chunk_axis is not None:                 # un morceau coupé par la tranche n'est pas un débris
            faces = [slice(None)] * 3
            edge = set()
            for k in (0, -1):
                faces[chunk_axis] = k
                edge |= set(np.unique(lab[tuple(faces)]).tolist())
            deb &= ~np.isin(lab, list(edge - {0}))
        if deb.any():
            new[deb] = 0
            log.append(f"Débris flottants retirés : {int(deb.sum()):,} blocs.")
    return new, pal


def changes_of(h, g, new):
    ys, zs, xs = np.nonzero(new != g)
    x0, y0, z0 = h["min"]
    return np.stack([xs + x0, ys + y0, zs + z0, new[ys, zs, xs].astype(np.int64)], axis=1)


# ------------------------------------------------------------------ images

def render(h, g, out, tag):
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt
    solid, _ = masks(h, g)
    os.makedirs(out, exist_ok=True)
    views = {"dessus (Y)": solid.sum(0), "profil (Z)": solid.sum(1)[::-1], "face (X)": solid.sum(2)[::-1]}
    fig, axs = plt.subplots(1, 3, figsize=(18, 6))
    for ax, (t, v) in zip(axs, views.items()):
        ax.imshow(np.log1p(v), cmap="magma", interpolation="nearest"); ax.set_title(t); ax.axis("off")
    fig.savefig(f"{out}/{tag}-vues.png", dpi=110, bbox_inches="tight"); plt.close(fig)
    sy = solid.shape[0]
    rows = min(12, sy)
    ys = np.linspace(0, sy - 1, rows).astype(int)
    fig, axs = plt.subplots((rows + 3) // 4, 4, figsize=(20, 5 * ((rows + 3) // 4)))
    for ax, y in zip(np.ravel(axs), ys):
        ax.imshow(solid[y], cmap="gray_r", interpolation="nearest"); ax.set_title(f"Y = {h['min'][1] + y}"); ax.axis("off")
    for ax in np.ravel(axs)[len(ys):]:
        ax.axis("off")
    fig.savefig(f"{out}/{tag}-coupes.png", dpi=90, bbox_inches="tight"); plt.close(fig)


def analyse(h, g):
    solid, edit = masks(h, g)
    E = exterior(solid); Es = exterior(solid, seal=1)
    leak = E & ~Es & ~solid
    inner_air = ~solid & ~E
    shell = solid & ndi.binary_dilation(E, structure=N6)
    buried = solid & ~ndi.binary_dilation(~solid, structure=N6)
    lines = [f"Zone {h['size'][0]}×{h['size'][1]}×{h['size'][2]}, {int(solid.sum()):,} blocs, {len(h['palette'])} types.",
             f"Air intérieur : {int(inner_air.sum()):,} cases ; coque (blocs touchant l'extérieur) : {int(shell.sum()):,}.",
             f"Blocs enfouis (épaisseur > 1, ne touchent aucun air) : {int(buried.sum()):,}.",
             f"Air qui s'échappe par des ouvertures d'un bloc : {int(leak.sum()):,} cases."]
    for ax, name in ((2, "x"), (1, "z")):
        m, sc = best_mirror(solid, ax)
        if m is not None:
            o = h["min"][0] if ax == 2 else h["min"][2]
            lines.append(f"Symétrie sur {name} : meilleur plan à {name} = {o + m / 2:.1f}, concordance {sc:.1%}.")
    d = ndi.distance_transform_cdt(~E, metric="taxicab")
    hull = solid & (d <= 8) & ~adjacent(inner_air | E).astype(bool) | shell
    th = np.bincount(np.minimum(d[solid & (d <= 8)], 9).ravel(), minlength=10)
    lines.append("Blocs par distance à l'extérieur (1 = surface) : " + ", ".join(f"{i}:{int(th[i]):,}" for i in range(1, 9)))
    return lines


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("cmd", choices=["analyse", "plan"])
    ap.add_argument("scan"); ap.add_argument("out")
    ap.add_argument("--smooth", type=float, default=1.0, help="flou de la coque (0 = aucun)")
    ap.add_argument("--bias", type=float, default=0.0, help=">0 rétrécit, <0 gonfle la coque lissée")
    ap.add_argument("--seal", type=int, default=3, help="rayon de la boule qui définit l'extérieur : les ouvertures < 2×seal+1 blocs sont considérées fermées")
    ap.add_argument("--band", type=int, default=4, help="épaisseur max de coque à amincir")
    ap.add_argument("--sym", choices=["x", "z"], help="symétrie de forme par moyenne des deux côtés (recommandé)"); ap.add_argument("--mirror", choices=["x", "z"]); ap.add_argument("--shape-only", action="store_true", help="symétrie de forme seulement : les types de blocs ne sont pas recopiés"); ap.add_argument("--keep", choices=["min", "max"], default="min")
    ap.add_argument("--plane", type=float, help="coordonnée monde du plan de symétrie (sinon détectée)")
    ap.add_argument("--debris", type=int, default=16)
    ap.add_argument("--reach", type=int, default=4, help="avec --sym : profondeur max touchée sous la surface d'origine")
    ap.add_argument("--title", default="Nettoyage de la coque")
    a = ap.parse_args()
    h, g = read_scan(a.scan)
    os.makedirs(a.out, exist_ok=True)
    if a.cmd == "analyse":
        lines = analyse(h, g)
        render(h, g, a.out, "avant")
        print("\n".join(lines))
        return
    log = []
    new, pal = clean(h, g, a, log)
    ch = changes_of(h, g, new)
    render(h, new, a.out, "apres")
    base = os.path.splitext(os.path.basename(a.scan))[0].replace("scan-", "plan-")
    write_plan(os.path.join(a.out, base + ".rbplan"), h, a.title, log, ch, pal)
    print("\n".join(log)); print(f"{len(ch):,} modifications -> {base}.rbplan")


if __name__ == "__main__":
    main()
