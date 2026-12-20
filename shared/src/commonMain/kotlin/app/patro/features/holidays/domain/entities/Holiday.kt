package app.patro.features.holidays.domain.entities

import app.patro.features.calendar.domain.entities.BsDate
import kotlinx.datetime.LocalDate

data class Holiday(
    val bs: BsDate,
    val ad: LocalDate,
    val np: String,
    val en: String,
    /** `public` (day off) or `festival` (big festival, not a day off). */
    val kind: String,
    /** `national`, `women`, `valley` or `community`. */
    val scope: String,
    val major: Boolean,
    /** True when it came from a Google holiday calendar on the phone rather than Patro's data files. */
    val fromGoogle: Boolean = false,
) {
    val isDayOff: Boolean get() = kind == KIND_PUBLIC

    /** Main label: the Nepali name when we have one. */
    val title: String get() = np.ifBlank { en }

    /** Second label: the English name, if the title is Nepali. */
    val subtitle: String get() = if (np.isNotBlank()) en else ""

    /** Default display rule: nationwide, or a big festival worth showing anyway. */
    val isShown: Boolean get() = scope == SCOPE_NATIONAL || major

    companion object {
        const val KIND_PUBLIC = "public"
        const val KIND_FESTIVAL = "festival"
        const val SCOPE_NATIONAL = "national"
        val KINDS = setOf(KIND_PUBLIC, KIND_FESTIVAL)
        val SCOPES = setOf(SCOPE_NATIONAL, "women", "valley", "community")
    }
}
