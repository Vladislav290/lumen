package io.github.lumen.render

import io.github.lumen.data.Style

/**
 * The 0.9 set: grains and particles of light on black, spectrum visualizers, and more ASCII. Music comes in through
 * iBass, iBeat, iLevel and band(); without it every style still moves on its own.
 */
object VisualShaders {

    fun source(style: Style): String = when (style) {
        Style.WARP -> WARP
        Style.PYRAMID -> PYRAMID
        Style.VORTEX -> VORTEX
        Style.BLACK_HOLE -> BLACK_HOLE
        Style.HELIX -> HELIX
        Style.SATURN -> SATURN
        Style.STARS -> STARS
        Style.FLARE -> FLARE
        Style.TERRAIN -> TERRAIN
        Style.CLOTH -> CLOTH
        Style.BARS -> BARS
        Style.ORBIT -> ORBIT
        Style.ASCII_DONUT -> MinimalShaders.GLYPHS + CELLS + DONUT
        Style.ASCII_GLOBE -> MinimalShaders.GLYPHS + CELLS + GLOBE
        Style.ASCII_BARS -> MinimalShaders.GLYPHS + CELLS + ASCII_BARS
        Style.ASCII_EYE -> MinimalShaders.GLYPHS + CELLS + EYE
        else -> error("$style lives elsewhere")
    }

    /** Flying through stars at the speed of light. */
    private const val WARP = """
half4 main(float2 fc) {
    float2 p = (fc - float2(0.5, 0.46) * iResolution) / iResolution.x;
    float r = length(p);
    float s = atan(p.y, p.x) / 6.28318 + 0.5;
    float t = iTime * (0.12 + 0.35 * iMotion);
    float3 col = float3(bg.rgb) * 0.12;
    for (int i = 0; i < 4; i++) {
        float fi = float(i);
        float n = 60.0 + 38.0 * fi;
        float id = floor(s * n);
        float f = fract(s * n) - 0.5;
        float h = hash(float2(id, fi * 7.0 + 1.0));
        float h2 = hash(float2(id, fi * 5.0 + 2.0));
        float z = fract(h * 7.3 + t * (0.5 + 0.9 * h2));
        float head = z * z * 1.35 + 0.02;
        float tail = head * (0.80 - 0.22 * iMotion - 0.18 * iBass);
        float along = smoothstep(tail, head, r) * smoothstep(head + 0.004, head, r);
        float wide = abs(f + (h2 - 0.5) * 0.5) * r * 6.28318 / n;
        float line = smoothstep(0.0012 + 0.0022 * z, 0.0, wide);
        float3 tint = mix(float3(0.95), pal(h * 4.0), 0.45);
        col += tint * along * line * (0.25 + 1.1 * z);
    }
    float hole = smoothstep(0.010, 0.016, r);
    col = col * hole + mix(float3(1.0), float3(accent.rgb), 0.5) * exp(-r * 26.0) * hole * (0.18 + 0.4 * iBeat);
    return finish(col, fc);
}
"""

