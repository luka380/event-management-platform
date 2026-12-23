import "@testing-library/jest-dom/vitest";
import {cleanup} from "@testing-library/react";
import {afterEach, beforeEach} from "vitest";

// Most tests look for the Serbian texts. Those about languages choose for themselves.
beforeEach(() => localStorage.setItem("language", "sr"));
afterEach(cleanup);

// jsdom does not have these methods, because it does not lay pages out.
HTMLDialogElement.prototype.showModal = function () {
    this.open = true;
};
HTMLDialogElement.prototype.close = function () {
    this.open = false;
};
Element.prototype.scrollIntoView = () => undefined;
