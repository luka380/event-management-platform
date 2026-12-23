import type {ReactNode} from "react";

/** A card with a heading. The heading is also the title of the browser tab unless the section is a part of a page. */
export function Section({title, right, part = false, children}: {
    title: string;
    right?: ReactNode;
    part?: boolean;
    children?: ReactNode;
}) {
    const Heading = part ? "h2" : "h1";
    return (
        <section className="rounded-2xl border border-gray-200 bg-white p-4 sm:p-6">
            {!part && <title>{`${title} · Event Booker`}</title>}
            <div className="mb-4 flex flex-wrap items-start justify-between gap-3">
                <Heading className={`min-w-0 font-semibold wrap-anywhere text-gray-900 ${part ? "text-lg" : "text-2xl"}`}>
                    {title}
                </Heading>
                {right}
            </div>
            {children}
        </section>
    );
}