    /** A pyramid of glowing grains turning in the dark. */
    private const val PYRAMID = """
float cross2(float2 a, float2 b) { return a.x * b.y - a.y * b.x; }

float3 turned(float3 v, float a) {
    float2 xz = rot(v.xz, a);
    float2 yz = rot(float2(v.y, xz.y), -0.28);
    return float3(xz.x, yz.x, yz.y);
}

// x: how far inside the triangle, y: light falling on it
float2 face(float2 p, float3 a, float3 b, float3 c) {
    float s = sign(cross2(b.xy - a.xy, c.xy - a.xy));
    float d = min(min(cross2(b.xy - a.xy, p - a.xy) * s / length(b.xy - a.xy), cross2(c.xy - b.xy, p - b.xy) * s / length(c.xy - b.xy)), cross2(a.xy - c.xy, p - c.xy) * s / length(a.xy - c.xy));
    float3 n = normalize(cross(b - a, c - a));
    return float2(d, abs(dot(n, normalize(float3(0.5, -0.6, 0.62)))));
}

half4 main(float2 fc) {
    float2 p = (fc - float2(0.5, 0.45) * iResolution) / iResolution.x;
    float t = iTime * (0.12 + 0.4 * iMotion);
    float k = 1.0 + 0.05 * iBass;
    float3 a = turned(float3(0.0, -0.27, 0.0) * k, t);
    float3 b = turned(float3(0.27, 0.15, 0.0) * k, t);
    float3 c = turned(float3(-0.135, 0.15, 0.234) * k, t);
    float3 d = turned(float3(-0.135, 0.15, -0.234) * k, t);
    float px = max(1.0, floor(iResolution.x / 540.0));
    float grain = hash(floor(fc / px) + floor(iTime * 9.0) * 0.17);
    float body = 0.0;
    float edge = 0.0;
    float2 f = face(p, a, b, c);
    if (f.x > 0.0) { body += 0.10 + 0.42 * f.y * f.y; edge += exp(-f.x * 170.0); }
    f = face(p, a, c, d);
    if (f.x > 0.0) { body += 0.10 + 0.42 * f.y * f.y; edge += exp(-f.x * 170.0); }
    f = face(p, a, d, b);
    if (f.x > 0.0) { body += 0.10 + 0.42 * f.y * f.y; edge += exp(-f.x * 170.0); }
    f = face(p, b, d, c);
    if (f.x > 0.0) { body += 0.08 + 0.30 * f.y * f.y; edge += exp(-f.x * 170.0); }
    float lit = step(grain, clamp(body, 0.0, 0.92)) * (0.55 + 0.45 * body);
    float3 tint = mix(float3(0.96), pal(0.4 + p.y * 1.5), 0.38);
    float halo = exp(-length(p) * 6.5) * (0.16 + 0.22 * iBeat);
    float3 col = float3(bg.rgb) * 0.12 + tint * (lit * 0.85 + min(edge, 1.2) * 0.75) + float3(accent.rgb) * halo * step(grain, 0.75);
    return finish(col, fc);
}
"""

    /** Everything slides down a funnel. */
    private const val VORTEX = """
half4 main(float2 fc) {
    float2 p = (fc - float2(0.5, 0.42) * iResolution) / iResolution.x;
    p.y *= p.y > 0.0 ? 0.82 : 1.12;
    float r = length(p) + 1e-4;
    float a = atan(p.y, p.x);
    float t = iTime * (0.15 + 0.5 * iMotion);
    float lr = log(r);
    float hole = 0.115 + 0.02 * iBass;
    float3 col = float3(bg.rgb) * 0.12;
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float n = 72.0 + 40.0 * fi;
        float2 g = float2(fract((a + lr * 1.7 - t * (0.35 + 0.1 * fi)) / 6.28318) * n, lr * (9.0 + 3.0 * fi) + t * (2.2 + fi * 0.6));
        float2 id = floor(g);
        float2 f = fract(g) - 0.5;
        float h = hash(id + fi * 13.0);
        f.x += (h - 0.5) * 0.6;
        float dash = smoothstep(0.16, 0.02, abs(f.x)) * smoothstep(0.5, 0.15, abs(f.y));
        float on = step(0.42, h) * (0.3 + 0.7 * hash(id + 3.1));
        float rim = exp(-abs(r - hole * 1.35) * 9.0);
        col += mix(float3(0.92), pal(h * 3.0 + 0.3), 0.4) * dash * on * (0.16 + 0.95 * rim) * smoothstep(hole, hole * 1.35, r);
    }
    col += float3(accent.rgb) * exp(-abs(r - hole * 1.15) * 60.0) * (0.10 + 0.35 * iBeat);
    return finish(col * smoothstep(1.25, 0.5, r), fc);
}
"""

