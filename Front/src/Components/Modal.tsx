import {type ReactNode, useEffect, useRef} from "react";
import {Button} from "./Button.tsx";
import {useLanguage} from "../i18n/LanguageContext.ts";

/** Shown for as long as it is rendered. The browser keeps the focus inside and closes it with Escape. */
export function Modal({title, onClose, children}: { title: string; onClose: () => void; children: ReactNode }) {
    const {t} = useLanguage();
    const dialog = useRef<HTMLDialogElement>(null);

    useEffect(() => {
        const element = dialog.current;
        element?.showModal();
        return () => element?.close();
    }, []);

    return (
        <dialog
            ref={dialog}
            aria-label={title}
            onCancel={(event) => {
                event.preventDefault();
                onClose();
            }}
            className="m-auto w-[calc(100%-2rem)] max-w-md rounded-2xl p-5 shadow-xl backdrop:bg-black/50"
        >
            <div className="mb-4 flex items-center justify-between gap-3">
                <h2 className="text-lg font-semibold text-gray-900">{title}</h2>
                <Button onClick={onClose}>{t.close}</Button>
            </div>
            {children}
        </dialog>
    );
}
