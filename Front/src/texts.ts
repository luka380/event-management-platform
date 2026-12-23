import type {ApiError} from "./api.ts";
import type {UserStatus, UserType} from "./models.ts";

const ERRORS: Record<string, string> = {
    NETWORK: "Server nije dostupan. Proverite vezu i pokušajte ponovo.",
    UNAVAILABLE: "Usluga trenutno nije dostupna. Pokušajte ponovo za nekoliko minuta.",
    VALIDATION_FAILED: "Neka polja nisu ispravno popunjena",
    MALFORMED_REQUEST: "Uneti podaci nisu u ispravnom obliku.",
    UNAUTHENTICATED: "Prijavite se da biste nastavili.",
    BAD_CREDENTIALS: "Pogrešan email ili lozinka.",
    ACCOUNT_INACTIVE: "Nalog je deaktiviran. Obratite se administratoru.",
    FORBIDDEN: "Nemate dozvolu za ovu radnju.",
    NOT_FOUND: "Traženi sadržaj ne postoji.",
    EMAIL_TAKEN: "Već postoji nalog sa ovom email adresom.",
    CATEGORY_NAME_TAKEN: "Već postoji kategorija sa ovim nazivom.",
    CATEGORY_IN_USE: "Kategorija ima događaje, pa ne može da se obriše.",
    USER_HAS_EVENTS: "Korisnik ima događaje, pa ne može da se obriše. Možete da ga deaktivirate.",
    OWN_ACCOUNT: "Ne možete da obrišete, deaktivirate ili promenite tip sopstvenog naloga.",
    ADMIN_ACCOUNT: "Administrator ne može da se deaktivira. Najpre mu promenite tip.",
    START_IN_PAST: "Početak događaja mora biti u budućnosti.",
    CAPACITY_TOO_LOW: "Već je prijavljeno više ljudi od novog kapaciteta.",
    SIGN_UP_NOT_OFFERED: "Za ovaj događaj se ne prijavljuje.",
    EVENT_STARTED: "Događaj je već počeo.",
    EVENT_FULL: "Sva mesta su popunjena.",
    ALREADY_SIGNED_UP: "Ova email adresa je već prijavljena.",
    CONFLICT: "Podaci su u međuvremenu promenjeni. Osvežite stranicu.",
    PASSWORDS_DIFFER: "Lozinke se ne poklapaju.",
    TOO_MANY_ATTEMPTS: "Previše pokušaja prijave. Pokušajte ponovo za 15 minuta.",
};

const FIELDS: Record<string, string> = {
    title: "naslov",
    description: "opis",
    startsAt: "početak",
    location: "lokacija",
    categoryId: "kategorija",
    maxCapacity: "kapacitet",
    tags: "tagovi",
    name: "naziv",
    email: "email",
    password: "lozinka",
    firstName: "ime",
    lastName: "prezime",
    authorName: "ime",
    text: "komentar",
};

export function errorText(error: ApiError): string {
    const text = ERRORS[error.code] ?? "Došlo je do greške. Pokušajte ponovo.";
    if (error.code !== "VALIDATION_FAILED") return text;
    const fields = Object.keys(error.fields).map((field) => FIELDS[field] ?? field);
    return fields.length > 0 ? `${text}: ${fields.join(", ")}.` : `${text}.`;
}

export const USER_TYPES: Record<UserType, string> = {
    ANONYMOUS: "Posetilac",
    EVENT_CREATOR: "Organizator",
    ADMIN: "Administrator",
};

export const USER_STATUSES: Record<UserStatus, string> = {ACTIVE: "Aktivan", INACTIVE: "Neaktivan"};

const DATE_TIME = new Intl.DateTimeFormat("sr-Latn-RS", {dateStyle: "medium", timeStyle: "short"});

export function formatDateTime(value: string): string {
    return DATE_TIME.format(new Date(value));
}

export function fullName(person: { firstName: string; lastName: string }): string {
    return `${person.firstName} ${person.lastName}`;
}
