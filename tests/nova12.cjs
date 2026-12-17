// Run from the repository root with Playwright and Chrome installed: node tests/nova12.cjs
const {chromium}=require('playwright'),{pathToFileURL}=require('url'),path=require('path');
(async()=>{const b=await chromium.launch(process.env.CHROME?{executablePath:process.env.CHROME}:{channel:'chrome'});try{
const p=await b.newPage({viewport:{width:393,height:852},isMobile:true,hasTouch:true,reducedMotion:'reduce'});p.setDefaultTimeout(2500);p.on('pageerror',e=>{throw e});await p.route('https://**',r=>r.abort());await p.addInitScript(()=>{window.Native=new Proxy({catalog12:(n,i)=>window.catalogToken12=i,edition:()=>'B',perfState:(s)=>window.m=s?JSON.parse(s):null,initialNetwork:()=>true,play:()=>{},officialVideo:(t,a,s,id)=>window.videoToken=id,readLocalState:()=>window.restorePrefs||'{}',writeLocalState:(k,v)=>{if(k==='nova-ui')window.nativePrefs=v}}, {get:(o,k)=>o[k]||(()=>undefined)});localStorage.setItem('hb-profile',JSON.stringify('Kibi'));if(!localStorage.getItem('hb-comic'))localStorage.setItem('hb-comic',JSON.stringify({deck:true}));localStorage.setItem('history',JSON.stringify([{url:'https://youtu.be/12345678901',title:'Luces de medianoche',artist:'Orbital Demo',image:'mix1.png',duration:203}]))});
await p.goto(pathToFileURL(path.resolve('app/src/main/assets/index.html')).href);await p.waitForTimeout(650);
await p.evaluate(()=>networkState(true));const assert=require('assert');const click=async s=>{await p.locator(s).first().click();await p.waitForTimeout(270)};
assert.equal(await p.evaluate(()=>window.m.style),'nova12');
assert.equal(await p.locator('#hbInterfaceSetting,.deckReels,#hbInterfacePanel').count(),0);
for(const [width,height] of [[320,640],[393,852],[800,390],[820,960]]){
 await p.setViewportSize({width,height});
 for(const [cmd,value,selector] of [
  ['account','','#profilePanel'],['bell','','#noticePanel'],['artistName','HiKibi','#artistView'],
  ['playlist','fav','#playlistView'],['playlistImport','','#hbImportUrl'],
  ['settingsItem','Calidad de audio','#dialogBody'],['settingsItem','Almacenamiento','#dialogBody']
 ]){
   await p.evaluate(([cmd,val])=>hbp(cmd,val,'Biblioteca'),[cmd,value]);
   await p.locator(selector).waitFor({state:'visible'});
   assert(await p.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1),cmd+' overflows at '+width);
   await p.evaluate(()=>hbBack());
   await p.waitForFunction(()=>window.m?.route==='Biblioteca');
 }
}
await p.setViewportSize({width:393,height:852});
await p.evaluate(()=>{queue=history;index=0;start(history[0]);put('hb-word-lrc:'+current.url,'[00:01.00]Uno\n[00:45.00]Dos\n[00:51.00]Tres');receive('ready',203000);receive('started',200);receive('playing',true);receive('progress',{position:47000,duration:203000,playing:true})})
for(const [i,id,close] of [[1,'lyricsPanel','#lyricsClose'],[2,'immersive','#immersiveClose']]){
 await p.evaluate(i=>hbp(i===1?'lyricsHint':'fullAction','','Reproductor'),i);
 await p.waitForTimeout(310);
 assert(await p.locator('#'+id).isVisible(),id);console.log('ok',id)
 if(i<=2){for(const pos of [47000,52000,2000]){
 await p.evaluate(pos=>receive('progress',{position:pos,duration:203000,playing:true}),pos);await p.waitForTimeout(110);
 const line=await p.evaluate(i=>i===1?$('lyrics').children[activeLine]?.textContent:document.querySelector('.hbVideoNow').textContent,i);console.log(pos,line);assert.equal(line,pos===47000?'Dos':pos===52000?'Tres':'Uno')}}
 if(i===2){
 await p.evaluate(async()=>{
 const canvas=document.createElement('canvas');canvas.width=160;canvas.height=90;
 const ctx=canvas.getContext('2d'),stream=canvas.captureStream(20),m=new MediaRecorder(stream,{mimeType:'video/webm;codecs=vp8'});
 const blob=new Promise(r=>m.ondataavailable=e=>r(e.data));m.start();
 for(let i=0;i<34;i++){ctx.fillStyle='rgb('+i*6+',25,100)';ctx.fillRect(0,0,160,90);await new Promise(r=>setTimeout(r,50))}
 m.stop();stream.getTracks().forEach(t=>t.stop());
 const bytes=new Uint8Array(await (await blob).arrayBuffer());
 const url=URL.createObjectURL(new Blob([bytes],{type:'video/webm'}));
 receive('progress',{position:300,duration:203000,playing:false});receive('officialVideo:'+window.videoToken,url)
 });
 await p.waitForTimeout(450);console.log('video',await p.evaluate(()=>[$('hbOfficialVideo').error?.message,$('hbOfficialVideo').duration,$('hbOfficialVideo').currentTime,$('hbOfficialVideo').style.display]));
 for(const pos of [720,320,1280]){await p.evaluate(pos=>receive('progress',{position:pos,duration:203000,playing:false}),pos);await p.waitForTimeout(240);
 const actual=await p.evaluate(()=>$('hbOfficialVideo').currentTime);console.log('paused seek',pos,actual);assert(Math.abs(pos/1000-actual)<.12)}
 }
 await click(close)
}
console.log("Nova 12 · panel navigation, lyrics and video OK");
const prefs = await p.evaluate(()=>{
   const initial=window.m.nova.quality;
   window.hbp('nova',JSON.stringify(['showMini12',false]));
   window.hbp('studio12',JSON.stringify({style12:1,accent12:'Sakura',dynamic:false,face12:2,weight12:3,italic12:true,speed12:2,transition12:3,rail1x12:false,quality:360,depth12:77,inline6:'wrong'}));
   return {view:window.m.nova,native:window.nativePrefs,store:JSON.parse(localStorage.getItem('nova-ui')),initial};
});
assert.equal(prefs.view.quality,prefs.initial);
assert.equal(prefs.view.inline6,true);
assert.equal(prefs.view.showMini12,false);
assert(await p.evaluate(()=>document.documentElement.classList.contains('hideMini12')));
assert.equal(prefs.store.face12,2);assert.equal(prefs.store.rail1x12,false);assert.equal(prefs.store.accent12,'Sakura');
assert.deepEqual(prefs.store,prefs.view);
// Restore through the Android preferences bridge, which takes precedence over file URL storage.
assert.deepEqual(JSON.parse(prefs.native),prefs.store);
await p.addInitScript(raw=>{window.restorePrefs=JSON.stringify({'nova-ui':raw})},prefs.native);
await p.goto(pathToFileURL(path.resolve('app/src/main/assets/index.html')).href);
await p.waitForFunction(()=>!!window.m?.nova,null,{polling:100,timeout:10000});
assert.equal(await p.evaluate(()=>window.m.nova.style12),1);
assert.equal(await p.evaluate(()=>window.m.nova.transition12),3);
assert.equal(await p.evaluate(()=>window.m.nova.showMini12),false);
const catalog=await p.evaluate(()=>{
   window.hbp('nova',JSON.stringify(['showMini12',true]));
   const a={url:'local:a',title:'Alba',artist:'HiKibi'},b={url:'local:b',title:'Brisa',artist:'HiKibi'};
   favorites=[b,a];local=[a];
   const currentId=current?.url;
   window.hbp('route','Coleccion:all12');
   window.hbp('hideTrack12',JSON.stringify([a.url,true]));
   const hidden=window.m.all12.filter(t=>t.hidden12).map(t=>t.title);
   window.hbp('hideTrack12',JSON.stringify([a.url,false]));
   return [hidden,window.m.all12.filter(t=>!t.hidden12).map(t=>t.title),local.length,favorites.length,currentId===current?.url,window.m.nova.showMini12];
});
assert.deepEqual(catalog,[['Alba'],['Alba','Brisa'],1,2,true,true]);
const changes=await p.evaluate(()=>{
  const names=hbCredits122({artist:'A & B feat. C x D - Topic'});
  const band=hbCredits122({artist:'A & B',artists:['A & B']});
  current={title:'Current',artist:'Singer',url:'local:now'};queue=[current];index=0;position=19999;
  const p=newList('Test');p.id='pin-122';p.tracks=[local[0]];
  hbp('route','Biblioteca');
  const pinned=()=>window.m.lists.find(x=>x.id===p.id).pinned;
  const was=pinned();hbp('pin122',p.id);const toggled=was!==pinned();
  hbp('enqueue122',JSON.stringify(['local','local:a']));
  hbp('enqueue122',JSON.stringify(['local','local:a']));
  return [names,band,toggled,current.url,position,queue.map(x=>x.url)];
});
assert.deepEqual(changes,[['A','B','C','D'],['A & B'],true,'local:now',19999,['local:now','local:a']]);
const queued=await p.evaluate(()=>{
  const make=n=>({url:'local:'+n,title:'Demo '+n,artist:'HiKibi',duration:160});
  queue=[make(0),make(1),make(2),make(3),make(4)];
  shuffle=false;current=queue[1];index=1;position=35840;plannedNext=2;
  const move=(id,src,dest,track,target)=>window.hbp('queueMove12',JSON.stringify([id,src,dest,track,target]));
  move('local:1',0,2,'local:2','local:4');
  const session=JSON.parse(localStorage.getItem('hb-session'));
  const one=window.m.upNext.map(t=>t.id);
  move('local:0',1,0,'local:4','local:3');
  move('local:1',0,2,'local:2','local:4');
  move('local:1',-1,0,'local:1','local:3');
  move('local:1',1,77,'local:4','local:3');
  const two=queue.slice(index+1).map(t=>t.url);
  move('local:1',2,0,'local:2','local:3');
  return {one,two,three:queue.map(t=>t.url),id:current.url,position,index,plannedNext,session};
});
assert.deepEqual(queued.one,['local:3','local:4','local:2']);
assert.deepEqual(queued.one,queued.two);assert.deepEqual(queued.session.queue.slice(2).map(t=>t.url),queued.one);
assert.deepEqual(queued.three,['local:0','local:1','local:2','local:3','local:4']);
assert.equal(queued.index,1);assert.equal(queued.id,'local:1');assert.equal(queued.position,35840);assert.equal(queued.plannedNext,-1);
console.log('Nova 12.2 · editor persistence and queue guard OK');
const gesture=await p.evaluate(()=>{
  hbp('studio12',JSON.stringify({style12:8,orbitMode12:2}));
  const mode=[window.m.nova.style12,window.m.nova.orbitMode12];
  const pl=collections.find(v=>v.id==='pin-122');
  pl.tracks=[{url:'https://youtu.be/01234567890',artist:'Solo',title:'Lluvia'}];
  hbp('playlist',pl.id,'Biblioteca');
  const row=document.querySelector('#playlistTracks .track');
  const reveal=row.querySelector('.reveal122');
  function touch(type,x){
   const ev=new Event(type,{bubbles:true,cancelable:true});
   Object.defineProperty(ev,'touches',{value:type==='touchend'?[]:[{clientX:x,clientY:84}]});
   row.dispatchEvent(ev);
  }
  touch('touchstart',200);touch('touchmove',70);touch('touchend',70);
  const download=[reveal.hidden,reveal.textContent];
  touch('touchstart',60);touch('touchmove',315);touch('touchend',315);
  const enqueue=[reveal.hidden,reveal.textContent];
  const before=current.url;
  reveal.click();
  const ok=current.url===before&&queue.at(-1).url===pl.tracks[0].url;
  hbBack();
  return [mode,download,enqueue,ok];
});
assert.deepEqual(gesture,[[8,2],[false,'Descargar'],[false,'A la cola'],true]);
console.log('Nova 12.2 · Obsidiana, Órbita and playlist swipe controls OK');
await p.evaluate(()=>{
  window.hbp('artistName','HiKibi','Biblioteca');
  receive('recommend',{key:artistKey,tracks:[
    {url:'local:demo',title:'Estrella',artist:'Luna feat. HiKibi'},
    {url:'local:other',title:'HiKibi',artist:'Otra banda'}
  ]});
  $('artistLoad12').click();
  receive('catalog12:'+(window.catalogToken12-1),{releases:[{title:'Anterior'}]});
});
assert.equal(await p.locator('.artistLead12 button').count(),0);
assert(await p.locator('#artistPlay12').isEnabled());
const visibleTracks=await p.locator('#artistTracks .track .info b').allTextContents();
assert(visibleTracks.includes('Estrella')&&!visibleTracks.includes('HiKibi'),JSON.stringify(visibleTracks));
await p.evaluate(()=>receive('catalog12:'+window.catalogToken12,{
  releases:[{title:'Primavera',date:'2021-11-03',kind:'album'},{title:'Luces',date:'2026-05-04',kind:'single'}],
  related:[{title:'Indigo'}]
}));
assert.equal(await p.locator('.artistLead12 b').innerText(),'Luces');
assert.equal(await p.locator('.artistRail12').count(),3);
await p.locator('.artistLead12 button').click();
await p.waitForFunction(()=>window.m?.route==='Buscar');
assert.equal(await p.evaluate(()=>window.m.searchText12),'HiKibi Luces');
console.log('Nova 12.1 · artist cards, stale requests and album search OK');
}finally{await b.close()}})().catch(e=>{console.error(e);process.exitCode=1})
