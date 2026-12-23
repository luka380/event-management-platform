import {Link} from "react-router";
import {api} from "../api.ts";
import {EventGrid} from "../Components/EventGrid.tsx";
import {ErrorMessage, Loading} from "../Components/Feedback.tsx";
import {PagedList} from "../Components/PagedList.tsx";
import {Section} from "../Components/Section.tsx";
import type {EventSummary, RankedEvent} from "../models.ts";
import {useData} from "../useData.ts";

export function HomePage() {
    return (
        <div className="grid items-start gap-6 lg:grid-cols-[1fr_18rem]">
            <Section title="Najnoviji događaji">
                <PagedList<EventSummary> path="events" size={12} empty="Još nema događaja.">
                    {(events) => <EventGrid events={events}/>}
                </PagedList>
            </Section>
            <MostReacted/>
        </div>
    );
}

function MostReacted() {
    const {data, error, reload} = useData("events/most-reacted", () => api<RankedEvent[]>("events/most-reacted"));
    return (
        <Section title="Najviše reakcija" part>
            {error ? <ErrorMessage error={error} onRetry={reload}/> : !data ? <Loading/> : (
                <ol className="space-y-3 text-sm">
                    {data.map(({event, count}) => (
                        <li key={event.id}>
                            <Link to={`/events/${event.id}`} className="font-medium wrap-anywhere text-indigo-700 hover:underline">
                                {event.title}
                            </Link>
                            <span className="block text-xs text-gray-600">Reakcija: {count}</span>
                        </li>
                    ))}
                    {data.length === 0 && <li className="text-gray-600">Još nema reakcija.</li>}
                </ol>
            )}
        </Section>
    );
}
