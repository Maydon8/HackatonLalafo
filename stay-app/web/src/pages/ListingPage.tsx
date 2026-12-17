import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api, Listing, Quote } from '../shared/api';
import Calendar, { Range } from '../components/Calendar';
import { addDays, busyDays, human, money, today } from '../shared/dates';
import { conditionLabel, placeLabel, typeLabel, useCatalog } from '../shared/catalog';

const reasonLabel = (r: string) => r.replace('base', 'обычная').replace('season:', '').replace(/\+?weekend/, ', выходной').replace(/^, /, '');

/** Гость выбирает даты и сразу видит: свободно ли и сколько стоит. */
export default function ListingPage() {
  const { id = '' } = useParams();
  const catalog = useCatalog();
  const [listing, setListing] = useState<Listing>();
  const [busy, setBusy] = useState(new Set<string>());
  const [range, setRange] = useState<Range>({ start: '', end: '' });
  const [quote, setQuote] = useState<Quote>();
  const [error, setError] = useState('');

  useEffect(() => {
    api.listing(id).then(setListing).catch((e) => setError(e.message));
    api.calendar(id, today(), addDays(today(), 400)).then((b) => setBusy(busyDays(b))).catch((e) => setError(e.message));
  }, [id]);

  useEffect(() => {
    setQuote(undefined); setError('');
    if (!range.start || !range.end) return;
    let stale = false;
    api.quote(id, range.start, range.end)
      .then((q) => { if (!stale) setQuote(q); })
      .catch((e) => { if (!stale) setError(e.message); });
    return () => { stale = true; };
  }, [id, range]);

  return (
    <>
      <Link to="/" className="back">← Все объявления</Link>
      <h1>{listing?.title ?? '…'}</h1>
      {listing && (
        <>
          <p className="muted">{[placeLabel(catalog, listing), listing.address].filter(Boolean).join(', ')}</p>
          <div className="chips static">
            <span className="chip">{typeLabel(catalog, listing.propertyType)}, {listing.rooms} комн.</span>
            <span className="chip">до {listing.capacity} гостей</span>
            <span className="chip">Состояние: {conditionLabel(catalog, listing.condition).toLowerCase()}</span>
            {listing.hasWifi && <span className="chip">Wi-Fi</span>}
            {listing.hasParking && <span className="chip">Парковка</span>}
            {listing.hasAc && <span className="chip">Кондиционер</span>}
          </div>
        </>
      )}

      <div className="split">
        <div className="card">
          <Calendar busy={busy} value={range} onChange={setRange} />
        </div>

        <aside className="card quote">
          {!range.start && <p className="muted">Нажмите на день заезда, затем на день выезда.</p>}
          {range.start && !range.end && <p>Заезд <b>{human(range.start)}</b>. Теперь выберите выезд.</p>}
          {error && <p className="alert error">{error}</p>}
          {quote && (
            <>
              <span className={`badge ${quote.available ? 'ok' : 'no'}`}>{quote.available ? 'Свободно' : 'Занято'}</span>
              <p>{human(range.start)} — {human(range.end)} · ночей: {quote.nights}</p>
              <p className="total">{money(quote.total, quote.currency)}</p>
              <ul className="nights">
                {quote.breakdown.map((n) => (
                  <li key={n.date}>
                    <span>{human(n.date)} <small className="muted">{reasonLabel(n.reason)}</small></span>
                    <span>{money(n.price, quote.currency)}</span>
                  </li>
                ))}
              </ul>
            </>
          )}
          {listing?.ownerContact && <p className="contact">Связаться с хозяином: <b>{listing.ownerContact}</b></p>}
        </aside>
      </div>
    </>
  );
}
