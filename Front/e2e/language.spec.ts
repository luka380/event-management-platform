import {admin, expect, login, Setup, test} from "./helpers.ts";

test.describe("in a browser in English", () => {
    test.use({locale: "en-US"});

    test("shows English everywhere, and remembers another choice", async ({page, request}) => {
        const {id, categoryId} = await (await new Setup(request).login())
            .event({title: "Plain title", description: "Plain text", maxCapacity: 3});
        await page.goto("/");
        await expect(page.locator("html")).toHaveAttribute("lang", "en");
        // Signs in through the Serbian page, because the helper knows only that one.
        await page.getByRole("button", {name: "Srpski"}).click();
        await login(page, admin());
        await expect(page.getByRole("link", {name: "Upravljanje"})).toBeVisible();
        await page.reload();
        await expect(page.locator("html")).toHaveAttribute("lang", "sr-Latn");
        await page.getByRole("button", {name: "English"}).click();

        for (const [path, heading] of [
            ["/", "Newest events"], ["/most-viewed", "Most visited events"], ["/categories", "Categories"],
            ["/search", "Search"], ["/ems/events", "Events"], ["/ems/categories", "Categories"], ["/ems/users", "Users"],
            ["/ems/events/new", "New event"], [`/ems/events/${id}/edit`, "Edit event"],
            [`/ems/events/${id}/sign-ups`, "Sign-ups"], [`/events/${id}`, "Comments"], ["/nowhere", "This page does not exist"],
        ]) {
            await page.goto(path);
            await expect(page.getByRole("heading", {name: heading, exact: true})).toBeVisible();
            await expect(page.locator("html")).toHaveAttribute("lang", "en");
        }

        await page.goto(`/events/${id}`);
        await expect(page.locator("dl")).toContainText("1 May 2099, 18:30");
        await page.goto(`/search?category=${categoryId}&search=nothing-like-this`);
        await expect(page.getByText("No event matches the search.")).toBeVisible();
        await page.goto("/events/0");
        await expect(page.getByRole("alert")).toContainText("What you are looking for does not exist.");
    });
});

test("starts in Serbian for a browser in Serbian", async ({page}) => {
    await page.goto("/");
    await expect(page.getByRole("heading", {name: "Najnoviji događaji"})).toBeVisible();
    await expect(page.locator("html")).toHaveAttribute("lang", "sr-Latn");
});
