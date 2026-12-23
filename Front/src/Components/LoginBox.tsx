import {useState} from "react";
import {useNavigate} from "react-router";
import type {ApiError} from "../api.ts";
import {useAuth} from "../AuthContext.ts";
import {errorText} from "../i18n/errorText.ts";
import {fullName} from "../models.ts";
import {toApiError} from "../useData.ts";
import {Button} from "./Button.tsx";
import {Input} from "./Fields.tsx";
import {Form} from "./Form.tsx";
import {Modal} from "./Modal.tsx";
import {useLanguage} from "../i18n/LanguageContext.ts";

export function LoginBox() {
    const {user, logout} = useAuth();
    const {t} = useLanguage();
    const navigate = useNavigate();
    const [open, setOpen] = useState(false);
    const [error, setError] = useState<ApiError>();

    if (!user) {
        return (
            <>
                <Button variant="primary" onClick={() => setOpen(true)}>{t.logIn}</Button>
                {open && <LoginDialog onClose={() => setOpen(false)}/>}
            </>
        );
    }

    async function handleLogout() {
        setError(undefined);
        try {
            await logout();
            await navigate("/");
        } catch (failure) {
            setError(toApiError(failure));
        }
    }

    return (
        <div className="flex flex-wrap items-center justify-end gap-3 text-sm">
            {error && <span role="alert" className="text-red-700">{errorText(error, t)}</span>}
            <span className="text-right leading-tight">
                <span className="block font-medium text-gray-900">{fullName(user)}</span>
                <span className="block text-xs text-gray-600">{t.userTypes[user.userType]}</span>
            </span>
            <Button onClick={handleLogout}>{t.logOut}</Button>
        </div>
    );
}

function LoginDialog({onClose}: { onClose: () => void }) {
    const {login} = useAuth();
    const {t} = useLanguage();
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [visible, setVisible] = useState(false);

    return (
        <Modal title={t.logIn} onClose={onClose}>
            <Form submitLabel={t.submitLogin} onSubmit={() => login(email, password)}>
                <Input label={t.email} type="email" autoComplete="username" required maxLength={255}
                       value={email} onChange={(e) => setEmail(e.target.value)}/>
                <Input label={t.password} type={visible ? "text" : "password"} autoComplete="current-password" required
                       value={password} onChange={(e) => setPassword(e.target.value)}/>
                <label className="flex items-center gap-2 text-sm text-gray-700">
                    <input type="checkbox" checked={visible} onChange={(e) => setVisible(e.target.checked)}/>
                    {t.showPassword}
                </label>
            </Form>
        </Modal>
    );
}
