package io.github.lumen.render

import io.github.lumen.data.Style

/**
 * 0.11: characters cut to the music. Six scenes share one grid; [Director] decides where they move, when the colours
 * turn and which scene is next. ASCII_EDIT plays all of them, the other styles stay in one.
 */
object EditShaders {

    fun source(style: Style): String = if (style == Style.DISCO) DIRECTOR + Disco.SHADER else DIRECTOR + MinimalShaders.GLYPHS + sheet("glyphBitsB", TECH) + sheet("glyphBitsC", SIGNS) + SCENES + MAIN.replace("SCENE", when (style) {
        Style.ASCII_EDIT -> "(gate < iCut.z ? iCut.y : iCut.x)"
        Style.ASCII_TUNNEL -> "0.0"
        Style.ASCII_KALEIDO -> "1.0"
        Style.ASCII_FLOW -> "2.0"
        Style.ASCII_WEAVE -> "3.0"
        Style.ASCII_BLOOM -> "4.0"
        Style.ASCII_GEM -> "5.0"
        else -> error("$style lives elsewhere")
    })

    /** What [Director] decided for this frame. */
    const val DIRECTOR = """
uniform float iFly;
uniform float iSpin;
uniform float iHue;
uniform float iTint;
uniform float2 iDrift;
uniform float2 iWay;
uniform float2 iTilt;
uniform float3 iCut;
uniform float3 iHits[3];

// Turns a colour round the grey axis: other hues, same brightness. Grey stays grey, so Mono stays mono.
float3 turned3(float3 c, float a) {
    float3 k = float3(0.57735);
    float s = sin(a);
    float o = cos(a);
    return max(c * o + cross(k, c) * s + k * dot(k, c) * (1.0 - o), 0.0);
}
"""

    /** Ten glyphs as seven rows of five, from light to dense. */
    private val TECH = listOf(
        "..... ..... ..... ..... ..... ..... .....",
        "..... ..... ..... ..... ..... ..#.. ..#..",
        "..... ..... ..#.. ..... ..... ..#.. ..#..",
        "....# ...#. ...#. ..#.. .#... .#... #....",
        "..#.. .##.. ..#.. ..#.. ..#.. ..#.. .###.",
        "##### ....# ...#. ..#.. ..#.. ..#.. ..#..",
        "####. ....# ....# .###. ....# ....# ####.",
        ".###. #...# #..## #.#.# ##..# #...# .###.",
        ".###. #...# #...# .###. #...# #...# .###.",
        "##### ##### ##### ##### ##### ##### #####",
    )
    private val SIGNS = listOf(
        "..... ..... ..... ..... ..... ..... .....",
        "..... ..... ..... ..#.. ..... ..... .....",
        "..... ..... ..... .###. ..... ..... .....",
        "..... ..#.. .#.#. #...# ..... ..... .....",
        "..... ..... #...# .#.#. ..#.. .#.#. #...#",
        "..... ..#.. ..#.. ##### ..#.. ..#.. .....",
        "..... ..... .###. #...# #...# #...# .###.",
        "..#.. ..#.. ##### .###. .###. ##.## #...#",
        "..... .#.#. ##### ##### .###. ..#.. .....",
        "..#.. .###. ##### ##### ##### .###. ..#..",
    )

    private fun sheet(name: String, glyphs: List<String>): String = buildString {
        append("float2 $name(float g) {\n")
        glyphs.forEachIndexed { i, g ->
            val rows = g.split(' ').map { r -> r.fold(0) { a, c -> a * 2 + (if (c == '#') 1 else 0) } }
            check(rows.size == 7)
            var x = 0; var y = 0
            for (r in 0..3) x += rows[r] shl (5 * r)
            for (r in 4..6) y += rows[r] shl (5 * (r - 4))
            append(if (i < glyphs.lastIndex) "    if (g < $i.5) return float2($x.0, $y.0);\n" else "    return float2($x.0, $y.0);\n")
        }
        append("}\n")
    }

