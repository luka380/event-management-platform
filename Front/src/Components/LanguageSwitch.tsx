import {type Language, LANGUAGES, useLanguage} from "../i18n/LanguageContext.ts";

export function LanguageSwitch() {
    const {language, setLanguage, t} = useLanguage();
    return (
        <div role="group" aria-label={t.language} className="flex rounded-lg bg-gray-100 p-0.5 text-xs font-medium">
            {(Object.keys(LANGUAGES) as Language[]).map((code) => (
                <button key={code} type="button" lang={LANGUAGES[code].tag} aria-label={LANGUAGES[code].name}
                        aria-pressed={code === language} onClick={() => setLanguage(code)}
                        className="rounded-md px-2 py-1.5 text-gray-700 uppercase aria-pressed:bg-white aria-pressed:text-indigo-700 aria-pressed:shadow-sm">
                    {code}
                </button>
            ))}
        </div>
    );
}
