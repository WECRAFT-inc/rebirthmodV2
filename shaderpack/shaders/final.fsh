#version 120
#extension GL_ARB_shader_texture_lod : enable
// Halo lumineux (mipmaps), exposition, courbe filmique ACES, saturation, vignette.
#include "/lib/common.glsl"

const bool colortex0MipmapEnabled = true;

uniform sampler2D colortex0;
uniform float viewWidth;
uniform float viewHeight;
uniform vec3 fogColor;
varying vec2 texcoord;

vec3 aces(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

void main() {
    vec3 col = texture2D(colortex0, texcoord).rgb;
    vec3 bloom = vec3(0.0);
    float wsum = 0.0;
    for (int i = 2; i <= 6; i++) {
        float w = 1.0 / float(i);
        bloom += texture2DLod(colortex0, texcoord, float(i)).rgb * w;
        wsum += w;
    }
    bloom /= wsum;
    // Ce qui dépasse 1 (sources, soleil) diffuse le plus
    vec3 hot = max(bloom - 0.9, 0.0);
    col += (bloom * 0.025 + hot * 0.3) * BLOOM_STRENGTH;
    col = aces(col * 1.1);
    float l = luma(col);
    col = mix(vec3(l), col, SATURATION);
#if PLANET_MOOD > 0
    // Ambiance du lieu : l'air de chaque planète teinte l'image (Mars rousse, Rethium violet) ; rien dans l'espace, où l'air est noir
    float air = max(fogColor.r, max(fogColor.g, fogColor.b));
    vec3 tint = fogColor / max(air, 0.001);
    tint /= max(luma(tint), 0.2);
    col = mix(col, col * tint, smoothstep(0.12, 0.45, air) * float(PLANET_MOOD) * 0.16 * (1.0 - l * 0.5));
#endif
#if VIGNETTE == 1
    vec2 d = texcoord - 0.5;
    col *= 1.0 - dot(d, d) * 0.55;
#endif
    col = toGamma(col);
    col += (bayer4(gl_FragCoord.xy) - 0.5) / 255.0;
    gl_FragColor = vec4(col, 1.0);
}
