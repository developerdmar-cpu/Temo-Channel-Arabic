const CACHE = 'temo-samsung-glass-v4';
const ASSETS = [
  './',
  './index.html',
  './styles.css',
  './app.js',
  './arabizer.js',
  './dictionaries.js',
  './tatweel.js',
  './self-test.js',
  './samsung-zip.js',
  './translator.js',
  './manifest.webmanifest',
  './assets/icon.png',
  './assets/hero-banner.jpg',
  './assets/bg-emerald.jpg',
  './assets/bg-sapphire.jpg',
  './assets/bg-violet.jpg',
  './assets/bg-amber.jpg',
  './assets/bg-glacier.jpg',
  './assets/cairo.ttf',
  './assets/jetbrains_mono.ttf',
];

self.addEventListener('install', (e) => {
  e.waitUntil(
    caches.open(CACHE).then((cache) => cache.addAll(ASSETS)).then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (e) => {
  e.waitUntil(
    caches.keys().then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (e) => {
  if (e.request.method !== 'GET') return;
  const url = new URL(e.request.url);
  if (url.origin !== location.origin) return;
  e.respondWith(
    caches.match(e.request).then((cached) => cached || fetch(e.request).catch(() => caches.match('./index.html')))
  );
});
