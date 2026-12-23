import {existsSync} from "node:fs";
import {defineConfig, devices} from "@playwright/test";

// The tests use the running application, and log in with the administrator from its settings.
if (existsSync("../.env")) process.loadEnvFile("../.env");

export default defineConfig({
    testDir: "e2e",
    forbidOnly: !!process.env.CI,
    workers: 2,
    reporter: process.env.CI ? [["list"], ["html", {open: "never"}]] : "list",
    use: {
        baseURL: process.env.BASE_URL ?? `http://localhost:${process.env.WEB_PORT || 8088}`,
        // Most tests use the Serbian texts, language.spec.ts the English ones.
        locale: "sr-Latn-RS",
        trace: "retain-on-failure",
    },
    projects: [
        {name: "desktop", use: {...devices["Desktop Chrome"]}},
        {name: "phone", use: {...devices["Pixel 7"], viewport: {width: 375, height: 812}}},
    ],
});
