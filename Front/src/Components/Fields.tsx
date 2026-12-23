import {
    type InputHTMLAttributes, type ReactNode, type SelectHTMLAttributes, type TextareaHTMLAttributes, useId,
} from "react";
import {FIELD} from "./styles.ts";

interface Texts {
    label: string;
    hint?: string;
}

/** Joins a field with its label, and with a hint that screen readers read after the name of the field. */
function Labelled({label, hint, children}: Texts & {
    children: (props: { id: string; className: string; "aria-describedby"?: string }) => ReactNode;
}) {
    const id = useId();
    return (
        <div className="min-w-0 text-sm">
            <label htmlFor={id} className="mb-1 block font-medium text-gray-700">{label}</label>
            {children({id, className: FIELD, "aria-describedby": hint && `${id}-hint`})}
            {hint && <p id={`${id}-hint`} className="mt-1 text-xs text-gray-600">{hint}</p>}
        </div>
    );
}

export function Input({label, hint, ...rest}: InputHTMLAttributes<HTMLInputElement> & Texts) {
    return <Labelled label={label} hint={hint}>{(props) => <input {...props} {...rest}/>}</Labelled>;
}

export function Textarea({label, hint, ...rest}: TextareaHTMLAttributes<HTMLTextAreaElement> & Texts) {
    return <Labelled label={label} hint={hint}>{(props) => <textarea {...props} {...rest}/>}</Labelled>;
}

export function Select({label, hint, ...rest}: SelectHTMLAttributes<HTMLSelectElement> & Texts) {
    return <Labelled label={label} hint={hint}>{(props) => <select {...props} {...rest}/>}</Labelled>;
}
