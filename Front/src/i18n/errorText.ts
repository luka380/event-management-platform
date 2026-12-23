import type {ApiError} from "../api.ts";
import type {Texts} from "./en.ts";

/** Falls back to a general message for a code this version of the frontend does not know. */
export function errorText(error: ApiError, t: Texts): string {
    const errors: Record<string, string> = t.errors;
    const text = errors[error.code] ?? t.errors.UNEXPECTED;
    if (error.code !== "VALIDATION_FAILED") return text;
    const names: Record<string, string> = t.fields;
    const fields = Object.keys(error.fields).map((field) => names[field] ?? field);
    return fields.length > 0 ? `${text}: ${fields.join(", ")}.` : `${text}.`;
}
