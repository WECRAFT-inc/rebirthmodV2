#version 120
// Fond du ciel : sur une planète, l'air calculé pixel par pixel ; les étoiles et l'éventail du couchant gardent leur dessin.
#include "/lib/common.glsl"
#include "/lib/sky.glsl"
varying vec4 glcolor;
uniform mat4 gbufferProjectionInverse;
uniform float viewWidth;
uniform float viewHeight;
uniform int renderStage;
#ifndef MC_RENDER_STAGE_SKY
#define MC_RENDER_STAGE_SKY 1
#endif
#ifndef MC_RENDER_STAGE_SUNSET
#define MC_RENDER_STAGE_SUNSET 2
#endif
#ifndef MC_RENDER_STAGE_VOID
#define MC_RENDER_STAGE_VOID 7
#endif
void main() {
    vec4 c = glcolor;
    vec3 col = toLinear(c.rgb);
    float air = airDuLieu();
    if (renderStage == MC_RENDER_STAGE_SKY || renderStage == MC_RENDER_STAGE_VOID) {
        vec4 v = gbufferProjectionInverse * vec4(gl_FragCoord.xy / vec2(viewWidth, viewHeight) * 2.0 - 1.0, 1.0, 1.0);
        col = mix(col, airCiel(normalize(mat3(gbufferModelViewInverse) * (v.xyz / v.w)), true), air);
    } else if (renderStage == MC_RENDER_STAGE_SUNSET) c.a = c.a * c.a * 0.75;   // mélange en lumière linéaire : sans cela, le bord de l'éventail se voit
    /* DRAWBUFFERS:0 */
    gl_FragData[0] = vec4(col, c.a);
}
