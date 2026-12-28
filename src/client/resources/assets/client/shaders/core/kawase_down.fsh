#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(std140) uniform KawaseData {
    vec4 Data;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 texel = 1.0 / max(Data.xy, vec2(1.0));
    vec2 step = texel * Data.z;
    vec4 color = texture(Sampler0, texCoord) * 0.25;
    color += texture(Sampler0, texCoord + vec2(step.x, step.y)) * 0.1875;
    color += texture(Sampler0, texCoord + vec2(-step.x, step.y)) * 0.1875;
    color += texture(Sampler0, texCoord + vec2(step.x, -step.y)) * 0.1875;
    color += texture(Sampler0, texCoord - vec2(step.x, step.y)) * 0.1875;
    fragColor = color;
}
