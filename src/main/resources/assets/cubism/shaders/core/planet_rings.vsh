#version 150

uniform mat4 ProjMat;
uniform mat4 ModelViewMat;
uniform mat4 CubismFrame;


in vec3 Position;
out vec3 bodyPosition;
out vec2 ringPosition;

void main() {
    float inner = CubismFrame[0].w;
    float outer = CubismFrame[1].w;
    float tilt = CubismFrame[2].w;
    ringPosition = Position.xz * mix(inner, outer, Position.y);
    bodyPosition = vec3(ringPosition.x, sin(tilt) * ringPosition.y, cos(tilt) * ringPosition.y);
    vec3 camera = CubismFrame[3].xyz;
    vec3 direction = transpose(mat3(CubismFrame)) * (bodyPosition - camera);
    float scale = 40.0 / max(length(camera), 1.0);
    gl_Position = ProjMat * ModelViewMat * vec4(direction * scale, 1.0);
}
