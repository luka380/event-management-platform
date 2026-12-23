import {useLayoutEffect, useRef} from "react";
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
    useScrollPosition();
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

/** How long a page can take to load before going back no longer returns to the old place. */
const RESTORE_LIMIT_MS = 5000;

/**
 * Opens a new page at its beginning, and returns to the old place when somebody goes back. The browser does the latter
 * too early, when the lists of the page are still loading.
 */
function useScrollPosition() {
    const {key, pathname} = useLocation();
    const navigation = useNavigationType();
    const places = useRef(new Map<string, number>());
    const lastPath = useRef(pathname);

    useLayoutEffect(() => {
        const place = navigation === "POP" ? places.current.get(key) : undefined;
        if (navigation !== "POP" && lastPath.current !== pathname) window.scrollTo(0, 0);
        lastPath.current = pathname;

        const remember = () => places.current.set(key, window.scrollY);
        if (navigation !== "POP") remember();
        window.addEventListener("scroll", remember);
        const stopRestoring = place ? scrollWhenPossible(place) : undefined;
        return () => {
            window.removeEventListener("scroll", remember);
            stopRestoring?.();
        };
    }, [key, pathname, navigation]);
}

/** Scrolls as soon as the page is long enough, unless the visitor starts to use it before that. */
function scrollWhenPossible(place: number): () => void {
    const observer = new ResizeObserver(() => {
        window.scrollTo(0, place);
        if (window.scrollY >= place - 1) stop();
    });
    const timer = setTimeout(stop, RESTORE_LIMIT_MS);
    const actions = ["wheel", "touchstart", "pointerdown", "keydown"];

    function stop() {
        observer.disconnect();
        clearTimeout(timer);
        for (const action of actions) window.removeEventListener(action, stop);
    }

    for (const action of actions) window.addEventListener(action, stop, {passive: true});
    observer.observe(document.body);
    return stop;
}

function NotFound() {
    const {t} = useLanguage();
    return (
        <Section title={t.pageNotFound}>
            <Link to="/" className="text-indigo-700 underline">{t.backHome}</Link>
        </Section>
    );
}
