#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(std140) uniform BlurData {
    vec4 Rect;
    vec4 Screen;
    vec4 Framebuffer;
    vec4 Radii;
    vec4 Color;
    vec4 Effects;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float roundedBox(vec2 p, vec2 halfSize, vec4 radius) {
    float r = p.x < 0.0
            ? (p.y < 0.0 ? radius.x : radius.w)
            : (p.y < 0.0 ? radius.y : radius.z);
    vec2 q = abs(p) - halfSize + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

void main() {
    vec2 screenSize = max(Screen.xy, vec2(1.0));
    vec2 pixel = vec2(texCoord.x * screenSize.x, (1.0 - texCoord.y) * screenSize.y);
    vec2 center = Rect.xy + Rect.zw * 0.5;
    vec2 halfSize = Rect.zw * 0.5;
    float edge = roundedBox(pixel - center, halfSize, Radii) / max(Screen.z, 1.0);
    float mask = 1.0 - smoothstep(0.0, 1.0, edge);
    if (mask <= 0.001) discard;

    vec2 uv = pixel * max(Screen.z, 1.0) / max(Framebuffer.xy, vec2(1.0));
    vec2 texel = 1.0 / max(Framebuffer.xy, vec2(1.0));
    vec4 blurred;
    if (Effects.x > 0.001) {
        float waveScale = max(Effects.y, 1.0);
        vec2 local = (pixel - center) / max(halfSize, vec2(1.0));
        float radius = length(local);
        vec2 flow = vec2(
            sin(pixel.y / waveScale * 6.2831853 + local.x * 3.0),
            cos(pixel.x / waveScale * 6.2831853 + local.y * 3.0)
        );
        flow += 0.45 * vec2(
            cos((pixel.x + pixel.y) / (waveScale * 0.63)),
            sin((pixel.x - pixel.y) / (waveScale * 0.78))
        );
        vec2 offset = flow * Effects.x * texel * 0.42;
        vec2 chroma = normalize(flow + vec2(0.001)) * Effects.x * texel * 0.08;
        vec2 sampleUv = clamp(uv + offset, 0.001, 0.999);

        vec3 liquid;
        liquid.r = texture(Sampler0, clamp(sampleUv + chroma, 0.001, 0.999)).r;
        liquid.g = texture(Sampler0, sampleUv).g;
        liquid.b = texture(Sampler0, clamp(sampleUv - chroma, 0.001, 0.999)).b;
        vec3 softBlur = texture(Sampler0, sampleUv).rgb;
        float depth = smoothstep(0.0, 1.0, radius);
        blurred = vec4(mix(liquid, softBlur, 0.20 + depth * 0.14), 1.0);

        float rim = smoothstep(0.38, 0.92, radius);
        float highlight = pow(max(0.0, dot(normalize(flow + vec2(0.001)), normalize(vec2(0.7, -0.7)))), 8.0);
        blurred.rgb += rim * Effects.z * vec3(0.75, 0.9, 1.0) * 0.18;
        blurred.rgb += highlight * Effects.w * vec3(0.8, 0.95, 1.0) * 0.28;
    } else {
        blurred = texture(Sampler0, uv);
    }
    float opacity = clamp(Color.a, 0.0, 1.0);
    float tintAmount = clamp(Color.a * 0.65, 0.0, 0.65);
    vec3 tinted = mix(blurred.rgb, Color.rgb, tintAmount);
    fragColor = vec4(tinted, mask * opacity);
}
