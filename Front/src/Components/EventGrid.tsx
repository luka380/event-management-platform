import {Link} from "react-router";
import type {EventSummary} from "../models.ts";
import {useLanguage} from "../i18n/LanguageContext.ts";

export function EventGrid({events, note}: { events: EventSummary[]; note?: (event: EventSummary) => string }) {
    const {formatDateTime} = useLanguage();
    return (
        <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {events.map((event) => (
                <li key={event.id} className="relative flex flex-col rounded-xl border border-gray-200 p-4 transition hover:border-indigo-300 hover:shadow-sm">
                    <div className="mb-2 flex flex-wrap items-center justify-between gap-2 text-xs">
                        <span className="rounded-full bg-indigo-50 px-2 py-0.5 font-medium text-indigo-800">{event.category.name}</span>
                        {note && <span className="text-gray-600">{note(event)}</span>}
                    </div>
                    <h3 className="font-semibold wrap-anywhere text-gray-900">
                        {/* The link covers the whole card. */}
                        <Link to={`/events/${event.id}`} className="after:absolute after:inset-0">{event.title}</Link>
                    </h3>
                    <p className="mt-1 line-clamp-3 text-sm wrap-anywhere text-gray-700">{event.description}</p>
                    <p className="mt-auto pt-3 text-xs wrap-anywhere text-gray-600">
                        {formatDateTime(event.startsAt)} · {event.location}
                    </p>
                </li>
            ))}
        </ul>
    );
}
