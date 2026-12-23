import {useState} from "react";
import {useSearchParams} from "react-router";
import {fetchAllCategories, queryParams} from "../api.ts";
import {Button} from "../Components/Button.tsx";
import {EventGrid} from "../Components/EventGrid.tsx";
import {Input, Select} from "../Components/Fields.tsx";
import {ErrorMessage} from "../Components/Feedback.tsx";
import {PagedList} from "../Components/PagedList.tsx";
import {Section} from "../Components/Section.tsx";
import type {EventSummary} from "../models.ts";
import {useData} from "../useData.ts";
import {useLanguage} from "../i18n/LanguageContext.ts";

/** What is searched for is part of the address, so results can be bookmarked and shared. */
export function SearchPage() {
    const [params] = useSearchParams();
    const {t} = useLanguage();
    const search = queryParams({
        search: params.get("search"),
        category: params.get("category"),
        tag: params.get("tag"),
    });
    return (
        <Section title={t.search}>
            <SearchForm key={search}/>
            <PagedList<EventSummary> key={`results${search}`} path={`events${search}`} size={12}
                                     empty={t.nothingFound}>
                {(events) => <EventGrid events={events}/>}
            </PagedList>
        </Section>
    );
}

function SearchForm() {
    const {t} = useLanguage();
    const [params, setParams] = useSearchParams();
    const [text, setText] = useState(params.get("search") ?? "");
    const [category, setCategory] = useState(params.get("category") ?? "");
    const [tag, setTag] = useState(params.get("tag") ?? "");
    const {data: categories, error, reload} = useData("categories", fetchAllCategories);

    return (
        <form
            className="mb-6 grid items-end gap-3 sm:grid-cols-[2fr_1fr_1fr_auto]"
            onSubmit={(event) => {
                event.preventDefault();
                setParams(queryParams({search: text.trim(), category, tag: tag.trim()}));
            }}
        >
            <Input label={t.titleOrDescription} type="search" maxLength={200} value={text} onChange={(e) => setText(e.target.value)}/>
            <Select label={t.category} value={category} onChange={(e) => setCategory(e.target.value)}>
                <option value="">{t.allCategories}</option>
                {categories?.map(({id, name}) => <option key={id} value={id}>{name}</option>)}
            </Select>
            <Input label={t.tag} maxLength={50} value={tag} onChange={(e) => setTag(e.target.value)}/>
            <Button type="submit" variant="primary">{t.find}</Button>
            {error && <div className="sm:col-span-4"><ErrorMessage error={error} onRetry={reload}/></div>}
        </form>
    );
}
