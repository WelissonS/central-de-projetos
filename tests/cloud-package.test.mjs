/* Tests run with Node 22+ and synthetic data only. */
import { readFile } from 'node:fs/promises';
import assert from 'node:assert/strict';
const app=await readFile(new URL('../app.js',import.meta.url),'utf8');
const storage=await readFile(new URL('../storage.js',import.meta.url),'utf8');
const part=(s,a,b)=>{const i=s.indexOf(a),j=s.indexOf(b,i);if(i<0||j<0)throw Error('source anchors missing');return s.slice(i,j)};
const source=[
 'const SCHEMA=1,enc=new TextEncoder(),dec=new TextDecoder();',
 part(app,'const b64=','function el('),
 part(app,'async function derive(','async function persist('),
 part(app,'const ACCOUNT_SERVICES=','function accountSave('),
 part(app,'const exactFields=','function mergePrivateSetup('),
 part(app,'function normIdentity(','function reportMatches('),
 part(app,'function resourceRegistry(','async function resourceChange('),
 part(app,'function githubDiscovery(','async function importDiscovery('),
 part(app,'const ADMIN_CEILINGS=','function renderQuotaPolicy('),
 part(storage,"const ROOT_MARK=","const asBytes="),
 part(storage,'const catPaths=','function categoryData('),
 part(storage,'const crcTable=','async function saveFolderCore('),
 part(app,'const CLOUD_PACK_MAGIC=','async function prepareCloudPackage('),
 'let state;return {derive,seal,unseal,b64,cloudPack,cloudUnpack,cloudReadVerified,cloudPackCheck,cloudInitialEnvelope,zipBlob,zipRead,cloudPackParse,STATE_ENTRY,centralPaths,catPaths,setState:s=>state=s};'
].join('\n');
const f=new Function(source)();
const salt=f.b64(crypto.getRandomValues(new Uint8Array(16)));
const pass='synthetic-test-only-passphrase',key=await f.derive(pass,salt);
const project={id:0,name:'Central de Projetos',folderName:'00 - Central de Projetos',history:[],attachments:[],custom:[],secrets:[]};
const state={schema:1,vaultId:'test-vault',revision:7,nextId:1,projects:[project]};
const envelope=await f.seal(state,key,salt);
const entry={path:f.STATE_ENTRY,file:new Blob([JSON.stringify(envelope)])};
const individual={path:project.folderName+'/'+f.centralPaths.individual+'/CP-Projeto.enc',file:new Blob(['synthetic'])};
const manual={path:project.folderName+'/Arquivo manual.txt',file:new Blob(['PRIVATE-SYNTHETIC-TEXT'])};
const zip=await f.zipBlob([entry,individual,manual]);f.setState(state);
const pack=await f.cloudPack(zip,key,salt);
const result=await f.cloudPackCheck(pack,key,salt);
assert.equal(result.revision,7);
assert.deepEqual(new Uint8Array(await result.zip.arrayBuffer()),new Uint8Array(await zip.arrayBuffer()));
assert.deepEqual(await f.cloudInitialEnvelope(pack,pass),envelope);
assert.equal(await (await f.zipRead(result.zip,true)).get(manual.path).file.text(),'PRIVATE-SYNTHETIC-TEXT');
assert.ok(!(await pack.text()).includes('PRIVATE-SYNTHETIC-TEXT'));
assert.ok(!(await pack.text()).includes('Arquivo manual.txt'));
assert.notDeepEqual(new Uint8Array(await pack.arrayBuffer()),new Uint8Array(await (await f.cloudPack(zip,key,salt)).arrayBuffer()));
await assert.rejects(f.cloudInitialEnvelope(pack,'wrong-password'));
const changed=new Uint8Array(await pack.arrayBuffer());changed[changed.length-1]^=1;
await assert.rejects(f.cloudPackCheck(new Blob([changed]),key,salt));
await assert.rejects(f.cloudPackCheck(pack.slice(0,-1),key,salt));
await assert.rejects(f.cloudPackCheck(pack,key,f.b64(new Uint8Array(16))));
f.setState({...state,vaultId:'another'});await assert.rejects(f.cloudPackCheck(pack,key,salt));f.setState(state);
const missing=await f.cloudPack(await f.zipBlob([entry,manual]),key,salt);
await assert.rejects(f.cloudPackCheck(missing,key,salt));
const wrongSalt={...envelope,salt:f.b64(new Uint8Array(16))};
const wrongInner=await f.cloudPack(await f.zipBlob([{...entry,file:new Blob([JSON.stringify(wrongSalt)])},individual]),key,salt);
await assert.rejects(f.cloudPackCheck(wrongInner,key,salt));
console.log('14 package checks passed with real WebCrypto.');

