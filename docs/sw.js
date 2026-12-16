// Update the cache version when changing the shell. A new worker takes over
// after existing game tabs close, keeping all modules on the same revision.
const version = 'tandrift-web-2';
const files = ['./','index.html','engine.js','game.js','play.js','style.css','mark.svg','privacy.html'];
const urls = new Set(files.map(file=>new URL(file,self.registration.scope).href));
self.addEventListener('install', e => e.waitUntil((async()=>{
  const cache = await caches.open(version);
  await cache.addAll([...urls].map(url=>new Request(url,{cache:'reload'})));
})()));
self.addEventListener('activate', e => e.waitUntil((async()=>{
  for (const key of await caches.keys()) {
    if (key.startsWith('tandrift-web-') && key!==version) await caches.delete(key);
  }
  await self.clients.claim();
})()));
self.addEventListener('fetch', e=>{
  const url = new URL(e.request.url);
  url.search='';
  if (e.request.method!=='GET' || !urls.has(url.href)) return;
  e.respondWith(caches.open(version).then(async cache=>(await cache.match(url.href)) || fetch(e.request)));
});
