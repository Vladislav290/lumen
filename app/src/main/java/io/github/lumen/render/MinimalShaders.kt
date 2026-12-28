package io.github.lumen.render

import io.github.lumen.data.Style

/**
 * Minimal styles (0.7): few elements, lots of empty space. The ASCII ones draw real 5x7 bitmap
 * glyphs inside the shader, since AGSL has no fonts.
 */
object MinimalShaders {

    fun source(style: Style): String = when (style) {
        Style.ASCII -> EditShaders.DIRECTOR + GLYPHS + ASCII
        Style.CODE -> EditShaders.DIRECTOR + GLYPHS + CODE
        Style.DOTS -> DOTS
        Style.LINES -> LINES
        Style.RING -> RING
        Style.GRID -> GRID
        Style.DITHER -> DITHER
        Style.WAVE -> WAVE
        Style.ASCII_STAR -> GLYPHS + STAR
        else -> VisualShaders.source(style)
    }

    private const val STAR = """
half4 main(float2 fc) {
    float cw = iResolution.x / 66.0;
    float2 cell = float2(cw, cw * 1.55);
    float2 id = floor(fc / cell);
    float2 q = fract(fc / cell);
    float2 c = (id + 0.5) * cell;
    float2 p = (c - float2(0.5, 0.42) * iResolution) / iResolution.x;
    float t = iTime * (0.15 + 0.5 * iMotion);
    // A four-point star turning about its vertical axis: squashed sideways as it turns.
    float ca = cos(t);
    float sx = max(abs(ca), 0.16);
    float2 s = float2(p.x / sx, p.y) / 0.56;
    float a = sqrt(abs(s.x)) + sqrt(abs(s.y));
    float3 base = float3(bg.rgb) * 0.25;
    float3 ink = mix(float3(0.95), pal(0.4), 0.22);
    float b = 0.0;
    if (a < 1.0) {
        float bevel = 1.0 - a;
        // Facets: each quarter of the star leans toward or away from the light
        float facet = ((s.x * s.y > 0.0) == (sin(t) > 0.0)) ? 0.22 : -0.12;
        float face = 0.35 + 0.65 * abs(ca);
        b = clamp(face * (0.45 + 0.75 * bevel) + facet * (1.0 - abs(ca)) + 0.08, 0.08, 1.0);
    } else {
        // Sparkles: a few cells blink with a small star
        float h = hash(id + 3.7);
        if (h > 0.985) {
            float tw = pow(0.5 + 0.5 * sin(iTime * (1.0 + h * 3.0) + h * 40.0), 6.0);
            b = tw * (h > 0.993 ? 0.75 : 0.45);
        }
    }
    float g = floor(b * 9.99);
    float glow = exp(-length(p) * 4.5) * 0.08;
    float3 col = base + ink * glyph(g, q) * (0.35 + 0.65 * b) + float3(accent.rgb) * glow;
    return finish(col, fc);
}
"""

    /** The playing song's cover, drawn in characters in its own colours. Needs the COVER block. */
    const val ART = """
half4 main(float2 fc) {
    float cw = iResolution.x / 62.0;
    float2 cell = float2(cw, cw * 1.55);
    float2 id = floor(fc / cell);
    float2 q = fract(fc / cell);
    float2 c = (id + 0.5) * cell;
    float t = iTime * (0.2 + 0.6 * iMotion);
    float3 src = tex(c);
    float l = dot(src, float3(0.299, 0.587, 0.114));
    // A soft band of light sweeps down now and then
    float sweep = exp(-pow((c.y / iResolution.y - fract(t * 0.07) * 1.4 + 0.2) * 10.0, 2.0)) * 0.3;
    float b = clamp(pow(l, 0.85) * 1.15 + sweep, 0.0, 1.0);
    float g = floor(b * 9.99);
    float3 tint = mix(src, float3(1.0), 0.15) * (0.55 + 0.7 * b);
    float3 col = float3(bg.rgb) * 0.2 + tint * glyph(g, q);
    col *= 0.6 + 0.4 * vignette(fc);
    return finish(col, fc);
}
"""

