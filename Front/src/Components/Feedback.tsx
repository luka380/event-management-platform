import type {ApiError} from "../api.ts";
import {errorText} from "../texts.ts";
import {Button} from "./Button.tsx";

export function Loading() {
    return <p role="status" className="py-4 text-sm text-gray-600">Učitavanje…</p>;
}

export function ErrorMessage({error, onRetry}: { error: ApiError; onRetry?: () => void }) {
    return (
        <div role="alert" className="my-3 flex flex-wrap items-center justify-between gap-2 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800">
            {errorText(error)}
            {onRetry && <Button onClick={onRetry}>Pokušaj ponovo</Button>}
        </div>
    );
}
