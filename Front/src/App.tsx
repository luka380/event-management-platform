import {useEffect} from "react";
import {Link, NavLink, Route, Routes, useLocation, useNavigationType} from "react-router";
import {useAuth} from "./AuthContext.ts";
import {LanguageSwitch} from "./Components/LanguageSwitch.tsx";
import {LoginBox} from "./Components/LoginBox.tsx";
import {Section} from "./Components/Section.tsx";
import {tabClass} from "./Components/styles.ts";
import {EmsArea} from "./EMS/EmsArea.tsx";
import {useLanguage} from "./i18n/LanguageContext.ts";
import {CategoriesPage} from "./Public/CategoriesPage.tsx";
import {EventPage} from "./Public/EventPage.tsx";
import {HomePage} from "./Public/HomePage.tsx";
import {MostViewedPage} from "./Public/MostViewedPage.tsx";
import {SearchPage} from "./Public/SearchPage.tsx";

export default function App() {
    const {user} = useAuth();
    const {t} = useLanguage();
    useScrollToTop();
    return (
        <div className="flex min-h-svh flex-col">
            <header className="border-b border-gray-200 bg-white">
                <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-6 gap-y-2 px-4 py-3">
                    <Link to="/" className="text-lg font-bold tracking-tight text-indigo-700">Event Booker</Link>
                    <nav aria-label={t.mainMenu} className="order-last flex w-full flex-wrap gap-1 md:order-none md:w-auto">
                        <NavLink end to="/" className={tabClass}>{t.home}</NavLink>
                        <NavLink to="/most-viewed" className={tabClass}>{t.mostViewed}</NavLink>
                        <NavLink to="/categories" className={tabClass}>{t.categories}</NavLink>
                        <NavLink to="/search" className={tabClass}>{t.search}</NavLink>
                        {user && <NavLink to="/ems" className={tabClass}>{t.manage}</NavLink>}
                    </nav>
                    <div className="ml-auto flex items-center gap-3">
                        <LanguageSwitch/>
                        {/* A new box for every login, so that the dialog does not come back after logging out. */}
                        <LoginBox key={user?.id}/>
                    </div>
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

/** Opens a new page at its beginning. The browser itself restores the place when somebody goes back. */
function useScrollToTop() {
    const {pathname} = useLocation();
    const navigation = useNavigationType();
    useEffect(() => {
        if (navigation !== "POP") window.scrollTo(0, 0);
    }, [pathname, navigation]);
}

function NotFound() {
    const {t} = useLanguage();
    return (
        <Section title={t.pageNotFound}>
            <Link to="/" className="text-indigo-700 underline">{t.backHome}</Link>
        </Section>
    );
}
