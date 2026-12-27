package io.github.lumen.render

import io.github.lumen.data.Style

/**
 * AGSL sources for every style. Each one is a single full-screen fragment shader: one draw call
 * per frame, no textures except the album cover for the cover styles.
 */
object Shaders {

    fun source(style: Style): String = when (style) {
        Style.LIQUID -> HEADER + LIQUID
        Style.AURORA -> HEADER + AURORA
        Style.RIBBONS -> HEADER + RIBBONS
        Style.LAVA -> HEADER + LAVA
        Style.HALFTONE -> HEADER + HALFTONE
        Style.RIPPLE -> HEADER + COVER + RIPPLE
        Style.ASCII_ART -> HEADER + COVER + MinimalShaders.GLYPHS + MinimalShaders.ART
        else -> HEADER + MoreShaders.source(style)
    }

    /** Uniforms shared by every style, plus small helpers. */
    internal const val HEADER = """
uniform float2 iResolution;
uniform float iTime;
uniform float iMotion;
layout(color) uniform half4 c0;
layout(color) uniform half4 c1;
layout(color) uniform half4 c2;
layout(color) uniform half4 c3;
layout(color) uniform half4 bg;
layout(color) uniform half4 accent;
// 1 = AMOLED: near-blacks are crushed to true #000000 so those pixels switch off.
uniform float iAmoled;
// Music, all 0..1. Zero (and calmly breathing bands) when nothing is heard.
uniform float iBeat;
uniform float iBass;
uniform float iLevel;
uniform float iBand[24];

// The spectrum at x = 0 (low) .. 1 (high), smooth between the bands.
float band(float x) {
    x = clamp(x, 0.0, 1.0) * 23.0;
    float v = 0.0;
    for (int i = 0; i < 24; i++) v += iBand[i] * max(1.0 - abs(float(i) - x), 0.0);
    return v;
}

float hash(float2 p) {
    return fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i);
    float b = hash(i + float2(1.0, 0.0));
    float c = hash(i + float2(0.0, 1.0));
    float d = hash(i + float2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

// Fractal noise: five octaves, each rotated so the layers never line up.
float fbm(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 5; i++) {
        v += a * noise(p);
        p = float2(1.6 * p.x + 1.2 * p.y, -1.2 * p.x + 1.6 * p.y) + 3.7;
        a *= 0.5;
    }
    return v;
}

float2 rot(float2 p, float a) {
    float c = cos(a);
    float s = sin(a);
    return float2(c * p.x - s * p.y, s * p.x + c * p.y);
}

// Smooth walk through the four palette colours; k wraps every 4.
float3 pal(float k) {
    k = mod(k, 4.0);
    float3 a = float3(c0.rgb);
    float3 b = float3(c1.rgb);
    float3 c = float3(c2.rgb);
    float3 d = float3(c3.rgb);
    if (k < 1.0) return mix(a, b, k);
    if (k < 2.0) return mix(b, c, k - 1.0);
    if (k < 3.0) return mix(c, d, k - 2.0);
    return mix(d, a, k - 3.0);
}

half4 finish(float3 col, float2 fc) {
    // Every style swells a little with a beat
    col *= 1.0 + 0.10 * iBass + 0.20 * iBeat;
    if (iAmoled > 0.5) {
        // No dither here: it would lift true black to 1/255.
        col = max((col - 0.045) / 0.955, 0.0);
    } else {
        col += (hash(fc + fract(iTime * 7.0)) - 0.5) / 255.0;
    }
    return half4(half3(clamp(col, 0.0, 1.0)), 1.0);
}
"""

    /** The cover, centre-cropped to the screen, with the colour mode applied. */
    internal const val COVER = """
uniform shader cover;
uniform float2 iCover;
uniform float iSat;

float3 grade(float3 c) {
    float l = dot(c, float3(0.299, 0.587, 0.114));
    return mix(float3(l), c, iSat);
}

float2 coverPx(float2 fc) {
    float s = max(iResolution.x / iCover.x, iResolution.y / iCover.y);
    return (fc - 0.5 * iResolution) / s + 0.5 * iCover;
}

float3 tex(float2 fc) {
    float2 px = clamp(coverPx(fc), float2(0.5), iCover - 0.5);
    return grade(float3(cover.eval(px).rgb));
}

float vignette(float2 fc) {
    float2 uv = fc / iResolution - 0.5;
    return smoothstep(0.85, 0.2, length(uv * float2(1.0, 0.8)));
}
"""