    /**
     * Ten glyphs from light to dense: space . : - = + * # % @ . Each is 5 columns x 7 rows, packed as
     * rows 0-3 in .x and rows 4-6 in .y, five bits per row, column 0 the highest bit.
     */
    const val GLYPHS = """
float2 glyphBits(float g) {
    if (g < 0.5) return float2(0.0, 0.0);
    if (g < 1.5) return float2(0.0, 4096.0);
    if (g < 2.5) return float2(4096.0, 128.0);
    if (g < 3.5) return float2(458752.0, 0.0);
    if (g < 4.5) return float2(14336.0, 14.0);
    if (g < 5.5) return float2(1020032.0, 132.0);
    if (g < 6.5) return float2(1030816.0, 686.0);
    if (g < 7.5) return float2(359744.0, 351.0);
    if (g < 8.5) return float2(133944.0, 3688.0);
    return float2(712238.0, 14871.0);
}

// 1 where glyph g has ink at q (q = 0..1 inside the cell, one empty column and row as spacing).
float glyph(float g, float2 q) {
    float2 c = floor(q * float2(6.0, 8.0));
    if (c.x > 4.5 || c.y > 6.5) return 0.0;
    float2 b = glyphBits(g);
    float rowv = c.y < 3.5 ? mod(floor(b.x / exp2(c.y * 5.0)), 32.0) : mod(floor(b.y / exp2((c.y - 4.0) * 5.0)), 32.0);
    return mod(floor(rowv / exp2(4.0 - c.x)), 2.0);
}
"""

    private const val ASCII = """
half4 main(float2 fc) {
    float cw = iResolution.x / 40.0;
    float2 cell = float2(cw, cw * 1.55);
    float2 id = floor(fc / cell);
    float2 q = fract(fc / cell);
    float t = iTime * (0.08 + 0.35 * iMotion);
    float2 p = id * cell / iResolution.x + iDrift * 0.8 + iTilt * 0.08;
    // A slow field of soft waves; brightness picks the glyph.
    float b = 0.5 + 0.5 * sin(p.x * 5.0 + t + 2.0 * sin(p.y * 3.0 - t * 0.7));
    b = b * 0.65 + 0.35 * noise(p * 4.0 + float2(t * 0.5, -t * 0.3));
    b = smoothstep(0.18, 0.95, b + 0.22 * iBass - 0.05);
    float g = floor(b * 9.99);
    float ink = glyph(g, q);
    float3 base = float3(bg.rgb) * 0.6;
    float3 tint = turned3(mix(pal(p.y * 1.2 + iHue + 40.0), float3(accent.rgb), b * 0.4), iTint);
    float3 col = base + tint * ink * (0.35 + 0.65 * b);
    return finish(col, fc);
}
"""

    private const val CODE = """
half4 main(float2 fc) {
    float cw = iResolution.x / 30.0;
    float2 cell = float2(cw, cw * 1.55);
    float2 id = floor(fc / cell);
    float2 q = fract(fc / cell);
    float rows = iResolution.y / cell.y;
    float t = iTime * (0.4 + 1.2 * iMotion);
    float speed = 0.35 + 0.65 * hash(float2(id.x, 3.0));
    float span = rows * (0.6 + 0.8 * hash(float2(id.x, 7.0)));
    float head = mod(t * speed * 6.0 + hash(float2(id.x, 11.0)) * 200.0, rows + span);
    // Every other column or so rises instead of falling
    float dist = head - (hash(float2(id.x, 17.0)) > 0.55 ? rows - id.y : id.y);
    float trail = (dist >= 0.0 && dist < span) ? 1.0 - dist / span : 0.0;
    float flip = floor(t * (1.0 + 3.0 * hash(id)) + hash(id + 5.0) * 10.0);
    float g = 1.0 + floor(hash(id + flip * 0.37) * 8.99);
    float ink = glyph(g, q) * trail;
    float lead = (dist >= 0.0 && dist < 1.0) ? 1.0 : 0.0;
    float3 base = float3(bg.rgb) * 0.5;
    float3 tint = turned3(pal(id.x * 0.11 + iHue), iTint) * (0.8 + 0.9 * band(abs(id.x / 15.0 - 1.0)));
    float3 col = base + tint * ink * pow(trail, 1.6) * 0.95 + float3(accent.rgb) * glyph(g, q) * lead * 0.9;
    return finish(col, fc);
}
"""

    private const val DOTS = """
half4 main(float2 fc) {
    float cs = iResolution.x / 18.0;
    float2 id = floor(fc / cs);
    float2 cc = (id + 0.5) * cs;
    float t = iTime * (0.1 + 0.4 * iMotion);
    float2 p = cc / iResolution.x;
    float w = 0.5 + 0.5 * sin(length(p - float2(0.5, 0.8)) * 9.0 - t * 1.4);
    float r = cs * (0.06 + 0.16 * w);
    float d = length(fc - cc);
    float dotm = smoothstep(r + 1.0, r - 1.0, d);
    float3 base = float3(bg.rgb) * 0.7;
    float3 col = base + mix(pal(p.y + 0.3) * 0.5, float3(accent.rgb), w) * dotm * (0.4 + 0.6 * w);
    return finish(col, fc);
}
"""

