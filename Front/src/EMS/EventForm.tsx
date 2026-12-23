import {useState} from "react";
import {Link, useNavigate, useParams} from "react-router";
import {api, ApiError, fetchAllCategories} from "../api.ts";
import {canManage, useAuth} from "../AuthContext.ts";
import {ErrorMessage, Loading} from "../Components/Feedback.tsx";
import {Input, Select, Textarea} from "../Components/Fields.tsx";
import {Form} from "../Components/Form.tsx";
import {Section} from "../Components/Section.tsx";
import type {Category, EventSummary} from "../models.ts";
import {useData} from "../useData.ts";
import {useLanguage} from "../i18n/LanguageContext.ts";

export function NewEventPage() {
    const {t} = useLanguage();
    const {data: categories, error, reload} = useData("categories", fetchAllCategories);
    if (error) return <ErrorMessage error={error} onRetry={reload}/>;
    if (!categories) return <Loading/>;
    return <Section title={t.newEvent}><EventForm categories={categories}/></Section>;
}

export function EditEventPage() {
    const {eventId} = useParams();
    const {user} = useAuth();
    const {t} = useLanguage();
    const id = Number(eventId);
    const {data, error, reload} = useData(`edit/${id}`, async () => {
        if (!Number.isInteger(id)) throw new ApiError("NOT_FOUND");
        const [event, categories] = await Promise.all([api<EventSummary>(`events/${id}`), fetchAllCategories()]);
        return {event, categories};
    });
    if (error) return <ErrorMessage error={error} onRetry={reload}/>;
    if (!data) return <Loading/>;
    if (!canManage(user, data.event)) return <ErrorMessage error={new ApiError("FORBIDDEN")}/>;
    return <Section title={t.editEvent}><EventForm key={id} event={data.event} categories={data.categories}/></Section>;
}

function EventForm({event, categories}: { event?: EventSummary; categories: Category[] }) {
    const {t} = useLanguage();
    const navigate = useNavigate();
    const [fields, setFields] = useState({
        title: event?.title ?? "",
        description: event?.description ?? "",
        startsAt: event?.startsAt.slice(0, 16) ?? "",
        location: event?.location ?? "",
        categoryId: event ? String(event.category.id) : "",
        maxCapacity: event?.maxCapacity?.toString() ?? "",
        tags: event?.tags.join(", ") ?? "",
    });

    function bind(name: keyof typeof fields) {
        return {
            value: fields[name],
            onChange: (change: { target: { value: string } }) => setFields({...fields, [name]: change.target.value}),
        };
    }

    async function save() {
        const saved = await api<EventSummary>(event ? `events/${event.id}` : "events", event ? "PUT" : "POST", {
            title: fields.title,
            description: fields.description,
            // The input has no seconds. An unchanged start is sent back exactly as it was.
            startsAt: event?.startsAt.startsWith(fields.startsAt) ? event.startsAt : fields.startsAt,
            location: fields.location,
            categoryId: Number(fields.categoryId),
            maxCapacity: fields.maxCapacity === "" ? null : Number(fields.maxCapacity),
            tags: fields.tags.split(",").map((tag) => tag.trim()).filter(Boolean),
        });
        await navigate(`/events/${saved.id}`);
    }

    if (categories.length === 0) {
        return (
            <p>{t.categoryNeeded}{" "}
                <Link to="/ems/categories" className="text-indigo-700 underline">{t.addFirstCategory}</Link></p>
        );
    }
    return (
        <Form submitLabel={t.save} onSubmit={save}>
            <Input label={t.title} required maxLength={200} {...bind("title")}/>
            <Textarea label={t.description} required maxLength={5000} rows={6} {...bind("description")}/>
            <div className="grid gap-3 sm:grid-cols-2">
                <Input label={t.startsAt} type="datetime-local" max="9999-12-31T23:59" required {...bind("startsAt")}/>
                <Input label={t.location} required maxLength={200} {...bind("location")}/>
                <Select label={t.category} required {...bind("categoryId")}>
                    <option value="">{t.choose}</option>
                    {categories.map(({id, name}) => <option key={id} value={id}>{name}</option>)}
                </Select>
                <Input label={t.capacity} type="number" min={1} max={1000000} step={1}
                       hint={t.capacityHint} {...bind("maxCapacity")}/>
            </div>
            <Input label={t.tags} hint={t.tagsHint} {...bind("tags")}/>
        </Form>
    );
}
