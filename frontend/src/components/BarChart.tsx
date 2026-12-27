import { formatMoney } from '../lib/money';
import type { Point } from '../api/types';

interface Props {
  points: Point[];
  currency: string;
}

/** One bar per point (here: per day). Pure CSS grid, so it scales to any width. */
export default function BarChart({ points, currency }: Props) {
  const max = Math.max(0, ...points.map((p) => p.totalMinor));
  return (
    <div>
      <div className="bars" role="img" aria-label="Spending per day this month">
        {points.map((p) => (
          <div
            key={p.label}
            className="bar"
            style={{ height: max === 0 ? '0' : `${Math.max((p.totalMinor / max) * 100, p.totalMinor > 0 ? 2 : 0)}%` }}
            title={`${p.label}: ${formatMoney(p.totalMinor, currency)}`}
          />
        ))}
      </div>
      <div className="bar-labels" aria-hidden="true">
        {points.map((p, i) => (
          <span key={p.label}>{i === 0 || (i + 1) % 5 === 0 ? i + 1 : ''}</span>
        ))}
      </div>
    </div>
  );
}
