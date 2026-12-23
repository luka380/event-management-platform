import {NavLink, useParams} from "react-router";
import {api, ApiError, fetchAllCategories} from "../api.ts";
import {EventGrid} from "../Components/EventGrid.tsx";
import {ErrorMessage, Loading} from "../Components/Feedback.tsx";
import {PagedList} from "../Components/PagedList.tsx";
import {Section} from "../Components/Section.tsx";
import {tabClass} from "../Components/styles.ts";
import type {Category, EventSummary} from "../models.ts";
import {useData} from "../useData.ts";
import {useLanguage} from "../i18n/LanguageContext.ts";

export function CategoriesPage() {
    const {categoryId} = useParams();
    const {t} = useLanguage();
    const {data: categories, error, reload} = useData("categories", fetchAllCategories);

    return (
        <div className="grid gap-6">
            <Section title={t.categories}>
                {error ? <ErrorMessage error={error} onRetry={reload}/> : !categories ? <Loading/> : (
                    <nav aria-label={t.categories} className="flex flex-wrap gap-2">
                        {categories.map((category) => (
                            <NavLink key={category.id} to={`/categories/${category.id}`} className={tabClass}>
                                {category.name}
                            </NavLink>
                        ))}
                        {categories.length === 0 && <p className="text-sm text-gray-600">{t.noCategories}</p>}
                    </nav>
                )}
            </Section>
            {categoryId && <CategoryEvents key={categoryId} id={Number(categoryId)}/>}
        </div>
    );
}

function CategoryEvents({id}: { id: number }) {
    const {t} = useLanguage();
    const {data: category, error, reload} = useData(`categories/${id}`, () => Number.isInteger(id)
        ? api<Category>(`categories/${id}`) : Promise.reject(new ApiError("NOT_FOUND")));
    if (error) return <ErrorMessage error={error} onRetry={reload}/>;
    if (!category) return <Loading/>;
    return (
        <Section title={category.name}>
            <p className="mb-4 wrap-anywhere text-gray-700">{category.description}</p>
            <PagedList<EventSummary> path={`categories/${id}/events`} size={12} empty={t.noEventsInCategory}>
                {(events) => <EventGrid events={events}/>}
            </PagedList>
        </Section>
    );
}
