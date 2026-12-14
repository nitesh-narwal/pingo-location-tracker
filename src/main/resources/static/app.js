'use strict';

const API = '/api/v1';
const PARK_KEY = 'pingo.parking';
const CACHE_KEY = 'pingo.reminders';
const MAX_ACCURACY_METERS = 150;
const MIN_CHECK_GAP_MS = 10000;
const WALK_METERS_PER_MINUTE = 80;
const SNOOZE_MINUTES = 10;
const TILES = 'https://tile.openstreetmap.org/{z}/{x}/{y}.png';
const TILE_OPTIONS = { maxZoom: 19, attribution: '© OpenStreetMap contributors' };
const KIND_COLOR = { ARRIVE: '#0e9f6e', LEAVE: '#f2622e' };
const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
const TEMPLATES = {
  home: { title: 'Leaving home', triggerOn: 'LEAVE', items: ['Keys', 'Wallet', 'Phone charger', 'ID card'] },
  shop: { title: 'Shopping list', triggerOn: 'ARRIVE', items: ['Milk', 'Bread', 'Eggs'] },
  pickup: { title: 'Pick up parcel', triggerOn: 'ARRIVE', oneTime: true, items: [] },
  stop: { title: 'My stop', triggerOn: 'ARRIVE', oneTime: true, alarm: true, items: [] },
  quiet: { title: 'Library', triggerOn: 'ARRIVE', quiet: true, items: [] },
  gym: { title: 'Gym bag', triggerOn: 'LEAVE', items: ['Shoes', 'Towel', 'Water bottle', 'Headphones'] },
  meds: { title: 'Take your medicine', triggerOn: 'ARRIVE', items: [] },
  airport: { title: 'Airport check-in', triggerOn: 'ARRIVE', items: ['Passport', 'Boarding pass', 'Power bank'] },
};
const RELATIVE = ['straight ahead', 'ahead on your right', 'on your right', 'behind you on the right', 'behind you',
  'behind you on the left', 'on your left', 'ahead on your left'];

const $ = (id) => document.getElementById(id);
const native = Native.available;

let accessToken = null;
let reminders = [];
let loaded = false; // the server (or the saved copy) has told us the reminders at least once
let position = null;
let watching = false; // the phone is being watched: by this page in a browser, by the app's service on Android
let watchId = null; // browser only
let pollTimer = null;
let wakeLock = null;
let lastCheck = 0;
let checking = false;
let registering = false;
let profile = null;
let tab = 'home';
let config = { registrationOpen: true, addressSearch: true };
const openIds = new Set(); // reminders shown expanded

// ---------------------------------------------------------------- API

class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

function csrfToken() {
  const match = document.cookie.match(/(?:^|; )csrfToken=([^;]*)/);
  return match ? match[1] : '';
}

async function send(path, { method = 'GET', body, headers = {} } = {}) {
  const all = { ...headers };
  if (body !== undefined) all['Content-Type'] = 'application/json';
  if (accessToken) all.Authorization = 'Bearer ' + accessToken;
  let res;
  try {
    res = await fetch(API + path, {
      method,
      headers: all,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch (e) {
    throw new Error('Cannot reach the server. Check your connection.');
  }
  const data = res.status === 204 ? null : await res.json().catch(() => null);
  if (!res.ok) throw new ApiError(res.status, (data && data.message) || `Request failed (${res.status})`);
  return data;
}

// The refresh token rotates on every use and replaying an old one ends every session,
// so only one refresh may run at a time, across tabs too.
let refreshing = null;
function refresh() {
  if (!refreshing) {
    const run = async () => {
      const data = await send('/auth/refresh', { method: 'POST', headers: { 'X-CSRF-Token': csrfToken() } });
      accessToken = data.accessToken;
    };
    refreshing = (navigator.locks ? navigator.locks.request('pingo-refresh', run) : run())
      .finally(() => { refreshing = null; });
  }
  return refreshing;
}

async function api(path, options) {
  try {
    return await send(path, options);
  } catch (err) {
    if (err.status !== 401) throw err;
    try {
      await refresh();
    } catch (refreshError) {
      if (refreshError.status === 401) showAuth();
      throw refreshError;
    }
    return send(path, options);
  }
}

// ---------------------------------------------------------------- helpers

function el(tag, props = {}, ...children) {
  const node = Object.assign(document.createElement(tag), props);
  node.append(...children.filter(Boolean));
  return node;
}

let toastTimer = null;
function toast(message, actionLabel, action) {
  $('toast-text').textContent = message;
  const button = $('toast-action');
  button.hidden = !action;
  button.textContent = actionLabel || '';
  button.onclick = () => { $('toast').hidden = true; action(); };
  $('toast').hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { $('toast').hidden = true; }, action ? 15000 : 4000);
}

function meters(a, b) {
  const rad = Math.PI / 180;
  const dLat = (b.latitude - a.latitude) * rad;
  const dLon = (b.longitude - a.longitude) * rad;
  const h = Math.sin(dLat / 2) ** 2
    + Math.cos(a.latitude * rad) * Math.cos(b.latitude * rad) * Math.sin(dLon / 2) ** 2;
  return 2 * 6371000 * Math.asin(Math.sqrt(h));
}

function formatDistance(m) {
  return m < 1000 ? `${Math.round(m)} m` : `${(m / 1000).toFixed(1)} km`;
}

/** Degrees clockwise from north. */
function bearing(from, to) {
  const rad = Math.PI / 180;
  const dLon = (to.longitude - from.longitude) * rad;
  const y = Math.sin(dLon) * Math.cos(to.latitude * rad);
  const x = Math.cos(from.latitude * rad) * Math.sin(to.latitude * rad)
    - Math.sin(from.latitude * rad) * Math.cos(to.latitude * rad) * Math.cos(dLon);
  return (Math.atan2(y, x) / rad + 360) % 360;
}

function compassName(from, to) {
  const names = ['north', 'north-east', 'east', 'south-east', 'south', 'south-west', 'west', 'north-west'];
  return names[Math.round(bearing(from, to) / 45) % 8];
}

/** Where a place lies: ahead, behind or to a side once the compass is turning, else a compass point. */
let sector = 0;
function direction(from, to) {
  const facing = Senses.compass.degrees;
  if (facing === null) return `to the ${compassName(from, to)}`;
  const relative = (bearing(from, to) - facing + 360) % 360;
  // a little hysteresis, so the words do not flicker while the phone sways on a boundary
  if (Math.abs(((relative - sector * 45 + 540) % 360) - 180) > 28) sector = Math.round(relative / 45) % 8;
  return RELATIVE[sector];
}

/** The arrow's angle on the screen: it points the way to walk once the compass is turning. */
function arrowAngle(from, to) {
  return bearing(from, to) - (Senses.compass.degrees ?? 0);
}

function walkTime(m) {
  if (m < 120 || m > 3500) return '';
  return `, ${Math.max(1, Math.round(m / WALK_METERS_PER_MINUTE))} min walk`;
}

function toPosition(p) {
  return {
    latitude: p.coords.latitude,
    longitude: p.coords.longitude,
    accuracy: p.coords.accuracy,
    at: Date.now(),
  };
}

/** The position, or null once it is too old to describe where the phone is now. */
function currentPosition() {
  return position && (watching || Date.now() - position.at < 120000) ? position : null;
}

/** True while the watch has given us a position we can use without asking again. */
function hasLiveFix() {
  return watching && position !== null;
}

function locate() {
  if (hasLiveFix() && Date.now() - position.at < 30000) return Promise.resolve(position);
  if (native) return Native.fix();
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation || !window.isSecureContext) {
      reject(new Error('Location needs https (see README)'));
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (p) => resolve(toPosition(p)),
      (e) => {
        // A running watch can starve one-off requests on a still phone; its last fix is current then.
        if (e.code !== 1 && hasLiveFix()) resolve(position);
        else reject(new Error(e.code === 1 ? 'Location permission is blocked' : 'Could not get your location'));
      },
      { enableHighAccuracy: true, timeout: hasLiveFix() ? 5000 : 20000, maximumAge: 10000 });
  });
}

