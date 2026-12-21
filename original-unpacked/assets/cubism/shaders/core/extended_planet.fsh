#version 150

uniform mat4 CubismFrame;
uniform vec4 CubismParameters;
uniform vec3 CubismSun;


// CubismParameters contains radius, rounding, opacity and an atmosphere flag. CubismSun points toward the sun.
// CubismFrame column 3 is the camera position in the cube frame.
in vec4 vertexColor;
in vec3 cubePosition;

out vec4 fragColor;

const int bayer[16] = int[16](0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5);

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy) & ivec2(3);
    if (CubismFrame[1].w <= (float(bayer[pixel.x + pixel.y * 4]) + 0.5) / 16.0) {
        discard;
    }
    float polarScale = CubismFrame[0].w;
    vec3 samplePoint = vec3(cubePosition.x, cubePosition.y / polarScale, cubePosition.z);
    float inner = CubismParameters.x - CubismParameters.y;
    vec3 radial = samplePoint - clamp(samplePoint, -inner, inner);
    radial.y /= polarScale;
    vec3 normal = dot(radial, radial) > 0.0 ? normalize(radial) : normalize(cubePosition);
    float day = smoothstep(-0.40, 0.25, dot(normal, CubismSun));
    vec3 night = mix(vec3(0.34), vec3(0.33, 0.38, 0.49), CubismParameters.w);
    fragColor = vec4(vertexColor.rgb * mix(night, vec3(1.0), day), CubismParameters.z);
}
