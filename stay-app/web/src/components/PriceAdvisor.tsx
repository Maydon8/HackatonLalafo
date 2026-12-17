import { useState } from 'react';
import { api, PriceRecommendation } from '../shared/api';
import { addDays, human, money, today } from '../shared/dates';

interface Props { id: string; currentBase: number; onApply: (price: number) => void }

/** Подсказка цены за ночь от ML. Это совет: цену бронирования считают ваши правила ниже. */
export default function PriceAdvisor({ id, currentBase, onApply }: Props) {
  const [date, setDate] = useState(addDays(today(), 7));
  const [rec, setRec] = useState<PriceRecommendation>();
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  async function ask() {
    setError(''); setRec(undefined); setLoading(true);
    try { setRec(await api.recommendPrice(id, date)); }
    catch (e) { setError((e as Error).message); }
    finally { setLoading(false); }
  }

  const diff = rec ? rec.suggestedPrice - currentBase : 0;

  return (
    <div className="card advisor">
      <h2>Рекомендация цены</h2>
      <p className="muted">Модель учитывает район, характеристики жилья, сезон, день недели, загрузку вашего календаря и цены соседей.</p>
      <div className="row">
        <label className="field">На ночь
          <input type="date" min={today()} value={date} onChange={(e) => setDate(e.target.value)} />
        </label>
        <button type="button" className="btn" disabled={!date || loading} onClick={ask}>
          {loading ? 'Считаем…' : 'Получить рекомендацию'}
        </button>
      </div>
      {loading && <p className="muted">Сервис может просыпаться — это до минуты.</p>}
      {error && <p className="alert error" role="alert">{error}</p>}
      {rec && (
        <div aria-live="polite">
          <p className="total">{money(rec.suggestedPrice, rec.currency)} <small className="muted">за ночь, {human(rec.date)}</small></p>
          {currentBase > 0 && (
            <p>Ваша базовая цена: <b>{money(currentBase, rec.currency)}</b>
              {diff !== 0 && <> — рекомендация {diff > 0 ? 'выше' : 'ниже'} на {money(Math.abs(diff), rec.currency)}</>}</p>
          )}
          <ul className="facts">
            <li>Загрузка календаря вокруг даты: {Math.round(rec.occupancy * 100)}%</li>
            <li>{rec.nearbySource === 'provided'
              ? `Медиана цен соседей (${rec.peersCount} объявл.): ${money(rec.nearbyMedianPrice ?? 0, rec.currency)}`
              : `Соседей мало (${rec.peersCount}) — взята средняя по городу: ${money(rec.nearbyMedianPrice ?? 0, rec.currency)}`}</li>
          </ul>
          {rec.warnings.map((w) => <p key={w} className="alert warn">{w}</p>)}
          <button type="button" className="btn ghost" onClick={() => onApply(rec.suggestedPrice)}>Подставить в базовую цену</button>
          <p className="muted small">Модель {rec.model}. {rec.disclaimer}</p>
        </div>
      )}
    </div>
  );
}
