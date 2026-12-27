package io.github.lumen.render

import io.github.lumen.data.Style

/**
 * The second set of styles (0.6). Same rules as the first: one full-screen AGSL shader each, the
 * song's four colours through pal(), bg and accent, and finish() for dither and AMOLED black.
 */
object MoreShaders {

    fun source(style: Style): String = when (style) {
        Style.SILK -> SILK
        Style.NEBULA -> NEBULA
        Style.DUNES -> DUNES
        Style.TIDES -> TIDES
        Style.CAUSTICS -> CAUSTICS
        Style.BOKEH -> BOKEH
        Style.MARBLE -> MARBLE
        Style.MESH -> MESH
        Style.CONTOUR -> CONTOUR
        Style.SMOKE -> SMOKE
        Style.FIREFLIES -> FIREFLIES
        Style.PEARL -> PEARL
        Style.FLOW -> FLOW
        Style.HORIZON -> HORIZON
        Style.GALAXY -> GALAXY
        Style.PETALS -> PETALS
        Style.HAZE -> HAZE
        Style.INK -> INK
        else -> MinimalShaders.source(style)
    }

    private const val SILK = """
float silkH(float2 q, float t) {
    float h = sin(q.x * 1.7 + 1.6 * sin(q.y * 1.3 + t) + t * 0.7);
    h += 0.6 * sin(q.y * 2.3 + 1.4 * sin(q.x * 1.9 - t * 0.8) - t * 0.5);
    h += 0.35 * sin((q.x + q.y) * 3.1 + t * 1.1);
    return h;
}

half4 main(float2 fc) {
    float2 p = (fc - 0.5 * iResolution) / iResolution.x;
    float t = iTime * (0.08 + 0.32 * iMotion);
    float2 q = rot(p, 0.5) * 2.4;
    float e = 0.012;
    float h = silkH(q, t);
    float dx = silkH(q + float2(e, 0.0), t) - h;
    float dy = silkH(q + float2(0.0, e), t) - h;
    float3 n = normalize(float3(-dx / e, -dy / e, 2.2));
    float3 l = normalize(float3(-0.45, 0.55, 0.7));
    float diff = max(dot(n, l), 0.0);
    float3 r = reflect(-l, n);
    float spec = pow(max(r.z, 0.0), 28.0);
    float3 tint = pal(h * 0.45 + q.y * 0.25 + t * 0.08);
    float3 col = float3(bg.rgb) * 0.6 + tint * (0.18 + 0.9 * diff);
    col += float3(accent.rgb) * spec * 0.45;
    return finish(col, fc);
}
"""

    private const val NEBULA = """
half4 main(float2 fc) {
    float2 p = (fc - 0.5 * iResolution) / iResolution.x * 2.2;
    float t = iTime * (0.05 + 0.25 * iMotion);
    float2 q = float2(fbm(p + float2(0.0, t * 0.6)), fbm(p + float2(5.2, 1.3) - t * 0.5));
    float f = fbm(p + 2.6 * q + float2(t * 0.3, 0.0));
    float3 base = float3(bg.rgb);
    float3 col = base * 0.8 + pal(f * 2.4 + q.x * 1.6 + t * 0.2) * smoothstep(0.28, 0.95, f) * 1.15;
    col += float3(accent.rgb) * pow(smoothstep(0.55, 1.0, f), 3.0) * 0.5;
    float2 cell = floor(fc / 18.0);
    float h = hash(cell);
    if (h > 0.975) {
        float2 sp = (cell + 0.5 + (float2(hash(cell + 2.3), hash(cell + 9.1)) - 0.5) * 0.7) * 18.0;
        float tw = 0.5 + 0.5 * sin(iTime * 2.1 + h * 80.0);
        col += (1.0 - smoothstep(0.0, 1.6, length(fc - sp))) * tw * 0.8;
    }
    col = 1.0 - exp(-col * 1.5);
    return finish(col, fc);
}
"""

