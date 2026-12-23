import {randomUUID} from "node:crypto";
import {type APIRequestContext, type Page, test as base, expect} from "@playwright/test";

export {expect};

export const PASSWORD = "a password for tests";

/** Fails a test when the page logs an error, such as a script the content security policy blocked. */
export const test = base.extend({
    page: async ({page}, runTest) => {
        const errors: string[] = [];
        page.on("pageerror", (error) => errors.push(error.message));
        page.on("console", (message) => {
            // The browser logs every refused request. Tests check the messages for those on the page.
            if (message.type() === "error" && !message.text().startsWith("Failed to load resource")) {
                errors.push(message.text());
            }
        });
        await runTest(page);
        expect(errors).toEqual([]);
    },
});

export function unique(name: string): string {
    return `${name} ${randomUUID().slice(0, 8)}`;
}

function required(name: string): string {
    const value = process.env[name];
    if (!value) throw new Error(`${name} is not set. The browser tests need the .env of the running application.`);
    return value;
}

export const admin = () => ({email: required("ADMIN_EMAIL"), password: required("ADMIN_PASSWORD")});

export async function login(page: Page, {email, password}: { email: string; password: string }) {
    await page.goto("/");
    await page.getByRole("button", {name: "Prijava"}).click();
    const dialog = page.getByRole("dialog", {name: "Prijava"});
    await dialog.getByLabel("Email").fill(email);
    await dialog.getByLabel("Lozinka", {exact: true}).fill(password);
    await dialog.getByRole("button", {name: "Prijavi se"}).click();
}

/** Prepares data without the interface, as the administrator. */
export class Setup {
    private readonly request: APIRequestContext;

    constructor(request: APIRequestContext) {
        this.request = request;
    }

    private async post(path: string, data: object) {
        const response = await this.request.post(`/api/${path}`, {data});
        expect(response.ok(), await response.text()).toBe(true);
        return await response.json() as { id: number };
    }

    async login() {
        await this.post("auth/login", admin());
        return this;
    }

    async user() {
        const email = `${randomUUID()}@example.com`;
        const firstName = "Test";
        const lastName = unique("Organizator");
        const {id} = await this.post("users", {email, firstName, lastName, userType: "EVENT_CREATOR", password: PASSWORD});
        return {id, email, firstName, lastName, password: PASSWORD};
    }

    async event(changes: object = {}) {
        const category = {name: unique("Kategorija"), description: "Za testove"};
        const {id: categoryId} = await this.post("categories", category);
        const title = unique("Događaj");
        const {id} = await this.post("events", {
            title, description: "Opis za testove", startsAt: "2099-05-01T18:30:00", location: "Nigde",
            categoryId, tags: [], ...changes,
        });
        return {id, title, categoryId, category: category.name};
    }
}
