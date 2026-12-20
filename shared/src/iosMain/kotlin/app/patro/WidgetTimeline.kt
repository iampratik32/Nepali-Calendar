package app.patro

import app.patro.data.utils.err
import app.patro.data.utils.nowMs
import app.patro.data.utils.plusDays
import app.patro.data.utils.startMs
import app.patro.data.utils.today
import app.patro.data.utils.zone
import app.patro.features.widget.domain.entities.WidgetContent
import app.patro.features.widget.domain.entities.WidgetKind
import app.patro.features.widget.domain.useCase.WidgetUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** [content] applies from [startSeconds] (Unix time) until the next entry. */
data class WidgetEntry(val startSeconds: Double, val content: WidgetContent)

/** Builds WidgetKit timelines. Used by the widget extension, which is its own process. */
class WidgetTimeline {
    private val useCase = WidgetUseCase()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** One entry now and one at each of the following local midnights, [days] in total. */
    fun load(kind: WidgetKind, days: Int, onResult: (List<WidgetEntry>) -> Unit) {
        scope.launch {
            try {
                useCase.prepare()
            } catch (e: Exception) {
                err("Widget data refresh failed: ${e.message}")
            }
            val zone = zone()
            val today = today()
            onResult(List(days) { i ->
                val date = today.plusDays(i)
                val start = if (i == 0) nowMs() else date.startMs(zone)
                WidgetEntry(start / 1000.0, useCase.content(kind, date))
            })
        }
    }
}
