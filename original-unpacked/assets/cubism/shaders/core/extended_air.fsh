#version 150

uniform mat4 CubismFrame;
uniform vec4 CubismParameters;
uniform vec3 CubismSun;
uniform float FogEnd;
uniform vec4 FogColor;
uniform int CubismAirPass;


// Inputs, packed into the transform uniforms by CubeSky:
//   CubismFrame: columns 0-2 turn the camera face frame into the cube frame. Column 3 is the camera position in the
//               cube frame, and in w the local time at the camera.
//   CubismParameters: x the cube radius, y the edge rounding, z how far the camera is into orbit, 0 to 1, w the sky fog distance of the planet.
//   CubismSun: the solar direction scaled by the brightest stars.
// Sampler0 holds the vanilla colors over one day: row 0 the sky color with the star brightness in alpha, row 1 the
// fog color, row 2 the sunrise and sunset glow with its strength in alpha.
uniform sampler2D Sampler0;

in vec3 faceDirection;

out vec4 fragColor;

const float DAY = 24000.0;
const float PI = 3.14159265;
// The air ends this high above the surface, at the build limit.


const float DENSITY = 0.15;
// The highest the sun stands over a face, as a sine: 54.7 degrees.
const float SUN_REACH = 0.81649658;
const vec3 AXIS = vec3(0.57735027);
const int STEPS = 16;
const float MIN_TRANSMITTANCE = 1.0 / 255.0;

vec2 atmosphereInterval(vec3 camera, vec3 direction, float halfExtent) {
    // A box encloses the rounded atmosphere. Slab tests discard rays that never reach it.
    vec3 inverse = mix(vec3(-1.0), vec3(1.0), step(vec3(0.0), direction)) / max(abs(direction), vec3(1.0e-8));
    vec3 a = (-vec3(halfExtent) - camera) * inverse;
    vec3 b = (vec3(halfExtent) - camera) * inverse;
    vec3 entry = min(a, b);
    vec3 exit = max(a, b);
    return vec2(max(0.0, max(entry.x, max(entry.y, entry.z))), min(exit.x, min(exit.y, exit.z)));
}

