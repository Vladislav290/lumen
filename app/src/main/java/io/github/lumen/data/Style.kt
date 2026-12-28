package io.github.lumen.data

/** Wallpaper styles, in gallery order. Every style is one GPU shader painted in the song's colours. */
enum class Style {
    /** Soft colour fields from the cover melting into each other. */
    LIQUID,

    /** Northern-light curtains swaying over a starry sky. */
    AURORA,

    /** Folded 3D ribbons rolling like fabric. */
    RIBBONS,

    /** A lava lamp: blobs of colour rise, merge and split. */
    LAVA,

    /** A dot-matrix vortex with rings rolling inward to a glowing core. */
    HALFTONE,

    /** The cover under water. Rings spread on their own and wherever you tap. */
    RIPPLE,

    /** A sheet of silk folding in slow light. */
    SILK,

    /** Gas clouds lit from within, with stars behind. */
    NEBULA,

    /** Layers of dunes drifting under a low sun. */
    DUNES,

    /** Thin lines rising and falling like a calm sea. */
    TIDES,

    /** Light on the bottom of a pool. */
    CAUSTICS,

    /** Out-of-focus lights floating by. */
    BOKEH,

    /** Polished stone with veins that slowly move. */
    MARBLE,

    /** A soft four-colour gradient turning around itself. */
    MESH,

    /** A moving topographic map. */
    CONTOUR,

    /** Wisps of coloured smoke rising. */
    SMOKE,

    /** Small lights wandering through mist. */
    FIREFLIES,

    /** One iridescent pearl turning in the light. */
    PEARL,

    /** Fine lines tracing a slow current. */
    FLOW,

    /** A sun resting on the sea. */
    HORIZON,

    /** A spiral galaxy turning. */
    GALAXY,

    /** Rings of petals opening and turning. */
    PETALS,

    /** A grainy gradient with a wandering glow. */
    HAZE,

    /** Watercolour pigment spreading on paper. */
    INK,

    /** A soft field drawn in ASCII characters. */
    ASCII,

    /** Columns of characters falling. */
    CODE,

    /** A grid of dots breathing. */
    DOTS,

    /** A few hairlines swaying. */
    LINES,

    /** One thin ring of light. */
    RING,

    /** A fine grid with a wandering light. */
    GRID,

    /** A one-bit dithered gradient. */
    DITHER,

    /** A single glowing waveform. */
    WAVE,

    /** A four-point star turning in 3D, drawn in ASCII, with sparkles. */
    ASCII_STAR,

    /** The playing cover, drawn in ASCII in its own colours. */
    ASCII_ART,

    // 0.9: grains of light on black
    WARP, PYRAMID, VORTEX, BLACK_HOLE, HELIX, SATURN, STARS, FLARE, TERRAIN, CLOTH,

    // Visualizers: the spectrum as bars and as a circle
    BARS, ORBIT,

    // More characters: the doughnut, a planet, the spectrum, an eye
    ASCII_DONUT, ASCII_GLOBE, ASCII_BARS, ASCII_EYE,

    // 0.11: characters cut to the music. The first one plays all the scenes in turn
    ASCII_EDIT, ASCII_TUNNEL, ASCII_KALEIDO, ASCII_FLOW, ASCII_WEAVE, ASCII_BLOOM, ASCII_GEM,

    /** Rainbow neon folded in mirrors. */
    DISCO;

    /** Styles that are about the music itself. */
    val visualizer: Boolean get() = this == BARS || this == ORBIT || this == ASCII_BARS || this >= ASCII_EDIT

    /** Styles that paint the album cover itself (the others only use its colours). */
    val usesCover: Boolean get() = this == RIPPLE || this == ASCII_ART

    /** Styles that react to taps on the home screen. */
    val touch: Boolean get() = this == RIPPLE

    /** Light styles report a light wallpaper to the system. */
    val light: Boolean get() = this == INK
}
