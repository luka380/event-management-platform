import {Link, NavLink, Route, Routes} from "react-router";
import {useAuth} from "./AuthContext.ts";
import {LoginBox} from "./Components/LoginBox.tsx";
import {Section} from "./Components/Section.tsx";
import {tabClass} from "./Components/styles.ts";
import {EmsArea} from "./EMS/EmsArea.tsx";
import {CategoriesPage} from "./Public/CategoriesPage.tsx";
import {EventPage} from "./Public/EventPage.tsx";
import {HomePage} from "./Public/HomePage.tsx";
import {MostViewedPage} from "./Public/MostViewedPage.tsx";
import {SearchPage} from "./Public/SearchPage.tsx";

export default function App() {
    const {user} = useAuth();
    return (
        <div className="flex min-h-svh flex-col">
            <header className="border-b border-gray-200 bg-white">
                <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-6 gap-y-2 px-4 py-3">
                    <Link to="/" className="text-lg font-bold tracking-tight text-indigo-700">Event Booker</Link>
                    <nav aria-label="Glavni meni" className="order-last flex w-full flex-wrap gap-1 md:order-none md:w-auto">
                        <NavLink end to="/" className={tabClass}>Početna</NavLink>
                        <NavLink to="/most-viewed" className={tabClass}>Najposećeniji</NavLink>
                        <NavLink to="/categories" className={tabClass}>Kategorije</NavLink>
                        <NavLink to="/search" className={tabClass}>Pretraga</NavLink>
                        {user && <NavLink to="/ems" className={tabClass}>Upravljanje</NavLink>}
                    </nav>
                    <div className="ml-auto"><LoginBox/></div>
                </div>
            </header>

            <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-6">
                <Routes>
                    <Route index element={<HomePage/>}/>
                    <Route path="most-viewed" element={<MostViewedPage/>}/>
                    <Route path="categories" element={<CategoriesPage/>}/>
                    <Route path="categories/:categoryId" element={<CategoriesPage/>}/>
                    <Route path="search" element={<SearchPage/>}/>
                    <Route path="events/:eventId" element={<EventPage/>}/>
                    <Route path="ems/*" element={<EmsArea/>}/>
                    <Route path="*" element={<NotFound/>}/>
                </Routes>
            </main>
        </div>
    );
}

function NotFound() {
    return (
        <Section title="Stranica ne postoji">
            <Link to="/" className="text-indigo-700 underline">Nazad na početnu</Link>
        </Section>
    );
}
