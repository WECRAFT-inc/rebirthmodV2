#version 120
#include "/lib/common.glsl"
varying vec2 texcoord;
varying vec4 glcolor;
attribute vec4 mc_Entity;
void main() {
    gl_Position = ftransform();
    gl_Position.xyz = distortShadow(gl_Position.xyz);
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    glcolor = gl_Color;
    // L'eau ne projette pas d'ombre (la lumière la traverse)
    if (abs(mc_Entity.x - 10008.0) < 0.5) gl_Position = vec4(10.0);
}
