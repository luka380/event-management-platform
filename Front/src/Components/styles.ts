/** The look of links in menus, for NavLink. */
export function tabClass({isActive}: { isActive: boolean }): string {
    return `rounded-lg px-3 py-1.5 text-sm font-medium transition ${
        isActive ? "bg-indigo-700 text-white" : "text-gray-700 hover:bg-gray-100"}`;
}

const BUTTON = "inline-flex items-center justify-center gap-1 rounded-lg px-3 py-2 text-sm font-medium transition "
    + "disabled:cursor-not-allowed disabled:opacity-50 ";

/** For buttons, and for links that should look like one. */
export const BUTTONS = {
    primary: BUTTON + "bg-indigo-700 text-white hover:bg-indigo-800",
    soft: BUTTON + "bg-gray-100 text-gray-800 hover:bg-gray-200",
    danger: BUTTON + "bg-red-50 text-red-700 hover:bg-red-100",
} as const;

export const FIELD = "w-full rounded-lg border border-gray-300 bg-white px-3 py-2 text-base text-gray-900 "
    + "placeholder:text-gray-500 sm:text-sm";
