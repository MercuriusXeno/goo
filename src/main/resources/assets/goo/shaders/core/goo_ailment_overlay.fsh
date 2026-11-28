#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:light.glsl>
#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:oit.glsl>
#include <minecraft:globals.glsl>
#include <goo:mingle_noise.glsl>

// A status ailment's overlay over a whole model (decision ailment-overlay-shader-per-ailment):
// one field per pattern, laid over the model's skin coordinates so it rides the body,
// tinted by the ailment's color. The shimmer draws unlit; Chitin's bone plates, the stone, the
// frost and the gel encase the model and take its light. The ailments that mark a mob rather than
// coat it wear the pulsing outline instead (decision ailment-glisten-becomes-a-pulsing-outline).

layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
layout(location = 2) in vec4 ailmentColor;
layout(location = 3) in vec4 lightMapColor;
layout(location = 4) in vec2 skinCoord;
layout(location = 5) in vec3 skinNormal;
layout(location = 6) flat in int pattern;
// The skin's texels across and down, which the noise snaps to and each pattern lays its cells on
// (decision diagnose-and-correct-vines-and-ailment-overlay-assuming-a-square-skin).
layout(location = 7) flat in vec2 skinTexels;

// Under improved transparency the depth bounds and transmittance phases take the alpha alone, and the
// accumulate phase weights the color by the transmittance in front of it
// (decision goo-translucency-draws-through-order-independent-transparency).
#ifndef OIT_ALPHA_ONLY
layout(location = 0) out vec4 fragColor;
#endif

// Must match AilmentPattern's order.
const int PATTERN_PLATES = 0;
const int PATTERN_SHIMMER = 1;
const int PATTERN_STONE = 2;
const int PATTERN_FROST = 3;
const int PATTERN_WOBBLE = 4;
// Bubbles drifting in Weird's gel, and how fast they drift.
// GameTime is the fraction of a 24000-tick day: 300 cycles a day is one every 80 ticks.
const float GEL_CELLS = 14.0;
const float GEL_CYCLES_PER_DAY = 300.0;

// Chitin's bone plates (decision chitin-is-scales-moved-from-crystal): courses of plates across the skin's
// coordinates, each plate three skin texels tall and five wide on a 64-texel skin, every other course set over by
// half a plate as bricks lie; the seam between plates and the shadow where a plate tucks under the course below it,
// as shares of a plate; and how far each plate's nacre sheen strays from the ivory.
const float PLATE_COURSES = 21.0;
const float PLATE_COLUMNS = 13.0;
const float PLATE_SEAM = 0.12;
const float PLATE_TUCK = 0.35;
const float PLATE_NACRE = 0.22;
const vec3 NACRE = vec3(0.86, 0.9, 1.0);
// Noise cells of the ender speckle across the skin's coordinates, and how fast it swirls;
// a cell spans four skin texels (decision mingle-noise-snaps-to-texels).
const float SHIMMER_CELLS = 16.0;
const float SHIMMER_CYCLES_PER_DAY = 900.0;
// Noise cells of the stone grain and of the frost crystals, each several skin texels across.
const float STONE_CELLS = 12.0;
const float FROST_CELLS = 16.0;

// Overlapping bone plates in staggered courses: ivory with its own faint nacre sheen per plate, brightest along the
// plate's top and shadowed toward its lower edge where it tucks under the course below, dark along every seam.
vec4 plateField(vec2 uv, vec3 tint) {
    vec2 grid = vec2(uv.x * PLATE_COLUMNS, uv.y * PLATE_COURSES);
    float course = floor(grid.y);
    grid.x += 0.5 * mod(course, 2.0);
    vec2 plate = floor(grid);
    vec2 inPlate = fract(grid);
    float toSeam = min(min(inPlate.x, 1.0 - inPlate.x), 1.0 - inPlate.y);
    float seam = 1.0 - smoothstep(0.0, PLATE_SEAM, toSeam);
    float tuck = 1.0 - PLATE_TUCK * smoothstep(0.5, 1.0, inPlate.y);
    vec3 bone = mix(tint, NACRE, PLATE_NACRE * mingleHash(ivec3(plate, 1)));
    return vec4(bone * tuck * (1.0 - 0.6 * seam), 0.95);
}

// Speckle swirling in place, the ender warp's glitter.
float shimmerField(vec2 uv, float time) {
    float swirl = mingleValueNoise(vec3(uv * SHIMMER_CELLS, time * SHIMMER_CYCLES_PER_DAY));
    return smoothstep(0.62, 0.85, swirl);
}

void main() {
    float strength = ailmentColor.a;
    vec3 tint = ailmentColor.rgb;
    // Every pattern takes one value per skin texel (decision mingle-noise-snaps-to-texels).
    vec2 skinTexel = mingleTexelSnap(skinCoord, skinTexels);
    // The cell counts run across the skin; down it they scale by the skin's height over its width, so a cell
    // spans as many skin texels down as across on a skin of any shape
    // (decision diagnose-and-correct-vines-and-ailment-overlay-assuming-a-square-skin).
    vec2 cellAspect = vec2(1.0, skinTexels.y / skinTexels.x);
    vec4 color;
    if (pattern == PATTERN_PLATES) {
        vec4 plates = plateField(skinTexel * cellAspect, tint);
        plates.a *= strength;
        color = minecraft_mix_light(Light0_Direction, Light1_Direction, normalize(skinNormal), plates) * lightMapColor;
    } else if (pattern == PATTERN_STONE) {
        float grain = mingleField(vec3(skinTexel * cellAspect * STONE_CELLS, 0.0));
        float crack = 1.0 - smoothstep(0.0, 0.04, abs(grain - 0.5));
        vec4 stone = vec4(tint * mix(0.7, 1.2, grain) * (1.0 - 0.5 * crack), 0.95 * strength);
        color = minecraft_mix_light(Light0_Direction, Light1_Direction, normalize(skinNormal), stone) * lightMapColor;
    } else if (pattern == PATTERN_FROST) {
        float crystals = smoothstep(0.55, 0.8, mingleValueNoise(vec3(skinTexel * cellAspect * FROST_CELLS, 0.0)));
        vec4 frost = vec4(mix(tint, vec3(1.0), crystals * 0.6), (0.35 + 0.5 * crystals) * strength);
        color = minecraft_mix_light(Light0_Direction, Light1_Direction, normalize(skinNormal), frost) * lightMapColor;
    } else if (pattern == PATTERN_WOBBLE) {
        float bubbles = smoothstep(0.6, 0.85, mingleValueNoise(vec3(skinTexel * cellAspect * GEL_CELLS,
                GameTime * GEL_CYCLES_PER_DAY)));
        vec4 gel = vec4(mix(tint, vec3(1.0), bubbles * 0.5), (0.4 + 0.3 * bubbles) * strength);
        color = minecraft_mix_light(Light0_Direction, Light1_Direction, normalize(skinNormal), gel) * lightMapColor;
    } else {
        float shine = 0.0;
        if (pattern == PATTERN_SHIMMER) {
            shine = shimmerField(skinTexel * cellAspect, GameTime);
        }
        color = vec4(tint * (0.5 + 1.2 * shine), (0.2 + 0.7 * shine) * strength);
    }
    if (color.a < 0.01) {
        discard;
    }
    color *= ColorModulator;
#ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, color.a);
#else
    #ifdef OIT_ACCUMULATE
    color = sampleColorForAccumulation(color);
    vec4 fogColor = vec4(FogColor.rgb * color.a, FogColor.a);
    #else
    vec4 fogColor = FogColor;
    #endif
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, fogColor);
#endif
}
