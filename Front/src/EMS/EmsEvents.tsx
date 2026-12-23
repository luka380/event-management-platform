import {useState} from "react";
import {Link, useSearchParams} from "react-router";
import {api, queryParams} from "../api.ts";
import {canManage} from "../AuthContext.ts";
import {Button} from "../Components/Button.tsx";
import {ConfirmDialog} from "../Components/ConfirmDialog.tsx";
import {Input} from "../Components/Fields.tsx";
import {PagedList} from "../Components/PagedList.tsx";
import {Section} from "../Components/Section.tsx";
import {BUTTONS} from "../Components/styles.ts";
import {type EventSummary, fullName, type User} from "../models.ts";
import {useLanguage} from "../i18n/LanguageContext.ts";

export function EmsEvents({user}: { user: User }) {
    const {t, formatDateTime} = useLanguage();
    const [params] = useSearchParams();
    const search = params.get("search") ?? "";
    const [deleting, setDeleting] = useState<EventSummary>();
    const [version, setVersion] = useState(0);

    return (
        <Section title={t.events} right={<Link to="/ems/events/new" className={BUTTONS.primary}>{t.newEvent}</Link>}>
            <EventSearch key={search}/>
            <PagedList<EventSummary> version={version} path={`events${queryParams({search})}`} size={10}
                                     empty={t.noEventsFound}>
                {(events) => (
                    <ul className="divide-y divide-gray-200">
                        {events.map((event) => (
                            <li key={event.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                                <div className="min-w-0">
                                    <Link to={`/events/${event.id}`} className="font-medium wrap-anywhere text-indigo-700 hover:underline">
                                        {event.title}
                                    </Link>
                                    <p className="text-xs text-gray-600">
                                        {formatDateTime(event.startsAt)} · {event.category.name} · {fullName(event.author)}
                                    </p>
                                </div>
                                {canManage(user, event) && (
                                    <div className="flex flex-wrap gap-2">
                                        {event.maxCapacity !== null && (
                                            <Link to={`/ems/events/${event.id}/sign-ups`} className={BUTTONS.soft}
                                                  aria-label={t.signUpsFor(event.title)}>{t.signUps}</Link>
                                        )}
                                        <Link to={`/ems/events/${event.id}/edit`} className={BUTTONS.soft}
                                              aria-label={t.editItem(event.title)}>{t.edit}</Link>
                                        <Button variant="danger" aria-label={t.removeItem(event.title)}
                                                onClick={() => setDeleting(event)}>{t.remove}</Button>
                                    </div>
                                )}
                            </li>
                        ))}
                    </ul>
                )}
            </PagedList>
            {deleting && (
                <ConfirmDialog
                    title={t.deleteEventTitle}
                    text={t.deleteEventText(deleting.title)}
                    confirmLabel={t.deleteEvent}
                    onClose={() => setDeleting(undefined)}
                    onConfirm={async () => {
                        await api(`events/${deleting.id}`, "DELETE");
                        setDeleting(undefined);
                        setVersion(version + 1);
                    }}
                />
            )}
        </Section>
    );
}

function EventSearch() {
    const {t} = useLanguage();
    const [params, setParams] = useSearchParams();
    const [text, setText] = useState(params.get("search") ?? "");
    return (
        <form
            className="mb-6 flex max-w-xl items-end gap-3"
            onSubmit={(event) => {
                event.preventDefault();
                setParams(queryParams({search: text.trim()}));
            }}
        >
            <div className="flex-1">
                <Input label={t.titleOrDescription} type="search" maxLength={200} value={text}
                       onChange={(e) => setText(e.target.value)}/>
            </div>
            <Button type="submit">{t.find}</Button>
        </form>
    );
}
