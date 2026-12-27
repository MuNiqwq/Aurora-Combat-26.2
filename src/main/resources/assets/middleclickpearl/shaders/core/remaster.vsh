#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;
layout(std140) uniform Projection { mat4 ProjMat; };
out vec2 uv;
out vec4 data;
void main() {
    gl_Position = ProjMat * vec4(Position, 1.0);
    uv = UV0;
    data = Color;
}
