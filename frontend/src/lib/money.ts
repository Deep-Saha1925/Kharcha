/**
 * Parses what a person types ("450", "1,250.5") into integer minor units (paise/cents).
 * Done with string handling on purpose: 19.99 * 100 is 1998.9999999999998 in floating point.
 */
export function toMinor(input: string): number | null {
  const s = input.trim().replace(/,/g, '');
  if (!/^\d+(\.\d{1,2})?$/.test(s)) return null;
  const [whole, frac = ''] = s.split('.');
  const minor = Number(whole) * 100 + Number(frac.padEnd(2, '0'));
  return Number.isSafeInteger(minor) && minor > 0 ? minor : null;
}

/** 45050 -> "450.50" (for filling an input). */
export function toMajorString(minor: number): string {
  return (minor / 100).toFixed(2);
}

export function formatMoney(minor: number, currency = 'INR'): string {
  try {
    return new Intl.NumberFormat('en-IN', { style: 'currency', currency }).format(minor / 100);
  } catch {
    return `${(minor / 100).toFixed(2)} ${currency}`;
  }
}
