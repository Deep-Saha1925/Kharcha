import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api';
import type { Summary } from '../api/types';
import BarChart from '../components/BarChart';
import BudgetMeter from '../components/BudgetMeter';
import MonthNav from '../components/MonthNav';
import { useLoad } from '../hooks/useLoad';
import { browserZone, currentMonth, monthLabel } from '../lib/dates';
import { formatMoney } from '../lib/money';

const CURRENCIES = ['INR', 'USD', 'EUR', 'GBP'];

function changeText(s: Summary): string {
  if (s.previousMonthTotalMinor === 0) return 'Nothing recorded last month to compare with.';
  const pct = s.changePercent ?? 0;
  if (pct === 0) return 'Same as last month.';
  return `${Math.abs(pct)}% ${pct > 0 ? 'more' : 'less'} than last month (${formatMoney(s.previousMonthTotalMinor, s.currency)}).`;
}

export default function Dashboard() {
  const [month, setMonth] = useState(currentMonth());
  const [currency, setCurrency] = useState('INR');
  const zone = browserZone();

  const summary = useLoad(() => api.summary(month, zone, currency), [month, currency]);
  const daily = useLoad(() => api.daily(month, zone, currency), [month, currency]);
  const budgets = useLoad(() => api.budgetStatus(month, zone), [month]);
  const cats = useLoad(() => api.categories(), []);
  const names = new Map((cats.data ?? []).map((c) => [c.id, c.name]));

  const s = summary.data;
  return (
    <>
      <div className="toolbar">
        <MonthNav month={month} onChange={setMonth} />
        <label className="field inline">
          Currency
          <select value={currency} onChange={(e) => setCurrency(e.target.value)}>
            {CURRENCIES.map((c) => (
              <option key={c}>{c}</option>
            ))}
          </select>
        </label>
      </div>

      {summary.error && (
        <p className="error" role="alert">
          {summary.error}
        </p>
      )}

      {s && (
        <section className="hero" aria-label="Month total">
          <p className="muted">Spent in {monthLabel(month)}</p>
          <p className="hero-total">{formatMoney(s.totalMinor, s.currency)}</p>
          <p className="muted">{changeText(s)}</p>

          {s.totalMinor === 0 ? (
            <p>
              Nothing logged yet. <Link to="/expenses">Add an expense</Link> and it will show up here.
            </p>
          ) : (
            <>
              <div className="strip" role="img" aria-label="Share of spending by category">
                {s.byCategory.map((row, i) => (
                  <span
                    key={row.categoryId ?? 'none'}
                    title={`${row.categoryName}: ${row.percentOfTotal}%`}
                    style={{ flexGrow: row.totalMinor, background: `var(--c${(i % 9) + 1})` }}
                  />
                ))}
              </div>
              <ul className="legend">
                {s.byCategory.map((row, i) => (
                  <li key={row.categoryId ?? 'none'} className="legend-row">
                    <span className="swatch" style={{ background: `var(--c${(i % 9) + 1})` }} aria-hidden="true" />
                    <span>{row.categoryName}</span>
                    <span className="num muted">{row.percentOfTotal}%</span>
                    <span className="num">{formatMoney(row.totalMinor, s.currency)}</span>
                  </li>
                ))}
              </ul>
            </>
          )}
        </section>
      )}

      {daily.data && s && s.totalMinor > 0 && (
        <section className="section">
          <h2>Day by day</h2>
          <BarChart points={daily.data.points} currency={daily.data.currency} />
        </section>
      )}

      <section className="section">
        <h2>Budgets</h2>
        {budgets.error && (
          <p className="error" role="alert">
            {budgets.error}
          </p>
        )}
        {budgets.data && budgets.data.length === 0 && (
          <p className="muted">
            No budgets yet. <Link to="/budgets">Set a monthly limit</Link> to see how much is left.
          </p>
        )}
        <ul className="plain">
          {(budgets.data ?? []).map((b) => (
            <li key={b.budgetId} className="budget-row">
              <h3>{b.categoryId === null ? 'All spending' : (names.get(b.categoryId) ?? 'Category')}</h3>
              <BudgetMeter status={b} />
            </li>
          ))}
        </ul>
      </section>
    </>
  );
}
