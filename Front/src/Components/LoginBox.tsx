import {useState} from "react";
import {useNavigate} from "react-router";
import type {ApiError} from "../api.ts";
import {useAuth} from "../AuthContext.ts";
import {errorText, fullName, USER_TYPES} from "../texts.ts";
import {toApiError} from "../useData.ts";
import {Button} from "./Button.tsx";
import {Input} from "./Fields.tsx";
import {Form} from "./Form.tsx";
import {Modal} from "./Modal.tsx";

export function LoginBox() {
    const {user, logout} = useAuth();
    const navigate = useNavigate();
    const [open, setOpen] = useState(false);
    const [error, setError] = useState<ApiError>();

    if (!user) {
        return (
            <>
                <Button variant="primary" onClick={() => setOpen(true)}>Prijava</Button>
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
            {error && <span role="alert" className="text-red-700">{errorText(error)}</span>}
            <span className="text-right leading-tight">
                <span className="block font-medium text-gray-900">{fullName(user)}</span>
                <span className="block text-xs text-gray-600">{USER_TYPES[user.userType]}</span>
            </span>
            <Button onClick={handleLogout}>Odjava</Button>
        </div>
    );
}

function LoginDialog({onClose}: { onClose: () => void }) {
    const {login} = useAuth();
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [visible, setVisible] = useState(false);

    return (
        <Modal title="Prijava" onClose={onClose}>
            <Form submitLabel="Prijavi se" onSubmit={() => login(email, password)}>
                <Input label="Email" type="email" autoComplete="username" required maxLength={255}
                       value={email} onChange={(e) => setEmail(e.target.value)}/>
                <Input label="Lozinka" type={visible ? "text" : "password"} autoComplete="current-password" required
                       value={password} onChange={(e) => setPassword(e.target.value)}/>
                <label className="flex items-center gap-2 text-sm text-gray-700">
                    <input type="checkbox" checked={visible} onChange={(e) => setVisible(e.target.checked)}/>
                    Prikaži lozinku
                </label>
            </Form>
        </Modal>
    );
}