// ---------------------------------------------------------------- views and auth

function darkScheme() {
  return window.matchMedia('(prefers-color-scheme: dark)').matches;
}

/** Light status bar icons over the dark photo, dark ones over a light map. */
function paintBar() {
  Native.bar($('app-view').hidden || tab === 'home' || darkScheme());
}

/** The page lets go of the phone. The Android app's service carries on by itself. */
function haltPage() {
  if (watchId !== null) navigator.geolocation.clearWatch(watchId);
  watchId = null;
  clearInterval(pollTimer);
  releaseWakeLock();
  if (!native) {
    watching = false;
    setWatchButton(false);
    $('gps').textContent = 'Location off';
  }
}

function showAuth() {
  haltPage();
  accessToken = null;
  reminders = [];
  loaded = false;
  profile = null;
  openIds.clear();
  $('list').replaceChildren();
  $('alerts').replaceChildren();
  Senses.alarm.stop();
  for (const dialog of document.querySelectorAll('dialog[open]')) dialog.close();
  Scene.dial.clear();
  $('splash').hidden = true;
  $('app-view').hidden = true;
  $('auth-view').hidden = false;
  syncCompass();
  paintBar();
  Scene.playMoments();
}

async function showApp() {
  const entering = $('app-view').hidden;
  Scene.stopMoments();
  $('splash').hidden = true;
  $('auth-view').hidden = true;
  $('app-view').hidden = false;
  Scene.setSky($('sky'));
  paintSenses();
  paintFootnote();
  if (entering) {
    showTab('home');
    window.scrollTo(0, 0);
    Scene.dial.intro();
  }
  $('empty').hidden = true;
  document.querySelector('.list-title').hidden = true;
  if (!loaded) skeleton();
  renderPark();
  updateScene();
  if (accessToken) await load().catch((e) => toast(e.message));
  else useSavedCopy();
  locateQuietly();
  startNative();
  syncCompass();
}

function setRegistering(on) {
  registering = on;
  $('name-row').hidden = !on;
  $('name-row').querySelector('input').required = on;
  $('auth-title').textContent = on ? 'Create account' : 'Sign in';
  $('auth-submit').textContent = on ? 'Create account' : 'Sign in';
  $('auth-switch').textContent = on ? 'I already have an account' : 'Create an account';
}

function applyConfig() {
  $('auth-switch').hidden = !config.registrationOpen;
  $('auth-note').hidden = config.registrationOpen;
  if (!config.registrationOpen) setRegistering(false);
  $('search').closest('.search').hidden = !config.addressSearch;
}

async function loadConfig() {
  try {
    const res = await fetch(API + '/config');
    if (res.ok) config = { ...config, ...(await res.json()) };
  } catch (e) {
    // offline: the defaults stand
  }
  applyConfig();
}

$('auth-switch').onclick = () => setRegistering(!registering);

$('auth-form').onsubmit = async (event) => {
  event.preventDefault();
  const form = new FormData(event.target);
  const credentials = { email: form.get('email'), password: form.get('password') };
  $('auth-submit').disabled = true;
  try {
    if (registering) {
      await send('/auth/register', { method: 'POST', body: { ...credentials, fullName: form.get('fullName') } });
      setRegistering(false);
    }
    const data = await send('/auth/login', { method: 'POST', body: credentials });
    accessToken = data.accessToken;
    event.target.reset();
    await showApp();
  } catch (e) {
    toast(e.message);
  } finally {
    $('auth-submit').disabled = false;
  }
};

/** Signing out or deleting the account takes the places off the phone too. */
function forgetEverything() {
  try {
    localStorage.removeItem(PARK_KEY);
    localStorage.removeItem(CACHE_KEY);
  } catch (e) {
    // storage blocked: nothing was saved
  }
  Native.wipe();
}

$('logout').onclick = async () => {
  try {
    await send('/auth/logout', { method: 'POST', headers: { 'X-CSRF-Token': csrfToken() } });
  } catch (e) {
    toast('Could not reach the server; you may still be signed in');
    return;
  }
  forgetEverything();
  showAuth();
};

// ---------------------------------------------------------------- tabs

function showTab(name) {
  tab = name;
  $('home-view').hidden = name !== 'home';
  $('map-view').hidden = name !== 'map';
  for (const button of document.querySelectorAll('.tab')) {
    if (button.dataset.tab === name) button.setAttribute('aria-current', 'page');
    else button.removeAttribute('aria-current');
  }
  paintBar();
  syncCompass();
  if (name === 'map') renderOverview(true);
  else updateScene(); // the dial can only be measured while it is on screen
}

for (const button of document.querySelectorAll('.tab')) button.onclick = () => showTab(button.dataset.tab);

// ---------------------------------------------------------------- compass

/** The compass only runs while the dial is on screen, which keeps the battery for the watch. */
function syncCompass() {
  const wanted = !$('app-view').hidden && tab === 'home' && document.visibilityState === 'visible'
    && !!Native.prefs().compass && !$('home-view').hidden;
  if (wanted) Senses.compass.start();
  else Senses.compass.stop();
}

let headingFrame = 0;
Senses.compass.listen(() => {
  if (headingFrame) return;
  headingFrame = requestAnimationFrame(() => {
    headingFrame = 0;
    paintHeading();
  });
});

function paintHeading() {
  const heading = Senses.compass.running ? Senses.compass.degrees : null;
  const dial = $('dial');
  dial.classList.toggle('turning', heading !== null);
  // Vestibular comfort: with reduced motion the words follow the compass, the dial stays put.
  dial.style.setProperty('--h', `${heading === null || Scene.calm() ? 0 : -Senses.compass.turned}deg`);
  if ($('app-view').hidden || tab !== 'home') return;
  Scene.setText($('headline'), headline(currentPosition()));
  updateDistances();
  renderPark();
}

// ---------------------------------------------------------------- the dial and headline

function headline(here) {
  if (!loaded) return accessToken ? '' : 'You are offline. Parking and sharing still work.';
  if (!reminders.length) return 'Add the first place you want to remember.';
  const on = reminders.filter((r) => r.enabled);
  if (!on.length) return 'All your reminders are switched off.';
  if (!here) {
    return on.length === 1 ? 'One reminder is waiting for you.' : `${on.length} reminders are waiting for you.`;
  }
  const [nearest] = on.map((r) => ({ r, away: meters(here, r) })).sort((a, b) => a.away - b.away);
  if (nearest.away <= nearest.r.radiusMeters) return `“${nearest.r.title}” is right here.`;
  return `“${nearest.r.title}” is ${formatDistance(nearest.away)} ${direction(here, nearest.r)}.`;
}

function dialEntry(id, here, place, extra) {
  const away = meters(here, place);
  return {
    id,
    distance: away,
    bearing: bearing(here, place),
    ...extra,
    label: `${extra.name}, ${formatDistance(away)} ${compassName(here, place)}`,
  };
}

