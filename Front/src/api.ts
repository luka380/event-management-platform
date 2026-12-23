import type {Category, Page} from "./models.ts";

/** An answer that is not a success. The code is one of the ErrorCode values of the backend. */
export class ApiError extends Error {
    readonly code: string;
    readonly fields: Record<string, string>;

    constructor(code: string, fields: Record<string, string> = {}) {
        super(code);
        this.name = "ApiError";
        this.code = code;
        this.fields = fields;
    }
}

let onSessionEnd = () => {
};

/** Registers what to do when the server no longer accepts the login. */
export function setOnSessionEnd(handler: () => void) {
    onSessionEnd = handler;
}

export async function api<T = void>(path: string, method = "GET", body?: unknown): Promise<T> {
    let response: Response;
    try {
        response = await fetch(`/api/${path}`, {
            method,
            headers: {"Content-Type": "application/json"},
            body: body === undefined ? undefined : JSON.stringify(body),
        });
    } catch {
        throw new ApiError("NETWORK");
    }
    if (!response.ok) {
        const error = await response.json().catch(() => null) as { code?: string; fields?: Record<string, string> } | null;
        const code = error?.code ?? "UNAVAILABLE";
        if (code === "UNAUTHENTICATED") onSessionEnd();
        throw new ApiError(code, error?.fields);
    }
    return (response.status === 204 ? undefined : await response.json()) as T;
}

export function queryParams(params: Record<string, string | number | null | undefined>): string {
    const search = new URLSearchParams();
    for (const [name, value] of Object.entries(params)) {
        if (value !== undefined && value !== null && value !== "") search.set(name, String(value));
    }
    return search.size > 0 ? `?${search}` : "";
}

/** Categories fill a menu, so all of them are needed at once. */
export async function fetchAllCategories(): Promise<Category[]> {
    const categories: Category[] = [];
    for (let page = 0; ; page++) {
        const result = await api<Page<Category>>(`categories${queryParams({page, size: 100})}`);
        categories.push(...result.items);
        if (result.items.length === 0 || categories.length >= result.total) return categories;
    }
}

const recordedViews = new Map<number, Promise<void>>();

/** Reports a view once per page load. A failure must not keep anybody from reading the event. */
export function recordView(eventId: number): Promise<void> {
    let view = recordedViews.get(eventId);
    if (!view) {
        view = api(`events/${eventId}/view`, "POST").catch(() => undefined);
        recordedViews.set(eventId, view);
    }
    return view;
}
