// Exporta somente o shell estático de um commit Git. Não lê o cofre, backups ou ambiente.
import { execFileSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, realpathSync, writeFileSync, rmSync } from 'node:fs';
import { resolve, dirname, relative, isAbsolute } from 'node:path';
import { fileURLToPath } from 'node:url';
const root = realpathSync(fileURLToPath(new URL('../', import.meta.url)));
const [destArg, ref='HEAD'] = process.argv.slice(2);
if (!destArg || process.argv.length > 4 || !/^(HEAD|[a-f0-9]{40})$/.test(ref)) throw Error('Uso: node scripts/exportar-shell.mjs /pasta/externa-nova [SHA completo ou HEAD]');
const requested=resolve(destArg);
const dest=resolve(realpathSync(dirname(requested)),requested.split(/[\\/]/).pop());
const rel=relative(root,dest);
if (!rel || (!rel.startsWith('..'+(process.platform==='win32'?'\\':'/')) && rel!=='..' && !isAbsolute(rel))) throw Error('Destino precisa ficar fora do repositório');
if (existsSync(dest)) throw Error('Destino já existe; não sobrescrever');
const git=(...args)=>execFileSync('git',args,{cwd:root,maxBuffer:10*1024*1024});
const commit=git('rev-parse','--verify',ref+'^{commit}').toString().trim();
if(!/^[a-f0-9]{40}$/.test(commit))throw Error('Commit inválido');
const files=['index.html','style.css','app.js','storage.js','ui-extra.js','sw.js','manifest.webmanifest','icon-192.png','icon-512.png'];
const blobs=new Map(files.map(path=>[path,git('show',commit+':'+path)]));
const html=blobs.get('index.html').toString('utf8'),sw=blobs.get('sw.js').toString('utf8'),manifest=JSON.parse(blobs.get('manifest.webmanifest').toString('utf8'));
const expected=html.match(/v(\d+\.\d+\.\d+) · build (\d+)/);
if(!expected||!sw.includes('central-'+expected[1]+'-build'+expected[2]))throw Error('Marcadores de versão incompatíveis');
const build=expected[1].replaceAll('.','')+expected[2];
for(const path of ['style.css','app.js','storage.js','ui-extra.js']){
  if(!html.includes(path+'?build='+build)||!sw.includes('./'+path+'?build='+build))throw Error('Referência incompatível: '+path);
}
if(manifest.start_url!=='./'||manifest.scope!=='./'||!Array.isArray(manifest.icons)||manifest.icons.length!==2||!manifest.icons.every(x=>['icon-192.png','icon-512.png'].includes(x.src)))throw Error('Manifesto incompatível');
for(const path of ['icon-192.png','icon-512.png'])if(blobs.get(path).subarray(0,8).toString('hex')!=='89504e470d0a1a0a')throw Error('PNG inválido');
const receipt={kind:'central-static-shell-v1',commit,version:expected[1],build:expected[2],files:files.map(path=>({path,bytes:blobs.get(path).length,sha256:createHash('sha256').update(blobs.get(path)).digest('hex')}))};
mkdirSync(dest,{mode:0o700});
try{
  for(const [path,bytes] of blobs)writeFileSync(resolve(dest,path),bytes,{flag:'wx'});
  writeFileSync(resolve(dest,'shell-integridade.json'),JSON.stringify(receipt,null,2)+'\n',{flag:'wx'});
}catch(error){ // diretório recém-criado para esta operação, sem dados de usuário
  for(const path of [...files,'shell-integridade.json'])rmSync(resolve(dest,path),{force:true});
  throw error;
}
console.log('Shell exportado: '+receipt.version+' build '+receipt.build+' / '+receipt.files.length+' arquivos / '+commit);
