'use strict';
// Local test build only. This does not authorize access to real user data.
const nativePreview=(()=>{
 const LIMIT=8*1024*1024;
 let pending=null,seq=0;
 function invoke(kind,fn){
  if(pending)return Promise.reject(Error('Já existe uma operação de arquivo em andamento.'));
  return new Promise((resolve,reject)=>{
   const id=String(++seq);
   const timer=setTimeout(()=>{if(pending?.id===id){pending=null;reject(Error('Operação não confirmada. Reabra o aplicativo antes de repetir.'))}},300000);
   pending={id,kind,resolve,reject,timer};
   try{fn(id)}catch(e){clearTimeout(timer);pending=null;reject(e)}
  });
 }
 function complete(id,ok,payload,name){
  if(pending?.id!==id)return;
  const p=pending;pending=null;clearTimeout(p.timer);
  if(!ok){p.reject(Error(payload||'Operação cancelada.'));return}
  if(p.kind==='read'){
   try{
    if(typeof payload!=='string'||payload.length>Math.ceil(LIMIT/3)*4)throw Error('Arquivo acima do limite de teste.');
    const bytes=Uint8Array.from(atob(payload),c=>c.charCodeAt(0));
    if(bytes.length>LIMIT)throw Error('Arquivo acima do limite de teste.');
    p.resolve(new File([bytes],name||'teste.zip',{type:'application/zip'}))
   }catch(e){p.reject(e)}
  }else p.resolve();
 }
 async function save(blob,name){
  if(!(blob instanceof Blob)||blob.size===0||blob.size>LIMIT||!/^Central-r[0-9]+-[0-9TZ-]+\.zip$/.test(name))throw Error('Nesta prévia, apenas ZIP de teste até 8 MiB pode ser salvo.');
  const b=new Uint8Array(await blob.arrayBuffer());let text='';
  for(let i=0;i<b.length;i+=32768)text+=String.fromCharCode(...b.subarray(i,i+32768));
  await invoke('save',id=>CentralPreviewFiles.saveZip(id,'TESTE-'+name,btoa(text)));
 }
 function read(){return invoke('read',id=>CentralPreviewFiles.readZip(id))}
 return Object.freeze({save,read,complete});
})();
window.centralPreviewFileResult=(...args)=>nativePreview.complete(...args);
