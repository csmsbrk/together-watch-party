const {spawn}=require('node:child_process');
const assert=require('node:assert/strict');
const {test}=require('node:test');
const path=require('node:path');
const open=url=>new Promise((resolve,reject)=>{const s=new WebSocket(url);s.addEventListener('open',()=>resolve(s),{once:true});s.addEventListener('error',reject,{once:true});});
test('relay preserves playback envelopes and does not echo to sender', {timeout:8000},async()=>{
 const relay=spawn(process.execPath,[path.join(__dirname,'../server.js'),'18765']);
 let host,guest;
 try{
  await new Promise((resolve,reject)=>{relay.stdout.once('data',resolve);relay.once('error',reject);relay.once('exit',code=>reject(new Error('Relay exited '+code)));});
  host=await open('ws://127.0.0.1:18765/party');guest=await open('ws://127.0.0.1:18765/party');
  let echoes=0;host.addEventListener('message',()=>echoes++);
  for(const [sequenceNumber,state] of [[1,'PLAYING'],[2,'PAUSED']]){
   const packet=JSON.stringify({partyId:'local-party-v0.1',participantId:'laptop-host',sequenceNumber,type:'PLAYBACK_STATE',payload:{state,positionMs:12000,durationMs:100000,playbackSpeed:1,capturedAt:Date.now()}});
   const received=new Promise(resolve=>guest.addEventListener('message',e=>resolve(e.data),{once:true}));host.send(packet);assert.equal(await received,packet);
  }
  assert.equal(echoes,0);
 }finally{host?.close();guest?.close();relay.kill();}
});
