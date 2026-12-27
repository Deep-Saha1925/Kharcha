import { formatMoney } from '../lib/money';
import type { BudgetStatus } from '../api/types';

export default function BudgetMeter({ status }: { status: BudgetStatus }) {
  const pct = Math.min(status.percentUsed, 100);
  const tone = status.overBudget ? 'bad' : status.percentUsed >= 80 ? 'warn' : 'ok';
  return (
    <div>
      <div
        className="meter"
        role="progressbar"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={pct}
        aria-label={`${status.percentUsed}% of budget used`}
      >
        <div className={`meter-fill ${tone}`} style={{ width: `${pct}%` }} />
      </div>
      <p className="meter-text">
        {formatMoney(status.spentMinor, status.currency)} of {formatMoney(status.limitMinor, status.currency)} spent.{' '}
        {status.overBudget ? (
          <strong className="bad-text">{formatMoney(-status.remainingMinor, status.currency)} over budget.</strong>
        ) : (
          <>{formatMoney(status.remainingMinor, status.currency)} left.</>
        )}
      </p>
    </div>
  );
}
