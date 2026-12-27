import { useEffect, useRef, useState } from 'react';
import { api } from '../api';
import type { Expense } from '../api/types';
import ExpenseForm from '../components/ExpenseForm';
import MonthNav from '../components/MonthNav';
import { errMsg, useLoad } from '../hooks/useLoad';
import { currentMonth, formatDate, monthLabel, monthRange } from '../lib/dates';
import { formatMoney } from '../lib/money';

const PAGE_SIZE = 15;
const MAX_POLLS = 20; // stop re-checking "sorting" rows after ~40 seconds

export default function Expenses() {
  const [month, setMonth] = useState(currentMonth());
  const [allTime, setAllTime] = useState(false);
  const [categoryId, setCategoryId] = useState('');
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState<Expense | 'new' | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  const cats = useLoad(() => api.categories(), []);
  const list = useLoad(
    () =>
      api.expenses({
        ...(allTime ? {} : monthRange(month)),
        categoryId: categoryId ? Number(categoryId) : undefined,
        page,
        size: PAGE_SIZE,
      }),
    [month, allTime, categoryId, page],
  );
  const names = new Map((cats.data ?? []).map((c) => [c.id, c.name]));

  // Expenses without a category are sorted in the background. Re-check until they settle.
  const polls = useRef(0);
  const hasPending = list.data?.items.some((e) => e.categorizationStatus === 'PENDING') ?? false;
  useEffect(() => {
    if (!hasPending) {
      polls.current = 0;
      return;
    }
    if (polls.current >= MAX_POLLS) return;
    const t = setTimeout(() => {
      polls.current += 1;
      list.reload();
    }, 2000);
    return () => clearTimeout(t);
  }, [hasPending, list.data, list.reload]);

  // After deleting the last row on a page, step back one page.
  useEffect(() => {
    if (list.data && list.data.items.length === 0 && page > 0) setPage((p) => p - 1);
  }, [list.data, page]);

  async function remove(e: Expense) {
    if (!window.confirm(`Delete this ${formatMoney(e.amountMinor, e.currency)} expense?`)) return;
    try {
      await api.deleteExpense(e.id);
      setActionError(null);
      list.reload();
    } catch (err) {
      setActionError(errMsg(err));
    }
  }

  function categoryCell(e: Expense) {
    if (e.categoryId !== null) return names.get(e.categoryId) ?? 'Category';
    if (e.categorizationStatus === 'PENDING') {
      return (
        <span>
          <span className="dot" aria-hidden="true" />
          Sorting…
        </span>
      );
    }
    return <span className="muted">Uncategorized</span>;
  }

  const data = list.data;
  return (
    <>
      <div className="toolbar">
        {allTime ? <strong className="month-label">All time</strong> : (
          <MonthNav month={month} onChange={(m) => { setMonth(m); setPage(0); }} />
        )}
        <button type="button" className="link" onClick={() => { setAllTime(!allTime); setPage(0); }}>
          {allTime ? 'Back to a single month' : 'Show all time'}
        </button>
        <label className="field inline">
          Category
          <select value={categoryId} onChange={(e) => { setCategoryId(e.target.value); setPage(0); }}>
            <option value="">All categories</option>
            {(cats.data ?? []).map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </select>
        </label>
        {editing === null && (
          <button type="button" className="btn" onClick={() => setEditing('new')}>
            Add expense
          </button>
        )}
      </div>

      {editing !== null && (
        <ExpenseForm
          key={editing === 'new' ? 'new' : editing.id}
          initial={editing === 'new' ? null : editing}
          categories={cats.data ?? []}
          onCategoriesChanged={cats.reload}
          onCancel={() => setEditing(null)}
          onSaved={() => {
            setEditing(null);
            setPage(0);
            list.reload();
          }}
        />
      )}

      {(list.error || actionError) && (
        <p className="error" role="alert">
          {actionError ?? list.error}
        </p>
      )}

      {list.loading && !data && <p className="muted">Loading…</p>}

      {data && data.items.length === 0 && (
        <p>
          {allTime ? 'No expenses yet.' : `No expenses in ${monthLabel(month)}.`} Use “Add expense” to log one.
        </p>
      )}

      {data && data.items.length > 0 && (
        <div className="ledger" role="table" aria-label="Expenses">
          <div className="ledger-head ledger-grid" role="row">
            <span style={{ gridArea: 'date' }} role="columnheader">Date</span>
            <span style={{ gridArea: 'what' }} role="columnheader">Details</span>
            <span style={{ gridArea: 'cat' }} role="columnheader">Category</span>
            <span style={{ gridArea: 'amount' }} className="num" role="columnheader">Amount</span>
            <span style={{ gridArea: 'actions' }} role="columnheader"><span className="sr-only">Actions</span></span>
          </div>
          {data.items.map((e) => (
            <div key={e.id} className="ledger-row ledger-grid" role="row">
              <span style={{ gridArea: 'date' }} className="muted" role="cell">{formatDate(e.spentAt)}</span>
              <span style={{ gridArea: 'what' }} role="cell">
                <strong>{e.merchant ?? e.description ?? 'Expense'}</strong>
                {e.merchant && e.description && <span className="muted block">{e.description}</span>}
              </span>
              <span style={{ gridArea: 'cat' }} role="cell">{categoryCell(e)}</span>
              <span style={{ gridArea: 'amount' }} className="num strong" role="cell">
                {formatMoney(e.amountMinor, e.currency)}
              </span>
              <span style={{ gridArea: 'actions' }} className="row-actions" role="cell">
                <button type="button" className="link" onClick={() => setEditing(e)}>Edit</button>
                <button type="button" className="link danger" onClick={() => void remove(e)}>Delete</button>
              </span>
            </div>
          ))}
        </div>
      )}

      {data && data.totalPages > 1 && (
        <div className="pager">
          <button type="button" className="btn ghost" disabled={page === 0} onClick={() => setPage(page - 1)}>
            Previous
          </button>
          <span className="muted">
            Page {data.page + 1} of {data.totalPages}, {data.totalElements} expenses
          </span>
          <button type="button" className="btn ghost" disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>
            Next
          </button>
        </div>
      )}
    </>
  );
}
