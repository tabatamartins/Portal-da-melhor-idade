/* Service Worker resiliente (offline-first / proteção contra HTTP 503) — Portal da Melhor Idade */
const CACHE_NAME = 'pmi-cache-v3';
const ASSETS_TO_CACHE = [
  '/',
  '/css/estilo.css?v=2.2',
  '/js/portal.js?v=2.2',
  '/manifest.json',
  '/img/logo.png',
  '/img/icon-192.png',
  '/img/icon-512.png'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then((cache) => cache.addAll(ASSETS_TO_CACHE))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.map((key) => (key !== CACHE_NAME ? caches.delete(key) : null))))
      .then(() => self.clients.claim())
  );
});

function respostaValidaParaCache(res, exigeHtml) {
  if (!res || !res.ok || res.status !== 200) return false;
  if (res.headers && res.headers.get('x-render-routing')) return false;
  if (exigeHtml) {
    const ct = (res.headers && res.headers.get('content-type')) || '';
    if (!ct.toLowerCase().includes('text/html')) return false;
  }
  return true;
}

self.addEventListener('fetch', (event) => {
  const req = event.request;
  if (req.method !== 'GET') return;

  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;
  if (url.pathname.startsWith('/api/') || url.pathname === '/health') return;

  // Navegação principal: entrega do cache imediatamente (evita tela 503 do Render)
  // e atualiza silenciosamente em segundo plano quando o servidor responder HTTP 200.
  if (req.mode === 'navigate') {
    event.respondWith(
      caches.open(CACHE_NAME).then((cache) =>
        cache.match('/').then((cached) => {
          const networkPromise = fetch(req)
            .then((netRes) => {
              if (respostaValidaParaCache(netRes, true)) {
                cache.put('/', netRes.clone());
                return netRes;
              }
              return cached || netRes;
            })
            .catch(() => cached);

          return cached || networkPromise;
        })
      )
    );
    return;
  }

  // Recursos estáticos (CSS, JS, imagens, manifest): cache-first com atualização em segundo plano
  event.respondWith(
    caches.open(CACHE_NAME).then((cache) =>
      cache.match(req).then((cachedExact) =>
        cachedExact || cache.match(req, { ignoreSearch: true })
      ).then((cached) => {
        const networkPromise = fetch(req)
          .then((netRes) => {
            if (respostaValidaParaCache(netRes, false)) {
              cache.put(req, netRes.clone());
              return netRes;
            }
            return cached || netRes;
          })
          .catch(() => cached);

        return cached || networkPromise;
      })
    )
  );
});
