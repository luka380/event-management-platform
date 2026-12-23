import {useState} from "react";
import {useSearchParams} from "react-router";
import {api} from "../api.ts";
import {useAuth} from "../AuthContext.ts";
import {Button} from "../Components/Button.tsx";
import {ConfirmDialog} from "../Components/ConfirmDialog.tsx";
import {Input, Textarea} from "../Components/Fields.tsx";
import {Form} from "../Components/Form.tsx";
import {PagedList} from "../Components/PagedList.tsx";
import {ReactionButtons} from "../Components/ReactionButtons.tsx";
import {Section} from "../Components/Section.tsx";
import type {Comment, CommentAuthor} from "../models.ts";
import {useLanguage} from "../i18n/LanguageContext.ts";

/** Anybody can write any name, so the mark shows whose comments come from an account. */
const MARKS: Record<CommentAuthor, string> = {
    ORGANIZER: "bg-indigo-700 text-white",
    STAFF: "bg-indigo-100 text-indigo-900",
    GUEST: "bg-gray-100 text-gray-700",
};

export function Comments({eventId, canDelete}: { eventId: number; canDelete: boolean }) {
    const {user} = useAuth();
    const {t, formatDateTime} = useLanguage();
    const [, setParams] = useSearchParams();
    const [deleting, setDeleting] = useState<Comment>();
    /** Raised when the list has changed. */
    const [version, setVersion] = useState(0);

    return (
        <Section title={t.comments} part>
            <CommentForm eventId={eventId} onAdded={() => {
                // The new comment is at the top of the first page.
                setParams({}, {replace: true});
                setVersion(version + 1);
            }}/>
            <div className="mt-6">
                <PagedList<Comment> version={`${version} for ${user?.id}`} path={`events/${eventId}/comments`} size={10}
                                    empty={t.noComments}>
                    {(comments) => (
                        <ul className="divide-y divide-gray-200">
                            {comments.map((comment) => (
                                <li key={comment.id} className="py-4 first:pt-0">
                                    <p className="text-sm">
                                        {/* Keeps invisible characters in the name from turning the mark around. */}
                                        <bdi className="font-bold wrap-anywhere text-gray-900">{comment.authorName}</bdi>{" "}
                                        <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${MARKS[comment.authorType]}`}>
                                            {t.commentAuthors[comment.authorType]}
                                        </span>{" "}
                                        <span className="text-gray-600">{formatDateTime(comment.createdAt)}</span>
                                    </p>
                                    <p className="my-2 wrap-anywhere whitespace-pre-line">{comment.text}</p>
                                    <div className="flex flex-wrap items-center gap-2">
                                        <ReactionButtons path={`comments/${comment.id}/reaction`} counts={comment}
                                                         mine={comment.myReaction}/>
                                        {canDelete && <Button variant="danger" onClick={() => setDeleting(comment)}>{t.remove}</Button>}
                                    </div>
                                </li>
                            ))}
                        </ul>
                    )}
                </PagedList>
            </div>
            {deleting && (
                <ConfirmDialog
                    title={t.deleteCommentTitle}
                    text={t.deleteCommentText(deleting.authorName)}
                    confirmLabel={t.deleteComment}
                    onClose={() => setDeleting(undefined)}
                    onConfirm={async () => {
                        await api(`comments/${deleting.id}`, "DELETE");
                        setDeleting(undefined);
                        setVersion(version + 1);
                    }}
                />
            )}
        </Section>
    );
}

function CommentForm({eventId, onAdded}: { eventId: number; onAdded: () => void }) {
    const {user} = useAuth();
    const {t} = useLanguage();
    const [authorName, setAuthorName] = useState("");
    const [text, setText] = useState("");

    async function add() {
        await api(`events/${eventId}/comments`, "POST", user ? {text} : {authorName, text});
        setText("");
        onAdded();
    }

    return (
        <Form submitLabel={t.postComment} onSubmit={add}>
            {!user && (
                <Input label={t.yourName} autoComplete="given-name" required maxLength={100}
                       value={authorName} onChange={(e) => setAuthorName(e.target.value)}/>
            )}
            <Textarea label={t.comment} required maxLength={2000} rows={3}
                      value={text} onChange={(e) => setText(e.target.value)}/>
        </Form>
    );
}
