import {useState} from "react";
import {api} from "../api.ts";
import {EventGrid} from "../Components/EventGrid.tsx";
import {ErrorMessage, Loading} from "../Components/Feedback.tsx";
import {Select} from "../Components/Fields.tsx";
import {Section} from "../Components/Section.tsx";
import type {RankedEvent} from "../models.ts";
import {useData} from "../useData.ts";

export function MostViewedPage() {
    const [days, setDays] = useState("30");
    const path = `events/top?days=${days}`;
    const {data, error, reload} = useData(path, () => api<RankedEvent[]>(path));
    const views = new Map(data?.map(({event, count}) => [event.id, count]));

    return (
        <Section title="Najposećeniji događaji" right={
            <Select label="Period" value={days} onChange={(e) => setDays(e.target.value)}>
                <option value="7">Poslednjih 7 dana</option>
                <option value="30">Poslednjih 30 dana</option>
                <option value="60">Poslednjih 60 dana</option>
            </Select>
        }>
            {error ? <ErrorMessage error={error} onRetry={reload}/> : !data ? <Loading/> : data.length === 0
                ? <p className="text-sm text-gray-600">U ovom periodu nema pregleda.</p>
                : <EventGrid events={data.map(({event}) => event)} note={(event) => `Pregleda: ${views.get(event.id)}`}/>}
        </Section>
    );
}
