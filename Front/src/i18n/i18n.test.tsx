/// <reference types="node" />
import {readdirSync, readFileSync} from "node:fs";
import {join} from "node:path";
import {render, screen, waitFor} from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import {MemoryRouter} from "react-router";
import ts from "typescript";
import {beforeEach, describe, expect, it, vi} from "vitest";
import App from "../App.tsx";
import {AuthProvider} from "../AuthProvider.tsx";
import {event, mockServer, ok, page} from "../test/helpers.tsx";
import {en} from "./en.ts";
import {LanguageProvider} from "./LanguageProvider.tsx";
import {sr} from "./sr.ts";

const BACKEND = "../Back/src/main/java/com/example/eventplatform";

/** Every text with its path, such as "errors.CONFLICT". Texts with a gap are filled with something visible. */
function flatten(texts: object, prefix = ""): Record<string, string> {
    return Object.assign({}, ...Object.entries(texts).map(([key, value]) => {
        const path = prefix + key;
        if (typeof value === "object") return flatten(value, `${path}.`);
        return {[path]: typeof value === "function" ? value("<1>", "<2>") : value};
    }));
}

function sourceFiles(directory: string): string[] {
    return readdirSync(directory, {recursive: true, encoding: "utf8"})
        .filter((name) => /\.tsx?$/.test(name) && !/\.test\.|^test\/|^i18n\//.test(name))
        .map((name) => join(directory, name));
}

describe("texts", () => {
    const languages = {en: flatten(en), sr: flatten(sr)};

    it("exist in both languages and are never empty", () => {
        expect(Object.keys(languages.sr).sort()).toEqual(Object.keys(languages.en).sort());
        for (const texts of Object.values(languages)) {
            expect(Object.entries(texts).filter(([, text]) => !text.trim())).toEqual([]);
        }
    });

    it("show the same values in both languages", () => {
        const gaps = (text: string) => (text.match(/<\d>/g) ?? []).sort();
        for (const [path, text] of Object.entries(languages.en)) {
            expect(gaps(languages.sr[path]), path).toEqual(gaps(text));
        }
    });

    it("are in their own language", () => {
        expect(Object.entries(languages.en).filter(([, text]) => /[čćžšđČĆŽŠĐ]/.test(text))).toEqual([]);
        const same = Object.keys(languages.en).filter((path) => languages.en[path] === languages.sr[path]);
        // These words are the same in both.
        expect(same).toEqual(["email", "period", "tag", "userTypes.ADMIN", "fields.tag", "fields.email", "fields.days"]);
    });

    it("cover every error and every field of the server", () => {
        const codes = [...readFileSync(`${BACKEND}/errors/ErrorCode.java`, "utf8").matchAll(/^ {4}([A-Z_]+)\(\d+,/gm)]
            .map(([, code]) => code);
        expect(codes).toContain("SERVER_ERROR");
        expect(codes.filter((code) => !(code in en.errors))).toEqual([]);

        const requests = readdirSync(`${BACKEND}/model/dto`)
            .filter((name) => /RequestDTO|LoginDTO|CategoryDTO|ReactionDTO/.test(name));
        const fields = requests.flatMap((name) =>
            [...readFileSync(`${BACKEND}/model/dto/${name}`, "utf8").split("{")[0].concat(
                readFileSync(`${BACKEND}/model/dto/${name}`, "utf8"))
                .matchAll(/@\w+[^\n]*? (?:String|Long|Integer|LocalDateTime|UserType|UserReaction|List<.*>) (\w+)[,)]/g)]
                .map(([, field]) => field));
        const parameters = readdirSync(`${BACKEND}/api`).flatMap((name) =>
            [...readFileSync(`${BACKEND}/api/${name}`, "utf8").matchAll(/@QueryParam\("(\w+)"\) @/g)]
                .map(([, parameter]) => parameter));
        expect(fields).toEqual(expect.arrayContaining(["title", "startsAt", "tags", "email", "userType", "reaction"]));
        expect(parameters).toEqual(expect.arrayContaining(["page", "days", "search"]));
        expect([...fields, ...parameters].filter((field) => !(field in en.fields))).toEqual([]);
    });

    it("are not written directly into the components", () => {
        const found: string[] = [];
        const visible = /^(label|title|hint|placeholder|alt|text|empty|submitLabel|confirmLabel|aria-label|content)$/;
        for (const file of sourceFiles("src")) {
            const source = ts.createSourceFile(file, readFileSync(file, "utf8"), ts.ScriptTarget.Latest, true, ts.ScriptKind.TSX);
            const visit = (node: ts.Node) => {
                const text = ts.isJsxText(node) ? node.text
                    : ts.isStringLiteralLike(node) && ts.isJsxExpression(node.parent) ? node.text
                        : ts.isJsxAttribute(node) && visible.test(node.name.getText()) && node.initializer
                        && ts.isStringLiteral(node.initializer) ? node.initializer.text : "";
                const inClass = ts.isJsxExpression(node.parent) && ts.isJsxAttribute(node.parent.parent);
                if (/\p{L}/u.test(text) && !inClass) found.push(`${file}: ${text.trim()}`);
                if (ts.isStringLiteralLike(node) && /[čćžšđČĆŽŠĐ]/.test(node.text)) found.push(`${file}: ${node.text}`);
                ts.forEachChild(node, visit);
            };
            ts.forEachChild(source, visit);
        }
        // The name of the site.
        expect(found).toEqual(["src/App.tsx: Event Booker"]);
    });
});

describe("language", () => {
    beforeEach(() => {
        localStorage.clear();
        mockServer({
            "GET auth": ok({id: null, userType: "ANONYMOUS"}),
            "GET events?page=0&size=12": ok(page([event])),
            "GET events/most-reacted": ok([]),
        });
    });

    function start(browserLanguage: string) {
        vi.spyOn(navigator, "language", "get").mockReturnValue(browserLanguage);
        return render(
            <MemoryRouter><LanguageProvider><AuthProvider><App/></AuthProvider></LanguageProvider></MemoryRouter>,
        );
    }

    it.each([
        ["en-US", "Newest events", "en"], ["en", "Newest events", "en"],
        ["sr-RS", "Najnoviji događaji", "sr-Latn"], ["hr-HR", "Najnoviji događaji", "sr-Latn"],
        ["de-DE", "Newest events", "en"],
    ])("starts for a browser in %s with %s", async (browser, heading, tag) => {
        start(browser);
        expect(await screen.findByRole("heading", {name: heading})).toBeInTheDocument();
        expect(document.documentElement).toHaveAttribute("lang", tag);
        await waitFor(() => expect(document.title).toBe(`${heading} · Event Booker`));
    });

    it("changes at once, together with dates, and is remembered", async () => {
        const {unmount} = start("en-US");
        expect(await screen.findByText("1 May 2099, 18:30 · Sala")).toBeInTheDocument();
        await userEvent.click(screen.getByRole("button", {name: "Srpski"}));
        expect(screen.getByRole("heading", {name: "Najnoviji događaji"})).toBeInTheDocument();
        expect(screen.getByText("1. 5. 2099. 18:30 · Sala")).toBeInTheDocument();
        expect(screen.getByText("Još nema reakcija.")).toBeInTheDocument();
        expect(screen.getByRole("button", {name: "Srpski"})).toHaveAttribute("aria-pressed", "true");

        unmount();
        start("en-US");
        expect(await screen.findByRole("heading", {name: "Najnoviji događaji"})).toBeInTheDocument();
    });

    it("works when the browser does not allow storage", async () => {
        vi.spyOn(Storage.prototype, "getItem").mockImplementation(() => {
            throw new DOMException("denied");
        });
        vi.spyOn(Storage.prototype, "setItem").mockImplementation(() => {
            throw new DOMException("denied");
        });
        start("en-US");
        await userEvent.click(await screen.findByRole("button", {name: "Srpski"}));
        expect(screen.getByRole("heading", {name: "Najnoviji događaji"})).toBeInTheDocument();
    });

    it("explains wrong values in the language of the page and not of the browser", async () => {
        start("en-US");
        await userEvent.click(await screen.findByRole("button", {name: "Log in"}));
        const email = screen.getByLabelText<HTMLInputElement>("Email");
        email.checkValidity();
        expect(email.validationMessage).toBe("Fill in this field.");
        await userEvent.type(email, "ana");
        email.checkValidity();
        expect(email.validationMessage).toBe("Enter an email address, such as ana@example.com.");
        await userEvent.type(email, "@example.com");
        expect(email.checkValidity()).toBe(true);
    });
});