    /** A black hole bending the light of its own disk. */
    private const val BLACK_HOLE = """
float disk(float q, float a, float t) {
    float n = noise(float2(q * 34.0, a * 2.0 - t * 1.6 / (q + 0.12))) * 0.6 + noise(float2(q * 90.0, a * 5.0 - t * 2.6 / (q + 0.12))) * 0.4;
    return n * smoothstep(0.19, 0.24, q) * smoothstep(0.62, 0.30, q);
}

half4 main(float2 fc) {
    float2 p = (fc - float2(0.5, 0.44) * iResolution) / iResolution.x;
    p = rot(p, 0.42);
    float r = length(p);
    float t = iTime * (0.2 + 0.7 * iMotion);
    float shadow = 0.142;
    float grain = 0.72 + 0.56 * hash(floor(fc / max(1.0, floor(iResolution.x / 540.0))) + floor(iTime * 8.0) * 0.13);
    // The disk seen almost from its edge
    float2 q = float2(p.x, p.y / 0.20);
    float qr = length(q);
    float flat1 = disk(qr, atan(q.y, q.x), t);
    float front = (p.y > 0.0 || r > shadow) ? 1.0 : 0.0;
    // Its far side, lifted over and under the hole by gravity
    float lens = disk(0.20 + (r - shadow) * 1.35, atan(p.y, p.x) * 1.0, t) * smoothstep(shadow, shadow + 0.02, r) * (p.y < 0.0 ? 1.0 : 0.45);
    float side = 0.62 + 0.75 * smoothstep(0.35, -0.35, p.x);
    float ring = exp(-abs(r - shadow * 1.05) * 150.0);
    float light = (flat1 * front * 1.55 + lens * 0.95) * side * grain * (1.0 + 0.5 * iBass) + ring * (0.6 + 0.5 * iBeat);
    float3 hot = mix(pal(qr * 3.0 + 0.2), float3(1.0), clamp(light * 0.75, 0.0, 0.85));
    float star = step(0.9975, hash(floor(rot(fc, 0.7) / 3.0) * 1.37)) * (0.3 + 0.3 * sin(iTime + fc.x)) * step(0.36, r);
    float3 col = float3(bg.rgb) * 0.10 + hot * light + star;
    return finish(col, fc);
}
"""

    /** Two strands of dots winding round each other. */
    private const val HELIX = """
half4 main(float2 fc) {
    float2 p = (fc - 0.5 * iResolution) / iResolution.x;
    p = rot(p, 0.32);
    float t = iTime * (0.25 + 0.8 * iMotion);
    float3 col = float3(bg.rgb) * 0.12;
    float n = 46.0;
    for (int k = -1; k <= 1; k++) {
        float id = floor(p.y * n) + float(k);
        float y = (id + 0.5) / n;
        float v = band(fract(id / 24.0));
        float amp = 0.20 + 0.02 * sin(y * 5.0 + t) + 0.09 * v;
        for (int s = 0; s < 2; s++) {
            float ph = y * 5.2 + t + float(s) * 3.14159;
            float z = cos(ph);
            float2 c = float2(amp * sin(ph), y);
            float near = 0.5 + 0.5 * z;
            float d = length(p - c);
            float size = 0.0034 + 0.0042 * near;
            float3 tint = mix(pal(y * 1.4 + float(s) * 1.7), float3(1.0), 0.25 + 0.4 * near);
            col += tint * (smoothstep(size, size * 0.35, d) * (0.5 + 0.5 * near) + exp(-d * 130.0) * 0.22 * near);
            // Loose dust around the strand
            float2 o = float2(hash(float2(id, float(s))) - 0.5, hash(float2(id, float(s) + 5.0)) - 0.5) * 0.09;
            col += tint * smoothstep(0.0022, 0.0006, length(p - c - o)) * 0.4 * near;
        }
        if (mod(id, 4.0) < 0.5) {
            float ph = y * 5.2 + t;
            float w = amp * abs(sin(ph));
            col += pal(y + 0.5) * smoothstep(0.0012, 0.0003, abs(p.y - y)) * step(abs(p.x), w) * 0.28;
        }
    }
    return finish(col, fc);
}
"""

