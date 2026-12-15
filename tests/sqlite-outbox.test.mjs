import assert from 'node:assert/strict';
import {mkdtempSync,rmSync,readFileSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {randomBytes,createCipheriv,createHash} from 'node:crypto';
import {DatabaseSync} from 'node:sqlite';
import {openOutbox} from '../sync/sqlite-outbox.mjs';
const dir=mkdtempSync(join(tmpdir(),'central-outbox-test-')),file=join(dir,'synthetic.sqlite');
const scope={account:'account-test',vault:'vault-test',device:'device-test'};
const key=randomBytes(32);
const hash=b=>createHash('sha256').update(b).digest('hex');
const marker='SYNTHETIC-PRIVATE-TEXT-NEVER-STORE-PLAINTEXT';
function entry(revision,operation,parent){
 const iv=randomBytes(12),cipher=createCipheriv('aes-256-gcm',key,iv);
 cipher.setAAD(Buffer.from(JSON.stringify({...scope,revision,operation,parent})));
 const ciphertext=Buffer.concat([iv,cipher.update(marker+revision),cipher.final(),cipher.getAuthTag()]);
 return {revision,operation,parent,digest:hash(ciphertext),ciphertext};
}
function receipt(e,extra={}){return {...scope,operation:e.operation,revision:e.revision,digest:e.digest,verified:true,...extra}}
let db,second,external,n=0;
const test=(name,fn)=>{fn();n++;console.log('OK '+name)};
try{
 db=openOutbox(file,scope);const first=entry(1,'op1',null),two=entry(2,'op2','op1');
 test('empty storage',()=>assert.equal(db.head(),null));
 test('first local commit creates pending entry',()=>{assert.equal(db.save(first).status,'saved-local');assert.equal(db.pending().length,1);assert.equal(db.head().operation,'op1')});
 test('reopen retains local revision and pending queue',()=>{db.close();db=openOutbox(file,scope);assert.equal(db.head().operation,'op1');assert.equal(db.pending().length,1);assert.deepEqual(Buffer.from(db.read('op1').ciphertext),first.ciphertext)});
 test('idempotent operation',()=>{assert.equal(db.save(first).status,'duplicate');assert.equal(db.pending().length,1)});
 test('operation with altered content refused',()=>assert.throws(()=>db.save(entry(1,'op1',null)),/conflitante/));
 test('hash mismatch refused',()=>assert.throws(()=>db.save({...two,digest:'a'.repeat(64)}),/integridade/));
 test('unknown fields refused',()=>assert.throws(()=>db.save({...two,token:'fake'}),/inválido/));
 test('wrong predecessor refused',()=>assert.throws(()=>db.save({...two,parent:null}),/predecessor/));
 test('revision gap refused',()=>assert.throws(()=>db.save(entry(3,'skip','op1')),/predecessor/));
 test('second connection commits from same head',()=>{second=openOutbox(file,scope);assert.equal(second.save(two).status,'saved-local');assert.equal(db.head().revision,2)});
 test('stale writer cannot overwrite newer revision',()=>assert.throws(()=>db.save(entry(2,'conflict','op1')),/concorrente/));
 test('scope mismatch refuses reopening',()=>assert.throws(()=>openOutbox(file,{...scope,account:'other'}),/identidade divergente/));
 test('unverified receipt does not confirm',()=>{assert.equal(db.confirm(receipt(first,{verified:false})),'pending');assert.equal(db.pending().length,2)});
 test('foreign receipt refused',()=>assert.equal(db.confirm(receipt(first,{device:'other'})),'foreign'));
 test('wrong digest reports conflict',()=>assert.equal(db.confirm(receipt(first,{digest:'b'.repeat(64)})),'conflict'));
 test('wrong operation cannot confirm',()=>assert.equal(db.confirm(receipt(first,{operation:'other'})),'pending'));
 test('old valid receipt does not confirm newer revision',()=>{assert.equal(db.confirm(receipt(first)),'confirmed');assert.equal(db.pending()[0].operation,'op2');assert.equal(db.head().confirmed,false)});
 test('matching receipt confirms exact revision',()=>{assert.equal(db.confirm(receipt(two)),'confirmed');assert.equal(db.pending().length,0);assert.equal(db.head().confirmed,true)});
 test('duplicate receipt harmless',()=>assert.equal(db.confirm(receipt(two)),'confirmed'));
 const third=entry(3,'op3','op2');
 external=new DatabaseSync(file);
 test('fault rolls back inserted revision and head together',()=>{external.exec("CREATE TRIGGER fault BEFORE UPDATE ON head BEGIN SELECT RAISE(ABORT,'synthetic failure'); END;");assert.throws(()=>db.save(third),/synthetic failure/);assert.equal(db.head().revision,2);assert.equal(db.read('op3'),null);assert.equal(db.pending().length,0);external.exec('DROP TRIGGER fault')});
 test('retry after rolled back failure',()=>{assert.equal(db.save(third).status,'saved-local');assert.equal(db.pending().length,1)});
 test('corruption detected on read and confirmation',()=>{external.prepare('UPDATE revisions SET ciphertext=? WHERE operation=?').run(Buffer.alloc(30),'op3');assert.throws(()=>db.read('op3'),/integridade/);assert.throws(()=>db.confirm(receipt(third)),/integridade/);assert.equal(db.pending().length,1)});
 test('repair test data and reopen',()=>{external.prepare('UPDATE revisions SET ciphertext=? WHERE operation=?').run(third.ciphertext,'op3');db.close();db=openOutbox(file,scope);assert.equal(db.pending()[0].operation,'op3')});
 test('plaintext marker absent from SQLite file',()=>assert.equal(readFileSync(file).includes(Buffer.from(marker)),false));
 test('closed handle refuses operations',()=>{second.close();assert.throws(()=>second.pending(),/fechado/)});
 console.log(n+' SQLite outbox checks passed');
}finally{db?.close();second?.close();external?.close();rmSync(dir,{recursive:true,force:true})}
