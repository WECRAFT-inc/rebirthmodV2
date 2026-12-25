// Ciel des planètes : dégradé de l'air (couleurs données par chaque biome), halo du soleil, voiles d'altitude, lueurs de nuit.
// Le même calcul sert au fond du ciel et à la brume du terrain : au loin, le sol se fond exactement dans l'horizon.
uniform vec3 skyColor;
uniform vec3 fogColor;
uniform vec3 sunPosition;
uniform float sunAngle;
uniform mat4 gbufferModelViewInverse;
uniform float frameTimeCounter;

float airDuLieu() { return smoothstep(0.004, 0.03, max(fogColor.r, max(fogColor.g, fogColor.b))); }   // 0 dans le vide

float hasard(vec2 p) { p = fract(p * vec2(0.1031, 0.1030)); p += dot(p, p.yx + 33.33); return fract((p.x + p.y) * p.x); }
float bruit(vec2 p) {
    vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hasard(i), hasard(i + vec2(1.0, 0.0)), f.x), mix(hasard(i + vec2(0.0, 1.0)), hasard(i + vec2(1.0, 1.0)), f.x), f.y);
}
float nuee(vec2 p) { return bruit(p) * 0.5 + bruit(p * 2.13 + 7.1) * 0.27 + bruit(p * 4.31 + 3.7) * 0.15 + bruit(p * 8.7 + 1.3) * 0.08; }

/** Couleur de l'air dans une direction du monde ; details : voiles et lueurs (inutiles pour la brume). */
vec3 airCiel(vec3 dir, bool details) {
    vec3 haut = toLinear(skyColor), bas = toLinear(fogColor);
    float e = dir.y, air = airDuLieu();
    vec3 col = mix(bas, haut, pow(smoothstep(-0.01, 0.58, e), 0.58));
    col *= 0.70 + 0.30 * smoothstep(-0.6, 0.0, e);
    // Halo du soleil, plus large quand il est bas
    vec3 S = normalize(mat3(gbufferModelViewInverse) * sunPosition);
    float m = max(dot(dir, S), 0.0), jour = smoothstep(-0.14, 0.10, S.y), bas_ = 1.0 - smoothstep(0.0, 0.45, abs(S.y));
    vec3 chaud = mix(bas * 1.3, vec3(1.0, 0.82, 0.60), 0.35);
    col += chaud * (pow(m, 5.0) * (0.10 + 0.16 * bas_) + pow(m, 36.0) * 0.22 + pow(m, 260.0) * 0.5) * jour * air;
#if SKY_VEILS == 1
    if (details && e > 0.015 && air > 0.0) {
        vec2 uv = dir.xz / (e + 0.16);
        float t = frameTimeCounter, bord = smoothstep(0.015, 0.22, e);
        float nuit = 1.0 - smoothstep(0.012, 0.07, luma(haut));
        // De jour : de longs voiles étirés par le vent d'altitude, éclairés par l'horizon
        float n = nuee(vec2(uv.x * 0.55 + uv.y * 0.28, uv.y * 1.5 - uv.x * 0.5) + vec2(t * 0.0035, t * 0.0012));
        float voile = smoothstep(0.46, 0.86, n) * bord * (1.0 - 0.45 * smoothstep(0.55, 1.0, e));
        col = mix(col, bas * 1.12 + chaud * pow(m, 7.0) * 0.55 * jour, voile * 0.42 * (1.0 - nuit * 0.75));
        // De nuit : des rideaux de lumière, à la couleur de l'air
        if (nuit > 0.01) {
            vec3 teinte = fogColor / max(max(fogColor.r, max(fogColor.g, fogColor.b)), 0.001);
            float x = nuee(uv * 0.42 + vec2(t * 0.006, -t * 0.004)) * 2.0 - 1.0, pli = 1.0 - smoothstep(0.0, 0.13, abs(x + 0.12 * sin(uv.x * 1.3 + t * 0.05)));
            float raies = 0.55 + 0.45 * bruit(vec2(uv.x * 9.0 + uv.y * 7.0, t * 0.22));
            col += toLinear(mix(teinte, teinte.gbr, 0.35 * smoothstep(0.3, 0.8, e))) * pli * pli * raies * smoothstep(0.07, 0.34, e) * nuit * air * 0.17;
        }
    }
#endif
    return col;
}