    /** A planet of dots with rings. */
    private const val SATURN = """
half4 main(float2 fc) {
    float2 p = (fc - float2(0.5, 0.45) * iResolution) / iResolution.x;
    p = rot(p, 0.38);
    float t = iTime * (0.1 + 0.35 * iMotion);
    float R = 0.205 + 0.010 * iBass;
    float r = length(p);
    float3 col = float3(bg.rgb) * 0.12;
    if (r < R) {
        float3 n = float3(p, sqrt(R * R - r * r)) / R;
        float lat = asin(clamp(n.y, -1.0, 1.0));
        float row = floor(lat * 9.0);
        float yc = (row + 0.5) / 9.0;
        float ring = max(4.0, floor(30.0 * cos(yc)));
        float lon = atan(n.x, n.z) + t;
        float2 f = float2(fract(lon / 6.28318 * ring) - 0.5, fract(lat * 9.0) - 0.5);
        float d = length(f * float2(6.28318 / ring * 9.0 * cos(yc), 1.0));
        float lit = 0.20 + 0.95 * pow(clamp(dot(n, normalize(float3(-0.5, -0.45, 0.74))), 0.0, 1.0), 1.2);
        col += mix(pal(lat + 1.0), float3(1.0), 0.45) * smoothstep(0.36, 0.17, d) * lit * 1.3 * smoothstep(0.0, 0.25, n.z);
    }
    float2 q = float2(p.x, p.y / 0.24);
    float qr = length(q);
    float qa = atan(q.y, q.x);
    float hidden = (p.y < 0.0 && r < R) ? 0.0 : 1.0;
    for (int i = 0; i < 4; i++) {
        float fi = float(i);
        float rr = 0.285 + 0.040 * fi;
        float n = 70.0 + 14.0 * fi;
        float s = qa / 6.28318 * n - t * (3.0 - 0.5 * fi) * 4.0;
        float id = mod(floor(s), n);
        float f = fract(s) - 0.5;
        float d = length(float2(f * 6.28318 * rr / n, (qr - rr) * 0.45));
        float bright = 0.35 + 0.65 * hash(float2(id, fi)) + 0.8 * band(fract(id / n)) ;
        col += mix(float3(0.95), pal(fi * 0.8), 0.5) * smoothstep(0.0046, 0.0014, d) * bright * hidden * 1.25;
    }
    // One bright arc runs round the ring
    float arc = pow(0.5 + 0.5 * cos(qa - t * 2.0), 24.0) * exp(-abs(qr - 0.285) * 110.0);
    col += float3(accent.rgb) * arc * hidden * (0.8 + 0.6 * iBeat);
    return finish(col, fc);
}
"""

    /** Stars that find each other and draw lines. */
    private const val STARS = """
float2 node(float2 id, float t) {
    float a = hash(id) * 6.28318 + t * (0.4 + 0.6 * hash(id + 2.0));
    return id + 0.5 + 0.36 * float2(cos(a), sin(a * 1.3));
}

float seg(float2 p, float2 a, float2 b) {
    float2 d = b - a;
    float k = clamp(dot(p - a, d) / dot(d, d), 0.0, 1.0);
    return length(p - a - d * k);
}

half4 main(float2 fc) {
    float2 p = fc / iResolution.x * 4.2;
    float t = iTime * (0.12 + 0.4 * iMotion);
    float2 id = floor(p);
    float2 me = node(id, t);
    float line = 0.0;
    float3 dots = float3(0.0);
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            float2 o = id + float2(float(x), float(y));
            float2 n = node(o, t);
            float d = length(p - n);
            float h = hash(o + 9.0);
            float pulse = 0.5 + 0.5 * h + 0.9 * band(h);
            dots += mix(float3(1.0), pal(h * 4.0), 0.5) * (smoothstep(0.030, 0.010, d) + exp(-d * 13.0) * 0.20 * pulse) * pulse;
            // Lines to this cell's own star, plus the two diagonals that cross it from outside
            float len = length(n - me);
            line += smoothstep(0.013, 0.004, seg(p, n, me)) * smoothstep(1.35, 0.5, len);
        }
    }
    float2 l = node(id + float2(-1.0, 0.0), t);
    float2 rr = node(id + float2(1.0, 0.0), t);
    float2 u = node(id + float2(0.0, -1.0), t);
    float2 d2 = node(id + float2(0.0, 1.0), t);
    line += smoothstep(0.013, 0.004, seg(p, l, u)) * smoothstep(1.35, 0.5, length(l - u));
    line += smoothstep(0.013, 0.004, seg(p, u, rr)) * smoothstep(1.35, 0.5, length(u - rr));
    line += smoothstep(0.013, 0.004, seg(p, rr, d2)) * smoothstep(1.35, 0.5, length(rr - d2));
    line += smoothstep(0.013, 0.004, seg(p, d2, l)) * smoothstep(1.35, 0.5, length(d2 - l));
    float3 col = float3(bg.rgb) * 0.14 + dots * 0.85 + mix(pal(p.y * 0.5), float3(accent.rgb), 0.5) * min(line, 1.0) * (0.34 + 0.5 * iBeat);
    return finish(col, fc);
}
"""