/* Compatibility test: use the original committed stable implementation,
   not a reimplementation of its crypto/ZIP format. Synthetic data only. */
const {execFileSync}=await import('node:child_process');
const {fileURLToPath}=await import('node:url');
const legacyStableCommit='9c073e0d31856c152036ecdac62a1708f5913a99';
const readLegacy=path=>execFileSync('git',['show',legacyStableCommit+':'+path],{cwd:fileURLToPath(new URL('../',import.meta.url)),encoding:'utf8',maxBuffer:4*1024*1024});
const legacyApp=readLegacy('app.js'),legacyStorage=readLegacy('storage.js');
const legacy=new Function([
 'const SCHEMA=1,enc=new TextEncoder(),dec=new TextDecoder();',
 part(legacyApp,'const b64=','function el('),
 part(legacyApp,'async function derive(','async function persist('),
 part(legacyStorage,'const ROOT_MARK=','const asBytes='),
 part(legacyStorage,'const crcTable=','async function saveFolderCore('),
 'return {derive,seal,unseal,zipBlob,zipRead,STATE_ENTRY};'
].join('\n'))();
const oldState={
 schema:1,revision:9,nextId:2,vaultId:'synthetic-legacy-vault',budgetGB:10,
 appVersion:'1.3.1',updated:'2026-12-01T00:00:00.000Z',
 projects:[
 {...project,version:'1.3.1',history:[{at:'2026-12-01T00:00:00.000Z',note:'synthetic stable history'}]},
 {id:1,name:'Projeto fictício',folderName:'01 - Projeto fictício',version:'0.1.0',custom:[{name:'Teste',value:'sem dados reais'}],secrets:[],attachments:[],history:[]}
 ]
};
const oldSalt=f.b64(crypto.getRandomValues(new Uint8Array(16)));
const oldKey=await legacy.derive(pass,oldSalt);
const oldEnvelope=await legacy.seal(oldState,oldKey,oldSalt);
const legacyManual={path:'01 - Projeto fictício/Referência.txt',file:new Blob(['synthetic legacy manual file'])};
const oldZip=await legacy.zipBlob([{path:legacy.STATE_ENTRY,file:new Blob([JSON.stringify(oldEnvelope)])},legacyManual]);
const legacyEntries=await f.zipRead(oldZip,true);
const readEnvelope=JSON.parse(await legacyEntries.get(f.STATE_ENTRY).file.text());
const newKey=await f.derive(pass,readEnvelope.salt);
assert.deepEqual(await f.unseal(readEnvelope,newKey),oldState,'stable encrypted data, IDs, history, custom fields and version survive');
assert.equal(await legacyEntries.get(legacyManual.path).file.text(),'synthetic legacy manual file');
await assert.rejects(f.unseal(readEnvelope,await f.derive('wrong-password',oldSalt)));
const badLegacyZip=new Uint8Array(await oldZip.arrayBuffer());
// First file data begins after the local header and its UTF-8 entry name.
badLegacyZip[30+new TextEncoder().encode(legacy.STATE_ENTRY).length]^=1;
await assert.rejects(f.zipRead(new Blob([badLegacyZip]),true));
const newEnvelope=await f.seal(oldState,newKey,oldSalt);
assert.deepEqual(await f.unseal(newEnvelope,newKey),oldState);
assert.deepEqual(await legacy.unseal(newEnvelope,oldKey),oldState,'same schema only; not a general downgrade guarantee');
const newZip=await f.zipBlob([{path:f.STATE_ENTRY,file:new Blob([JSON.stringify(newEnvelope)])},legacyManual]);
assert.equal(await (await legacy.zipRead(newZip,true)).get(legacyManual.path).file.text(),'synthetic legacy manual file');
console.log('7 stable/experimental compatibility checks passed with original stable crypto and ZIP code.');
