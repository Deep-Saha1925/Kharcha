import { useState, type FormEvent } from 'react';
import { api } from '../api';
import type { Category, Expense } from '../api/types';
import { errMsg } from '../hooks/useLoad';
import { fromLocalInput, toLocalInput } from '../lib/dates';
import { toMajorString, toMinor } from '../lib/money';

interface Props {
  initial: Expense | null;
  categories: Category[];
  onSaved: () => void;
  onCancel: () => void;
  onCategoriesChanged: () => void;
}

export default function ExpenseForm({ initial, categories, onSaved, onCancel, onCategoriesChanged }: Props) {
  const [amount, setAmount] = useState(initial ? toMajorString(initial.amountMinor) : '');
  const [currency, setCurrency] = useState(initial?.currency ?? 'INR');
  const [categoryId, setCategoryId] = useState(initial?.categoryId?.toString() ?? '');
  const [merchant, setMerchant] = useState(initial?.merchant ?? '');
  const [description, setDescription] = useState(initial?.description ?? '');
  const [spentAt, setSpentAt] = useState(toLocalInput(initial?.spentAt ?? new Date().toISOString()));
  const [newCategory, setNewCategory] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function addCategory() {
    const name = (newCategory ?? '').trim();
    if (!name) return;
    try {
      const created = await api.createCategory(name);
      onCategoriesChanged();
      setCategoryId(String(created.id));
      setNewCategory(null);
      setError(null);
    } catch (err) {
      setError(errMsg(err));
    }
  }

  async function submit(e: FormEvent) {
    e.preventDefault();
    const minor = toMinor(amount);
    if (minor === null) {
      setError('Enter an amount like 450 or 450.50.');
      return;
    }
    setBusy(true);
    setError(null);
    try {
      const input = {
        amountMinor: minor,
        currency,
        categoryId: categoryId ? Number(categoryId) : null,
        merchant: merchant.trim() || null,
        description: description.trim() || null,
        spentAt: fromLocalInput(spentAt),
      };
      if (initial) await api.updateExpense(initial.id, input);
      else await api.createExpense(input);
      onSaved();
    } catch (err) {
      setError(errMsg(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <form className="panel stack" onSubmit={submit}>
      <h2>{initial ? 'Edit expense' : 'Add expense'}</h2>
      <div className="fields">
        <label className="field">
          Amount
          <input inputMode="decimal" required placeholder="450.00" value={amount} onChange={(e) => setAmount(e.target.value)} />
        </label>
        <label className="field">
          Currency
          <select value={currency} onChange={(e) => setCurrency(e.target.value)}>
            {['INR', 'USD', 'EUR', 'GBP'].map((c) => (
              <option key={c}>{c}</option>
            ))}
          </select>
        </label>
        <label className="field">
          Merchant
          <input maxLength={120} placeholder="Swiggy, Uber, Apollo Pharmacy" value={merchant} onChange={(e) => setMerchant(e.target.value)} />
        </label>
        <label className="field">
          Note
          <input maxLength={500} placeholder="Optional" value={description} onChange={(e) => setDescription(e.target.value)} />
        </label>
        <label className="field">
          When
          <input type="datetime-local" required value={spentAt} onChange={(e) => setSpentAt(e.target.value)} />
        </label>
        <div className="field">
          <label htmlFor="expense-category">Category</label>
          <select id="expense-category" value={categoryId} onChange={(e) => setCategoryId(e.target.value)}>
            <option value="">Choose for me</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
          {newCategory === null ? (
            <button type="button" className="link left" onClick={() => setNewCategory('')}>
              New category
            </button>
          ) : (
            <span className="inline-add">
              <input
                autoFocus
                maxLength={50}
                aria-label="New category name"
                value={newCategory}
                onChange={(e) => setNewCategory(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') {
                    e.preventDefault();
                    void addCategory();
                  }
                }}
              />
              <button type="button" className="btn ghost" onClick={() => void addCategory()}>
                Add
              </button>
              <button type="button" className="link" onClick={() => setNewCategory(null)}>
                Cancel
              </button>
            </span>
          )}
        </div>
      </div>
      <p className="hint">
        Leave the category on “Choose for me” and Kharcha sorts it using the merchant and note.
      </p>
      {error && (
        <p className="error" role="alert">
          {error}
        </p>
      )}
      <div className="actions">
        <button type="submit" className="btn" disabled={busy}>
          {busy ? 'Saving…' : initial ? 'Save changes' : 'Save expense'}
        </button>
        <button type="button" className="btn ghost" onClick={onCancel}>
          Cancel
        </button>
      </div>
    </form>
  );
}
