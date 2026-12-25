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
float hash1(float p) { return hash(vec2(p, p * 1.7 + 3.1)); }
float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}
float fbm(vec2 p) { return noise(p) * 0.55 + noise(p * 2.1 + 5.0) * 0.28 + noise(p * 4.3 + 11.0) * 0.17; }

vec3 top, mid, low, auroraA, auroraB, snowLit, snowDark;
void palette(int s) {
    if (s == 1) {        // rose dawn
        top = vec3(0.10, 0.10, 0.28); mid = vec3(0.42, 0.25, 0.46); low = vec3(0.98, 0.60, 0.50);
        auroraA = vec3(1.0, 0.62, 0.62); auroraB = vec3(0.62, 0.40, 0.92); snowLit = vec3(1.0, 0.84, 0.82); snowDark = vec3(0.36, 0.30, 0.52);
    } else if (s == 2) { // polar twilight
        top = vec3(0.02, 0.06, 0.16); mid = vec3(0.06, 0.22, 0.38); low = vec3(0.32, 0.58, 0.70);
        auroraA = vec3(0.35, 0.90, 1.0); auroraB = vec3(0.25, 0.45, 1.0); snowLit = vec3(0.86, 0.95, 1.0); snowDark = vec3(0.12, 0.24, 0.40);
    } else if (s == 3) { // ember night
        top = vec3(0.05, 0.03, 0.10); mid = vec3(0.17, 0.07, 0.17); low = vec3(0.46, 0.18, 0.20);
        auroraA = vec3(1.0, 0.45, 0.32); auroraB = vec3(0.95, 0.22, 0.50); snowLit = vec3(0.95, 0.82, 0.86); snowDark = vec3(0.17, 0.11, 0.22);
    } else {             // aurora night
        top = vec3(0.012, 0.022, 0.070); mid = vec3(0.030, 0.075, 0.170); low = vec3(0.075, 0.215, 0.310);
        auroraA = vec3(0.24, 1.0, 0.66); auroraB = vec3(0.50, 0.34, 1.0); snowLit = vec3(0.76, 0.90, 1.0); snowDark = vec3(0.075, 0.130, 0.260);
    }
}

vec3 sky(vec2 p, float t, vec2 par, float strength) {
    float h = clamp(p.y, 0.0, 1.0);
    vec3 c = mix(low, mid, smoothstep(0.22, 0.52, h));
    c = mix(c, top, smoothstep(0.45, 1.0, h));
    vec2 sp = (p + par * 0.012) * 46.0;
    vec2 id = floor(sp);
    float s = hash(id);
    vec2 o = fract(sp) - 0.2 - 0.6 * vec2(hash(id + 3.0), hash(id + 9.0));
    float tw = 0.55 + 0.45 * sin(t * (0.6 + s * 2.2) + s * 40.0);
    c += step(0.80, s) * smoothstep(0.075 * (0.5 + s * 0.5), 0.0, length(o)) * tw * smoothstep(0.34, 0.7, h) * 0.85;
    vec2 m = p - vec2(0.93, 0.83) + par * 0.02;
    float md = length(m);
    c += vec3(0.80, 0.90, 1.0) * (0.13 * exp(-md * 6.0) + 0.16 * exp(-md * 24.0));
    float disc = smoothstep(0.0395, 0.0375, md);
    c = mix(c, vec3(0.93, 0.96, 1.0) * (0.86 + 0.14 * noise(m * 70.0)), disc);
    for (int i = 0; i < 3; i++) {
        float f = float(i);
        float x = p.x * (1.0 + f * 0.22) + f * 3.7 + par.x * (0.025 + f * 0.012);
        float base = 0.47 + f * 0.085 + 0.13 * (fbm(vec2(x * 1.15 - t * 0.022, t * 0.03 + f * 7.0)) - 0.45)
            + 0.034 * sin(x * 5.2 + t * 0.21 + f) + par.y * 0.018;
        float d = p.y - base;
        float rays = 0.36 + 0.64 * noise(vec2(x * 26.0 + 4.0 * fbm(vec2(x * 3.0, t * 0.07)), t * 0.20 + f * 3.0));
        rays *= 0.55 + 0.45 * noise(vec2(x * 85.0, t * 0.33));
        float body = smoothstep(-0.022, 0.022, d) * exp(-max(d, 0.0) * (6.2 - f));
        float fade = smoothstep(0.24, 0.66, fbm(vec2(x * 0.95 + t * 0.016, f * 5.0 + t * 0.02)));
        c += mix(auroraA, auroraB, clamp(d * 3.6 + f * 0.14, 0.0, 1.0)) * body * rays * fade * (0.98 - f * 0.2) * strength;
    }
    return c;
}

