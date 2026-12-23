import {fireEvent, screen, within} from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import {Route, Routes} from "react-router";
import {describe, expect, it, vi} from "vitest";
import type {User} from "../models.ts";
import {
    admin, type Call, creator, error, event, mockServer, ok, page, renderPage,
} from "../test/helpers.tsx";
import {EmsArea} from "./EmsArea.tsx";

const CATEGORIES = {"GET categories?page=0&size=100": ok(page([event.category]))};

function show(path: string, user: User, refresh = vi.fn()) {
    renderPage(<Routes><Route path="ems/*" element={<EmsArea/>}/></Routes>, {path, user, auth: {refresh}});
}

const changes = (calls: Call[]) => calls.filter(({method}) => method !== "GET");

describe("events", () => {
    it("offers creators only what they may do with their own events", async () => {
        mockServer({
            "GET events?page=0&size=10": ok(page([event, {...event, id: 6, title: "Tuđi", author: admin}])),
        });
        show("/ems/users", creator);
        expect(await screen.findByRole("button", {name: "Obriši: Koncert"})).toBeInTheDocument();
        expect(screen.getByRole("link", {name: "Tuđi"})).toBeInTheDocument();
        expect(screen.queryByRole("button", {name: "Obriši: Tuđi"})).not.toBeInTheDocument();
        expect(screen.queryByRole("link", {name: "Korisnici"})).not.toBeInTheDocument();
    });

    it("creates an event", async () => {
        const calls = mockServer({...CATEGORIES, "POST events": ok(event)});
        show("/ems/events/new", creator);
        await userEvent.type(await screen.findByLabelText("Naslov"), "Koncert");
        await userEvent.type(screen.getByLabelText("Opis"), "Opis");
        fireEvent.change(screen.getByLabelText("Početak"), {target: {value: "2099-05-01T18:30"}});
        await userEvent.type(screen.getByLabelText("Lokacija"), "Sala");
        await userEvent.selectOptions(screen.getByLabelText("Kategorija"), "Muzika");
        await userEvent.type(screen.getByLabelText("Tagovi"), "web, , java ");
        await userEvent.click(screen.getByRole("button", {name: "Sačuvaj"}));
        expect(changes(calls)).toEqual([{
            method: "POST", path: "events", body: {
                title: "Koncert", description: "Opis", startsAt: "2099-05-01T18:30", location: "Sala", categoryId: 3,
                maxCapacity: null, tags: ["web", "java"],
            },
        }]);
        expect(screen.getByTestId("location")).toHaveTextContent("/events/5");
    });

    it("changes an event without touching what was left alone", async () => {
        const calls = mockServer({...CATEGORIES, "GET events/5": ok(event), "PUT events/5": error(409, "CAPACITY_TOO_LOW")});
        show("/ems/events/5/edit", creator);
        const capacity = await screen.findByLabelText("Kapacitet");
        await userEvent.clear(capacity);
        await userEvent.type(capacity, "0");
        await userEvent.click(screen.getByRole("button", {name: "Sačuvaj"}));
        expect(capacity).toHaveProperty("validationMessage", "Najmanji dozvoljen broj je 1.");
        expect(changes(calls)).toEqual([]);
        await userEvent.clear(capacity);
        await userEvent.type(capacity, "2");
        await userEvent.click(screen.getByRole("button", {name: "Sačuvaj"}));
        expect(changes(calls)[0].body).toMatchObject({startsAt: event.startsAt, maxCapacity: 2, tags: ["web"]});
        expect(await screen.findByRole("alert")).toHaveTextContent("Već je prijavljeno više ljudi od novog kapaciteta.");
        expect(capacity).toHaveValue(2);
    });
});

it.each(["edit", "sign-ups"])("refuses the %s page of somebody else's event before anything is filled in", async (name) => {
    mockServer({...CATEGORIES, "GET events/5": ok({...event, author: admin}), "GET events/5/rsvps?page=0&size=50": error(403, "FORBIDDEN")});
    show(`/ems/events/5/${name}`, creator);
    expect(await screen.findByRole("alert")).toHaveTextContent("Nemate dozvolu za ovu radnju.");
    expect(screen.queryByLabelText("Naslov")).not.toBeInTheDocument();
    expect(screen.queryByText("Koncert")).not.toBeInTheDocument();
});

describe("categories", () => {
    it("explains why a category cannot be deleted, and does nothing when the dialog is closed", async () => {
        const calls = mockServer({
            "GET categories?page=0&size=20": ok(page([event.category])),
            "DELETE categories/3": error(409, "CATEGORY_IN_USE"),
        });
        show("/ems/categories", creator);
        await userEvent.click(await screen.findByRole("button", {name: "Obriši: Muzika"}));
        await userEvent.click(within(screen.getByRole("dialog")).getByRole("button", {name: "Zatvori"}));
        expect(changes(calls)).toEqual([]);

        await userEvent.click(screen.getByRole("button", {name: "Obriši: Muzika"}));
        await userEvent.click(screen.getByRole("button", {name: "Obriši kategoriju"}));
        expect(await screen.findByRole("alert")).toHaveTextContent("Kategorija ima događaje, pa ne može da se obriše.");
    });
});

