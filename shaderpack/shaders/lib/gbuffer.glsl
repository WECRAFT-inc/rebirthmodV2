// Programme générique des objets du monde : blocs, eau, entités, main, particules.
// Variantes : TERRAIN, WATER, ENTITY, PARTICLE, BASIC (sans texture).
#include "/lib/common.glsl"

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 glcolor;
varying vec3 normal;
varying vec3 viewPos;
varying vec3 worldPos;
varying vec4 shadowClip;
varying float blockId;

uniform mat4 gbufferModelView;
#ifdef VSH
uniform mat4 gbufferModelViewInverse;
#else
#include "/lib/sky.glsl"
uniform float fogStart;
uniform float fogEnd;
#endif
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;
uniform vec3 cameraPosition;

#ifdef VSH
attribute vec4 mc_Entity;
attribute vec4 at_tangent;
attribute vec4 mc_midTexCoord;
uniform float frameTimeCounter;

void main() {
    gl_Position = ftransform();
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    normal = normalize(gl_NormalMatrix * gl_Normal);
    viewPos = (gl_ModelViewMatrix * gl_Vertex).xyz;
    vec3 playerPos = (gbufferModelViewInverse * vec4(viewPos, 1.0)).xyz;
    worldPos = playerPos + cameraPosition;
    blockId = mc_Entity.x;
#ifdef TERRAIN
  #if PLANT_SWAY == 1
    // Plantes des mondes : le haut de chaque brin ondule, le pied reste planté
    if (blockId > 10029.5 && blockId < 10031.5) {
        float haut = step(gl_MultiTexCoord0.y, mc_midTexCoord.y), t = frameTimeCounter;
        vec3 d = vec3(sin(t * 1.15 + worldPos.x * 0.7 + worldPos.z * 0.4) * 0.05 + sin(t * 2.7 + worldPos.x * 1.9) * 0.014, 0.0, cos(t * 0.95 + worldPos.z * 0.8 + worldPos.x * 0.3) * 0.05) * haut;
        playerPos += d; viewPos += mat3(gbufferModelView) * d;
        gl_Position = gl_ProjectionMatrix * vec4(viewPos, 1.0);
    }
    // Feuillages : la couronne entière respire, d'un seul mouvement lent, sans ouvrir de joint entre deux blocs
    if (blockId > 10031.5 && blockId < 10033.5) {
        float t = frameTimeCounter; vec3 q = worldPos * 0.23;
        vec3 d = vec3(sin(t * 0.9 + q.x * 2.1 + q.z + q.y * 0.7), 0.45 * sin(t * 1.3 + q.x + q.z * 1.7), cos(t * 0.8 + q.z * 2.3 + q.y * 0.9)) * 0.035;
        playerPos += d; viewPos += mat3(gbufferModelView) * d;
        gl_Position = gl_ProjectionMatrix * vec4(viewPos, 1.0);
    }
  #endif
#endif
    // Décalage le long de la normale : évite l'acné d'ombre
    vec3 wn = mat3(gbufferModelViewInverse) * normal;
    vec3 sp = playerPos + wn * (0.03 + 0.0025 * length(playerPos));
    shadowClip = shadowProjection * (shadowModelView * vec4(sp, 1.0));
}
#endif

#ifdef FSH
uniform sampler2D texture;
uniform sampler2D lightmap;
uniform sampler2DShadow shadowtex0;
uniform sampler2DShadow shadowtex1;
uniform sampler2D shadowcolor0;
uniform vec3 shadowLightPosition;
uniform float rainStrength;
uniform float nightVision;
uniform vec4 entityColor;
uniform int isEyeInWater;

const vec2 POISSON[12] = vec2[12](
    vec2(-0.326, -0.406), vec2(-0.840, -0.074), vec2(-0.696, 0.457), vec2(-0.203, 0.621),
    vec2(0.962, -0.195), vec2(0.473, -0.480), vec2(0.519, 0.767), vec2(0.185, -0.893),
    vec2(0.507, 0.064), vec2(0.896, 0.412), vec2(-0.322, -0.933), vec2(-0.792, -0.598));

