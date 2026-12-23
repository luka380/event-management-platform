import {useState} from "react";
import {api} from "../api.ts";
import {useAuth} from "../AuthContext.ts";
import {Button} from "../Components/Button.tsx";
import {ConfirmDialog} from "../Components/ConfirmDialog.tsx";
import {Input, Textarea} from "../Components/Fields.tsx";
import {Form} from "../Components/Form.tsx";
import {PagedList} from "../Components/PagedList.tsx";
import {ReactionButtons} from "../Components/ReactionButtons.tsx";
import {Section} from "../Components/Section.tsx";
import type {Comment} from "../models.ts";
import {formatDateTime} from "../texts.ts";

export function Comments({eventId, canDelete}: { eventId: number; canDelete: boolean }) {
    /** Raised after every new comment, which takes the list back to its first page. */
    const [added, setAdded] = useState(0);
    const [deleting, setDeleting] = useState<Comment>();
    const [deleted, setDeleted] = useState(0);

    return (
        <Section title="Komentari" part>
            <CommentForm eventId={eventId} onAdded={() => setAdded(added + 1)}/>
            <div className="mt-6">
                <PagedList<Comment> key={added} version={deleted} path={`events/${eventId}/comments`} size={10}
                                    empty="Još nema komentara.">
                    {(comments) => (
                        <ul className="divide-y divide-gray-200">
                            {comments.map((comment) => (
                                <li key={comment.id} className="py-4 first:pt-0">
                                    <p className="text-sm">
                                        <b className="wrap-anywhere text-gray-900">{comment.authorName}</b>{" "}
                                        <span className="text-gray-600">{formatDateTime(comment.createdAt)}</span>
                                    </p>
                                    <p className="my-2 wrap-anywhere whitespace-pre-line">{comment.text}</p>
                                    <div className="flex flex-wrap items-center gap-2">
                                        <ReactionButtons path={`comments/${comment.id}/reaction`} counts={comment}
                                                         mine={comment.myReaction}/>
                                        {canDelete && <Button variant="danger" onClick={() => setDeleting(comment)}>Obriši</Button>}
                                    </div>
                                </li>
                            ))}
                        </ul>
                    )}
                </PagedList>
            </div>
            {deleting && (
                <ConfirmDialog
                    title="Brisanje komentara"
                    text={`Komentar koji je napisao/la ${deleting.authorName} biće trajno obrisan.`}
                    confirmLabel="Obriši komentar"
                    onClose={() => setDeleting(undefined)}
                    onConfirm={async () => {
                        await api(`comments/${deleting.id}`, "DELETE");
                        setDeleting(undefined);
                        setDeleted(deleted + 1);
                    }}
                />
            )}
        </Section>
    );
}

function CommentForm({eventId, onAdded}: { eventId: number; onAdded: () => void }) {
    const {user} = useAuth();
    const [authorName, setAuthorName] = useState("");
    const [text, setText] = useState("");

    async function add() {
        await api(`events/${eventId}/comments`, "POST", user ? {text} : {authorName, text});
        setText("");
        onAdded();
    }

    return (
        <Form submitLabel="Objavi komentar" onSubmit={add}>
            {!user && (
                <Input label="Vaše ime" autoComplete="given-name" required maxLength={100}
                       value={authorName} onChange={(e) => setAuthorName(e.target.value)}/>
            )}
            <Textarea label="Komentar" required maxLength={2000} rows={3}
                      value={text} onChange={(e) => setText(e.target.value)}/>
        </Form>
    );
}
