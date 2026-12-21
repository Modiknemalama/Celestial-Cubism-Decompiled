#version 150

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec4 CubismParameters;


in vec3 Position;
in vec2 UV0;
in vec4 Color;
out vec2 uv;
out vec4 vertexColor;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    uv = UV0 + vec2(0.5);
    vertexColor = Color * CubismParameters;
}
