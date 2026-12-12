#version 150

// Extraction des zones lumineuses (lampes, écrans, étoiles, faisceaux) pour le halo.
uniform sampler2D DiffuseSampler;
uniform float Threshold;
in vec2 texCoord;
in vec2 oneTexel;
out vec4 fragColor;

void main() {
    vec3 c = texture(DiffuseSampler, texCoord).rgb;
    float l = max(max(c.r, c.g), c.b);
    float w = smoothstep(Threshold, 1.0, l);
    fragColor = vec4(c * w, 1.0);
}