float line1(float x, float s) { float i = floor(x); return mix(hash(vec2(i, s)), hash(vec2(i + 1.0, s)), x - i); }
// a range of overlapping peaks; lit = moonlit left flanks with a jagged crest line, crest = depth below the top
float peaks(vec2 p, float n, float slope, float seed, out float lit) {
    float best = -1.0; lit = 0.0;
    float cell = floor(p.x * n);
    float rough = 0.030 * line1(p.x * n * 5.0, seed + 3.0) + 0.014 * line1(p.x * n * 13.0, seed + 5.0);
    for (int i = -2; i <= 2; i++) {
        float id = cell + float(i), r = hash1(id + seed);
        float cx = (id + 0.2 + 0.6 * r) / n, top = 0.45 + 0.55 * hash1(id * 2.1 + seed + 7.0);
        float h = top - abs(p.x - cx) * n * slope;
        if (h <= best) continue;
        best = h;
        float d = max(top - p.y, 0.0);
        float jag = (line1(p.y * 16.0, id + seed) - 0.5) * 0.34 * d + (line1(p.y * 41.0, id) - 0.5) * 0.10 * d;
        lit = smoothstep(0.03, -0.03, (p.x - cx) * n - jag);
        float gully = line1((p.x - cx) * n * 9.0 / (0.35 + d) + id, seed);
        lit = mix(lit, gully, 0.34) * (0.72 + 0.28 * smoothstep(0.75, 0.1, d));
    }
    return best + rough;
}
// one row of pines, returns coverage; h = trunk line height at x
float pines(vec2 p, float n, float hgt, float seed, float ground, float e, vec2 gap, out float snow) {
    float cov = 0.0; snow = 0.0;
    float cell = floor(p.x * n);
    for (int i = -1; i <= 1; i++) {
        float id = cell + float(i), r = hash1(id + seed);
        float cx = (id + 0.5 + (r - 0.5) * 0.7) / n, h = hgt * (0.55 + 0.75 * hash1(id * 1.3 + seed + 4.0)) * (gap.y > 0.0 ? smoothstep(0.30, 0.52, abs(cx - gap.x)) * step(cx, gap.y) : 1.0);
        float y = (p.y - ground) / h;
        if (r < 0.14 || h < 0.02 || y > 1.02) continue;
        float tier = fract(y * 5.0);
        float w = (1.0 - y) * 0.30 * h * (1.10 - 0.48 * tier) + 0.0006;
        float c = smoothstep(e, -e, abs(p.x - cx) - w) * step(-0.4, y);
        snow = mix(snow, c * smoothstep(0.44, 0.10, tier) * (p.x < cx ? 0.75 : 0.4), c);
        cov = max(cov, c);
    }
    return cov;
}
float rect(vec2 p, vec2 b) { vec2 q = abs(p) - b; return max(q.x, q.y); }