void main() {
    if (CubismAirPass == 0) {
        fragColor = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }
    if (CubismAirPass == 2) {
        vec3 ray = normalize(faceDirection);
        float spread = 0.012 + 1.35 * CubismParameters.x;
        float separation = max(0.0, 1.0 - dot(ray, normalize(CubismSun)));
        float angle = separation / (spread * spread);
        float exposure = CubismParameters.y;
        float light = (0.58 + 0.65 * exposure) * exp(-angle) + 0.12 * exp(-0.22 * angle);
    light = max(light, 0.20 * exposure) * CubismParameters.z;
        fragColor = vec4(vec3(1.0, 0.77, 0.38) * light, 0.0);
        return;
    }
    vec3 view = normalize(faceDirection);
    vec3 direction = mat3(CubismFrame) * view;
    vec3 camera = CubismFrame[3].xyz;
    float edge = CubismParameters.y;
    float TOP = CubismFrame[2].w;
    float SCALE_HEIGHT = TOP * (48.0 / 256.0);
    uint rgb = uint(CubismFrame[0].w);
    vec3 tint = vec3((rgb >> 16u) & 255u, (rgb >> 8u) & 255u, rgb & 255u) / 255.0;
    float inner = CubismParameters.x - edge;
    vec2 interval = atmosphereInterval(camera, direction, CubismParameters.x + TOP);
    vec2 core = atmosphereInterval(camera, direction, inner);
    if (core.x > interval.x && core.y > core.x) {
        interval.y = min(interval.y, core.x);
    }
    float span = interval.y - interval.x;
    if (span <= 0.0) {
        fragColor = vec4(0.0);
        return;
    }
    float starMax = length(CubismSun);
    vec3 sun = CubismSun / max(starMax, 0.01);
    // The fog values of vanilla belong to the camera and change with the face under it, so they turn into the same
    // value for the whole planet as the camera rises.
    float skyEnd = mix(FogEnd, CubismParameters.w, CubismParameters.z);
    float fogAlpha = mix(FogColor.a, 1.0, CubismParameters.z);
    vec3 sunMotion = cross(AXIS, sun);

    // The fog color of vanilla at the camera has extra tints, such as the blend toward the sky at a short render
    // distance, which also go onto the fog of the other times.
    // From orbit it goes away: the fog of vanilla then belongs to one face and would tint the whole planet with it.
    vec3 fogTint = (FogColor.rgb - texture(Sampler0, vec2(CubismFrame[3].w / DAY, 0.5)).rgb) * (1.0 - CubismParameters.z);

    vec3 q0 = camera - clamp(camera, -inner, inner);
    float ground = min(-48.0, length(q0) - edge - 16.0);

    float transmittance = 1.0;
    float starlight = 0.0;
    vec3 color = vec3(0.0);
    float previous = interval.x;
    // Each pixel takes its samples at a different place in the steps, so the long far steps show as fine noise, not
    // as rings.
    float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float topDensity = exp(-TOP / SCALE_HEIGHT);
    for (int i = 1; i <= STEPS; i++) {
        // Short steps near the camera, where the air is thick and the colors change.
        float f = float(i) / float(STEPS);
        float distance = interval.x + span * f * f;
        float step = distance - previous;
        vec3 p = camera + direction * (previous + jitter * step);
        previous = distance;

        vec3 q = p - clamp(p, -inner, inner);
        float r = length(q);
        float height = r - edge;
        if (height >= TOP) {
            continue;
        }
        float opacity = 1.0;
        if (height >= ground) {
            // The density goes to zero at the top, so the end of the air has no edge.
            float density = (exp(-max(height, 0.0) / SCALE_HEIGHT) - topDensity) / (1.0 - topDensity);
            opacity = 1.0 - exp(-DENSITY * CubismFrame[1].w * density * step);
        }
        vec3 normal = r > 0.0 ? q / r : vec3(0.0, 1.0, 0.0);

        // The local time is the vanilla time with the same height of the sun over this bit of air.
        float solarElevation = dot(sun, normal);
        float rise = acos(clamp(solarElevation / SUN_REACH, -1.0, 1.0)) / PI * 12000.0;
        float ticks = dot(sunMotion, normal) >= 0.0 ? 6000.0 - rise : 6000.0 + rise;
        vec4 sky = texture(Sampler0, vec2(ticks / DAY, 1.0 / 6.0));
        vec3 fog = texture(Sampler0, vec2(ticks / DAY, 0.5)).rgb;
        // Vanilla tints the fog with the glow by how much the view looks toward the sun along the horizon. Here that
        // is the horizon of the surface under this bit of air.
        vec4 glow = texture(Sampler0, vec2(ticks / DAY, 5.0 / 6.0));
        vec3 sunAlong = sun - normal * solarElevation;
        float toSun = dot(sunAlong, sunAlong) > 1.0E-8 ? max(dot(direction, normalize(sunAlong)), 0.0) : 0.0;
        fog = max(mix(fog, glow.rgb, toSun * glow.a) + fogTint, 0.0);
        // Vanilla draws the sky as a disc 16 blocks over the camera, faded into the fog by distance, so the sky turns
        // to fog toward the horizon. Here the horizon is that of the surface under this bit of air, so the haze bends
        // over the edges with the air.
        float elevation = dot(direction, normal);
        float haze = elevation <= 0.0 ? 1.0 : clamp(16.0 / (elevation * skyEnd), 0.0, 1.0);
        vec3 air = mix(sky.rgb, fog, haze * fogAlpha) * tint;

        float weight = transmittance * opacity;
        color += weight * air;
        starlight += weight * sky.a / starMax;
        transmittance -= weight;
        if (transmittance <= MIN_TRANSMITTANCE) {
            break;
        }
    }
    // The stars under the air were drawn at the brightest of the day. The alpha dims them to the vanilla brightness of
    // the air they shine through, and leaves them full in space.
    fragColor = vec4(color, 1.0 - transmittance - starlight);
}
