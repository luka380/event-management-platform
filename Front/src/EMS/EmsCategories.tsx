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
import {useLanguage} from "../i18n/LanguageContext.ts";

export function EmsCategories() {
    const {t} = useLanguage();
    const [version, setVersion] = useState(0);
    const [editing, setEditing] = useState<Category | "new">();
    const [deleting, setDeleting] = useState<Category>();

    function finish() {
        setEditing(undefined);
        setDeleting(undefined);
        setVersion(version + 1);
    }

    return (
        <Section title={t.categories} right={<Button variant="primary" onClick={() => setEditing("new")}>{t.newCategory}</Button>}>
            <PagedList<Category> path="categories" size={20} version={version} empty={t.noCategories}>
                {(categories) => (
                    <ul className="divide-y divide-gray-200">
                        {categories.map((category) => (
                            <li key={category.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                                <div className="min-w-0">
                                    <p className="font-medium wrap-anywhere text-gray-900">{category.name}</p>
                                    <p className="text-sm wrap-anywhere text-gray-600">{category.description}</p>
                                </div>
                                <div className="flex gap-2">
                                    <Button aria-label={t.editItem(category.name)} onClick={() => setEditing(category)}>{t.edit}</Button>
                                    <Button variant="danger" aria-label={t.removeItem(category.name)}
                                            onClick={() => setDeleting(category)}>{t.remove}</Button>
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
                    title={t.deleteCategoryTitle}
                    text={t.deleteCategoryText(deleting.name)}
                    confirmLabel={t.deleteCategory}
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
    const {t} = useLanguage();
    const [name, setName] = useState(category?.name ?? "");
    const [description, setDescription] = useState(category?.description ?? "");

    async function save() {
        await api(category ? `categories/${category.id}` : "categories", category ? "PUT" : "POST", {name, description});
        onSaved();
    }

    return (
        <Modal title={category ? t.editCategory : t.newCategory} onClose={onClose}>
            <Form submitLabel={t.save} onSubmit={save}>
                <Input label={t.name} required maxLength={100} value={name} onChange={(e) => setName(e.target.value)}/>
                <Textarea label={t.description} required maxLength={1000} rows={3} value={description}
                          onChange={(e) => setDescription(e.target.value)}/>
            </Form>
        </Modal>
    );
}
