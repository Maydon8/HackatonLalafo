import { useEffect, useState } from 'react';
import { api, Catalog, Listing } from './api';

let cache: Promise<Catalog> | undefined;

/** Справочник городов, районов и т. п. приходит с бэкенда, чтобы значения совпадали с моделью. */
export function useCatalog(): Catalog | undefined {
  const [catalog, setCatalog] = useState<Catalog>();
  useEffect(() => {
    cache ??= api.catalog().catch((e) => { cache = undefined; throw e; });
    cache.then(setCatalog).catch(() => undefined);
  }, []);
  return catalog;
}

const label = (list: { code: string; label: string }[] | undefined, code: string) =>
  list?.find((o) => o.code === code)?.label ?? code;

export function placeLabel(c: Catalog | undefined, l: Pick<Listing, 'city' | 'district'>) {
  const city = c?.cities.find((x) => x.code === l.city);
  return `${city?.label ?? l.city}, ${label(city?.districts, l.district)}`;
}
export const typeLabel = (c: Catalog | undefined, code: string) => label(c?.propertyTypes, code);
export const conditionLabel = (c: Catalog | undefined, code: string) => label(c?.conditions, code);