function updateScene() {
  if ($('app-view').hidden) return;
  const here = currentPosition();
  Scene.setText($('headline'), headline(here));
  $('dial').classList.toggle('located', !!here);
  const entries = [];
  if (here) {
    entries.push(...reminders
      .map((r) => dialEntry(r.id, here, r, {
        name: r.title,
        kind: r.triggerOn === 'LEAVE' ? 'leave' : 'arrive',
        off: !r.enabled,
        src: Scene.thumb(r.title),
      }))
      .sort((a, b) => a.distance - b.distance)
      .slice(0, 9));
    const spot = savedParking();
    if (spot) entries.push(dialEntry('car', here, spot, { name: 'Your car', kind: 'car' }));
  }
  Scene.dial.update(entries, pickFromDial);
}

function pickFromDial(id) {
  if (id === 'car') {
    $('park').scrollIntoView({ behavior: 'smooth', block: 'center' });
    return;
  }
  const row = [...$('list').children].find((node) => node.dataset.id === id);
  if (!row) return;
  if (!row.classList.contains('open')) row.querySelector('.summary').click();
  row.scrollIntoView({ behavior: 'smooth', block: 'center' });
  row.classList.add('flash');
  setTimeout(() => row.classList.remove('flash'), 1600);
}

/** What the phone's features are doing, as small buttons under the dial. */
function paintSenses() {
  const prefs = Native.prefs();
  $('sense-compass').setAttribute('aria-pressed', String(!!prefs.compass));
  $('sense-voice').setAttribute('aria-pressed', String(!!prefs.speak));
  $('sense-voice').hidden = !Senses.voice.supported;
  $('sense-car').hidden = !native;
  $('sense-car').setAttribute('aria-pressed', String(!!prefs.carAddress));
  $('sense-car').title = prefs.carName ? `Parking is saved when the phone leaves ${prefs.carName}` : 'Car Bluetooth';
  $('awake-row').hidden = native;
}

function paintFootnote() {
  $('footnote').textContent = native
    ? 'Pingo keeps watching with the screen off. Your position stays on this phone.'
    : 'Alerts only work while Pingo is open on screen. The Android app also watches with the screen off.';
}

function togglePref(key, message) {
  const next = !Native.prefs()[key];
  Native.setPref(key, next);
  paintSenses();
  if ($('settings').open) renderSettings();
  if (key === 'compass') syncCompass();
  toast(message(next));
}

$('sense-compass').onclick = () => togglePref('compass', (on) => (on ? 'Compass on: the dial turns with you' : 'Compass off: north is up'));
$('sense-voice').onclick = () => togglePref('speak', (on) => (on ? 'Alerts will be spoken' : 'Alerts will be silent'));
$('sense-car').onclick = () => openSettings();

// ---------------------------------------------------------------- reminders

async function load() {
  const page = await api('/reminders?size=200&sort=createdAt,desc');
  reminders = page.content;
  loaded = true;
  $('offline').hidden = true;
  remember();
  render();
}

/** The last list stays on the phone, so the app opens with places even without a connection. */
function remember() {
  try {
    localStorage.setItem(CACHE_KEY, JSON.stringify(reminders));
  } catch (e) {
    // storage full or blocked: the list simply is not kept
  }
  Native.sync(reminders.map((r) => ({
    id: r.id,
    title: r.title,
    latitude: r.latitude,
    longitude: r.longitude,
    radiusMeters: r.radiusMeters,
    enabled: r.enabled,
    triggerOn: r.triggerOn,
    oneTime: r.oneTime,
    alarm: r.alarm,
    quiet: r.quiet,
    activeDays: r.activeDays,
    activeFrom: r.activeFrom,
    activeUntil: r.activeUntil,
    items: r.items.map((item) => ({ id: item.id, content: item.content, done: item.done })),
  })));
}

function useSavedCopy() {
  try {
    const saved = JSON.parse(localStorage.getItem(CACHE_KEY));
    if (Array.isArray(saved)) {
      reminders = saved;
      loaded = true;
      render();
    }
  } catch (e) {
    // nothing saved yet
  }
  $('offline').hidden = false;
}

/** Grey placeholders in the shape of the cards, while the first list is on its way. */
function skeleton() {
  const bone = (name) => el('span', { className: `bone ${name}` });
  $('list').replaceChildren(...[0, 1, 2].map(() => el('li', { className: 'reminder skeleton' },
    bone('pic'),
    el('span', { className: 'info' }, bone('line'), bone('line short')))));
}

/** Run a change, then show what the server now holds (also after a failure). */
async function change(action) {
  try {
    await action();
  } catch (e) {
    toast(e.message);
  }
  await load().catch(() => {});
}

function describe(r) {
  const parts = [r.triggerOn === 'LEAVE' ? 'When leaving' : 'When arriving'];
  if (r.oneTime) parts.push('once');
  if (r.activeFrom) parts.push(`${r.activeFrom}–${r.activeUntil}`);
  if (r.activeDays.length < 7) {
    parts.push(r.activeDays.map((d) => d[0] + d.slice(1, 3).toLowerCase()).join(' '));
  }
  if (r.alarm) parts.push('Alarm');
  if (r.quiet) parts.push('Quiet');
  return parts;
}

function chip(text) {
  if (text === 'Alarm') return el('span', { className: 'chip alarm' }, Scene.icon('alarm'), text);
  if (text === 'Quiet') return el('span', { className: 'chip quiet' }, Scene.icon('moon-stars'), text);
  return el('span', { className: 'chip', textContent: text });
}

function itemRow(path, item) {
  return el('li', {},
    el('label', {},
      el('input', {
        type: 'checkbox',
        className: 'tick',
        checked: item.done,
        onchange: (e) => {
          Senses.haptic('tick');
          change(() => api(`${path}/items/${item.id}`, { method: 'PUT', body: { done: e.target.checked } }));
        },
      }),
      el('span', { className: item.done ? 'done' : '', textContent: item.content })),
    el('button', {
      type: 'button',
      className: 'remove',
      ariaLabel: `Remove ${item.content}`,
      onclick: () => change(() => api(`${path}/items/${item.id}`, { method: 'DELETE' })),
    }, Scene.icon('x')));
}

/** Opens the phone's maps app with a walking route; nothing is sent until the person taps it. */
function directionsUrl(r) {
  return `https://www.google.com/maps/dir/?api=1&destination=${r.latitude},${r.longitude}&travelmode=walking`;
}

