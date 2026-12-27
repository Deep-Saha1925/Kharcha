import { monthLabel, shiftMonth } from '../lib/dates';

interface Props {
  month: string;
  onChange: (month: string) => void;
}

export default function MonthNav({ month, onChange }: Props) {
  return (
    <div className="monthnav" role="group" aria-label="Month">
      <button type="button" className="btn ghost" onClick={() => onChange(shiftMonth(month, -1))}>
        Previous
      </button>
      <strong className="month-label">{monthLabel(month)}</strong>
      <button type="button" className="btn ghost" onClick={() => onChange(shiftMonth(month, 1))}>
        Next
      </button>
    </div>
  );
}
