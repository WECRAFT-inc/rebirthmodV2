#version 150

// Étalonnage Rebirth : aberration chromatique sur les bords, halo lumineux, épaule douce, contraste, vignette, grain.
uniform sampler2D DiffuseSampler;
uniform sampler2D BloomSampler;

uniform vec2 InSize;
uniform float Time;
uniform float Intensity;
uniform float BloomStrength;
uniform float Visor;
in vec2 texCoord;
in vec2 oneTexel;
out vec4 fragColor;

float hash(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453); }

// Épaule douce : rien ne change sous 0,8, les hautes lumières (halo compris) s'arrondissent au lieu de saturer.
vec3 shoulder(vec3 c) {
    vec3 over = max(c - 0.8, 0.0);
    return min(c, 0.8) + 0.2 * (1.0 - exp(-over / 0.2));
}

vec3 grade(vec3 base, vec3 col, vec2 d, float r2) {
    col = shoulder(col);
    // Tons moyens légèrement relevés (les ombres ne sont jamais assombries), ombres un peu froides, saturation +8 %
    col = col + 0.10 * col * (1.0 - col);
    float l = dot(col, vec3(0.2126, 0.7152, 0.0722));
    col = mix(col, col * vec3(0.94, 1.0, 1.07), (1.0 - l) * 0.3);
    col = mix(vec3(l), col, 1.08);
    // Vignette, plus marquée derrière une visière de casque
    float vig = smoothstep(0.95, 0.30, sqrt(r2) * (1.1 + 0.25 * Visor));
    col *= mix(1.0, vig, 0.45 + 0.35 * Visor);
    // Grain très fin
    col += (hash(texCoord * InSize + fract(Time) * 97.0) - 0.5) * 0.010;
    return mix(base, clamp(col, 0.0, 1.0), Intensity);
}

vec3 sampleCa(vec2 uv, vec2 d, float r2) {
    float ca = (0.0012 + 0.0045 * Visor) * Intensity * r2 * 4.0;
    vec3 c;
    c.r = texture(DiffuseSampler, uv + d * ca).r;
    c.g = texture(DiffuseSampler, uv).g;
    c.b = texture(DiffuseSampler, uv - d * ca).b;
    return c;
}

void main() {
    vec2 d = texCoord - 0.5;
    float r2 = dot(d, d);
    vec3 base = texture(DiffuseSampler, texCoord).rgb;
    vec3 col = sampleCa(texCoord, d, r2) + texture(BloomSampler, texCoord).rgb * BloomStrength;
    fragColor = vec4(grade(base, col, d, r2), 1.0);
}
