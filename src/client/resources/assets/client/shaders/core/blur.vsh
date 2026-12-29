#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) out vec2 texCoord;

void main() {
    vec2 position;
    if (gl_VertexIndex == 0) position = vec2(-1.0, -1.0);
    else if (gl_VertexIndex == 1) position = vec2(3.0, -1.0);
    else position = vec2(-1.0, 3.0);

    texCoord = position * 0.5 + 0.5;
    gl_Position = vec4(position, 0.0, 1.0);
}
