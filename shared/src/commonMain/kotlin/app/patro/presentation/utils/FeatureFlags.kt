package app.patro.presentation.utils

/** Compile-time switches shared by both apps. */
object FeatureFlags {
    /**
     * Nothing-style dot-matrix digits for the day sheet's big day number. Off: plain system font.
     * The glyphs and both renderers (`presentation/dotmatrix`, Android and iOS `DotText`) are kept,
     * so turning this back on is the only change needed.
     */
    const val DOT_MATRIX_DIGITS: Boolean = false
}
