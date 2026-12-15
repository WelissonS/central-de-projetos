// Experimental pure policy; no network, credentials, storage or real scheduler.
const MIN=60000;
const kinds=['observe','backup','apk'];
const integer=(x)=>Number.isSafeInteger(x)&&x>=0;
const stamp=(x)=>x===null||integer(x);
const sha=x=>typeof x==='string'&&/^[a-f0-9]{64}$/.test(x);
const alias=x=>typeof x==='string'&&/^[A-Za-z0-9_-]{1,96}$/.test(x);
function require(ok){if(!ok)throw Error('Sync: entrada inválida')}
export function planSync(input,now){
 const {kind,online,authorized,unlocked,budgetAllowed,running,foreground,manual,pending,lastAttempt,retryAt}=input;
 require(integer(now)&&kinds.includes(kind)&&[online,authorized,unlocked,budgetAllowed,running,foreground,manual,pending].every(x=>typeof x==='boolean')&&stamp(lastAttempt)&&stamp(retryAt)&&(lastAttempt===null||lastAttempt<=now));
 const no=reason=>({run:false,reason});
 if(!authorized)return no('authorization');
 if(!unlocked)return no('locked');
 if(!online)return no('offline');
 if(!budgetAllowed)return no('budget');
 if(running)return no('running');
 if(retryAt!==null&&retryAt>now)return no('backoff');
 if(kind==='backup'&&!pending)return no('unchanged');
 const interval=kind==='apk'?360*MIN:kind==='observe'?(foreground?5:30)*MIN:0;
 if(!manual&&lastAttempt!==null&&now-lastAttempt<interval)return no('interval');
 return {run:true,reason:'due'};
}
export function nextRetry(now,failures,retryAfterMs=0){
 require(integer(now)&&integer(failures)&&failures>=1&&integer(retryAfterMs));
 const delay=Math.max(Math.min(60*MIN,MIN*2**Math.min(10,failures-1)),retryAfterMs);
 require(integer(now+delay));return now+delay;
}
export function cacheStatus({observedAt,checkedAt,failed,online,staleAfterMs},now){
 require(integer(now)&&stamp(observedAt)&&stamp(checkedAt)&&typeof failed==='boolean'&&typeof online==='boolean'&&integer(staleAfterMs)&&staleAfterMs>0&&(observedAt===null||observedAt<=now)&&(checkedAt===null||checkedAt<=now));
 return {hasData:observedAt!==null,observedAt,checkedAt,offline:!online,failed,stale:observedAt===null||now-observedAt>=staleAfterMs};
}
// This compares trusted transport receipts; it does not authenticate them.
export function backupStatus(local,receipt){
 const valid=x=>x&&alias(x.account)&&alias(x.vault)&&alias(x.device)&&alias(x.operation)&&integer(x.revision)&&x.revision>0&&sha(x.digest);
 require(valid(local));
 if(receipt===null)return 'pending';
 require(valid(receipt)&&typeof receipt.verified==='boolean');
 if(!receipt.verified)return 'pending';
 if(['account','vault','device'].some(k=>local[k]!==receipt[k]))return 'foreign';
 if(local.revision===receipt.revision&&local.digest!==receipt.digest)return 'conflict';
 if(['operation','revision','digest'].every(k=>local[k]===receipt[k]))return 'confirmed';
 return 'pending';
}
