import {Link, useParams} from "react-router";
import {api, ApiError} from "../api.ts";
import {canManage, useAuth} from "../AuthContext.ts";
import {ErrorMessage, Loading} from "../Components/Feedback.tsx";
import {PagedList} from "../Components/PagedList.tsx";
import {Section} from "../Components/Section.tsx";
import type {EventDetails, SignUp} from "../models.ts";
import {useData} from "../useData.ts";
import {useLanguage} from "../i18n/LanguageContext.ts";

export function SignUpsPage() {
    const {eventId} = useParams();
    const {user} = useAuth();
    const {t, formatDateTime} = useLanguage();
    const id = Number(eventId);
    const {data: event, error, reload} = useData(`events/${id}`, () => Number.isInteger(id)
        ? api<EventDetails>(`events/${id}`) : Promise.reject(new ApiError("NOT_FOUND")));
    if (error) return <ErrorMessage error={error} onRetry={reload}/>;
    if (!event) return <Loading/>;
    if (!canManage(user, event)) return <ErrorMessage error={new ApiError("FORBIDDEN")}/>;
    return (
        <Section title={t.signUps}>
            <p className="mb-4 text-sm">
                <Link to={`/events/${id}`} className="font-medium wrap-anywhere text-indigo-700 hover:underline">{event.title}</Link>
                {" · "}{event.maxCapacity === null ? event.signUps : t.countOf(event.signUps, event.maxCapacity)}
            </p>
            <PagedList<SignUp> path={`events/${id}/rsvps`} size={50} empty={t.noSignUps}>
                {(signUps) => (
                    <ul className="divide-y divide-gray-200 text-sm">
                        {signUps.map(({email, createdAt}) => (
                            <li key={email} className="flex flex-wrap justify-between gap-x-4 py-2">
                                <span className="wrap-anywhere">{email}</span>
                                <span className="text-gray-600">{formatDateTime(createdAt)}</span>
                            </li>
                        ))}
                    </ul>
                )}
            </PagedList>
        </Section>
    );
}
