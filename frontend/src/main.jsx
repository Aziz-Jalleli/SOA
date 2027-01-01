import React, { useEffect, useMemo, useState } from 'react';
import { createRoot } from 'react-dom/client';
import {
  ArrowDown, ArrowRight, Check, ChevronRight, Compass,
  ClipboardList, CreditCard, Flame, Leaf, LogIn, LogOut, MapPin, Minus, PackageCheck, Pizza, Plus,
  Search, ShoppingBag, Store, Truck, UtensilsCrossed, Users, X, Sandwich
} from 'lucide-react';
import FoodScene from './FoodScene';
import RoleWorkspace from './RoleWorkspace';
import { api, authReady, foodKind, keycloak, kindLabel, loadCatalog, money, previewCatalog } from './api';
import './styles.css';

const categories = [
  { id: 'all', label: 'All kitchens', icon: Compass },
  { id: 'burger', label: 'Burgers', icon: Sandwich },
  { id: 'pizza', label: 'Pizza', icon: Pizza },
  { id: 'bowl', label: 'Bowls', icon: Leaf },
  { id: 'sushi', label: 'Sushi', icon: UtensilsCrossed }
];

function Brand({ onClick }) {
  return <button className="brand" onClick={onClick} aria-label="BiteRoute home">
    <span className="brand-mark"><UtensilsCrossed size={23} strokeWidth={2.4} /></span>
    <span>Bite<span className="brand-accent">Route</span></span>
  </button>;
}

function Hero({ onExplore, onTrack }) {
  return <section className="hero">
    <div className="hero-copy">
      <div className="eyebrow"><span className="eyebrow-dot" /> FOOD DELIVERY HUB</div>
      <h1>Your next bite,<br /><em>delivered.</em></h1>
      <p>Discover local kitchens, explore their menus, and follow your order all the way to your door.</p>
      <div className="hero-actions">
        <button className="button button-dark" onClick={onExplore}>Explore kitchens <ArrowDown size={17} /></button>
        <button className="button button-ghost" onClick={onTrack}><Truck size={18} /> Track an order</button>
      </div>
    </div>
    <div className="hero-art">
      <div className="orbit orbit-one" /><div className="orbit orbit-two" />
      <span className="art-spark art-spark-one">✳</span><span className="art-spark art-spark-two">✦</span>
      <FoodScene hero kind="burger" />
      <div className="fresh-badge"><span><Flame size={17} /></span> Freshly made</div>
    </div>
  </section>;
}

function RestaurantCard({ restaurant, onOpen }) {
  const kind = restaurant.kind || foodKind(restaurant);
  return <button className="restaurant-card" onClick={() => onOpen(restaurant)}>
    <div className={`card-art art-${kind}`}>
      <div className="card-orbit" />
      <span className="art-category">{kindLabel[kind]}</span>
      <FoodScene kind={kind} />
    </div>
    <div className="card-body">
      <div className="card-title-row"><h3>{restaurant.nom}</h3><span className="card-arrow"><ArrowRight size={19} /></span></div>
      <div className="card-meta"><MapPin size={15} /> {restaurant.adresse?.ville || 'Local kitchen'}
        <span className="meta-separator" /> <Store size={15} /> {restaurant.menus.length} menu{restaurant.menus.length === 1 ? '' : 's'}
      </div>
    </div>
  </button>;
}

function Modal({ title, subtitle, onClose, children, wide = false }) {
  useEffect(() => {
    const handle = event => { if (event.key === 'Escape') onClose(); };
    window.addEventListener('keydown', handle);
    const previous = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    return () => { window.removeEventListener('keydown', handle); document.body.style.overflow = previous; };
  }, [onClose]);
  return <div className="overlay" onMouseDown={event => { if (event.target === event.currentTarget) onClose(); }}>
    <section className={`modal ${wide ? 'modal-wide' : ''}`} role="dialog" aria-modal="true" aria-label={title}>
      <div className="modal-header"><div><span className="modal-kicker">BITEROUTE</span><h2>{title}</h2>
        {subtitle && <p>{subtitle}</p>}</div><button className="icon-button" onClick={onClose} aria-label="Close"><X size={20} /></button></div>
      {children}
    </section>
  </div>;
}

