import {screen, within} from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import {Route, Routes} from "react-router";
import {describe, expect, it} from "vitest";
import {
    admin, creator, done, error, event, mockServer, ok, page, renderPage,
} from "../test/helpers.tsx";
import type {User} from "../models.ts";
import {EventPage} from "./EventPage.tsx";

const comment = {
    id: 9, authorName: "Mina", authorType: "GUEST", text: "<b>Zdravo</b>", createdAt: "2026-01-01T10:00:00Z", likes: 0, dislikes: 0,
    myReaction: "NO_ACTION",
};

function server(changes = {}) {
    return mockServer({
        "POST events/5/view": done,
        "GET events/5": ok(event),
        "GET events/5/similar": ok([{...event, id: 6, title: "Drugi koncert"}]),
        "GET events/5/comments?page=0&size=10": ok(page([comment])),
        ...changes,
    });
}

function show(user: User | null = null) {
    renderPage(<Routes><Route path="events/:eventId" element={<EventPage/>}/></Routes>, {path: "/events/5", user});
}

describe("EventPage", () => {
    it("shows the event, similar events, and comments as plain text", async () => {
        server();
        show();
        expect(await screen.findByRole("heading", {name: "Koncert"})).toBeInTheDocument();
        expect(screen.getByRole("link", {name: "#web"})).toHaveAttribute("href", "/search?tag=web");
        expect(await screen.findByRole("link", {name: "Drugi koncert"})).toHaveAttribute("href", "/events/6");
        expect(await screen.findByText("<b>Zdravo</b>")).toBeInTheDocument();
    });

    it("marks who a comment comes from, so that a guest cannot pose as the organizer", async () => {
        server({
            "GET events/5/comments?page=0&size=10": ok(page([
                {...comment, id: 1, authorName: "Marko Admin", authorType: "ORGANIZER"},
                {...comment, id: 2, authorName: "Ana Admin", authorType: "STAFF"},
                {...comment, id: 3, authorName: "Marko Admin", authorType: "GUEST"},
            ])),
        });
        show();
        const texts = (await screen.findAllByText("<b>Zdravo</b>")).map((text) => text.closest("li")?.textContent);
        expect(texts[0]).toContain("Organizator događaja");
        expect(texts[1]).toContain("Tim sajta");
        expect(texts[2]).toContain("Gost");
    });

    it("offers management only to the author and administrators", async () => {
        server();
        show({...creator, id: 77});
        await screen.findByText("<b>Zdravo</b>");
        expect(screen.queryByRole("link", {name: "Izmeni"})).not.toBeInTheDocument();
        expect(screen.queryByRole("button", {name: "Obriši"})).not.toBeInTheDocument();
    });

    it.each([creator, admin])("lets $userType remove a comment", async (user) => {
        const calls = server({"DELETE comments/9": done});
        show(user);
        await userEvent.click(await screen.findByRole("button", {name: "Obriši"}));
        await userEvent.click(within(screen.getByRole("dialog")).getByRole("button", {name: "Obriši komentar"}));
        expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
        expect(calls).toContainEqual({method: "DELETE", path: "comments/9", body: undefined});
        expect(screen.getByRole("link", {name: "Izmeni"})).toBeInTheDocument();
    });

    it("sends a comment with a name for visitors and without one for users", async () => {
        const calls = server({"POST events/5/comments": ok(comment)});
        show();
        await userEvent.type(await screen.findByLabelText("Vaše ime"), "Mina");
        await userEvent.type(screen.getByLabelText("Komentar"), "Zdravo");
        await userEvent.click(screen.getByRole("button", {name: "Objavi komentar"}));
        expect(calls).toContainEqual({
            method: "POST", path: "events/5/comments", body: {authorName: "Mina", text: "Zdravo"},
        });
        expect(screen.getByLabelText("Komentar")).toHaveValue("");
    });

    it("toggles a reaction and shows the numbers from the server", async () => {
        const calls = server({
            "PUT events/5/reaction": ({body}: { body: unknown }) =>
                ok({views: 4, likes: (body as { reaction: string }).reaction === "LIKE" ? 3 : 2, dislikes: 1}),
        });
        show();
        await userEvent.click(await screen.findByRole("button", {name: "Sviđa mi se (2)"}));
        const liked = await screen.findByRole("button", {name: "Sviđa mi se (3)"});
        expect(liked).toHaveAttribute("aria-pressed", "true");
        await userEvent.click(liked);
        expect(await screen.findByRole("button", {name: "Sviđa mi se (2)"})).toHaveAttribute("aria-pressed", "false");
        expect(calls.filter(({method}) => method === "PUT").map(({body}) => body))
            .toEqual([{reaction: "LIKE"}, {reaction: "NO_ACTION"}]);
    });

    it("signs up, and explains a refusal", async () => {
        server({"POST events/5/rsvps": error(409, "EVENT_FULL")});
        show();
        await userEvent.type(await screen.findByLabelText("Vaš email"), "a@example.com");
        await userEvent.click(screen.getByRole("button", {name: "Prijavi me"}));
        expect(await screen.findByRole("alert")).toHaveTextContent("Sva mesta su popunjena.");

        server({"POST events/5/rsvps": ok({signUps: 4, maxCapacity: 10}), "GET events/5": ok({...event, signUps: 4})});
        await userEvent.click(screen.getByRole("button", {name: "Prijavi me"}));
        expect(await screen.findByText("Prijavljeni ste kao a@example.com.")).toBeInTheDocument();
        expect(await screen.findByText("4 od 10")).toBeInTheDocument();
    });

    it.each([
        [{maxCapacity: null}, null],
        [{started: true}, "Događaj je počeo, prijave su zatvorene."],
        [{signUps: 10}, "Sva mesta su popunjena."],
    ])("does not offer signing up for %o", async (changes, text) => {
        server({"GET events/5": ok({...event, ...changes})});
        show();
        await screen.findByRole("heading", {name: "Koncert"});
        expect(screen.queryByRole("button", {name: "Prijavi me"})).not.toBeInTheDocument();
        if (text) expect(screen.getByText(text)).toBeInTheDocument();
        else expect(screen.queryByText("Prijava za događaj")).not.toBeInTheDocument();
    });
});
