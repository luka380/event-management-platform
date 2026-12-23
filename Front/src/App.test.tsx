import {render, screen, waitFor} from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import {MemoryRouter} from "react-router";
import {expect, it} from "vitest";
import App from "./App.tsx";
import {AuthProvider} from "./AuthProvider.tsx";
import {LanguageProvider} from "./i18n/LanguageProvider.tsx";
import {admin, done, error, event, mockServer, ok, page} from "./test/helpers.tsx";

const HOME = {
    "GET events?page=0&size=12": ok(page([event])),
    "GET events/most-reacted": ok([{event, count: 3}]),
};
const visitor = ok({id: null, userType: "ANONYMOUS"});

function start(path = "/") {
    render(<MemoryRouter initialEntries={[path]}><LanguageProvider><AuthProvider><App/></AuthProvider></LanguageProvider></MemoryRouter>);
}

it("logs in, shows the management area, and logs out", async () => {
    const calls = mockServer({
        ...HOME, "GET auth": visitor, "POST auth/login": ok(admin), "POST auth/logout": done,
    });
    start();
    const user = userEvent.setup();
    await user.click(await screen.findByRole("button", {name: "Prijava"}));
    expect(screen.queryByRole("link", {name: "Upravljanje"})).not.toBeInTheDocument();
    await user.type(screen.getByLabelText("Email"), admin.email);
    await user.type(screen.getByLabelText("Lozinka"), "a password for tests");
    await user.click(screen.getByRole("button", {name: "Prijavi se"}));

    expect(await screen.findByText("Ana Admin")).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(screen.getByRole("link", {name: "Upravljanje"})).toBeInTheDocument();
    expect(calls).toContainEqual({
        method: "POST", path: "auth/login", body: {email: admin.email, password: "a password for tests"},
    });

    await user.click(screen.getByRole("button", {name: "Odjava"}));
    expect(await screen.findByRole("button", {name: "Prijava"})).toBeInTheDocument();
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
});

it("shows the own reaction right after logging in on an event page", async () => {
    let loggedIn = false;
    mockServer({
        "GET auth": visitor,
        "POST auth/login": () => {
            loggedIn = true;
            return ok(admin);
        },
        "POST events/5/view": done,
        "GET events/5": () => ok({...event, myReaction: loggedIn ? "LIKE" : "NO_ACTION"}),
        "GET events/5/similar": ok([]),
        "GET events/5/comments?page=0&size=10": () => ok(page([{
            id: 9, authorName: "Mina", authorType: "GUEST", text: "Zdravo", createdAt: event.createdAt, likes: 7,
            dislikes: 0, myReaction: loggedIn ? "LIKE" : "NO_ACTION",
        }])),
    });
    start("/events/5");
    const user = userEvent.setup();
    expect(await screen.findByRole("button", {name: "Sviđa mi se (2)"})).toHaveAttribute("aria-pressed", "false");
    await user.click(screen.getByRole("button", {name: "Prijava"}));
    await user.type(screen.getByLabelText("Email"), admin.email);
    await user.type(screen.getByLabelText("Lozinka"), "a password for tests");
    await user.click(screen.getByRole("button", {name: "Prijavi se"}));

    await waitFor(() => expect(screen.getByRole("button", {name: "Sviđa mi se (2)"}))
        .toHaveAttribute("aria-pressed", "true"));
    await waitFor(() => expect(screen.getByRole("button", {name: "Sviđa mi se (7)"}))
        .toHaveAttribute("aria-pressed", "true"));
});

it("explains why a login was refused and keeps the dialog open", async () => {
    mockServer({...HOME, "GET auth": visitor, "POST auth/login": error(401, "BAD_CREDENTIALS")});
    start();
    const user = userEvent.setup();
    await user.click(await screen.findByRole("button", {name: "Prijava"}));
    await user.type(screen.getByLabelText("Email"), "a@example.com");
    await user.type(screen.getByLabelText("Lozinka"), "wrong");
    await user.click(screen.getByRole("button", {name: "Prijavi se"}));
    expect(await screen.findByRole("alert")).toHaveTextContent("Pogrešan email ili lozinka.");
});

it("continues as a visitor when the server no longer accepts the login", async () => {
    let first = true;
    mockServer({
        ...HOME,
        "GET auth": () => {
            const answer = first ? error(401, "UNAUTHENTICATED") : visitor;
            first = false;
            return answer;
        },
    });
    start();
    expect(await screen.findAllByRole("link", {name: "Koncert"})).toHaveLength(2);
    expect(screen.getByRole("button", {name: "Prijava"})).toBeInTheDocument();
});

it("asks for a login when the session ends in the management area", async () => {
    mockServer({"GET auth": ok(admin), "GET users?page=0&size=20": error(401, "UNAUTHENTICATED")});
    start("/ems/users");
    expect(await screen.findByText("Prijavite se da biste upravljali događajima.")).toBeInTheDocument();
});

it("offers to try again when the server cannot be reached", async () => {
    mockServer({"GET auth": error(503, "UNAVAILABLE")});
    start();
    expect(await screen.findByRole("alert")).toHaveTextContent("Usluga trenutno nije dostupna");
    mockServer({...HOME, "GET auth": visitor});
    await userEvent.click(screen.getByRole("button", {name: "Pokušaj ponovo"}));
    expect(await screen.findByRole("heading", {name: "Najnoviji događaji"})).toBeInTheDocument();
});