function App() {
  const [authenticated, setAuthenticated] = useState(false);
  const [roles, setRoles] = useState([]);
  const [workspace, setWorkspace] = useState(null);
  const [catalog, setCatalog] = useState(previewCatalog);
  const [preview, setPreview] = useState(true);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState('');
  const [category, setCategory] = useState('all');
  const [query, setQuery] = useState('');
  const [city, setCity] = useState('all');
  const [modal, setModal] = useState(null);
  const [selected, setSelected] = useState(null);
  const [cart, setCart] = useState([]);
  const [cartRestaurant, setCartRestaurant] = useState(null);
  const [customerId, setCustomerId] = useState('');
  const [address, setAddress] = useState('');
  const [method, setMethod] = useState('CASH');
  const [busy, setBusy] = useState(false);
  const [orderId, setOrderId] = useState('');
  const [tracked, setTracked] = useState(null);
  const [delivery, setDelivery] = useState(null);
  const [payment, setPayment] = useState(null);
  const [savedOrders, setSavedOrders] = useState([]);
  const [activeNav, setActiveNav] = useState('discover');
  const close = () => { setModal(null); setNotice(''); };

  useEffect(() => {
    authReady.then(loggedIn => {
      setAuthenticated(Boolean(loggedIn));
      if (loggedIn) {
        const userRoles = keycloak.tokenParsed?.realm_access?.roles || [];
        setRoles(userRoles);
        if (!userRoles.includes('customer')) {
          setWorkspace(userRoles.includes('admin') ? 'admin' : userRoles.includes('restaurant') ? 'restaurant' : userRoles.includes('courier') ? 'courier' : null);
        }
        setCustomerId(String(keycloak.tokenParsed?.customer_id || ''));
        setAddress('');
      }
    });
  }, []);

  useEffect(() => {
    if (!authenticated) return;
    setLoading(true);
    loadCatalog().then(data => { setCatalog(data); setPreview(false); })
      .catch(error => { setNotice(`Could not load live kitchens. Showing preview. ${error.message}`); })
      .finally(() => setLoading(false));
  }, [authenticated]);

  useEffect(() => {
    if (!customerId) { setSavedOrders([]); return; }
    let active = true;
    try { setSavedOrders(JSON.parse(localStorage.getItem(`biteroute-orders-${customerId}`) || '[]')); }
    catch { setSavedOrders([]); }
    if (authenticated) api(`/customers/${customerId}/orders`).then(orders => {
      if (!active) return;
      const ids = orders.map(order => order.id);
      setSavedOrders(ids);
      localStorage.setItem(`biteroute-orders-${customerId}`, JSON.stringify(ids));
    }).catch(() => {});
    return () => { active = false; };
  }, [authenticated, customerId]);

  const cities = useMemo(() => [...new Set(catalog.map(r => r.adresse?.ville).filter(Boolean))].sort(), [catalog]);
  const filtered = useMemo(() => catalog.filter(r => {
    const kind = r.kind || foodKind(r);
    const text = [r.nom, r.adresse?.ville, ...r.menus.map(m => m.nom)].join(' ').toLowerCase();
    return (category === 'all' || category === kind) && (city === 'all' || city === r.adresse?.ville)
      && text.includes(query.trim().toLowerCase());
  }), [catalog, category, city, query]);
  const total = cart.reduce((sum, line) => sum + Number(line.prix) * line.quantity, 0);
  const count = cart.reduce((sum, line) => sum + line.quantity, 0);

  function explore() {
    setActiveNav('discover');
    document.getElementById('kitchens')?.scrollIntoView({ behavior: 'smooth' });
  }
  function login() {
    keycloak.login({ redirectUri: window.location.origin + '/' }).catch(() =>
      setNotice('Could not open Keycloak. Check that the server and food-web client are configured.'));
  }
  function addItem(menu) {
    if (cartRestaurant && cartRestaurant.id !== selected.id) {
      setNotice('Your bag contains items from another kitchen. Empty it before adding from this kitchen.');
      return;
    }
    setNotice('');
    setCartRestaurant(selected);
    setCart(old => old.some(item => item.id === menu.id)
      ? old.map(item => item.id === menu.id ? { ...item, quantity: item.quantity + 1 } : item)
      : [...old, { ...menu, quantity: 1 }]);
  }
  function changeQuantity(id, delta) {
    const next = cart.map(item => item.id === id ? { ...item, quantity: item.quantity + delta } : item)
      .filter(item => item.quantity > 0);
    setCart(next);
    if (!next.length) setCartRestaurant(null);
  }
  function rememberOrder(id) {
    const next = [id, ...savedOrders.filter(existing => String(existing) !== String(id))];
    setSavedOrders(next);
    localStorage.setItem(`biteroute-orders-${customerId}`, JSON.stringify(next));
  }
  async function checkout(event) {
    event.preventDefault();
    if (!authenticated) { login(); return; }
    if (preview || !customerId || !cartRestaurant || !cart.length) {
      setNotice('Connect to a live kitchen and use a customer account with a customer_id claim.');
      return;
    }
    setBusy(true); setNotice('');
    try {
      const order = await api(`/customers/${customerId}/orders`, {
        method: 'POST', body: JSON.stringify({
          restaurantId: cartRestaurant.id,
          lineItems: cart.map(item => ({ idMenu: item.id, quantite: item.quantity })),
          deliveryInfo: { deliveryTime: 30, deliveryAdress: address }
        })
      });
      rememberOrder(order.id);
      setCart([]); setCartRestaurant(null);
      setOrderId(String(order.id)); setTracked(order); setDelivery(null); setPayment(null);
      setModal('track');
      try {
        const result = await api(`/customers/${customerId}/orders/${order.id}/payment`, {
          method: 'POST', body: JSON.stringify({ method })
        });
        setPayment(result);
        setNotice('Order placed and payment request recorded.');
      } catch (error) { setNotice(`Order placed. Payment request failed: ${error.message}`); }
    } catch (error) { setNotice(error.message); }
    finally { setBusy(false); }
  }
  async function track(id = orderId) {
    if (!authenticated || !customerId) { setNotice('Sign in with a customer account to track orders.'); return; }
    if (!/^\d+$/.test(String(id))) { setNotice('Enter a valid order ID.'); return; }
    setBusy(true); setNotice(''); setTracked(null); setDelivery(null); setPayment(null);
    try {
      const order = await api(`/customers/${customerId}/orders/${id}`);
      setTracked(order); setOrderId(String(id));
      const [d, p] = await Promise.allSettled([
        api(`/customers/${customerId}/orders/${id}/delivery`),
        api(`/customers/${customerId}/orders/${id}/payment`)
      ]);
      if (d.status === 'fulfilled') setDelivery(d.value);
      if (p.status === 'fulfilled') setPayment(p.value);
    } catch (error) { setNotice(error.message); }
    finally { setBusy(false); }
  }
  async function confirmDelivery() {
    setBusy(true);
    try {
      setDelivery(await api(`/customers/${customerId}/orders/${orderId}/delivery/confirm`, { method: 'PUT' }));
      setNotice('Delivery confirmed.');
    } catch (error) { setNotice(error.message); }
    finally { setBusy(false); }
  }
  async function cancelOrder() {
    if (!window.confirm(`Cancel order #${orderId}?`)) return;
    setBusy(true); setNotice('');
    try {
      const canceled = await api(`/customers/${customerId}/orders/${orderId}/cancel`, { method: 'PUT' });
      setTracked(canceled);
      setNotice('Order canceled.');
    } catch (error) { setNotice(error.message); }
    finally { setBusy(false); }
  }
  async function requestPayment() {
    setBusy(true);
    try {
      setPayment(await api(`/customers/${customerId}/orders/${orderId}/payment`, {
        method: 'POST', body: JSON.stringify({ method })
      }));
      setNotice('Payment request recorded.');
    } catch (error) { setNotice(error.message); }
    finally { setBusy(false); }
  }
  function openTrack() { setTracked(null); setDelivery(null); setPayment(null); setNotice(''); setModal('track'); }

  return <div className="app-shell">
    <header className="topbar"><div className="topbar-inner">
      <Brand onClick={() => { window.scrollTo({ top: 0, behavior: 'smooth' }); setWorkspace(null); setActiveNav('discover'); }} />
      <nav className="main-nav" aria-label="Main navigation">
        <button className={!workspace && activeNav === 'discover' ? 'nav-active' : ''} onClick={() => { setWorkspace(null); explore(); }}><Compass size={17} /> Discover</button>
        {(roles.includes('customer') || roles.includes('admin')) && <button onClick={() => { setWorkspace(null); setNotice(''); setModal('orders'); }}><PackageCheck size={17} /> My orders</button>}
        {roles.includes('customer') && <button className={workspace === 'customer' ? 'nav-active' : ''} onClick={() => setWorkspace('customer')}><Users size={17} /> Account</button>}
        {['restaurant', 'courier', 'admin'].filter(role => roles.includes(role)).map(role => <button key={role} className={workspace === role ? 'nav-active' : ''} onClick={() => setWorkspace(role)}>{role === 'restaurant' ? <Store size={17} /> : role === 'courier' ? <Truck size={17} /> : <ClipboardList size={17} />}{role === 'restaurant' ? 'Kitchen' : role === 'courier' ? 'Courier' : 'Admin'}</button>)}
      </nav>
      <div className="header-actions">
        {(roles.includes('customer') || roles.includes('admin') || !authenticated) && <button className="bag-button" onClick={() => { setNotice(''); setModal('cart'); }} aria-label={`Open bag, ${count} items`}>
          <ShoppingBag size={20} /> <span>Bag</span>{count > 0 && <b>{count}</b>}
        </button>}
        {authenticated ? <button className="button button-dark sign-button" onClick={() => keycloak.logout({ redirectUri: window.location.origin + '/' })}><LogOut size={17} /> Sign out</button>
          : <button className="button button-dark sign-button" onClick={login}><LogIn size={17} /> Sign in</button>}
      </div>
    </div></header>

    {workspace ? <main className="page"><RoleWorkspace key={workspace} role={workspace} /></main> : <main className="page">
      <Hero onExplore={explore} onTrack={openTrack} />
      <section className="discovery" id="kitchens">
        <div className="section-heading"><div>
          <div className="section-kicker"><span /> THE KITCHEN DIRECTORY</div>
          <h2>Explore restaurants</h2>
          <p>Find something delicious in your neighborhood.</p>
        </div>
          <label className="search-box"><Search size={19} /><input value={query} onChange={e => setQuery(e.target.value)} placeholder="Search kitchens or menus" aria-label="Search kitchens or menus" /></label>
        </div>
        <div className="filter-row">
          <div className="categories">{categories.map(({ id, label, icon: Icon }) =>
            <button key={id} className={category === id ? 'category selected' : 'category'} onClick={() => setCategory(id)}><Icon size={16} />{label}</button>)}</div>
          <label className="city-select"><MapPin size={16} /><select value={city} onChange={e => setCity(e.target.value)} aria-label="Filter by city">
            <option value="all">All cities</option>{cities.map(c => <option key={c} value={c}>{c}</option>)}
          </select></label>
        </div>
        <div className="results-line"><span>{loading ? 'Loading kitchens…' : `${filtered.length} kitchen${filtered.length === 1 ? '' : 's'}`}</span>
          <span className={preview ? 'mode-pill' : 'mode-pill live'}><i />{preview ? 'Preview catalog' : 'Live catalog'}</span></div>
        {notice && !modal && <div className="notice">{notice}<button onClick={() => setNotice('')} aria-label="Dismiss"><X size={15} /></button></div>}
        {filtered.length ? <div className="restaurant-grid">{filtered.map(r => <RestaurantCard key={r.id} restaurant={r}
          onOpen={item => { setSelected(item); setNotice(''); setModal('menu'); }} />)}</div>
          : <div className="empty"><Search size={26} /><h3>No kitchens found</h3><p>Try another category, city, or search.</p>
            <button className="button button-ghost" onClick={() => { setQuery(''); setCity('all'); setCategory('all'); }}>Clear filters</button></div>}
      </section>
      <footer className="footer"><span>© BiteRoute</span><span>Food delivery workspace</span></footer>
    </main>}

    {modal === 'menu' && selected && <Modal title={selected.nom} subtitle={`${selected.adresse?.ville || 'Local kitchen'} · Menu`} onClose={close}>
      <div className="menu-list">{selected.menus.length ? selected.menus.map(menu => <div className="menu-item" key={menu.id}>
        <div><h3>{menu.nom}</h3><span>{money(menu.prix)}</span></div>
        <button className="add-button" onClick={() => addItem(menu)}><Plus size={16} /> Add</button>
      </div>) : <p>This kitchen has no menus yet.</p>}</div>
      {notice && <div className="notice">{notice}</div>}
      <button className="button button-dark full-button" onClick={() => { setNotice(''); setModal('cart'); }}>View bag · {count} items <ArrowRight size={17} /></button>
    </Modal>}

    {modal === 'cart' && <Modal title="Your bag" subtitle={cartRestaurant?.nom || 'Your selected items'} onClose={close}>
      {cart.length ? <>
        <div className="menu-list">{cart.map(item => <div className="menu-item" key={item.id}><div><h3>{item.nom}</h3><span>{money(Number(item.prix) * item.quantity)}</span></div>
          <div className="quantity"><button onClick={() => changeQuantity(item.id, -1)} aria-label="Remove one"><Minus size={15} /></button>{item.quantity}
            <button onClick={() => changeQuantity(item.id, 1)} aria-label="Add one"><Plus size={15} /></button></div></div>)}</div>
        <div className="total"><span>Total</span><strong>{money(total)}</strong></div>
        <button className="button button-dark full-button" onClick={() => { setNotice(''); setModal('checkout'); }}>Continue to checkout <ArrowRight size={17} /></button>
      </> : <div className="empty"><ShoppingBag size={30} /><h3>Your bag is empty</h3><p>Explore a kitchen and add a menu item.</p>
        <button className="button button-ghost" onClick={close}>Explore kitchens</button></div>}
    </Modal>}

    {modal === 'checkout' && <Modal title="Checkout" subtitle={`${cartRestaurant?.nom || ''} · ${money(total)}`} onClose={close}>
      {preview && <div className="notice">Preview items cannot be ordered. Sign in and select a live kitchen.</div>}
      {!authenticated && <button className="button button-dark full-button" onClick={login}><LogIn size={17} /> Sign in to continue</button>}
      {authenticated && <form className="form-stack" onSubmit={checkout}>
        {!keycloak.tokenParsed?.customer_id && <label>Customer ID <input value={customerId} onChange={e => setCustomerId(e.target.value)} placeholder="Customer ID for admin accounts" required pattern="[0-9]+" /></label>}
        <label>Delivery address <input value={address} onChange={e => setAddress(e.target.value)} required placeholder="Street, building, city" /></label>
        <label>Payment method <select value={method} onChange={e => setMethod(e.target.value)}><option value="CASH">Cash</option><option value="CARD">Card request</option></select></label>
        <button className="button button-dark full-button" disabled={busy || preview}>{busy ? 'Placing order…' : 'Place order'} <ArrowRight size={17} /></button>
      </form>}
      {notice && <div className="notice">{notice}</div>}
    </Modal>}

    {modal === 'orders' && <Modal title="My orders" subtitle="Your recent orders" onClose={close}>
      {!authenticated && <button className="button button-dark full-button" onClick={login}><LogIn size={17} /> Sign in</button>}
      {authenticated && !customerId && <label className="form-stack">Customer ID <input value={customerId} onChange={e => setCustomerId(e.target.value)} placeholder="Customer ID for admin accounts" /></label>}
      {savedOrders.length ? <div className="menu-list">{savedOrders.map(id => <button className="order-row" key={id}
        onClick={() => { setOrderId(String(id)); setModal('track'); track(id); }}>Order #{id}<ChevronRight size={18} /></button>)}</div>
        : <p className="muted">No orders saved yet.</p>}
      <button className="button button-ghost full-button" onClick={openTrack}><Truck size={17} /> Track by order ID</button>
    </Modal>}

    {modal === 'track' && <Modal title="Track an order" subtitle="Check your order and delivery progress" onClose={close}>
      {!authenticated && <button className="button button-dark full-button" onClick={login}><LogIn size={17} /> Sign in to track</button>}
      {authenticated && <form className="form-stack" onSubmit={e => { e.preventDefault(); track(); }}>
        {!keycloak.tokenParsed?.customer_id && <label>Customer ID <input value={customerId} onChange={e => setCustomerId(e.target.value)} required pattern="[0-9]+" /></label>}
        <label>Order ID <input value={orderId} onChange={e => setOrderId(e.target.value)} placeholder="Enter order ID" required pattern="[0-9]+" /></label>
        <button className="button button-dark full-button" disabled={busy}><Search size={17} /> {busy ? 'Loading…' : 'Find order'}</button>
      </form>}
      {tracked && <div className="tracking-details">
        <div><PackageCheck size={19} /><span>Order #{tracked.id}</span><strong>{tracked.status}</strong></div>
        <div><Truck size={19} /><span>Delivery</span><strong>{delivery?.status || 'Awaiting setup'}</strong></div>
        {delivery?.courierCin && <div><MapPin size={19} /><span>Courier</span><strong>{delivery.courierCin}</strong></div>}
        <div><CreditCard size={19} /><span>Payment</span><strong>{payment?.status || 'Not requested'}</strong></div>
        {delivery?.status === 'PICKED_UP' && <button className="button button-dark full-button" disabled={busy} onClick={confirmDelivery}><Check size={17} /> Confirm delivery</button>}
        {!payment && <button className="button button-ghost full-button" disabled={busy} onClick={requestPayment}>Request {method.toLowerCase()} payment</button>}
        {!['READY', 'CANCELED'].includes(tracked.status) && !['PICKED_UP', 'DELIVERED', 'CANCELED'].includes(delivery?.status) && <button className="button button-ghost full-button" disabled={busy} onClick={cancelOrder}>Cancel order</button>}
      </div>}
      {notice && <div className="notice">{notice}</div>}
    </Modal>}
  </div>;
}

createRoot(document.getElementById('root')).render(<App />);
