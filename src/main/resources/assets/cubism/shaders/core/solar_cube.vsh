#version 150

uniform mat4 ProjMat;
uniform mat4 ModelViewMat;
uniform mat4 CubismFrame;


in vec3 Position;
in vec2 UV0;
out vec2 sunUv;

void main() {
    vec3 direction = transpose(mat3(CubismFrame)) * (Position - CubismFrame[3].xyz);
    float scale = 40.0 / max(length(CubismFrame[3].xyz), 1.0);
    gl_Position = ProjMat * ModelViewMat * vec4(direction * scale, 1.0);
    sunUv = UV0;
}