    private const val DUNES = """
half4 main(float2 fc) {
    float2 uv = fc / iResolution;
    float t = iTime * (0.04 + 0.2 * iMotion);
    float3 base = float3(bg.rgb);
    // Sky: dark above, warm glow towards the horizon, a low sun.
    float3 col = mix(float3(accent.rgb) * 0.55 + base * 0.4, base, smoothstep(0.55, 0.0, uv.y));
    float2 sun = float2(0.68, 0.46);
    float sd = length((uv - sun) * float2(1.0, iResolution.y / iResolution.x));
    col += float3(accent.rgb) * (smoothstep(0.075, 0.068, sd) * 0.9 + exp(-sd * 9.0) * 0.35);
    for (int i = 0; i < 5; i++) {
        float fi = float(i);
        float speed = 0.15 + fi * 0.12;
        float x = uv.x * (1.4 + fi * 0.6) + t * speed + fi * 3.1;
        float ridge = 0.5 + fi * 0.09 + 0.06 * sin(x * 2.1) + 0.03 * sin(x * 5.3 + fi) + 0.005 * sin(x * 13.0);
        if (uv.y > ridge) {
            float slope = cos(x * 2.1) * 0.12 + cos(x * 5.3 + fi) * 0.16;
            float light = 0.55 + 0.45 * clamp(slope * 3.0, -1.0, 1.0);
            float depth = 0.35 + fi * 0.16;
            float3 sand = pal(fi * 0.55 + 0.3) * depth * light;
            float crest = exp(-(uv.y - ridge) * 140.0) * 0.25;
            col = mix(base, sand, 0.92) + crest * float3(accent.rgb);
        }
    }
    return finish(col, fc);
}
"""

    private const val TIDES = """
half4 main(float2 fc) {
    float2 uv = fc / iResolution;
    float t = iTime * (0.15 + 0.5 * iMotion);
    float3 base = float3(bg.rgb);
    float v = uv.y * 34.0 + 1.4 * sin(uv.x * 3.6 + t + uv.y * 2.5) + 0.7 * sin(uv.x * 8.3 - t * 1.3 + uv.y * 6.0);
    float band = floor(v);
    float f = abs(fract(v) - 0.5);
    float line = smoothstep(0.11, 0.02, f);
    float glow = exp(-f * 9.0) * 0.35;
    float3 tint = pal(band * 0.13 + t * 0.06);
    float fade = smoothstep(0.0, 0.25, uv.y) * smoothstep(1.0, 0.75, uv.y);
    float3 col = base + tint * (line * 0.95 + glow) * (0.35 + 0.65 * fade);
    return finish(col, fc);
}
"""

    private const val CAUSTICS = """
half4 main(float2 fc) {
    float2 uv = fc / iResolution.x;
    float t = iTime * (0.2 + 0.6 * iMotion) + 23.0;
    float2 p = mod(uv * 6.2832 * 1.6, 6.2832) - 250.0;
    float2 i = p;
    float c = 1.0;
    for (int n = 0; n < 5; n++) {
        float tt = t * (1.0 - 3.5 / float(n + 1));
        i = p + float2(cos(tt - i.x) + sin(tt + i.y), sin(tt - i.y) + cos(tt + i.x));
        c += 1.0 / length(float2(p.x / (sin(i.x + tt) / 0.005), p.y / (cos(i.y + tt) / 0.005)));
    }
    c /= 5.0;
    c = 1.17 - pow(c, 1.4);
    float light = clamp(pow(abs(c), 8.0), 0.0, 1.0);
    float2 g = fc / iResolution;
    float3 water = mix(pal(g.x * 1.2 + 0.2), float3(bg.rgb), 0.55 + 0.35 * g.y);
    float3 col = water + mix(float3(c0.rgb), float3(accent.rgb), 0.6) * light * 0.8;
    return finish(col, fc);
}
"""

