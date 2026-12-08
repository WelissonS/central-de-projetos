'use strict';
const VERSION='1.2.0', SCHEMA=1, $=id=>document.getElementById(id), enc=new TextEncoder(), dec=new TextDecoder();
const sections=['auth','gate','dashboard','project-view','editor','import-panel','storage-panel','recovery-panel']; const statuses=['Em andamento','Em pausa','Planejado','Finalizado','Arquivado'];
const defs=[['name','Nome do projeto'],['type','Tipo (HTML, site, add-on, radar...)'],['status','Status','select'],['version','Versão atual'],['created','Data de início','date'],['services','Serviços utilizados'],['repo','Repositório GitHub'],['site','URL publicada'],['account','Conta utilizada (sem senha)'],['limits','Limitações / plano','area'],['description','Objetivo do projeto','area'],['done','O que já foi feito','area'],['current','Onde paramos','area'],['next','Próximas etapas / pendências','area'],['notes','Observações técnicas / links adicionais','area']];
let db, record, key, state, folder, draft, pendingFileMode, busy=false, lockTimer, editingIndex=-1;
const now=()=>new Date().toISOString(), clone=x=>JSON.parse(JSON.stringify(x)), projectId=n=>'Projeto '+String(n).padStart(2,'0');
const b64=b=>{let s='';const a=new Uint8Array(b);for(let i=0;i<a.length;i+=32768)s+=String.fromCharCode(...a.subarray(i,i+32768));return btoa(s)};const unb64=s=>Uint8Array.from(atob(s),c=>c.charCodeAt(0));
function el(tag,text,cls){const n=document.createElement(tag);if(text!==undefined)n.textContent=text;if(cls)n.className=cls;return n}
function button(text,fn,cls='secondary'){const b=el('button',text,cls);b.type='button';b.addEventListener('click',()=>run(fn));return b}
let screen='auth', viewedId=null;
function armBack(){if(history.state?.centralBack!==true)history.pushState({centralBack:true},'')}
function show(id){
 document.getElementById('back-clean')?.remove();
 for(const s of sections)$(s).hidden=s!==id;
 if(id!=='project-view')$('view-body').replaceChildren();
 $('lock').hidden=!key;screen=id;
 if(key&&id!=='auth'&&id!=='dashboard')armBack();
 window.scrollTo(0,0)
}
function leaveEditor(){
 if(!confirm('Descartar alterações não salvas?'))return;
 draft=null;
 for(const id of ['fields','custom','secrets','attachments','history'])$(id).replaceChildren();
 $('note').value='';$('attach').value='';
 if(viewedId!==null&&state.projects.some(p=>p.id===viewedId))openProject(viewedId);else{render();show('dashboard')}
}
window.addEventListener('popstate',()=>{
 if(!key||screen==='auth'||screen==='dashboard')return;
 armBack();
 if(busy){msg('Operação em andamento. Aguarde a conclusão.');return}
 if(screen==='gate'&&dirty()){msg('Confirme o backup antes de voltar.');return}
 if(screen==='editor'){leaveEditor();return}
 if(screen==='import-panel'&&$('import-text').value.trim()&&!confirm('Descartar relatório ainda não aplicado?'))return;
 render();show('dashboard')
});
function msg(s=''){ $('message').textContent=s }
async function run(fn){if(busy)return;busy=true;msg();try{await fn()}catch(e){msg(e.message||String(e))}finally{busy=false}}
function dbOpen(){return new Promise((res,rej)=>{const r=indexedDB.open('central-projetos-v1',1);r.onupgradeneeded=()=>r.result.createObjectStore('data');r.onsuccess=()=>res(r.result);r.onerror=()=>rej(r.error)})}
function dbGet(k){return new Promise((res,rej)=>{const r=db.transaction('data').objectStore('data').get(k);r.onsuccess=()=>res(r.result);r.onerror=()=>rej(r.error)})}
function dbPut(k,v){return new Promise((res,rej)=>{const t=db.transaction('data','readwrite');t.objectStore('data').put(v,k);t.oncomplete=res;t.onerror=()=>rej(t.error);t.onabort=()=>rej(t.error||Error('Gravação cancelada'))})}
function replaceRecord(expected,next){return new Promise((res,rej)=>{const t=db.transaction('data','readwrite'), store=t.objectStore('data'), r=store.get('record');let conflict=false;r.onsuccess=()=>{if((r.result?.envelope?.data||null)!==(expected?.envelope?.data||null)){conflict=true;t.abort();return}store.put(next,'record')};t.oncomplete=res;t.onabort=()=>rej(Error(conflict?'Outra aba alterou o arquivo. Feche as outras abas e reabra o aplicativo.':'Não foi possível gravar o arquivo.'));t.onerror=()=>rej(t.error)})}
async function derive(password,salt){const base=await crypto.subtle.importKey('raw',enc.encode(password),'PBKDF2',false,['deriveKey']);return crypto.subtle.deriveKey({name:'PBKDF2',salt:unb64(salt),iterations:600000,hash:'SHA-256'},base,{name:'AES-GCM',length:256},false,['encrypt','decrypt'])}
async function seal(data,k,salt){const iv=crypto.getRandomValues(new Uint8Array(12));return {format:'central-projetos',schema:SCHEMA,kdf:'PBKDF2-SHA256-600000',cipher:'AES-256-GCM',salt,iv:b64(iv),data:b64(await crypto.subtle.encrypt({name:'AES-GCM',iv},k,enc.encode(JSON.stringify(data))))}}
function validateEnvelope(e){if(!e||e.format!=='central-projetos'||e.schema!==1||e.kdf!=='PBKDF2-SHA256-600000'||e.cipher!=='AES-256-GCM'||typeof e.data!=='string'||typeof e.salt!=='string'||typeof e.iv!=='string'||unb64(e.salt).length!==16||unb64(e.iv).length!==12)throw Error('Backup incompatível ou inválido.');return e}
async function unseal(e,k){validateEnvelope(e);let x;try{x=JSON.parse(dec.decode(await crypto.subtle.decrypt({name:'AES-GCM',iv:unb64(e.iv)},k,unb64(e.data))))}catch{throw Error('Senha incorreta ou arquivo adulterado.')}if(!x||x.schema!==1||!Array.isArray(x.projects)||!Number.isSafeInteger(x.revision)||!Number.isSafeInteger(x.nextId)||!x.projects.every(p=>Number.isSafeInteger(p.id)&&Array.isArray(p.history)&&Array.isArray(p.attachments)&&Array.isArray(p.custom)&&Array.isArray(p.secrets)))throw Error('Estrutura do arquivo inválida.');return x}
async function persist(next){normalizeState(next);const envelope=await seal(next,key,record.envelope.salt);const r={envelope,confirmed:null,confirmedAt:null};await replaceRecord(record,r);record=r;state=next}
async function mutate(next){next.revision=state.revision+1;next.updated=now();next.appVersion=VERSION;await persist(next);await gateOrDash(true)}
function dirty(){return record?.confirmed!==state?.revision||state?.appVersion!==VERSION}
// A confirmação de uma revisão é independente da permissão temporária da pasta.
async function revalidateOrSave(ask=false){
 const root=await permission(ask);
 if(dirty()){
   let previous=null;
   try{await checkLinkedBackup();previous=await identity(root)}catch(e){if(['NotAllowedError','SecurityError','AbortError'].includes(e.name))throw e}
   if(previous?.current){await confirmBackup('folder',previous.current);return}
 }
 await saveFolder(false);
}
async function gateOrDash(auto=false){
 if(!key)return;
 if(state.appVersion!==VERSION||!state.vaultId){const next=clone(state);normalizeState(next);const central=next.projects.find(p=>p.id===0);if(central){central.version=VERSION;
 if(central.current==='Versão 1.1.0: estrutura local de pastas, histórico, backups e orçamento. Publicação ainda não confirmada.')central.current='Versão 1.2.0: cartões compactos, ficha de leitura em abas, histórico recolhido e navegação interna.';
 if(central.services==='GitHub Pages (publicação prevista)')central.services='GitHub Pages';
 if(!central.repo)central.repo='https://github.com/WelissonS/central-de-projetos';
 if(!central.site)central.site='https://welissons.github.io/central-de-projetos/';
 central.history.push({at:now(),note:'Atualização do aplicativo para '+VERSION});}next.appVersion=VERSION;next.revision++;next.updated=now();await persist(next)}
 if(dirty()){
   show('gate');$('gate-title').textContent='Backup obrigatório';
   $('gate-info').textContent='Revisão '+state.revision+' · Confirme o backup antes de acessar seus projetos.'+(folder?' Use Salvar backup agora para autorizar a pasta já vinculada, sem selecioná-la de novo.':'');
   folderStatus();
   if(auto&&folder){try{if(await folder.queryPermission({mode:'readwrite'})==='granted'){await revalidateOrSave(false);return}}catch(e){msg('Não foi possível confirmar automaticamente: '+e.message)}}
   return;
 }
 // Sem alterações, abra o estado local imediatamente. A conferência física é sob demanda.
 render();show('dashboard');
}
async function verifyFolderFromDashboard(){
 await permission(true);
 try{await checkLinkedBackup()}catch(e){
   if(['NotAllowedError','SecurityError','AbortError'].includes(e.name)||await folder.queryPermission({mode:'readwrite'})!=='granted')throw Error('Acesso à pasta indisponível. O último backup confirmado foi preservado.');
   const next={...record,confirmed:null};await replaceRecord(record,next);record=next;
   show('gate');$('gate-title').textContent='Backup precisa de revisão';$('gate-info').textContent=e.message;folderStatus();return;
 }
 const marker=await identity(folder);await confirmBackup('folder',marker.current);
}
function backupText(){return JSON.stringify(record.envelope)}
function download(blob,name){const a=el('a');const u=URL.createObjectURL(blob);a.href=u;a.download=name;document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(u),30000)}
function pick(mode){pendingFileMode=mode;$('file-picker').value='';$('file-picker').click()}
function authUI(){show('auth');$('password').value='';$('repeat').value='';$('repeat-label').hidden=!!record;$('repeat').required=!record;$('auth-title').textContent=record?'Desbloquear seus projetos.':'Seu espaço de projetos.';$('auth-text').textContent=record?'Digite a senha mestra para acessar seu arquivo local.':'Crie uma senha mestra. Seus dados e backups ficam criptografados no aparelho, não no GitHub.';$('auth-submit').textContent=record?'Desbloquear':'Criar arquivo local';$('restore-start').hidden=!!record;$('restore-folder').hidden=!!record}
function resetLock(){clearTimeout(lockTimer);if(key)lockTimer=setTimeout(lock,10*60*1000)}
function lock(){if(busy){resetLock();return}clearTimeout(lockTimer);key=null;state=null;draft=null;viewedId=null;$('view-title').textContent='';$('view-id').textContent='';$('view-tabs').replaceChildren();$('view-body').replaceChildren();$('edit-title').textContent='';$('edit-id').textContent='';for(const id of ['fields','custom','secrets','attachments','history','projects','stats','target','storage-details','recovery-details','export-project'])$(id).replaceChildren();for(const id of ['note','import-text','search','attach','import-file'])$(id).value='';msg();authUI()}
function newProject(n){return {id:n,name:'',type:'',status:'Em andamento',version:'',created:'',services:'',repo:'',site:'',account:'',limits:'',description:'',done:'',current:'',next:'',notes:'',custom:[],secrets:[],attachments:[],history:[],updated:now()}}
function initial(){const p=newProject(0);Object.assign(p,{name:'Central de Projetos',type:'Site / PWA',version:VERSION,created:'2026-12-08',services:'GitHub Pages (publicação prevista)',description:'Central pessoal para organizar todos os projetos, arquivos, credenciais e histórico.',current:'Versão 1.1.0: estrutura local de pastas, histórico, backups e orçamento. Publicação ainda não confirmada.',next:'Publicar, instalar, selecionar a pasta principal e testar a restauração. Integrações externas previstas para 1.2.0.',history:[{at:now(),note:'Criação da Central — Projeto 00.'}]});return {schema:1,revision:1,nextId:1,vaultId:crypto.randomUUID(),budgetGB:10,appVersion:VERSION,updated:now(),projects:[p]}}
$('auth-form').addEventListener('submit',e=>{e.preventDefault();run(async()=>{const password=$('password').value;if(!record){if(password.length<12||password!==$('repeat').value)throw Error('Use pelo menos 12 caracteres e confirme a senha.');const salt=b64(crypto.getRandomValues(new Uint8Array(16)));const k=await derive(password,salt), s=normalizeState(initial()), envelope=await seal(s,k,salt), r={envelope,confirmed:null};await replaceRecord(null,r);record=r;state=s;key=k}else{const k=await derive(password,record.envelope.salt);const s=await unseal(record.envelope,k);state=s;key=k}$('password').value='';$('repeat').value='';resetLock();await gateOrDash(true)})});
$('restore-start').onclick=()=>{if(!$('password').value){msg('Digite a senha mestra do backup antes de selecionar o arquivo.');return}pick('restore')};$('file-picker').onchange=()=>run(async()=>{const f=$('file-picker').files[0];if(!f)return;await handleBackupFile(f,pendingFileMode)});
$('folder').onclick=()=>run(selectFolder);$('backup').onclick=()=>run(()=>revalidateOrSave(true));$('download').onclick=()=>run(manualBackup);$('verify').onclick=()=>pick('verify');$('lock').onclick=lock;
function render(){const list=state.projects.filter(p=>p.id!==0);const stats=$('stats');stats.replaceChildren();for(const [n,label] of [[list.length,'Projetos'],[list.filter(p=>p.status==='Em andamento').length,'Em andamento'],[list.filter(p=>p.status==='Planejado'||p.status==='Em pausa').length,'Planejados / em pausa']]){const box=el('div',undefined,'stat');box.append(el('strong',n),el('small',label));stats.append(box)}$('backup-status').textContent=(record.mode==='manual'?'Cópia manual conferida · revisão ':'Último backup conferido · revisão ')+state.revision+' · '+(record.confirmedAt?new Date(record.confirmedAt).toLocaleString('pt-BR'):'');const old=$('folder-verify-now');if(old)old.remove();if(folder){const b=button('Autorizar / verificar pasta',verifyFolderFromDashboard);b.id='folder-verify-now';$('backup-status').insertAdjacentElement('afterend',b)}if(record.mode==='folder')$('backup-status').textContent+=' · conferência física sob demanda';renderList()}
function customValue(p,pattern){return (p.custom||[]).find(x=>pattern.test(x.name||''))?.value||''}
function shortText(value,max=150){const t=String(value||'').replace(/\s+/g,' ').trim();return t.length>max?t.slice(0,max-1).trimEnd()+'…':t}
function versionParts(p){
 const official=customValue(p,/^versão oficial$/i);
 const experimental=customValue(p,/^versão experimental(?: atual)?$/i);
 return {official:official||(!experimental?shortText(p.version,90):''),experimental,explicit:!!official}
}
function addLinks(parent,p){for(const [name,url] of [['Site',p.site],['GitHub',p.repo]])if(/^https?:\/\//i.test(url||''))parent.append(button(name,()=>window.open(url,'_blank','noopener,noreferrer')))}
function renderList(){
 if(!state)return;
 const q=$('search').value.toLocaleLowerCase(),filter=$('filter').value,box=$('projects');box.replaceChildren();
 const list=state.projects.filter(p=>(!filter||p.status===filter)&&[projectId(p.id),...defs.map(([k])=>p[k])].join(' ').toLocaleLowerCase().includes(q)).sort((a,b)=>a.id-b.id);
 for(const p of list){
  const c=el('article',undefined,'project compact-project'),v=versionParts(p);
  c.append(el('p',projectId(p.id),'eyebrow'),el('h2',p.name||'Sem nome'),el('span',p.status,'tag'),el('p',shortText(p.type,75)||'Tipo não informado','muted card-type'));
  if(v.official)c.append(el('p',(v.explicit?'Oficial: ':'Versão: ')+shortText(v.official,65),'card-version'));
  if(v.experimental)c.append(el('p','Experimental: '+shortText(v.experimental,85),'card-version'));
  const phase=customValue(p,/^fase de continuidade$/i)||p.current||p.description;
  c.append(el('p',shortText(phase,150)||'Nenhuma descrição registrada.','card-summary'));
  const actions=el('div',undefined,'actions card-actions');
  actions.append(button('Abrir projeto',()=>openProject(p.id),'primary'));addLinks(actions,p);
  c.append(actions);box.append(c)
 }
 if(!list.length)box.append(el('p','Nenhum projeto encontrado.','muted'))
}
function readField(parent,label,value,expand=false){
 const t=String(value||'').trim();if(!t)return;
 const item=el(expand?'details':'div',undefined,'read-field');
 if(expand){item.append(el('summary',label),el('p',t,'read-text'))}
 else{item.append(el('h3',label),el('p',t,'read-text'))}
 parent.append(item)
}
function renderHistory(parent,p){
 parent.replaceChildren();
 const list=[...p.history].reverse();
 if(!list.length){parent.append(el('p','Sem histórico.','muted'));return}
 for(const h of list){
  const note=String(h.note||''), imported=note.startsWith('Relatório importado:');
  const d=el('details',undefined,'history-item');
  const stamp=new Date(h.at).toLocaleString('pt-BR');
  d.append(el('summary',stamp+' · '+(imported?'Relatório importado':shortText(note,100)||'Atualização')));
  d.append(el('pre',note,'history-content'));
  if(imported)d.append(button('Baixar relatório original',()=>{if(confirm('O relatório pode conter informações privadas. Baixar para uso local?')){const raw=note.slice('Relatório importado:'.length).trimStart();let ext='txt';try{JSON.parse(raw);ext='json'}catch{}download(new Blob([raw],{type:ext==='json'?'application/json':'text/plain;charset=utf-8'}),'relatorio-'+String(p.id).padStart(2,'0')+'.'+ext)}}));
  parent.append(d)
 }
}
const VIEW_TABS=['Visão geral','Infraestrutura','Desenvolvimento','Arquivos','Histórico','Credenciais'];
function openProject(id,tab='Visão geral'){
 const p=state?.projects.find(x=>x.id===id);if(!p)return;
 viewedId=id;$('view-id').textContent=projectId(p.id);$('view-title').textContent=p.name||'Sem nome';$('view-status').textContent=p.status;
 show('project-view');renderProjectTab(p,tab)
}
function renderProjectTab(p,tab){
 const nav=$('view-tabs'),out=$('view-body');nav.replaceChildren();out.replaceChildren();
 for(const name of VIEW_TABS){const b=el('button',name,'secondary view-tab');b.type='button';b.setAttribute('aria-pressed',String(name===tab));b.onclick=()=>renderProjectTab(p,name);nav.append(b)}
 const v=versionParts(p);
 if(tab==='Visão geral'){
  const info=el('div',undefined,'read-grid');
  readField(info,v.explicit?'Versão oficial':'Versão informada',v.official||(!v.experimental?p.version:'Não informada'));
  readField(info,'Versão experimental',v.experimental);
  readField(info,'Tipo',p.type);
  readField(info,'Data de início',p.created||'Não informada');
  readField(info,'Última atualização',p.updated?new Date(p.updated).toLocaleString('pt-BR'):'Não informada');
  out.append(info);
  const phase=customValue(p,/^fase de continuidade$/i);
  if(phase)readField(out,'Situação atual',phase);
  readField(out,'Objetivo',p.description,p.description?.length>600);
  readField(out,'Onde paramos — detalhes',p.current,p.current?.length>400);
  readField(out,'Próximas etapas',p.next,p.next?.length>400);
  const links=el('div',undefined,'actions');addLinks(links,p);out.append(links)
 }else if(tab==='Infraestrutura'){
  readField(out,'Serviços utilizados',p.services);
  readField(out,'Repositório GitHub',p.repo);
  readField(out,'URL publicada',p.site);
  readField(out,'Conta utilizada (sem senha)',p.account);
  readField(out,'Limitações / plano',p.limits,true);
  const links=el('div',undefined,'actions');addLinks(links,p);out.append(links)
 }else if(tab==='Desenvolvimento'){
  readField(out,'Registro completo de versões',p.version);
  readField(out,'O que já foi feito',p.done,true);
  readField(out,'Onde paramos',p.current,true);
  readField(out,'Próximas etapas / pendências',p.next,true);
  readField(out,'Observações técnicas / links adicionais',p.notes,true);
  out.append(el('h2','Campos adicionais'));
  for(const x of p.custom||[])readField(out,x.name||'Campo adicional',x.value,String(x.value||'').length>300);
  if(!p.custom?.length)out.append(el('p','Nenhum campo adicional.','muted'))
 }else if(tab==='Arquivos'){
  out.append(el('p','Arquivos efetivamente anexados à Central. Menções no relatório não são anexos.','muted'));
  for(const a of p.attachments){const item=el('div',undefined,'read-field');item.append(el('h3',a.name),el('p',Math.ceil(a.size/1024)+' KB','muted'),button('Baixar',()=>download(new Blob([unb64(a.data)],{type:'application/octet-stream'}),a.name)));out.append(item)}
  if(!p.attachments.length)out.append(el('p','Nenhum arquivo anexado.','muted'));
  for(const x of p.custom||[])if(/^arquivo/i.test(x.name))readField(out,x.name+' (referência)',x.value);
 }else if(tab==='Histórico'){renderHistory(out,p)}
 else{
  out.append(el('p',p.secrets.length?p.secrets.length+' credencial(is) cadastrada(s). Os valores não são exibidos na consulta.':'Nenhuma credencial cadastrada.','muted'));
  if(p.secrets.length)out.append(button('Gerenciar credenciais',()=>edit(p.id)));
 }
 if(!out.textContent.trim())out.append(el('p','Nenhuma informação registrada nesta aba.','muted'))
}
$('view-back').onclick=()=>{viewedId=null;render();show('dashboard')};
$('view-edit').onclick=()=>{if(viewedId!==null)edit(viewedId)};
$('search').oninput=renderList;$('filter').onchange=renderList;$('new').onclick=()=>{viewedId=null;edit(null)};$('cancel').onclick=leaveEditor;
function pair(container,obj,secret=false){const row=el('div',undefined,'pair');const a=el('label','Nome');const k=el('input');k.value=obj.name||'';k.placeholder=secret?'Ex.: Token API':'Ex.: Limite de requisições';a.append(k);const b=el('label','Valor');const v=el(secret?'input':'textarea');if(secret)v.type='password';v.autocomplete='off';v.value=obj.value||'';b.append(v);const actions=el('div',undefined,'actions');if(secret)actions.append(button('Mostrar',()=>{v.type=v.type==='password'?'text':'password'}));actions.append(button('Remover',()=>{if(confirm('Remover este campo?'))row.remove()}));row.append(a,b,actions);container.append(row)}
function collectPairs(id){return [...$(id).querySelectorAll('.pair')].map(r=>{const a=r.querySelectorAll('input,textarea');return {name:a[0].value.trim(),value:a[1].value}}).filter(x=>x.name||x.value)}
function edit(id){editingIndex=state.projects.findIndex(p=>p.id===id);draft=editingIndex>=0?clone(state.projects[editingIndex]):newProject(state.nextId);$('edit-id').textContent=projectId(draft.id);$('edit-title').textContent=draft.name||'Novo projeto';$('fields').replaceChildren();for(const [k,label,type] of defs){const l=el('label',label,type==='area'?'wide':'');let input;if(type==='select'){input=el('select');for(const s of statuses){const o=el('option',s);o.value=s;input.append(o)}}else{input=el(type==='area'?'textarea':'input');if(type==='date')input.type='date'}input.id='f-'+k;input.value=draft[k]||'';if(k==='name')input.required=true;if(draft.id===0&&['name','version','status'].includes(k))input.readOnly=true;if(draft.id===0&&k==='status')input.disabled=true;l.append(input);$('fields').append(l)}$('custom').replaceChildren();$('secrets').replaceChildren();draft.custom.forEach(x=>pair($('custom'),x));draft.secrets.forEach(x=>pair($('secrets'),x,true));$('note').value='';$('attach').value='';renderAttachments();$('history').replaceChildren();renderHistory($('history'),draft);$('archive').hidden=editingIndex<0||draft.id===0;show('editor')}
$('add-field').onclick=()=>pair($('custom'),{});$('add-secret').onclick=()=>pair($('secrets'),{},true);
function renderAttachments(){$('attachments').replaceChildren();for(const a of draft.attachments){const r=el('div',undefined,'entry');r.append(el('strong',a.name),el('p',Math.ceil(a.size/1024)+' KB','muted'));const actions=el('div',undefined,'actions');actions.append(button('Baixar',()=>download(new Blob([unb64(a.data)],{type:'application/octet-stream'}),a.name)),button('Remover',()=>{if(confirm('Remover o anexo?')){draft.attachments=draft.attachments.filter(x=>x!==a);renderAttachments()}}));r.append(actions);$('attachments').append(r)}}
$('attach').onchange=()=>run(async()=>{const fs=[...$('attach').files];if(fs.some(f=>f.size>20*1024*1024)||draft.attachments.reduce((n,a)=>n+a.size,0)+fs.reduce((n,f)=>n+f.size,0)>40*1024*1024)throw Error('Limite de anexos excedido.');for(const f of fs)draft.attachments.push({name:f.name,size:f.size,data:b64(await f.arrayBuffer())});renderAttachments();$('attach').value=''});
async function saveProject(archive=false){if(!$('project-form').reportValidity())return;for(const [k] of defs)draft[k]=$('f-'+k).value.trim();if(!draft.name)throw Error('Informe o nome.');draft.custom=collectPairs('custom');draft.secrets=collectPairs('secrets');if(draft.id===0){draft.name='Central de Projetos';draft.version=VERSION;draft.status='Em andamento'}if(archive)draft.status='Arquivado';draft.updated=now();draft.history.push({at:now(),note:$('note').value.trim()||(archive?'Projeto arquivado.':editingIndex<0?'Projeto cadastrado.':'Cadastro atualizado.')});const next=clone(state);if(editingIndex<0){next.projects.push(draft);next.nextId++}else next.projects[editingIndex]=draft;await mutate(next);draft=null}
$('project-form').onsubmit=e=>{e.preventDefault();run(()=>saveProject())};$('archive').onclick=()=>run(async()=>{if(confirm('Arquivar este projeto? O histórico e os arquivos serão preservados.'))await saveProject(true)});
$('settings').onclick=()=>{show('gate');$('gate-title').textContent='Backups e pasta';$('gate-info').textContent='Gerencie sua pasta e crie uma nova cópia conferida.';folderStatus();if(!dirty()){const b=button('Voltar ao painel',()=>{b.remove();render();show('dashboard')});b.id='back-clean';$('gate').querySelector('.actions').append(b)}};
$('import').onclick=()=>{const target=$('target');target.replaceChildren();const o=el('option','Novo projeto');o.value='new';target.append(o);for(const p of state.projects){const o=el('option',projectId(p.id)+' — '+p.name);o.value=String(p.id);target.append(o)}$('import-text').value='';$('import-file').value='';show('import-panel')};$('import-cancel').onclick=()=>{show('dashboard')};$('import-file').onchange=()=>run(async()=>{const f=$('import-file').files[0];if(f){if(f.size>2*1024*1024)throw Error('Relatório limitado a 2 MB.');$('import-text').value=await f.text()}});
$('apply').onclick=()=>run(async()=>{const text=$('import-text').value.trim();if(!text)throw Error('Insira um relatório.');if(text.length>2*1024*1024)throw Error('Relatório grande demais.');const next=clone(state), id=$('target').value, isNew=id==='new', p=isNew?newProject(next.nextId):next.projects.find(x=>x.id===Number(id));if(!p)throw Error('Projeto não encontrado.');let data;try{data=JSON.parse(text)}catch{}if(data&&typeof data==='object'&&!Array.isArray(data)){if(data.project&&typeof data.project==='object')data=data.project;for(const [k] of defs){if(typeof data[k]==='string'&&data[k].trim()&&(k!=='status'||statuses.includes(data[k])))p[k]=data[k].trim()}if(Array.isArray(data.custom))for(const item of data.custom){if(typeof item?.name==='string'&&typeof item?.value==='string'){const old=p.custom.find(x=>x.name===item.name);if(old)old.value=item.value;else p.custom.push({name:item.name,value:item.value})}}}if(p.id===0){p.name='Central de Projetos';p.version=VERSION;p.status='Em andamento'}if(isNew&&!p.name){p.name=prompt('Nome do novo projeto:')?.trim();if(!p.name)return}const changes=defs.filter(([k])=>p[k]!==state.projects.find(x=>x.id===p.id)?.[k]&&p[k]).map(([,l])=>l);if(!confirm('Aplicar a '+projectId(p.id)+' — '+p.name+'?\nCampos atualizados: '+(changes.join(', ')||'nenhum; relatório no histórico')+'\nO texto original será preservado.'))return;p.history.push({at:now(),note:'Relatório importado:\n'+text});p.updated=now();if(isNew){next.projects.push(p);next.nextId++}await mutate(next)});
const TEMPLATE="Analise as informações disponíveis nesta conversa e nos arquivos deste projeto. Gere um relatório de continuidade deste projeto para o aplicativo Central de Projetos. A Central de Projetos é apenas o destino do relatório. O campo name deve conter o nome real do projeto analisado, sem acrescentar números de organização de pastas.\n\nConsulte, se tiver acesso autorizado, os repositórios GitHub, Render, Cloudflare e demais serviços vinculados, exclusivamente para leitura. Não altere nenhum projeto, arquivo, serviço ou configuração.\n\nEntregue um arquivo JSON para download (relatorio-projeto.json) e, opcionalmente, um TXT complementar. O JSON deve ser um objeto com os seguintes campos reconhecidos pela Central:\n- name: nome do projeto\n- type: tipo\n- status: Em andamento, Em pausa, Planejado, Finalizado ou Arquivado\n- version: versão confirmada\n- created: data inicial AAAA-MM-DD, se conhecida\n- services: serviços e plataformas utilizados\n- repo: URL ou identificação do repositório GitHub\n- site: URL publicada\n- account: identificação não confidencial da conta\n- limits: limitações e planos\n- description: objetivo\n- done: funcionalidades implementadas e verificadas\n- current: onde paramos e situação atual\n- next: pendências e próximas etapas\n- notes: decisões técnicas, histórico, estrutura de arquivos, erros conhecidos, mudanças identificadas, fontes consultadas, data de geração e informações que precisam de confirmação\n- custom: lista de objetos com name e value (ambos textos), para informações adicionais não confidenciais.\n\nTodos os campos, exceto custom, devem ser textos. Use os nomes exatos acima. Omita campos desconhecidos; não invente informações. Diferencie fatos confirmados, planos, inferências e informações não verificadas. Quando houver dados externos, registre a origem, data e identificadores de versão ou commit, se disponíveis. Informe divergências sem substituir silenciosamente o histórico.\n\nNunca inclua senhas, tokens, chaves privadas, cookies de sessão, variáveis secretas, URLs com credenciais, dados pessoais desnecessários ou conteúdo confidencial. Não copie arquivos de configuração secretos. A Central receberá credenciais separadamente.\n\nDisponibilize o JSON como arquivo baixável, não apenas texto na conversa. Se não puder criar arquivos, forneça o JSON válido em um único bloco de código, sem comentários.";
$('template').onclick=()=>run(async()=>{
 const existing=$('prompt-dialog');if(existing){existing.showModal();return}
 const dialog=el('dialog');dialog.id='prompt-dialog';dialog.className='panel narrow';
 dialog.append(el('h2','Comando universal para outros chats'),el('p','Copie o comando fixo e envie na conversa do projeto. O JSON recebido poderá ser importado na Central.','muted'));
 const area=el('textarea');area.value=TEMPLATE;area.readOnly=true;area.rows=15;area.setAttribute('aria-label','Comando universal');dialog.append(area);
 const actions=el('div',undefined,'actions');
 const status=el('p','','muted');status.setAttribute('role','status');
 const copy=el('button','Copiar comando');copy.type='button';copy.onclick=async()=>{try{await navigator.clipboard.writeText(TEMPLATE);status.textContent='Comando copiado.'}catch{area.focus();area.select();area.setSelectionRange(0,area.value.length);status.textContent='Texto selecionado. Use a opção Copiar do dispositivo.'}};
 const dl=el('button','Baixar TXT','secondary');dl.type='button';dl.onclick=()=>download(new Blob([TEMPLATE],{type:'text/plain;charset=utf-8'}),'prompt-relatorio-projeto.txt');
 const close=el('button','Fechar','secondary');close.type='button';close.onclick=()=>dialog.close();
 actions.append(copy,dl,close);dialog.append(actions,status);dialog.addEventListener('close',()=>{dialog.remove()},{once:true});document.body.append(dialog);dialog.showModal();
});
for(const e of ['pointerdown','keydown'])document.addEventListener(e,resetLock,{passive:true});
(async()=>{try{if(!crypto.subtle||!window.indexedDB)throw Error('Abra por HTTPS ou localhost em navegador compatível.');db=await dbOpen();record=await dbGet('record');folder=await dbGet('folder');authUI();if(navigator.storage?.persist)navigator.storage.persist().catch(()=>{});if('serviceWorker' in navigator&&location.protocol!=='file:'){const had=!!navigator.serviceWorker.controller;let reload=false;navigator.serviceWorker.addEventListener('controllerchange',()=>{if(had&&!reload){reload=true;alert('Nova versão disponível. Salve alterações em edição antes de atualizar. A versão será aplicada ao reabrir.')}});navigator.serviceWorker.register('./sw.js').then(r=>r.update()).catch(()=>{})}}catch(e){msg(e.message);$('auth-submit').disabled=true}})();
