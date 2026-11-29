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
// tinted by the ailment's color. The shimmer draws unlit; Chitin's bone scales, the stone, the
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
const int PATTERN_SCALES = 0;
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
// Chitin's bone scales (decision chitin-is-scales-moved-from-crystal), as the operator approved them from a drawn
// preview (operator UAT 2026-11-28): small pointed scales in rows, each row lying over the row below so a scale's
// pointed tip covers the shoulders of the two under it, divided by a thin seam along each scale's edge and no gap.
// Sizes are in skin texels: each scale's half width and half height, the spacing across a row and between rows,
// and the seam's width; the scales read on the skin's smooth coordinate, since a scale two texels wide has too few
// texels to round.
const float SCALE_HALF_WIDTH = 1.05;
const float SCALE_HALF_HEIGHT = 1.7;
const float SCALE_SPACING_ACROSS = 2.0;
const float SCALE_SPACING_DOWN = 2.0;
const float SCALE_SEAM = 0.12;
const float SCALE_NACRE = 0.18;
// How opaque the scales draw over the skin, which shows through them (operator UAT 2026-11-28: the scales covered
// the whole model).
const float SCALE_OPACITY = 0.45;
// The pixels a scale is drawn in across one skin texel, the resolution the operator picked from a preview
// scaled down to 8, 4, 2 and 1 a texel (operator UAT 2026-11-28: the smooth scales read too high res).
const float SCALE_PIXELS_PER_TEXEL = 4.0;
const vec3 NACRE = vec3(0.86, 0.9, 1.0);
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

// Whether a point lies in a scale about a center: rounded above its middle, narrowing to a point below it.
bool inScale(vec2 point, vec2 center, float halfWidth, float halfHeight) {
    float across = abs(point.x - center.x) / halfWidth;
    float down = (point.y - center.y) / halfHeight;
    if (down < -1.0 || down > 1.0) {
        return false;
    }
    float width = sqrt(max(0.0, 1.0 - down * down));
    if (down > 0.0) {
        width *= pow(1.0 - down, 0.35);
    }
    return across <= width;
}

// The scale covering a point, the row above lying over the row below: ivory with a faint nacre sheen of the scale's
// own, darker where it tucks under the scale above and lighter toward its tip, a thin dark seam along its edge.
vec4 scaleField(vec2 uv, vec3 tint) {
    vec2 point = (floor(uv * skinTexels.x * SCALE_PIXELS_PER_TEXEL) + 0.5) / SCALE_PIXELS_PER_TEXEL;
    int firstRow = int(floor(point.y / SCALE_SPACING_DOWN)) - 2;
    for (int row = firstRow; row < firstRow + 4; row++) {
        float offset = 0.5 * SCALE_SPACING_ACROSS * float(row & 1);
        float nearest = floor((point.x - offset) / SCALE_SPACING_ACROSS + 0.5);
        for (float column = nearest - 1.0; column <= nearest + 1.0; column += 1.0) {
            vec2 center = vec2(column * SCALE_SPACING_ACROSS + offset, float(row) * SCALE_SPACING_DOWN);
            if (inScale(point, center, SCALE_HALF_WIDTH, SCALE_HALF_HEIGHT)) {
                bool seam = !inScale(point, center, SCALE_HALF_WIDTH - SCALE_SEAM, SCALE_HALF_HEIGHT - SCALE_SEAM);
                float down = (point.y - center.y) / SCALE_HALF_HEIGHT;
                float shade = seam ? 0.5 : 0.82 + 0.3 * (0.5 + 0.5 * down);
                vec3 bone = mix(tint, NACRE, SCALE_NACRE * mingleHash(ivec3(int(column), row, 1)));
                return vec4(bone * shade, SCALE_OPACITY);
            }
        }
    }
    return vec4(tint * 0.5, SCALE_OPACITY);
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
    // The noise patterns take one value per skin texel (decision mingle-noise-snaps-to-texels); the scales take four
    // a texel, too small to round on whole texels.
    vec2 skinTexel = mingleTexelSnap(skinCoord, skinTexels);
    // The cell counts run across the skin; down it they scale by the skin's height over its width, so a cell
    // spans as many skin texels down as across on a skin of any shape
    // (decision diagnose-and-correct-vines-and-ailment-overlay-assuming-a-square-skin).
    vec2 cellAspect = vec2(1.0, skinTexels.y / skinTexels.x);
    vec4 color;
    if (pattern == PATTERN_SCALES) {
        vec4 scales = scaleField(skinCoord * cellAspect, tint);
        scales.a *= strength;
        color = minecraft_mix_light(Light0_Direction, Light1_Direction, normalize(skinNormal), scales) * lightMapColor;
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