function card(r) {
  const path = `/reminders/${r.id}`;
  const open = openIds.has(r.id);
  const left = r.items.filter((item) => !item.done).map((item) => item.content);

  const summary = el('button', { type: 'button', className: 'summary' },
    el('img', { className: 'thumb', src: Scene.thumb(r.title), alt: '', width: 60, height: 60 }),
    el('span', { className: 'info' },
      el('strong', { textContent: r.title }),
      el('span', { className: 'where', hidden: true },
        Scene.icon('arrow', 'heading'),
        el('span', { className: 'distance' })),
      el('span', { className: 'chips' }, ...describe(r).map(chip)),
      left.length ? el('span', { className: 'preview', textContent: left.join(', ') }) : null));

  const toggle = el('input', {
    type: 'checkbox',
    className: 'switch',
    checked: r.enabled,
    ariaLabel: 'Reminder on',
    onchange: () => change(() => api(`${path}/toggle`, { method: 'PATCH' })),
  });

  const input = el('input', { className: 'add-input', placeholder: 'Add item', maxLength: 500, required: true });
  input.dataset.id = r.id;
  const add = el('form', {
    className: 'add',
    onsubmit: (e) => {
      e.preventDefault();
      const content = input.value.trim();
      if (!content) return;
      input.value = '';
      change(() => api(`${path}/items`, { method: 'POST', body: { content } }));
    },
  }, input, el('button', { className: 'btn tonal', textContent: 'Add' }));

  const details = el('div', { className: 'details' },
    el('div', { className: 'details-clip' },
      el('div', { className: 'details-body' },
        el('ul', { className: 'items' }, ...r.items.map((item) => itemRow(path, item))),
        add,
        el('div', { className: 'card-actions' },
          el('span', { className: 'muted', textContent: `Alerts within ${formatDistance(r.radiusMeters)}` }),
          el('a', { className: 'btn small', href: directionsUrl(r), target: '_blank', rel: 'noopener noreferrer' },
            Scene.icon('person-simple-walk'), 'Directions'),
          el('button', { type: 'button', className: 'btn small', onclick: () => openEditor(r) },
            Scene.icon('pencil-simple'), 'Edit'),
          el('button', { type: 'button', className: 'btn small quiet-danger', onclick: () => askDelete(r) },
            Scene.icon('trash'), 'Delete')))));
  details.inert = !open;

  const row = el('li', {
    className: ['reminder', r.triggerOn === 'LEAVE' ? 'leave' : 'arrive', r.enabled ? '' : 'off', open ? 'open' : '']
      .filter(Boolean).join(' '),
  }, summary, toggle, details);
  row.dataset.id = r.id;

  summary.setAttribute('aria-expanded', String(open));
  summary.onclick = () => {
    const show = !openIds.has(r.id);
    if (show) openIds.add(r.id);
    else openIds.delete(r.id);
    row.classList.toggle('open', show);
    details.inert = !show;
    summary.setAttribute('aria-expanded', String(show));
  };
  return row;
}

/** Nearest first once the position is known. Text half typed into a checklist survives. */
function render() {
  const here = currentPosition();
  const sorted = here ? [...reminders].sort((a, b) => meters(here, a) - meters(here, b)) : reminders;
  const list = $('list');
  const typed = new Map([...list.querySelectorAll('.add-input')]
    .filter((input) => input.value)
    .map((input) => [input.dataset.id, input.value]));
  const focused = document.activeElement?.classList.contains('add-input') ? document.activeElement.dataset.id : null;

  Scene.flip(list, () => {
    list.replaceChildren(...sorted.map(card));
    for (const input of list.querySelectorAll('.add-input')) {
      if (typed.has(input.dataset.id)) input.value = typed.get(input.dataset.id);
      if (input.dataset.id === focused) input.focus({ preventScroll: true });
    }
  });
  $('empty').hidden = reminders.length > 0;
  document.querySelector('.list-title').hidden = !reminders.length;
  updateDistances();
  updateScene();
  if (!$('map-view').hidden) renderOverview(false);
}

/** Updated in place: rebuilding the list on every GPS fix would wipe whatever is being typed. */
function updateDistances() {
  const here = currentPosition();
  for (const row of $('list').children) {
    const r = reminders.find((x) => x.id === row.dataset.id);
    if (!r) continue;
    row.querySelector('.where').hidden = !here;
    if (!here) continue;
    const away = meters(here, r);
    row.querySelector('.distance').textContent = `${formatDistance(away)} away${walkTime(away)}`;
    row.querySelector('.heading').style.rotate = `${arrowAngle(here, r)}deg`;
  }
}

function askDelete(r) {
  $('confirm-title').textContent = `Delete “${r.title}”?`;
  $('confirm-yes').onclick = () => {
    Scene.closeSheet($('confirm'));
    openIds.delete(r.id);
    change(() => api(`/reminders/${r.id}`, { method: 'DELETE' }));
  };
  Scene.openSheet($('confirm'));
}

// ---------------------------------------------------------------- watching and alerts

/** A new fix: the list is re-sorted only when we did not know where we were before. */
function adopt(fix) {
  const first = currentPosition() === null;
  position = fix;
  if (first && loaded && !document.activeElement?.closest('#list')) {
    render();
  } else {
    updateDistances();
    updateScene();
  }
  renderPark();
  moveMe();
}

function describeSignal(fix) {
  return fix.accuracy > MAX_ACCURACY_METERS
    ? `Weak signal (±${Math.round(fix.accuracy)} m), waiting`
    : `Watching (±${Math.round(fix.accuracy)} m)`;
}

function onPosition(p) {
  const fix = toPosition(p);
  $('gps').textContent = describeSignal(fix);
  adopt(fix);
  check();
}

/** Browser only: the server decides. The Android app decides on the phone and sends nothing. */
async function check() {
  if (native || !watching || checking || !position || position.accuracy > MAX_ACCURACY_METERS) return;
  if (Date.now() - lastCheck < MIN_CHECK_GAP_MS) return;
  checking = true;
  lastCheck = Date.now();
  Scene.dial.ripple();
  try {
    const alerts = await api('/geofence/check', {
      method: 'POST',
      body: {
        latitude: position.latitude,
        longitude: position.longitude,
        timeZone: Intl.DateTimeFormat().resolvedOptions().timeZone,
      },
    });
    if (alerts.length) {
      alerts.forEach(announce);
      await load();
    }
  } catch (e) {
    $('gps').textContent = `Check failed: ${e.message}`;
  } finally {
    checking = false;
  }
}

// A phone that is not moving sends no new fixes, yet a time window may open meanwhile.
function poll() {
  if (native || !watching) return;
  if (position && Date.now() - position.at < 60000) check();
  else navigator.geolocation.getCurrentPosition(onPosition, () => {}, { enableHighAccuracy: true });
}

/** Checklist rows of an alert; ticking one ticks the same item on the reminder. */
function alertItems(alert, box) {
  const reminder = reminders.find((r) => r.id === alert.reminderId);
  return alert.items.map((content, i) => {
    const item = reminder?.items.find((x) => !x.done && x.content === content);
    const tick = el('input', { type: 'checkbox', className: 'tick', disabled: !item });
    tick.onchange = () => {
      Senses.haptic('tick');
      change(() => api(`/reminders/${reminder.id}/items/${item.id}`, { method: 'PUT', body: { done: tick.checked } }));
      if ([...box.querySelectorAll('.tick')].every((other) => other.checked)) finish(box);
    };
    const row = el('li', {}, el('label', {}, tick, el('span', { textContent: content })));
    row.style.setProperty('--i', i);
    return row;
  });
}

/** Everything ticked: say so, then get out of the way. An alarm waits for its own button. */
function finish(box) {
  if (box.classList.contains('alarm')) return;
  Senses.haptic('done');
  box.append(el('div', { className: 'alert-done' }, Scene.icon('check-circle'), el('span', { textContent: 'All set' })));
  setTimeout(() => dismiss(box), 1200);
}

function dismiss(box) {
  if (!box) return;
  if (box.classList.contains('alarm')) Senses.alarm.stop();
  box.remove();
  if (!$('alerts').children.length && $('alerts').open) $('alerts').close();
}

/** The alert was dealt with from a notification: it goes away here too. */
function dismissAlert(reminderId) {
  for (const box of [...$('alerts').querySelectorAll('.alert')]) {
    if (box.dataset.id === reminderId) dismiss(box);
  }
}

function snooze(alert, box) {
  dismiss(box);
  if (native) Native.snooze(alert.reminderId, SNOOZE_MINUTES);
  else setTimeout(() => announce(alert), SNOOZE_MINUTES * 60000);
  toast(`Reminding you again in ${SNOOZE_MINUTES} minutes`);
}

function spoken(alert) {
  const lead = alert.triggerOn === 'LEAVE' ? 'Before you go' : 'You are here';
  return `${lead}: ${alert.title}.${alert.items.length ? ` Remember ${alert.items.join(', ')}.` : ''}`;
}

