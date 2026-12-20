import Shared
import WidgetKit

struct PatroEntry: TimelineEntry {
    let date: Date
    let content: WidgetContent
}

struct PatroProvider: TimelineProvider {
    let kind: WidgetKind

    func placeholder(in context: Context) -> PatroEntry {
        PatroEntry(date: .now, content: Self.sample)
    }

    func getSnapshot(in context: Context, completion: @escaping (PatroEntry) -> Void) {
        load(days: 1) { completion($0.first ?? placeholder(in: context)) }
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<PatroEntry>) -> Void) {
        // "Next event" goes stale during the day. The others only change at midnight, which the
        // timeline already covers for several days in case iOS is slow to ask again.
        let showsEvents = kind == .next
        load(days: showsEvents ? 2 : 5) { entries in
            let refresh = showsEvents ? Date(timeIntervalSinceNow: 30 * 60) : entries.last?.date ?? .now
            completion(Timeline(entries: entries, policy: .after(refresh)))
        }
    }

    private func load(days: Int32, completion: @escaping ([PatroEntry]) -> Void) {
        WidgetTimeline().load(kind: kind, days: days) { entries in
            completion(entries.map {
                PatroEntry(date: Date(timeIntervalSince1970: $0.startSeconds), content: $0.content)
            })
        }
    }

    private static let sample = WidgetContent(
        day: "२१",
        month: "कात्तिक",
        isDayOff: false,
        lines: [
            WidgetLine(text: "Sat, 7 Nov 2026", tone: .normal),
            WidgetLine(text: "२१ कात्तिक २०८३", tone: .normal),
        ]
    )
}
