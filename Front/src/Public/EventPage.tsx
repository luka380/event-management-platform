import type {ReactNode} from "react";
import {Link, useParams} from "react-router";
import {api, ApiError, recordView} from "../api.ts";
import {canManage, useAuth} from "../AuthContext.ts";
import {ErrorMessage, Loading} from "../Components/Feedback.tsx";
import {ReactionButtons} from "../Components/ReactionButtons.tsx";
import {Section} from "../Components/Section.tsx";
import {BUTTONS} from "../Components/styles.ts";
import {type EventDetails, type EventSummary, fullName} from "../models.ts";
import {useData} from "../useData.ts";
import {Comments} from "./Comments.tsx";
import {SignUpBox} from "./SignUpBox.tsx";
import {useLanguage} from "../i18n/LanguageContext.ts";

export function EventPage() {
    const {eventId} = useParams();
    return <EventView key={eventId} id={Number(eventId)}/>;
}

async function loadEvent(id: number): Promise<EventDetails> {
    if (!Number.isInteger(id)) throw new ApiError("NOT_FOUND");
    // First the view, so that it is part of the number shown.
    await recordView(id);
    return api<EventDetails>(`events/${id}`);
}

function EventView({id}: { id: number }) {
    const {user} = useAuth();
    const {t, formatDateTime} = useLanguage();
    const {data: event, error, reload} = useData(`events/${id} for ${user?.id}`, () => loadEvent(id));
    if (error) return <ErrorMessage error={error} onRetry={reload}/>;
    if (!event) return <Loading/>;
    const manages = canManage(user, event);

    return (
        <div className="grid items-start gap-6 lg:grid-cols-[1fr_18rem]">
            <div className="min-w-0">
                <Section title={event.title} right={manages && (
                    <Link to={`/ems/events/${id}/edit`} className={BUTTONS.soft}>{t.edit}</Link>
                )}>
                    <p className="mb-5 wrap-anywhere whitespace-pre-line">{event.description}</p>
                    <dl className="mb-5 grid gap-x-6 gap-y-3 text-sm sm:grid-cols-2">
                        <Fact name={t.startsAt}>{formatDateTime(event.startsAt)}</Fact>
                        <Fact name={t.location}>{event.location}</Fact>
                        <Fact name={t.category}>
                            <Link to={`/categories/${event.category.id}`} className="text-indigo-700 hover:underline">
                                {event.category.name}
                            </Link>
                        </Fact>
                        <Fact name={t.organizer}>{fullName(event.author)}</Fact>
                        <Fact name={t.published}>{formatDateTime(event.createdAt)}</Fact>
                        <Fact name={t.viewCount}>{event.stats.views}</Fact>
                    </dl>
                    {event.tags.length > 0 && (
                        <ul aria-label={t.tags} className="mb-5 flex flex-wrap gap-2">
                            {event.tags.map((tag) => (
                                <li key={tag}>
                                    <Link to={`/search?tag=${encodeURIComponent(tag)}`}
                                          className="block rounded-full bg-gray-100 px-3 py-1 text-xs wrap-anywhere hover:bg-gray-200">
                                        #{tag}
                                    </Link>
                                </li>
                            ))}
                        </ul>
                    )}
                    <ReactionButtons path={`events/${id}/reaction`} counts={event.stats} mine={event.myReaction}/>
                </Section>
            </div>
            {/* Beside both other parts on wide screens, between them on narrow ones. */}
            <div className="grid gap-6 lg:col-start-2 lg:row-span-2">
                {event.maxCapacity !== null && <SignUpBox event={event} capacity={event.maxCapacity} onSignedUp={reload}/>}
                <SimilarEvents id={id}/>
            </div>
            <div className="min-w-0"><Comments eventId={id} canDelete={manages}/></div>
        </div>
    );
}

function Fact({name, children}: { name: string; children: ReactNode }) {
    return (
        <div className="min-w-0">
            <dt className="text-xs text-gray-600">{name}</dt>
            <dd className="font-medium wrap-anywhere text-gray-900">{children}</dd>
        </div>
    );
}

function SimilarEvents({id}: { id: number }) {
    const {t, formatDateTime} = useLanguage();
    const path = `events/${id}/similar`;
    const {data, error, reload} = useData(path, () => api<EventSummary[]>(path));
    if (data?.length === 0) return null;
    return (
        <Section title={t.similarEvents} part>
            {error ? <ErrorMessage error={error} onRetry={reload}/> : !data ? <Loading/> : (
                <ul className="space-y-3 text-sm">
                    {data.map((event) => (
                        <li key={event.id}>
                            <Link to={`/events/${event.id}`} className="font-medium wrap-anywhere text-indigo-700 hover:underline">
                                {event.title}
                            </Link>
                            <span className="block text-xs text-gray-600">{formatDateTime(event.startsAt)}</span>
                        </li>
                    ))}
                </ul>
            )}
        </Section>
    );
}
