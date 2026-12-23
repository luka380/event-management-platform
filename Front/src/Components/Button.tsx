import type {ButtonHTMLAttributes} from "react";
import {BUTTONS} from "./styles.ts";

export function Button({variant = "soft", className = "", type = "button", ...rest}:
    ButtonHTMLAttributes<HTMLButtonElement> & { variant?: keyof typeof BUTTONS }) {
    return <button type={type} className={`${BUTTONS[variant]} ${className}`} {...rest}/>;
}
