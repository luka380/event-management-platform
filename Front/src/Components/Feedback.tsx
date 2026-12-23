import type {ApiError} from "../api.ts";
import {errorText} from "../i18n/errorText.ts";
import {Button} from "./Button.tsx";
import {useLanguage} from "../i18n/LanguageContext.ts";

export function Loading() {
    const {t} = useLanguage();
    return <p role="status" className="py-4 text-sm text-gray-600">{t.loading}</p>;
}

export function ErrorMessage({error, onRetry}: { error: ApiError; onRetry?: () => void }) {
    const {t} = useLanguage();
    return (
        <div role="alert" className="my-3 flex flex-wrap items-center justify-between gap-2 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800">
            {errorText(error, t)}
            {onRetry && <Button onClick={onRetry}>{t.tryAgain}</Button>}
        </div>
    );
}