    /** One star flares up and throws sparks. */
    private const val FLARE = """
half4 main(float2 fc) {
    float2 p = (fc - float2(0.5, 0.42) * iResolution) / iResolution.x;
    float t = iTime * (0.1 + 0.35 * iMotion);
    float2 q = rot(p, 0.18 + 0.05 * sin(t));
    float r = length(p) + 1e-4;
    float swell = 1.0 + 0.12 * sin(t * 3.0) + 0.6 * iBass;
    float rays = 0.0011 / (abs(q.x) + 0.0011) * exp(-abs(q.y) * 4.2 / swell) + 0.0011 / (abs(q.y) + 0.0011) * exp(-abs(q.x) * 6.5 / swell);
    float2 w = rot(q, 0.785);
    rays += (0.0007 / (abs(w.x) + 0.0007) * exp(-abs(w.y) * 15.0) + 0.0007 / (abs(w.y) + 0.0007) * exp(-abs(w.x) * 15.0)) * 0.6;
    float core = exp(-r * 34.0 / swell) * 1.3 + exp(-r * 8.0) * 0.14;
    float3 col = float3(bg.rgb) * 0.12 + mix(float3(1.0), pal(0.4), 0.28) * (rays * 0.95 + core);
    float s = atan(p.y, p.x) / 6.28318 + 0.5;
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float n = 26.0 + 17.0 * fi;
        float id = floor(s * n);
        float h = hash(float2(id, fi + 4.0));
        float h2 = hash(float2(id, fi + 8.0));
        float z = fract(h * 5.0 + t * (0.18 + 0.3 * h2));
        float rr = 0.03 + 0.75 * z;
        float ang = (fract(s * n) - 0.5 + (h2 - 0.5) * 0.6) * 6.28318 * r / n;
        float d = length(float2(ang, r - rr));
        float tw = 0.5 + 0.5 * sin(iTime * (3.0 + 5.0 * h) + h * 30.0);
        float size = 0.0018 + 0.0032 * h;
        col += mix(float3(1.0), pal(h * 4.0), 0.5) * (smoothstep(size, size * 0.3, d) + exp(-d * 190.0) * 0.4) * (1.0 - z) * (0.4 + 0.6 * tw);
    }
    return finish(col, fc);
}
"""

    /** Hills made of dots, rolling towards you. */
    private const val TERRAIN = """
half4 main(float2 fc) {
    float2 uv = float2((fc.x - 0.5 * iResolution.x) / iResolution.x, fc.y / iResolution.y);
    float asp = iResolution.y / iResolution.x;
    float t = iTime * (0.08 + 0.3 * iMotion);
    float3 col = float3(bg.rgb) * 0.12;
    for (int i = 0; i < 26; i++) {
        float z = (float(i) + 1.0 - fract(t * 5.0)) / 26.0;
        if (z <= 0.02) continue;
        float row = float(i) + floor(t * 5.0);
        float scale = 0.16 + 1.3 * z * z;
        float base = 0.36 + 0.62 * z * z;
        float cell = 0.021 * scale + 0.004;
        float ix = floor(uv.x / cell);
        float x = (ix + 0.5) * cell;
        float wx = x / scale;
        float h = noise(float2(wx * 5.0 + 20.0, row * 0.16)) * 0.7 + noise(float2(wx * 11.0 + 7.0, row * 0.33)) * 0.3;
        h = h * h * (0.20 + 0.10 * band(clamp(abs(wx) * 0.9, 0.0, 0.99)));
        float y = base - h * scale;
        float d = length(float2(uv.x - x, (uv.y - y) * asp));
        float size = 0.0017 + 0.0036 * z;
        float3 tint = mix(pal(h * 9.0 + 0.2), float3(1.0), 0.35);
        col += tint * smoothstep(size, size * 0.35, d) * (0.34 + 0.95 * z) * (0.75 + 4.5 * h);
    }
    col += float3(accent.rgb) * exp(-abs(uv.y - 0.36) * 60.0) * exp(-abs(uv.x) * 3.0) * (0.05 + 0.25 * iBeat);
    return finish(col, fc);
}
"""

