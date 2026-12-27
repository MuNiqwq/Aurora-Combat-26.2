#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;
layout(std140) uniform Projection { mat4 ProjMat; };
out vec2 uv;
out vec4 data;
void main() {
    gl_Position = vec4(Position.xy,-Position.z*.043,1.);
    uv = UV0;
    data = Color;
}