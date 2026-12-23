import {useState} from "react";
import {api} from "../api.ts";
import {Button} from "../Components/Button.tsx";
import {ConfirmDialog} from "../Components/ConfirmDialog.tsx";
import {Input, Textarea} from "../Components/Fields.tsx";
import {Form} from "../Components/Form.tsx";
import {Modal} from "../Components/Modal.tsx";
import {PagedList} from "../Components/PagedList.tsx";
import {Section} from "../Components/Section.tsx";
import type {Category} from "../models.ts";

export function EmsCategories() {
    const [version, setVersion] = useState(0);
    const [editing, setEditing] = useState<Category | "new">();
    const [deleting, setDeleting] = useState<Category>();

    function finish() {
        setEditing(undefined);
        setDeleting(undefined);
        setVersion(version + 1);
    }

    return (
        <Section title="Kategorije" right={<Button variant="primary" onClick={() => setEditing("new")}>Nova kategorija</Button>}>
            <PagedList<Category> path="categories" size={20} version={version} empty="Još nema kategorija.">
                {(categories) => (
                    <ul className="divide-y divide-gray-200">
                        {categories.map((category) => (
                            <li key={category.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                                <div className="min-w-0">
                                    <p className="font-medium wrap-anywhere text-gray-900">{category.name}</p>
                                    <p className="text-sm wrap-anywhere text-gray-600">{category.description}</p>
                                </div>
                                <div className="flex gap-2">
                                    <Button aria-label={`Izmeni: ${category.name}`} onClick={() => setEditing(category)}>Izmeni</Button>
                                    <Button variant="danger" aria-label={`Obriši: ${category.name}`}
                                            onClick={() => setDeleting(category)}>Obriši</Button>
                                </div>
                            </li>
                        ))}
                    </ul>
                )}
            </PagedList>
            {editing && (
                <CategoryDialog category={editing === "new" ? undefined : editing} onSaved={finish}
                                onClose={() => setEditing(undefined)}/>
            )}
            {deleting && (
                <ConfirmDialog
                    title="Brisanje kategorije"
                    text={`Kategorija „${deleting.name}“ će biti obrisana.`}
                    confirmLabel="Obriši kategoriju"
                    onClose={() => setDeleting(undefined)}
                    onConfirm={async () => {
                        await api(`categories/${deleting.id}`, "DELETE");
                        finish();
                    }}
                />
            )}
        </Section>
    );
}

function CategoryDialog({category, onSaved, onClose}: { category?: Category; onSaved: () => void; onClose: () => void }) {
    const [name, setName] = useState(category?.name ?? "");
    const [description, setDescription] = useState(category?.description ?? "");

    async function save() {
        await api(category ? `categories/${category.id}` : "categories", category ? "PUT" : "POST", {name, description});
        onSaved();
    }

    return (
        <Modal title={category ? "Izmena kategorije" : "Nova kategorija"} onClose={onClose}>
            <Form submitLabel="Sačuvaj" onSubmit={save}>
                <Input label="Naziv" required maxLength={100} value={name} onChange={(e) => setName(e.target.value)}/>
                <Textarea label="Opis" required maxLength={1000} rows={3} value={description}
                          onChange={(e) => setDescription(e.target.value)}/>
            </Form>
        </Modal>
    );
}