    /** Every scene gives brightness in x and a place in the palette in y, for a point in screen widths from the middle. */
    private const val SCENES = """
// 0: a tunnel that flies in and out and twists both ways; the walls carry the spectrum
float2 tunnel(float2 p) {
    p -= 0.09 * float2(sin(iSpin * 0.7), cos(iSpin * 0.9));
    float r = length(p) + 0.0001;
    float a = atan(p.y, p.x) / 6.28318;
    // Rings by the logarithm of the distance: as fine at the edge as in the middle
    float z = iFly * 1.5 - 1.7 * log(r);
    float arms = 0.5 + 0.5 * sin(6.28318 * (a * 6.0 + z * 0.35) + iSpin * 2.0);
    float rings = 0.5 + 0.5 * sin(z * 6.28318);
    float v = band(abs(a) * 2.0);
    float b = (0.25 + 0.75 * rings) * (0.30 + 0.70 * arms) * (0.55 + 0.55 * v + 0.25 * iBass);
    return float2(b * smoothstep(0.03, 0.22, r), z * 0.7 + abs(a) * 3.0);
}

// 1: six mirrors
float2 kaleido(float2 p) {
    float sect = 1.0471976;
    float r = length(p);
    float a = atan(p.y, p.x) + iSpin * 0.6;
    a = abs(mod(a, sect) - sect * 0.5);
    float2 u = r * float2(cos(a), sin(a)) + iDrift * 0.35;
    float v = sin(u.x * 21.0 + 2.0 * sin(u.y * 13.0 + iFly * 2.0)) * sin(u.y * 24.0 - iFly * 3.0);
    float b = smoothstep(-0.10, 1.0, v + 0.9 * (band(r * 1.3) - 0.10));
    return float2(b, r * 4.0 + v * 0.7);
}

// 2: a current that changes its mind
float2 current(float2 p) {
    float2 u = p * 2.3 + iDrift * 1.6;
    u += 1.5 * (float2(noise(u + 3.0), noise(u + 9.7)) - 0.5);
    float v = noise(u * 1.6);
    float edge = 0.5 + 0.5 * sin(v * 24.0 - iFly * 3.0);
    float b = smoothstep(0.35, 1.0, edge) * (0.35 + 0.75 * v) + 0.55 * iBass * smoothstep(0.50, 0.80, v);
    return float2(b, v * 5.0);
}

float comet(float along, float lane, float salt) {
    float h = hash(float2(lane, salt));
    if (h > 0.72) return 0.0;
    float h2 = hash(float2(lane, salt + 5.0));
    float side = h2 > 0.5 ? 1.0 : -1.0;
    float ph = fract(iTime * (0.10 + 0.35 * iMotion) * (0.4 + h) - side * along * (0.55 + 0.5 * h2) + h * 17.0);
    return pow(1.0 - ph, 3.5);
}

// 3: threads of characters running up, down, left and right; the drift decides which of them lead
float2 weave(float2 p, float2 id) {
    float up = comet(p.y, id.x, 3.0) * (0.25 + 0.90 * abs(iWay.y)) * (0.70 + 0.9 * band(abs(p.x) * 2.0));
    float over = comet(p.x * 1.4, id.y, 11.0) * (0.25 + 0.90 * abs(iWay.x)) * (0.70 + 0.9 * band(abs(p.y)));
    return float2(max(up, over), up > over ? id.x * 0.13 : id.y * 0.09 + 2.0);
}

// 4: a flower whose petals are the spectrum
float2 bloom(float2 p) {
    float sect = 1.2566371;
    float r = length(p);
    float a = atan(p.y, p.x) + iSpin;
    float k = abs(mod(a, sect) / sect * 2.0 - 1.0);
    float R = 0.15 + 0.27 * band(k) + 0.05 * iBass + 0.03 * cos(k * 3.14159);
    float b = 0.0;
    if (r < R) {
        b = 0.25 + 0.75 * pow(r / R, 1.6);
    } else {
        float e = r - R;
        b = exp(-abs(fract(e * 5.0 - iFly * 1.5) - 0.5) * 9.0) * exp(-e * 3.0) * 0.75;
    }
    return float2(b, r * 5.0 + k);
}

float solid(float3 q) {
    float k = 0.5 + 0.5 * sin(iFly * 1.3);
    float3 a = abs(q);
    float3 d = a - 0.46;
    float box = length(max(d, 0.0)) + min(max(d.x, max(d.y, d.z)), 0.0);
    float oct = (a.x + a.y + a.z - 0.95) * 0.57735;
    return mix(box, oct, k) - 0.03 - 0.10 * iBass;
}

float3 tumble(float3 q) {
    q.xz = rot(q.xz, iSpin * 1.6 + iTilt.x * 0.5);
    q.yz = rot(q.yz, iSpin * 1.1 + iDrift.y + iTilt.y * 0.5);
    return q;
}

// 5: a solid that turns every way and melts from a cube into a crystal
float2 gem(float2 p, float2 id) {
    float2 s = p * 2.6;
    float r = length(p);
    float back = 0.30 * step(0.965, hash(id + floor(iTime * 1.5 + hash(id) * 9.0))) + 0.6 * exp(-abs(r - 0.42 - 0.10 * band(abs(p.x) * 2.0)) * 42.0);
    if (length(s) > 1.15) return float2(back, 2.0 + r * 3.0);
    float z = -1.3;
    float d = 1.0;
    for (int i = 0; i < 22; i++) {
        d = solid(tumble(float3(s, z)));
        if (d < 0.006 || z > 1.3) break;
        z += d * 0.9;
    }
    if (d > 0.03) return float2(back, 2.0 + r * 3.0);
    float3 h = float3(s, z);
    float2 e = float2(0.015, 0.0);
    float3 n = normalize(float3(solid(tumble(h + e.xyy)) - solid(tumble(h - e.xyy)), solid(tumble(h + e.yxy)) - solid(tumble(h - e.yxy)), solid(tumble(h + e.yyx)) - solid(tumble(h - e.yyx))));
    float lit = 0.18 + 0.82 * max(dot(n, normalize(float3(-0.5, -0.6, -0.65))), 0.0);
    return float2(lit, n.x * 1.3 + n.y * 0.9 + 2.0);
}

float ink(float kind, float g, float2 q) {
    float2 c = floor(q * float2(6.0, 8.0));
    if (c.x < 0.0 || c.y < 0.0 || c.x > 4.5 || c.y > 6.5) return 0.0;
    float2 b = kind < 0.5 ? glyphBits(g) : (kind < 1.5 ? glyphBitsB(g) : glyphBitsC(g));
    float rowv = c.y < 3.5 ? mod(floor(b.x / exp2(c.y * 5.0)), 32.0) : mod(floor(b.y / exp2((c.y - 4.0) * 5.0)), 32.0);
    return mod(floor(rowv / exp2(4.0 - c.x)), 2.0);
}
"""

