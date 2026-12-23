import {type ReactNode, useEffect, useRef} from "react";
import {useSearchParams} from "react-router";
import {api} from "../api.ts";
import type {Page} from "../models.ts";
import {useData} from "../useData.ts";
import {ErrorMessage, Loading} from "./Feedback.tsx";
import {Pagination} from "./Pagination.tsx";

/**
 * Loads a list from the server page by page. The page is part of the address, so it survives Back and reload, and a
 * link without it starts at the beginning. A page of the application can therefore have only one such list.
 *
 * @param version changes when the current page has to be loaded again
 */
export function PagedList<T>({path, size, version = 0, empty, children}: {
    path: string;
    size: number;
    version?: number | string;
    empty: string;
    children: (items: T[]) => ReactNode;
}) {
    const [params, setParams] = useSearchParams();
    const list = useRef<HTMLDivElement>(null);
    const moved = useRef(false);

    const page = pageIndex(params.get("page"));
    const url = `${path}${path.includes("?") ? "&" : "?"}page=${page}&size=${size}`;
    const {data, error, loading, reload} = useData(`${url}#${version}`, () => api<Page<T>>(url));
    const lastPage = data ? Math.max(0, Math.ceil(data.total / size) - 1) : page;
    const missing = !loading && !error && page > lastPage;

    function show(index: number, replace = false) {
        setParams((previous) => {
            const next = new URLSearchParams(previous);
            if (index === 0) next.delete("page");
            else next.set("page", String(index + 1));
            return next;
        }, {replace});
    }

    useEffect(() => {
        // The last entry of a page was deleted, or the address is an old one.
        if (missing) show(lastPage, true);
    });

    useEffect(() => {
        // The buttons are below the list, and the new entries start above them.
        if (loading || !moved.current) return;
        moved.current = false;
        list.current?.scrollIntoView({block: "start"});
    }, [loading, page]);

    if (error) return <ErrorMessage error={error} onRetry={reload}/>;
    if (!data || missing) return <Loading/>;
    return (
        <div ref={list} className="scroll-mt-4">
            {data.items.length === 0 ? <p className="text-sm text-gray-600">{empty}</p> : children(data.items)}
            <Pagination page={page} size={size} total={data.total} onChange={(index) => {
                moved.current = true;
                show(index);
            }}/>
        </div>
    );
}

/** Addresses count from 1 and can contain anything. */
function pageIndex(value: string | null): number {
    const page = Number(value);
    return Number.isInteger(page) && page > 0 && page <= 100_000 ? page - 1 : 0;
}
