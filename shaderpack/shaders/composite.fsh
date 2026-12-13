#version 120
// Brume de bordure, eau vue de dessous, rayons de lumière (volumétrique à travers la carte d'ombres).
#include "/lib/common.glsl"

/*
const int colortex0Format = RGBA16F;
const int colortex1Format = RGBA8;
const vec4 colortex0ClearColor = vec4(0.0, 0.0, 0.0, 1.0);
const vec4 colortex1ClearColor = vec4(0.5, 0.5, 1.0, 0.0);
const vec4 colortex2ClearColor = vec4(0.0, 0.0, 0.0, 0.0);
const int colortex2Format = RGBA8;
*/

uniform sampler2D colortex0;
uniform sampler2D colortex1;
uniform sampler2D colortex2;
uniform sampler2D depthtex0;
uniform mat4 gbufferProjection;
uniform vec3 skyColor;
uniform sampler2DShadow shadowtex0;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelViewInverse;
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;
uniform vec3 shadowLightPosition;
uniform vec3 fogColor;
uniform float sunAngle;
uniform float rainStrength;
uniform float far;
uniform float viewWidth;
uniform float viewHeight;
uniform int isEyeInWater;
uniform ivec2 eyeBrightnessSmooth;

varying vec2 texcoord;

float hg(float c, float g) {
    float g2 = g * g;
    return (1.0 - g2) / (4.0 * PI * pow(1.0 + g2 - 2.0 * g * c, 1.5));
}

vec3 viewAt(vec2 uv) {
    float d = texture2D(depthtex0, uv).r;
    vec4 v = gbufferProjectionInverse * vec4(vec3(uv, d) * 2.0 - 1.0, 1.0);
    return v.xyz / v.w;
}

vec3 toScreen3(vec3 p) {
    vec4 c = gbufferProjection * vec4(p, 1.0);
    return c.xyz / c.w * 0.5 + 0.5;
}

/** Reflet de la scène par lancer de rayon à l'écran ; a = 1 si le rayon touche quelque chose. */
vec4 traceReflection(vec3 P, vec3 R, float dither) {
    vec3 pos = P + R * 0.08;
    float stepLen = 0.25 + dither * 0.25;
    for (int i = 0; i < 28; i++) {
        vec3 prev = pos;
        pos += R * stepLen;
        stepLen *= 1.22;
        vec3 sp = toScreen3(pos);
        if (sp.x < 0.0 || sp.x > 1.0 || sp.y < 0.0 || sp.y > 1.0 || sp.z > 1.0 || pos.z > -0.05) break;
        float sceneZ = viewAt(sp.xy).z;
        float diff = sceneZ - pos.z;
        if (diff > 0.0 && diff < max(0.5, stepLen * 1.5)) {
            // affinage par dichotomie
            vec3 a = prev, b = pos;
            for (int k = 0; k < 5; k++) {
                vec3 m = (a + b) * 0.5;
                vec3 ms = toScreen3(m);
                if (viewAt(ms.xy).z - m.z > 0.0) b = m; else a = m;
            }
            vec3 hs = toScreen3(b);
            if (texture2D(depthtex0, hs.xy).r >= 1.0) break;
            vec2 e = smoothstep(0.0, 0.08, hs.xy) * smoothstep(0.0, 0.08, 1.0 - hs.xy);
            return vec4(texture2D(colortex0, hs.xy).rgb, e.x * e.y);
        }
    }
    return vec4(0.0);
}

void main() {
    vec3 col = texture2D(colortex0, texcoord).rgb;
    float depth = texture2D(depthtex0, texcoord).r;
    vec4 v = gbufferProjectionInverse * vec4(vec3(texcoord, depth) * 2.0 - 1.0, 1.0);
    vec3 viewPos = v.xyz / v.w;
    float dist = length(viewPos);
    bool sky = depth >= 1.0;

#if REFLECTIONS > 0
    // Reflets : eau, verre, métaux et sols polis reflètent ce qui les entoure
    vec4 mat = texture2D(colortex2, texcoord);
    bool water = mat.g > 0.5;
    if (!sky && mat.r > 0.01 && (REFLECTIONS == 2 || water) && texture2D(colortex1, texcoord).a > 0.5) {
        vec3 N = normalize(texture2D(colortex1, texcoord).rgb * 2.0 - 1.0);
        vec3 V = normalize(viewPos);
        float cosT = max(dot(-V, N), 0.0);
        float base = water ? 0.02 : mat.r * 0.6;
        float fres = base + (1.0 - base) * pow(1.0 - cosT, 5.0);
        fres *= water ? 1.0 : mat.r * 1.6;
        if (fres > 0.01) {
            vec3 R = reflect(V, N);
            vec4 hit = traceReflection(viewPos, R, bayer4(gl_FragCoord.xy));
            vec3 env = toLinear(skyColor) * 0.6 * smoothstep(0.2, 0.8, mat.a);
            vec3 refl = mix(env, hit.rgb, hit.a);
            col = mix(col, refl, clamp(fres, 0.0, water ? 0.9 : 0.6));
        }
    }
#endif
    // Pas de brouillard de bordure : dans l'espace, planètes et astres sont dessinés bien au-delà du champ de vision.
    // Sous l'eau : absorption bleu-vert
    if (isEyeInWater == 1) {
        float d = sky ? 48.0 : min(dist, 48.0);
        col *= exp(-d * vec3(0.30, 0.09, 0.06));
        col += vec3(0.002, 0.012, 0.016) * (1.0 - exp(-d * 0.15));
    }

#if GODRAYS == 1
    float s = sin(sunAngle * 6.2831853);
    float dayF = smoothstep(-0.04, 0.1, s);
    if (dayF > 0.0 && isEyeInWater == 0) {
        vec3 dir = normalize(viewPos);
        float cosA = dot(dir, normalize(shadowLightPosition));
        float march = min(sky ? 64.0 : dist, 64.0);
        const int STEPS = 12;
        float dither = bayer4(gl_FragCoord.xy);
        vec3 playerDir = mat3(gbufferModelViewInverse) * dir;
        float lit = 0.0;
        for (int i = 0; i < STEPS; i++) {
            float t = (float(i) + dither) / float(STEPS) * march;
            vec3 p = playerDir * t;
            vec4 sc = shadowProjection * (shadowModelView * vec4(p, 1.0));
            vec3 sp = distortShadow(sc.xyz / sc.w) * 0.5 + 0.5;
            if (sp.x > 0.0 && sp.x < 1.0 && sp.y > 0.0 && sp.y < 1.0) lit += shadow2D(shadowtex0, sp).r;
            else lit += 1.0;
        }
        lit /= float(STEPS);
        float indoor = 1.0 - float(eyeBrightnessSmooth.y) / 240.0;
        float density = 0.010 * (0.35 + 0.9 * indoor) * (1.0 + rainStrength * 2.0) * march / 64.0;
        vec3 sunCol = mix(vec3(1.0, 0.9, 0.78), vec3(1.0, 0.55, 0.3), 1.0 - smoothstep(0.0, 0.35, abs(s)));
        col += sunCol * lit * density * hg(cosA, 0.65) * 40.0 * dayF * GODRAYS_STRENGTH;
    }
#endif
    /* DRAWBUFFERS:0 */
    gl_FragData[0] = vec4(col, 1.0);
}
