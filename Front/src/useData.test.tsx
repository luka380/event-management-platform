import {act, renderHook, waitFor} from "@testing-library/react";
import {expect, it} from "vitest";
import {ApiError} from "./api.ts";
import {useData} from "./useData.ts";

it("ignores an answer that arrives after a newer request", async () => {
    const pending: Record<string, (value: string) => void> = {};
    const load = (key: string) => () => new Promise<string>((resolve) => {
        pending[key] = resolve;
    });
    const {result, rerender} = renderHook(({name}) => useData(name, load(name)), {initialProps: {name: "slow"}});
    rerender({name: "fast"});
    await act(async () => pending.fast("fast answer"));
    await act(async () => pending.slow("slow answer"));
    expect(result.current).toMatchObject({data: "fast answer", loading: false});
});

it("reports an error and recovers when loading again", async () => {
    let fail = true;
    const {result} = renderHook(() => useData("key", async () => {
        if (fail) throw new ApiError("UNAVAILABLE");
        return "data";
    }));
    await waitFor(() => expect(result.current.error?.code).toBe("UNAVAILABLE"));
    fail = false;
    act(() => result.current.reload());
    expect(result.current.error).toBeUndefined();
    await waitFor(() => expect(result.current.data).toBe("data"));
});
