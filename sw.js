const CACHE='central-1.2.0-build01';
const FILES=['./index.html','./style.css?build=12001','./app.js?build=12001','./storage.js','./ui-extra.js','./manifest.webmanifest','./icon-192.png','./icon-512.png'];
self.addEventListener('install',e=>e.waitUntil((async()=>{
 const cache=await caches.open(CACHE);
 await cache.addAll(FILES.map(url=>new Request(url,{cache:'reload'})));
 const style=await cache.match('./style.css?build=12001');if(!style||!(await style.text()).includes('compact-project'))throw new Error('Estilo incompatível');
 const html=await cache.match('./index.html'),app=await cache.match('./app.js?build=12001');
 if(!html||!(await html.text()).includes('v1.2.0 · build 01')||!app||!(await app.text()).includes('function renderProjectTab('))throw new Error('Publicação ainda não contém todos os arquivos da compilação 1.2.0');
 await self.skipWaiting();
})()));
self.addEventListener('activate',e=>e.waitUntil((async()=>{
 await Promise.all((await caches.keys()).filter(k=>k.startsWith('central-')&&k!==CACHE).map(k=>caches.delete(k)));
 await self.clients.claim();
})()));
self.addEventListener('fetch',e=>{
 if(e.request.method!=='GET'||new URL(e.request.url).origin!==location.origin)return;
 e.respondWith((async()=>{
 const c=await caches.open(CACHE);
 const hit=await c.match(e.request.mode==='navigate'?'./index.html':e.request);
 return hit||fetch(e.request);
 })());
});
