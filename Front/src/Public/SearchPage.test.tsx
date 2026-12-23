import {screen} from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import {expect, it, vi} from "vitest";
import {event, mockServer, ok, page, renderPage} from "../test/helpers.tsx";
import {SearchPage} from "./SearchPage.tsx";

const CATEGORIES = {"GET categories?page=0&size=100": ok(page([event.category]))};

it("keeps what is searched for in the address", async () => {
    mockServer({
        ...CATEGORIES,
        "GET events?tag=web&page=0&size=12": ok(page([event])),
        "GET events?search=jazz&category=3&tag=web&page=0&size=12": ok(page([])),
    });
    renderPage(<SearchPage/>, {path: "/search?tag=web"});
    expect(await screen.findByRole("link", {name: "Koncert"})).toBeInTheDocument();
    expect(screen.getByLabelText("Tag")).toHaveValue("web");

    await userEvent.type(screen.getByLabelText("Naslov ili opis"), " jazz ");
    await userEvent.selectOptions(screen.getByLabelText("Kategorija"), "Muzika");
    await userEvent.click(screen.getByRole("button", {name: "Traži"}));
    expect(await screen.findByText("Nijedan događaj ne odgovara pretrazi.")).toBeInTheDocument();
    expect(screen.getByTestId("location")).toHaveTextContent("/search?search=jazz&category=3&tag=web");
});

it("moves through the pages and starts over for a new search", async () => {
    mockServer({
        ...CATEGORIES,
        "GET events?page=0&size=12": ok(page([event], 13)),
        "GET events?page=1&size=12": ok(page([{...event, title: "Poslednji"}], 13)),
        "GET events?search=x&page=0&size=12": ok(page([{...event, title: "Nađen"}])),
    });
    renderPage(<SearchPage/>, {path: "/search"});
    await screen.findByRole("link", {name: "Koncert"});
    expect(screen.getByRole("button", {name: "Prethodna"})).toBeDisabled();
    await userEvent.click(screen.getByRole("button", {name: "Sledeća"}));
    expect(await screen.findByRole("link", {name: "Poslednji"})).toBeInTheDocument();
    expect(screen.getByText("Strana 2 od 2")).toBeInTheDocument();
    expect(screen.getByTestId("location")).toHaveTextContent("/search?page=2");
    expect(screen.getByRole("button", {name: "Sledeća"})).toBeDisabled();

    await userEvent.type(screen.getByLabelText("Naslov ili opis"), "x{Enter}");
    expect(await screen.findByRole("link", {name: "Nađen"})).toBeInTheDocument();
});

it("opens the page in the address, and shows its beginning after moving on", async () => {
    const scrollIntoView = vi.spyOn(Element.prototype, "scrollIntoView");
    const calls = mockServer({
        ...CATEGORIES,
        "GET events?tag=web&page=1&size=12": ok(page([event], 30)),
        "GET events?tag=web&page=2&size=12": ok(page([{...event, title: "Poslednji"}], 30)),
    });
    renderPage(<SearchPage/>, {path: "/search?tag=web&page=2"});
    expect(await screen.findByRole("link", {name: "Koncert"})).toBeInTheDocument();
    expect(calls.map(({path}) => path)).not.toContain("events?tag=web&page=0&size=12");
    expect(scrollIntoView).not.toHaveBeenCalled();

    await userEvent.click(screen.getByRole("button", {name: "Sledeća"}));
    expect(await screen.findByRole("link", {name: "Poslednji"})).toBeInTheDocument();
    expect(screen.getByTestId("location")).toHaveTextContent("/search?tag=web&page=3");
    expect(scrollIntoView).toHaveBeenCalledOnce();
});

it("falls back to the last page when the one in the address no longer exists", async () => {
    mockServer({
        ...CATEGORIES,
        "GET events?page=8&size=12": ok(page([], 13)),
        "GET events?page=1&size=12": ok(page([{...event, title: "Poslednji"}], 13)),
        "GET events?page=0&size=12": ok(page([event], 13)),
    });
    renderPage(<SearchPage/>, {path: "/search?page=9"});
    expect(await screen.findByRole("link", {name: "Poslednji"})).toBeInTheDocument();
    expect(screen.getByTestId("location")).toHaveTextContent("/search?page=2");
});

it("treats a page that is not a number as the first one", async () => {
    mockServer({...CATEGORIES, "GET events?page=0&size=12": ok(page([event]))});
    renderPage(<SearchPage/>, {path: "/search?page=abc"});
    expect(await screen.findByRole("link", {name: "Koncert"})).toBeInTheDocument();
});
