import {useState} from "react";
import {Link, useNavigate, useParams} from "react-router";
import {api, ApiError, fetchAllCategories} from "../api.ts";
import {ErrorMessage, Loading} from "../Components/Feedback.tsx";
import {Input, Select, Textarea} from "../Components/Fields.tsx";
import {Form} from "../Components/Form.tsx";
import {Section} from "../Components/Section.tsx";
import type {Category, EventSummary} from "../models.ts";
import {useData} from "../useData.ts";

export function NewEventPage() {
    const {data: categories, error, reload} = useData("categories", fetchAllCategories);
    if (error) return <ErrorMessage error={error} onRetry={reload}/>;
    if (!categories) return <Loading/>;
    return <Section title="Novi događaj"><EventForm categories={categories}/></Section>;
}

export function EditEventPage() {
    const {eventId} = useParams();
    const id = Number(eventId);
    const {data, error, reload} = useData(`edit/${id}`, async () => {
        if (!Number.isInteger(id)) throw new ApiError("NOT_FOUND");
        const [event, categories] = await Promise.all([api<EventSummary>(`events/${id}`), fetchAllCategories()]);
        return {event, categories};
    });
    if (error) return <ErrorMessage error={error} onRetry={reload}/>;
    if (!data) return <Loading/>;
    return <Section title="Izmena događaja"><EventForm key={id} event={data.event} categories={data.categories}/></Section>;
}

function EventForm({event, categories}: { event?: EventSummary; categories: Category[] }) {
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
            <p>Događaj mora da ima kategoriju. <Link to="/ems/categories" className="text-indigo-700 underline">Dodajte
                prvu kategoriju.</Link></p>
        );
    }
    return (
        <Form submitLabel="Sačuvaj" onSubmit={save}>
            <Input label="Naslov" required maxLength={200} {...bind("title")}/>
            <Textarea label="Opis" required maxLength={5000} rows={6} {...bind("description")}/>
            <div className="grid gap-3 sm:grid-cols-2">
                <Input label="Početak" type="datetime-local" required {...bind("startsAt")}/>
                <Input label="Lokacija" required maxLength={200} {...bind("location")}/>
                <Select label="Kategorija" required {...bind("categoryId")}>
                    <option value="">Izaberite</option>
                    {categories.map(({id, name}) => <option key={id} value={id}>{name}</option>)}
                </Select>
                <Input label="Kapacitet" type="number" min={1} max={1000000} step={1}
                       hint="Ostavite prazno ako prijava nije potrebna." {...bind("maxCapacity")}/>
            </div>
            <Input label="Tagovi" hint="Odvojeni zarezima, najviše 10." {...bind("tags")}/>
        </Form>
    );
}
