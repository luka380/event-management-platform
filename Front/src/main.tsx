import {StrictMode} from "react";
import {createRoot} from "react-dom/client";
import {BrowserRouter} from "react-router";
import "./index.css";
import App from "./App.tsx";
import {AuthProvider} from "./AuthProvider.tsx";

const root = document.getElementById("root");
if (!root) throw new Error("index.html has no root element");

createRoot(root).render(
    <StrictMode>
        <BrowserRouter>
            <AuthProvider>
                <App/>
            </AuthProvider>
        </BrowserRouter>
    </StrictMode>,
);