async function announce(alert) {
  const leaving = alert.triggerOn === 'LEAVE';
  const ringing = !!alert.alarm;
  const heading = `${leaving ? 'Before you go' : 'You are here'}: ${alert.title}`;
  const box = el('article', { className: `alert ${leaving ? 'leave' : 'arrive'}${ringing ? ' alarm' : ''}` },
    el('img', { className: 'alert-photo', src: Scene.photo(alert.title), alt: '' }));
  box.dataset.id = alert.reminderId;
  box.append(el('div', { className: 'alert-body' },
    el('span', { className: 'alert-ping' }, Scene.icon(ringing ? 'alarm' : 'bell-ringing')),
    el('h2', { textContent: heading }),
    alert.items.length ? el('ul', { className: 'alert-items' }, ...alertItems(alert, box)) : null,
    el('div', { className: 'alert-actions' },
      el('button', { type: 'button', className: 'btn light', textContent: ringing ? 'Stop alarm' : 'Got it', onclick: () => dismiss(box) }),
      leaving ? null : el('button', {
        type: 'button', className: 'btn ghost', textContent: `In ${SNOOZE_MINUTES} min`, onclick: () => snooze(alert, box),
      }))));
  $('alerts').prepend(box);
  // A modal dialog sits above everything, including an open editor.
  if (!$('alerts').open) $('alerts').showModal();
  if (native) return; // the app already showed its notification and made the sounds, also with the screen off
  if (ringing) Senses.alarm.start();
  else Senses.haptic('alert');
  if (Native.prefs().speak) Senses.voice.say(spoken(alert));


  if (window.Notification && Notification.permission === 'granted') {
    const registration = await navigator.serviceWorker?.getRegistration();
    registration?.showNotification(heading, {
      body: alert.items.join(', '),
      tag: alert.reminderId,
      icon: '/icons/icon-192.png',
      vibrate: [300, 150, 300],
    });
  }
}

$('alerts').addEventListener('cancel', (e) => {
  e.preventDefault();
  dismiss($('alerts').firstElementChild);
});

async function keepAwake() {
  if (native || !watching || !$('awake').checked || !navigator.wakeLock) return;
  try {
    wakeLock = await navigator.wakeLock.request('screen');
  } catch (e) {
    wakeLock = null; // low battery or not allowed: watching still works
  }
}

function releaseWakeLock() {
  wakeLock?.release().catch(() => {});
  wakeLock = null;
}

function setWatchButton(on) {
  $('watch-label').textContent = on ? 'Stop watching' : 'Start watching';
  $('watch-icon').setAttribute('href', on ? '#i-stop-fill' : '#i-broadcast');
  $('dial').classList.toggle('watching', on);
}

async function startWatching() {
  Senses.alarm.prime();
  Senses.compass.prime();
  if (native) {
    startNativeWatching(true);
    return;
  }
  if (!navigator.geolocation || !window.isSecureContext) {
    toast('Location needs https (see README)');
    return;
  }
  if (window.Notification && Notification.permission === 'default') {
    await Notification.requestPermission();
  }
  $('gps').textContent = 'Finding you…';
  watching = true;
  setWatchButton(true);
  lastCheck = 0;
  watchId = navigator.geolocation.watchPosition(onPosition, (e) => {
    if (e.code === 1) {
      stopWatching();
      toast('Location permission is blocked. Allow it in site settings.');
    } else {
      $('gps').textContent = 'No location signal yet';
    }
  }, { enableHighAccuracy: true, maximumAge: 5000 });
  clearInterval(pollTimer); // never two timers, however often watching is started
  pollTimer = setInterval(poll, 15000);
  keepAwake();
}

function stopWatching() {
  if (native) {
    Native.watch(false);
    Native.setPref('watch', false);
    watching = false;
    setWatchButton(false);
    $('gps').textContent = 'Location off';
    return;
  }
  haltPage();
}

$('watch').onclick = () => (watching ? stopWatching() : startWatching());
$('awake').onchange = () => ($('awake').checked ? keepAwake() : releaseWakeLock());

document.addEventListener('visibilitychange', () => {
  syncCompass();
  if (document.visibilityState !== 'visible') return;
  keepAwake();
  poll();
  if (native && !$('app-view').hidden) {
    drainNative();
    refreshIfStale();
  }
});

/** Shows what is around you without a permission prompt: only if location is already allowed. */
async function locateQuietly() {
  if (native) return;
  try {
    const permission = await navigator.permissions?.query({ name: 'geolocation' });
    if (permission?.state === 'granted' && window.isSecureContext && !watching) adopt(await locate());
  } catch (e) {
    // the dial simply stays empty until the user starts watching
  }
}

// ---------------------------------------------------------------- the Android app

function permissionsReady(perms) {
  return perms.location === 'foreground' || perms.location === 'always';
}

function startNativeWatching(asked) {
  const perms = Native.permissions();
  if (!permissionsReady(perms)) {
    if (asked || !Native.prefs().primerSeen) showPrimer();
    return;
  }
  if (Native.watch(true)) {
    Native.setPref('watch', true);
    watching = true;
    setWatchButton(true);
    if (!position) $('gps').textContent = 'Finding you…';
  } else {
    toast('Pingo could not start watching. See Settings, This phone.');
  }
}

function showPrimer() {
  Native.setPref('primerSeen', true);
  Scene.openSheet($('primer'));
}

$('primer-go').onclick = () => {
  Scene.closeSheet($('primer'));
  Native.ask('all');
};
$('primer-later').onclick = () => Scene.closeSheet($('primer'));

/** The page opens: pick the app's state up and start watching without being asked again. */
function startNative() {
  if (!native) return;
  const info = Native.info();
  watching = !!info.watching;
  setWatchButton(watching);
  if (info.lastFix && !position) adopt(info.lastFix);
  drainNative();
  if (!watching && Native.prefs().watch !== false) startNativeWatching(false);
  else if (!Native.prefs().primerSeen && !permissionsReady(Native.permissions())) showPrimer();
}

/** One-time reminders that fired on the phone are switched off on the server too. */
async function retire(id) {
  const reminder = reminders.find((r) => r.id === id);
  if (!reminder || !reminder.enabled || !accessToken) return;
  await change(() => api(`/reminders/${id}/toggle`, { method: 'PATCH' }));
}

function adoptSpot(spot) {
  const mine = savedParking();
  if (mine && mine.savedAt >= spot.savedAt) return;
  storeParking(spot);
  toast('Parking spot saved');
}

function onIntent(data) {
  if ($('app-view').hidden || !data) return;
  if (data.action === 'park') $('park-save').click();
  else if (data.action === 'share') $('share').click();
  else if (data.action === 'new') openEditor();
}

/** Reloads the reminders when the page comes back to the front, but not twice in a row. */
let refreshedAt = 0;
function refreshIfStale() {
  if (!accessToken || !loaded || Date.now() - refreshedAt < 5000) return;
  refreshedAt = Date.now();
  load().catch(() => {});
}

/** Everything that happened while the page was closed. */
function drainNative() {
  for (const event of Native.drain()) {
    if (event.type === 'fired') retire(event.data.id);
    else if (event.type === 'park') adoptSpot(event.data);
    else if (event.type === 'intent') onIntent(event.data);
    else if (event.type === 'alert' && Date.now() - event.data.at < 10 * 60000) announce(event.data);
  }
}

function onBack() {
  const top = [...document.querySelectorAll('dialog[open]')].pop();
  if (top) {
    if (top.id === 'alerts') dismiss(top.firstElementChild);
    else Scene.closeSheet(top);
    return true;
  }
  if (!$('app-view').hidden && tab === 'map') {
    showTab('home');
    return true;
  }
  return false;
}

