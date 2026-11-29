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
// tinted by the ailment's color. The facets and the shimmer draw unlit; the stone, the frost
// and the gel encase the model and take its light. The ailments that mark a mob rather than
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
const int PATTERN_FACETS = 0;
const int PATTERN_SHIMMER = 1;
const int PATTERN_STONE = 2;
const int PATTERN_FROST = 3;
const int PATTERN_WOBBLE = 4;
const int PATTERN_DRIFTING_SHIMMER = 5;
// Bubbles drifting in Weird's gel, and how fast they drift.
// GameTime is the fraction of a 24000-tick day: 300 cycles a day is one every 80 ticks.
const float GEL_CELLS = 14.0;
const float GEL_CYCLES_PER_DAY = 300.0;

const float TAU = 6.2831853;
// Diamond facets across the skin's coordinates.
const float FACET_CELLS = 24.0;
const float FACET_EDGE = 0.08;
const float FACET_FLASH_CYCLES_PER_DAY = 600.0;
// Noise cells of the ender speckle across the skin's coordinates, and how fast it swirls;
// a cell spans four skin texels (decision mingle-noise-snaps-to-texels).
const float SHIMMER_CELLS = 16.0;
const float SHIMMER_CYCLES_PER_DAY = 900.0;
// How far the drifting shimmer's specks wander from home, in noise cells, and the far layer's cells against
// the near layer's. Every drift frequency is whole cycles a day, so the paths stay seamless when the day wraps.
const float DRIFT_CELLS = 1.6;
const float DRIFT_FAR_SCALE = 1.6;
// Noise cells of the stone grain and of the frost crystals, each several skin texels across.
const float STONE_CELLS = 12.0;
const float FROST_CELLS = 16.0;

vec2 turned(vec2 uv, float angle) {
    float c = cos(angle);
    float s = sin(angle);
    return vec2(c * uv.x - s * uv.y, s * uv.x + c * uv.y);
}

// Diamond cells along their edges, each flashing in its own turn.
float facetField(vec2 uv, float time) {
    vec2 diamond = turned(uv * FACET_CELLS, 0.7853982);
    vec2 inCell = fract(diamond);
    float toEdge = min(min(inCell.x, 1.0 - inCell.x), min(inCell.y, 1.0 - inCell.y));
    float edge = 1.0 - smoothstep(0.0, FACET_EDGE, toEdge);
    float phase = mingleHash(ivec3(floor(diamond), 0)) * TAU;
    float flash = pow(0.5 + 0.5 * sin(time * TAU * FACET_FLASH_CYCLES_PER_DAY + phase), 8.0);
    return max(edge, flash);
}

// Speckle swirling in place, the ender warp's glitter.
float shimmerField(vec2 uv, float time) {
    float swirl = mingleValueNoise(vec3(uv * SHIMMER_CELLS, time * SHIMMER_CYCLES_PER_DAY));
    return smoothstep(0.62, 0.85, swirl);
}

// The shimmer's speckle with its specks travelling: a near layer and a finer far layer each wander on looping
// paths built from several whole-cycles-a-day waves, so they cross, merge and part instead of swelling in place.
float driftingShimmerField(vec2 uv, float time) {
    float turn = time * TAU;
    vec2 nearDrift = DRIFT_CELLS * vec2(sin(turn * 37.0) + 0.5 * sin(turn * 89.0 + 1.3),
            cos(turn * 43.0) + 0.5 * cos(turn * 71.0 + 2.1));
    vec2 farDrift = DRIFT_CELLS * vec2(cos(turn * 29.0 + 0.7) + 0.5 * sin(turn * 103.0),
            sin(turn * 47.0 + 1.9) + 0.5 * cos(turn * 83.0));
    float near = mingleValueNoise(vec3(uv * SHIMMER_CELLS + nearDrift, time * SHIMMER_CYCLES_PER_DAY));
    float far = mingleValueNoise(vec3(uv * SHIMMER_CELLS * DRIFT_FAR_SCALE + farDrift + 23.0,
            time * SHIMMER_CYCLES_PER_DAY * 0.7 + 11.0));
    return max(smoothstep(0.62, 0.85, near), 0.8 * smoothstep(0.64, 0.86, far));
}

void main() {
    float strength = ailmentColor.a;
    vec3 tint = ailmentColor.rgb;
    // The noise patterns take one value per skin texel; the facets read no noise and keep the
    // smooth coordinate (decision mingle-noise-snaps-to-texels).
    vec2 skinTexel = mingleTexelSnap(skinCoord, skinTexels);
    // The cell counts run across the skin; down it they scale by the skin's height over its width, so a cell
    // spans as many skin texels down as across on a skin of any shape
    // (decision diagnose-and-correct-vines-and-ailment-overlay-assuming-a-square-skin).
    vec2 cellAspect = vec2(1.0, skinTexels.y / skinTexels.x);
    vec4 color;
    if (pattern == PATTERN_STONE) {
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
        if (pattern == PATTERN_FACETS) {
            shine = facetField(skinCoord * cellAspect, GameTime);
        } else if (pattern == PATTERN_SHIMMER) {
            shine = shimmerField(skinTexel * cellAspect, GameTime);
        } else if (pattern == PATTERN_DRIFTING_SHIMMER) {
            shine = driftingShimmerField(skinTexel * cellAspect, GameTime);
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
