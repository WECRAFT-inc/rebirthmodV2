// Lancer de rayons sur une grille de blocs : soleil et ombres, ciel, ombre de contact, lumière colorée des blocs, matières translucides,
// reflets sur l'eau et le verre, brume dense près du sol. Sert seulement aux aperçus. gcc -O3 -march=native -ffast-math -fopenmp -shared -fPIC
#include <math.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
typedef float F;
typedef struct { const uint16_t *a; const uint8_t *s; int X, Y, Z; const int32_t *deb; const uint8_t *pl; const F *pv; const F *mt; const F *dc; const F *fc; const uint8_t *vr; const F *tex; } G;
#define A(g,i,j,k) ((g)->a[((size_t)(j)*(g)->Z+(k))*(g)->X+(i)])
#define SA(g,i,j,k) ((g)->s[((size_t)(j)*(g)->Z+(k))*(g)->X+(i)])

void distances(const uint16_t *a, uint8_t *d, int X, int Y, int Z) {   // distance de Tchebychev au bloc le plus proche, bornée à 60
  size_t P = (size_t)X * Z; 
  #pragma omp parallel for
  for (size_t i = 0; i < P * Y; i++) d[i] = a[i] ? 0 : 60;
  for (int dir = 0; dir < 2; dir++) for (int yy = 0; yy < Y; yy++) { int y = dir ? Y - 1 - yy : yy; for (int zz = 0; zz < Z; zz++) { int z = dir ? Z - 1 - zz : zz; for (int xx = 0; xx < X; xx++) { int x = dir ? X - 1 - xx : xx; size_t i = ((size_t)y * Z + z) * X + x; int m = d[i]; if (!m) continue; int s = dir ? 1 : -1;
    for (int b = -1; b <= 1; b++) for (int c = -1; c <= 1; c++) { int Y1 = y + s, Z1 = z + b, X1 = x + c; if (Y1 >= 0 && Y1 < Y && Z1 >= 0 && Z1 < Z && X1 >= 0 && X1 < X) { int v = d[((size_t)Y1 * Z + Z1) * X + X1] + 1; if (v < m) m = v; } }
    for (int c = -1; c <= 1; c++) { int Z1 = z + s, X1 = x + c; if (Z1 >= 0 && Z1 < Z && X1 >= 0 && X1 < X) { int v = d[((size_t)y * Z + Z1) * X + X1] + 1; if (v < m) m = v; } }
    { int X1 = x + s; if (X1 >= 0 && X1 < X) { int v = d[((size_t)y * Z + z) * X + X1] + 1; if (v < m) m = v; } } d[i] = m; } } }
}
// lumière des blocs : niveau (0-15) et couleur de la source la plus forte
void lumiere(const uint16_t *a, const uint8_t *pl, const uint8_t *src, const uint8_t *coul, uint8_t *L, int X, int Y, int Z) {
  size_t P = (size_t)X * Z, n = 0, cap = 1 << 22; size_t *q = malloc(cap * sizeof(size_t)); memset(L, 0, P * Y * 4);
  for (int niv = 15; niv > 1; niv--) {
    size_t m = 0; size_t *r = malloc(cap * sizeof(size_t));
    for (size_t i = 0; i < P * Y; i++) if (src[a[i]] == niv && L[i * 4] < niv) { L[i * 4] = niv; memcpy(L + i * 4 + 1, coul + a[i] * 3, 3); if (n >= cap) { cap *= 2; q = realloc(q, cap * sizeof(size_t)); r = realloc(r, cap * sizeof(size_t)); } q[n++] = i; }
    for (size_t e = 0; e < n; e++) { size_t i = q[e]; if (L[i * 4] != niv) continue; int x = i % X, z = (i / X) % Z, y = i / P; for (int k = 0; k < 6; k++) { int u = x + (k == 0) - (k == 1), v = y + (k == 2) - (k == 3), w = z + (k == 4) - (k == 5); if (u < 0 || v < 0 || w < 0 || u >= X || v >= Y || w >= Z) continue; size_t j = ((size_t)v * Z + w) * X + u; if (pl[a[j]] == 1 || L[j * 4] >= niv - 1) continue; L[j * 4] = niv - 1; memcpy(L + j * 4 + 1, L + i * 4 + 1, 3); if (m >= cap) { cap *= 2; q = realloc(q, cap * sizeof(size_t)); r = realloc(r, cap * sizeof(size_t)); } r[m++] = j; } }
    free(q); q = r; n = m; q = realloc(q, cap * sizeof(size_t));
  }
  free(q);
}
static inline F pave(const G *g, int q, F ox, F oy, F oz, F dx, F dy, F dz, F t0, int *ax_, int *co_, F *u, F *v) {
  const F *pv = g->pv + q * 6, *m = g->mt + q * 9, *dc = g->dc + q * 3; F o[3], d[3]; int droit = g->vr[q] >= 2;
  if (droit) { o[0] = ox; o[1] = oy; o[2] = oz; d[0] = dx; d[1] = dy; d[2] = dz; } else for (int i = 0; i < 3; i++) { o[i] = m[i * 3] * ox + m[i * 3 + 1] * oy + m[i * 3 + 2] * oz + dc[i]; d[i] = m[i * 3] * dx + m[i * 3 + 1] * dy + m[i * 3 + 2] * dz; }
  F tn = -1e30f, tf = 1e30f; int ax = -1;
  for (int k = 0; k < 3; k++) { F lo = pv[k], hi = pv[k + 3]; if (fabsf(d[k]) < 1e-9f) { if (o[k] < lo || o[k] > hi) return 1e30f; continue; } F x = (lo - o[k]) / d[k], y = (hi - o[k]) / d[k]; if (x > y) { F w = x; x = y; y = w; } if (x > tn) { tn = x; ax = k; } if (y < tf) tf = y; }
  if (tn > tf + 1e-6f || tn < t0 || ax < 0) return 1e30f;
  int c = d[ax] > 0 ? 0 : 1; const F *h = g->fc + (q * 6 + ax * 2 + c) * 6; if (h[0] < 0) return 1e30f; F x = o[0] + d[0] * tn, y = o[1] + d[1] * tn, z = o[2] + d[2] * tn, s, w; *ax_ = ax; *co_ = c;
  F x0 = pv[0], y0 = pv[1], z0 = pv[2], x1 = pv[3], y1 = pv[4], z1 = pv[5];
  #define DV(a,b) ((a) / ((b) > 1e-6f ? (b) : 1e-6f))
  if (ax == 1) { s = DV(x - x0, x1 - x0); w = c ? DV(z - z0, z1 - z0) : DV(z1 - z, z1 - z0); } else if (ax == 0) { s = c == 0 ? DV(z - z0, z1 - z0) : DV(z1 - z, z1 - z0); w = DV(y1 - y, y1 - y0); } else { s = c == 0 ? DV(x1 - x, x1 - x0) : DV(x - x0, x1 - x0); w = DV(y1 - y, y1 - y0); }
  int n = (int)h[5]; if (n == 1) { F r = s; s = w; w = 1 - r; } else if (n == 2) { s = 1 - s; w = 1 - w; } else if (n == 3) { F r = s; s = 1 - w; w = r; }
  *u = h[1] + s * (h[3] - h[1]); *v = h[2] + w * (h[4] - h[2]); return tn;
}
static inline int cl(int v, int m) { return v < 0 ? 0 : v > m ? m : v; }
// premier texel visible ; ombre : ignore le translucide ; avant : matière translucide traversée
static F rayon(const G *g, F ox, F oy, F oz, F dx, F dy, F dz, F tmin, F tmax, int ombre, int avant, int *Q, int *AX, int *CO, int *E, F *U, F *V) {
  F t0 = tmin, t1 = tmax; F o[3] = {ox, oy, oz}, d[3] = {dx, dy, dz}; int m[3] = {g->X, g->Y, g->Z}; *Q = -1;
  for (int k = 0; k < 3; k++) { if (fabsf(d[k]) < 1e-9f) { if (o[k] < 0 || o[k] >= m[k]) return -1; continue; } F u = -o[k] / d[k], v = (m[k] - o[k]) / d[k]; if (u > v) { F w = u; u = v; v = w; } if (u > t0) t0 = u; if (v < t1) t1 = v; }
  if (t0 >= t1) return -1; F t = t0 + 1e-4f; int prec = avant; F ix = fabsf(dx) > 1e-9f ? 1 / dx : 1e30f, iy = fabsf(dy) > 1e-9f ? 1 / dy : 1e30f, iz = fabsf(dz) > 1e-9f ? 1 / dz : 1e30f; int px = dx > 0, py = dy > 0, pz = dz > 0;
  while (t < t1) {
    F X = ox + dx * t, Y = oy + dy * t, Z = oz + dz * t; int i = (int)floorf(X), j = (int)floorf(Y), k = (int)floorf(Z); if (i < 0 || j < 0 || k < 0 || i >= g->X || j >= g->Y || k >= g->Z) return -1;
    int s = SA(g, i, j, k); if (s > 1) { t += (s - 1) * .998f; prec = 0; continue; }
    int c = A(g, i, j, k), pl = g->pl[c];
    if (c && !(c == prec && pl == 2) && !(ombre && pl == 2)) {
      F mt = 1e30f; for (int q = g->deb[c]; q < g->deb[c + 1]; q++) { int a, b; F u, v, tt = pave(g, q, ox - i, oy - j, oz - k, dx, dy, dz, tmin, &a, &b, &u, &v); if (tt <= mt + 1e-6f && tt < 1e29f && tt >= t - 4e-3f) { int ti = (int)g->fc[(q * 6 + a * 2 + b) * 6]; F al = g->tex[((size_t)ti * 5 * 256 + cl((int)(v * 16), 15) * 16 + cl((int)(u * 16), 15)) * 4 + 3]; if (al > (pl != 2 || ombre ? .5f : .02f)) { mt = tt; *Q = q; *AX = a; *CO = b; *U = u; *V = v; } } }
      if (*Q >= 0) { *E = c; return mt; } prec = 0;
    } else prec = c;
    F na = ix > 9e29f ? 1e30f : (i + px - ox) * ix, nb = iy > 9e29f ? 1e30f : (j + py - oy) * iy, nc = iz > 9e29f ? 1e30f : (k + pz - oz) * iz, n = fminf(fminf(na, nb), nc); t = (n > t ? n : t) + 2e-4f;
  }
  return -1;
}
static void lueur(const G *g, const uint8_t *L, F x, F y, F z, F *r) {
  x -= .5f; y -= .5f; z -= .5f; int i = (int)floorf(x), j = (int)floorf(y), k = (int)floorf(z); F n = 0; r[0] = r[1] = r[2] = 0;
  for (int p = 0; p < 8; p++) { int u = i + (p & 1), v = j + (p >> 1 & 1), w = k + (p >> 2); if (u < 0 || v < 0 || w < 0 || u >= g->X || v >= g->Y || w >= g->Z || g->pl[A(g, u, v, w)] == 1) continue; F q = fmaxf(1 - fabsf(x - u), 0) * fmaxf(1 - fabsf(y - v), 0) * fmaxf(1 - fabsf(z - w), 0) + 1e-4f; const uint8_t *l = L + (((size_t)v * g->Z + w) * g->X + u) * 4; F e = l[0] / 15.f; e = e * e * (.35f + .65f * e); r[0] += q * e * l[1] / 255; r[1] += q * e * l[2] / 255; r[2] += q * e * l[3] / 255; n += q; }
  if (n > 0) for (int c = 0; c < 3; c++) r[c] /= n;
}
static F hsh(int x, int y, int s) { uint32_t h = x * 374761393u + y * 668265263u + s * 2147483647u; h = (h ^ (h >> 13)) * 1274126177u; return ((h ^ (h >> 16)) & 0xffffff) / 16777216.f; }
static F br(F x, F y, int s) { int i = (int)floorf(x), j = (int)floorf(y); F u = x - i, v = y - j; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); F a = hsh(i, j, s), b = hsh(i + 1, j, s), c = hsh(i, j + 1, s), d = hsh(i + 1, j + 1, s); return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v; }
static F fb(F x, F y, int s) { F a = .5f, r = 0; for (int i = 0; i < 5; i++) { r += a * br(x, y, s + i); a *= .5f; x *= 2.03f; y *= 2.03f; } return r; }
// amb : soleil(3) coul(3) haut(3) bas(3) ambHaut(3) ambBas(3) lueur, brume, brumeSol, hauteurSol, nuages, eauR, eauG, eauB, etoiles
static void ciel(const F *a, F dx, F dy, F dz, F *r) {
  F f = fmaxf(0, fminf(1, dy * 1.25f + .02f)); f = powf(f, .55f); F sd = fmaxf(dx * a[0] + dy * a[1] + dz * a[2], 0); for (int c = 0; c < 3; c++) r[c] = a[9 + c] + (a[6 + c] - a[9 + c]) * f + a[3 + c] * (.10f * powf(sd, 6) + .22f * powf(sd, 40) + (sd > .9994f ? 8 : 0));
  if (a[22] > 0 && dy > .015f) { F u = dx / dy * 2.2f, v = dz / dy * 2.2f, n = fb(u * .55f + 7, v * .55f, 11), m = fb(u * .55f + a[0] * .25f + 7, v * .55f + a[2] * .25f, 11), k = fmaxf(0, fminf(1, (n - (1 - a[22])) * 4)) * fminf(1, (dy - .015f) * 7); F l = .55f + 2.2f * fmaxf(0, n - m + .10f); for (int c = 0; c < 3; c++) r[c] += ((a[3 + c] * .22f + a[6 + c] * .5f + a[9 + c] * .5f) * l + a[3 + c] * .18f * powf(sd, 9) - r[c]) * k * .85f; }
  if (a[26] > 0 && dy > 0) { F u = atan2f(dz, dx) * 180, v = asinf(fminf(1, dy)) * 180; int i = (int)floorf(u), j = (int)floorf(v); F h = hsh(i, j, 5); if (h > .994f) { F q = (h - .994f) * 160 * a[26] * fminf(1, dy * 4); for (int c = 0; c < 3; c++) r[c] += q * (.7f + .3f * hsh(i, j, 6 + c)); } }
}
void image(const uint16_t *a, const uint8_t *s, int X, int Y, int Z, const int32_t *deb, const uint8_t *pl, const F *pv, const F *mt, const F *dc, const F *fc, const uint8_t *vr, const F *tex, const uint8_t *lum, const uint8_t *L, const F *cam, const F *amb, int W, int H, F pix, int nao, const uint8_t *eauB, F *out) {
  G gg = {a, s, X, Y, Z, deb, pl, pv, mt, dc, fc, vr, tex}, *g = &gg; static const F DIRS[8][3] = {{0, 1, 0}, {.8f, .5f, .33f}, {-.8f, .5f, .33f}, {.33f, .5f, -.8f}, {-.33f, .5f, .8f}, {.65f, .25f, -.65f}, {-.65f, .25f, .65f}, {.1f, .35f, .9f}};
  #pragma omp parallel for schedule(dynamic, 8)
  for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
    F tx = ((x + .5f) / W * 2 - 1) * cam[12], ty = (1 - (y + .5f) / H * 2) * cam[13], ox = cam[0], oy = cam[1], oz = cam[2], dx = cam[3] + tx * cam[6] + ty * cam[9], dy = cam[4] + tx * cam[7] + ty * cam[10], dz = cam[5] + tx * cam[8] + ty * cam[11], n = sqrtf(dx * dx + dy * dy + dz * dz); dx /= n; dy /= n; dz /= n;
    F acc[3] = {0, 0, 0}, reste[3] = {1, 1, 1}, tmin = 0; int avant = 0, reflets = 0; F parcouru = 0;
    for (int couche = 0; couche < 9; couche++) {
      int q, ax = 0, co = 0, c = 0; F u = 0, v = 0, t = rayon(g, ox, oy, oz, dx, dy, dz, tmin, 1e5f, 0, avant, &q, &ax, &co, &c, &u, &v), ci[3]; ciel(amb, dx, dy, dz, ci);
      if (q < 0) { F b = 1; if (dy < .10f) { b = 1; } for (int k = 0; k < 3; k++) acc[k] += reste[k] * ci[k] * b; break; }
      F nx, ny, nz, sg = co == 0 ? -1 : 1; if (vr[q] >= 2) { nx = sg * (ax == 0); ny = sg * (ax == 1); nz = sg * (ax == 2); } else { const F *m = mt + q * 9 + ax * 3; nx = m[0] * sg; ny = m[1] * sg; nz = m[2] * sg; F l = sqrtf(nx * nx + ny * ny + nz * nz); nx /= l; ny /= l; nz /= l; }
      int ti = (int)fc[(q * 6 + ax * 2 + co) * 6]; F r = (t + parcouru) * pix * 16 / fmaxf(fabsf(nx * dx + ny * dy + nz * dz), .25f); int niv = r < 1.2f ? 0 : r < 2.4f ? 1 : r < 4.8f ? 2 : r < 9.6f ? 3 : 4; const F *tt = tex + (((size_t)ti * 5 + niv) * 256 + cl((int)(v * 16), 15) * 16 + cl((int)(u * 16), 15)) * 4; F al = tex[(((size_t)ti * 5) * 256 + cl((int)(v * 16), 15) * 16 + cl((int)(u * 16), 15)) * 4 + 3];
      F px = ox + dx * t + nx * 2e-3f, py = oy + dy * t + ny * 2e-3f, pz = oz + dz * t + nz * 2e-3f, ns = nx * amb[0] + ny * amb[1] + nz * amb[2]; int plante = vr[q] < 2 && pv[q * 6 + ax] == pv[q * 6 + ax + 3]; if (plante) ns = fmaxf(amb[1], .2f) * .8f;
      F om = 0; int q2, a2, c2, e2; F u2, v2; if (ns > 0 && amb[3] + amb[4] + amb[5] > .02f) { rayon(g, px, py, pz, amb[0], amb[1], amb[2], 1e-3f, 1e5f, 1, 0, &q2, &a2, &c2, &e2, &u2, &v2); om = q2 < 0 ? 1 : 0; }
      F so = 0, sn = 0; int na = t > 220 ? (nao > 4 ? 4 : nao) : nao; for (int k = 0; k < na; k++) { F ux = DIRS[k][0], uy = DIRS[k][1], uz = DIRS[k][2], l = ux * nx + uy * ny + uz * nz; if (l < 0) { ux -= 2 * l * nx; uy -= 2 * l * ny; uz -= 2 * l * nz; l = -l; } l += .1f; sn += l; F ta = rayon(g, px, py, pz, ux, uy, uz, 1e-3f, 14, 1, 0, &q2, &a2, &c2, &e2, &u2, &v2); so += l * (q2 < 0 || ta < 0 ? 1 : powf(fminf(ta / 14, 1), .7f) * .7f); } so /= sn;
      F lb[3]; lueur(g, L, px + nx * .5f, py + ny * .5f, pz + nz * .5f, lb); F e[3]; for (int k = 0; k < 3; k++) { F m = amb[15 + k] + (amb[12 + k] - amb[15 + k]) * (.5f + .5f * ny); e[k] = m * so + amb[3 + k] * fmaxf(ns, 0) * om + lb[k] * amb[18] * (.45f + .55f * so); }
      if (lum[c * 4]) for (int k = 0; k < 3; k++) e[k] += lum[c * 4] / 15.f * (.5f + 1.1f * lum[c * 4 + 1 + k] / 255.f) * amb[18] * .62f;
      F d = t + parcouru, hs = oy + dy * t * .5f, b = 1 - expf(-d * amb[19] - d * amb[20] * expf(-fmaxf(0, hs - amb[21]) * .045f)), bc[3], sd = fmaxf(dx * amb[0] + dy * amb[1] + dz * amb[2], 0); for (int k = 0; k < 3; k++) bc[k] = amb[9 + k] * .92f + amb[6 + k] * .08f + amb[3 + k] * (.10f * powf(sd, 5) + .10f * powf(sd, 24));
      if (pl[c] == 2) {
        F co_ = fminf(fabsf(nx * dx + ny * dy + nz * dz), 1), fr = powf(1 - co_, 4); al = fminf(al, .97f); int eau = eauB[c]; F alb = eau ? .42f : al;
        if ((eau || ny > .5f) && reflets < 1 && d < 260) {
          F mx = nx, my = ny, mz = nz; if (eau && ny > .5f) { mx += (fb(px * .35f, pz * .35f, 21) - .5f) * .10f; mz += (fb(px * .35f + 9, pz * .35f, 22) - .5f) * .10f; F l = sqrtf(mx * mx + my * my + mz * mz); mx /= l; my /= l; mz /= l; } F l = dx * mx + dy * my + dz * mz, rx = dx - 2 * l * mx, ry = dy - 2 * l * my, rz = dz - 2 * l * mz, rc[3], cc[3]; ciel(amb, rx, ry, rz, cc); F tr = rayon(g, px, py, pz, rx, ry, rz, 1e-2f, 220, 0, c, &q2, &a2, &c2, &e2, &u2, &v2);
          if (q2 >= 0) { int tj = (int)fc[(q2 * 6 + a2 * 2 + c2) * 6]; const F *z2 = tex + (((size_t)tj * 5 + 4) * 256) * 4; F gl[3]; lueur(g, L, px + rx * (tr - .6f), py + ry * (tr - .6f), pz + rz * (tr - .6f), gl); for (int k = 0; k < 3; k++) { rc[k] = z2[k] * (amb[12 + k] * .8f + amb[3 + k] * .35f + gl[k] * amb[18] + (lum[e2 * 4] ? lum[e2 * 4] / 15.f * amb[18] * .8f : 0)); F bb = 1 - expf(-tr * amb[19] * 1.5f); rc[k] += (bc[k] - rc[k]) * bb; } } else for (int k = 0; k < 3; k++) rc[k] = cc[k];
          F f = eau ? .05f + .80f * fr : .03f + .5f * fr; for (int k = 0; k < 3; k++) acc[k] += reste[k] * f * (1 - b) * rc[k]; for (int k = 0; k < 3; k++) reste[k] *= 1 - f * (1 - b);
        }
        F mx = fmaxf(fmaxf(tt[0], tt[1]), fmaxf(tt[2], 1e-3f)); for (int k = 0; k < 3; k++) { F col = eau ? amb[23 + k] : tt[k]; acc[k] += reste[k] * alb * (col * e[k] * (1 - b) + bc[k] * b); reste[k] *= (1 - alb) * (eau ? .55f + .45f * col / fmaxf(fmaxf(amb[23], amb[24]), fmaxf(amb[25], 1e-3f)) : .35f + .65f * tt[k] / mx); }
        if (fmaxf(reste[0], fmaxf(reste[1], reste[2])) < .03f) break; tmin = t + 1e-3f; avant = c; continue;
      }
      for (int k = 0; k < 3; k++) acc[k] += reste[k] * (tt[k] * e[k] * (1 - b) + bc[k] * b); break;
    }
    F *o = out + ((size_t)y * W + x) * 3; o[0] = acc[0]; o[1] = acc[1]; o[2] = acc[2];
  }
}
