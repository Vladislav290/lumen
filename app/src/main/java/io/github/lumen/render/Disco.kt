package io.github.lumen.render

import kotlin.math.abs

/** Disco mode: instead of the song's colours every style gets four rainbow colours that run round the circle. */
object Disco {
    /** Overwrites [out] (see [ColorTransition]: 4 colours, background, accent). [hue] is [Director.hue], 0..4 round. */
    fun paint(out: IntArray, hue: Float, time: Float) {
        val h = hue / 4f + time * 0.03f
        for (i in 0..3) out[i] = hsv(h + i * 0.25f, 0.86f, 1f)
        out[4] = hsv(h + 0.6f, 0.75f, 0.06f)
        out[5] = hsv(h + 0.45f, 0.65f, 1f)
    }

    /** Hue in turns, any number; no Android, so it can be tested. */
    fun hsv(h: Float, s: Float, v: Float): Int {
        fun part(shift: Float): Int {
            var t = (h + shift) % 1f
            if (t < 0f) t += 1f
            val k = (abs(t * 6f - 3f) - 1f).coerceIn(0f, 1f)
            return (v * (1f + (k - 1f) * s) * 255f + 0.5f).toInt().coerceIn(0, 255)
        }
        return (0xFF shl 24) or (part(0f) shl 16) or (part(2f / 3f) shl 8) or part(1f / 3f)
    }

    /** The Disco style: neon folded in mirrors, at the full resolution of the screen. A rainbow whatever the cover. */
    const val SHADER = """
float3 rainbow(float t) { return 0.5 + 0.5 * cos(6.28318 * (float3(t) + float3(0.0, 0.33, 0.67))); }

half4 main(float2 fc) {
    float2 p = (fc - 0.5 * iResolution) / iResolution.x;
    p = p * (1.0 - 0.07 * iBeat - 0.03 * iBass) + iTilt * 0.08;
    float wave = 0.0;
    float2 push = float2(0.0);
    for (int i = 0; i < 3; i++) {
        float age = iHits[i].z;
        if (age < 1.0) {
            float2 d = p - iHits[i].xy;
            float l = length(d);
            float x = (l - age * 1.1) * 9.0;
            float ring = exp(-x * x) * (1.0 - age) * (1.0 - age);
            wave += ring;
            push += d / (l + 0.001) * ring;
        }
    }
    p -= push * 0.05;
    float r = length(p);
    float a = atan(p.y, p.x) + iSpin * 0.5;
    float sect = 1.0471976;
    float k = abs(mod(a, sect) - sect * 0.5);
    float2 q = 2.3 * r * float2(cos(k), sin(k));

    // Every scene is another way to fold; between scenes one melts into the other
    float m = smoothstep(0.0, 1.0, iCut.z);
    float ang = mix(0.40 + iCut.x * 0.31, 0.40 + iCut.y * 0.31, m) + 0.35 * sin(iDrift.x * 0.8);
    float off = mix(0.40 + 0.06 * mod(iCut.x * 2.0, 3.0), 0.40 + 0.06 * mod(iCut.y * 2.0, 3.0), m) + 0.05 * sin(iFly) + 0.05 * iBass;

    float3 col = float3(0.0);
    float size = 2.3;
    float base = r * 0.65 - iFly * 0.45 + iHue * 0.25 + wave * 0.25;
    for (int i = 0; i < 6; i++) {
        float fi = float(i);
        q = rot(abs(q) - off, ang);
        q *= 1.30;
        size *= 1.30;
        float d = min(abs(q.x), abs(length(q) - 0.42)) / size;
        float lit = pow(0.0030 / (d + 0.0021), 1.45);
        col += rainbow(base + fi * 0.13) * lit * (0.40 + 1.10 * band(fi / 5.0));
    }
    // Coloured beams from the middle, as from a mirror ball
    float ray = pow(0.5 + 0.5 * sin(a * 8.0 + iSpin * 3.0), 10.0) + pow(0.5 + 0.5 * sin(a * 5.0 - iSpin * 4.0), 14.0);
    col += rainbow(base + a / 6.28318 + 0.3) * ray * exp(-r * 1.8) * (0.10 + 0.35 * iBass);
    col += rainbow(base + 0.5) * wave * 0.22;
    col = 1.0 - exp(-col * 1.35);
    // Neon keeps its colour: only the very core turns white
    float lum = dot(col, float3(0.299, 0.587, 0.114));
    col = max(mix(float3(lum), col, 1.25), 0.0);
    float2 uv = fc / iResolution - 0.5;
    col *= smoothstep(1.05, 0.25, length(uv * float2(1.0, 0.9)));
    return finish(col, fc);
}
"""
}
