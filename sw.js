const CACHE='central-1.1.0-build04';
const FILES=['./index.html','./style.css','./app.js?build=04','./storage.js','./ui-extra.js','./manifest.webmanifest','./icon-192.png','./icon-512.png'];
self.addEventListener('install',e=>e.waitUntil((async()=>{
 const cache=await caches.open(CACHE);
 await cache.addAll(FILES.map(url=>new Request(url,{cache:'reload'})));
 const html=await cache.match('./index.html'),app=await cache.match('./app.js?build=04');
 if(!html||!(await html.text()).includes('build 04')||!app||!(await app.text()).includes('A Central de Projetos é apenas o destino do relatório.'))throw new Error('Publicação ainda não contém todos os arquivos da compilação 04');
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
