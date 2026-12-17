// Только локальные даты: toISOString() сдвигает день из-за часового пояса.
const pad = (n: number) => String(n).padStart(2, '0');

export const iso = (d: Date) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
export const parse = (s: string) => { const [y, m, d] = s.split('-').map(Number); return new Date(y, m - 1, d); };
export const addDays = (s: string, n: number) => { const d = parse(s); d.setDate(d.getDate() + n); return iso(d); };
export const today = () => iso(new Date());
export const human = (s: string) => parse(s).toLocaleDateString('ru-RU', { day: 'numeric', month: 'short' });
export const money = (n: number, currency: string) =>
  `${n.toLocaleString('ru-RU')} ${currency === 'KGS' ? 'сом' : currency}`;

/** Все занятые ночи: [startDate, endDate). */
export function busyDays(blocks: { startDate: string; endDate: string }[]) {
  const set = new Set<string>();
  for (const b of blocks) for (let d = b.startDate; d < b.endDate; d = addDays(d, 1)) set.add(d);
  return set;
}
