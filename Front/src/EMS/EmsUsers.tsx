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
import {fullName, type User} from "../models.ts";
import {toApiError} from "../useData.ts";
import {useLanguage} from "../i18n/LanguageContext.ts";

export function EmsUsers({currentUserId}: { currentUserId: number }) {
    const {t} = useLanguage();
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
        <Section title={t.users} right={<Button variant="primary" onClick={() => setEditing("new")}>{t.newUser}</Button>}>
            {error && <ErrorMessage error={error}/>}
            <PagedList<User> path="users" size={20} version={version} empty={t.noUsers}>
                {(users) => (
                    <ul className="divide-y divide-gray-200">
                        {users.map((user) => (
                            <li key={user.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                                <div className="min-w-0">
                                    <p className="font-medium wrap-anywhere text-gray-900">{fullName(user)}</p>
                                    <p className="text-sm wrap-anywhere text-gray-600">{user.email}</p>
                                    <p className="text-xs text-gray-600">
                                        {t.userTypes[user.userType]} ·{" "}
                                        <span className={user.userStatus === "ACTIVE" ? "text-green-700" : "text-red-700"}>
                                            {t.userStatuses[user.userStatus]}
                                        </span>
                                    </p>
                                </div>
                                <div className="flex flex-wrap gap-2">
                                    <Button aria-label={t.editItem(user.email)} onClick={() => setEditing(user)}>{t.edit}</Button>
                                    {(user.userType !== "ADMIN" || user.userStatus === "INACTIVE") && (
                                        <Button onClick={() => toggleStatus(user)}
                                                aria-label={user.userStatus === "ACTIVE" ? t.deactivateItem(user.email) : t.activateItem(user.email)}>
                                            {user.userStatus === "ACTIVE" ? t.deactivate : t.activate}
                                        </Button>
                                    )}
                                    {user.id !== currentUserId && (
                                        <Button variant="danger" aria-label={t.removeItem(user.email)}
                                                onClick={() => setDeleting(user)}>{t.remove}</Button>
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
                    title={t.deleteUserTitle}
                    text={t.deleteUserText(deleting.email)}
                    confirmLabel={t.deleteUser}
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
    const {t} = useLanguage();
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
        <Modal title={user ? t.editUser : t.newUser} onClose={onClose}>
            <Form submitLabel={t.save} onSubmit={save}>
                <Input label={t.firstName} required maxLength={100} autoComplete="off" {...bind("firstName")}/>
                <Input label={t.lastName} required maxLength={100} autoComplete="off" {...bind("lastName")}/>
                <Input label={t.email} type="email" required maxLength={255} autoComplete="off" {...bind("email")}/>
                {!isSelf && (
                    <Select label={t.role} {...bind("userType")}>
                        <option value="EVENT_CREATOR">{t.userTypes.EVENT_CREATOR}</option>
                        <option value="ADMIN">{t.userTypes.ADMIN}</option>
                    </Select>
                )}
                <Input label={user ? t.newPassword : t.password} type="password" required={!user} minLength={10} maxLength={72}
                       autoComplete="new-password" {...bind("password")}
                       hint={!user ? t.passwordHint : isSelf
                           ? t.ownPasswordHint
                           : t.otherPasswordHint}/>
                <Input label={t.repeatPassword} type="password" required={!user || fields.password !== ""}
                       autoComplete="new-password" {...bind("repeated")}/>
            </Form>
        </Modal>
    );
}
