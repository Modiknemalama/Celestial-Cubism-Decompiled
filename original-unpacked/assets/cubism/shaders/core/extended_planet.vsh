#version 150

uniform mat4 ProjMat;
uniform mat4 ModelViewMat;
uniform mat4 CubismFrame;


// The position is in the cube frame, from the center of the cube. CubismFrame is packed by CubeSky as for the air:
// columns 0-2 turn the camera face frame into the cube frame, and column 3 is the camera position in the cube frame.
in vec3 Position;
in vec4 Color;

out vec4 vertexColor;
out vec3 cubePosition;

void main() {
    vec3 direction = transpose(mat3(CubismFrame)) * (Position - CubismFrame[3].xyz);
    // A common scale for the whole body preserves perspective and keeps it within the sky projection.
    float scale = 40.0 / max(length(CubismFrame[3].xyz), 1.0);
    gl_Position = ProjMat * ModelViewMat * vec4(direction * scale, 1.0);
    vertexColor = Color;
    cubePosition = Position;
}