vec3 shadowLight(float NdotL) {
#if SHADOW_QUALITY == 0
    return vec3(1.0);
#else
    if (NdotL <= 0.0) return vec3(0.0);
    vec3 p = distortShadow(shadowClip.xyz / shadowClip.w) * 0.5 + 0.5;
    // Au-delà de la carte d'ombres, on ne sait plus ce qui est caché : la part éclairée d'un relief dépend de la hauteur du soleil.
    // Rasant, presque tout est à l'ombre de quelque chose ; sans cela, l'horizon entier virait au blanc.
    vec3 lw = normalize(mat3(gbufferModelViewInverse) * shadowLightPosition);
    vec3 loin = vec3(mix(0.10, 0.94, smoothstep(0.02, 0.62, lw.y)));
    float bord = smoothstep(0.80, 0.97, max(length(shadowClip.xy / shadowClip.w), length(viewPos) / shadowDistance));
    if (bord >= 1.0 || p.x <= 0.0 || p.x >= 1.0 || p.y <= 0.0 || p.y >= 1.0 || p.z >= 1.0) return loin;
    p.z -= 0.00015;
    float r = SHADOW_SOFTNESS * (1.0 + float(SHADOW_QUALITY)) / float(shadowMapResolution);
    float ang = bayer4(gl_FragCoord.xy) * 6.2831853;
    mat2 rot = mat2(cos(ang), sin(ang), -sin(ang), cos(ang));
    int n = SHADOW_QUALITY == 1 ? 4 : SHADOW_QUALITY == 2 ? 8 : 12;
    float vis = 0.0, opaque = 0.0;
    for (int i = 0; i < 12; i++) {
        if (i >= n) break;
        vec2 o = rot * POISSON[i] * r;
        vis += shadow2D(shadowtex0, vec3(p.xy + o, p.z)).r;
        opaque += shadow2D(shadowtex1, vec3(p.xy + o, p.z)).r;
    }
    vis /= float(n);
    opaque /= float(n);
    // Ombre colorée à travers le verre teinté
    vec3 tint = toLinear(texture2D(shadowcolor0, p.xy).rgb);
    return mix(mix(vec3(vis), tint * opaque, clamp(opaque - vis, 0.0, 1.0)), loin, bord);
#endif
}

/** surcouche : couche lumineuse posée à pleine lumière par le modèle, elle garde sa couleur ; feuille : part de lumière qui traverse. */
vec3 lighting(vec3 albedo, vec3 n, vec2 lm, float emissive, float surcouche, float feuille) {
    float s = sin(sunAngle * 6.2831853);
    float dayF = smoothstep(-0.06, 0.08, s);
    float low = 1.0 - smoothstep(0.0, 0.35, abs(s));
    vec3 sunCol = vec3(1.0, 0.93, 0.84) * 1.5;
    sunCol = mix(sunCol, vec3(1.0, 0.55, 0.28) * 1.5, low * dayF);
    vec3 teinte = fogColor / max(max(fogColor.r, max(fogColor.g, fogColor.b)), 0.001);
    sunCol *= mix(vec3(1.0), teinte / max(luma(teinte), 0.4), 0.35 * airDuLieu());   // le soleil prend la couleur de l'air qu'il traverse
    vec3 moonCol = vec3(0.22, 0.30, 0.48) * 0.22;
    vec3 directCol = mix(moonCol, sunCol, dayF) * (1.0 - rainStrength * 0.85);

    vec3 L = normalize(shadowLightPosition);
#ifdef PARTICLE
    float NdotL = 0.6;
#else
    float NdotL = max(dot(n, L), 0.0);
    NdotL = mix(NdotL, 0.35 + 0.45 * abs(dot(n, L)), feuille);
#endif
    float skyL = lm.y * lm.y;
    vec3 skyTint = toLinear(skyColor);
    skyTint = mix(vec3(luma(skyTint)), skyTint, 0.45);
    vec3 skyAmb = mix(vec3(0.025, 0.032, 0.06), skyTint * 0.5 + 0.08, dayF) * skyL;
    skyAmb += teinte * 0.055 * (1.0 - dayF) * airDuLieu() * skyL;   // la nuit d'un monde a sa couleur : on y devine les formes
    float bl = lm.x;
    vec3 warm = mix(vec3(1.0), vec3(1.0, 0.68, 0.42), 0.6 * BLOCKLIGHT_WARMTH);
    vec3 blockCol = warm * (pow(bl, 4.0) * 2.0 + pow(bl, 1.6) * 0.22);
    // Lumière du bord : le mod teinte et fait varier la table de lumière du jeu (alertes, avaries, A.T.L.A.S.) ; blanche partout ailleurs
    vec3 bord = clamp(texture2D(lightmap, vec2(31.0, 1.0) / 32.0).rgb * 1.03, 0.0, 1.0);
    blockCol *= bord; emissive *= mix(1.0, max(bord.r, max(bord.g, bord.b)), max(step(lm.y, 0.985), 1.0 - step(0.5, abs(blockId - 10013.0))));
    vec3 amb = vec3(0.03) + vec3(nightVision * 0.6);
    vec3 direct = directCol * NdotL * shadowLight(NdotL) * smoothstep(0.0, 0.3, lm.y);
    vec3 light = mix(amb + skyAmb + blockCol + direct, vec3(0.55), surcouche);
    return albedo * light * EXPOSURE + albedo * emissive * EMISSIVE_STRENGTH;
}

