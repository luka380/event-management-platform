import {type ReactNode, useEffect, useMemo, useState} from "react";
import {api, setOnSessionEnd} from "./api.ts";
import {type Auth, AuthContext} from "./AuthContext.ts";
import {ErrorMessage, Loading} from "./Components/Feedback.tsx";
import type {User} from "./models.ts";
import {toApiError, useData} from "./useData.ts";

async function loadUser(): Promise<User | null> {
    const user = await api<User>("auth").catch((error: unknown) => {
        // The server has just removed a cookie it no longer accepts, so the next request is an ordinary visitor's.
        if (toApiError(error).code === "UNAUTHENTICATED") return api<User>("auth");
        throw error;
    });
    return user.userType === "ANONYMOUS" ? null : user;
}

export function AuthProvider({children}: { children: ReactNode }) {
    const initial = useData("user", loadUser);
    /** Undefined until somebody logs in or out on this page. */
    const [changed, setChanged] = useState<User | null>();
    const user = changed === undefined ? initial.data ?? null : changed;

    useEffect(() => {
        setOnSessionEnd(() => setChanged(null));
    }, []);

    const auth = useMemo<Auth>(() => ({
        user,
        login: async (email, password) => setChanged(await api<User>("auth/login", "POST", {email, password})),
        logout: async () => {
            await api("auth/logout", "POST");
            setChanged(null);
        },
        refresh: async () => setChanged(await loadUser()),
    }), [user]);

    if (initial.error) {
        return <div className="mx-auto max-w-xl p-6"><ErrorMessage error={initial.error} onRetry={initial.reload}/></div>;
    }
    return initial.loading ? <Loading/> : <AuthContext value={auth}>{children}</AuthContext>;
}