    private const val BOKEH = """
half4 main(float2 fc) {
    float2 p = fc / iResolution.x;
    float H = iResolution.y / iResolution.x;
    float t = iTime * (0.05 + 0.25 * iMotion);
    float3 base = float3(bg.rgb);
    float3 col = base + float3(c3.rgb) * 0.06 * (1.0 - fc.y / iResolution.y);
    for (int i = 0; i < 18; i++) {
        float fi = float(i);
        float2 o = float2(hash(float2(fi, 1.7)), hash(float2(fi, 8.3)));
        float r = 0.04 + 0.11 * hash(float2(fi, 4.1));
        float2 c = float2(fract(o.x + t * (0.02 + 0.03 * o.y) * (mod(fi, 2.0) * 2.0 - 1.0)), H * fract(o.y - t * (0.03 + 0.04 * o.x)));
        float d = length(p - c);
        float disc = smoothstep(r, r * 0.86, d);
        float rim = smoothstep(r * 0.8, r * 0.97, d) * disc;
        float3 tint = pal(fi * 0.37 + t * 0.2);
        col += tint * (disc * 0.16 + rim * 0.12) * (0.6 + 0.4 * hash(float2(fi, 2.0)));
    }
    col = 1.0 - exp(-col * 1.6);
    return finish(col, fc);
}
"""

    private const val MARBLE = """
half4 main(float2 fc) {
    float2 p = (fc - 0.5 * iResolution) / iResolution.x * 1.8;
    float t = iTime * (0.03 + 0.18 * iMotion);
    float w = fbm(p * 1.4 + float2(t, -t * 0.7));
    float f = fbm(p * 1.1 + w * 1.8 + t * 0.4);
    float v = sin(p.x * 3.0 + p.y * 1.4 + f * 10.0);
    float vein = pow(1.0 - abs(v), 7.0);
    float fine = pow(1.0 - abs(sin(p.y * 5.0 + f * 17.0)), 18.0) * 0.4;
    float3 stone = mix(float3(bg.rgb) * 1.4, pal(f * 2.0 + 0.5), 0.55 + 0.3 * f);
    float3 col = mix(stone, float3(accent.rgb), clamp(vein * 0.75 + fine, 0.0, 1.0));
    float gloss = pow(max(1.0 - length(p - float2(-0.3, -0.6)), 0.0), 3.0) * 0.12;
    return finish(col + gloss, fc);
}
"""

    private const val MESH = """
half4 main(float2 fc) {
    float2 uv = fc / iResolution;
    float t = iTime * (0.05 + 0.25 * iMotion);
    float2 c = rot(uv - 0.5, t * 0.4) + 0.5;
    float2 k0 = float2(0.15 + 0.1 * sin(t), 0.1 + 0.08 * cos(t * 1.3));
    float2 k1 = float2(0.9 + 0.08 * cos(t * 0.8), 0.25 + 0.1 * sin(t * 1.1));
    float2 k2 = float2(0.2 + 0.1 * cos(t * 0.9), 0.85 + 0.08 * sin(t * 0.7));
    float2 k3 = float2(0.85 + 0.1 * sin(t * 1.2), 0.9 + 0.06 * cos(t));
    float w0 = 1.0 / pow(length(c - k0) + 0.05, 2.4);
    float w1 = 1.0 / pow(length(c - k1) + 0.05, 2.4);
    float w2 = 1.0 / pow(length(c - k2) + 0.05, 2.4);
    float w3 = 1.0 / pow(length(c - k3) + 0.05, 2.4);
    float3 col = (float3(c0.rgb) * w0 + float3(c1.rgb) * w1 + float3(c2.rgb) * w2 + float3(c3.rgb) * w3) / (w0 + w1 + w2 + w3);
    col = mix(col, float3(bg.rgb), 0.18);
    col += (hash(fc * 0.73 + fract(iTime)) - 0.5) * 0.035;
    return finish(col, fc);
}
"""

