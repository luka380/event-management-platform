import {createContext, useContext} from "react";
import type {User} from "./models.ts";

export interface Auth {
    /** The logged-in user, or null for visitors. */
    user: User | null;
    login: (email: string, password: string) => Promise<void>;
    logout: () => Promise<void>;
    /** Loads the user again, after they changed their own account. */
    refresh: () => Promise<void>;
}

export const AuthContext = createContext<Auth | null>(null);

export function useAuth(): Auth {
    const auth = useContext(AuthContext);
    if (!auth) throw new Error("useAuth must be used within AuthProvider");
    return auth;
}

/** The same rule the server enforces: administrators manage everything, others only their own events. */
export function canManage(user: User | null, event: { author: { id: number } }): boolean {
    return user !== null && (user.userType === "ADMIN" || user.id === event.author.id);
}
