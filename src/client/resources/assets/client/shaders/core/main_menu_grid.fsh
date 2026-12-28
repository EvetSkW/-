#version 150

layout(std140) uniform MainMenuGridData {
    vec4 screen;
    vec4 timeData;
    vec4 ctrlA, ctrlB, ctrlC, ctrlD;
    vec4 p1, p2, p3, p4, p5;
    vec4 low, mid, high;
};

out vec4 fragColor;

// Simplex 2D noise
vec3 permute(vec3 x) { return mod(((x*34.0)+1.0)*x, 289.0); }

float snoise(vec2 v) {
    const vec4 C = vec4(0.211324865405187, 0.366025403784439, -0.577350269189626, 0.024390243902439);
    vec2 i  = floor(v + dot(v, C.yy));
    vec2 x0 = v - i + dot(i, C.xx);
    vec2 i1 = (x0.x > x0.y) ? vec2(1.0, 0.0) : vec2(0.0, 1.0);
    vec4 x12 = x0.xyxy + C.xxzz;
    x12.xy -= i1;
    i = mod(i, 289.0);
    vec3 p = permute(permute(i.y + vec3(0.0, i1.y, 1.0)) + i.x + vec3(0.0, i1.x, 1.0));
    vec3 m = max(0.5 - vec3(dot(x0,x0), dot(x12.xy,x12.xy), dot(x12.zw,x12.zw)), 0.0);
    m = m*m; m = m*m;
    vec3 x = 2.0 * fract(p * C.www) - 1.0;
    vec3 h = abs(x) - 0.5;
    vec3 ox = floor(x + 0.5);
    vec3 a0 = x - ox;
    m *= 1.79284291400159 - 0.85373472095314 * (a0*a0 + h*h);
    vec3 g;
    g.x = a0.x * x0.x + h.x * x0.y;
    g.yz = a0.yz * x12.xz + h.yz * x12.yw;
    return 130.0 * dot(m, g);
}

float fbm(vec2 p, int octaves) {
    float value = 0.0;
    float amplitude = 0.5;
    float frequency = 1.0;
    for (int i = 0; i < octaves; i++) {
        value += amplitude * snoise(p * frequency);
        frequency *= 2.0;
        amplitude *= 0.5;
    }
    return value;
}

void main() {
    vec2 resolution = screen.xy / screen.z;
    vec2 uv = gl_FragCoord.xy / resolution;

    float time = timeData.x;
    float alpha = screen.w;

    if (alpha <= 0.001) {
        fragColor = vec4(0.0);
        return;
    }

    // Scale and offset
    float scale = p2.y;
    vec2 p = (uv - 0.5) * scale;

    // Morphing with bezier control points
    float morph = p1.y * sin(time * p1.x * sin(0 * p1.z) + 0.0);
    p += vec2(ctrlA.x, ctrlA.y) * 0.1;

    // FBM noise for elevation
    float elevation = fbm(p * 2.0 + time * 0.1, 5);

    // Normalize elevation to 0..1
    float e = elevation * 0.5 + 0.5;
    e = pow(e, p3.y); // contrast
    e = clamp(e * p3.z, 0.0, 1.0); // brightness

    // Contour bands
    float bands = p1.w;
    float thickness = p2.x;
    float bandVal = fract(e * bands);
    float contour = smoothstep(thickness, thickness + 0.02, bandVal) * smoothstep(1.0 - thickness, 1.0 - thickness - 0.02, bandVal);
    contour = 1.0 - contour;

    // Color mapping (elevation based)
    vec3 color;
    if (e < 0.4) {
        color = mix(low.rgb, mid.rgb, e / 0.4);
    } else {
        color = mix(mid.rgb, high.rgb, (e - 0.4) / 0.6);
    }

    // Apply contour lines
    float glow = p2.w;
    color = mix(color, color * 1.5, contour * glow);

    // Mouse interaction
    if (p4.w > 0.5) {
        vec2 mouse = vec2(timeData.y, timeData.z);
        float mouseActive = timeData.w;
        float dist = length(uv - mouse);
        float radius = p5.x;
        float strength = p5.y;
        float influence = smoothstep(radius, 0.0, dist) * strength * mouseActive;
        e += influence * 0.3;
        color += vec3(0.1, 0.15, 0.3) * influence;
    }

    // Grain
    if (p4.y > 0.5) {
        float grain = (fract(sin(dot(uv * time, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) * p4.z;
        color += grain;
    }

    // Final opacity
    float finalAlpha = alpha * p4.x;
    fragColor = vec4(color, finalAlpha * (0.3 + e * 0.7));
}