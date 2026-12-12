#version 120
// Brume de bordure, eau vue de dessous, rayons de lumière (volumétrique à travers la carte d'ombres).
#include "/lib/common.glsl"

/*
const int colortex0Format = RGBA16F;
const int colortex1Format = RGBA8;
const vec4 colortex0ClearColor = vec4(0.0, 0.0, 0.0, 1.0);
*/

uniform sampler2D colortex0;
uniform sampler2D depthtex0;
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

void main() {
    vec3 col = texture2D(colortex0, texcoord).rgb;
    float depth = texture2D(depthtex0, texcoord).r;
    vec4 v = gbufferProjectionInverse * vec4(vec3(texcoord, depth) * 2.0 - 1.0, 1.0);
    vec3 viewPos = v.xyz / v.w;
    float dist = length(viewPos);
    bool sky = depth >= 1.0;

    // Bordure du champ de vision : fondu vers la couleur du brouillard
    if (!sky) {
        float edge = smoothstep(far * 0.75, far, dist);
        col = mix(col, toLinear(fogColor), edge);
    }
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
