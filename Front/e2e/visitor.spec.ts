import {expect, Setup, test, unique} from "./helpers.ts";

test("finds an event by text, category and tag", async ({page, request}) => {
    const tag = unique("tag");
    const event = await (await new Setup(request).login()).event({tags: [tag]});

    await page.goto("/");
    await page.getByRole("link", {name: "Pretraga"}).click();
    await page.getByLabel("Naslov ili opis").fill(event.title.toUpperCase());
    await page.getByRole("button", {name: "Traži"}).click();
    await page.getByRole("link", {name: event.title}).click();
    await expect(page.getByRole("heading", {name: event.title})).toBeVisible();
    await expect(page).toHaveTitle(`${event.title} · Event Booker`);

    await page.getByRole("link", {name: `#${tag}`}).click();
    await expect(page.getByLabel("Tag", {exact: true})).toHaveValue(tag);
    await expect(page.getByRole("main").getByRole("listitem")).toHaveCount(1);

    await page.goto(`/categories/${event.categoryId}`);
    await expect(page.getByRole("heading", {name: event.category, exact: true})).toBeVisible();
    await expect(page.getByRole("link", {name: event.title})).toBeVisible();

    await page.goto(`/search?search=${unique("nema")}`);
    await expect(page.getByText("Nijedan događaj ne odgovara pretrazi.")).toBeVisible();
});

test("keeps the page of a list when going back and after a reload", async ({page, request}) => {
    const setup = await new Setup(request).login();
    const {categoryId} = await setup.event();
    for (let i = 0; i < 12; i++) await setup.event({categoryId});

    await page.goto(`/categories/${categoryId}`);
    await page.getByRole("button", {name: "Sledeća"}).click();
    await expect(page).toHaveURL(/\?page=2$/);
    const event = page.getByRole("main").getByRole("listitem").getByRole("link");
    await expect(event).toHaveCount(1);
    // The start of the list, and not only the buttons below it.
    await expect(event).toBeInViewport();

    await event.click();
    await expect(page.getByRole("heading", {name: "Komentari"})).toBeVisible();
    await page.goBack();
    await expect(page.getByText("Strana 2 od 2")).toBeVisible();
    await page.reload();
    await expect(page.getByText("Strana 2 od 2")).toBeVisible();
    await expect(event).toHaveCount(1);
});

test("returns to the old place in a list when going back", async ({page, request}) => {
    const setup = await new Setup(request).login();
    const {categoryId} = await setup.event();
    for (let i = 0; i < 11; i++) await setup.event({categoryId});
    // Slower than the browser waits by itself.
    await page.route("**/api/categories/**", async (route) => {
        await new Promise((resolve) => setTimeout(resolve, 700));
        await route.continue();
    });

    await page.setViewportSize({width: 375, height: 500});
    await page.goto(`/categories/${categoryId}`);
    const last = page.getByRole("main").getByRole("listitem").getByRole("link").last();
    await last.scrollIntoViewIfNeeded();
    const place = await page.evaluate(() => window.scrollY);
    expect(place).toBeGreaterThan(500);

    await last.click();
    await expect(page.getByRole("heading", {name: "Komentari"})).toBeVisible();
    expect(await page.evaluate(() => window.scrollY)).toBe(0);
    await page.goBack();
    await expect.poll(() => page.evaluate(() => window.scrollY)).toBeCloseTo(place, -1);
});

test("a name with invisible characters cannot disguise the mark of a guest", async ({page, request}) => {
    const event = await (await new Setup(request).login()).event();
    await page.goto(`/events/${event.id}`);
    for (const name of ["Mina", "Mina\u202E"]) {
        await page.getByLabel("Vaše ime").fill(name);
        await page.getByLabel("Komentar").fill("Zdravo");
        await page.getByRole("button", {name: "Objavi komentar"}).click();
        await expect(page.getByLabel("Komentar")).toHaveValue("");
    }
    const marks = page.getByText("Gost", {exact: true});
    await expect(marks).toHaveCount(2);
    // Turned around, "G" would be drawn at the end of the word.
    const starts = await marks.evaluateAll((elements) => elements.map((element) => {
        const letter = document.createRange();
        letter.selectNodeContents(element);
        letter.setEnd(letter.startContainer.childNodes[0], 1);
        return Math.round(letter.getBoundingClientRect().left - element.getBoundingClientRect().left);
    }));
    expect(starts[0]).toBe(starts[1]);
});