    private const val LIQUID = """
float blob(float2 p, float2 c, float r) {
    float2 d = p - c;
    return exp(-dot(d, d) / (r * r));
}

half4 main(float2 fc) {
    float2 uv = fc / iResolution;
    float aspect = iResolution.y / iResolution.x;
    float2 p = float2(uv.x, uv.y * aspect);
    float t = iTime * (0.12 + 0.38 * iMotion);
    float warp = 0.03 + 0.09 * iMotion;
    p += warp * float2(sin(p.y * 2.7 + t * 1.3) + 0.5 * sin(p.y * 5.1 - t * 0.7),
                       sin(p.x * 3.1 - t * 1.1) + 0.5 * sin(p.x * 4.3 + t * 0.9));

    float2 k0 = float2(0.28 + 0.20 * sin(t * 0.83), aspect * (0.26 + 0.12 * cos(t * 0.71)));
    float2 k1 = float2(0.74 + 0.18 * cos(t * 0.77 + 1.0), aspect * (0.44 + 0.16 * sin(t * 0.61 + 2.0)));
    float2 k2 = float2(0.36 + 0.22 * sin(t * 0.52 + 4.0), aspect * (0.70 + 0.13 * cos(t * 0.93 + 1.5)));
    float2 k3 = float2(0.66 + 0.20 * cos(t * 0.67 + 3.0), aspect * (0.88 + 0.08 * sin(t * 1.07)));

    float w0 = blob(p, k0, 0.42);
    float w1 = blob(p, k1, 0.40);
    float w2 = blob(p, k2, 0.46);
    float w3 = blob(p, k3, 0.36);
    float wb = 0.12;
    float sum = w0 + w1 + w2 + w3 + wb;

    float3 base = float3(bg.rgb);
    float3 col = (float3(c0.rgb) * w0 + float3(c1.rgb) * w1 + float3(c2.rgb) * w2
                + float3(c3.rgb) * w3 + base * wb) / sum;
    float glow = clamp((sum - wb) * 1.15, 0.0, 1.0);
    // AMOLED: the gaps between blobs open up into wide areas of pure black.
    float lo = iAmoled > 0.5 ? 0.22 : 0.0;
    col = mix(base, col, smoothstep(lo, 1.0, glow));
    col += 0.06 * pow(clamp(w0 + w2, 0.0, 1.0), 3.0);
    return finish(col, fc);
}
"""

    private const val AURORA = """
half4 main(float2 fc) {
    float2 uv = fc / iResolution;
    float t = iTime * (0.15 + 0.45 * iMotion);
    float3 base = float3(bg.rgb);
    float3 col = mix(base * 0.6, base * 1.5 + float3(c3.rgb) * 0.04, uv.y);

    // Stars, sparser towards the horizon.
    float2 cell = floor(fc / 22.0);
    float h = hash(cell);
    if (h > 0.982) {
        float2 sp = (cell + 0.5 + (float2(hash(cell + 3.1), hash(cell + 7.3)) - 0.5) * 0.6) * 22.0;
        float d = length(fc - sp);
        float tw = 0.55 + 0.45 * sin(iTime * 1.7 + h * 90.0);
        col += (1.0 - smoothstep(0.0, 1.8, d)) * tw * 0.7 * (1.0 - uv.y);
    }

    // Three curtains: a sharp lower hem, light fading upward, vertical rays.
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float x = uv.x;
        float hem = 0.30 + fi * 0.14 + 0.05 * sin(x * 2.3 + t * 0.7 + fi * 1.7) + 0.03 * sin(x * 5.1 - t * 1.1 + fi);
        float dy = uv.y - hem;
        float body = dy < 0.0 ? exp(dy * (6.0 + fi * 2.0)) : exp(-dy * dy * 1400.0);
        float rays = 0.45 + 0.55 * noise(float2(x * 26.0 + fi * 13.0, t * 0.8));
        rays *= 0.75 + 0.25 * sin(x * 70.0 + noise(float2(x * 6.0, t * 0.3)) * 6.0);
        float fade = 0.35 + 0.65 * noise(float2(x * 2.5 + t * 0.2, fi * 5.0));
        col += pal(fi * 1.3 + x * 1.5 + t * 0.1) * body * rays * fade * 1.3;
    }
    col = 1.0 - exp(-col * 1.7);
    return finish(col, fc);
}
"""


    private const val RIBBONS = """
half4 main(float2 fc) {
    float2 c = (fc - 0.5 * iResolution) / iResolution.x;
    float t = iTime * (0.1 + 0.35 * iMotion);
    float ang = -0.6;
    float2 q = float2(cos(ang) * c.x - sin(ang) * c.y, sin(ang) * c.x + cos(ang) * c.y);
    float v = q.x * 18.0 + 2.2 * sin(q.y * 4.0 + t) + 1.1 * sin(q.y * 9.0 - t * 1.3 + q.x * 3.0);
    float s = sin(v);
    float shade = 0.5 + 0.5 * cos(v - 0.9);
    float ridge = pow(max(s, 0.0), 8.0);
    float depth = 0.2 + 0.8 * (0.5 + 0.5 * s);
    float3 tint = pal(q.y * 1.6 + t * 0.2 + 1.0);
    float3 base = float3(bg.rgb);
    float3 col = mix(base, tint, depth * shade);
    col += float3(accent.rgb) * ridge * 0.3;
    float vig = smoothstep(0.95, 0.15, length(c * float2(1.0, 0.65)));
    col = mix(base, col, 0.3 + 0.7 * vig);
    return finish(col, fc);
}
"""

