import { FormEvent, useEffect, useState } from 'react';
import { api, Listing, NewListing, ownerToken } from '../shared/api';
import ListingManager from '../components/ListingManager';
import { useCatalog } from '../shared/catalog';

const BLANK: NewListing = {
  title: '', city: 'Bishkek', district: 'Center', address: '', capacity: 2, ownerContact: '', propertyType: 'Apartment',
  rooms: 1, hasWifi: true, hasParking: false, hasAc: false, condition: 'Good',
};

function Login({ onDone }: { onDone: () => void }) {
  const [token, setToken] = useState('');
  const [error, setError] = useState('');

  async function submit(e: FormEvent) {
    e.preventDefault(); setError('');
    ownerToken.set(token.trim());
    try { await api.checkOwner(); onDone(); }
    catch (err) { ownerToken.clear(); setError((err as Error).message); }
  }

  return (
    <form className="card narrow" onSubmit={submit}>
      <h1>Кабинет хозяина</h1>
      <label className="field">Токен хозяина
        <input type="password" autoComplete="off" required value={token} onChange={(e) => setToken(e.target.value)} />
      </label>
      {error && <p className="alert error">{error}</p>}
      <button className="btn">Войти</button>
    </form>
  );
}

/** Кабинет хозяина: календарь и цены вместо блокнота. */
export default function OwnerPage() {
  const [authorized, setAuthorized] = useState(!!ownerToken.get());
  const [listings, setListings] = useState<Listing[]>([]);
  const [id, setId] = useState('');
  const [creating, setCreating] = useState(false);
  const [draft, setDraft] = useState<NewListing>(BLANK);
  const [error, setError] = useState('');
  const catalog = useCatalog();

  useEffect(() => {
    if (!authorized) return;
    api.listings().then((l) => { setListings(l); setId(l[0]?.id ?? ''); setCreating(l.length === 0); })
      .catch((e) => setError(e.message));
  }, [authorized]);

  if (!authorized) return <Login onDone={() => setAuthorized(true)} />;

  async function create(e: FormEvent) {
    e.preventDefault(); setError('');
    try {
      const l = await api.createListing(draft);
      setListings([...listings, l]); setId(l.id); setCreating(false); setDraft(BLANK);
    } catch (err) { setError((err as Error).message); }
  }

  const districts = catalog?.cities.find((c) => c.code === draft.city)?.districts ?? [];
  const pickCity = (code: string) => {
    const first = catalog?.cities.find((c) => c.code === code)?.districts[0]?.code ?? '';
    setDraft({ ...draft, city: code, district: first });
  };
  const select = (label: string, value: string, options: { code: string; label: string }[], onChange: (v: string) => void) => (
    <label className="field">{label}
      <select value={value} onChange={(e) => onChange(e.target.value)} required>
        {options.map((o) => <option key={o.code} value={o.code}>{o.label}</option>)}
      </select>
    </label>
  );
  const check = (key: 'hasWifi' | 'hasParking' | 'hasAc', label: string) => (
    <label className="check"><input type="checkbox" checked={draft[key]} onChange={(e) => setDraft({ ...draft, [key]: e.target.checked })} />{label}</label>
  );
  const text = (key: 'title' | 'address' | 'ownerContact', label: string, max: number, required = false) => (
    <label className="field grow">{label}
      <input value={draft[key] ?? ''} maxLength={max} required={required} onChange={(e) => setDraft({ ...draft, [key]: e.target.value })} />
    </label>
  );

  return (
    <>
      <div className="row between">
        <h1>Кабинет хозяина</h1>
        <button className="btn ghost" onClick={() => { ownerToken.clear(); setAuthorized(false); }}>Выйти</button>
      </div>
      {error && <p className="alert error">{error}</p>}
      <div className="row">
        <label className="field grow">Объявление
          <select value={id} onChange={(e) => { setId(e.target.value); setCreating(false); }}>
            {listings.map((l) => <option key={l.id} value={l.id}>{l.title}</option>)}
          </select>
        </label>
        <button className="btn" onClick={() => setCreating(!creating)}>{creating ? 'Отмена' : '+ Новое объявление'}</button>
      </div>
      {creating ? (
        <form className="card" onSubmit={create}>
          <h2>Новое объявление</h2>
          <div className="row">
            {text('title', 'Название', 200, true)}
            {select('Город', draft.city, catalog?.cities ?? [], pickCity)}
            {select('Район', draft.district, districts, (v) => setDraft({ ...draft, district: v }))}
          </div>
          <div className="row">
            {select('Тип жилья', draft.propertyType, catalog?.propertyTypes ?? [], (v) => setDraft({ ...draft, propertyType: v }))}
            <label className="field">Комнат
              <input type="number" min={1} max={50} required value={draft.rooms || ''} onChange={(e) => setDraft({ ...draft, rooms: Number(e.target.value) })} />
            </label>
            <label className="field">Гостей
              <input type="number" min={1} max={100} required value={draft.capacity || ''} onChange={(e) => setDraft({ ...draft, capacity: Number(e.target.value) })} />
            </label>
            {select('Состояние', draft.condition, catalog?.conditions ?? [], (v) => setDraft({ ...draft, condition: v }))}
          </div>
          <div className="row">{check('hasWifi', 'Wi-Fi')}{check('hasParking', 'Парковка')}{check('hasAc', 'Кондиционер')}</div>
          <div className="row">{text('address', 'Адрес', 300)}{text('ownerContact', 'Контакт (Telegram, телефон)', 100)}</div>
          <button className="btn" disabled={!catalog}>Создать</button>
        </form>
      ) : id && <ListingManager key={id} id={id} />}
    </>
  );
}