    private const val CONTOUR = """
half4 main(float2 fc) {
    float2 p = (fc - 0.5 * iResolution) / iResolution.x * 2.0;
    float t = iTime * (0.03 + 0.15 * iMotion);
    float n = (noise(p * 0.9 + float2(t, t * 0.6)) + 0.45 * noise(p * 1.9 - t * 0.4) + 0.2 * noise(p * 3.8)) * 7.0;
    float level = floor(n);
    float f = fract(n);
    float w = 0.04 + 0.03 * smoothstep(0.0, 1.0, abs(fract(level / 5.0) - 0.5));
    float line = smoothstep(w, 0.0, min(f, 1.0 - f));
    float major = mod(level, 5.0) < 0.5 ? 1.0 : 0.55;
    float3 base = float3(bg.rgb);
    float3 fill = mix(base, pal(level * 0.22), 0.12 + 0.05 * mod(level, 2.0));
    float3 col = mix(fill, pal(level * 0.22 + 0.5) * 1.1, line * major);
    return finish(col, fc);
}
"""

    private const val SMOKE = """
half4 main(float2 fc) {
    float2 p = (fc - 0.5 * iResolution) / iResolution.x * 1.6;
    float t = iTime * (0.06 + 0.3 * iMotion);
    float2 q = p + float2(0.0, t);
    float w = fbm(q * 2.0 - float2(t * 0.4, 0.0));
    float f = fbm(q * 1.4 + w * 1.6 + float2(0.0, -t * 0.5));
    float wisp = pow(smoothstep(0.35, 0.95, f), 1.8);
    float3 base = float3(bg.rgb);
    float3 col = base + pal(f * 2.2 + t * 0.15) * wisp * 1.25;
    col += float3(accent.rgb) * pow(wisp, 4.0) * 0.4;
    col *= 0.75 + 0.25 * smoothstep(1.2, 0.2, length(p));
    return finish(col, fc);
}
"""

    private const val FIREFLIES = """
half4 main(float2 fc) {
    float2 p = fc / iResolution.x;
    float H = iResolution.y / iResolution.x;
    float t = iTime * (0.1 + 0.4 * iMotion);
    float3 base = float3(bg.rgb);
    float fog = fbm(p * 3.0 + float2(t * 0.2, 0.0));
    float3 col = base + pal(fog * 2.0) * fog * 0.10;
    for (int i = 0; i < 26; i++) {
        float fi = float(i);
        float2 home = float2(hash(float2(fi, 3.3)), H * hash(float2(fi, 7.7)));
        float2 c = home + 0.08 * float2(sin(t * (0.7 + 0.3 * hash(float2(fi, 1.0))) + fi), cos(t * (0.5 + 0.4 * hash(float2(fi, 2.0))) + fi * 1.7));
        float d = length(p - c);
        float blink = 0.25 + 0.75 * pow(0.5 + 0.5 * sin(iTime * (0.8 + hash(float2(fi, 5.0))) + fi * 2.3), 2.0);
        float g = (0.0016 / (d * d + 0.0009) + 4.0 * exp(-d * d * 9000.0)) * blink;
        col += mix(float3(accent.rgb), pal(fi * 0.4), 0.35) * g * 0.45;
    }
    col = 1.0 - exp(-col * 1.4);
    return finish(col, fc);
}
"""

    private const val PEARL = """
half4 main(float2 fc) {
    float2 p = (fc - 0.5 * iResolution) / iResolution.x;
    float t = iTime * (0.1 + 0.4 * iMotion);
    float2 c = float2(0.04 * sin(t * 0.7), 0.05 * cos(t * 0.5));
    float R = 0.3;
    float2 d = (p - c) / R;
    float r2 = dot(d, d);
    float3 base = float3(bg.rgb);
    float3 col = base + pal(p.y * 1.2 + t * 0.05) * 0.10 * exp(-length(p) * 2.0);
    // Soft shadow under the pearl
    col *= 1.0 - 0.35 * exp(-dot(p - c - float2(0.0, 0.33), p - c - float2(0.0, 0.33)) * 30.0);
    if (r2 < 1.0) {
        float3 n = float3(d.x, -d.y, sqrt(1.0 - r2));
        n.xy = rot(n.xy, t * 0.3);
        float facing = n.z;
        float3 irid = pal(facing * 3.0 + n.x * 1.5 + t * 0.25);
        float3 l = normalize(float3(-0.5, 0.6, 0.65));
        float diff = max(dot(n, l), 0.0);
        float spec = pow(max(reflect(-l, n).z, 0.0), 40.0);
        float fres = pow(1.0 - facing, 3.0);
        float3 pearl = irid * (0.35 + 0.65 * diff) + float3(accent.rgb) * fres * 0.6 + spec * 0.9;
        float edge = smoothstep(1.0, 0.97, r2);
        col = mix(col, pearl, edge);
    } else {
        col += float3(accent.rgb) * exp(-(sqrt(r2) - 1.0) * 6.0) * 0.12;
    }
    return finish(col, fc);
}
"""

