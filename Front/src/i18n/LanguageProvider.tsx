import {type ReactNode, useEffect, useMemo, useState} from "react";
import {
    initialLanguage, LanguageContext, LANGUAGES, type LanguageState, rememberLanguage,
} from "./LanguageContext.ts";

export function LanguageProvider({children}: { children: ReactNode }) {
    const [language, setLanguage] = useState(initialLanguage);
    const {tag, locale, texts} = LANGUAGES[language];

    useEffect(() => {
        document.documentElement.lang = tag;
    }, [tag]);

    const state = useMemo<LanguageState>(() => {
        const dateTime = new Intl.DateTimeFormat(locale, {dateStyle: "medium", timeStyle: "short"});
        return {
            language,
            setLanguage: (chosen) => {
                rememberLanguage(chosen);
                setLanguage(chosen);
            },
            t: texts,
            formatDateTime: (value) => dateTime.format(new Date(value)),
        };
    }, [language, locale, texts]);

    return (
        <LanguageContext value={state}>
            <meta name="description" content={texts.siteDescription}/>
            {children}
        </LanguageContext>
    );
}
