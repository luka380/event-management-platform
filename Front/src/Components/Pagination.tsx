import {Button} from "./Button.tsx";

export function Pagination({page, size, total, onChange}: {
    page: number;
    size: number;
    total: number;
    onChange: (page: number) => void;
}) {
    const pages = Math.max(1, Math.ceil(total / size));
    if (pages === 1 && page === 0) return null;
    return (
        <nav aria-label="Stranice" className="mt-6 flex items-center justify-center gap-3 text-sm text-gray-700">
            <Button disabled={page === 0} onClick={() => onChange(page - 1)}>Prethodna</Button>
            <span>Strana {page + 1} od {pages}</span>
            <Button disabled={page + 1 >= pages} onClick={() => onChange(page + 1)}>Sledeća</Button>
        </nav>
    );
}