    /** A net of light pulled by slow hands. */
    private const val CLOTH = """
half4 main(float2 fc) {
    float2 p = fc / iResolution.x;
    float t = iTime * (0.12 + 0.45 * iMotion);
    float2 w = p + 0.055 * float2(sin(p.y * 4.1 + t) + 0.6 * sin(p.y * 8.3 - t * 1.3 + p.x * 3.0), cos(p.x * 5.3 - t * 0.9) + 0.6 * sin(p.x * 7.7 + t * 1.1 + p.y * 2.0));
    float2 c = float2(0.5, 0.5 * iResolution.y / iResolution.x) + 0.25 * float2(sin(t * 0.7), cos(t * 0.53));
    float2 dir = w - c;
    float dd = dot(dir, dir);
    w += dir * exp(-dd * 9.0) * (0.45 * sin(t * 0.8) + 0.8 * iBass);
    float n = 11.0;
    float2 g = abs(fract(w * n) - 0.5);
    float2 near = 0.5 - g;
    float e = n / iResolution.x;
    float line = max(smoothstep(e * 1.7, e * 0.4, near.x), smoothstep(e * 1.7, e * 0.4, near.y));
    float knot = smoothstep(0.10, 0.02, length(near));
    float lit = 0.22 + 0.78 * exp(-dd * 5.0);
    float3 col = float3(bg.rgb) * 0.12 + mix(float3(0.92), pal(w.y * 1.3), 0.45) * line * lit * 0.8 + float3(accent.rgb) * knot * lit * (0.35 + 0.65 * iBeat);
    return finish(col, fc);
}
"""

    /** The spectrum as thin rounded bars. */
    private const val BARS = """
half4 main(float2 fc) {
    float2 p = (fc - float2(0.5, 0.5) * iResolution) / iResolution.x;
    float n = 24.0;
    float w = 0.84 / n;
    float x = p.x + 0.42;
    float id = floor(x / w);
    float3 col = float3(bg.rgb) * 0.14;
    if (id >= 0.0 && id < n) {
        // Low notes in the middle, high ones at both ends
        float m = abs(id - 11.5) / 11.5;
        float v = band(m);
        float hgt = 0.008 + 0.30 * v;
        float2 q = float2(x - (id + 0.5) * w, p.y);
        float d = length(float2(q.x, max(abs(q.y) - hgt, 0.0))) - w * 0.26;
        float3 tint = mix(pal(m * 2.2), float3(accent.rgb), clamp(v * 0.7, 0.0, 1.0));
        float up = 0.55 + 0.45 * smoothstep(0.0, hgt + 0.01, abs(p.y));
        col += tint * smoothstep(0.0016, -0.0010, d) * up + tint * exp(-max(d, 0.0) * 70.0) * (0.10 + 0.35 * v);
    }
    return finish(col, fc);
}
"""

    /** The spectrum bent into a circle. */
    private const val ORBIT = """
half4 main(float2 fc) {
    float2 p = (fc - float2(0.5, 0.44) * iResolution) / iResolution.x;
    float t = iTime * (0.05 + 0.2 * iMotion);
    float r = length(p);
    float a = atan(p.x, -p.y);
    float k = abs(a) / 3.14159;
    float n = 120.0;
    float s = a / 6.28318 * n;
    float id = floor(s);
    float v = band(abs((id + 0.5) / n * 2.0));
    float R = 0.235 + 0.012 * iBass;
    float f = (fract(s) - 0.5) * 6.28318 * r / n;
    float len = 0.006 + 0.17 * v;
    float bar = smoothstep(0.0022, 0.0009, abs(f)) * smoothstep(R - 0.001, R + 0.001, r) * smoothstep(R + len + 0.002, R + len - 0.002, r);
    float inner = smoothstep(0.0022, 0.0009, abs(f)) * smoothstep(R - len * 0.35 - 0.012, R - len * 0.35 - 0.010, r) * smoothstep(R - 0.008, R - 0.010, r);
    float3 tint = mix(pal(k * 2.0 + t), float3(1.0), 0.2 + 0.4 * v);
    float ring = exp(-abs(r - R + 0.004) * 330.0);
    float3 col = float3(bg.rgb) * 0.12 + tint * (bar + inner * 0.45) + pal(k * 2.0 + t) * ring * 0.5;
    col += float3(accent.rgb) * exp(-abs(r - R) * 14.0) * (0.05 + 0.10 * iBass + 0.20 * iBeat);
    // On a beat a thin circle leaves the ring
    float wave = R + (1.0 - iBeat) * 0.22;
    col += float3(accent.rgb) * exp(-abs(r - wave) * 300.0) * iBeat * 0.7;
    return finish(col, fc);
}
"""

