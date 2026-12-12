// Ciel, nuages, météo, yeux d'araignée, faisceaux : couleur telle quelle (linéarisée), avec un gain pour les émissifs.
#include "/lib/common.glsl"
varying vec2 texcoord;
varying vec4 glcolor;
#ifdef VSH
void main() {
    gl_Position = ftransform();
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    glcolor = gl_Color;
}
#endif
#ifdef FSH
uniform sampler2D texture;
void main() {
#ifdef NOTEX
    vec4 c = glcolor;
#else
    vec4 c = texture2D(texture, texcoord) * glcolor;
#endif
#ifndef KEEP_ALPHA
    if (c.a < 0.01) discard;
#endif
    vec3 col = toLinear(c.rgb);
#ifdef GAIN
    col *= GAIN;
#endif
    /* DRAWBUFFERS:0 */
    gl_FragData[0] = vec4(col, c.a);
}
#endif
