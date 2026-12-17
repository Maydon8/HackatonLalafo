const API_URL = import.meta.env.VITE_API_URL ?? '/api';
const TOKEN_KEY = 'ownerApiToken';

export interface Listing {
  id: string; title: string; city: string; district: string; address?: string | null; capacity: number;
  ownerContact?: string | null; propertyType: string; rooms: number;
  hasWifi: boolean; hasParking: boolean; hasAc: boolean; condition: string;
}
export type NewListing = Omit<Listing, 'id'>;
export interface Option { code: string; label: string }
export interface CatalogCity extends Option { districts: Option[] }
export interface Catalog { cities: CatalogCity[]; propertyTypes: Option[]; conditions: Option[] }
export interface PriceRecommendation {
  date: string; suggestedPrice: number; currency: string; period: string; currentBasePrice: number | null;
  occupancy: number; nearbyMedianPrice: number | null; nearbySource: 'provided' | 'city_default'; peersCount: number;
  warnings: string[]; model: string; disclaimer: string;
}
export interface NightPrice { date: string; price: number; reason: string }
export interface Quote {
  available: boolean; nights: number; currency: string; total: number;
  breakdown: NightPrice[]; conflictingDates: string[];
}
export interface DateBlock { id: string; startDate: string; endDate: string; type: 'BOOKED' | 'BLOCKED'; note?: string | null }
export interface SeasonRule { name: string; from: string; to: string; multiplier: number }
export interface PricingPolicy { currency: string; basePrice: number; weekendMultiplier: number; seasons: SeasonRule[] }

export const ownerToken = {
  get: () => sessionStorage.getItem(TOKEN_KEY) ?? '',
  set: (v: string) => sessionStorage.setItem(TOKEN_KEY, v),
  clear: () => sessionStorage.removeItem(TOKEN_KEY),
};

export class ApiError extends Error {
  constructor(message: string, public status: number) { super(message); }
}

async function req<T>(path: string, init?: RequestInit): Promise<T> {
  const headers = new Headers(init?.headers);
  if (init?.body) headers.set('Content-Type', 'application/json');
  const token = ownerToken.get();
  if (token) headers.set('Authorization', `Bearer ${token}`);
  let res: Response;
  try {
    res = await fetch(`${API_URL}${path}`, { ...init, headers });
  } catch {
    throw new ApiError('Нет связи с сервером. Проверьте, что бэкенд запущен.', 0);
  }
  if (!res.ok) {
    const body = await res.json().catch(() => ({}));
    throw new ApiError(body.detail ?? `Ошибка ${res.status}`, res.status);
  }
  return res.status === 204 ? (undefined as T) : res.json();
}

const send = (method: string, body: unknown): RequestInit => ({ method, body: JSON.stringify(body) });

export const api = {
  listings: () => req<Listing[]>('/listings'),
  listing: (id: string) => req<Listing>(`/listings/${id}`),
  createListing: (l: NewListing) => req<Listing>('/listings', send('POST', l)),
  quote: (id: string, checkIn: string, checkOut: string) =>
    req<Quote>(`/listings/${id}/quote?checkIn=${checkIn}&checkOut=${checkOut}`),
  calendar: (id: string, from: string, to: string) =>
    req<DateBlock[]>(`/listings/${id}/calendar?from=${from}&to=${to}`),
  block: (id: string, b: Omit<DateBlock, 'id'>) => req<DateBlock>(`/listings/${id}/calendar`, send('POST', b)),
  unblock: (id: string, blockId: string) => req<void>(`/listings/${id}/calendar/${blockId}`, { method: 'DELETE' }),
  getPricing: (id: string) => req<PricingPolicy>(`/listings/${id}/pricing`),
  setPricing: (id: string, p: PricingPolicy) => req<PricingPolicy>(`/listings/${id}/pricing`, send('PUT', p)),
  checkOwner: () => req<void>('/owner/check'),
  catalog: () => req<Catalog>('/catalog'),
  recommendPrice: (id: string, date: string) =>
    req<PriceRecommendation>(`/listings/${id}/price-recommendation`, send('POST', { date })),
};