    /** Shared by the ASCII styles: the character cell under a pixel. */
    private const val CELLS = """
float2 cellSize(float n) { float w = iResolution.x / n; return float2(w, w * 1.55); }
float3 typed(float b, float3 tint, float2 q) { return tint * glyph(floor(clamp(b, 0.0, 1.0) * 9.99), q) * (0.35 + 0.65 * clamp(b, 0.0, 1.0)); }
"""

    /** The famous doughnut of characters. */
    private const val DONUT = """
float torus(float3 p, float a, float b) {
    p.yz = rot(p.yz, a);
    p.xz = rot(p.xz, b);
    float2 q = float2(length(p.xy) - 0.62, p.z);
    return length(q) - 0.27 - 0.05 * iBass;
}

half4 main(float2 fc) {
    float2 cs = cellSize(58.0);
    float2 id = floor(fc / cs);
    float2 p = ((id + 0.5) * cs - float2(0.5, 0.44) * iResolution) / iResolution.x * 2.35;
    float t = iTime * (0.25 + 0.7 * iMotion);
    float a = t;
    float b = t * 0.61;
    float3 col = float3(bg.rgb) * 0.14;
    if (length(p) < 1.05) {
        float3 ro = float3(p, -2.0);
        float z = 0.9;
        float d = 1.0;
        for (int i = 0; i < 26; i++) {
            d = torus(ro + float3(0.0, 0.0, z), a, b);
            if (d < 0.004 || z > 3.2) break;
            z += d;
        }
        if (d < 0.02) {
            float3 h = ro + float3(0.0, 0.0, z);
            float2 e = float2(0.01, 0.0);
            float3 n = normalize(float3(torus(h + e.xyy, a, b) - torus(h - e.xyy, a, b), torus(h + e.yxy, a, b) - torus(h - e.yxy, a, b), torus(h + e.yyx, a, b) - torus(h - e.yyx, a, b)));
            float lit = 0.12 + 0.88 * max(dot(n, normalize(float3(-0.5, -0.7, -0.6))), 0.0) + 0.25 * iBeat;
            col += typed(lit, mix(float3(0.95), pal(n.y * 1.2 + 1.5), 0.45), fract(fc / cs));
        }
    }
    return finish(col, fc);
}
"""

    /** A world of characters turning. */
    private const val GLOBE = """
half4 main(float2 fc) {
    float2 cs = cellSize(62.0);
    float2 id = floor(fc / cs);
    float2 p = ((id + 0.5) * cs - float2(0.5, 0.44) * iResolution) / iResolution.x;
    float t = iTime * (0.12 + 0.35 * iMotion);
    float R = 0.36 + 0.012 * iBass;
    float r = length(p);
    float3 col = float3(bg.rgb) * 0.14;
    float2 q = fract(fc / cs);
    if (r < R) {
        float3 n = float3(p, sqrt(R * R - r * r)) / R;
        n.yz = rot(n.yz, 0.35);
        float2 ll = float2(atan(n.x, n.z) + t, asin(clamp(n.y, -1.0, 1.0)));
        // Noise on the sphere itself, so there is no seam
        float3 s = float3(cos(ll.y) * cos(ll.x), sin(ll.y), cos(ll.y) * sin(ll.x)) * 1.7 + 4.0;
        float land = noise(s.xy * 1.6) * 0.4 + noise(s.yz * 1.6 + 9.0) * 0.4 + noise(s.xz * 3.4) * 0.35;
        float lit = clamp(dot(float3(p, sqrt(R * R - r * r)) / R, normalize(float3(-0.55, -0.4, 0.73))), 0.0, 1.0);
        float isle = step(0.60, land);
        float b = isle > 0.5 ? 0.35 + 0.65 * lit : 0.10 + 0.16 * lit;
        float3 tint = isle > 0.5 ? mix(float3(0.95), pal(land * 4.0), 0.55) : pal(2.4);
        col += typed(b + 0.2 * iBeat * isle, tint, q);
    } else {
        float h = hash(id + 1.3);
        if (h > 0.988) col += typed((0.5 + 0.5 * sin(iTime * (0.6 + h) + h * 50.0)) * 0.5, float3(0.9), q);
        col += float3(accent.rgb) * exp(-(r - R) * 34.0) * 0.06;
    }
    return finish(col, fc);
}
"""

