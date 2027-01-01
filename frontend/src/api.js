import Keycloak from 'keycloak-js';

export const keycloak = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:7080',
  realm: import.meta.env.VITE_KEYCLOAK_REALM || 'food-delivery',
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT || 'food-web'
});

export const authReady = keycloak.init({ checkLoginIframe: false, pkceMethod: 'S256' })
  .catch(() => false);

const base = import.meta.env.VITE_API_BASE || '/api';
export async function api(path, options = {}) {
  if (!keycloak.authenticated) throw new Error('Sign in to connect to the Gateway.');
  try {
    await keycloak.updateToken(30);
  } catch {
    throw new Error('Your session has expired. Sign in again.');
  }
  const response = await fetch(base + path, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${keycloak.token}`,
      ...options.headers
    }
  });
  if (!response.ok) {
    let detail = '';
    try {
      const body = await response.json();
      detail = body.detail || body.message || '';
    } catch { /* The service may return an empty response. */ }
    throw new Error(detail || `Gateway returned ${response.status} for ${path}`);
  }
  return response.status === 204 ? null : response.json();
}

export async function loadCatalog() {
  const restaurants = await api('/restaurants');
  return Promise.all(restaurants.map(async restaurant => ({
    ...restaurant,
    menus: await api(`/restaurants/${restaurant.id}/menus`)
  })));
}

export const previewCatalog = [
  {
    id: 'preview-burger', nom: 'The Burger Atelier', adresse: { ville: 'Tunis' }, kind: 'burger',
    description: 'Stacked classics and golden buns',
    menus: [
      { id: 'b1', nom: 'Atelier Classic Burger', prix: 18.5 },
      { id: 'b2', nom: 'Double Cheese Burger', prix: 23 }
    ]
  },
  {
    id: 'preview-pizza', nom: 'Forno & Co.', adresse: { ville: 'La Marsa' }, kind: 'pizza',
    description: 'Wood fired pizza favorites',
    menus: [
      { id: 'p1', nom: 'Margherita Pizza', prix: 16 },
      { id: 'p2', nom: 'Pepperoni Pizza', prix: 21 }
    ]
  },
  {
    id: 'preview-bowl', nom: 'Green Bowl Kitchen', adresse: { ville: 'Tunis' }, kind: 'bowl',
    description: 'Colorful bowls and fresh greens',
    menus: [
      { id: 'g1', nom: 'Garden Bowl', prix: 15 },
      { id: 'g2', nom: 'Harvest Bowl', prix: 18 }
    ]
  }
];

export function foodKind(restaurant) {
  const text = [restaurant.nom, ...(restaurant.menus || []).map(m => m.nom)].join(' ').toLowerCase();
  if (/pizza|forno|margherita/.test(text)) return 'pizza';
  if (/sushi|maki|roll/.test(text)) return 'sushi';
  if (/bowl|salad|salade|green/.test(text)) return 'bowl';
  return 'burger';
}

export const kindLabel = { burger: 'Burgers', pizza: 'Pizza', bowl: 'Bowls', sushi: 'Sushi' };
export const money = value => `${Number(value || 0).toFixed(2)} TND`;
