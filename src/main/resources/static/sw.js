'use strict';

const CACHE = 'pingo-v5';
const SHELL = [
  '/',
  '/app.js',
  '/native.js',
  '/scene.js',
  '/senses.js',
  '/styles.css',
  '/manifest.json',
  '/icons/icon-192.png',
  '/vendor/leaflet/leaflet.js',
  '/vendor/leaflet/leaflet.css',
];
// Fonts and small pictures that make the app look right offline. They only change with CACHE.
const ASSETS = [
  '/fonts/overpass-latin.woff2',
  '/fonts/overpass-latin-ext.woff2',
  ...['dawn', 'day', 'dusk', 'night'].map((sky) => `/img/sky-${sky}.webp`),
  ...['home', 'shop', 'parcel', 'medicine', 'gym', 'work', 'cafe', 'car', 'place', 'transit', 'quiet'].map((c) => `/img/thumb-${c}.webp`),
  '/img/car.webp',
];

self.addEventListener('install', (event) => {
  event.waitUntil(caches.open(CACHE).then((cache) => cache.addAll([...SHELL, ...ASSETS])).then(() => self.skipWaiting()));
});

self.addEventListener('activate', (event) => {
  event.waitUntil(caches.keys()
    .then((keys) => Promise.all(keys.filter((key) => key !== CACHE).map((key) => caches.delete(key))))
    .then(() => self.clients.claim()));
});

function store(request, response) {
  if (response.ok) {
    const copy = response.clone();
    caches.open(CACHE).then((cache) => cache.put(request, copy));
  }
  return response;
}

// The app itself is network first, so a new server version shows at once; pictures and fonts are
// cache first. API calls are never cached.
self.addEventListener('fetch', (event) => {
  const url = new URL(event.request.url);
  if (event.request.method !== 'GET' || url.origin !== self.location.origin) return;
  if (SHELL.includes(url.pathname)) {
    event.respondWith(fetch(event.request)
      .then((response) => store(event.request, response))
      .catch(() => caches.match(event.request, { ignoreSearch: true })));
  } else if (url.pathname.startsWith('/img/') || url.pathname.startsWith('/fonts/')) {
    event.respondWith(caches.match(event.request)
      .then((cached) => cached || fetch(event.request).then((response) => store(event.request, response))));
  }
});

self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  event.waitUntil(self.clients.matchAll({ type: 'window' })
    .then((windows) => (windows.length ? windows[0].focus() : self.clients.openWindow('/'))));
});
