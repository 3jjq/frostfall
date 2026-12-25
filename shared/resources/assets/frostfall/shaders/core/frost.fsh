#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec4 vColor;
layout(location = 1) in vec2 vLocal;
layout(location = 2) flat in vec4 vShape;
layout(location = 3) flat in vec4 vData;
layout(location = 0) out vec4 fragColor;

// integer hash: a purely fractional one loses precision and gives neighbors different values
float hash(vec2 p) {
    uvec2 q = uvec2(ivec2(floor(p * 64.0 + 0.5)));
    uint h = q.x * 374761393u + q.y * 668265263u;
    h = (h ^ (h >> 13)) * 1274126177u;
    h ^= h >> 16;
    return float(h & 0xFFFFFFu) / 16777216.0;
}
vec2 hash2(vec2 p) { return vec2(hash(p), hash(p + 17.17)); }
float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}
// Fern frost: every cell grows one leaf with a spine and slanted barbs in its own direction.
float fern(vec2 p, float barbs) {
    vec2 i = floor(p), f = fract(p), best = vec2(0.0), id = vec2(0.0);
    float a = 8.0, b = 8.0;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec2 g = vec2(x, y), o = g + hash2(i + g) - f;
        float d = length(o);
        if (d < a) { b = a; a = d; best = o; id = i + g; } else if (d < b) b = d;
    }
    float an = hash(id + 2.3) * 6.2831853;
    vec2 q = vec2(cos(an) * best.x + sin(an) * best.y, abs(cos(an) * best.y - sin(an) * best.x));
    q.y += 0.02 * noise(p * 14.0);
    float spine = smoothstep(0.045, 0.0, q.y);
    float s = abs(fract((q.x + q.y * 0.6) * barbs) - 0.5) * 2.0;
    float barb = smoothstep(0.55, 1.0, s) * (0.45 + 0.55 * noise(p * 9.0));
    float fine = smoothstep(0.5, 1.0, abs(fract((q.x - q.y * 1.7) * barbs * 2.3) - 0.5) * 2.0);
    return clamp((spine + barb * 0.75 + fine * 0.22) * smoothstep(0.0, 0.16, b - a), 0.0, 1.0);
}

// Frost creeping in from the screen edges. vLocal = 0..1, UV1 = screen size, p = amount.
void main() {
    vec2 size = vShape.xy;
    vec2 q = vLocal * size / size.y;
    vec2 e = min(vLocal, 1.0 - vLocal) * size / size.y;
    float edge = min(e.x, e.y);
    float corner = length(max(0.42 - e, 0.0));
    float reach = (0.25 + 0.75 * vData.x) * (0.10 + 0.13 * noise(q * 4.0) + 0.09 * noise(q * 13.0) + corner * 0.36);
    float m = clamp(1.0 - edge / max(reach, 0.0001), 0.0, 1.0);
    if (m <= 0.0) discard;
    vec2 w = q + 0.03 * vec2(noise(q * 7.0), noise(q * 7.0 + 8.0));
    float ice = fern(w * 11.0, 5.0) * 0.55 + fern(w * 26.0 + 4.0, 4.0) * 0.45;
    float a = (m * m * 0.62 + m * m * ice * 0.75) * (0.35 + 0.65 * vData.x);
    vec3 col = mix(vColor.rgb * 0.82, vec3(1.0), clamp(ice, 0.0, 1.0));
    fragColor = vec4(col, clamp(a, 0.0, 0.94) * vColor.a * smoothstep(0.0, 0.15, vData.x));
}
