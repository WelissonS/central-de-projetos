import {readFileSync,writeFileSync,mkdirSync} from 'node:fs';
import {join} from 'node:path';
import {createHash} from 'node:crypto';
const [source,dest]=process.argv.slice(2);
if(!source||!dest)throw Error('Informe shell exportado e destino novo.');
const receipt=JSON.parse(readFileSync(join(source,'shell-integridade.json'),'utf8'));
if(receipt.kind!=='central-static-shell-v1'||receipt.version!=='1.4.0'||receipt.build!=='14')throw Error('Versão do shell não aprovada para prévia');
const raw=new Map();
for(const f of receipt.files){
 const b=readFileSync(join(source,f.path));if(b.length!==f.bytes||createHash('sha256').update(b).digest('hex')!==f.sha256)throw Error('Integridade: '+f.path);
 raw.set(f.path,b);
}
function replaceOnce(s,from,to){if(s.split(from).length!==2)throw Error('Adaptação não localizada ou ambígua: '+from.slice(0,80));return s.replace(from,to)}
let h=raw.get('index.html').toString('utf8'),a=raw.get('app.js').toString('utf8'),s=raw.get('storage.js').toString('utf8');
h=replaceOnce(h,"connect-src 'self' https://central-projetos-sync.welissonsantos-wsgj.workers.dev","connect-src 'none'; frame-src 'none'; worker-src 'none'");
h=replaceOnce(h,'<link rel="manifest" href="manifest.webmanifest">','<script defer src="android-preview.js"></script>');
h=replaceOnce(h,'PROJETO MÃE · v1.4.0 · build 14','ANDROID PRÉVIA 0.1.0 · BASE 1.4.0/14');
h=replaceOnce(h,'<main>','<main><p class="muted" role="note">PRÉVIA ANDROID OFFLINE · Somente senha e projetos fictícios. Não importe dados reais. Backup ZIP manual; demais integrações desativadas.</p>');
a=replaceOnce(a,"function download(blob,name){const a=el('a');const u=URL.createObjectURL(blob);a.href=u;a.download=name;document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(u),30000)}","function download(blob,name){return nativePreview.save(blob,name)}");
a=replaceOnce(a,"function pick(mode){pendingFileMode=mode;$('file-picker').value='';$('file-picker').click()}","function pick(mode){return run(async()=>{if(mode!=='verify')throw Error('Restauração e outras importações de arquivo ainda não estão disponíveis nesta prévia.');const f=await nativePreview.read();await handleBackupFile(f,'verify')})}");
a=replaceOnce(a,"if('serviceWorker' in navigator&&location.protocol!=='file:')","if(false&&'serviceWorker' in navigator&&location.protocol!=='file:')");
a=replaceOnce(a,"$('update-check').onclick=()=>run(async()=>{if(!swRegistration)throw Error('Atualização indisponível neste navegador.');await swRegistration.update();msg(swRegistration.installing||swRegistration.waiting?'Nova compilação detectada. Reabra após a ativação.':'Verificação solicitada. Versão instalada: '+VERSION+' · build 14. Se houver nova versão, o aplicativo avisará.')});",`$('update-check').onclick=()=>run(async()=>{const d=el('dialog',undefined,'panel narrow'),close=el('button','Fechar');close.onclick=()=>{d.close();d.remove()};d.append(el('h2','Atualizações'),el('p','Versão Android de teste: 0.1.0 · base 1.4.0 build 14'),el('p','Canal oficial desativado. Download e instalação ainda não implementados.'),close);document.body.append(d);d.addEventListener('close',()=>d.remove(),{once:true});d.showModal()});`);
a=replaceOnce(a,"$('security-open').onclick=()=>run(securitySettings);","$('security-open').onclick=()=>run(()=>{throw Error('Prévia: senha obrigatória a cada abertura; confiança permanente desativada.')});");
a=replaceOnce(a,"await run(async()=>{if(await tryTrusted())await gateOrDash(true)})","await dbPut('trusted-access',null);await dbPut('folder',null);folder=null;for(const id of ['restore-start','restore-folder','sync-open','cloud-prepare','cloud-recover-files','recover-files','restore-project','preserve','export-json','export-txt','template','security-open']){const n=$(id);if(n){n.disabled=true;n.title='Indisponível na prévia offline.'}};for(const n of document.querySelectorAll('input[type=file]'))n.disabled=true;");
s=replaceOnce(s,"const available='showDirectoryPicker' in window;","const available=false;");
s=replaceOnce(s,"async function selectFolder(){","async function selectFolder(){throw Error('Prévia offline: use o ZIP manual.');");
s=replaceOnce(s,"download(blob,backupName());msg('Salve o ZIP em sua pasta principal e selecione-o em Conferir ZIP salvo. Modo manual não cria subpastas nem mantém históricos externos.');","await download(blob,backupName());msg('ZIP de teste gravado. Selecione o mesmo arquivo em Conferir ZIP salvo. Não use a pasta real da Central.');");
let u=raw.get('ui-extra.js').toString('utf8');
u=replaceOnce(u,"$('restore-folder').onclick=()=>run(async()=>{","$('restore-folder').onclick=()=>run(async()=>{throw Error('Restauração de pasta desativada na prévia.');");
mkdirSync(dest,{recursive:false});
for(const [name,b] of [['index.html',h],['app.js',a],['storage.js',s],['ui-extra.js',u],['style.css',raw.get('style.css')],['icon-192.png',raw.get('icon-192.png')],['icon-512.png',raw.get('icon-512.png')],['android-preview.js',readFileSync(new URL('./android-preview.js',import.meta.url))]])writeFileSync(join(dest,name),b,{flag:'wx'});
console.log('Prévia offline preparada a partir de '+receipt.commit+' (base '+receipt.version+'/'+receipt.build+')');
