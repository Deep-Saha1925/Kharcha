import { useEffect, useState } from 'react';

const TIPS = [
  'Log an expense right after you pay, while you still remember it.',
  'Set one limit for all spending first, then add category limits.',
  'Small daily buys add up. Check the day-by-day chart each week.',
  'Review your subscriptions once a month and cancel the ones you don’t use.',
  'Move savings aside on payday, before you start spending.',
];

export default function Tips() {
  const [i, setI] = useState(0);
  useEffect(() => {
    const t = window.setInterval(() => setI((n) => (n + 1) % TIPS.length), 5000);
    return () => window.clearInterval(t);
  }, []);
  return (
    <p key={i} className="tip">
      {TIPS[i]}
    </p>
  );
}
