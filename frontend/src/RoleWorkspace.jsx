import React, { useEffect, useState } from 'react';
import { Activity, Bike, Check, ClipboardList, CreditCard, Plus, RefreshCw, Search, Store, Trash2, Users, X } from 'lucide-react';
import { api, keycloak, money } from './api';

const tabsByRole = {
  customer: [['profile', 'My profile', Users]],
  admin: [
    ['customers', 'Customers', Users], ['restaurants', 'Restaurants', Store], ['menus', 'Menus', ClipboardList],
    ['couriers', 'Couriers', Bike], ['orders', 'Orders', Search], ['payments', 'Payments', CreditCard],
    ['tickets', 'Kitchen tickets', ClipboardList], ['deliveries', 'Deliveries', Activity]
  ],
  restaurant: [['tickets', 'Kitchen tickets', ClipboardList], ['menus', 'Restaurant menu', Store], ['orders', 'Find order', Search]],
  courier: [['deliveries', 'Deliveries', Bike]]
};

const emptyForms = {
  customers: { nom: '', email: '', telephone: '', adresse: '' },
  restaurants: { nom: '', numero: '', rue: '', cite: '', ville: '' },
  menus: { restaurantId: '', nom: '', prix: '' },
  couriers: { cin: '', nom: '', telephone: '', disponible: true, longitude: '10.1815', latitude: '36.8065' }
};

function WorkspaceForm({ title, children, onSubmit, submitLabel, onCancel }) {
  return <form className="workspace-form" onSubmit={onSubmit}>
    <div className="workspace-form-title"><h3>{title}</h3>{onCancel && <button type="button" className="icon-button" onClick={onCancel} aria-label="Cancel edit"><X size={16} /></button>}</div>
    <div className="workspace-fields">{children}</div>
    <button className="button button-dark" type="submit"><Plus size={16} />{submitLabel}</button>
  </form>;
}

function Input({ label, value, onChange, type = 'text', required = true, step, disabled = false }) {
  return <label className="workspace-label">{label}<input type={type} value={value ?? ''} onChange={event => onChange(event.target.value)} required={required} step={step} disabled={disabled} /></label>;
}

function DataList({ rows, empty, children }) {
  if (!rows.length) return <div className="workspace-empty">{empty}</div>;
  return <div className="workspace-list">{rows.map((row, index) => <article className="workspace-card" key={row.id ?? row.cin ?? row.orderId ?? index}>{children(row)}</article>)}</div>;
}