test("likes an event once and can take it back", async ({page, request}) => {
    const event = await (await new Setup(request).login()).event();
    await page.goto(`/events/${event.id}`);
    await expect(page.getByText("Pregleda")).toBeVisible();
    await page.getByRole("button", {name: "Sviđa mi se (0)", exact: true}).click();
    await expect(page.getByRole("button", {name: "Sviđa mi se (1)", exact: true})).toHaveAttribute("aria-pressed", "true");

    await page.reload();
    const liked = page.getByRole("button", {name: "Sviđa mi se (1)", exact: true});
    await expect(liked).toHaveAttribute("aria-pressed", "true");
    await expect(page.locator("dl")).toContainText("Pregleda1");

    await page.getByRole("button", {name: "Ne sviđa mi se (0)"}).click();
    await expect(page.getByRole("button", {name: "Ne sviđa mi se (1)"})).toHaveAttribute("aria-pressed", "true");
    await expect(page.getByRole("button", {name: "Sviđa mi se (0)", exact: true})).toBeVisible();
    await page.getByRole("button", {name: "Ne sviđa mi se (1)"}).click();
    await expect(page.getByRole("button", {name: "Ne sviđa mi se (0)"})).toHaveAttribute("aria-pressed", "false");
});

test("comments, and markup in a comment stays text", async ({page, request}) => {
    const event = await (await new Setup(request).login()).event();
    const markup = `<img src=x onerror="document.title='hacked'"><b>bold</b>`;
    await page.goto(`/events/${event.id}`);
    await expect(page.getByText("Još nema komentara.")).toBeVisible();
    await page.getByLabel("Vaše ime").fill("Mina");
    await page.getByLabel("Komentar").fill(markup);
    await page.getByRole("button", {name: "Objavi komentar"}).click();

    const comment = page.getByRole("listitem").filter({hasText: "Mina"});
    await expect(comment).toContainText(markup);
    await expect(comment).toContainText("Mina Gost");
    await expect(page.locator("main img, main li b b")).toHaveCount(0);
    await comment.getByRole("button", {name: "Sviđa mi se (0)", exact: true}).click();
    await expect(comment.getByRole("button", {name: "Sviđa mi se (1)", exact: true})).toBeVisible();
    await expect(page.getByLabel("Komentar")).toHaveValue("");
});

test("signs up until the event is full", async ({page, request}) => {
    const event = await (await new Setup(request).login()).event({maxCapacity: 2});
    await page.goto(`/events/${event.id}`);
    await expect(page.getByText("Prijavljeno: 0 od 2")).toBeVisible();
    await page.getByLabel("Vaš email").fill("ana@example.com");
    await page.getByRole("button", {name: "Prijavi me"}).click();
    await expect(page.getByText("Prijavljeni ste kao ana@example.com.")).toBeVisible();
    await expect(page.getByText("Prijavljeno: 1 od 2")).toBeVisible();

    await page.getByLabel("Vaš email").fill("ANA@example.com");
    await page.getByRole("button", {name: "Prijavi me"}).click();
    await expect(page.getByRole("alert")).toHaveText("Ova email adresa je već prijavljena.");

    await page.getByLabel("Vaš email").fill("marko@example.com");
    await page.getByRole("button", {name: "Prijavi me"}).click();
    await expect(page.getByText("Sva mesta su popunjena.")).toBeVisible();
    await expect(page.getByRole("button", {name: "Prijavi me"})).toHaveCount(0);
});

test("sees the rankings, and a clear message for what does not exist", async ({page}) => {
    await page.goto("/most-viewed");
    await page.getByLabel("Period").selectOption("7");
    await expect(page.getByRole("heading", {name: "Najposećeniji događaji"})).toBeVisible();
    await expect(page.getByRole("alert")).toHaveCount(0);
    for (const path of ["/events/0", "/events/abc", "/categories/0"]) {
        await page.goto(path);
        await expect(page.getByRole("alert")).toContainText("Traženi sadržaj ne postoji.");
    }
    await page.goto("/nowhere");
    await expect(page.getByRole("heading", {name: "Stranica ne postoji"})).toBeVisible();
    await page.goto("/ems/users");
    await expect(page.getByText("Prijavite se da biste upravljali događajima.")).toBeVisible();
});
