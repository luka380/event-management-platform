import {Form} from "./Form.tsx";
import {Modal} from "./Modal.tsx";

export function ConfirmDialog({title, text, confirmLabel, onConfirm, onClose}: {
    title: string;
    text: string;
    confirmLabel: string;
    onConfirm: () => Promise<void>;
    onClose: () => void;
}) {
    return (
        <Modal title={title} onClose={onClose}>
            <Form submitLabel={confirmLabel} variant="danger" onSubmit={onConfirm}>
                <p className="wrap-anywhere text-gray-700">{text}</p>
            </Form>
        </Modal>
    );
}
