import {useState} from "react";
import {api} from "../api.ts";
import {Input} from "../Components/Fields.tsx";
import {Form} from "../Components/Form.tsx";
import {Section} from "../Components/Section.tsx";
import type {EventDetails} from "../models.ts";

export function SignUpBox({event, capacity, onSignedUp}: {
    event: EventDetails;
    capacity: number;
    onSignedUp: () => void;
}) {
    const [email, setEmail] = useState("");
    const [signedUp, setSignedUp] = useState("");

    async function signUp() {
        await api(`events/${event.id}/rsvps`, "POST", {email: email.trim()});
        setSignedUp(email.trim());
        setEmail("");
        onSignedUp();
    }

    return (
        <Section title="Prijava za događaj" part>
            <p className="mb-3 text-sm">Prijavljeno: <b>{event.signUps} od {capacity}</b></p>
            {signedUp && (
                <p role="status" className="mb-3 rounded-lg bg-green-50 px-3 py-2 text-sm wrap-anywhere text-green-800">
                    Prijavljeni ste kao {signedUp}.
                </p>
            )}
            {event.started ? <p className="text-sm text-gray-600">Događaj je počeo, prijave su zatvorene.</p>
                : event.signUps >= capacity ? <p className="text-sm text-gray-600">Sva mesta su popunjena.</p>
                    : (
                        <Form submitLabel="Prijavi me" onSubmit={signUp}>
                            <Input label="Vaš email" type="email" autoComplete="email" required maxLength={255}
                                   hint="Vidi ga samo organizator." value={email}
                                   onChange={(e) => setEmail(e.target.value)}/>
                        </Form>
                    )}
        </Section>
    );
}