describe("users", () => {
    const USERS = {"GET users?page=0&size=20": ok(page([admin, creator, {...creator, id: 4, email: "off@example.com", userStatus: "INACTIVE"}]))};

    it("protects the own account and other administrators", async () => {
        mockServer(USERS);
        show("/ems/users", admin);
        expect(await screen.findByRole("button", {name: "Izmeni: admin@example.com"})).toBeInTheDocument();
        expect(screen.queryByRole("button", {name: "Obriši: admin@example.com"})).not.toBeInTheDocument();
        expect(screen.queryByRole("button", {name: "Deaktiviraj: admin@example.com"})).not.toBeInTheDocument();
        expect(screen.getByRole("button", {name: "Deaktiviraj: marko@example.com"})).toBeInTheDocument();
        expect(screen.getByRole("button", {name: "Aktiviraj: off@example.com"})).toBeInTheDocument();
    });

    it("creates a user only when both passwords are the same", async () => {
        const calls = mockServer({...USERS, "POST users": ok(creator)});
        show("/ems/users", admin);
        await userEvent.click(await screen.findByRole("button", {name: "Novi korisnik"}));
        await userEvent.type(screen.getByLabelText("Ime"), "Nova");
        await userEvent.type(screen.getByLabelText("Prezime"), "Osoba");
        await userEvent.type(screen.getByLabelText("Email"), "nova@example.com");
        await userEvent.selectOptions(screen.getByLabelText("Tip"), "Administrator");
        await userEvent.type(screen.getByLabelText("Lozinka"), "first password");
        await userEvent.type(screen.getByLabelText("Ponovljena lozinka"), "other password");
        await userEvent.click(screen.getByRole("button", {name: "Sačuvaj"}));
        expect(await screen.findByRole("alert")).toHaveTextContent("Lozinke se ne poklapaju.");
        expect(changes(calls)).toEqual([]);

        await userEvent.clear(screen.getByLabelText("Ponovljena lozinka"));
        await userEvent.type(screen.getByLabelText("Ponovljena lozinka"), "first password");
        await userEvent.click(screen.getByRole("button", {name: "Sačuvaj"}));
        expect(changes(calls)).toEqual([{
            method: "POST", path: "users", body: {
                firstName: "Nova", lastName: "Osoba", email: "nova@example.com", userType: "ADMIN",
                password: "first password",
            },
        }]);
        expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    });

    it("keeps the password when the field stays empty, and updates the name in the header", async () => {
        const calls = mockServer({...USERS, "PUT users/1": ok(admin)});
        const refresh = vi.fn();
        show("/ems/users", admin, refresh);
        await userEvent.click(await screen.findByRole("button", {name: "Izmeni: admin@example.com"}));
        expect(screen.queryByLabelText("Tip")).not.toBeInTheDocument();
        await userEvent.click(screen.getByRole("button", {name: "Sačuvaj"}));
        expect(changes(calls)[0].body).toMatchObject({password: null, userType: "ADMIN"});
        expect(refresh).toHaveBeenCalledOnce();
    });

    it("saves after a new password was typed and removed again", async () => {
        const calls = mockServer({...USERS, "PUT users/2": ok(creator)});
        show("/ems/users", admin);
        await userEvent.click(await screen.findByRole("button", {name: "Izmeni: marko@example.com"}));
        await userEvent.type(screen.getByLabelText("Nova lozinka"), "new password");
        await userEvent.click(screen.getByRole("button", {name: "Sačuvaj"}));
        const repeated = screen.getByLabelText<HTMLInputElement>("Ponovljena lozinka");
        expect(repeated.validationMessage).toBe("Popunite ovo polje.");
        expect(changes(calls)).toEqual([]);

        await userEvent.clear(screen.getByLabelText("Nova lozinka"));
        await userEvent.click(screen.getByRole("button", {name: "Sačuvaj"}));
        expect(changes(calls)[0].body).toMatchObject({password: null});
    });

    it("shows why a status could not be changed", async () => {
        mockServer({...USERS, "POST users/2/deactivate": error(404, "NOT_FOUND")});
        show("/ems/users", admin);
        await userEvent.click(await screen.findByRole("button", {name: "Deaktiviraj: marko@example.com"}));
        expect(await screen.findByRole("alert")).toHaveTextContent("Traženi sadržaj ne postoji.");
    });
});
