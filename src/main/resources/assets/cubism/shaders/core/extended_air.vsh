#version 150

uniform mat4 ProjMat;
uniform mat4 ModelViewMat;


in vec3 Position;

// The view direction in the frame of the camera face.
out vec3 faceDirection;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    faceDirection = Position;
}
