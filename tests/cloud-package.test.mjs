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