    private const val LAVA = """
half4 main(float2 fc) {
    float2 p = fc / iResolution.x;
    float H = iResolution.y / iResolution.x;
    float t = iTime * (0.08 + 0.3 * iMotion);
    float field = 0.0;
    float3 acc = float3(0.0);
    // Blobs drift up and down a narrower column, like wax in a lamp, so they meet and merge.
    for (int i = 0; i < 7; i++) {
        float fi = float(i);
        float x = 0.5 + 0.24 * sin(t * (0.5 + 0.13 * fi) + fi * 2.1);
        float y = H * (0.5 + 0.38 * sin(t * (0.35 + 0.07 * fi) + fi * 1.3));
        float r = 0.17 + 0.05 * sin(fi * 3.7);
        float2 d = p - float2(x, y);
        float k = r * r / (dot(d, d) + 0.0001);
        field += k;
        acc += pal(fi * 0.57) * k;
    }
    float3 blobCol = acc / field;
    float3 base = float3(bg.rgb);
    float edge = smoothstep(0.9, 1.1, field);
    float rim = smoothstep(0.8, 1.0, field) - smoothstep(1.0, 1.4, field);
    float3 back = base + blobCol * 0.10 * smoothstep(0.0, 1.0, field);
    float3 col = mix(back, blobCol * (0.8 + 0.3 * smoothstep(1.0, 3.0, field)), edge);
    col += rim * 0.06;
    return finish(col, fc);
}
"""

    private const val HALFTONE = """
half4 main(float2 fc) {
    float cell = iResolution.x / 46.0;
    float2 id = floor(fc / cell);
    float2 cc = (id + 0.5) * cell;
    float2 p = (cc - 0.5 * iResolution) / iResolution.x;
    float t = iTime * (0.15 + 0.5 * iMotion);
    float r = length(p);
    float a = atan(p.y, p.x);
    float z = 0.35 / (r + 0.04) + t;
    float rings = 0.5 + 0.5 * sin(z * 6.0 + a * 2.0);
    float shape = smoothstep(0.06, 0.18, r) * (1.0 - smoothstep(0.42, 0.78, r));
    float size = shape * (0.3 + 0.7 * rings);
    float d = length(fc - cc) / (cell * 0.5);
    float dotMask = 1.0 - smoothstep(size - 0.15, size, d);
    float hl = smoothstep(0.9, 1.0, sin(z * 1.5 - a));
    float3 ink = mix(float3(c0.rgb), float3(1.0), 0.6);
    float3 dotCol = mix(ink, float3(accent.rgb), hl);
    float3 col = float3(bg.rgb);
    col = mix(col, dotCol * (0.35 + 0.65 * rings), dotMask);
    // The core glow is smooth (per pixel), unlike the dots (per cell).
    float2 pp = (fc - 0.5 * iResolution) / iResolution.x;
    float rp = length(pp);
    col += float3(accent.rgb) * (0.0035 / (rp * rp + 0.0035) * 0.9 + exp(-rp * rp * 70.0) * 0.15);
    return finish(col, fc);
}
"""

    private const val RIPPLE = """
uniform float3 iTouch;

float2 ring(float2 fc, float2 c, float age, float strength, inout float bright) {
    float W = iResolution.x;
    float2 d = fc - c;
    float dist = length(d) / W;
    float front = age * 0.9;
    float w = exp(-pow((dist - front) * 10.0, 2.0)) * (1.0 - age) * strength;
    float wave = sin((dist - front) * 60.0) * w;
    bright += wave * 0.14;
    return normalize(d + 0.001) * wave * W * 0.022;
}

half4 main(float2 fc) {
    float t = iTime * (0.5 + 0.8 * iMotion);
    float2 disp = float2(0.0);
    float bright = 0.0;
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float period = 5.0 + fi * 1.7;
        float ph = (t + fi * 2.3) / period;
        float cyc = floor(ph);
        float2 c = float2(hash(float2(cyc, fi)), hash(float2(fi, cyc + 4.0))) * iResolution;
        disp += ring(fc, c, fract(ph), 1.0, bright);
    }
    if (iTouch.z >= 0.0) {
        float age = (iTime - iTouch.z) / 2.5;
        if (age >= 0.0 && age < 1.0) disp += ring(fc, iTouch.xy, age, 1.6, bright);
    }
    float3 col = tex(fc + disp) * (1.0 + bright);
    col = mix(float3(bg.rgb), col, 0.55 + 0.4 * vignette(fc));
    return finish(col, fc);
}
"""


}
