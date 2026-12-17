import { useState } from 'react';
import { addDays, iso, today } from '../shared/dates';

export interface Range { start: string; end: string }

interface Props { busy: Set<string>; value: Range; onChange: (r: Range) => void }

const WEEK = ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Вс'];

function rangeIsFree(busy: Set<string>, start: string, end: string) {
  for (let d = start; d < end; d = addDays(d, 1)) if (busy.has(d)) return false;
  return true;
}

/** Два месяца: первый клик — заезд, второй — выезд. Занятые ночи выбрать нельзя. */
export default function Calendar({ busy, value, onChange }: Props) {
  const [offset, setOffset] = useState(0);
  const now = new Date();
  const min = today();
  const { start, end } = value;

  const canEnd = (d: string) => !!start && !end && d > start && rangeIsFree(busy, start, d);

  function pick(d: string) {
    if (canEnd(d)) onChange({ start, end: d });
    else if (!busy.has(d)) onChange({ start: d, end: '' });
  }

  function month(shift: number) {
    const first = new Date(now.getFullYear(), now.getMonth() + offset + shift, 1);
    const days = new Date(first.getFullYear(), first.getMonth() + 1, 0).getDate();
    const blank = (first.getDay() + 6) % 7;
    return (
      <div className="month" key={shift}>
        <div className="month-title">{first.toLocaleDateString('ru-RU', { month: 'long', year: 'numeric' })}</div>
        <div className="grid7">
          {WEEK.map((w) => <span className="weekday" key={w}>{w}</span>)}
          {Array.from({ length: blank }, (_, i) => <span key={`b${i}`} />)}
          {Array.from({ length: days }, (_, i) => {
            const d = iso(new Date(first.getFullYear(), first.getMonth(), i + 1));
            const past = d < min;
            const taken = busy.has(d);
            const selected = d === start || d === end;
            const inside = !!end && d > start && d < end;
            const cls = ['day', past && 'past', taken && 'busy', selected && 'selected', inside && 'inside']
              .filter(Boolean).join(' ');
            return (
              <button type="button" key={d} className={cls} disabled={past || (taken && !canEnd(d))}
                      aria-label={`${d}${taken ? ', занято' : ''}`} aria-pressed={selected || inside}
                      onClick={() => pick(d)}>
                {i + 1}
              </button>
            );
          })}
        </div>
      </div>
    );
  }

  return (
    <div className="calendar">
      <div className="calendar-nav">
        <button type="button" className="btn ghost" disabled={offset === 0} onClick={() => setOffset(offset - 1)}>← Назад</button>
        <button type="button" className="btn ghost" disabled={offset >= 11} onClick={() => setOffset(offset + 1)}>Вперёд →</button>
      </div>
      <div className="months">{month(0)}{month(1)}</div>
      <div className="legend">
        <span><i className="dot free" /> свободно</span>
        <span><i className="dot busy" /> занято</span>
        <span><i className="dot sel" /> ваши даты</span>
      </div>
    </div>
  );
}
