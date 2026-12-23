import {createContext, useContext} from "react";
import {en, type Texts} from "./en.ts";
import {sr} from "./sr.ts";

export type Language = "en" | "sr";

export const LANGUAGES: Record<Language, { name: string; tag: string; locale: string; texts: Texts }> = {
    en: {name: "English", tag: "en", locale: "en-GB", texts: en},
    sr: {name: "Srpski", tag: "sr-Latn", locale: "sr-Latn-RS", texts: sr},
};

const STORAGE_KEY = "language";

/** The language chosen on this browser before, or else Serbian for browsers in a language close to it and English for all others. */
export function initialLanguage(): Language {
    try {
        const stored = localStorage.getItem(STORAGE_KEY);
        if (stored === "en" || stored === "sr") return stored;
    } catch {
        // Storage can be switched off. The switch then works until the page is closed.
    }
    return /^(sr|sh|hr|bs|cnr)\b/i.test(navigator.language) ? "sr" : "en";
}

export function rememberLanguage(language: Language) {
    try {
        localStorage.setItem(STORAGE_KEY, language);
    } catch {
        // See above.
    }
}

export interface LanguageState {
    language: Language;
    setLanguage: (language: Language) => void;
    t: Texts;
    formatDateTime: (value: string) => string;
}

export const LanguageContext = createContext<LanguageState | null>(null);

export function useLanguage(): LanguageState {
    const state = useContext(LanguageContext);
    if (!state) throw new Error("useLanguage must be used within LanguageProvider");
    return state;
}
