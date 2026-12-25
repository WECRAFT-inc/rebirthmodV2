// Réglages du pack Rebirth (menu « Options du pack » d'Iris / Oculus)
#define SHADOW_QUALITY 2 // [0 1 2 3]
#define SHADOW_SOFTNESS 1.0 // [0.5 1.0 1.5 2.0 3.0]
#define GODRAYS 1 // [0 1]
#define GODRAYS_STRENGTH 1.0 // [0.5 1.0 1.5 2.0]
#define BLOOM_STRENGTH 1.0 // [0.0 0.5 1.0 1.5 2.0]
#define EXPOSURE 1.0 // [0.6 0.8 1.0 1.2 1.4 1.6]
#define SATURATION 1.08 // [0.8 0.9 1.0 1.08 1.2 1.35]
#define WATER_WAVES 1 // [0 1]
#define PLANT_SWAY 1 // [0 1]
#define BLOCKLIGHT_WARMTH 1.0 // [0.0 0.5 1.0 1.5]
#define EMISSIVE_STRENGTH 2.5 // [1.0 1.5 2.5 4.0]
#define VIGNETTE 1 // [0 1]
#define PLANET_MOOD 2 // [0 1 2 3]
#define PLANET_FOG 1 // [0 1]
#define SKY_VEILS 1 // [0 1]
// Éclairage « façon raytracing » (calculé à l'écran)
#define REFLECTIONS 2 // [0 1 2]
#define SSAO 1 // [0 1]
#define SSAO_STRENGTH 1.0 // [0.5 1.0 1.5 2.0]
#define GI 1 // [0 1]
#define GI_STRENGTH 1.0 // [0.5 1.0 1.5 2.0 3.0]

const int shadowMapResolution = 2048; // [1024 2048 3072 4096]
const float shadowDistance = 128.0; // [64.0 96.0 128.0 192.0 256.0]
const float shadowDistanceRenderMul = 1.0;
const float sunPathRotation = -25.0; // [-40.0 -25.0 -10.0 0.0 10.0 25.0 40.0]
const bool shadowHardwareFiltering = true;
const float ambientOcclusionLevel = 1.0;
