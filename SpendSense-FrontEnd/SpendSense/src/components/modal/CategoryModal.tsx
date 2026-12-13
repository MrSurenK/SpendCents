import { useEffect, useId, useRef, useState, type FormEvent } from "react";
import Button from "../btn/Button";
import styles from "./CategoryModal.module.css";
import {
  type Categories,
  type TransactionType,
  useAddNewCatMutation,
  useEditCategoryMutation,
  useDeleteCategoryMutation,
} from "../../redux/rtk-queries/transactionService";

type Props = {
  category?: Categories;
  deleteMode?: boolean;
  onClose: () => void;
  onSaved?: (message: string) => void;
};

export default function CategoryModal({ category, deleteMode, onClose, onSaved }: Props) {
  const dialog = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  const nameId = useId();
  const typeId = useId();
  const [name, setName] = useState(category?.name ?? "");
  const [transactionType, setTransactionType] = useState<TransactionType | "">(
    category?.transactionType ?? "",
  );
  const [error, setError] = useState("");
  const [create, creating] = useAddNewCatMutation();
  const [edit, editing] = useEditCategoryMutation();
  const [remove, removing] = useDeleteCategoryMutation();
  const busy = creating.isLoading || editing.isLoading || removing.isLoading;
  const title = deleteMode ? "Delete category" : category ? "Edit category" : "Add category";

  useEffect(() => {
    const element = dialog.current;
    element?.showModal();
    return () => element?.close();
  }, []);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    setError("");
    try {
      if (deleteMode && category) {
        await remove(category.id).unwrap();
        onSaved?.("Category deleted.");
      } else {
        if (!name.trim() || !transactionType) {
          setError("Enter a category name and select a type.");
          return;
        }
        const body = { name: name.trim(), transactionType };
        if (category) {
          await edit({ id: category.id, body }).unwrap();
          onSaved?.("Category updated.");
        } else {
          await create(body).unwrap();
          onSaved?.("Category added.");
        }
      }
      onClose();
    } catch (failure) {
      const data = failure && typeof failure === "object" && "data" in failure
        ? failure.data
        : undefined;
      const message = data && typeof data === "object"
        ? Object.entries(data).find(([key, value]) =>
            ["name", "transactionType", "error", "message"].includes(key) &&
            typeof value === "string",
          )?.[1]
        : undefined;
      setError(message ?? "Couldn’t save this category change. Please try again.");
    }
  }

  return (
    <dialog
      ref={dialog}
      className={styles.modal}
      aria-labelledby={titleId}
      onCancel={(event) => {
        event.preventDefault();
        if (!busy) onClose();
      }}
    >
      <h2 id={titleId}>{title}</h2>
      <form onSubmit={submit}>
        {deleteMode ? (
          <p><strong>{category?.name}</strong> will be removed from category pickers. Existing transactions will keep this category.</p>
        ) : (
          <>
            <label htmlFor={nameId}>Category name</label>
            <input id={nameId} value={name} maxLength={255} required
              onChange={(event) => setName(event.target.value)} />
            <label htmlFor={typeId}>Type</label>
            <select id={typeId} value={transactionType} required
              onChange={(event) => setTransactionType(event.target.value as TransactionType | "")}>
              <option value="">Select a type</option>
              <option value="expense">Expense</option>
              <option value="income">Income</option>
            </select>
            {category && transactionType !== category.transactionType && (
              <p>Changing the type also changes how existing transactions in this category are reported.</p>
            )}
          </>
        )}
        {error && <p className={styles.error} role="alert">{error}</p>}
        <div className={styles.actions}>
          <Button type="button" size="sm" variant="btn-secondary" text="Cancel" disabled={busy} onClick={onClose} />
          <Button type="submit" size="sm" text={busy ? "Working…" : deleteMode ? "Delete category" : "Save category"}
            disabled={busy} className={deleteMode ? styles.danger : undefined} />
        </div>
      </form>
    </dialog>
  );
}
