import {
    type FormEvent, type InputHTMLAttributes, type ReactNode, type SelectHTMLAttributes, type TextareaHTMLAttributes,
    useId,
} from "react";
import {useLanguage} from "../i18n/LanguageContext.ts";
import type {Texts} from "../i18n/en.ts";
import {FIELD} from "./styles.ts";

type Field = HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement;

interface LabelTexts {
    label: string;
    hint?: string;
}

interface FieldProps {
    id: string;
    className: string;
    "aria-describedby"?: string;
    onInvalid: (event: FormEvent<Field>) => void;
    onInput: (event: FormEvent<Field>) => void;
}

/**
 * Joins a field with its label, and with a hint that screen readers read after the name of the field. Also explains
 * wrong values in the language of the page, because the browser would use its own.
 */
function Labelled({label, hint, children}: LabelTexts & {
    children: (props: FieldProps) => ReactNode;
}) {
    const {t} = useLanguage();
    const id = useId();
    return (
        <div className="min-w-0 text-sm">
            <label htmlFor={id} className="mb-1 block font-medium text-gray-700">{label}</label>
            {children({
                id,
                className: FIELD,
                "aria-describedby": hint && `${id}-hint`,
                onInvalid: ({currentTarget: field}) => field.setCustomValidity(problem(field, t)),
                onInput: ({currentTarget: field}) => field.setCustomValidity(""),
            })}
            {hint && <p id={`${id}-hint`} className="mt-1 text-xs text-gray-600">{hint}</p>}
        </div>
    );
}

export function Input({label, hint, ...rest}: InputHTMLAttributes<HTMLInputElement> & LabelTexts) {
    return <Labelled label={label} hint={hint}>{(props) => <input {...props} {...rest}/>}</Labelled>;
}

export function Textarea({label, hint, ...rest}: TextareaHTMLAttributes<HTMLTextAreaElement> & LabelTexts) {
    return <Labelled label={label} hint={hint}>{(props) => <textarea {...props} {...rest}/>}</Labelled>;
}

export function Select({label, hint, ...rest}: SelectHTMLAttributes<HTMLSelectElement> & LabelTexts) {
    return <Labelled label={label} hint={hint}>{(props) => <select {...props} {...rest}/>}</Labelled>;
}

function problem(field: Field, {validation}: Texts): string {
    const {valueMissing, typeMismatch, tooShort, rangeUnderflow} = field.validity;
    if (valueMissing) return validation.missing;
    if (typeMismatch && field.type === "email") return validation.email;
    if (tooShort && field instanceof HTMLInputElement) return validation.tooShort(field.minLength);
    if (rangeUnderflow && field instanceof HTMLInputElement) return validation.tooSmall(field.min);
    return validation.invalid;
}