vec3 waveNormal(vec3 wp) {
    float t = frameTimeCounter;
    float dx = 0.0, dz = 0.0;
    dx += cos(wp.x * 1.7 + t * 1.3) * 0.06 + cos(wp.x * 0.6 + wp.z * 0.9 + t * 0.9) * 0.08;
    dz += cos(wp.z * 1.9 - t * 1.1) * 0.06 + cos(wp.z * 0.7 - wp.x * 0.8 + t * 0.7) * 0.08;
    dx += cos((wp.x + wp.z) * 3.1 + t * 2.3) * 0.025;
    dz += cos((wp.z - wp.x) * 2.9 - t * 2.1) * 0.025;
    return normalize(vec3(-dx, 1.0, -dz));
}

void main() {
#if defined BASIC || defined ECLAIR
    vec4 c = glcolor;
#else
    vec4 c = texture2D(texture, texcoord) * glcolor;
#endif
#ifdef ENTITY
    c.rgb = mix(c.rgb, entityColor.rgb, entityColor.a);
#endif
#ifdef ECLAIR
    if (c.a < 0.004) discard;   // aurores, halos, faisceaux : ils s'éteignent en fondu, sans bord net
#else
    if (c.a < 0.1) discard;
#endif
    vec2 lm = clamp((lmcoord - 1.0 / 32.0) * 16.0 / 15.0, 0.0, 1.0);
    vec3 albedo = toLinear(c.rgb);
    vec3 n = normalize(normal);
    float emissive = 0.0, surcouche = 0.0, feuille = 0.0;
#if defined TERRAIN || defined WATER
    if (blockId > 10010.5 && blockId < 10012.5 || abs(blockId - 10031.0) < 0.5 || abs(blockId - 10033.0) < 0.5) {
        // Lumières des mondes : la couche à 15/15 brille franchement, le reste du bloc par ses seuls pixels clairs
        float l = luma(c.rgb), m = max(c.r, max(c.g, c.b));
        surcouche = step(0.985, lm.x) * step(0.985, lm.y);
        emissive = mix(smoothstep(0.55, 0.95, m) * (blockId < 10011.5 ? 0.35 : 0.22), 0.25 + 0.75 * m * m, surcouche);
        // La nuit, ce qui vit et luit prend le dessus
        if (blockId > 10030.5) emissive *= 1.0 + 0.9 * smoothstep(0.48, 0.54, sunAngle) * (1.0 - smoothstep(0.96, 1.0, sunAngle));
        if (abs(blockId - 10012.0) < 0.5) emissive += 0.35 * pow(1.0 - abs(dot(n, normalize(viewPos))), 3.0) * m;
    }
    if (abs(blockId - 10013.0) < 0.5) {
        surcouche = step(0.985, lm.x) * step(0.985, lm.y);
        float m = max(c.r, max(c.g, c.b));
        emissive = surcouche * (0.1 + 0.9 * m * m);
    }
    if (blockId > 10029.5 && blockId < 10033.5) feuille = blockId < 10031.5 ? 0.75 : 0.6;
#endif
#if defined TERRAIN
    if (abs(blockId - 10010.0) < 0.5) {
        // Sources de lumière : les pixels clairs de la texture brillent
        float l = luma(c.rgb);
        emissive = smoothstep(0.35, 0.85, l);
    }
#endif
    vec3 col = lighting(albedo, n, lm, emissive, surcouche, feuille);
    float alpha = c.a;
    float material = 0.0;
    // Brillance : métaux et sols polis reflètent la scène (colortex2.r)
    float gloss = 0.0;
#if defined TERRAIN || defined WATER
    if (abs(blockId - 10020.0) < 0.5) gloss = 0.45;
    else if (abs(blockId - 10021.0) < 0.5) gloss = 0.1;
    else if (abs(blockId - 10022.0) < 0.5) gloss = 0.35;
    else if (abs(blockId - 10012.0) < 0.5) gloss = 0.25;
#endif
#ifdef BLOCK_ENTITY
    gloss = 0.0;
#endif
    vec3 outN = n;
#ifdef WATER
    if (abs(blockId - 10008.0) < 0.5) {
        material = 1.0;
        vec3 wn = vec3(0.0, 1.0, 0.0);
    #if WATER_WAVES == 1
        wn = waveNormal(worldPos);
    #endif
        vec3 vn = normalize(mat3(gbufferModelView) * wn);
        if (abs(dot(n, normalize(mat3(gbufferModelView) * vec3(0.0, 1.0, 0.0)))) < 0.5) vn = n;
        outN = vn;
        gloss = 1.0;
        vec3 V = normalize(-viewPos);
        float fres = 0.02 + 0.98 * pow(1.0 - max(dot(vn, V), 0.0), 5.0);
        vec3 sky = toLinear(skyColor) * 1.3 * smoothstep(0.0, 0.5, lm.y);
        vec3 H = normalize(normalize(shadowLightPosition) + V);
        float spec = pow(max(dot(vn, H), 0.0), 180.0) * 6.0 * smoothstep(0.0, 0.3, lm.y);
        vec3 sunCol = vec3(1.0, 0.9, 0.75) * smoothstep(-0.06, 0.08, sin(sunAngle * 6.2831853));
        col = col * (1.0 - fres) + sky * fres + sunCol * spec * shadowLight(1.0);
        alpha = mix(0.55, 0.95, fres) * c.a;
        if (isEyeInWater == 1) alpha = 0.4;
    }
#endif
#if PLANET_FOG == 1
    // Brume du monde : la distance rend à chacun la couleur du ciel derrière lui. Rien dans le vide.
    float air = airDuLieu(), loin = length(viewPos);
    if (air > 0.0 && isEyeInWater == 0 && fogEnd > 1.0 && fogEnd < 4096.0) {
        float f = smoothstep(fogStart, fogEnd, loin); f = max(f, (1.0 - exp(-loin * 0.0022)) * 0.8) * air;
        vec3 dir = normalize(mat3(gbufferModelViewInverse) * viewPos); dir.y = clamp(dir.y, -0.05, 0.6);
        col = mix(col, airCiel(normalize(dir), false), f * (1.0 - emissive * 0.45));
        gloss *= 1.0 - f;
    }
#endif
    /* DRAWBUFFERS:012 */
    gl_FragData[0] = vec4(col, alpha);
    gl_FragData[1] = vec4(outN * 0.5 + 0.5, 1.0);
    gl_FragData[2] = vec4(gloss, material, emissive, lm.y);
}
#endif
