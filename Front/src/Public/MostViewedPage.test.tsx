import {screen} from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import {expect, it} from "vitest";
import {event, mockServer, ok, renderPage} from "../test/helpers.tsx";
import {MostViewedPage} from "./MostViewedPage.tsx";

it("keeps the period in the address", async () => {
    mockServer({
        "GET events/top?days=7": ok([{event, count: 4}]),
        "GET events/top?days=30": ok([]),
    });
    renderPage(<MostViewedPage/>, {path: "/most-viewed?days=7"});
    expect(await screen.findByText("Pregleda: 4")).toBeInTheDocument();
    await userEvent.selectOptions(screen.getByLabelText("Period"), "30");
    expect(await screen.findByText("U ovom periodu nema pregleda.")).toBeInTheDocument();
    expect(screen.getByTestId("location")).toHaveTextContent("/most-viewed?days=30");
});
