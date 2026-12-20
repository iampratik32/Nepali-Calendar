import SwiftUI
import Shared
import WidgetKit

@main
struct PatroWidgetBundle: WidgetBundle {

    init() {
        startKoin()
    }

    var body: some Widget {
        DayWidget()
        DateWidget()
        DateWideWidget()
        DateNextWidget()
    }
}

/// Only the BS day with the month under it. iOS has no 1×1 home screen size, so this is Small there
/// and the circular Lock Screen slot is the closest match to Android's 1×1.
struct DayWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "day", provider: PatroProvider(kind: .day)) { entry in
            DayWidgetView(content: entry.content).patroWidget()
        }
        .configurationDisplayName("Day")
        .description("Today's Nepali date.")
        .supportedFamilies([.systemSmall, .accessoryCircular])
    }
}

struct DateWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "date", provider: PatroProvider(kind: .small)) { entry in
            LinesWidgetView(content: entry.content).patroWidget()
        }
        .configurationDisplayName("Date")
        .description("Today in both calendars.")
        .supportedFamilies([.systemSmall])
    }
}

struct DateWideWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "date-wide", provider: PatroProvider(kind: .wide)) { entry in
            LinesWidgetView(content: entry.content).patroWidget()
        }
        .configurationDisplayName("Date (horizontal)")
        .description("Today in both calendars, on one line each.")
        .supportedFamilies([.systemMedium])
    }
}

struct DateNextWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "date-next", provider: PatroProvider(kind: .next)) { entry in
            LinesWidgetView(content: entry.content).patroWidget()
        }
        .configurationDisplayName("Date + next")
        .description("Today, the next holiday and your next event.")
        .supportedFamilies([.systemMedium])
    }
}
