package app.patro.features.widget.domain.entities

enum class WidgetKind {
    /** 1×1: only the BS day, with the month under it. */
    DAY,

    /** 2×2: AD date, BS day + month + year, holiday or weekday. */
    SMALL,

    /** 4×1: AD date line and BS date line. */
    WIDE,

    /** 4×2: both dates plus the next holiday and next event. */
    NEXT,
}

enum class WidgetTone { NORMAL, RED, DIM }

data class WidgetLine(val text: String, val tone: WidgetTone)

/**
 * What a widget shows on one date. [day] and [month] fill the DAY widget; the others draw [lines],
 * the first two large and the rest small.
 */
data class WidgetContent(
    val day: String,
    val month: String,
    val isDayOff: Boolean,
    val lines: List<WidgetLine>,
)
