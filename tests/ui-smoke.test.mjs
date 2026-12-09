/* DOM simulation, no network, no real user data. Run with Node 22+. */
import {readFile} from 'node:fs/promises';
const [app,html,storage,extra]=await Promise.all(['app.js','index.html','storage.js','ui-extra.js'].map(p=>readFile(new URL('../'+p,import.meta.url),'utf8')));
const nodes=new Map();
class N{
 constructor(tag='div'){this.tagName=tag.toUpperCase();this.children=[];this.style={};this.dataset={};this.value='';this.hidden=false;this._text='';this.listeners={};this.attributes={}}
 set id(x){this._id=x;nodes.set(x,this)}get id(){return this._id}
 set textContent(x){this._text=String(x);this.children=[]}get textContent(){return this._text+this.children.map(c=>c.textContent).join('')}
 append(...xs){this.children.push(...xs.map(x=>typeof x==='string'?Object.assign(new N(),{textContent:x}):x))}
 prepend(...xs){this.children.unshift(...xs)}replaceChildren(...xs){this.children=[];this._text='';this.append(...xs)}
 addEventListener(k,f){this.listeners[k]=f}setAttribute(k,v){this.attributes[k]=v}
 querySelectorAll(){return []}querySelector(){return new N()}insertAdjacentElement(_p,x){this.append(x)}
 remove(){if(this._id)nodes.delete(this._id)}checkValidity(){return true}reportValidity(){return true}
}
for(const m of html.matchAll(/<([a-z][\w-]*)\b[^>]*\bid="([^"]+)"[^>]*>/gi)){if(nodes.has(m[2]))throw Error('Duplicate DOM ID');const n=new N(m[1]);n.id=m[2]}
const document={getElementById:id=>nodes.get(id)||null,createElement:t=>new N(t),addEventListener(){},body:new N('body')};
const window={addEventListener(){},scrollTo(){}},history={state:null,pushState(s){this.state=s}};
const mockCrypto={randomUUID:()=> '12345678-1234-1234-1234-123456789012'};
const boot=app.lastIndexOf('(async()=>{try{\n if(!crypto.subtle');if(boot<0)throw Error('Boot anchor missing');
const noBoot=app.slice(0,boot);
const factory=new Function('document','window','history','TextEncoder','TextDecoder','crypto','setInterval','setTimeout','clearTimeout','confirm',storage+'\n'+noBoot+'\n'+extra+'\n'+ 
"return async()=>{let n=0;const check=(x,m)=>{if(!x)throw Error(m);n++};\n"+
"const p=newProject(1);Object.assign(p,{name:'Example',repo:'https://github.com/example/one',custom:[{name:'Worker',value:'sample-worker'},{name:'Link — Site',value:'https://example.invalid/'}]});\n"+
"state=normalizeState(initial());state.projects.push(p);state.nextId=2;record={confirmed:state.revision,confirmedAt:now(),mode:'manual'};key={};folder=null;syncConfig={vaultId:state.vaultId,cursor:0,automatic:true,checks:{}};\n"+
"render();show('dashboard');check(!$('dashboard').hidden&&$('projects').children.length===2,'dashboard');check($('stats').children.length===3,'stats');\n"+
"for(const tab of VIEW_TABS){openProject(1,tab);check(!$('project-view').hidden&&$('view-body').textContent.length>0,'tab '+tab)}\n"+
"openAccounts();check(!$('accounts-panel').hidden&&$('accounts-body').textContent.includes('Identidades'),'accounts');show('dashboard');check(!$('accounts-body').textContent,'private accounts clear');\n"+
"await openQuotas();check($('quota-body').textContent.includes('Não medido'),'missing usage display');await openDiscovery();check($('discovery-body').textContent.includes('Nenhum inventário'),'empty inventory');\n"+
"state.cloudflareQuota={checkedAt:'2026-12-09T03:00:00Z',dayStart:'2026-12-09T00:00:00Z',workers:['sample-worker'],databases:[{name:'sample-db',bytes:4820992}],kvCount:0,r2Count:1,analytics:[{name:'sample-worker',requests:24,errors:0}]};\n"+
"state.githubDiscovery={checkedAt:'2026-12-09T03:00:00Z',repositories:[{fullName:'example/one',visibility:'private',branch:'main',archived:false},{fullName:'example/two',visibility:'private',branch:'main',archived:false}]};\n"+
"await openQuotas();check($('quota-body').textContent.includes('4,82 MB')&&$('quota-body').textContent.includes('5 GB'),'quota distinction');await openDiscovery();check($('discovery-body').textContent.includes('1 candidato(s)')&&$('discovery-body').textContent.includes('sample-worker'),'candidate and resource');\n"+
"show('dashboard');check(!$('quota-body').textContent&&!$('discovery-body').textContent,'private screens cleared');reviewDiscoveryCandidate(state.githubDiscovery.repositories[1]);check($('f-repo').value==='https://github.com/example/two'&&$('f-status').value==='Planejado','candidate prefill');check(state.projects.length===2,'candidate not saved');return n}");
console.log(await factory(document,window,history,TextEncoder,TextDecoder,mockCrypto,()=>0,()=>0,()=>{},()=>true)()+' simulated UI checks passed');
