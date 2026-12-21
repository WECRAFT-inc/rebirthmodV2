#version 150

// Lentille du trou de ver : on lit l'image déjà dessinée à l'endroit dévié, mais seulement là où c'est du ciel
// (profondeur au plan lointain). Si l'endroit dévié tombe sur le vaisseau, on cherche plus loin vers l'extérieur.
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec2 Center;

in vec2 texCoord0;
out vec4 fragColor;

void main() {
    vec2 uv = texCoord0;
    vec2 d = uv - Center;
    bool sky = false;
    for (int i = 0; i < 10; i++) {
        vec2 s = clamp(Center + d * (1.0 + 0.15 * float(i)), vec2(0.001), vec2(0.999));
        if (texture(Sampler1, s).r >= 0.99999) { uv = s; sky = true; break; }
    }
    vec3 col = sky ? texture(Sampler0, uv).rgb : vec3(0.008, 0.012, 0.025);
    fragColor = vec4(col, 1.0);
}
