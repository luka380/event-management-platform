import {render} from "@testing-library/react";
import type {ReactNode} from "react";
import {MemoryRouter, useLocation} from "react-router";
import {vi} from "vitest";
import {type Auth, AuthContext} from "../AuthContext.ts";
import {LanguageProvider} from "../i18n/LanguageProvider.tsx";
import type {EventDetails, Page, User} from "../models.ts";

export interface Call {
    method: string;
    path: string;
    body: unknown;
}

type Answer = { status: number; body?: unknown };

/** Replaces the server. Keys look like "GET events/1"; a request without an answer fails the test with a 404. */
export function mockServer(answers: Record<string, Answer | ((call: Call) => Answer)>): Call[] {
    const calls: Call[] = [];
    vi.stubGlobal("fetch", vi.fn(async (url: string, init: RequestInit) => {
        const call: Call = {
            method: init.method ?? "GET",
            path: url.replace(/^\/api\//, ""),
            body: init.body ? JSON.parse(String(init.body)) : undefined,
        };
        calls.push(call);
        const found = answers[`${call.method} ${call.path}`] ?? error(404, "NOT_FOUND");
        const {status, body} = typeof found === "function" ? found(call) : found;
        return new Response(body === undefined ? null : JSON.stringify(body), {status});
    }));
    return calls;
}

export const ok = (body: unknown): Answer => ({status: 200, body});
export const done: Answer = {status: 204};
export const error = (status: number, code: string, fields = {}): Answer => ({status, body: {status, code, fields}});
export const page = <T, >(items: T[], total = items.length): Page<T> => ({items, total, page: 0, size: 20});

export const admin: User = {
    id: 1, email: "admin@example.com", firstName: "Ana", lastName: "Admin", userType: "ADMIN", userStatus: "ACTIVE",
};
export const creator: User = {...admin, id: 2, email: "marko@example.com", firstName: "Marko", userType: "EVENT_CREATOR"};

export const event: EventDetails = {
    id: 5, title: "Koncert", description: "Opis", createdAt: "2026-01-01T10:00:00Z", startsAt: "2099-05-01T18:30:00",
    location: "Sala", maxCapacity: 10, author: {id: 2, firstName: "Marko", lastName: "Admin"},
    category: {id: 3, name: "Muzika", description: "Opis"}, tags: ["web"],
    stats: {views: 4, likes: 2, dislikes: 1}, signUps: 3, started: false, myReaction: "NO_ACTION",
};

export function renderPage(content: ReactNode, {user = null, path = "/", auth = {}}: {
    user?: User | null;
    path?: string;
    auth?: Partial<Auth>;
} = {}) {
    const value: Auth = {user, login: vi.fn(), logout: vi.fn(), refresh: vi.fn(), ...auth};
    return render(
        <MemoryRouter initialEntries={[path]}>
            <LanguageProvider>
                <AuthContext value={value}>{content}<Location/></AuthContext>
            </LanguageProvider>
        </MemoryRouter>,
    );
}

function Location() {
    const {pathname, search} = useLocation();
    return <output data-testid="location">{pathname + search}</output>;
}
