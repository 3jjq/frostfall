#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0; // signed distance font and icon atlas

layout(location = 0) in vec4 vColor;
layout(location = 1) in vec2 vLocal;
layout(location = 2) flat in vec4 vShape;
layout(location = 3) flat in vec4 vData;
layout(location = 0) out vec4 fragColor;

float box(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}
float seg(vec2 p, vec2 a, vec2 b) {
    vec2 d = b - a;
    return length(p - a - d * clamp(dot(p - a, d) / dot(d, d), 0.0, 1.0));
}
float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }

void main() {
    int kind = int(vShape.w + 0.5);
    vec2 half_ = vShape.xy;
    float r = vShape.z, p = vData.x;
    float px = max(fwidth(vLocal.x), fwidth(vLocal.y));
    vec4 c = vColor;

    if (kind == 4) {                                   // text and icons, p = glow
        vec2 size = vec2(textureSize(Sampler0, 0));
        float s = texture(Sampler0, vLocal / size).a;
        float d = (s - 0.5) * 12.0;
        c.a *= p > 0.0 ? pow(clamp(s * 1.7, 0.0, 1.0), 2.2) * p : clamp(d / max(px, 0.001) + 0.5 + vData.y, 0.0, 1.0);
    } else if (kind == 0) {                            // rounded rectangle
        c.a *= clamp(0.5 - box(vLocal, half_, r) / px, 0.0, 1.0);
    } else if (kind == 1) {                            // outline, p = thickness
        float d = box(vLocal, half_, r);
        c.a *= clamp(0.5 - d / px, 0.0, 1.0) * clamp(0.5 + (d + p) / px, 0.0, 1.0);
    } else if (kind == 2) {                            // glow or shadow around a box, p = spread, normal.x = only outside
        float d = box(vLocal, half_, r);
        float g = clamp(1.0 - d / p, 0.0, 1.0);
        g = d < 0.0 ? 1.0 : g * g * g;
        if (vData.y > 0.5) g *= clamp(0.5 + d / px, 0.0, 1.0);
        c.a *= g;
    } else if (kind == 3) {                            // snowflake, normal.x = style, normal.y = softness
        vec2 q = vLocal / half_.x;
        float len = length(q), e = px / half_.x;
        float soft = pow(clamp(1.0 - len, 0.0, 1.0), 1.4);
        float a = atan(q.y, q.x);
        a = abs(mod(a + 0.5235988, 1.0471976) - 0.5235988);
        vec2 f = len * vec2(cos(a), sin(a));
        float d = seg(f, vec2(0.0), vec2(0.9, 0.0));
        float s1 = 0.36 + 0.2 * vData.y;
        d = min(d, seg(f, vec2(s1, 0.0), vec2(s1 + 0.17, 0.29)));
        d = min(d, seg(f, vec2(s1 + 0.25, 0.0), vec2(s1 + 0.35, 0.18)));
        float crystal = clamp((0.05 - d) / max(e, 0.02) + 0.5, 0.0, 1.0) + soft * 0.22;
        // tiny flakes would only shimmer, so they fade into soft dots
        float detail = smoothstep(0.3, 0.12, e) * (1.0 - vData.z);
        c.a *= clamp(mix(soft * 1.25, crystal, detail), 0.0, 1.0);
    } else if (kind == 5) {                            // snow cap, local.y = depth under the surface, p = full height
        float depth = vLocal.y;
        float spark = step(0.985, hash(floor(vLocal * 1.5))) * 0.4;
        vec3 shade = mix(vec3(1.0), vec3(0.72, 0.84, 1.0), smoothstep(0.5, max(p, 2.0), depth));
        c.rgb *= min(shade + spark, vec3(1.0));
        c.a *= clamp(depth / px + 0.5, 0.0, 1.0);
    } else if (kind == 6) {                            // soft disc, p = falloff
        c.a *= pow(clamp(1.0 - length(vLocal / half_), 0.0, 1.0), max(p, 0.01));
    } else if (kind == 7) {                            // light bulb with halo, r = bulb radius, p = brightness
        vec2 q = vLocal;
        q.y -= r * 0.25;
        float w = r * (q.y > 0.0 ? 1.0 - 0.42 * pow(clamp(q.y / (r * 1.5), 0.0, 1.0), 1.6) : 1.0);
        float d = length(vec2(q.x / w, q.y / (q.y > 0.0 ? r * 1.5 : r))) - 1.0;
        float body = clamp(0.5 - d * r / px, 0.0, 1.0);
        float halo = pow(clamp(1.0 - length(vLocal) / half_.x, 0.0, 1.0), 2.4) * p;
        float hot = exp(-dot(q, q) / (r * r) * 1.6) * p;
        float shine = smoothstep(0.35, 0.0, length(q / r - vec2(-0.32, -0.3)));
        vec3 glass = vColor.rgb * (0.38 + 0.62 * p) + hot * 0.55 + shine * 0.5;
        c = vec4(mix(vColor.rgb, glass, body), vColor.a * max(body, halo * 0.75));
    } else if (kind == 8) {                            // hue strip
        float h = clamp(vLocal.x / half_.x * 0.5 + 0.5, 0.0, 1.0);
        c.rgb = clamp(abs(mod(h * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
        c.a *= clamp(0.5 - box(vLocal, half_, r) / px, 0.0, 1.0);
    } else if (kind == 9) {                            // ring segment, p = thickness, normal.x = filled part
        float a = atan(vLocal.x, -vLocal.y) / 6.2831853;
        a = a < 0.0 ? a + 1.0 : a;
        float d = abs(length(vLocal) - r) - p * 0.5;
        c.a *= clamp(0.5 - d / px, 0.0, 1.0) * (vData.y >= 0.999 ? 1.0 : step(a, vData.y));
    }
    if (c.a < 0.002) discard;
    fragColor = c;
}
