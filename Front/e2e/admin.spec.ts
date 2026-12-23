import type {Page} from "@playwright/test";
import {admin, expect, login, PASSWORD, Setup, test, unique} from "./helpers.ts";

test("stays logged in after a reload and logs out", async ({page}) => {
    await login(page, admin());
    await expect(page.getByText("Administrator")).toBeVisible();
    await page.goto("/ems/users");
    await page.reload();
    await expect(page.getByRole("heading", {name: "Korisnici"})).toBeVisible();

    await page.getByRole("button", {name: "Odjava"}).click();
    await expect(page.getByRole("button", {name: "Prijava"})).toBeVisible();
    await expect(page.getByRole("dialog")).toHaveCount(0);
    await page.goto("/ems/users");
    await expect(page.getByText("Prijavite se da biste upravljali događajima.")).toBeVisible();
});

/** Opens the page of the list with this user. How many there are depends on earlier tests, so it asks the server. */
async function showPageOf(page: Page, email: string) {
    const size = 20;
    for (let index = 0; ; index++) {
        const response = await page.request.get(`/api/users?page=${index}&size=${size}`);
        const {items, total} = await response.json() as { items: { email: string }[]; total: number };
        if (items.some((user) => user.email === email)) {
            await page.goto(`/ems/users?page=${index + 1}`);
            return;
        }
        expect((index + 1) * size, `${email} is not in the list`).toBeLessThan(total);
    }
}

test("creates, changes, deactivates and deletes a user", async ({page, browser}) => {
    const email = `${unique("ana").replace(" ", "-")}@example.com`;
    await login(page, admin());
    await page.getByRole("link", {name: "Upravljanje"}).click();
    await page.getByRole("link", {name: "Korisnici"}).click();
    await page.getByRole("button", {name: "Novi korisnik"}).click();
    let dialog = page.getByRole("dialog");
    await dialog.getByLabel("Ime", {exact: true}).fill("Ana");
    await dialog.getByLabel("Prezime").fill("Nova");
    await dialog.getByLabel("Email").fill(email);
    await dialog.getByLabel("Lozinka", {exact: true}).fill(PASSWORD);
    await dialog.getByLabel("Ponovljena lozinka").fill("something else");
    await dialog.getByRole("button", {name: "Sačuvaj"}).click();
    await expect(dialog.getByRole("alert")).toHaveText("Lozinke se ne poklapaju.");
    await dialog.getByLabel("Ponovljena lozinka").fill(PASSWORD);
    await dialog.getByRole("button", {name: "Sačuvaj"}).click();
    await expect(dialog).toHaveCount(0);

    const row = page.getByRole("listitem").filter({hasText: email});
    await showPageOf(page, email);
    await expect(row).toBeVisible();

    const context = await browser.newContext();
    const other = await context.newPage();
    await login(other, {email, password: PASSWORD});
    await expect(other.getByText("Ana Nova")).toBeVisible();

    await row.getByRole("button", {name: "Izmeni"}).click();
    dialog = page.getByRole("dialog");
    await dialog.getByLabel("Prezime").fill("Izmenjena");
    await dialog.getByRole("button", {name: "Sačuvaj"}).click();
    await expect(row).toContainText("Ana Izmenjena");

    await showPageOf(page, email);
    await row.getByRole("button", {name: "Deaktiviraj"}).click();
    await expect(row).toContainText("Neaktivan");
    await other.reload();
    await expect(other.getByRole("button", {name: "Prijava"})).toBeVisible();
    await login(other, {email, password: PASSWORD});
    await expect(other.getByRole("alert")).toHaveText("Nalog je deaktiviran. Obratite se administratoru.");
    await context.close();

    await showPageOf(page, email);
    await row.getByRole("button", {name: "Aktiviraj"}).click();
    await expect(row).toContainText("Aktivan");
    await row.getByRole("button", {name: "Obriši"}).click();
    await page.getByRole("dialog").getByRole("button", {name: "Obriši korisnika"}).click();
    await expect(row).toHaveCount(0);
});

test("manages categories but cannot delete one that is used", async ({page, request}) => {
    const used = await (await new Setup(request).login()).event();
    // Categories are sorted by name, and this one belongs at the top.
    const name = unique("0 Nova");
    await login(page, admin());
    await page.getByRole("link", {name: "Upravljanje"}).click();
    await page.getByRole("navigation", {name: "Upravljanje"}).getByRole("link", {name: "Kategorije"}).click();
    await page.getByRole("button", {name: "Nova kategorija"}).click();
    const dialog = page.getByRole("dialog");
    await dialog.getByLabel("Naziv").fill(used.category.toLowerCase());
    await dialog.getByLabel("Opis").fill("Opis");
    await dialog.getByRole("button", {name: "Sačuvaj"}).click();
    await expect(dialog.getByRole("alert")).toHaveText("Već postoji kategorija sa ovim nazivom.");
    await dialog.getByLabel("Naziv").fill(name);
    await dialog.getByRole("button", {name: "Sačuvaj"}).click();
    await page.getByRole("button", {name: `Izmeni: ${name}`}).click();
    await dialog.getByLabel("Opis").fill("Drugi opis");
    await dialog.getByRole("button", {name: "Sačuvaj"}).click();
    await expect(page.getByRole("listitem").filter({hasText: name})).toContainText("Drugi opis");

    await page.getByRole("button", {name: `Obriši: ${name}`}).click();
    await dialog.getByRole("button", {name: "Obriši kategoriju"}).click();
    await expect(page.getByText(name)).toHaveCount(0);

    const refused = await page.request.delete(`/api/categories/${used.categoryId}`);
    expect(refused.status()).toBe(409);
});

test("explains failed logins and stops guessing", async ({page, request}) => {
    const user = await (await new Setup(request).login()).user();
    await login(page, {...user, password: "wrong password"});
    const dialog = page.getByRole("dialog");
    await expect(dialog.getByRole("alert")).toHaveText("Pogrešan email ili lozinka.");
    for (let attempt = 0; attempt < 4; attempt++) {
        await request.post("/api/auth/login", {data: {email: user.email, password: "wrong password"}});
    }
    await dialog.getByLabel("Lozinka", {exact: true}).fill(user.password);
    await dialog.getByRole("button", {name: "Prijavi se"}).click();
    await expect(dialog.getByRole("alert")).toHaveText("Previše pokušaja prijave. Pokušajte ponovo za 15 minuta.");
    await page.keyboard.press("Escape");
    await expect(dialog).toHaveCount(0);
});

test("no page is wider than the screen", async ({page, request}) => {
    const word = "Predugačkarečbezrazmaka".repeat(8);
    const event = await (await new Setup(request).login())
        .event({title: word, description: word, location: word, tags: [word.slice(0, 50)], maxCapacity: 1});
    await page.goto("/");
    for (const path of ["/", "/most-viewed", `/categories/${event.categoryId}`, `/search?search=${word}`, `/events/${event.id}`]) {
        await expectToFit(path);
    }
    await login(page, admin());
    await expect(page.getByRole("link", {name: "Upravljanje"})).toBeVisible();
    for (const path of [`/ems/events?search=${word}`, `/ems/events/${event.id}/edit`, `/ems/events/${event.id}/sign-ups`,
        "/ems/categories", "/ems/users"]) {
        await expectToFit(path);
    }

    async function expectToFit(path: string) {
        await page.goto(path);
        await expect(page.getByRole("heading", {level: 1}).first()).toBeVisible();
        await page.waitForLoadState("networkidle");
        const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
        expect(overflow, path).toBeLessThanOrEqual(0);
    }
});
