"""Lecture des scans (.rbscan) et écriture des plans (.rbplan) du mod Rebirth.

Scan  : gzip( b"RBSCAN1\\n" + int32 BE longueur + JSON en-tête + RLE[(varint id, varint longueur)] )
        ordre des cases : x le plus rapide, puis z, puis y (grille[y][z][x]).
Plan  : gzip( b"RBPLAN1\\n" + int32 BE longueur + JSON en-tête + count × (int32 x, int32 y, int32 z, varint palette) )
        en-tête : format, scan, dim, title, report[], palette[], count.
"""
import gzip
import json
import struct

import numpy as np


def _varint(buf, i):
    v = shift = 0
    while True:
        b = buf[i]; i += 1
        v |= (b & 0x7F) << shift
        if not b & 0x80:
            return v, i
        shift += 7


def read_scan(path):
    """Renvoie (en-tête, grille uint16 [y, z, x])."""
    raw = gzip.open(path, "rb").read()
    if raw[:8] != b"RBSCAN1\n":
        raise ValueError("pas un scan Rebirth")
    n = struct.unpack(">i", raw[8:12])[0]
    header = json.loads(raw[12:12 + n].decode("utf-8"))
    sx, sy, sz = header["size"]
    total = sx * sy * sz
    ids, runs = [], []
    i, done = 12 + n, 0
    while done < total:
        v, i = _varint(raw, i)
        r, i = _varint(raw, i)
        ids.append(v); runs.append(r); done += r
    grid = np.repeat(np.array(ids, dtype=np.uint16), np.array(runs, dtype=np.int64))
    return header, grid.reshape(sy, sz, sx)


def _put_varint(out, v):
    while v & ~0x7F:
        out.append((v & 0x7F) | 0x80)
        v >>= 7
    out.append(v)


def write_plan(path, scan_header, title, report, changes, palette):
    """changes : liste/array de (x, y, z, index_palette) en coordonnées monde ; palette[0] doit être l'air."""
    header = {
        "format": "rbplan/1", "scan": scan_header.get("id"), "dim": scan_header.get("dim"),
        "title": title, "report": list(report), "palette": list(palette), "count": len(changes),
    }
    hb = json.dumps(header, ensure_ascii=False).encode("utf-8")
    out = bytearray(b"RBPLAN1\n")
    out += struct.pack(">i", len(hb)) + hb
    for x, y, z, p in changes:
        out += struct.pack(">iii", int(x), int(y), int(z))
        _put_varint(out, int(p))
    with gzip.open(path, "wb") as f:
        f.write(bytes(out))


def write_scan(path, header, grid):
    """Pour les tests : écrit un scan au même format que le mod."""
    flat = grid.reshape(-1)
    out = bytearray(b"RBSCAN1\n")
    hb = json.dumps(header).encode("utf-8")
    out += struct.pack(">i", len(hb)) + hb
    change = np.flatnonzero(np.diff(flat)) + 1
    starts = np.concatenate([[0], change])
    ends = np.concatenate([change, [flat.size]])
    for s, e in zip(starts, ends):
        _put_varint(out, int(flat[s])); _put_varint(out, int(e - s))
    with gzip.open(path, "wb") as f:
        f.write(bytes(out))