export default function RoleWorkspace({ role }) {
  const tabs = tabsByRole[role] || [];
  const [tab, setTab] = useState(tabs[0]?.[0] || '');
  const [rows, setRows] = useState([]);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState('');
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({});
  const [restaurantId, setRestaurantId] = useState(() => role === 'restaurant' ? String(keycloak.tokenParsed?.restaurant_id || '') : '');
  const [lookupId, setLookupId] = useState('');
  const [lookup, setLookup] = useState(null);
  const [courierCin, setCourierCin] = useState(() => role === 'courier'
    ? String(keycloak.tokenParsed?.courier_cin || '')
    : localStorage.getItem('biteroute-courier-cin') || '');

  function setField(key, value) { setForm(current => ({ ...current, [key]: value })); }
  function setMessageFrom(error) { setMessage(error?.message || 'Request failed.'); }

  async function load() {
    setBusy(true); setMessage('');
    try {
      let result = [];
      if (tab === 'customers') result = await api('/customers');
      if (tab === 'profile') {
        const customerId = keycloak.tokenParsed?.customer_id;
        if (!customerId) throw new Error('Your Keycloak user needs a customer_id attribute to load this profile.');
        const profile = await api(`/customers/${customerId}`);
        setForm({ nom: profile.nom, email: profile.email, telephone: profile.telephone, adresse: profile.adresse });
        result = [];
      }
      if (tab === 'restaurants') result = await api('/restaurants');
      if (tab === 'menus') result = restaurantId ? await api(`/restaurants/${restaurantId}/menus`) : [];
      if (tab === 'couriers') result = await api('/courtiers');
      if (tab === 'orders' && role === 'admin') result = await api('/orders');
      if (tab === 'payments' && role === 'admin') result = await api('/payments');
      if (tab === 'tickets') {
        if (role === 'restaurant' && !restaurantId) throw new Error('Add a restaurant_id user attribute in Keycloak and sign in again.');
        result = role === 'restaurant' ? await api(`/tickets/restaurant/${restaurantId}`) : await api('/tickets');
      }
      if (tab === 'deliveries') result = role === 'courier'
        ? courierCin.trim() ? await api(`/deliveries/courier/${encodeURIComponent(courierCin.trim())}`) : []
        : await api('/deliveries');
      setRows(Array.isArray(result) ? result : []);
    } catch (error) { setMessageFrom(error); }
    finally { setBusy(false); }
  }

  useEffect(() => {
    setRows([]); setLookup(null); setMessage(''); setEditing(null);
    setForm(emptyForms[tab] ? { ...emptyForms[tab] } : {});
    if (!['menus'].includes(tab) || (tab === 'menus' && restaurantId)) load();
    // load is intentionally triggered by workspace selection and courier filter changes.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tab, restaurantId]);

  async function save(event) {
    event.preventDefault(); setBusy(true); setMessage('');
    try {
      let path = ''; let body = { ...form };
      if (tab === 'customers') path = editing ? `/customers/${editing}` : '/customers';
      if (tab === 'profile') {
        const customerId = keycloak.tokenParsed?.customer_id;
        if (!customerId) throw new Error('Your Keycloak user needs a customer_id attribute to update this profile.');
        path = `/customers/${customerId}`;
      }
      if (tab === 'restaurants') {
        path = editing ? `/restaurants/${editing}` : '/restaurants';
        body = { nom: form.nom, adresse: { numero: form.numero, rue: form.rue, cite: form.cite, ville: form.ville } };
      }
      if (tab === 'menus') {
        path = `/restaurants/${form.restaurantId || restaurantId}/menus${editing ? `/${editing}` : ''}`;
        body = { nom: form.nom, prix: Number(form.prix) };
      }
      if (tab === 'couriers') {
        path = editing ? `/courtiers/${editing}` : '/courtiers';
        body = { nom: form.nom, telephone: form.telephone, disponible: Boolean(form.disponible), location: { longitude: Number(form.longitude), latitude: Number(form.latitude) } };
        if (!editing) body.cin = form.cin;
      }
      const response = await api(path, { method: editing ? 'PUT' : 'POST', body: JSON.stringify(body) });
      if (tab === 'menus' && !restaurantId) setRestaurantId(String(form.restaurantId));
      setMessage(`${editing ? 'Updated' : 'Created'} successfully${response?.id ? ` · ID ${response.id}` : ''}.`);
      setEditing(null); setForm({ ...(emptyForms[tab] || {}) }); await load();
    } catch (error) { setMessageFrom(error); }
    finally { setBusy(false); }
  }

  function edit(row) {
    setEditing(tab === 'couriers' ? row.cin : row.id);
    if (tab === 'restaurants') setForm({ nom: row.nom || '', numero: row.adresse?.numero || '', rue: row.adresse?.rue || '', cite: row.adresse?.cite || '', ville: row.adresse?.ville || '' });
    else if (tab === 'couriers') setForm({ cin: row.cin, nom: row.nom, telephone: row.telephone, disponible: row.disponible, longitude: row.location?.longitude ?? '', latitude: row.location?.latitude ?? '' });
    else if (tab === 'menus') setForm({ restaurantId: row.restaurantId || restaurantId, nom: row.nom, prix: row.prix });
    else setForm({ nom: row.nom, email: row.email, telephone: row.telephone, adresse: row.adresse });
  }

  async function remove(path, label) {
    if (!window.confirm(`Delete this ${label}?`)) return;
    setBusy(true); setMessage('');
    try { await api(path, { method: 'DELETE' }); setMessage(`${label} deleted.`); await load(); }
    catch (error) { setMessageFrom(error); }
    finally { setBusy(false); }
  }

  async function updateTicket(ticket, state) {
    setBusy(true); setMessage('');
    try {
      const body = state === 'ACCEPTED' ? { preparingTime: new Date(Date.now() + 30 * 60000).toISOString().slice(0, 19) } : undefined;
      const path = role === 'restaurant'
        ? `/tickets/restaurant/${restaurantId}/${ticket.id}/status?state=${state}`
        : `/tickets/${ticket.id}/status?state=${state}`;
      await api(path, { method: 'PATCH', ...(body ? { body: JSON.stringify(body) } : {}) });
      setMessage(`Ticket #${ticket.id} updated to ${state}.`); await load();
    } catch (error) { setMessageFrom(error); }
    finally { setBusy(false); }
  }

  async function updateDelivery(delivery, status) {
    setBusy(true); setMessage('');
    try {
      const path = role === 'courier'
        ? `/deliveries/courier/${encodeURIComponent(courierCin)}/${delivery.id}/status?status=${status}`
        : `/deliveries/${delivery.id}/status?status=${status}`;
      await api(path, { method: 'PUT' }); setMessage(`Delivery #${delivery.id} updated to ${status}.`); await load();
    }
    catch (error) { setMessageFrom(error); }
    finally { setBusy(false); }
  }

  async function findRecord(event) {
    event.preventDefault(); setBusy(true); setMessage(''); setLookup(null);
    try {
      if (tab === 'orders') {
        const orderPath = role === 'restaurant' ? `/orders/restaurant/${restaurantId}/${lookupId}` : `/orders/${lookupId}`;
        const sagaPath = role === 'restaurant' ? `${orderPath}/saga` : `/orders/${lookupId}/saga`;
        const order = await api(orderPath);
        let saga = null; try { saga = await api(sagaPath); } catch { /* Older orders may not have a saga. */ }
        setLookup({ order, saga });
      } else setLookup(await api(`/payments/order/${lookupId}`));
    } catch (error) { setMessageFrom(error); }
    finally { setBusy(false); }
  }

  async function setPaymentStatus(status) {
    setBusy(true); setMessage('');
    try {
      const updated = await api(`/payments/${lookup.id}/status?status=${status}`, { method: 'PUT' });
      setLookup(updated); setRows(current => current.map(item => item.id === updated.id ? updated : item));
      setMessage(`Payment updated to ${status}.`);
    }
    catch (error) { setMessageFrom(error); }
    finally { setBusy(false); }
  }

  const title = role === 'admin' ? 'Admin operations' : role === 'restaurant' ? 'Restaurant workspace' : role === 'customer' ? 'Customer account' : 'Courier workspace';
  return <section className="workspace">
    <div className="workspace-heading"><div><span className="section-kicker"><span /> ROLE WORKSPACE</span><h1>{title}</h1><p>{role === 'admin' ? 'Manage BiteRoute services and review the delivery workflow.' : role === 'restaurant' ? 'Review kitchen tickets and move orders through preparation.' : 'Find your deliveries and update their progress.'}</p></div>
      <button className="button button-ghost" onClick={load} disabled={busy}><RefreshCw size={16} /> Refresh</button></div>
    <nav className="workspace-tabs">{tabs.map(([id, label, Icon]) => <button className={tab === id ? 'workspace-tab active' : 'workspace-tab'} key={id} onClick={() => setTab(id)}><Icon size={16} />{label}</button>)}</nav>
    {message && <div className="notice workspace-notice">{message}<button onClick={() => setMessage('')} aria-label="Dismiss"><X size={15} /></button></div>}

    {['customers', 'restaurants', 'menus', 'couriers'].includes(tab) && <div className="workspace-columns">
      <div>
        {tab === 'menus' && <label className="workspace-label restaurant-filter">Restaurant ID<input type="number" min="1" value={restaurantId} onChange={event => setRestaurantId(event.target.value)} placeholder="Enter restaurant ID" disabled={role === 'restaurant'} /></label>}
        {tab === 'menus' && !restaurantId ? <div className="workspace-empty">Enter a restaurant ID to load its menu items.</div> : <DataList rows={rows} empty={busy ? 'Loading…' : `No ${tab} found.`}>{row => <>
          <div className="workspace-card-copy"><strong>{row.nom || row.name || row.cin}</strong><span>{tab === 'customers' ? `${row.email} · #${row.id}` : tab === 'restaurants' ? `${row.adresse?.ville || ''} · #${row.id}` : tab === 'menus' ? `${money(row.prix)} · restaurant #${row.restaurantId}` : `${row.telephone} · ${row.disponible ? 'Available' : 'Busy'} · ${row.cin}`}</span></div>
          <div className="workspace-card-actions"><button className="tiny-action" onClick={() => edit(row)}>Edit</button><button className="tiny-action danger" onClick={() => remove(tab === 'couriers' ? `/courtiers/${row.cin}` : tab === 'menus' ? `/restaurants/${restaurantId}/menus/${row.id}` : `/${tab}/${row.id}`, tab.slice(0, -1))} aria-label={`Delete ${row.nom || row.cin}`}><Trash2 size={15} /></button></div>
        </>}</DataList>}
      </div>
      <WorkspaceForm title={`${editing ? 'Edit' : 'Add'} ${tab.slice(0, -1)}`} onSubmit={save} submitLabel={editing ? 'Save changes' : `Create ${tab.slice(0, -1)}`} onCancel={editing ? () => { setEditing(null); setForm({ ...(emptyForms[tab] || {}) }); } : null}>
        {tab === 'customers' && <><Input label="Name" value={form.nom} onChange={v => setField('nom', v)} /><Input label="Email" type="email" value={form.email} onChange={v => setField('email', v)} /><Input label="Phone" value={form.telephone} onChange={v => setField('telephone', v)} /><Input label="Address" value={form.adresse} onChange={v => setField('adresse', v)} /></>}
        {tab === 'restaurants' && <><Input label="Restaurant name" value={form.nom} onChange={v => setField('nom', v)} /><Input label="Street number" value={form.numero} onChange={v => setField('numero', v)} /><Input label="Street" value={form.rue} onChange={v => setField('rue', v)} /><Input label="District" value={form.cite} onChange={v => setField('cite', v)} /><Input label="City" value={form.ville} onChange={v => setField('ville', v)} /></>}
        {tab === 'menus' && <><Input label="Restaurant ID" type="number" value={form.restaurantId || restaurantId} onChange={v => setField('restaurantId', v)} disabled={role === 'restaurant'} /><Input label="Menu name" value={form.nom} onChange={v => setField('nom', v)} /><Input label="Price (TND)" type="number" step="0.01" value={form.prix} onChange={v => setField('prix', v)} /></>}
        {tab === 'couriers' && <><Input label="CIN" value={form.cin} onChange={v => setField('cin', v)} /><Input label="Name" value={form.nom} onChange={v => setField('nom', v)} /><Input label="Phone" value={form.telephone} onChange={v => setField('telephone', v)} /><Input label="Longitude" type="number" step="any" value={form.longitude} onChange={v => setField('longitude', v)} /><Input label="Latitude" type="number" step="any" value={form.latitude} onChange={v => setField('latitude', v)} /><label className="workspace-label">Availability<select value={String(form.disponible)} onChange={event => setField('disponible', event.target.value === 'true')}><option value="true">Available</option><option value="false">Busy</option></select></label></>}
      </WorkspaceForm>
    </div>}

    {tab === 'profile' && <div className="workspace-columns"><div className="workspace-empty">Update the contact and delivery details saved for your customer account.</div><WorkspaceForm title="My customer profile" onSubmit={save} submitLabel="Save profile"><Input label="Name" value={form.nom} onChange={v => setField('nom', v)} /><Input label="Email" type="email" value={form.email} onChange={v => setField('email', v)} /><Input label="Phone" value={form.telephone} onChange={v => setField('telephone', v)} /><Input label="Address" value={form.adresse} onChange={v => setField('adresse', v)} /></WorkspaceForm></div>}

    {tab === 'tickets' && <DataList rows={rows} empty={busy ? 'Loading tickets…' : 'No kitchen tickets yet.'}>{ticket => <>
      <div className="workspace-card-copy"><strong>Ticket #{ticket.id} · Order #{ticket.orderId || 'manual'} <span className={`status-pill status-${String(ticket.state).toLowerCase()}`}>{ticket.state}</span></strong><span>Restaurant #{ticket.restaurantId} · {ticket.lineItems?.length || 0} item lines{ticket.preparingTime ? ` · ready around ${ticket.preparingTime}` : ''}</span></div>
      <div className="workspace-card-actions">{ticket.state === 'CREATED' && <button className="tiny-action primary" disabled={busy} onClick={() => updateTicket(ticket, 'ACCEPTED')}>Accept</button>}{ticket.state === 'ACCEPTED' && <button className="tiny-action primary" disabled={busy} onClick={() => updateTicket(ticket, 'PREPARING')}>Start</button>}{ticket.state === 'PREPARING' && <button className="tiny-action primary" disabled={busy} onClick={() => updateTicket(ticket, 'READY')}>Ready</button>}{ticket.state === 'READY' && <button className="tiny-action primary" disabled={busy} onClick={() => updateTicket(ticket, 'PICKED_UP')}>Picked up</button>}{['CREATED', 'ACCEPTED', 'PREPARING'].includes(ticket.state) && <button className="tiny-action danger" disabled={busy} onClick={() => updateTicket(ticket, 'CANCELED')}>Cancel</button>}</div>
    </>}</DataList>}

    {tab === 'deliveries' && <>
      {role === 'courier' && <div className="courier-filter"><label className="workspace-label">Courier CIN<input value={courierCin} readOnly placeholder="Set courier_cin in Keycloak" /></label><button className="button button-dark" onClick={load} disabled={!courierCin || busy}><Search size={16} />Find my deliveries</button><span>{courierCin ? 'This identity comes from your signed-in Keycloak account.' : 'An admin must add the courier_cin user attribute in Keycloak, then you must sign in again.'}</span></div>}
      <DataList rows={rows} empty={busy ? 'Loading deliveries…' : 'No deliveries found.'}>{deliveryRow => <>
        <div className="workspace-card-copy"><strong>Delivery #{deliveryRow.id} <span className={`status-pill status-${String(deliveryRow.status).toLowerCase()}`}>{deliveryRow.status}</span></strong><span>Order #{deliveryRow.orderId} · {deliveryRow.deliveryAddress} · Courier {deliveryRow.courierCin || 'unassigned'}</span></div>
        <div className="workspace-card-actions">{deliveryRow.status === 'ASSIGNED' && <button className="tiny-action primary" disabled={busy} onClick={() => updateDelivery(deliveryRow, 'PICKED_UP')}>Picked up</button>}{deliveryRow.status === 'PICKED_UP' && <button className="tiny-action primary" disabled={busy} onClick={() => updateDelivery(deliveryRow, 'DELIVERED')}><Check size={14} />Delivered</button>}{['PENDING', 'ASSIGNED'].includes(deliveryRow.status) && <button className="tiny-action danger" disabled={busy} onClick={() => updateDelivery(deliveryRow, 'CANCELED')}>Cancel</button>}</div>
      </>}</DataList>
    </>}

    {['orders', 'payments'].includes(tab) && <div className="lookup-panel">
      {role === 'admin' && tab === 'orders' && <DataList rows={rows} empty={busy ? 'Loading orders…' : 'No orders found.'}>{order => <><div className="workspace-card-copy"><strong>Order #{order.id} <span className={`status-pill status-${String(order.status).toLowerCase()}`}>{order.status}</span></strong><span>Customer #{order.consumerId} · Restaurant #{order.restaurantId} · {order.lineItems?.length || 0} line items</span></div><button className="tiny-action" onClick={() => setLookupId(String(order.id))}>Use this ID</button></>}</DataList>}
      {role === 'admin' && tab === 'payments' && <DataList rows={rows} empty={busy ? 'Loading payments…' : 'No payment records found.'}>{paymentRow => <><div className="workspace-card-copy"><strong>Payment #{paymentRow.id} <span className={`status-pill status-${String(paymentRow.status).toLowerCase()}`}>{paymentRow.status}</span></strong><span>Order #{paymentRow.orderId} · Customer #{paymentRow.customerId} · {money(paymentRow.amount)}</span></div><button className="tiny-action" onClick={() => { setLookupId(String(paymentRow.orderId)); setLookup(paymentRow); }}>Manage</button></>}</DataList>}
      <form className="lookup-form" onSubmit={findRecord}><label className="workspace-label">Order ID<input type="number" min="1" value={lookupId} onChange={event => setLookupId(event.target.value)} placeholder="Enter an order ID" required /></label><button className="button button-dark" disabled={busy}><Search size={16} />{tab === 'orders' ? 'Find order' : 'Find payment'}</button></form>
      {lookup && tab === 'orders' && <div className="lookup-result"><h3>Order #{lookup.order.id} · {lookup.order.status}</h3><p>Customer #{lookup.order.consumerId} · Restaurant #{lookup.order.restaurantId} · {lookup.order.lineItems?.length || 0} line items</p>{lookup.saga && <p>Saga <strong>{lookup.saga.state}</strong>{lookup.saga.ticketId ? ` · ticket #${lookup.saga.ticketId}` : ''}{lookup.saga.deliveryId ? ` · delivery #${lookup.saga.deliveryId}` : ''}{lookup.saga.failureReason ? ` · ${lookup.saga.failureReason}` : ''}</p>}</div>}
      {lookup && tab === 'payments' && <div className="lookup-result"><h3>Payment #{lookup.id} · {lookup.status}</h3><p>Order #{lookup.orderId} · Customer #{lookup.customerId} · {money(lookup.amount)} · {lookup.method}</p>{lookup.status === 'PENDING' && <div className="workspace-card-actions"><button className="tiny-action primary" disabled={busy} onClick={() => setPaymentStatus('PAID')}>Mark paid</button><button className="tiny-action danger" disabled={busy} onClick={() => setPaymentStatus('FAILED')}>Mark failed</button></div>}</div>}
    </div>}
  </section>;
}
