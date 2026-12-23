import {expect, login, Setup, test, unique} from "./helpers.ts";

test("creates, changes and deletes an event", async ({page, request}) => {
    const setup = await new Setup(request).login();
    const user = await setup.user();
    const {category} = await setup.event();
    const title = unique("Moj događaj");
    await login(page, user);
    await page.getByRole("link", {name: "Upravljanje"}).click();
    await page.getByRole("link", {name: "Novi događaj"}).click();
    await page.getByLabel("Naslov", {exact: true}).fill(title);
    await page.getByLabel("Opis", {exact: true}).fill("Prvi red\nDrugi red");
    await page.getByLabel("Početak").fill("2020-01-01T10:00");
    await page.getByLabel("Lokacija").fill("Sala 1");
    await page.getByLabel("Kategorija").selectOption({label: category});
    await page.getByLabel("Kapacitet").fill("5");
    await page.getByLabel("Tagovi").fill("Java, web, java");
    await page.getByRole("button", {name: "Sačuvaj"}).click();
    await expect(page.getByRole("alert")).toHaveText("Početak događaja mora biti u budućnosti.");

    await page.getByLabel("Početak").fill("2099-05-01T18:30");
    await page.getByRole("button", {name: "Sačuvaj"}).click();
    await expect(page.getByRole("heading", {name: title})).toBeVisible();
    await expect(page.getByLabel("Tagovi").getByRole("listitem")).toHaveText(["#java", "#web"]);
    await expect(page.locator("dl")).toContainText(`${user.firstName} ${user.lastName}`);
    await expect(page.locator("dl")).toContainText("1. 5. 2099. 18:30");

    await page.getByRole("link", {name: "Izmeni"}).click();
    await expect(page.getByLabel("Opis")).toHaveValue("Prvi red\nDrugi red");
    await page.getByLabel("Lokacija").fill("Sala 2");
    await page.getByLabel("Kapacitet").fill("");
    await page.getByRole("button", {name: "Sačuvaj"}).click();
    await expect(page.locator("dl")).toContainText("Sala 2");
    await expect(page.getByText("Prijava za događaj")).toHaveCount(0);

    await page.getByRole("link", {name: "Upravljanje"}).click();
    await page.getByLabel("Naslov ili opis").fill(title);
    await page.getByRole("button", {name: "Traži"}).click();
    await page.getByRole("button", {name: `Obriši: ${title}`}).click();
    await page.getByRole("dialog").getByRole("button", {name: "Obriši događaj"}).click();
    await expect(page.getByText("Nema događaja.")).toBeVisible();
});

test("cannot manage the events of others or the users", async ({page, request}) => {
    const setup = await new Setup(request).login();
    const event = await setup.event({maxCapacity: 3});
    await login(page, await setup.user());
    await expect(page.getByRole("link", {name: "Upravljanje"})).toBeVisible();

    await page.goto(`/events/${event.id}`);
    await expect(page.getByRole("heading", {name: event.title})).toBeVisible();
    await expect(page.getByRole("link", {name: "Izmeni"})).toHaveCount(0);

    await page.goto(`/ems/events/${event.id}/edit`);
    await expect(page.getByRole("alert")).toHaveText("Nemate dozvolu za ovu radnju.");
    await expect(page.getByRole("button", {name: "Sačuvaj"})).toHaveCount(0);
    await page.goto(`/ems/events/${event.id}/sign-ups`);
    await expect(page.getByRole("alert")).toContainText("Nemate dozvolu za ovu radnju.");

    await page.goto("/ems/users");
    await expect(page).toHaveURL(/\/ems\/events$/);
    await expect(page.getByRole("link", {name: "Korisnici"})).toHaveCount(0);
});

test("sees who signed up and removes a comment", async ({page, request}) => {
    const setup = await new Setup(request).login();
    const {categoryId} = await setup.event();
    const user = await setup.user();
    await login(page, user);
    await expect(page.getByRole("link", {name: "Upravljanje"})).toBeVisible();
    const created = await page.request.post("/api/events", {
        data: {title: unique("Događaj"), description: "Opis", startsAt: "2099-05-01T18:30", location: "Nigde",
            categoryId, tags: [], maxCapacity: 3},
    });
    const {id} = await created.json() as { id: number };
    await request.post(`/api/events/${id}/rsvps`, {data: {email: "gost@example.com"}});

    await page.goto(`/ems/events/${id}/sign-ups`);
    await expect(page.getByRole("listitem").filter({hasText: "gost@example.com"})).toBeVisible();

    await page.goto(`/events/${id}`);
    await page.getByLabel("Komentar").fill("Za brisanje");
    await page.getByRole("button", {name: "Objavi komentar"}).click();
    const comment = page.getByRole("listitem").filter({hasText: "Za brisanje"});
    await expect(comment).toContainText(`${user.firstName} ${user.lastName} Organizator događaja`);
    await comment.getByRole("button", {name: "Obriši"}).click();
    await page.getByRole("dialog").getByRole("button", {name: "Obriši komentar"}).click();
    await expect(page.getByText("Još nema komentara.")).toBeVisible();
});
