import {useCallback, useEffect, useState} from "react";
import {ApiError} from "./api.ts";

interface Result<T> {
    key: string;
    data?: T;
    error?: ApiError;
}

/**
 * Loads data and loads it again when the key changes or reload is called. While that happens the previous data
 * stays available, so lists do not flicker.
 *
 * @param key names what is loaded; the loader may only depend on what is part of it
 */
export function useData<T>(key: string, load: () => Promise<T>) {
    const [version, setVersion] = useState(0);
    const [result, setResult] = useState<Result<T>>();
    const currentKey = `${key}#${version}`;

    useEffect(() => {
        let outdated = false;
        load().then(
            (data) => !outdated && setResult({key: currentKey, data}),
            (error: unknown) => !outdated && setResult({key: currentKey, error: toApiError(error)}),
        );
        return () => {
            outdated = true;
        };
        // eslint-disable-next-line react-hooks/exhaustive-deps -- the key stands for everything the loader uses
    }, [currentKey]);

    const reload = useCallback(() => setVersion((previous) => previous + 1), []);
    return {
        data: result?.data,
        error: result?.key === currentKey ? result.error : undefined,
        loading: result?.key !== currentKey,
        reload,
    };
}

export function toApiError(error: unknown): ApiError {
    return error instanceof ApiError ? error : new ApiError("UNEXPECTED");
}