if (native) {
  Native.on('fix', (fix) => {
    $('gps').textContent = describeSignal(fix);
    Scene.dial.ripple();
    adopt(fix);
  });
  Native.on('alert', (alert) => {
    if ($('app-view').hidden) return false; // not signed in: the app shows its notification instead
    announce(alert);
    return true;
  });
  Native.on('dismissed', (data) => dismissAlert(data.reminderId));
  Native.on('fired', (data) => retire(data.id));
  Native.on('park', adoptSpot);
  // A WebView does not tell the page when the app goes away and comes back, so the app says so itself:
  // alerts that came in meanwhile (and the lock opening) are shown now.
  for (const type of ['resumed', 'unlocked']) {
    Native.on(type, () => {
      if ($('app-view').hidden) return;
      drainNative();
      refreshIfStale();
    });
  }
  Native.on('intent', onIntent);
  Native.on('back', onBack);
  Native.on('watching', (data) => {
    watching = !!data.on;
    setWatchButton(watching);
    if (!watching) $('gps').textContent = 'Location off';
  });
  Native.on('perms', () => {
    if (permissionsReady(Native.permissions()) && !watching && Native.prefs().watch !== false) startNativeWatching(false);
    if ($('settings').open) renderSettings();
  });
}

// ---------------------------------------------------------------- settings

async function openSettings() {
  renderSettings();
  $('password-form').hidden = true;
  $('password-open').setAttribute('aria-expanded', 'false');
  Scene.openSheet($('settings'));
  if (!profile && accessToken) {
    try {
      profile = await api('/users/me');
      renderSettings();
    } catch (e) {
      // the account line stays generic
    }
  }
}

function healthRows() {
  const p = Native.permissions();
  const location = {
    none: ['bad', 'Not allowed'],
    approximate: ['bad', 'Approximate only, allow precise'],
    foreground: ['warn', 'Only while Pingo is open'],
    always: ['ok', 'Allowed all the time'],
  }[p.location] || ['bad', 'Not allowed'];
  return [
    { icon: 'gps-fix', name: 'Location', state: location[0], text: location[1], fix: () => Native.ask('location') },
    { icon: 'bell-ringing', name: 'Notifications', state: p.notifications ? 'ok' : 'bad', text: p.notifications ? 'On' : 'Off, alerts cannot show', fix: () => Native.ask('notifications') },
    { icon: 'battery-charging', name: 'Battery', state: p.battery ? 'ok' : 'warn', text: p.battery ? 'Unrestricted' : 'Optimised, the phone may stop Pingo', fix: () => Native.open('battery') },
    { icon: 'alarm', name: 'Alarms over the lock screen', state: p.fullScreen ? 'ok' : 'warn', text: p.fullScreen ? 'Allowed' : 'Not allowed', fix: () => Native.open('fullscreen') },
    { icon: 'bluetooth', name: 'Bluetooth', state: p.bluetooth ? 'ok' : 'warn', text: p.bluetooth ? 'Allowed' : 'Needed for the car setting', fix: () => Native.ask('bluetooth') },
  ];
}

function renderHealth() {
  $('health').replaceChildren(...healthRows().map((row) => el('li', { className: `health-row ${row.state}` },
    Scene.icon(row.icon, 'lead'),
    el('span', { className: 'switch-text' }, el('b', { textContent: row.name }), el('small', { textContent: row.text })),
    row.state === 'ok'
      ? Scene.icon('check-circle', 'good')
      : el('button', { type: 'button', className: 'btn small tonal', textContent: 'Fix', onclick: row.fix }))));
}

function renderCars() {
  const select = $('pref-car');
  const prefs = Native.prefs();
  const allowed = Native.permissions().bluetooth;
  const devices = allowed ? Native.devices() : [];
  select.replaceChildren(
    el('option', { value: '', textContent: allowed ? 'None' : 'Allow Bluetooth above first' }),
    ...devices.map((device) => el('option', { value: device.address, textContent: device.name || device.address })));
  select.disabled = !allowed;
  select.value = devices.some((device) => device.address === prefs.carAddress) ? prefs.carAddress : '';
}

function renderSettings() {
  const prefs = Native.prefs();
  $('who-name').textContent = profile?.fullName || 'Your account';
  $('who-email').textContent = profile?.email || '';
  $('pref-speak').checked = !!prefs.speak;
  $('pref-speak').disabled = !Senses.voice.supported;
  $('speak-hint').textContent = !Senses.voice.supported
    ? 'This browser cannot speak'
    : native ? 'Reads the place and checklist out loud, also with the screen off'
      : 'Reads the place and checklist out loud while Pingo is open';
  $('pref-compass').checked = !!prefs.compass;
  $('phone-group').hidden = !native;
  $('server-group').hidden = !native;
  $('privacy-group').hidden = !native;
  if (native) {
    const secure = !!Native.permissions().secure;
    $('pref-lock').checked = !!prefs.lock && secure;
    $('pref-lock').disabled = !secure;
    $('lock-hint').textContent = secure
      ? 'Ask for your fingerprint, face or screen lock to open it'
      : 'Set a screen lock in Android Settings first';
    $('pref-hide').checked = !!prefs.hideRecents;
    renderHealth();
    renderCars();
    $('server-url').textContent = Native.info().server || '';
  }
}

$('settings-open').onclick = openSettings;

$('pref-speak').onchange = () => {
  Native.setPref('speak', $('pref-speak').checked);
  paintSenses();
};

$('pref-compass').onchange = () => {
  Native.setPref('compass', $('pref-compass').checked);
  paintSenses();
  syncCompass();
};

$('pref-lock').onchange = () => Native.setPref('lock', $('pref-lock').checked);
$('pref-hide').onchange = () => Native.setPref('hideRecents', $('pref-hide').checked);

$('about-open').onclick = () => {
  const version = native ? Native.info().version : '';
  $('about-version').textContent = native ? `Android app${version ? ` ${version}` : ''}` : 'Web app';
  Scene.openSheet($('about'));
};

$('pref-car').onchange = () => {
  const select = $('pref-car');
  Native.setPref('carAddress', select.value);
  Native.setPref('carName', select.value ? select.selectedOptions[0].textContent : '');
  paintSenses();
};

$('test-alert').onclick = () => {
  Scene.closeSheet($('settings'));
  if (native) {
    Native.test();
    return;
  }
  Senses.alarm.prime();
  announce({ reminderId: 'test', title: 'Test alert', triggerOn: 'ARRIVE', items: ['It works'], alarm: false });
};

$('change-server').onclick = () => Native.changeServer();

$('password-open').onclick = () => {
  const form = $('password-form');
  form.hidden = !form.hidden;
  $('password-open').setAttribute('aria-expanded', String(!form.hidden));
  if (!form.hidden) form.elements.current.focus();
};

$('password-form').onsubmit = async (event) => {
  event.preventDefault();
  const form = event.target;
  const submit = form.querySelector('button[type=submit]');
  $('password-error').textContent = '';
  submit.disabled = true;
  try {
    const data = await api('/users/me/password', {
      method: 'PUT',
      body: { currentPassword: form.elements.current.value, newPassword: form.elements.next.value },
    });
    accessToken = data.accessToken;
    form.reset();
    form.hidden = true;
    $('password-open').setAttribute('aria-expanded', 'false');
    toast('Password changed. Your other devices are signed out.');
  } catch (e) {
    $('password-error').textContent = e.message;
  } finally {
    submit.disabled = false;
  }
};

