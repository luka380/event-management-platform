import {Link} from "react-router";
import {api} from "../api.ts";
import {EventGrid} from "../Components/EventGrid.tsx";
import {ErrorMessage, Loading} from "../Components/Feedback.tsx";
import {PagedList} from "../Components/PagedList.tsx";
import {Section} from "../Components/Section.tsx";
import type {EventSummary, RankedEvent} from "../models.ts";
import {useData} from "../useData.ts";
import {useLanguage} from "../i18n/LanguageContext.ts";

export function HomePage() {
    const {t} = useLanguage();
    return (
        <div className="grid items-start gap-6 lg:grid-cols-[1fr_18rem]">
            <Section title={t.newestEvents}>
                <PagedList<EventSummary> path="events" size={12} empty={t.noEvents}>
                    {(events) => <EventGrid events={events}/>}
                </PagedList>
            </Section>
            <MostReacted/>
        </div>
    );
}

function MostReacted() {
    const {t} = useLanguage();
    const {data, error, reload} = useData("events/most-reacted", () => api<RankedEvent[]>("events/most-reacted"));
    return (
        <Section title={t.mostReacted} part>
            {error ? <ErrorMessage error={error} onRetry={reload}/> : !data ? <Loading/> : (
                <ol className="space-y-3 text-sm">
                    {data.map(({event, count}) => (
                        <li key={event.id}>
                            <Link to={`/events/${event.id}`} className="font-medium wrap-anywhere text-indigo-700 hover:underline">
                                {event.title}
                            </Link>
                            <span className="block text-xs text-gray-600">{t.reactions(count)}</span>
                        </li>
                    ))}
                    {data.length === 0 && <li className="text-gray-600">{t.noReactions}</li>}
                </ol>
            )}
        </Section>
    );
}
