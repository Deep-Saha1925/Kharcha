import { useState, type FormEvent } from 'react';
import { api } from '../api';
import BudgetMeter from '../components/BudgetMeter';
import MonthNav from '../components/MonthNav';
import { errMsg, useLoad } from '../hooks/useLoad';
import { browserZone, currentMonth } from '../lib/dates';
import { formatMoney, toMajorString, toMinor } from '../lib/money';

export default function Budgets() {
  const [month, setMonth] = useState(currentMonth());
  const zone = browserZone();
  const status = useLoad(() => api.budgetStatus(month, zone), [month]);
  const cats = useLoad(() => api.categories(), []);
  const names = new Map((cats.data ?? []).map((c) => [c.id, c.name]));

  const [selection, setSelection] = useState('all');
  const [amount, setAmount] = useState('');
  const [editingId, setEditingId] = useState<number | null>(null);
  const [editValue, setEditValue] = useState('');
  const [error, setError] = useState<string | null>(null);

  const budgets = status.data ?? [];
  const hasOverall = budgets.some((b) => b.categoryId === null);
  const options = [
    ...(hasOverall ? [] : [{ value: 'all', label: 'All spending' }]),
    ...(cats.data ?? [])
      .filter((c) => !budgets.some((b) => b.categoryId === c.id))
      .map((c) => ({ value: String(c.id), label: c.name })),
  ];
  const selected = options.find((o) => o.value === selection)?.value ?? options[0]?.value;

  async function create(e: FormEvent) {
    e.preventDefault();
    const minor = toMinor(amount);
    if (minor === null || selected === undefined) {
      setError('Enter a monthly limit like 5000 or 5000.50.');
      return;
    }
    try {
      await api.createBudget(selected === 'all' ? null : Number(selected), minor);
      setAmount('');
      setError(null);
      status.reload();
    } catch (err) {
      setError(errMsg(err));
    }
  }

  async function saveLimit(id: number) {
    const minor = toMinor(editValue);
    if (minor === null) {
      setError('Enter a limit like 5000 or 5000.50.');
      return;
    }
    try {
      await api.updateBudget(id, minor);
      setEditingId(null);
      setError(null);
      status.reload();
    } catch (err) {
      setError(errMsg(err));
    }
  }

  async function remove(id: number, label: string) {
    if (!window.confirm(`Remove the budget for ${label}?`)) return;
    try {
      await api.deleteBudget(id);
      setError(null);
      status.reload();
    } catch (err) {
      setError(errMsg(err));
    }
  }

  return (
    <>
      <div className="toolbar">
        <MonthNav month={month} onChange={setMonth} />
      </div>
      <p className="muted">
        A budget is a monthly limit. Kharcha compares it with what you spent in the month shown.
      </p>

      {(status.error || error) && (
        <p className="error" role="alert">
          {error ?? status.error}
        </p>
      )}

      {options.length > 0 ? (
        <form className="panel stack" onSubmit={create}>
          <h2>Add a budget</h2>
          <div className="fields">
            <label className="field">
              For
              <select value={selected} onChange={(e) => setSelection(e.target.value)}>
                {options.map((o) => (
                  <option key={o.value} value={o.value}>{o.label}</option>
                ))}
              </select>
            </label>
            <label className="field">
              Monthly limit (INR)
              <input inputMode="decimal" required placeholder="5000" value={amount} onChange={(e) => setAmount(e.target.value)} />
            </label>
          </div>
          <div className="actions">
            <button type="submit" className="btn">Add budget</button>
          </div>
        </form>
      ) : (
        <p className="muted">Every category already has a budget.</p>
      )}

      {status.data && budgets.length === 0 && <p>No budgets yet. Add one above.</p>}

      <ul className="plain">
        {budgets.map((b) => {
          const label = b.categoryId === null ? 'All spending' : (names.get(b.categoryId) ?? 'Category');
          return (
            <li key={b.budgetId} className="budget-row">
              <div className="budget-head">
                <h3>{label}</h3>
                {editingId === b.budgetId ? (
                  <span className="inline-add">
                    <input
                      autoFocus
                      inputMode="decimal"
                      aria-label={`New limit for ${label}`}
                      value={editValue}
                      onChange={(e) => setEditValue(e.target.value)}
                      onKeyDown={(e) => { if (e.key === 'Enter') void saveLimit(b.budgetId); }}
                    />
                    <button type="button" className="btn" onClick={() => void saveLimit(b.budgetId)}>Save limit</button>
                    <button type="button" className="link" onClick={() => setEditingId(null)}>Cancel</button>
                  </span>
                ) : (
                  <span className="row-actions">
                    <span className="muted">Limit {formatMoney(b.limitMinor, b.currency)}</span>
                    <button
                      type="button"
                      className="link"
                      onClick={() => { setEditingId(b.budgetId); setEditValue(toMajorString(b.limitMinor)); }}
                    >
                      Change limit
                    </button>
                    <button type="button" className="link danger" onClick={() => void remove(b.budgetId, label)}>
                      Remove
                    </button>
                  </span>
                )}
              </div>
              <BudgetMeter status={b} />
            </li>
          );
        })}
      </ul>
    </>
  );
}