$('delete-open').onclick = () => {
  $('delete-form').reset();
  $('delete-error').textContent = '';
  Scene.openSheet($('delete-dialog'));
};

$('delete-form').onsubmit = async (event) => {
  event.preventDefault();
  const submit = event.target.querySelector('button[type=submit]');
  $('delete-error').textContent = '';
  submit.disabled = true;
  try {
    await api('/users/me', { method: 'DELETE', body: { password: event.target.elements.password.value } });
    forgetEverything();
    showAuth();
    toast('Your account is deleted');
  } catch (e) {
    $('delete-error').textContent = e.message;
  } finally {
    submit.disabled = false;
  }
};

// ---------------------------------------------------------------- parking and sharing (stay on the phone)

function savedParking() {
  try {
    return JSON.parse(localStorage.getItem(PARK_KEY));
  } catch (e) {
    return null;
  }
}

function renderPark() {
  const spot = savedParking();
  $('park').hidden = !spot;
  if (!spot) return;
  const minutes = Math.round((Date.now() - spot.savedAt) / 60000);
  let age = 'just now';
  if (minutes >= 60) age = `${Math.floor(minutes / 60)} h ${minutes % 60} min ago`;
  else if (minutes >= 1) age = `${minutes} min ago`;
  const here = currentPosition();
  $('park').classList.toggle('located', !!here);
  $('park-info').textContent = here
    ? `${formatDistance(meters(here, spot))} ${direction(here, spot)}`
    : 'Start watching to see how far';
  $('park-arrow').style.rotate = here ? `${arrowAngle(here, spot)}deg` : '0deg';
  $('park-note').textContent = spot.note;
  $('park-age').textContent = `Saved ${age}`;
  $('park-walk').href = 'https://www.google.com/maps/dir/?api=1&travelmode=walking'
    + `&destination=${spot.latitude},${spot.longitude}`;
}

function storeParking(spot) {
  try {
    if (spot) localStorage.setItem(PARK_KEY, JSON.stringify(spot));
    else localStorage.removeItem(PARK_KEY);
  } catch (e) {
    toast('This phone would not keep the spot');
  }
  renderPark();
  updateScene();
}

let pendingSpot = null;

$('park-save').onclick = async () => {
  try {
    toast('Finding you…');
    pendingSpot = await locate();
    $('toast').hidden = true;
    $('note-input').value = '';
    $('note-accuracy').textContent = `Your location is accurate to about ${Math.round(pendingSpot.accuracy)} m.`;
    Scene.openSheet($('note-dialog'));
  } catch (e) {
    toast(e.message);
  }
};

$('note-form').onsubmit = (event) => {
  event.preventDefault();
  const { latitude, longitude } = pendingSpot;
  Scene.closeSheet($('note-dialog'));
  storeParking({ latitude, longitude, note: $('note-input').value.trim(), savedAt: Date.now() });
  toast('Spot saved');
};

$('park-clear').onclick = () => {
  const spot = savedParking();
  storeParking(null);
  toast('Spot forgotten', 'Undo', () => storeParking(spot));
};

$('share').onclick = async () => {
  try {
    if (!hasLiveFix()) toast('Finding you…');
    const here = await locate();
    const data = {
      title: 'My location',
      text: `I am here (±${Math.round(here.accuracy)} m):`,
      url: `https://maps.google.com/?q=${here.latitude.toFixed(6)},${here.longitude.toFixed(6)}`,
    };
    if (native) {
      $('toast').hidden = true;
      Native.share(`${data.text} ${data.url}`);
      return;
    }
    if (!navigator.share) {
      await navigator.clipboard.writeText(`${data.text} ${data.url}`);
      toast('Location link copied');
      return;
    }
    try {
      await navigator.share(data);
      $('toast').hidden = true;
    } catch (e) {
      if (e.name !== 'NotAllowedError') throw e;
      // Finding the fix outlasted the tap that allows sharing: ask for one more.
      toast('Location ready', 'Send', () => navigator.share(data).catch(() => {}));
    }
  } catch (e) {
    if (e.name !== 'AbortError') toast(e.message);
  }
};

// ---------------------------------------------------------------- map of all places

let overview = null;
let overviewLayer = null;
let meMarker = null;

function moveMe() {
  const here = currentPosition();
  if (!overview || !here) return;
  const at = [here.latitude, here.longitude];
  if (meMarker) {
    meMarker.setLatLng(at);
  } else {
    meMarker = L.marker(at, { icon: L.divIcon({ className: 'me-dot', iconSize: [20, 20] }), interactive: false })
      .addTo(overviewLayer);
  }
}

function popupFor(r) {
  return el('div', { className: 'popup' },
    el('b', { textContent: r.title }),
    el('span', { textContent: describe(r).join(', ') }),
    el('button', { type: 'button', className: 'btn tonal small', textContent: 'Edit', onclick: () => openEditor(r) }));
}

function renderOverview(fit) {
  if (!overview) {
    overview = L.map('overview', { zoomControl: false, attributionControl: false }).setView([20, 0], 2);
    L.control.attribution({ position: 'topright' }).addTo(overview);
    L.tileLayer(TILES, TILE_OPTIONS).addTo(overview);
    overviewLayer = L.layerGroup().addTo(overview);
  }
  overview.invalidateSize();
  overviewLayer.clearLayers();
  meMarker = null;
  const points = [];
  for (const r of reminders) {
    const at = [r.latitude, r.longitude];
    L.circle(at, {
      radius: r.radiusMeters,
      color: KIND_COLOR[r.triggerOn],
      weight: 2,
      opacity: r.enabled ? 1 : 0.45,
      fillOpacity: r.enabled ? 0.14 : 0.04,
      dashArray: r.enabled ? null : '6 6',
    }).addTo(overviewLayer);
    const kind = r.triggerOn === 'LEAVE' ? 'leave' : 'arrive';
    L.marker(at, {
      icon: L.divIcon({
        className: `map-pin ${kind}${r.enabled ? '' : ' off'}`,
        html: el('img', { src: Scene.thumb(r.title), alt: '' }),
        iconSize: [46, 46],
      }),
      title: r.title,
    }).bindPopup(() => popupFor(r), { offset: [0, -18], autoPanPaddingTopLeft: [16, 56] }).addTo(overviewLayer);
    points.push(at);
  }
  const spot = savedParking();
  if (spot) {
    L.marker([spot.latitude, spot.longitude], {
      icon: L.divIcon({ className: 'map-pin car', html: Scene.icon('car-simple'), iconSize: [46, 46] }),
      title: 'Your car',
    }).addTo(overviewLayer);
    points.push([spot.latitude, spot.longitude]);
  }
  moveMe();
  const here = currentPosition();
  if (here) points.push([here.latitude, here.longitude]);
  $('map-hint').hidden = points.length > 0;
  $('map-hint').textContent = 'Your places show up here once you add a reminder.';
  if (fit && points.length) overview.fitBounds(points, { padding: [64, 64], maxZoom: 16 });
}

$('recenter').onclick = async () => {
  try {
    adopt(await locate());
    overview.setView([position.latitude, position.longitude], 16);
  } catch (e) {
    toast(e.message);
  }
};

// ---------------------------------------------------------------- editor

let map = null;
let pin = null;
let ring = null;
let picked = null;
let editing = null;

for (const day of DAYS) {
  $('days').append(el('label', {},
    el('input', { type: 'checkbox', name: 'day', value: day }),
    el('span', { textContent: day[0] + day.slice(1, 3).toLowerCase() })));
}

