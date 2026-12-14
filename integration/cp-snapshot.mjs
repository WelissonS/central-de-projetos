// CP-Integration v0.1: local, provisional consumer for synthetic snapshots.
// No storage, network, credentials, aggregation, producer writes or authentication.
const MAX_BYTES=256*1024, MAX_METRICS=200;
const specs=Object.freeze({
 'ai.requests':['requests','interval_total',['project','device','account']],
 'ai.tokens.input':['tokens','interval_total',['project','device','account']],
 'ai.tokens.output':['tokens','interval_total',['project','device','account']],
 'android.storage.app':['bytes','gauge',['device']],
 'android.storage.data':['bytes','gauge',['device']],
 'android.storage.cache':['bytes','gauge',['device']],
 'drive.storage.bytes':['bytes','gauge',['project','account']]
});
function requireOk(ok,label){if(!ok)throw Error('CP: '+label)}
function object(o,required,optional=[]){
 requireOk(o!==null&&typeof o==='object'&&!Array.isArray(o)&&Object.getPrototypeOf(o)===Object.prototype,'objeto inválido');
 requireOk(required.every(k=>Object.hasOwn(o,k))&&Object.keys(o).every(k=>required.includes(k)||optional.includes(k)),'campos incompatíveis');
}
function alias(s,max=80){
 requireOk(typeof s==='string'&&s.length<=max&&/^[a-zA-Z0-9][a-zA-Z0-9._-]*$/.test(s),'identificador inválido');
 // Syntax is not proof of absence of secrets: use approved aliases only.
 return s;
}
function approved(value,values){alias(value);requireOk(Array.isArray(values)&&values.includes(value),'alias não aprovado');return value}
function utc(s){
 requireOk(typeof s==='string'&&/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d{3})?Z$/.test(s),'horário UTC inválido');
 const t=Date.parse(s);requireOk(Number.isFinite(t)&&new Date(t).toISOString()===s.replace(/Z$/,s.includes('.')?'Z':'.000Z'),'data inválida');return t;
}
function metric(m,ctx,observed){
 object(m,['metric','scope','unit','aggregation','value','evidence','source'],['coverage','from','to','provider','model','accountRef','keyRef']);
 requireOk(typeof m.metric==='string'&&Object.hasOwn(specs,m.metric),'métrica ainda não suportada');
 const [unit,agg,scopes]=specs[m.metric];
 requireOk(m.unit===unit&&m.aggregation===agg&&scopes.includes(m.scope),'unidade, janela ou escopo incompatível');
 requireOk(['observed','estimated','reference','unknown'].includes(m.evidence),'evidência inválida');
 if(Object.hasOwn(m,'coverage'))requireOk(['complete','partial','unknown'].includes(m.coverage),'cobertura inválida');
 requireOk(m.evidence==='unknown'?m.value===null:Number.isSafeInteger(m.value)&&m.value>=0&&(m.value!==0||m.evidence==='observed'),'valor incompatível com evidência');
 approved(m.source,ctx.sources);
 for(const [k,list] of [['provider','providers'],['model','models'],['accountRef','accounts'],['keyRef','keys']]){
  if(Object.hasOwn(m,k))approved(m[k],ctx[list]);
 }
 if(m.metric.startsWith('ai.'))requireOk(Object.hasOwn(m,'provider')&&Object.hasOwn(m,'model')&&Object.hasOwn(m,'accountRef'),'identidade de IA incompleta');
 if(m.scope==='account')requireOk(Object.hasOwn(m,'accountRef'),'conta ausente');
 if(agg==='interval_total'){
  const from=utc(m.from),to=utc(m.to);requireOk(from<to&&to<=observed,'janela inválida');
 }else requireOk(!Object.hasOwn(m,'from')&&!Object.hasOwn(m,'to'),'gauge não é intervalo');
 return m;
}
function sorted(o){if(Array.isArray(o))return o.map(sorted);if(o&&typeof o==='object')return Object.fromEntries(Object.keys(o).sort().map(k=>[k,sorted(o[k])]));return o}
function canonical(o){return JSON.stringify(sorted(o))}
function seriesKey(s,m){
 // For account/project scopes, device is deliberately NOT part of the key.
 return canonical([s.projectId,m.metric,m.scope,m.scope==='device'?s.deviceId:null,m.provider??null,m.model??null,m.accountRef??null,m.keyRef??null]);
}
export function readSnapshot(bytes,ctx,nowMs){
 requireOk(ctx&&ctx.enabled===true,'fonte não autorizada ou revogada');
 requireOk(Number.isSafeInteger(nowMs)&&nowMs>0,'relógio de referência inválido');
 requireOk(bytes instanceof Uint8Array&&bytes.byteLength>0&&bytes.byteLength<=MAX_BYTES,'tamanho inválido');
 let s;try{s=JSON.parse(new TextDecoder('utf-8',{fatal:true}).decode(bytes))}catch{throw Error('CP: JSON ou UTF-8 inválido')}
 object(s,['schemaVersion','kind','projectId','snapshotId','app','deviceId','observedAt','metrics']);
 requireOk(s.schemaVersion===1&&s.kind==='cp-metrics','versão ou formato não suportado');
 alias(s.projectId);requireOk(s.projectId===ctx.projectId,'projeto divergente');alias(s.snapshotId);approved(s.deviceId,ctx.devices);
 object(s.app,['packageId','versionName','versionCode']);
 alias(s.app.packageId,180);requireOk(s.app.packageId===ctx.packageId,'pacote divergente');alias(s.app.versionName);
 requireOk(Number.isSafeInteger(s.app.versionCode)&&s.app.versionCode>=1,'versão inválida');
 const time=utc(s.observedAt);requireOk(time<=nowMs+5*60*1000,'observação futura');
 requireOk(Array.isArray(s.metrics)&&s.metrics.length>0&&s.metrics.length<=MAX_METRICS,'quantidade de métricas inválida');
 const seen=new Set(), intervals=new Map();
 for(const m of s.metrics){
  metric(m,ctx,time);const series=seriesKey(s,m),isInterval=m.aggregation==='interval_total';
  const from=isInterval?utc(m.from):null,to=isInterval?utc(m.to):null;
  const k=canonical([series,from,to]);requireOk(!seen.has(k),'métrica repetida');seen.add(k);
  if(isInterval){
   const prev=intervals.get(series)||[];
   requireOk(!prev.some(([a,b])=>from<b&&a<to),'intervalos sobrepostos no snapshot');
   prev.push([from,to]);intervals.set(series,prev);
  }
 }
 return {snapshot:s,stale:nowMs-time>24*60*60*1000,canonical:canonical(s)};
}
export function previewSnapshot(bytes,ctx,nowMs,priorBytes=[]){
 // Historical bytes must already belong to this approved source. Revalidate;
 // caller is responsible for retrieving history and performing an atomic commit.
 requireOk(Array.isArray(priorBytes)&&priorBytes.length<=100,'histórico de prévia excedido');
 requireOk(priorBytes.every(b=>b instanceof Uint8Array)&&priorBytes.reduce((sum,b)=>sum+b.byteLength,0)<=4*1024*1024,'volume de histórico excedido');
 const cur=readSnapshot(bytes,ctx,nowMs),s=cur.snapshot,overlaps=[],history=new Map();
 let duplicate=false,conflict=false;
 for(const oldBytes of priorBytes){
  const old=readSnapshot(oldBytes,ctx,nowMs),id=old.snapshot.snapshotId;
  if(id===s.snapshotId){if(old.canonical===cur.canonical)duplicate=true;else conflict=true;}
  if(history.has(id)&&history.get(id).canonical!==old.canonical)conflict=true;
  history.set(id,old);
 }
 if(conflict)return {status:'conflict',stale:cur.stale};
 if(duplicate)return {status:'duplicate',stale:cur.stale};
 for(const old of history.values()){
  for(const m of s.metrics)for(const n of old.snapshot.metrics){
   if(m.aggregation==='interval_total'&&seriesKey(s,m)===seriesKey(old.snapshot,n)&&utc(m.from)<utc(n.to)&&utc(n.from)<utc(m.to))overlaps.push(m.metric);
  }
 }
 return {status:overlaps.length?'review-overlap':'preview',stale:cur.stale,snapshot:s,overlapMetrics:[...new Set(overlaps)],verifiedOrigin:false};
}
