// Laboratory-only verification of an authenticated update description.
// No downloader, installer, persistent state, production key or active channel.
const LIMIT=32*1024, MAX_APK=256*1024*1024, MAX_CODE=2100000000;
function check(ok,label){if(!ok)throw Error('Update: '+label)}
function exact(o,keys){check(o!==null&&typeof o==='object'&&!Array.isArray(o)&&Object.getPrototypeOf(o)===Object.prototype&&Object.keys(o).length===keys.length&&keys.every(k=>Object.hasOwn(o,k)),'campos inválidos')}
function digest(s){return typeof s==='string'&&/^[a-f0-9]{64}$/.test(s)}
function version(n){return Number.isSafeInteger(n)&&n>=1&&n<=MAX_CODE}
function date(s){check(typeof s==='string'&&/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}Z$/.test(s),'data inválida');const t=Date.parse(s);check(Number.isFinite(t)&&new Date(t).toISOString()===s.replace('Z','.000Z'),'data inválida');return t}
const copy=b=>new Uint8Array(b);
export async function verifyUpdateManifest(bytes,signature,trust,now){
 check(trust&&trust.enabled===true&&trust.channel==='official','canal desativado');
 check(typeof trust.packageId==='string'&&digest(trust.certificateSha256)&&version(trust.installedCode)&&version(trust.highestAcceptedCode)&&Number.isSafeInteger(trust.androidSdk)&&trust.androidSdk>=26&&Number.isSafeInteger(now)&&now>0,'configuração inválida');
 check(bytes instanceof Uint8Array&&bytes.length>0&&bytes.length<=LIMIT&&signature instanceof Uint8Array&&signature.length===64,'manifesto ou assinatura inválidos');
 check(trust.publicKey?.type==='public'&&trust.publicKey?.algorithm?.name==='ECDSA'&&trust.publicKey?.algorithm?.namedCurve==='P-256','chave de confiança inválida');
 const data=copy(bytes),sig=copy(signature);
 check(await crypto.subtle.verify({name:'ECDSA',hash:'SHA-256'},trust.publicKey,sig,data),'assinatura inválida');
 let m;try{m=JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(data))}catch{throw Error('Update: JSON inválido')}
 exact(m,['schemaVersion','channel','packageId','versionCode','versionName','publishedAt','expiresAt','minSdk','artifactRef','sizeBytes','sha256','certificateSha256','notes']);
 check(m.schemaVersion===1&&m.channel===trust.channel&&m.packageId===trust.packageId,'canal ou pacote divergente');
 check(version(m.versionCode)&&typeof m.versionName==='string'&&/^[A-Za-z0-9][A-Za-z0-9._-]{0,63}$/.test(m.versionName),'versão inválida');
 check(m.certificateSha256===trust.certificateSha256&&digest(m.sha256),'certificado ou hash incompatível');
 const published=date(m.publishedAt),expires=date(m.expiresAt);
 check(published<=now+300000&&expires>now&&expires>published&&expires-published<=30*86400000,'manifesto fora da validade');
 check(Number.isSafeInteger(m.minSdk)&&m.minSdk>=26&&m.minSdk<=1000,'SDK inválido');
 check(typeof m.artifactRef==='string'&&/^[A-Za-z0-9][A-Za-z0-9_-]{0,119}$/.test(m.artifactRef),'referência de artefato inválida');
 check(Number.isSafeInteger(m.sizeBytes)&&m.sizeBytes>0&&m.sizeBytes<=MAX_APK,'tamanho inválido');
 check(Array.isArray(m.notes)&&m.notes.length<=20&&m.notes.every(n=>typeof n==='string'&&n.length>0&&n.length<=300&&!/[\x00-\x1f\x7f]/.test(n)),'notas inválidas');
 check(m.versionCode>=Math.max(trust.installedCode,trust.highestAcceptedCode),'versão anterior/replay');
 const status=m.versionCode===trust.installedCode?'current':m.minSdk>trust.androidSdk?'incompatible':'available';
 return {status,manifest:m,verifiedManifest:true,installAuthorized:false};
}
// Test helper for small synthetic bytes only. Actual APK needs native
// streaming hash, package metadata and signer validation before installation.
export async function verifySyntheticArtifact(bytes,manifest){
 check(bytes instanceof Uint8Array&&bytes.length<=1024*1024&&manifest&&digest(manifest.sha256)&&bytes.length===manifest.sizeBytes,'artefato ou tamanho inválido');
 const hash=Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256',copy(bytes))),x=>x.toString(16).padStart(2,'0')).join('');
 check(hash===manifest.sha256,'hash divergente');return {hashVerified:true,installAuthorized:false};
}