function setPoint(point, recenter = true) {
  picked = point ? { latitude: point.latitude, longitude: point.longitude } : null;
  pin?.remove();
  ring?.remove();
  $('picked').textContent = picked
    ? `${picked.latitude.toFixed(5)}, ${picked.longitude.toFixed(5)}`
    : 'Tap the map to choose the place';
  if (!picked) return;
  const at = [picked.latitude, picked.longitude];
  const color = KIND_COLOR[$('reminder-form').elements.triggerOn.value];
  ring = L.circle(at, { radius: Number($('radius').value), color, weight: 2, fillOpacity: 0.16 }).addTo(map);
  pin = L.circleMarker(at, { radius: 7, color: '#fff', weight: 3, fillColor: color, fillOpacity: 1 }).addTo(map);
  if (recenter) map.fitBounds(ring.getBounds(), { maxZoom: 17 });
}

function paintRadius() {
  const slider = $('radius');
  $('radius-value').textContent = formatDistance(Number(slider.value));
  slider.style.setProperty('--fill', `${((slider.value - slider.min) / (slider.max - slider.min)) * 100}%`);
}

function fill(values) {
  const form = $('reminder-form');
  form.elements.title.value = values.title || '';
  form.elements.items.value = (values.items || []).join('\n');
  form.elements.triggerOn.value = values.triggerOn || 'ARRIVE';
  form.elements.oneTime.checked = !!values.oneTime;
  form.elements.alarm.checked = !!values.alarm;
  form.elements.quiet.checked = !!values.quiet;
  if (picked) setPoint(picked, false);
}

function pressTemplate(name) {
  for (const tile of $('templates').children) {
    tile.setAttribute('aria-pressed', String(tile.dataset.template === name));
  }
}

function openEditor(reminder, template) {
  editing = reminder || null;
  const form = $('reminder-form');
  form.reset();
  picked = null;
  $('editor-title').textContent = editing ? 'Edit reminder' : 'New reminder';
  $('templates').hidden = !!editing;
  $('items-row').hidden = !!editing;
  $('editor-error').textContent = '';
  $('results').replaceChildren();
  pressTemplate(null);
  fill(editing ? { ...editing, items: [] } : template || {});
  form.elements.activeFrom.value = editing?.activeFrom || '';
  form.elements.activeUntil.value = editing?.activeUntil || '';
  $('radius').value = editing?.radiusMeters || 150;
  paintRadius();
  for (const box of form.querySelectorAll('input[name=day]')) {
    box.checked = !editing || editing.activeDays.includes(box.value);
  }
  Scene.openSheet($('editor'));
  $('editor').querySelector('.sheet-scroll').scrollTop = 0;

  if (!map) {
    map = L.map('map').setView([20, 0], 1);
    L.tileLayer(TILES, TILE_OPTIONS).addTo(map);
    map.on('click', (e) => {
      const at = e.latlng.wrap();
      setPoint({ latitude: at.lat, longitude: at.lng }, false);
    });
  }
  map.invalidateSize();
  setPoint(editing || currentPosition());
}

$('new').onclick = () => openEditor();
$('cancel').onclick = () => Scene.closeSheet($('editor'));
for (const button of document.querySelectorAll('[data-close]')) {
  button.onclick = () => Scene.closeSheet(button.closest('dialog'));
}
for (const tile of document.querySelectorAll('[data-start]')) {
  tile.onclick = () => openEditor(null, TEMPLATES[tile.dataset.start]);
}
$('templates').onclick = (e) => {
  const name = e.target.closest('[data-template]')?.dataset.template;
  if (!name) return;
  fill(TEMPLATES[name]);
  pressTemplate(name);
};
$('reminder-form').addEventListener('change', (e) => {
  if (e.target.name === 'triggerOn' && picked) setPoint(picked, false); // recolour the circle
});
$('radius').oninput = () => {
  paintRadius();
  if (picked) setPoint(picked, false);
};

$('here').onclick = async () => {
  try {
    $('picked').textContent = 'Finding you…';
    const fix = await locate();
    adopt(fix);
    setPoint(fix);
  } catch (e) {
    $('editor-error').textContent = e.message;
  }
};

async function searchAddress() {
  const query = $('search').value.trim();
  if (!query) return;
  try {
    const found = await api(`/locations/search?q=${encodeURIComponent(query)}`);
    if (!found.length) {
      $('results').replaceChildren(el('p', {
        className: 'muted',
        textContent: 'No place found. Try a shorter name, or tap the map.',
      }));
      return;
    }
    $('results').replaceChildren(...found.map((place) => el('button', {
      type: 'button',
      textContent: place.label,
      onclick: () => {
        setPoint(place);
        $('results').replaceChildren();
      },
    })));
  } catch (e) {
    $('editor-error').textContent = e.message;
  }
}

$('search-go').onclick = searchAddress;
$('search').onkeydown = (e) => {
  if (e.key === 'Enter') {
    e.preventDefault();
    searchAddress();
  }
};

$('reminder-form').onsubmit = async (event) => {
  event.preventDefault();
  const form = new FormData(event.target);
  const days = form.getAll('day');
  const from = form.get('activeFrom');
  const until = form.get('activeUntil');
  const fail = (message) => { $('editor-error').textContent = message; };
  if (!picked) return fail('Choose a place: use your location or tap the map');
  if (!days.length) return fail('Pick at least one day');
  if (!from !== !until) return fail('Fill both times, or neither');

  const body = {
    title: form.get('title').trim(),
    latitude: picked.latitude,
    longitude: picked.longitude,
    radiusMeters: Number(form.get('radius')),
    triggerOn: form.get('triggerOn'),
    oneTime: form.get('oneTime') === 'on',
    alarm: form.get('alarm') === 'on',
    quiet: form.get('quiet') === 'on',
    activeDays: days,
    activeFrom: from || null,
    activeUntil: until || null,
  };
  const submit = event.target.querySelector('button[type=submit]');
  submit.disabled = true;
  try {
    if (editing) {
      // PUT replaces the reminder, so send back what the form does not show.
      body.notes = editing.notes;
      body.addressLabel = editing.addressLabel;
      await api(`/reminders/${editing.id}`, { method: 'PUT', body });
    } else {
      body.items = form.get('items').split('\n').map((s) => s.trim()).filter(Boolean);
      await api('/reminders', { method: 'POST', body });
    }
    Scene.closeSheet($('editor'));
    toast('Reminder saved');
    lastCheck = 0;
    await load();
    check();
  } catch (e) {
    fail(e.message);
  } finally {
    submit.disabled = false;
  }
};

// ---------------------------------------------------------------- start

let installPrompt = null;
window.addEventListener('beforeinstallprompt', (e) => {
  e.preventDefault();
  installPrompt = e;
  $('install').hidden = false;
});
$('install').onclick = async () => {
  $('install').hidden = true;
  await installPrompt.prompt();
};

async function start() {
  $('insecure').hidden = window.isSecureContext || native;
  navigator.serviceWorker?.register('/sw.js').catch(() => {});
  loadConfig();
  try {
    await refresh(); // restores the session from the cookie
    await showApp();
  } catch (e) {
    if (e instanceof ApiError) {
      showAuth();
      if (e.status !== 401) toast(e.message);
    } else {
      await showApp();
      toast('Offline. Showing the places saved on this phone.');
    }
  }
}

// Opened without a connection: pick the session up as soon as there is one.
window.addEventListener('online', () => {
  if (!accessToken && !$('app-view').hidden) start();
});

window.addEventListener('resize', updateScene);

// Ages, the sky and "is this position still current" all change with time alone.
setInterval(() => {
  if ($('app-view').hidden) return;
  Scene.setSky($('sky'));
  renderPark();
  updateDistances();
  updateScene();
}, 60000);

start();
