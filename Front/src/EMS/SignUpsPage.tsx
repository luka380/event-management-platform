import {Link, useParams} from "react-router";
import {api, ApiError} from "../api.ts";
import {ErrorMessage, Loading} from "../Components/Feedback.tsx";
import {PagedList} from "../Components/PagedList.tsx";
import {Section} from "../Components/Section.tsx";
import type {EventDetails, SignUp} from "../models.ts";
import {formatDateTime} from "../texts.ts";
import {useData} from "../useData.ts";

export function SignUpsPage() {
    const {eventId} = useParams();
    const id = Number(eventId);
    const {data: event, error, reload} = useData(`events/${id}`, () => Number.isInteger(id)
        ? api<EventDetails>(`events/${id}`) : Promise.reject(new ApiError("NOT_FOUND")));
    if (error) return <ErrorMessage error={error} onRetry={reload}/>;
    if (!event) return <Loading/>;
    return (
        <Section title="Prijavljeni">
            <p className="mb-4 text-sm">
                <Link to={`/events/${id}`} className="font-medium wrap-anywhere text-indigo-700 hover:underline">{event.title}</Link>
                {" · "}{event.signUps}{event.maxCapacity !== null && ` od ${event.maxCapacity}`}
            </p>
            <PagedList<SignUp> path={`events/${id}/rsvps`} size={50} empty="Još se niko nije prijavio.">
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
