// Provisional, synthetic-only consumer shape. Not a final producer schema.
// No file access, networking, storage, credentials or automatic linking.
const LIMIT=128*1024;
const STATUS=['planned','code-identified','configured','tested','published','real-device-confirmed'];
function ok(value,label){if(!value)throw Error('CP manifest: '+label);}
function shape(obj,required,optional=[]){
 ok(obj!==null&&typeof obj==='object'&&!Array.isArray(obj)&&Object.getPrototypeOf(obj)===Object.prototype,'objeto inválido');
 ok(required.every(k=>Object.hasOwn(obj,k))&&Object.keys(obj).every(k=>required.includes(k)||optional.includes(k)),'campos incompatíveis');
}
function id(s,max=80){ok(typeof s==='string'&&s.length<=max&&/^[A-Za-z0-9][A-Za-z0-9._-]*$/.test(s),'identificador inválido');return s}
function allow(s,list){id(s);ok(Array.isArray(list)&&list.includes(s),'referência não aprovada');return s}
function label(s,max){ok(typeof s==='string'&&s.length>0&&s.length<=max&&s.trim()===s&&!/[\x00-\x1f\x7f]/.test(s),'texto inválido');return s}
function list(items,max,fn,key=x=>x){ok(Array.isArray(items)&&items.length<=max,'lista inválida');const seen=new Set();for(const item of items){fn(item);const k=key(item);ok(!seen.has(k),'entrada repetida');seen.add(k)}}
function approvedPath(path,ctx){
 label(path,240);
 ok(!path.startsWith('/')&&!path.includes('\\')&&!path.includes(':')&&!path.includes('%')&&!path.includes('?')&&!path.includes('#')&&path.split('/').every(s=>s&&s!=='.'&&s!=='..'),'caminho inválido');
 ok(Array.isArray(ctx.paths)&&ctx.paths.includes(path),'caminho não aprovado');
}
export function readManifest(bytes,ctx){
 ok(ctx&&ctx.enabled===true,'fonte desativada');
 ok(bytes instanceof Uint8Array&&bytes.byteLength>0&&bytes.byteLength<=LIMIT,'tamanho inválido');
 let m;try{m=JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(bytes))}catch{throw Error('CP manifest: JSON ou UTF-8 inválido')}
 shape(m,['schemaVersion','projectId','name','packageId','version'],['purpose','repository','capabilities','formats','architectures','dependencies','configNames','metricTypes','references']);
 ok(m.schemaVersion===1,'schema não suportado');
 id(m.projectId);ok(m.projectId===ctx.projectId,'projeto divergente');
 id(m.packageId,180);ok(m.packageId===ctx.packageId,'pacote divergente');
 label(m.name,120);ok(m.name===ctx.name,'nome não aprovado');
 shape(m.version,['versionName','versionCode']);
 id(m.version.versionName);ok(Number.isSafeInteger(m.version.versionCode)&&m.version.versionCode>=1,'versão inválida');
 if(Object.hasOwn(m,'purpose')){label(m.purpose,500);ok(m.purpose===ctx.purpose,'finalidade não aprovada');}
 if(Object.hasOwn(m,'repository')){
  shape(m.repository,['fullName','commit']);
  ok(typeof m.repository.fullName==='string'&&/^[A-Za-z0-9_.-]+\/[A-Za-z0-9_.-]+$/.test(m.repository.fullName)&&m.repository.fullName===ctx.repository,'repositório não aprovado');
  ok(typeof m.repository.commit==='string'&&/^[a-f0-9]{40}$/.test(m.repository.commit),'commit inválido');
 }
 if(Object.hasOwn(m,'capabilities'))list(m.capabilities,100,c=>{shape(c,['id','status']);allow(c.id,ctx.capabilities);ok(STATUS.includes(c.status),'status inválido')},c=>c.id);
 for(const k of ['formats','architectures','configNames','metricTypes'])if(Object.hasOwn(m,k))list(m[k],100,s=>allow(s,ctx[k]));
 if(Object.hasOwn(m,'dependencies'))list(m.dependencies,100,d=>{shape(d,['id','version']);allow(d.id,ctx.dependencies);id(d.version)},d=>d.id);
 if(Object.hasOwn(m,'references'))list(m.references,100,p=>approvedPath(p,ctx));
 return {manifest:m,verifiedOrigin:false,claimsVerified:false};
}
export function previewProject(manifest,snapshot){
 // Both inputs are outputs of local readers. Match identities only; do not
 // attribute a newer manifest or GitHub HEAD to an installed APK.
 ok(manifest&&snapshot&&manifest.verifiedOrigin===false&&manifest.claimsVerified===false&&snapshot.snapshot,'prévia inválida');
 const m=manifest.manifest,s=snapshot.snapshot;
 ok(m.projectId===s.projectId&&m.packageId===s.app.packageId,'identidade divergente');
 return {projectId:m.projectId,name:m.name,manifestVersion:m.version.versionName,installedVersion:s.app.versionName,versionMatch:m.version.versionName===s.app.versionName&&m.version.versionCode===s.app.versionCode,capabilities:(m.capabilities||[]).map(c=>({id:c.id,declaredStatus:c.status,verified:false})),metrics:s.metrics.map(x=>({...x})),verifiedOrigin:false};
}
