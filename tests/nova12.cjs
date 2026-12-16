// Run from the repository root with Playwright and Chrome installed: node tests/nova12.cjs
const {chromium}=require('playwright'),{pathToFileURL}=require('url'),path=require('path');
(async()=>{const b=await chromium.launch(process.env.CHROME?{executablePath:process.env.CHROME}:{channel:'chrome'});try{
const p=await b.newPage({viewport:{width:393,height:852},isMobile:true,hasTouch:true,reducedMotion:'reduce'});p.setDefaultTimeout(2500);p.on('pageerror',e=>{throw e});await p.route('https://**',r=>r.abort());await p.addInitScript(()=>{window.Native=new Proxy({edition:()=>'B',perfState:(s)=>window.m=s?JSON.parse(s):null,initialNetwork:()=>true,play:()=>{},officialVideo:(t,a,s,id)=>window.videoToken=id,readLocalState:()=>'{}'}, {get:(o,k)=>o[k]||(()=>undefined)});localStorage.setItem('hb-profile',JSON.stringify('Kibi'));if(!localStorage.getItem('hb-comic'))localStorage.setItem('hb-comic',JSON.stringify({deck:true}));localStorage.setItem('history',JSON.stringify([{url:'https://youtu.be/12345678901',title:'Luces de medianoche',artist:'Orbital Demo',image:'mix1.png',duration:203}]))});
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
}finally{await b.close()}})().catch(e=>{console.error(e);process.exitCode=1})
