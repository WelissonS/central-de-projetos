/* Laboratory source checks and real WebCrypto under Node 22.
 * No Android emulator, native instrumentation, or real IndexedDB. */
import assert from 'node:assert/strict';
import {readFile,readdir} from 'node:fs/promises';
const root=new URL('../android-lab/app/src/main/',import.meta.url);
const read=path=>readFile(new URL(path,root),'utf8');
const [manifest,java,html,lab,assets]=await Promise.all([
 read('AndroidManifest.xml'),
 read('java/app/centralprojetos/lab/MainActivity.java'),
 read('assets/index.html'),
 read('assets/lab.js'),
 readdir(new URL('assets/',root))
]);
const checks=[];
function verify(name,fn){fn();checks.push(name)}
verify('lab assets restricted to 3 local files',()=>assert.deepEqual(assets.sort(),['index.html','lab.js','style.css']));
verify('no requested Android permissions or exported providers',()=>{
 assert.doesNotMatch(manifest,/<uses-permission\b|<uses-permission-sdk-23\b|<provider\b|<service\b|<receiver\b/);
 assert.match(manifest,/android:allowBackup="false"/);
 assert.match(manifest,/android:usesCleartextTraffic="false"/);
});
verify('native source keeps file/content access and debug disabled',()=>{
 for(const call of ['setAllowFileAccess(false)','setAllowContentAccess(false)','setAllowFileAccessFromFileURLs(false)','setAllowUniversalAccessFromFileURLs(false)','setWebContentsDebuggingEnabled(false)'])assert.ok(java.includes(call),call);
 assert.doesNotMatch(java,/addJavascriptInterface\s*\(/);
});
verify('local navigation and GET allowlist in source',()=>{
 for(const token of ['HOST.equals(uri.getEncodedAuthority())','PATHS.contains(uri.getEncodedPath())','uri.getEncodedQuery() == null','!"GET".equals(request.getMethod())','response == null ? blocked() : response','!START.equals(request.getUrl().toString())'])assert.ok(java.includes(token),token);
});
verify('HTML denies network and inline scripts',()=>{
 assert.match(html,/default-src 'none'/);
 assert.match(html,/connect-src 'none'/);
 assert.match(html,/script-src 'self'/);
 assert.doesNotMatch(html,/src=["']https?:|href=["']https?:|<script\s*>/);
});
const rows=[],status={},run={disabled:false,addEventListener(type,fn){assert.equal(type,'click');this.click=fn;}};
const resultList={append(node){rows.push(node)},replaceChildren(){rows.length=0}};
const document={getElementById(id){return {run,status,results:resultList}[id]},createElement(){return {dataset:{}}}};
const window={isSecureContext:true};
const navigator={};
const location={origin:'https://appassets.androidplatform.net'};
const indexedDB={open(){throw Error('IndexedDB não simulado')}};
const fn=new Function('document','window','navigator','location','indexedDB','crypto',lab+'\nreturn {cryptoTest,test};')(document,window,navigator,location,indexedDB,globalThis.crypto);
assert.match(await fn.cryptoTest(),/adulteração rejeitada/);
checks.push('real laboratory PBKDF2 + AES-GCM and tamper rejection');
await run.click();
verify('UI reports unsupported IndexedDB as failure, not success',()=>{
 assert.equal(run.disabled,false);
 assert.equal(rows.length,8);
 assert.equal(rows.filter(x=>x.dataset.state==='ok').length,2);
 assert.equal(rows.filter(x=>x.dataset.state==='error').length,1);
 assert.equal(rows.filter(x=>x.dataset.state==='info').length,5);
 assert.match(status.textContent,/Falha em teste básico/);
});
window.isSecureContext=false;
await run.click();
verify('UI reports insecure origin and restores control',()=>{
 assert.equal(run.disabled,false);
 assert.equal(rows.filter(x=>x.dataset.state==='error').length,2);
 assert.match(status.textContent,/Falha em teste básico/);
});
console.log(checks.length+' Android laboratory source/crypto checks passed. Not Android instrumentation.');
