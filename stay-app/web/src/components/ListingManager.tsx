import { FormEvent, useEffect, useState } from 'react';
import { api, ApiError, DateBlock, PricingPolicy, SeasonRule } from '../shared/api';
import { addDays, busyDays, human, today } from '../shared/dates';
import Calendar, { Range } from './Calendar';
import PriceAdvisor from './PriceAdvisor';

const EMPTY: PricingPolicy = { currency: 'KGS', basePrice: 3000, weekendMultiplier: 1.2, seasons: [] };

/** Календарь и цены одного объявления. */
export default function ListingManager({ id }: { id: string }) {
  const [blocks, setBlocks] = useState<DateBlock[]>([]);
  const [policy, setPolicy] = useState<PricingPolicy>(EMPTY);
  const [range, setRange] = useState<Range>({ start: '', end: '' });
  const [type, setType] = useState<DateBlock['type']>('BOOKED');
  const [note, setNote] = useState('');
  const [message, setMessage] = useState<{ ok: boolean; text: string }>();

  const fail = (e: unknown) => setMessage({ ok: false, text: (e as Error).message });
  const load = () => api.calendar(id, today(), addDays(today(), 400)).then(setBlocks).catch(fail);

  useEffect(() => {
    load();
    api.getPricing(id).then(setPolicy).catch((e: ApiError) => { if (e.status !== 404) fail(e); });
  }, [id]);

  async function run(action: () => Promise<unknown>, done: string) {
    setMessage(undefined);
    try { await action(); setMessage({ ok: true, text: done }); } catch (e) { fail(e); }
  }

  const addBlock = () => run(async () => {
    await api.block(id, { startDate: range.start, endDate: range.end, type, note: note || null });
    setRange({ start: '', end: '' }); setNote(''); await load();
  }, 'Даты закрыты');

  const savePricing = (e: FormEvent) => { e.preventDefault(); run(() => api.setPricing(id, policy), 'Цены сохранены'); };

  const season = (i: number, patch: Partial<SeasonRule>) =>
    setPolicy({ ...policy, seasons: policy.seasons.map((s, j) => (j === i ? { ...s, ...patch } : s)) });

  return (
    <>
      {message && <p className={`alert ${message.ok ? 'success' : 'error'}`} role="status">{message.text}</p>}
      <div className="split">
        <div className="card">
          <h2>Календарь</h2>
          <Calendar busy={busyDays(blocks)} value={range} onChange={setRange} />
          <div className="row">
            <label className="field">Тип
              <select value={type} onChange={(e) => setType(e.target.value as DateBlock['type'])}>
                <option value="BOOKED">Бронь гостя</option>
                <option value="BLOCKED">Закрыто мной</option>
              </select>
            </label>
            <label className="field grow">Заметка (видите только вы)
              <input value={note} maxLength={300} onChange={(e) => setNote(e.target.value)} />
            </label>
          </div>
          <button className="btn" disabled={!range.start || !range.end} onClick={addBlock}>
            {range.end ? `Закрыть ${human(range.start)} — ${human(range.end)}` : 'Выберите даты'}
          </button>
        </div>

        <aside className="card">
          <h2>Занятые даты</h2>
          {blocks.length === 0 && <p className="muted">Все даты свободны.</p>}
          <ul className="blocks">
            {blocks.map((b) => (
              <li key={b.id}>
                <div>
                  <b>{human(b.startDate)} — {human(b.endDate)}</b>
                  <div className="muted">{b.type === 'BOOKED' ? 'Бронь' : 'Закрыто'}{b.note ? ` · ${b.note}` : ''}</div>
                </div>
                <button className="btn ghost" onClick={() => run(async () => { await api.unblock(id, b.id); await load(); }, 'Даты освобождены')}>Снять</button>
              </li>
            ))}
          </ul>
        </aside>
      </div>

      <PriceAdvisor id={id} currentBase={policy.basePrice}
        onApply={(price) => { setPolicy({ ...policy, basePrice: price }); setMessage({ ok: true, text: 'Цена подставлена в форму ниже — нажмите «Сохранить цены»' }); }} />

      <form className="card" onSubmit={savePricing}>
        <h2>Цены</h2>
        <div className="row">
          <label className="field">Цена за ночь, сом
            <input type="number" min={1} required value={policy.basePrice || ''} onChange={(e) => setPolicy({ ...policy, basePrice: Number(e.target.value) })} />
          </label>
          <label className="field">Коэффициент пт и сб
            <input type="number" min={0.1} step={0.05} required value={policy.weekendMultiplier || ''} onChange={(e) => setPolicy({ ...policy, weekendMultiplier: Number(e.target.value) })} />
          </label>
        </div>
        <h3>Сезоны</h3>
        {policy.seasons.map((s, i) => (
          <div className="row" key={i}>
            <label className="field grow">Название<input required value={s.name} onChange={(e) => season(i, { name: e.target.value })} /></label>
            <label className="field">С<input type="date" required value={s.from} onChange={(e) => season(i, { from: e.target.value })} /></label>
            <label className="field">По<input type="date" required min={s.from} value={s.to} onChange={(e) => season(i, { to: e.target.value })} /></label>
            <label className="field">Коэфф.<input type="number" min={0.1} step={0.05} required value={s.multiplier || ''} onChange={(e) => season(i, { multiplier: Number(e.target.value) })} /></label>
            <button type="button" className="btn ghost" onClick={() => setPolicy({ ...policy, seasons: policy.seasons.filter((_, j) => j !== i) })}>Удалить</button>
          </div>
        ))}
        <div className="row">
          <button type="button" className="btn ghost" onClick={() => setPolicy({ ...policy, seasons: [...policy.seasons, { name: '', from: today(), to: addDays(today(), 30), multiplier: 1.3 }] })}>+ Добавить сезон</button>
          <button className="btn">Сохранить цены</button>
        </div>
      </form>
    </>
  );
}
