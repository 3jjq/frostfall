#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0; // copy of the frame before the interface was drawn

layout(location = 0) in vec4 vColor;
layout(location = 1) in vec2 vLocal;
layout(location = 2) flat in vec4 vShape;
layout(location = 3) flat in vec4 vData;
layout(location = 0) out vec4 fragColor;

float box(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}
float hash(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453); }

// Frosted glass: a golden-angle disc blur with a little grain. p = blur radius in pixels.
void main() {
    float px = fwidth(vLocal.x);
    float d = box(vLocal, vShape.xy, vShape.z);
    float mask = clamp(0.5 - d / px, 0.0, 1.0);
    if (mask <= 0.0) discard;
    vec2 res = vec2(textureSize(Sampler0, 0));
    vec2 uv = gl_FragCoord.xy / res;
    // refraction along the rim
    float rim = smoothstep(-10.0, 0.0, d);
    vec2 bend = normalize(vLocal + 0.001) * vec2(-1.0, 1.0) * rim * rim * 7.0 / res;
    float a = hash(gl_FragCoord.xy) * 6.2831853;
    vec3 sum = vec3(0.0);
    const int N = 28;
    for (int i = 0; i < N; i++) {
        float t = sqrt((float(i) + 0.5) / float(N)) * vData.x;
        float an = a + float(i) * 2.3999632;
        sum += texture(Sampler0, uv + bend + vec2(cos(an), sin(an)) * t / res).rgb;
    }
    vec3 col = mix(sum / float(N), vColor.rgb, vColor.a);
    col += (hash(gl_FragCoord.xy + 3.7) - 0.5) * 0.012;
    fragColor = vec4(col, mask * (vData.y * 0.5 + 0.5));
}
