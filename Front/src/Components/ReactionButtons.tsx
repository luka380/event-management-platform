import {useState} from "react";
import {type ApiError, api} from "../api.ts";
import type {Reaction} from "../models.ts";
import {errorText} from "../i18n/errorText.ts";
import {toApiError} from "../useData.ts";
import {useLanguage} from "../i18n/LanguageContext.ts";

interface Counts {
    likes: number;
    dislikes: number;
}

/** Like and dislike. Pressing the chosen one again takes it back. */
export function ReactionButtons({path, counts, mine}: {
    path: string;
    counts: Counts;
    mine: Reaction;
}) {
    const {t} = useLanguage();
    /** The answer to the last click. It counts until the page has loaded newer numbers. */
    const [changed, setChanged] = useState<Counts & { mine: Reaction; replaces: Counts }>();
    const state = changed?.replaces === counts ? changed : {likes: counts.likes, dislikes: counts.dislikes, mine};
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState<ApiError>();

    async function react(pressed: Reaction) {
        const reaction = state.mine === pressed ? "NO_ACTION" : pressed;
        setBusy(true);
        setError(undefined);
        try {
            const {likes, dislikes} = await api<Counts>(path, "PUT", {reaction});
            setChanged({likes, dislikes, mine: reaction, replaces: counts});
        } catch (failure) {
            setError(toApiError(failure));
        } finally {
            setBusy(false);
        }
    }

    return (
        <div className="flex flex-wrap items-center gap-2 text-sm">
            {([["LIKE", "👍", t.like, state.likes], ["DISLIKE", "👎", t.dislike, state.dislikes]] as const)
                .map(([reaction, icon, label, count]) => (
                    <button key={reaction} type="button" disabled={busy} onClick={() => react(reaction)}
                            aria-label={label(count)} aria-pressed={state.mine === reaction}
                            className="rounded-lg border border-gray-300 px-2.5 py-1 transition hover:bg-gray-100 aria-pressed:border-indigo-600 aria-pressed:bg-indigo-50 aria-pressed:font-semibold">
                        <span aria-hidden>{icon}</span> {count}
                    </button>
                ))}
            {error && <span role="alert" className="text-red-700">{errorText(error, t)}</span>}
        </div>
    );
}