    private const val LINES = """
half4 main(float2 fc) {
    float2 uv = fc / iResolution;
    float t = iTime * (0.08 + 0.3 * iMotion);
    float3 base = float3(bg.rgb) * 0.7;
    float3 col = base;
    float px = 1.0 / iResolution.y;
    for (int i = 0; i < 9; i++) {
        float fi = float(i);
        float y = 0.2 + fi * 0.075 + 0.012 * sin(uv.x * 3.0 + t + fi * 0.9) + 0.006 * sin(uv.x * 7.0 - t * 1.3 + fi);
        float d = abs(uv.y - y) / px;
        float line = smoothstep(1.6, 0.4, d);
        float glow = exp(-d * 0.25) * 0.08;
        float3 tint = mix(pal(fi * 0.45), float3(1.0), 0.25);
        col += tint * (line * 0.8 + glow);
    }
    return finish(col, fc);
}
"""

    private const val RING = """
half4 main(float2 fc) {
    float2 p = (fc - 0.5 * iResolution) / iResolution.x;
    float t = iTime * (0.1 + 0.4 * iMotion);
    float R = 0.3 + 0.012 * sin(t * 1.3);
    float r = length(p);
    float a = atan(p.y, p.x);
    float d = abs(r - R) * iResolution.x;
    float stroke = smoothstep(2.2, 0.6, d);
    float glow = exp(-d * 0.05) * 0.25;
    float3 tint = pal(a / 1.5708 + t * 0.3);
    float3 base = float3(bg.rgb) * 0.6;
    float3 col = base + tint * (stroke * 0.95 + glow);
    // A small bead running round the ring
    float2 bead = R * float2(cos(t * 0.9), sin(t * 0.9));
    col += float3(accent.rgb) * exp(-length(p - bead) * iResolution.x * 0.12) * 0.9;
    return finish(col, fc);
}
"""

    private const val GRID = """
half4 main(float2 fc) {
    float cs = iResolution.x / 9.0;
    float2 g = abs(fract(fc / cs + 0.5) - 0.5) * cs;
    float line = smoothstep(1.2, 0.2, min(g.x, g.y));
    float t = iTime * (0.08 + 0.3 * iMotion);
    float2 spot = float2(0.5 + 0.32 * sin(t), 0.5 + 0.3 * sin(t * 0.73 + 1.0)) * iResolution;
    float lit = exp(-length(fc - spot) / (iResolution.x * 0.28));
    float node = smoothstep(4.0, 1.0, length(g)) * lit;
    float3 base = float3(bg.rgb) * 0.7;
    float3 col = base + pal(fc.y / iResolution.y + 0.2) * line * (0.06 + 0.5 * lit) + float3(accent.rgb) * node * 0.8;
    return finish(col, fc);
}
"""

    private const val DITHER = """
float bayer2(float2 a) {
    a = floor(a);
    return fract(dot(a, float2(0.5, a.y * 0.75)));
}

float bayer8(float2 a) {
    return (bayer2(0.25 * a) * 0.25 + bayer2(0.5 * a)) * 0.25 + bayer2(a);
}

half4 main(float2 fc) {
    float px = max(2.0, floor(iResolution.x / 270.0));
    float2 cell = floor(fc / px);
    float2 p = cell * px / iResolution.x;
    float t = iTime * (0.05 + 0.25 * iMotion);
    // One smooth light, two tones: the classic one-bit look
    float2 c = float2(0.5 + 0.2 * sin(t), 0.6 + 0.25 * cos(t * 0.8)) * float2(1.0, iResolution.y / iResolution.x);
    float v = exp(-length(p - c) * 2.6) * 0.85 + 0.15 * noise(p * 2.0 + t);
    float k = step(bayer8(cell), v);
    float3 dark = float3(bg.rgb) * 0.55;
    float3 lite = mix(float3(accent.rgb), pal(0.5), 0.25);
    float3 col = mix(dark, lite, k);
    return finish(col, fc);
}
"""

    private const val WAVE = """
half4 main(float2 fc) {
    float2 uv = fc / iResolution;
    float t = iTime * (0.3 + 1.0 * iMotion);
    float x = uv.x * 6.2832;
    float env = sin(uv.x * 3.1416);
    float y = 0.5 + env * (0.05 * sin(x * 2.0 + t) + 0.025 * sin(x * 5.0 - t * 1.6) + 0.012 * sin(x * 11.0 + t * 2.3));
    float d = abs(uv.y - y) * iResolution.y;
    float line = smoothstep(2.0, 0.5, d);
    float glow = exp(-d * 0.06) * 0.35;
    float3 base = float3(bg.rgb) * 0.55;
    float3 tint = mix(pal(uv.x * 1.5 + t * 0.05), float3(accent.rgb), 0.4);
    float3 col = base + tint * (line + glow);
    float mid = abs(uv.y - 0.5) * iResolution.y;
    col += float3(1.0) * smoothstep(0.8, 0.0, mid) * 0.04 * step(fract(uv.x * 40.0), 0.5);
    return finish(col, fc);
}
"""
}
