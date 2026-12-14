'use strict';
const results=document.getElementById('results'),run=document.getElementById('run'),status=document.getElementById('status');
function row(name,state,detail){const li=document.createElement('li');li.dataset.state=state;li.textContent=name+' — '+detail;results.append(li)}
function request(req){return new Promise((resolve,reject)=>{req.onsuccess=()=>resolve(req.result);req.onerror=()=>reject(req.error)})}
function completion(tx){return new Promise((resolve,reject)=>{tx.oncomplete=resolve;tx.onabort=tx.onerror=()=>reject(tx.error||Error('Transação interrompida'))})}
async function cryptoTest(){
 const data=new TextEncoder().encode('central-lab-sintetico');
 const salt=crypto.getRandomValues(new Uint8Array(16)),iv=crypto.getRandomValues(new Uint8Array(12));
 const base=await crypto.subtle.importKey('raw',new TextEncoder().encode('senha-ficticia-lab'),'PBKDF2',false,['deriveKey']);
 const key=await crypto.subtle.deriveKey({name:'PBKDF2',salt,iterations:600000,hash:'SHA-256'},base,{name:'AES-GCM',length:256},false,['encrypt','decrypt']);
 const cipher=new Uint8Array(await crypto.subtle.encrypt({name:'AES-GCM',iv},key,data));
 const plain=new Uint8Array(await crypto.subtle.decrypt({name:'AES-GCM',iv},key,cipher));
 if(plain.length!==data.length||plain.some((b,i)=>b!==data[i]))throw Error('Conteúdo não confere');
 cipher[0]^=1;let rejected=false;try{await crypto.subtle.decrypt({name:'AES-GCM',iv},key,cipher)}catch{rejected=true}
 if(!rejected)throw Error('Adulteração não rejeitada');
 return 'PBKDF2 600 mil + AES-GCM; adulteração rejeitada';
}
async function dbTest(){
 const opening=indexedDB.open('central-android-lab-v1',1);opening.onupgradeneeded=()=>opening.result.createObjectStore('diagnostico');
 const db=await request(opening);
 try{
  const read=db.transaction('diagnostico','readonly'),done=completion(read);
  const prior=await request(read.objectStore('diagnostico').get('marker'));await done;
  const tx=db.transaction('diagnostico','readwrite'),written=completion(tx);
  tx.objectStore('diagnostico').put('central-lab-v1','marker');await written;
  const check=db.transaction('diagnostico','readonly'),checked=completion(check);
  const value=await request(check.objectStore('diagnostico').get('marker'));await checked;
  if(value!=='central-lab-v1')throw Error('Leitura não confere');
  return prior==='central-lab-v1'?'Registro anterior encontrado; leitura e escrita OK':'Registro novo salvo; reabra para verificar persistência';
 }finally{db.close()}
}
async function test(name,fn){try{row(name,'ok',await fn())}catch(e){row(name,'error',String(e?.message||e).slice(0,180));return false}return true}
run.addEventListener('click',async()=>{
 run.disabled=true;results.replaceChildren();status.textContent='Executando testes locais…';
 let pass=true;
 try{
  pass=(await test('Contexto seguro',async()=>{if(!window.isSecureContext)throw Error('Contexto inseguro');return location.origin}))&&pass;
  pass=(await test('Criptografia',cryptoTest))&&pass;
  pass=(await test('Banco IndexedDB',dbTest))&&pass;
  for(const [name,present] of [['Seleção de pasta',typeof window.showDirectoryPicker==='function'],['Web Locks',!!navigator.locks],['Clipboard',!!navigator.clipboard],['Service Worker',!!navigator.serviceWorker],['Blob',typeof Blob==='function']])row(name,'info',present?'API presente; operação não testada':'API ausente; avaliar adaptador nativo');
  status.textContent=pass?'Diagnóstico básico aprovado. Não é validação do aplicativo completo.':'Falha em teste básico. Revisão necessária.';
 }finally{run.disabled=false}
});
