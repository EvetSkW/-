#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D SceneSampler;
layout(std140) uniform RainData { vec4 Data; };
layout(location = 0) out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x),
            mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0)), f.x), f.y);
}

float rainLayer(vec2 uv, float scale, float speed, float slant, float density, float time, float softness) {
    float aspect = Data.z / max(Data.w, 1.0);
    vec2 p = vec2(uv.x * aspect, uv.y) * scale;
    p.x += p.y * slant;
    p.y += time * speed + noise(p * 0.08) * 0.35;

    vec2 cell = floor(p);
    vec2 local = fract(p) - 0.5;
    float seed = hash(cell);
    float visible = smoothstep(1.0 - density, 1.0, seed);

    float offset = (hash(cell + vec2(5.7, 1.3)) - 0.5) * 0.62;
    float width = mix(0.012, 0.030, hash(cell + 9.2));
    float dropLength = mix(0.25, 0.62, hash(cell + 4.1));
    float y = local.y + 0.5;
    float body = 1.0 - smoothstep(width, width * (2.0 + softness), abs(local.x - offset));
    float bodyFade = smoothstep(0.0, 0.10, y) * (1.0 - smoothstep(dropLength * 0.72, dropLength, y));
    float tailFade = 1.0 - smoothstep(dropLength * 0.55, dropLength, y);
    float head = 1.0 - smoothstep(width, width * 4.0,
            length(vec2(local.x - offset, y - dropLength)));
    float glint = 1.0 - smoothstep(width * 0.35, width * 1.8,
            abs(local.x - offset - width * 0.38));
    return visible * (body * bodyFade * (0.65 + tailFade * 0.35) + head * 0.75 + glint * bodyFade * 0.35);
}

float foregroundDrops(vec2 uv, float time) {
    float aspect = Data.z / max(Data.w, 1.0);
    vec2 p = vec2(uv.x * aspect, uv.y) * 5.0;
    p.y += time * 1.2;
    vec2 cell = floor(p);
    vec2 local = fract(p) - 0.5;
    float seed = hash(cell + 31.0);
    float size = mix(0.025, 0.075, hash(cell + 7.0));
    float x = (hash(cell + 4.0) - 0.5) * 0.55;
    float y = fract(time * mix(0.08, 0.18, seed) + seed * 8.0);
    float drop = 1.0 - smoothstep(size, size * 2.8, length(local - vec2(x, y - 0.5)));
    return smoothstep(0.82, 1.0, seed) * drop;
}

void main() {
    vec2 uv = gl_FragCoord.xy / Data.zw;
    vec4 scene = texture(SceneSampler, uv);
    float time = Data.x;
    float intensity = clamp(Data.y, 0.0, 1.5);

    float farRain = rainLayer(uv + vec2(0.13, 0.0), 24.0, 4.2, 0.18, 0.28, time, 0.8);
    float midRain = rainLayer(uv + vec2(0.47, 0.0), 15.0, 3.2, 0.15, 0.36, time, 1.0);
    float nearRain = rainLayer(uv + vec2(0.81, 0.0), 8.5, 2.35, 0.12, 0.44, time, 1.2);
    float rain = farRain * 0.22 + midRain * 0.48 + nearRain * 0.78;
    float drops = foregroundDrops(uv + vec2(0.17, 0.0), time);

    float vignette = 1.0 - smoothstep(0.28, 1.05, distance(uv, vec2(0.5)));
    float mist = noise(uv * vec2(3.0, 2.0) + vec2(time * 0.025, -time * 0.018));
    vec3 coldScene = scene.rgb * mix(vec3(1.0), vec3(0.87, 0.93, 1.04), intensity * 0.20);
    coldScene += vec3(0.015, 0.025, 0.045) * mist * intensity * (0.4 + vignette * 0.6);
    vec3 rainColor = vec3(0.58, 0.80, 1.0);
    vec3 result = coldScene + rainColor * (rain * (0.30 + vignette * 0.20) + drops * 0.55) * intensity;
    result *= 1.0 + vignette * intensity * 0.025;
    fragColor = vec4(result, scene.a);
}
