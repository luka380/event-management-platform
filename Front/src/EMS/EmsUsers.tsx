import {useState} from "react";
import {api, ApiError} from "../api.ts";
import {useAuth} from "../AuthContext.ts";
import {Button} from "../Components/Button.tsx";
import {ConfirmDialog} from "../Components/ConfirmDialog.tsx";
import {ErrorMessage} from "../Components/Feedback.tsx";
import {Input, Select} from "../Components/Fields.tsx";
import {Form} from "../Components/Form.tsx";
import {Modal} from "../Components/Modal.tsx";
import {PagedList} from "../Components/PagedList.tsx";
import {Section} from "../Components/Section.tsx";
import type {User} from "../models.ts";
import {fullName, USER_STATUSES, USER_TYPES} from "../texts.ts";
import {toApiError} from "../useData.ts";

export function EmsUsers({currentUserId}: { currentUserId: number }) {
    const [version, setVersion] = useState(0);
    const [editing, setEditing] = useState<User | "new">();
    const [deleting, setDeleting] = useState<User>();
    const [error, setError] = useState<ApiError>();

    function finish() {
        setEditing(undefined);
        setDeleting(undefined);
        setVersion(version + 1);
    }

    async function toggleStatus(user: User) {
        setError(undefined);
        try {
            await api(`users/${user.id}/${user.userStatus === "ACTIVE" ? "deactivate" : "activate"}`, "POST");
            finish();
        } catch (failure) {
            setError(toApiError(failure));
        }
    }

    return (
        <Section title="Korisnici" right={<Button variant="primary" onClick={() => setEditing("new")}>Novi korisnik</Button>}>
            {error && <ErrorMessage error={error}/>}
            <PagedList<User> path="users" size={20} version={version} empty="Nema korisnika.">
                {(users) => (
                    <ul className="divide-y divide-gray-200">
                        {users.map((user) => (
                            <li key={user.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                                <div className="min-w-0">
                                    <p className="font-medium wrap-anywhere text-gray-900">{fullName(user)}</p>
                                    <p className="text-sm wrap-anywhere text-gray-600">{user.email}</p>
                                    <p className="text-xs text-gray-600">
                                        {USER_TYPES[user.userType]} ·{" "}
                                        <span className={user.userStatus === "ACTIVE" ? "text-green-700" : "text-red-700"}>
                                            {USER_STATUSES[user.userStatus]}
                                        </span>
                                    </p>
                                </div>
                                <div className="flex flex-wrap gap-2">
                                    <Button aria-label={`Izmeni: ${user.email}`} onClick={() => setEditing(user)}>Izmeni</Button>
                                    {(user.userType !== "ADMIN" || user.userStatus === "INACTIVE") && (
                                        <Button onClick={() => toggleStatus(user)}
                                                aria-label={`${user.userStatus === "ACTIVE" ? "Deaktiviraj" : "Aktiviraj"}: ${user.email}`}>
                                            {user.userStatus === "ACTIVE" ? "Deaktiviraj" : "Aktiviraj"}
                                        </Button>
                                    )}
                                    {user.id !== currentUserId && (
                                        <Button variant="danger" aria-label={`Obriši: ${user.email}`}
                                                onClick={() => setDeleting(user)}>Obriši</Button>
                                    )}
                                </div>
                            </li>
                        ))}
                    </ul>
                )}
            </PagedList>
            {editing && (
                <UserDialog user={editing === "new" ? undefined : editing} isSelf={editing !== "new" && editing.id === currentUserId}
                            onSaved={finish} onClose={() => setEditing(undefined)}/>
            )}
            {deleting && (
                <ConfirmDialog
                    title="Brisanje korisnika"
                    text={`Nalog ${deleting.email} će biti trajno obrisan.`}
                    confirmLabel="Obriši korisnika"
                    onClose={() => setDeleting(undefined)}
                    onConfirm={async () => {
                        await api(`users/${deleting.id}`, "DELETE");
                        finish();
                    }}
                />
            )}
        </Section>
    );
}

function UserDialog({user, isSelf, onSaved, onClose}: {
    user?: User;
    isSelf: boolean;
    onSaved: () => void;
    onClose: () => void;
}) {
    const {refresh} = useAuth();
    const [fields, setFields] = useState({
        firstName: user?.firstName ?? "",
        lastName: user?.lastName ?? "",
        email: user?.email ?? "",
        userType: user?.userType ?? "EVENT_CREATOR",
        password: "",
        repeated: "",
    });

    function bind(name: keyof typeof fields) {
        return {
            value: fields[name],
            onChange: (change: { target: { value: string } }) => setFields({...fields, [name]: change.target.value}),
        };
    }

    async function save() {
        if (fields.password !== fields.repeated) throw new ApiError("PASSWORDS_DIFFER");
        const {firstName, lastName, email, userType, password} = fields;
        await api(user ? `users/${user.id}` : "users", user ? "PUT" : "POST",
            {firstName, lastName, email: email.trim(), userType, password: password || null});
        onSaved();
        if (isSelf) await refresh();
    }

    return (
        <Modal title={user ? "Izmena korisnika" : "Novi korisnik"} onClose={onClose}>
            <Form submitLabel="Sačuvaj" onSubmit={save}>
                <Input label="Ime" required maxLength={100} autoComplete="off" {...bind("firstName")}/>
                <Input label="Prezime" required maxLength={100} autoComplete="off" {...bind("lastName")}/>
                <Input label="Email" type="email" required maxLength={255} autoComplete="off" {...bind("email")}/>
                {!isSelf && (
                    <Select label="Tip" {...bind("userType")}>
                        <option value="EVENT_CREATOR">{USER_TYPES.EVENT_CREATOR}</option>
                        <option value="ADMIN">{USER_TYPES.ADMIN}</option>
                    </Select>
                )}
                <Input label={user ? "Nova lozinka" : "Lozinka"} type="password" required={!user} minLength={10} maxLength={72}
                       autoComplete="new-password" {...bind("password")}
                       hint={!user ? "Najmanje 10 znakova." : isSelf
                           ? "Ostavite prazno da ostane ista. Posle promene se prijavljujete ponovo."
                           : "Ostavite prazno da ostane ista. Promena odjavljuje korisnika."}/>
                <Input label="Ponovljena lozinka" type="password" required={!user || fields.password !== ""}
                       autoComplete="new-password" {...bind("repeated")}/>
            </Form>
        </Modal>
    );
}