    private const val FLOW = """
half4 main(float2 fc) {
    float2 p = (fc - 0.5 * iResolution) / iResolution.x * 1.7;
    float t = iTime * (0.04 + 0.2 * iMotion);
    float psi = noise(p * 1.1 + float2(t, -t * 0.5)) + 0.5 * noise(p * 2.0 - t * 0.7) + 0.25 * noise(p * 3.7 + t * 0.4);
    float lines = abs(sin(psi * 30.0));
    float thin = smoothstep(0.22, 0.0, lines);
    float3 base = float3(bg.rgb);
    float3 col = base + pal(psi * 4.0 + t * 0.3) * (thin * 0.9 + (1.0 - lines) * 0.06);
    col *= 0.7 + 0.3 * smoothstep(1.4, 0.2, length(p));
    return finish(col, fc);
}
"""

    private const val HORIZON = """
half4 main(float2 fc) {
    float2 uv = fc / iResolution;
    float t = iTime * (0.03 + 0.15 * iMotion);
    float hz = 0.58;
    float3 base = float3(bg.rgb);
    float sunY = hz - 0.05 - 0.04 * sin(t);
    float aspect = iResolution.y / iResolution.x;
    float3 sky = mix(base, mix(float3(c0.rgb), float3(accent.rgb), 0.5), pow(smoothstep(0.0, hz, uv.y), 2.2));
    float2 sd = float2(uv.x - 0.5, (uv.y - sunY) * aspect);
    float s = length(sd);
    float3 col = sky + float3(accent.rgb) * (smoothstep(0.11, 0.105, s) + exp(-s * 6.0) * 0.4);
    if (uv.y > hz) {
        float dz = uv.y - hz;
        float3 sea = mix(pal(1.5) * 0.35, base, smoothstep(0.0, 0.4, dz));
        float wave = sin(dz * 900.0 / (dz * 20.0 + 1.0) + iTime * 1.2 * (0.3 + iMotion) + noise(float2(uv.x * 20.0, dz * 60.0)) * 3.0);
        float path = exp(-abs(uv.x - 0.5) * (6.0 + 30.0 * dz)) * smoothstep(0.0, 1.0, wave) * 0.6;
        col = sea + float3(accent.rgb) * path * (1.0 - dz * 1.5);
    }
    col += (noise(fc * 0.02 + t) - 0.5) * 0.02;
    return finish(col, fc);
}
"""

    private const val GALAXY = """
half4 main(float2 fc) {
    float2 p = (fc - 0.5 * iResolution) / iResolution.x;
    float t = iTime * (0.03 + 0.15 * iMotion);
    p = rot(p, 0.35);
    p.y *= 1.6;
    float r = length(p) + 0.0001;
    float a = atan(p.y, p.x);
    float arm = cos(2.0 * (a - log(r) * 2.4 + t));
    float dust = fbm(float2(a * 2.0 + t, log(r) * 4.0));
    float density = exp(-r * 4.2) * (0.45 + 0.55 * smoothstep(-0.2, 1.0, arm)) * (0.6 + 0.8 * dust);
    float3 base = float3(bg.rgb);
    float3 col = base + pal(r * 4.0 + dust + t * 0.2) * density * 2.2;
    col += float3(accent.rgb) * exp(-r * 22.0) * 1.2;
    float2 cell = floor(fc / 16.0);
    float h = hash(cell);
    if (h > 0.97) {
        float2 sp = (cell + 0.5 + (float2(hash(cell + 1.3), hash(cell + 6.6)) - 0.5) * 0.7) * 16.0;
        col += (1.0 - smoothstep(0.0, 1.5, length(fc - sp))) * (0.4 + 0.6 * hash(cell + 2.0));
    }
    col = 1.0 - exp(-col * 1.5);
    return finish(col, fc);
}
"""

