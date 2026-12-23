import {StrictMode} from "react";
import {createRoot} from "react-dom/client";
import {BrowserRouter} from "react-router";
import "./index.css";
import App from "./App.tsx";
import {AuthProvider} from "./AuthProvider.tsx";
import {LanguageProvider} from "./i18n/LanguageProvider.tsx";

const root = document.getElementById("root");
if (!root) throw new Error("index.html has no root element");

createRoot(root).render(
    <StrictMode>
        <BrowserRouter>
            <LanguageProvider>
                <AuthProvider>
                    <App/>
                </AuthProvider>
            </LanguageProvider>
        </BrowserRouter>
    </StrictMode>,
);
