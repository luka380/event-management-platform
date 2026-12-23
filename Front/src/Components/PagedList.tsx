import {type ReactNode, useState} from "react";
import {api} from "../api.ts";
import type {Page} from "../models.ts";
import {useData} from "../useData.ts";
import {ErrorMessage, Loading} from "./Feedback.tsx";
import {Pagination} from "./Pagination.tsx";

/**
 * Loads a list from the server page by page. Give it a key that changes with the path, so that a new list starts
 * on its first page, and raise the version to load the current page again.
 */
export function PagedList<T>({path, size, version = 0, empty, children}: {
    path: string;
    size: number;
    version?: number;
    empty: string;
    children: (items: T[], reload: () => void) => ReactNode;
}) {
    const [page, setPage] = useState(0);
    const url = `${path}${path.includes("?") ? "&" : "?"}page=${page}&size=${size}`;
    const {data, error, reload} = useData(`${url}#${version}`, () => api<Page<T>>(url));

    if (error) return <ErrorMessage error={error} onRetry={reload}/>;
    if (!data) return <Loading/>;
    return (
        <>
            {data.items.length === 0 ? <p className="text-sm text-gray-600">{empty}</p> : children(data.items, reload)}
            <Pagination page={page} size={size} total={data.total} onChange={setPage}/>
        </>
    );
}
