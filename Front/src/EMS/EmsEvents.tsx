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
import type {EventSummary, User} from "../models.ts";
import {formatDateTime, fullName} from "../texts.ts";

export function EmsEvents({user}: { user: User }) {
    const [params, setParams] = useSearchParams();
    const search = params.get("search") ?? "";
    const [text, setText] = useState(search);
    const [deleting, setDeleting] = useState<EventSummary>();
    const [version, setVersion] = useState(0);

    return (
        <Section title="Događaji" right={<Link to="/ems/events/new" className={BUTTONS.primary}>Novi događaj</Link>}>
            <form
                className="mb-6 flex max-w-xl items-end gap-3"
                onSubmit={(event) => {
                    event.preventDefault();
                    setParams(queryParams({search: text.trim()}));
                }}
            >
                <div className="flex-1">
                    <Input label="Naslov ili opis" type="search" maxLength={200} value={text}
                           onChange={(e) => setText(e.target.value)}/>
                </div>
                <Button type="submit">Traži</Button>
            </form>
            <PagedList<EventSummary> key={search} version={version} path={`events${queryParams({search})}`} size={10}
                                     empty="Nema događaja.">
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
                                                  aria-label={`Prijavljeni: ${event.title}`}>Prijavljeni</Link>
                                        )}
                                        <Link to={`/ems/events/${event.id}/edit`} className={BUTTONS.soft}
                                              aria-label={`Izmeni: ${event.title}`}>Izmeni</Link>
                                        <Button variant="danger" aria-label={`Obriši: ${event.title}`}
                                                onClick={() => setDeleting(event)}>Obriši</Button>
                                    </div>
                                )}
                            </li>
                        ))}
                    </ul>
                )}
            </PagedList>
            {deleting && (
                <ConfirmDialog
                    title="Brisanje događaja"
                    text={`„${deleting.title}“ će biti trajno obrisan, zajedno sa komentarima i prijavama.`}
                    confirmLabel="Obriši događaj"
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
