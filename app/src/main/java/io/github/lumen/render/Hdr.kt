package io.github.lumen.render

import android.graphics.Bitmap
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES30.*
import android.opengl.GLUtils
import android.util.Log
import android.view.Display
import android.view.Surface
import io.github.lumen.data.ColorMath
import io.github.lumen.data.Style
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Paints the same shaders on a 10-bit BT.2020 surface with the PQ curve, the signal of HDR10. The panel then goes into
 * its HDR mode and highlights shine beyond the brightness of ordinary white. Dolby Vision itself is a licensed video
 * format; no wallpaper can send it.
 */
class HdrPainter private constructor(private val dpy: EGLDisplay, private val ctx: EGLContext, private val out: EGLSurface) {
    private var program = 0
    private var style: Style? = null
    private val places = HashMap<String, Int>()
    private var art: Bitmap? = null
    private var picture = 0
    private val size = floatArrayOf(4f, 4f)
    private val corners = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)); position(0) }

    private fun at(n: String) = places.getOrPut(n) { glGetUniformLocation(program, n) }
    private fun color(n: String, c: Int) = glUniform4f(at(n), (c shr 16 and 255) / 255f, (c shr 8 and 255) / 255f, (c and 255) / 255f, 1f)

    private fun part(kind: Int, src: String): Int {
        val id = glCreateShader(kind)
        glShaderSource(id, src); glCompileShader(id)
        val ok = IntArray(1); glGetShaderiv(id, GL_COMPILE_STATUS, ok, 0)
        if (ok[0] != 0) return id
        Log.e("Lumen", "HDR shader: ${glGetShaderInfoLog(id)}")
        return 0
    }

    private fun build(s: Style): Boolean {
        val v = part(GL_VERTEX_SHADER, "#version 300 es\nlayout(location=0) in vec2 a; void main(){ gl_Position=vec4(a,0.,1.); }")
        val f = part(GL_FRAGMENT_SHADER, glsl(Shaders.source(s)))
        if (v == 0 || f == 0) return false
        if (program != 0) glDeleteProgram(program)
        program = glCreateProgram()
        glAttachShader(program, v); glAttachShader(program, f); glLinkProgram(program)
        glDeleteShader(v); glDeleteShader(f)
        places.clear()
        val ok = IntArray(1); glGetProgramiv(program, GL_LINK_STATUS, ok, 0)
        style = s
        return ok[0] != 0
    }

    /** False when anything went wrong; the caller then paints the ordinary way. [peak] is how many times brighter than white. */
    fun draw(s: Style, f: Frame, peak: Float): Boolean {
        if (!EGL14.eglMakeCurrent(dpy, out, out, ctx)) return false
        glViewport(0, 0, f.width.toInt(), f.height.toInt())
        if (s != style && !build(s)) return false
        glUseProgram(program)
        glUniform2f(at("iResolution"), f.width, f.height)
        for ((n, v) in listOf("iTime" to f.time, "iMotion" to f.motion, "iAmoled" to if (f.amoled) 1f else 0f, "iBeat" to f.beat, "iBass" to f.bass, "iLevel" to f.level, "iFly" to f.fly, "iSpin" to f.spin, "iHue" to f.hue, "iTint" to f.tint, "hdrPeak" to peak)) glUniform1f(at(n), v)
        glUniform1fv(at("iBand"), f.bands.size, f.bands, 0)
        glUniform2f(at("iDrift"), f.drift[0], f.drift[1]); glUniform2f(at("iWay"), f.way[0], f.way[1]); glUniform2f(at("iTilt"), f.tiltX, f.tiltY)
        glUniform3f(at("iCut"), f.cut[0], f.cut[1], f.cut[2]); glUniform3fv(at("iHits"), Director.HITS, f.hits, 0)
        glUniform3f(at("lumenLean"), f.tiltX * Tilt.ROOM * f.width, f.tiltY * Tilt.ROOM * f.width, if (f.leans) 1f + 2 * Tilt.ROOM else 1f)
        for (i in 0..3) color("c$i", f.colors[i])
        color("bg", if (f.amoled) 0 else f.bg); color("accent", f.accent)
        glUniform3f(at("iTouch"), f.touchX, f.touchY, f.touchTime)
        if (s.usesCover) cover(f)
        glEnableVertexAttribArray(0)
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, corners)
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4)
        return EGL14.eglSwapBuffers(dpy, out)
    }

    /** A plain black frame, for the switched-off wallpaper. */
    fun black(): Boolean {
        if (!EGL14.eglMakeCurrent(dpy, out, out, ctx)) return false
        glClearColor(0f, 0f, 0f, 1f); glClear(GL_COLOR_BUFFER_BIT)
        return EGL14.eglSwapBuffers(dpy, out)
    }

    private fun cover(f: Frame) {
        val now = f.track?.art?.takeIf { !it.isRecycled }
        glActiveTexture(GL_TEXTURE0)
        if (picture == 0 || now !== art) {
            if (picture == 0) { val t = IntArray(1); glGenTextures(1, t, 0); picture = t[0] }
            art = now
            // No cover: a soft blend of the palette stands in for it
            val b = if (now == null) Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply { for (y in 0..3) for (x in 0..3) setPixel(x, y, ColorMath.lerp(f.colors[x], f.colors[y], 0.5f)) }
            else if (now.config == Bitmap.Config.HARDWARE) now.copy(Bitmap.Config.ARGB_8888, false) else now
            glBindTexture(GL_TEXTURE_2D, picture)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GL_TEXTURE_2D, 0, b, 0)
            size[0] = b.width.toFloat(); size[1] = b.height.toFloat()
        }
        glBindTexture(GL_TEXTURE_2D, picture)
        glUniform1i(at("cover"), 0); glUniform2f(at("iCover"), size[0], size[1]); glUniform1f(at("iSat"), f.saturation)
    }

    fun release() {
        EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        EGL14.eglDestroySurface(dpy, out); EGL14.eglDestroyContext(dpy, ctx)
    }

    companion object {
        private const val COLORSPACE = 0x309D
        private const val BT2020_PQ = 0x3340
        private const val ES3 = 0x40

        fun screen(d: Display?): Boolean = d != null && d.isHdr

        /** Null when the phone or this surface cannot do it. */
        fun open(s: Surface): HdrPainter? = runCatching {
            val d = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY); val v = IntArray(2)
            check(EGL14.eglInitialize(d, v, 0, v, 1)) { "no EGL" }
            check("EGL_EXT_gl_colorspace_bt2020_pq" in EGL14.eglQueryString(d, EGL14.EGL_EXTENSIONS).orEmpty()) { "no PQ surfaces" }
            val cfg = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
            val want = intArrayOf(EGL14.EGL_RED_SIZE, 10, EGL14.EGL_GREEN_SIZE, 10, EGL14.EGL_BLUE_SIZE, 10, EGL14.EGL_ALPHA_SIZE, 2, EGL14.EGL_RENDERABLE_TYPE, ES3, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT, EGL14.EGL_NONE)
            check(EGL14.eglChooseConfig(d, want, 0, cfg, 0, 1, n, 0) && n[0] > 0) { "no 10-bit config" }
            val c = EGL14.eglCreateContext(d, cfg[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
            check(c != EGL14.EGL_NO_CONTEXT) { "no context" }
            val w = runCatching { EGL14.eglCreateWindowSurface(d, cfg[0], s, intArrayOf(COLORSPACE, BT2020_PQ, EGL14.EGL_NONE), 0) }.getOrNull()
            if (w == null || w == EGL14.EGL_NO_SURFACE) { EGL14.eglDestroyContext(d, c); error("surface refused: ${EGL14.eglGetError()}") }
            HdrPainter(d, c, w)
        }.onFailure { Log.w("Lumen", "HDR is not available: ${it.message}") }.getOrNull()

        /** The AGSL of a style as GLSL, with a new main that lifts the highlights and writes PQ. */
        fun glsl(agsl: String): String = HEAD + agsl.replace("layout(color) uniform", "uniform").replace("uniform shader cover;", "uniform sampler2D cover;")
            .replace("cover.eval(px)", "texture(cover, px / iCover)").replace("half4 main(float2 fc)", "half4 lumen(float2 fc)") + TAIL

        private const val HEAD = "#version 300 es\nprecision highp float;\nprecision highp int;\nprecision highp sampler2D;\n#define float2 vec2\n#define float3 vec3\n#define float4 vec4\n" +
            "#define half float\n#define half2 vec2\n#define half3 vec3\n#define half4 vec4\nout vec4 lumenOut;\nuniform float hdrPeak;\nuniform vec3 lumenLean;\n"

        private const val TAIL = """
vec3 pq(vec3 nits) {
    vec3 y = pow(clamp(nits / 10000.0, 0.0, 1.0), vec3(0.1593017578125));
    return pow((0.8359375 + 18.8515625 * y) / (1.0 + 18.6875 * y), vec3(78.84375));
}

void main() {
    vec2 mid = 0.5 * iResolution;
    vec3 s = lumen(mid + (vec2(gl_FragCoord.x, iResolution.y - gl_FragCoord.y) - mid - lumenLean.xy) / lumenLean.z).rgb;
    vec3 l = mix(s / 12.92, pow((s + 0.055) / 1.055, vec3(2.4)), step(vec3(0.04045), s));
    float m = max(l.r, max(l.g, l.b));
    // Dark and middle tones stay as they are; only what already glows goes above white
    float k = smoothstep(0.18, 0.95, m);
    vec3 rec = mat3(0.6274, 0.0691, 0.0164, 0.3293, 0.9195, 0.0880, 0.0433, 0.0114, 0.8956) * l;
    float g = dot(rec, vec3(0.2627, 0.6780, 0.0593));
    rec = max(mix(vec3(g), rec, 1.0 + 0.22 * k), 0.0);
    lumenOut = vec4(pq(rec * 203.0 * mix(1.0, hdrPeak, k)), 1.0);
}
"""
    }
}
