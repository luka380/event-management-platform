import {useState} from "react";
import {api} from "../api.ts";
import {Input} from "../Components/Fields.tsx";
import {Form} from "../Components/Form.tsx";
import {Section} from "../Components/Section.tsx";
import type {EventDetails} from "../models.ts";
import {useLanguage} from "../i18n/LanguageContext.ts";

export function SignUpBox({event, capacity, onSignedUp}: {
    event: EventDetails;
    capacity: number;
    onSignedUp: () => void;
}) {
    const {t} = useLanguage();
    const [email, setEmail] = useState("");
    const [signedUp, setSignedUp] = useState("");

    async function signUp() {
        await api(`events/${event.id}/rsvps`, "POST", {email: email.trim()});
        setSignedUp(email.trim());
        setEmail("");
        onSignedUp();
    }

    return (
        <Section title={t.signUpTitle} part>
            <p className="mb-3 text-sm">{t.signedUpCount} <b>{t.countOf(event.signUps, capacity)}</b></p>
            {signedUp && (
                <p role="status" className="mb-3 rounded-lg bg-green-50 px-3 py-2 text-sm wrap-anywhere text-green-800">
                    {t.signedUpAs(signedUp)}
                </p>
            )}
            {event.started ? <p className="text-sm text-gray-600">{t.signUpClosed}</p>
                : event.signUps >= capacity ? <p className="text-sm text-gray-600">{t.signUpFull}</p>
                    : (
                        <Form submitLabel={t.signMeUp} onSubmit={signUp}>
                            <Input label={t.yourEmail} type="email" autoComplete="email" required maxLength={255}
                                   hint={t.onlyOrganizerSees} value={email}
                                   onChange={(e) => setEmail(e.target.value)}/>
                        </Form>
                    )}
        </Section>
    );
}
