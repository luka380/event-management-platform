import {type ReactNode, type SubmitEvent, useState} from "react";
import type {ApiError} from "../api.ts";
import {toApiError} from "../useData.ts";
import {Button} from "./Button.tsx";
import {ErrorMessage} from "./Feedback.tsx";

/** Runs an action, shows what went wrong, and prevents running it twice at the same time. */
export function Form({submitLabel, variant = "primary", onSubmit, children}: {
    submitLabel: string;
    variant?: "primary" | "danger";
    onSubmit: () => Promise<void>;
    children?: ReactNode;
}) {
    const [error, setError] = useState<ApiError>();
    const [busy, setBusy] = useState(false);

    async function submit(event: SubmitEvent) {
        event.preventDefault();
        setBusy(true);
        setError(undefined);
        try {
            await onSubmit();
        } catch (failure) {
            setError(toApiError(failure));
        } finally {
            setBusy(false);
        }
    }

    return (
        <form onSubmit={submit} className="grid gap-3">
            {children}
            {error && <ErrorMessage error={error}/>}
            <div><Button type="submit" variant={variant} disabled={busy}>{submitLabel}</Button></div>
        </form>
    );
}
