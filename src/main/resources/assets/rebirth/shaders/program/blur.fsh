#version 150

// Flou gaussien séparable à 9 prises, pas écarté par Radius (en pixels).
uniform sampler2D DiffuseSampler;
uniform vec2 BlurDir;
uniform float Radius;
in vec2 texCoord;
in vec2 oneTexel;
out vec4 fragColor;

void main() {
    vec2 step = oneTexel * BlurDir * (Radius / 4.0);
    vec3 acc = texture(DiffuseSampler, texCoord).rgb * 0.2270;
    acc += (texture(DiffuseSampler, texCoord + step * 1.0).rgb + texture(DiffuseSampler, texCoord - step * 1.0).rgb) * 0.1945;
    acc += (texture(DiffuseSampler, texCoord + step * 2.0).rgb + texture(DiffuseSampler, texCoord - step * 2.0).rgb) * 0.1216;
    acc += (texture(DiffuseSampler, texCoord + step * 3.0).rgb + texture(DiffuseSampler, texCoord - step * 3.0).rgb) * 0.0541;
    acc += (texture(DiffuseSampler, texCoord + step * 4.0).rgb + texture(DiffuseSampler, texCoord - step * 4.0).rgb) * 0.0162;
    fragColor = vec4(acc, 1.0);
}