// The whole menu backdrop. vLocal = 0..1, UV1 = size, UV2 = (corner radius + 0.5 when detailed, scene), p = seconds, normal.xy = parallax.
void main() {
    palette(int(vShape.w + 0.5));
    bool rich = fract(vShape.z) > 0.25;
    float t = vData.x, asp = vShape.x / vShape.y, e = 1.3 / (vShape.y * max(1.0 / max(fwidth(vLocal.y) * vShape.y, 0.0001), 1.0));
    vec2 par = vData.yz;
    float strength = vData.w * 0.5 + 0.5;
    vec2 p = vec2((vLocal.x - 0.5) * asp + 0.89, 1.0 - vLocal.y);

    float shore = 0.205;
    vec3 c;
    vec2 q = p;
    bool water = p.y < shore;
    if (water) {
        float depth = shore - p.y;
        q.y = shore + depth * 1.55;
        q.x += (noise(vec2(p.x * 9.0, depth * 90.0 - t * 0.5)) - 0.5) * 0.030 * (0.25 + depth * 5.0);
    }
    c = sky(q, t, par, strength * (rich ? 1.0 : 0.85));

    float lit;
    float r1 = 0.20 + 0.29 * peaks(vec2(q.x + par.x * 0.012 + 0.13, (q.y - 0.20) / 0.29), 2.3, 0.80, 4.0, lit);
    float m1 = smoothstep(e, -e, q.y - r1);
    vec3 far = mix(snowDark, snowLit * 0.66, lit * smoothstep(0.0, 0.16, q.y - 0.22));
    far = mix(low * 0.92, far, smoothstep(0.19, 0.40, q.y));
    c = mix(c, far, m1 * 0.93);
    float lit2;
    float r2 = 0.20 + 0.155 * peaks(vec2(q.x + par.x * 0.024 + 0.4, (q.y - 0.20) / 0.155), 4.1, 0.85, 9.0, lit2);
    float m2 = smoothstep(e, -e, q.y - r2);
    lit2 *= smoothstep(0.21, 0.28, q.y);
    c = mix(c, mix(mix(low * 0.62, snowDark * 0.85, 0.62), snowLit * 0.44, lit2 * 0.62), m2);
    float sn;
    float f1 = pines(vec2(q.x + par.x * 0.05, q.y), 34.0, 0.082, 2.0, 0.200 + 0.010 * noise(vec2(q.x * 7.0, 1.0)), e, vec2(0.0), sn);
    c = mix(c, mix(snowDark * 0.42, snowLit * 0.42, sn), f1);
    c = mix(c, low * 0.9 + 0.03, exp(-abs(q.y - shore - 0.012) * 42.0) * 0.40);
    if (water) {
        float ice = smoothstep(0.50, 0.64, fbm(vec2(p.x * 3.2, p.y * 24.0)));
        c = mix(c * vec3(0.60, 0.72, 0.86), snowLit * 0.42 + c * 0.25, ice * 0.42);
        c += auroraA * 0.04 * smoothstep(0.98, 1.0, noise(vec2(p.x * 160.0, p.y * 420.0 + t)));
    }

    // foreground hill with a cabin
    vec2 g = p + vec2(par.x * 0.085, par.y * -0.012);
    float edgeL = asp * -0.5 + 0.89, edgeR = asp * 0.5 + 0.89;
    float left = g.x - edgeL, right = edgeR - g.x;
    float hill = 0.035 + 0.155 * exp(-right * right * 5.2) + 0.120 * exp(-left * left * 9.0) + 0.012 * noise(vec2(g.x * 6.0, 2.0));
    float sn2;
    float f2 = pines(g, 11.0, 0.250, 21.0, hill - 0.012, e, vec2((edgeL + edgeR) * 0.5, edgeR - 0.40), sn2);
    c = mix(c, mix(snowDark * 0.30, snowLit * 0.52, sn2), f2);

    vec2 k = g - vec2(edgeR - 0.265, 0.035 + 0.155 * exp(-0.265 * 0.265 * 5.2) + 0.004);
    float glow = exp(-length((k - vec2(-0.012, 0.028)) * vec2(1.0, 1.3)) * 15.0);
    c += vec3(1.0, 0.52, 0.20) * glow * 0.42;
    float smoke = 0.0;
    vec2 sk = k - vec2(0.036, 0.120);
    if (rich && sk.y > 0.0 && sk.y < 0.34) {
        float sway = 0.030 * sin(sk.y * 13.0 - t * 0.45) * sk.y * 4.0 + sk.y * 0.16;
        smoke = smoothstep(0.010 + sk.y * 0.15, 0.0, abs(sk.x - sway)) * fbm(vec2(sk.x * 24.0, sk.y * 15.0 - t * 0.42)) * smoothstep(0.34, 0.0, sk.y);
        c = mix(c, snowLit * 0.62, smoke * 0.62);
    }
    float chim = rect(k - vec2(0.036, 0.098), vec2(0.0085, 0.026));
    c = mix(c, vec3(0.150, 0.105, 0.105), smoothstep(e, -e, chim));
    c = mix(c, snowLit, smoothstep(e, -e, rect(k - vec2(0.036, 0.1255), vec2(0.0108, 0.0034))));
    float wall = rect(k - vec2(0.0, 0.026), vec2(0.066, 0.034));
    vec3 wood = vec3(0.165, 0.098, 0.072) * (0.74 + 0.36 * step(0.22, fract(k.y * 105.0)));
    c = mix(c, wood, smoothstep(e, -e, wall));
    float roofY = 0.120 - abs(k.x) * 0.80;
    float roof = max(k.y - roofY, max(0.046 - k.y, abs(k.x) - 0.086));
    c = mix(c, wood * 0.8, smoothstep(e, -e, roof));
    float cap = max(abs(k.y - roofY + 0.0085 - 0.004 * noise(vec2(k.x * 60.0, 1.0))) - 0.0115, abs(k.x) - 0.090);
    c = mix(c, mix(snowDark, snowLit, 0.80), smoothstep(e, -e, cap));
    float flick = 0.90 + 0.10 * noise(vec2(t * 2.4, 0.0));
    vec2 wn = k - vec2(-0.030, 0.030);
    float win = rect(wn, vec2(0.0150, 0.0125));
    c = mix(c, vec3(0.09, 0.055, 0.04), smoothstep(e, -e, win - 0.0032));
    c = mix(c, mix(vec3(1.0, 0.60, 0.22), vec3(1.0, 0.86, 0.52), exp(-length(wn) * 70.0)) * flick, smoothstep(e, -e, win));
    c = mix(c, vec3(0.09, 0.055, 0.04), smoothstep(e, -e, win) * step(min(abs(wn.x), abs(wn.y)), 0.0012));
    float door = rect(k - vec2(0.026, 0.0175), vec2(0.0125, 0.0255));
    c = mix(c, vec3(0.265, 0.120, 0.080), smoothstep(e, -e, door));
    c = mix(c, vec3(0.20, 0.44, 0.26), smoothstep(e, -e, abs(length(k - vec2(0.026, 0.030)) - 0.0058) - 0.0021));
    // fairy lights along the eaves
    float along = clamp(k.x / 0.086, -1.0, 1.0);
    float n = floor((along * 0.5 + 0.5) * 9.0);
    vec2 lp = vec2(((n + 0.5) / 9.0 * 2.0 - 1.0) * 0.086, 0.0); lp.y = 0.120 - abs(lp.x) * 0.80 - 0.024;
    vec3 lc = 0.55 + 0.45 * cos(6.2831 * (n / 5.0 + vec3(0.0, 0.33, 0.67)));
    float ld = length(k - lp), on = 0.55 + 0.45 * sin(t * 2.2 + n * 2.1);
    c += lc * (smoothstep(0.0036, 0.0016, ld) + exp(-ld * 170.0) * 0.55) * on * step(abs(k.x), 0.09);

    float hm = smoothstep(e, -e, g.y - hill);
    vec3 snow = mix(snowDark * 0.92, snowLit * 0.70, smoothstep(0.095, 0.0, hill - g.y) * 0.75 + 0.16 * noise(g * vec2(9.0, 26.0)));
    snow += vec3(1.0, 0.55, 0.24) * exp(-length((g - vec2(edgeR - 0.295, 0.125)) * vec2(1.0, 2.2)) * 12.0) * 0.40;
    snow += step(0.988, hash(floor(g * 330.0))) * 0.28 * (0.5 + 0.5 * sin(t * 1.4 + hash(floor(g * 330.0) + 1.0) * 60.0));
    c = mix(c, snow, hm);

    vec2 v = vLocal - 0.5;
    c *= 1.0 - dot(v, v) * 0.52;
    c += (hash(gl_FragCoord.xy + fract(t)) - 0.5) * 0.010;
    fragColor = vec4(c, 1.0) * vec4(vColor.rgb, 1.0);
    float radius = floor(vShape.z);
    vec2 corner = abs(vLocal - 0.5) * vShape.xy - vShape.xy * 0.5 + radius;
    float edge = length(max(corner, 0.0)) - radius;
    fragColor.a = vColor.a * (radius > 0.0 ? clamp(0.5 - edge / fwidth(vLocal.x * vShape.x), 0.0, 1.0) : 1.0);
}
