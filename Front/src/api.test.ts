import {describe, expect, it, vi} from "vitest";
import {api, ApiError, fetchAllCategories, queryParams, recordView, setOnSessionEnd} from "./api.ts";
import {done, error, mockServer, ok, page} from "./test/helpers.tsx";
import {errorText} from "./i18n/errorText.ts";
import {en} from "./i18n/en.ts";
import {sr} from "./i18n/sr.ts";

describe("api", () => {
    it("sends JSON and returns the body, or nothing for an empty answer", async () => {
        const calls = mockServer({"POST events": ok({id: 1}), "DELETE events/1": done});
        await expect(api("events", "POST", {title: "x"})).resolves.toEqual({id: 1});
        await expect(api("events/1", "DELETE")).resolves.toBeUndefined();
        expect(calls[0]).toEqual({method: "POST", path: "events", body: {title: "x"}});
    });

    it("turns error answers into an ApiError with code and fields", async () => {
        mockServer({"GET events": error(400, "VALIDATION_FAILED", {title: "must not be blank"})});
        const failure = await api("events").catch((e: unknown) => e) as ApiError;
        expect(failure).toBeInstanceOf(ApiError);
        expect(errorText(failure, sr)).toBe("Neka polja nisu ispravno popunjena: naslov.");
        expect(errorText(failure, en)).toBe("Some fields are not filled in correctly: title.");
        expect(errorText(new ApiError("SOMETHING_NEW"), en)).toBe(en.errors.UNEXPECTED);
    });

    it("copes with answers that are not from the application, and with none at all", async () => {
        vi.stubGlobal("fetch", async () => new Response("<html>Bad gateway</html>", {status: 502}));
        await expect(api("events")).rejects.toMatchObject({code: "UNAVAILABLE"});
        vi.stubGlobal("fetch", () => Promise.reject(new TypeError("Failed to fetch")));
        await expect(api("events")).rejects.toMatchObject({code: "NETWORK"});
    });

    it("reports the end of the session only when the login is no longer accepted", async () => {
        const ended = vi.fn();
        setOnSessionEnd(ended);
        mockServer({"GET users": error(403, "FORBIDDEN"), "GET auth": error(401, "UNAUTHENTICATED")});
        await expect(api("users")).rejects.toThrow();
        expect(ended).not.toHaveBeenCalled();
        await expect(api("auth")).rejects.toThrow();
        expect(ended).toHaveBeenCalledOnce();
    });
});

it("leaves empty query parameters out and escapes the others", () => {
    expect(queryParams({search: "", tag: null, page: 0})).toBe("?page=0");
    expect(queryParams({search: "a&b=č"})).toBe("?search=a%26b%3D%C4%8D");
    expect(queryParams({search: undefined})).toBe("");
});

it("collects categories from all pages", async () => {
    mockServer({
        "GET categories?page=0&size=100": ok(page([{id: 1}], 2)),
        "GET categories?page=1&size=100": ok(page([{id: 2}], 2)),
    });
    await expect(fetchAllCategories()).resolves.toEqual([{id: 1}, {id: 2}]);
});

it("reports a view once per event, and ignores a failure", async () => {
    const calls = mockServer({"POST events/71/view": done});
    await Promise.all([recordView(71), recordView(71), recordView(72)]);
    expect(calls.map(({path}) => path)).toEqual(["events/71/view", "events/72/view"]);
});
