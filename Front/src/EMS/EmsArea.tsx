import {Navigate, NavLink, Route, Routes} from "react-router";
import {useAuth} from "../AuthContext.ts";
import {Section} from "../Components/Section.tsx";
import {tabClass} from "../Components/styles.ts";
import {EmsCategories} from "./EmsCategories.tsx";
import {EmsEvents} from "./EmsEvents.tsx";
import {EmsUsers} from "./EmsUsers.tsx";
import {EditEventPage, NewEventPage} from "./EventForm.tsx";
import {SignUpsPage} from "./SignUpsPage.tsx";
import {useLanguage} from "../i18n/LanguageContext.ts";

/** Hides what the user may not do. The server checks every request again. */
export function EmsArea() {
    const {user} = useAuth();
    const {t} = useLanguage();
    if (!user) return <Section title={t.manage}>{t.logInToManage}</Section>;
    const isAdmin = user.userType === "ADMIN";

    return (
        <div className="grid gap-6">
            <nav aria-label={t.manage} className="flex flex-wrap gap-1">
                <NavLink to="/ems/events" className={tabClass}>{t.events}</NavLink>
                <NavLink to="/ems/categories" className={tabClass}>{t.categories}</NavLink>
                {isAdmin && <NavLink to="/ems/users" className={tabClass}>{t.users}</NavLink>}
            </nav>
            <Routes>
                <Route path="events" element={<EmsEvents user={user}/>}/>
                <Route path="events/new" element={<NewEventPage/>}/>
                <Route path="events/:eventId/edit" element={<EditEventPage/>}/>
                <Route path="events/:eventId/sign-ups" element={<SignUpsPage/>}/>
                <Route path="categories" element={<EmsCategories/>}/>
                {isAdmin && <Route path="users" element={<EmsUsers currentUserId={user.id}/>}/>}
                <Route path="*" element={<Navigate to="/ems/events" replace/>}/>
            </Routes>
        </div>
    );
}
