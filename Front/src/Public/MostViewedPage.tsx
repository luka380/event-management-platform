import {useSearchParams} from "react-router";
import {api} from "../api.ts";
import {EventGrid} from "../Components/EventGrid.tsx";
import {ErrorMessage, Loading} from "../Components/Feedback.tsx";
import {Select} from "../Components/Fields.tsx";
import {Section} from "../Components/Section.tsx";
import {useLanguage} from "../i18n/LanguageContext.ts";
import type {RankedEvent} from "../models.ts";
import {useData} from "../useData.ts";

const PERIODS = [7, 30, 60];
const DEFAULT_PERIOD = 30;

export function MostViewedPage() {
    const {t} = useLanguage();
    const [params, setParams] = useSearchParams();
    const requested = Number(params.get("days"));
    const days = PERIODS.includes(requested) ? requested : DEFAULT_PERIOD;
    const path = `events/top?days=${days}`;
    const {data, error, reload} = useData(path, () => api<RankedEvent[]>(path));
    const views = new Map(data?.map(({event, count}) => [event.id, count]));

    return (
        <Section title={t.mostViewedEvents} right={
            <Select label={t.period} value={days} onChange={(e) => setParams({days: e.target.value})}>
                {PERIODS.map((period) => <option key={period} value={period}>{t.lastDays(period)}</option>)}
            </Select>
        }>
            {error ? <ErrorMessage error={error} onRetry={reload}/> : !data ? <Loading/> : data.length === 0
                ? <p className="text-sm text-gray-600">{t.noViews}</p>
                : <EventGrid events={data.map(({event}) => event)} note={(event) => t.views(views.get(event.id) ?? 0)}/>}
        </Section>
    );
}
