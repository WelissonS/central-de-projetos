const CACHE='central-1.4.0-build09';
const FILES=['./index.html','./style.css?build=14009','./app.js?build=14009','./storage.js?build=14009','./ui-extra.js?build=14009','./manifest.webmanifest','./icon-192.png','./icon-512.png'];
self.addEventListener('install',e=>e.waitUntil((async()=>{
 const cache=await caches.open(CACHE);
 await cache.addAll(FILES.map(url=>new Request(url,{cache:'reload'})));
 const style=await cache.match('./style.css?build=14009');if(!style||!(await style.text()).includes('compact-project'))throw new Error('Estilo incompatível');
 const st=await cache.match('./storage.js?build=14009'),ex=await cache.match('./ui-extra.js?build=14009');if(!st||!(await st.text()).includes('etapa 5 de 5')||!ex||!(await ex.text()).includes('const largest='))throw new Error('Recursos incompletos');
 const html=await cache.match('./index.html'),app=await cache.match('./app.js?build=14009');
 if(!html||!(await html.text()).includes('v1.4.0 · build 09')||!app||!((await app.clone().text()).includes('function monitorScope')&&(await app.clone().text()).includes('function accountRegistry')&&(await app.clone().text()).includes('function mergePrivateSetup')&&(await app.clone().text()).includes('function cloudPack')&&(await app.clone().text()).includes('function cloudReadVerified')&&(await app.clone().text()).includes('function resourceRegistry')&&(await app.text()).includes('function githubDiscovery')))throw new Error('Publicação ainda não contém todos os arquivos da compilação 1.4.0');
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
