#version 120
// Occlusion ambiante (recoins sombres) et lumière rebondie (les couleurs déteignent sur les surfaces voisines),
// calculées à l'écran sur les objets opaques.
#include "/lib/common.glsl"

/*
const int colortex2Format = RGBA8;
*/

uniform sampler2D colortex0;
uniform sampler2D colortex1;
uniform sampler2D colortex2;
uniform sampler2D depthtex0;
uniform mat4 gbufferProjection;
uniform mat4 gbufferProjectionInverse;
uniform float frameTimeCounter;
varying vec2 texcoord;

vec3 viewAt(vec2 uv) {
    float d = texture2D(depthtex0, uv).r;
    vec4 v = gbufferProjectionInverse * vec4(vec3(uv, d) * 2.0 - 1.0, 1.0);
    return v.xyz / v.w;
}

vec2 toScreen(vec3 p) {
    vec4 c = gbufferProjection * vec4(p, 1.0);
    return c.xy / c.w * 0.5 + 0.5;
}

void main() {
    vec3 col = texture2D(colortex0, texcoord).rgb;
    float depth = texture2D(depthtex0, texcoord).r;
    if (depth >= 1.0 || depth < 0.56) { gl_FragData[0] = vec4(col, 1.0); return; } // ciel ou main
    vec3 P = viewAt(texcoord);
    vec3 N = normalize(texture2D(colortex1, texcoord).rgb * 2.0 - 1.0);
    float emissive = texture2D(colortex2, texcoord).b;
    // Repère tangent fixe : pas de trame visible sur les textures (le tramage de Bayer donnait un motif pointillé)
    float ang = 0.7;
    vec3 up = abs(N.y) < 0.99 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0);
    vec3 T = normalize(cross(up, N));
    vec3 B = cross(N, T);
    T = T * cos(ang) + B * sin(ang);
    B = cross(N, T);
    float dist = length(P);

#if SSAO == 1
    float occ = 0.0;
    const int AO_N = 8;
    for (int i = 0; i < AO_N; i++) {
        float fi = (float(i) + 0.5) / float(AO_N);
        float a = fi * 6.2831853 * 2.618;
        float r = sqrt(fi);
        vec3 d = normalize(T * cos(a) * r + B * sin(a) * r + N * sqrt(max(0.0, 1.0 - r * r)));
        vec3 S = P + d * (0.3 + 0.8 * fi);
        vec2 uv = toScreen(S);
        if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) continue;
        float sz = viewAt(uv).z;
        float diff = sz - S.z;
        if (diff > 0.03 && diff < 1.2) occ += 1.0 - smoothstep(0.6, 1.2, diff);
    }
    float ao = 1.0 - occ / float(AO_N) * 1.1 * SSAO_STRENGTH;
    col *= mix(1.0, clamp(ao, 0.15, 1.0), 1.0 - emissive);
#endif

#if GI == 1
    // Un rebond : on ramasse la lumière des surfaces voisines vues par l'hémisphère de la normale
    vec3 gi = vec3(0.0);
    float wsum = 0.0;
    const int GI_N = 6;
    for (int i = 0; i < GI_N; i++) {
        float fi = (float(i) + 0.5) / float(GI_N);
        float a = fi * 6.2831853 * 1.618 + 1.3;
        vec3 d = normalize(T * cos(a) * 0.8 + B * sin(a) * 0.8 + N * 0.6);
        vec3 S = P + d * (1.0 + 2.5 * fi);
        vec2 uv = toScreen(S);
        if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) continue;
        if (texture2D(depthtex0, uv).r >= 1.0) continue;
        vec3 Q = viewAt(uv);
        vec3 toQ = Q - P;
        float l = length(toQ);
        if (l < 0.05 || l > 5.0) continue;
        vec3 dq = toQ / l;
        vec3 Nq = normalize(texture2D(colortex1, uv).rgb * 2.0 - 1.0);
        float w = max(dot(N, dq), 0.0) * max(dot(Nq, -dq), 0.0) / (1.0 + l * l * 0.25);
        gi += texture2D(colortex0, uv).rgb * w;
        wsum += 1.0;
    }
    if (wsum > 0.0) {
        gi /= wsum;
        // la lumière rebondie prend la teinte de la surface qui la reçoit
        vec3 tint = col / max(luma(col), 0.04);
        // seulement la lumière qui vient de surfaces plus éclairées que soi : pas de taches sur les sols sombres
        float lift = max(luma(gi) - luma(col) * 0.5, 0.0);
        col += normalize(gi + 1e-4) * lift * mix(vec3(1.0), clamp(tint, 0.0, 2.0), 0.4) * 0.12 * GI_STRENGTH * (1.0 - smoothstep(32.0, 64.0, dist));
    }
#endif
    /* DRAWBUFFERS:0 */
    gl_FragData[0] = vec4(col, 1.0);
}
