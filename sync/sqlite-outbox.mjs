// Laboratory only: durable outbox in a local Node SQLite database.
// No network, Google authorization, Android integration or key management.
import {DatabaseSync} from 'node:sqlite';
import {createHash} from 'node:crypto';
import {backupStatus} from './sync-policy.mjs';

const MAX_PAYLOAD=2*1024*1024, MAX_TOTAL=16*1024*1024, MAX_REVISIONS=100;
const alias=x=>typeof x==='string'&&/^[A-Za-z0-9_-]{1,96}$/.test(x);
const sha=x=>typeof x==='string'&&/^[a-f0-9]{64}$/.test(x);
const positive=x=>Number.isSafeInteger(x)&&x>0;
const digest=b=>createHash('sha256').update(b).digest('hex');
const exact=(o,keys)=>o&&Object.getPrototypeOf(o)===Object.prototype&&Object.keys(o).length===keys.length&&keys.every(k=>Object.hasOwn(o,k));
function check(ok,msg){if(!ok)throw Error('Outbox: '+msg)}
const schema=`
CREATE TABLE IF NOT EXISTS identity (
 singleton INTEGER PRIMARY KEY CHECK(singleton=1), account TEXT NOT NULL,
 vault TEXT NOT NULL, device TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS revisions (
 revision INTEGER PRIMARY KEY CHECK(revision>0), operation TEXT NOT NULL UNIQUE,
 parent TEXT REFERENCES revisions(operation), digest TEXT NOT NULL,
 ciphertext BLOB NOT NULL, confirmed INTEGER NOT NULL DEFAULT 0 CHECK(confirmed IN (0,1))
);
CREATE TABLE IF NOT EXISTS head (
 singleton INTEGER PRIMARY KEY CHECK(singleton=1), operation TEXT NOT NULL REFERENCES revisions(operation)
);
`;
export function openOutbox(path,scope){
 check(typeof path==='string'&&path.length>0&&exact(scope,['account','vault','device'])&&Object.values(scope).every(alias),'identidade inválida');
 const identity=Object.freeze({...scope});
 const db=new DatabaseSync(path);
 let closed=false;
 function tx(fn){
  check(!closed,'banco fechado');
  db.exec('BEGIN IMMEDIATE');
  try{const value=fn();db.exec('COMMIT');return value}catch(e){db.exec('ROLLBACK');throw e}
 }
 function ensureOpen(){check(!closed,'banco fechado')}
 try{
  db.exec('PRAGMA foreign_keys=ON; PRAGMA busy_timeout=2000; PRAGMA synchronous=FULL');
  tx(()=>{
   const v=db.prepare('PRAGMA user_version').get().user_version;
   check(v===0||v===1,'schema desconhecido');
   db.exec(schema);
   if(v===0)db.exec('PRAGMA user_version=1');
   const owner=db.prepare('SELECT account,vault,device FROM identity WHERE singleton=1').get();
   if(owner)check(Object.keys(identity).every(k=>owner[k]===identity[k]),'identidade divergente');
   else db.prepare('INSERT INTO identity VALUES(1,?,?,?)').run(identity.account,identity.vault,identity.device);
  });
 }catch(e){db.close();throw e}
 function byOperation(id){return db.prepare('SELECT * FROM revisions WHERE operation=?').get(id)}
 function currentRow(){return db.prepare('SELECT r.* FROM head h JOIN revisions r ON h.operation=r.operation WHERE h.singleton=1').get()}
 function metadata(r){return r?{...identity,operation:r.operation,revision:r.revision,parent:r.parent,digest:r.digest,confirmed:!!r.confirmed}:null}
 function save(input){
  ensureOpen();
  check(exact(input,['operation','revision','parent','digest','ciphertext'])&&alias(input.operation)&&positive(input.revision)&&(input.parent===null||alias(input.parent))&&sha(input.digest)&&input.ciphertext instanceof Uint8Array&&input.ciphertext.length>=28&&input.ciphertext.length<=MAX_PAYLOAD,'revisão ou payload inválido');
  const bytes=Buffer.from(input.ciphertext);
  check(digest(bytes)===input.digest,'integridade divergente');
  return tx(()=>{
   const old=byOperation(input.operation);
   if(old){
    check(old.revision===input.revision&&old.parent===input.parent&&old.digest===input.digest&&Buffer.from(old.ciphertext).equals(bytes),'operação conflitante');
    return {status:'duplicate',entry:metadata(old)};
   }
   const h=currentRow();
   check(input.parent===(h?.operation??null)&&input.revision===(h?.revision??0)+1,'revisão concorrente ou predecessor incorreto');
   const usage=db.prepare('SELECT count(*) AS n,coalesce(sum(length(ciphertext)),0) AS bytes FROM revisions').get();
   check(usage.n<MAX_REVISIONS&&usage.bytes+bytes.length<=MAX_TOTAL,'limite local de laboratório');
   db.prepare('INSERT INTO revisions(revision,operation,parent,digest,ciphertext) VALUES(?,?,?,?,?)').run(input.revision,input.operation,input.parent,input.digest,bytes);
   db.prepare('INSERT INTO head(singleton,operation) VALUES(1,?) ON CONFLICT(singleton) DO UPDATE SET operation=excluded.operation').run(input.operation);
   return {status:'saved-local',entry:metadata(byOperation(input.operation))};
  });
 }
 function pending(){
  ensureOpen();
  return db.prepare('SELECT revision,operation,parent,digest,confirmed FROM revisions WHERE confirmed=0 ORDER BY revision').all().map(metadata);
 }
 function read(operation){
  ensureOpen();check(alias(operation),'operação inválida');
  const r=byOperation(operation);if(!r)return null;
  const bytes=Buffer.from(r.ciphertext);check(digest(bytes)===r.digest,'integridade divergente no armazenamento');
  return {...metadata(r),ciphertext:new Uint8Array(bytes)};
 }
 function confirm(receipt){
  ensureOpen();
  check(exact(receipt,['account','vault','device','operation','revision','digest','verified'])&&[receipt.account,receipt.vault,receipt.device,receipt.operation].every(alias)&&positive(receipt.revision)&&sha(receipt.digest)&&typeof receipt.verified==='boolean','recibo inválido');
  return tx(()=>{
   if(Object.keys(identity).some(k=>identity[k]!==receipt[k]))return 'foreign';
   const r=byOperation(receipt.operation);
   if(!r)return 'pending';
   const local={...identity,operation:r.operation,revision:r.revision,digest:r.digest};
   const status=backupStatus(local,receipt);
   if(status!=='confirmed')return status;
   check(digest(r.ciphertext)===r.digest,'integridade divergente no armazenamento');
   // Verified must come from a future authenticated transport; no actual upload here.
   db.prepare('UPDATE revisions SET confirmed=1 WHERE operation=?').run(r.operation);
   return 'confirmed';
  });
 }
 return Object.freeze({save,pending,read,confirm,head:()=>{ensureOpen();return metadata(currentRow())},close:()=>{if(!closed){db.close();closed=true}}});
}