    private const val PETALS = """
half4 main(float2 fc) {
    float2 p = (fc - 0.5 * iResolution) / iResolution.x;
    float t = iTime * (0.05 + 0.25 * iMotion);
    float r = length(p);
    float a = atan(p.y, p.x);
    float3 base = float3(bg.rgb);
    float3 col = base;
    for (int i = 0; i < 5; i++) {
        float fi = float(i);
        float k = 5.0 + fi;
        float spin = (mod(fi, 2.0) * 2.0 - 1.0) * t * (0.3 + fi * 0.08);
        float petal = pow(abs(cos((a + spin) * k * 0.5)), 1.5);
        float outer = 0.42 - fi * 0.075;
        float edge = outer * (0.55 + 0.45 * petal);
        float m = smoothstep(edge + 0.004, edge - 0.004, r) * smoothstep(edge - 0.06 - outer * 0.2, edge - 0.02, r);
        float3 tint = pal(fi * 0.8 + petal * 0.5);
        col = mix(col, tint * (0.5 + 0.6 * petal), m * 0.85);
    }
    col += float3(accent.rgb) * exp(-r * r * 300.0) * 0.8;
    return finish(col, fc);
}
"""

    private const val HAZE = """
half4 main(float2 fc) {
    float2 uv = fc / iResolution;
    float t = iTime * (0.04 + 0.2 * iMotion);
    float2 spot = float2(0.5 + 0.3 * sin(t), 0.4 + 0.25 * cos(t * 0.7));
    float d = length((uv - spot) * float2(1.0, iResolution.y / iResolution.x));
    float3 grad = mix(float3(c0.rgb), float3(c2.rgb), uv.y);
    grad = mix(grad, float3(c1.rgb), smoothstep(0.0, 1.0, uv.x) * 0.4);
    float3 col = mix(float3(bg.rgb), grad, 0.55) + float3(accent.rgb) * exp(-d * 3.5) * 0.35;
    float grain = hash(fc + fract(iTime * 3.0) * 100.0) - 0.5;
    col += grain * 0.06;
    return finish(col, fc);
}
"""

    private const val INK = """
half4 main(float2 fc) {
    float2 p = (fc - 0.5 * iResolution) / iResolution.x * 1.6;
    float t = iTime * (0.03 + 0.15 * iMotion);
    float3 paper = mix(float3(bg.rgb), float3(0.93, 0.91, 0.87), 0.88);
    float3 col = paper * (0.96 + 0.04 * noise(fc * 0.35));
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float2 q = p * 0.65 + float2(fi * 1.7, fi * 0.9);
        float f = noise(q * 1.3 + noise(q * 2.2 + t + fi) * 1.2 - t * 0.5) * 0.8 + 0.2 * noise(q * 5.0 + fi);
        float edgeIn = 0.5 + fi * 0.04;
        float pool = smoothstep(edgeIn, edgeIn + 0.06, f);
        float rim = smoothstep(edgeIn, edgeIn + 0.015, f) - smoothstep(edgeIn + 0.015, edgeIn + 0.05, f);
        float3 pig = pal(fi * 1.1 + 0.2);
        col = mix(col, col * mix(float3(1.0), pig, 0.75), pool * 0.85);
        col = mix(col, col * pig * 0.7, rim * 0.6);
    }
    return finish(col, fc);
}
"""
}
