import {Navigate, NavLink, Route, Routes} from "react-router";
import {useAuth} from "../AuthContext.ts";
import {Section} from "../Components/Section.tsx";
import {tabClass} from "../Components/styles.ts";
import {EmsCategories} from "./EmsCategories.tsx";
import {EmsEvents} from "./EmsEvents.tsx";
import {EmsUsers} from "./EmsUsers.tsx";
import {EditEventPage, NewEventPage} from "./EventForm.tsx";
import {SignUpsPage} from "./SignUpsPage.tsx";

/** Hides what the user may not do. The server checks every request again. */
export function EmsArea() {
    const {user} = useAuth();
    if (!user) return <Section title="Upravljanje">Prijavite se da biste upravljali događajima.</Section>;
    const isAdmin = user.userType === "ADMIN";

    return (
        <div className="grid gap-6">
            <nav aria-label="Upravljanje" className="flex flex-wrap gap-1">
                <NavLink to="/ems/events" className={tabClass}>Događaji</NavLink>
                <NavLink to="/ems/categories" className={tabClass}>Kategorije</NavLink>
                {isAdmin && <NavLink to="/ems/users" className={tabClass}>Korisnici</NavLink>}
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
