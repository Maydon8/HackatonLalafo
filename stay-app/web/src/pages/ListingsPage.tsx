import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, Listing } from '../shared/api';
import { money } from '../shared/dates';
import { placeLabel, typeLabel, useCatalog } from '../shared/catalog';

function Card({ listing }: { listing: Listing }) {
  const catalog = useCatalog();
  const [price, setPrice] = useState<string>();
  useEffect(() => {
    api.getPricing(listing.id)
      .then((p) => setPrice(`от ${money(p.basePrice, p.currency)} / ночь`))
      .catch(() => setPrice('цена не указана'));
  }, [listing.id]);

  return (
    <Link className="card listing-card" to={`/listings/${listing.id}`}>
      <div className="cover" aria-hidden>{placeLabel(catalog, listing).slice(0, 1).toUpperCase()}</div>
      <div className="listing-body">
        <h3>{listing.title}</h3>
        <p className="muted">{placeLabel(catalog, listing)} · {typeLabel(catalog, listing.propertyType)}, {listing.rooms} комн. · до {listing.capacity} гостей</p>
        <p className="price">{price ?? '…'}</p>
      </div>
    </Link>
  );
}

export default function ListingsPage() {
  const [items, setItems] = useState<Listing[]>();
  const [city, setCity] = useState('');
  const [error, setError] = useState('');

  useEffect(() => { api.listings().then(setItems).catch((e) => setError(e.message)); }, []);

  const catalog = useCatalog();
  const cities = [...new Set(items?.map((l) => l.city))].sort();
  const cityName = (c: string) => catalog?.cities.find((x) => x.code === c)?.label ?? c;
  const shown = items?.filter((l) => !city || l.city === city);

  return (
    <>
      <section className="hero">
        <h1>Посуточная аренда без обзвонов</h1>
        <p>Выберите даты и сразу увидите, свободно ли и сколько это стоит.</p>
      </section>
      {error && <p className="alert error">{error}</p>}
      {!items && !error && <p className="muted">Загружаем объявления…</p>}
      {cities.length > 1 && (
        <div className="chips">
          {['', ...cities].map((c) => (
            <button key={c} className={`chip ${city === c ? 'active' : ''}`} onClick={() => setCity(c)}>{c ? cityName(c) : 'Все города'}</button>
          ))}
        </div>
      )}
      {items?.length === 0 && <p className="muted">Объявлений пока нет. Добавьте первое в кабинете хозяина.</p>}
      <div className="cards">{shown?.map((l) => <Card key={l.id} listing={l} />)}</div>
    </>
  );
}
