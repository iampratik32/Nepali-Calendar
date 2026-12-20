package app.patro.navigation

object NavScreenName {
    const val MONTH_SCREEN = "month"
    const val SETTINGS_SCREEN = "settings"

    const val ARG_DATE = "date"
    const val ARG_EVENT = "event"
    const val EDITOR_SCREEN = "editor/{$ARG_DATE}?$ARG_EVENT={$ARG_EVENT}"

    /** New event on [epochDay], or edit [eventId] when it's given. */
    fun editor(epochDay: Int, eventId: String? = null) =
        if (eventId == null) "editor/$epochDay" else "editor/$epochDay?$ARG_EVENT=$eventId"
}
