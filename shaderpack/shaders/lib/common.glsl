#include "/lib/settings.glsl"

const float PI = 3.14159265;

vec3 toLinear(vec3 c) { return pow(max(c, 0.0), vec3(2.2)); }
vec3 toGamma(vec3 c) { return pow(max(c, 0.0), vec3(1.0 / 2.2)); }
float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }

// Distorsion de la carte d'ombres : plus de détail près du joueur.
vec3 distortShadow(vec3 p) {
    float d = length(p.xy);
    p.xy /= d * 0.85 + 0.15;
    p.z *= 0.2;
    return p;
}

// Bruit de Bayer 4×4 pour casser les marches (rayons, ombres)
float bayer4(vec2 p) {
    ivec2 i = ivec2(mod(p, 4.0));
    int idx = i.x + i.y * 4;
    float m[16] = float[16](0.0, 8.0, 2.0, 10.0, 12.0, 4.0, 14.0, 6.0, 3.0, 11.0, 1.0, 9.0, 15.0, 7.0, 13.0, 5.0);
    return m[idx] / 16.0;
}
