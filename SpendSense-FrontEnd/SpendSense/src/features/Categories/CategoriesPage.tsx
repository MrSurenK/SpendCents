import { useState } from "react";
import Button from "../../components/btn/Button";
import CategoryModal from "../../components/modal/CategoryModal";
import {
  type Categories,
  useGetCategoriesWithFullResQuery,
} from "../../redux/rtk-queries/transactionService";
import styles from "./CategoriesPage.module.css";

type Editor = { category?: Categories; deleteMode?: boolean };

export default function CategoriesPage() {
  const { data, isLoading, isError, refetch } = useGetCategoriesWithFullResQuery();
  const [editor, setEditor] = useState<Editor | null>(null);
  const [notice, setNotice] = useState("");
  const categories = [...(data?.data ?? [])].sort((a, b) => a.name.localeCompare(b.name));
  const sections = [
    { title: "My categories", system: false, empty: "You haven’t added any categories yet." },
    { title: "System categories", system: true, empty: "No system categories available." },
  ];

  function openEditor(next: Editor) {
    setNotice("");
    setEditor(next);
  }

  return (
    <div className={styles.page}>
      <header className={styles.header}>
        <h1 className="pageTitle">Categories</h1>
        <Button type="button" size="sm" text="Add category" onClick={() => openEditor({})} />
      </header>
      <div role="status">{notice || (isLoading ? "Loading categories…" : "")}</div>
      {isError && (
        <div className={styles.header}>
          <p role="alert">Couldn’t load the latest categories.</p>
          <Button type="button" size="sm" text="Retry" onClick={() => { void refetch(); }} />
        </div>
      )}
      {data && sections.map(({ title, system, empty }) => {
        const items = categories.filter((category) => category.system === system);
        return (
          <section key={title} className={styles.section} aria-label={title}>
            <h2>{title}</h2>
            {system && <p>Included with SpendCents · Read-only</p>}
            {items.length === 0 ? <p>{empty}</p> : (
              <ul className={styles.list}>
                {items.map((category) => (
                  <li key={category.id} className={styles.row}>
                    <div className={styles.details}>
                      <strong>{category.name}</strong>
                      <span className={styles[category.transactionType]}>
                        {category.transactionType === "income" ? "Income" : "Expense"}
                      </span>
                    </div>
                    {!system && (
                      <div className={styles.actions}>
                        <button type="button" aria-label={`Edit ${category.name}`}
                          onClick={() => openEditor({ category })}>Edit</button>
                        <button type="button" aria-label={`Delete ${category.name}`}
                          onClick={() => openEditor({ category, deleteMode: true })}>Delete</button>
                      </div>
                    )}
                  </li>
                ))}
              </ul>
            )}
          </section>
        );
      })}
      {editor && <CategoryModal {...editor} onSaved={setNotice} onClose={() => setEditor(null)} />}
    </div>
  );
}