    /** The spectrum typed on a terminal. */
    private const val ASCII_BARS = """
half4 main(float2 fc) {
    float2 cs = cellSize(48.0);
    float2 id = floor(fc / cs);
    float rows = floor(iResolution.y / cs.y);
    float v = band(abs((id.x + 0.5) / 48.0 * 2.0 - 1.0));
    float mid = floor(rows * 0.5);
    float d = abs(id.y - mid);
    float hgt = 1.0 + v * rows * 0.34;
    float t = iTime * (0.5 + iMotion);
    float3 col = float3(bg.rgb) * 0.14;
    float2 q = fract(fc / cs);
    if (d < hgt) {
        float k = 1.0 - d / hgt;
        float b = 0.25 + 0.75 * k + 0.12 * (hash(id + floor(t * 6.0)) - 0.5);
        col += typed(b, mix(pal(d / rows * 6.0 + 0.3), float3(1.0), k * 0.45), q);
    } else {
        float h = hash(id + floor(t * 0.7 + hash(id) * 9.0));
        col += typed(step(0.975, h) * 0.22, pal(1.0), q);
    }
    return finish(col, fc);
}
"""

    /** An eye that looks around and blinks. */
    private const val EYE = """
half4 main(float2 fc) {
    float2 cs = cellSize(66.0);
    float2 id = floor(fc / cs);
    float2 p = ((id + 0.5) * cs - float2(0.5, 0.44) * iResolution) / iResolution.x;
    float t = iTime * (0.4 + 0.6 * iMotion);
    // A blink now and then, and a squint on a beat
    float cyc = fract(t * 0.13);
    float open = 1.0 - smoothstep(0.03, 0.0, abs(cyc - 0.5)) - 0.18 * iBeat;
    float x = p.x / 0.42;
    float lid = 0.205 * max(open, 0.02) * (1.0 - x * x);
    float2 look = float2(0.07 * sin(t * 0.5) + 0.03 * sin(t * 1.7), 0.022 * sin(t * 0.8));
    float r = length(p - look);
    float b = 0.0;
    float3 tint = float3(0.92);
    if (abs(x) < 1.0 && abs(p.y) < lid) {
        float iris = 0.112;
        float pupil = 0.044 + 0.020 * iBass;
        b = 0.30 + 0.12 * noise(p * 40.0) - 0.25 * smoothstep(0.55, 1.0, abs(x));
        if (r < iris) {
            float a = atan(p.y - look.y, p.x - look.x);
            float fibre = noise(float2(a * 9.0, r * 22.0 - t * 0.6));
            b = 0.42 + 0.55 * fibre + 0.35 * smoothstep(iris * 0.95, iris * 0.75, r) - 0.45 * smoothstep(iris * 0.86, iris, r);
            tint = mix(pal(r * 16.0 + 0.3), float3(accent.rgb), 0.35);
        }
        if (r < pupil) b = 0.0;
        if (length(p - look - float2(-0.032, -0.036)) < 0.016) { b = 1.0; tint = float3(1.0); }
    }
    float rim = abs(x) < 1.06 ? exp(-abs(abs(p.y) - lid) * 90.0) : 0.0;
    float lash = exp(-abs(abs(p.y) - lid - 0.05) * 26.0) * step(abs(x), 0.98) * step(0.55, hash(float2(id.x, 3.0))) * (p.y < 0.0 ? 0.5 : 0.18);
    b = max(b, max(rim * 0.95, lash));
    float3 col = float3(bg.rgb) * 0.14 + typed(b, tint, fract(fc / cs));
    return finish(col, fc);
}
"""
}