    private const val MAIN = """
half4 main(float2 fc) {
    float2 mid = 0.5 * iResolution;
    // The camera leans in on a beat
    float2 at = mid + (fc - mid) * (1.0 - 0.045 * iBeat - 0.020 * iBass);
    float w = iResolution.x / 52.0;
    float2 cs = float2(w, w * 1.55);
    float2 id = floor(at / cs);
    float2 q = fract(at / cs);
    float2 p = ((id + 0.5) * cs - mid) / iResolution.x;

    // Waves run out from every beat, push the picture aside and light it up
    float wave = 0.0;
    float2 push = float2(0.0);
    for (int i = 0; i < 3; i++) {
        float age = iHits[i].z;
        if (age < 1.0) {
            float2 d = p - iHits[i].xy;
            float l = length(d);
            float x = (l - age * 1.1) * 8.0;
            float ring = exp(-x * x) * (1.0 - age) * (1.0 - age);
            wave += ring;
            push += d / (l + 0.001) * ring;
        }
    }
    float2 s = p - push * 0.06 + iTilt * 0.10;

    // One scene falls apart into the next, character by character, from the middle outwards
    float gate = 0.55 * hash(id + 2.3) + 0.40 * min(length(p) / 1.2, 1.0);
    float which = SCENE;
    float2 v;
    if (which < 0.5) v = tunnel(s);
    else if (which < 1.5) v = kaleido(s);
    else if (which < 2.5) v = current(s);
    else if (which < 3.5) v = weave(s, id);
    else if (which < 4.5) v = bloom(s);
    else v = gem(s, id);

    float b = v.x + 0.50 * wave * (0.35 + v.x);
    b += (hash(id + floor(iTime * 7.0)) - 0.5) * 0.14 * iLevel * step(0.08, b);
    b = clamp(b, 0.0, 1.0);
    float g = floor(b * 9.99);
    float kind = mod(which, 3.0);

    float3 tint = turned3(pal(v.y + iHue + wave * 1.2 + 40.0), iTint);
    float top = max(tint.r, max(tint.g, tint.b));
    // Dark covers still give readable characters
    tint *= min(max(0.72 / max(top, 0.05), 1.0), 2.4);
    tint = mix(tint, float3(1.0), 0.20 * b * b * b);

    // On a beat the colours of a character come slightly apart
    float2 off = float2(0.17 * iBeat, 0.0);
    float c0k = ink(kind, g, q);
    float3 mask = float3(c0k);
    if (iBeat > 0.05) mask = float3(ink(kind, g, q + off), c0k, ink(kind, g, q - off));

    float3 col = float3(bg.rgb) * 0.10;
    col += tint * mask * (0.30 + 0.70 * b);
    col += tint * b * b * 0.10;
    float2 uv = fc / iResolution - 0.5;
    col *= smoothstep(1.05, 0.25, length(uv * float2(1.0, 0.9)));
    return finish(col, fc);
}
"""
}