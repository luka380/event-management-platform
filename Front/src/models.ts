export type UserType = "ANONYMOUS" | "EVENT_CREATOR" | "ADMIN";
export type UserStatus = "ACTIVE" | "INACTIVE";
export type Reaction = "NO_ACTION" | "LIKE" | "DISLIKE";

export interface User {
    id: number;
    email: string;
    firstName: string;
    lastName: string;
    userType: UserType;
    userStatus: UserStatus;
}

export interface Category {
    id: number;
    name: string;
    description: string;
}

export interface EventSummary {
    id: number;
    title: string;
    description: string;
    createdAt: string;
    /** Local time at the venue, without a time zone. */
    startsAt: string;
    location: string;
    /** Null when the event does not take sign-ups. */
    maxCapacity: number | null;
    author: { id: number; firstName: string; lastName: string };
    category: Category;
    tags: string[];
}

export interface EventStats {
    views: number;
    likes: number;
    dislikes: number;
}

export interface EventDetails extends EventSummary {
    stats: EventStats;
    signUps: number;
    started: boolean;
    myReaction: Reaction;
}

export interface RankedEvent {
    event: EventSummary;
    count: number;
}

/** Who wrote a comment: the author of the event, somebody else with an account, or anybody at all. */
export type CommentAuthor = "ORGANIZER" | "STAFF" | "GUEST";

export interface Comment {
    id: number;
    authorName: string;
    authorType: CommentAuthor;
    text: string;
    createdAt: string;
    likes: number;
    dislikes: number;
    myReaction: Reaction;
}

export interface SignUp {
    email: string;
    createdAt: string;
}

export interface Page<T> {
    items: T[];
    total: number;
    page: number;
    size: number;
}

export function fullName(person: { firstName: string; lastName: string }): string {
    return `${person.firstName} ${person.lastName}`;
}
