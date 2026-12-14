// Run from the repository root with Playwright and Chrome installed: node tests/deck79.cjs
const {chromium}=require('playwright'),{pathToFileURL}=require('url'),path=require('path');
(async()=>{const b=await chromium.launch({channel:'chrome'});try{
const p=await b.newPage({viewport:{width:393,height:852},isMobile:true,hasTouch:true,reducedMotion:'reduce'});p.setDefaultTimeout(2500);p.on('pageerror',e=>{throw e});await p.route('https://**',r=>r.abort());await p.addInitScript(()=>{window.Native=new Proxy({initialNetwork:()=>true,play:()=>{},officialVideo:(t,a,s,id)=>window.videoToken=id,readLocalState:()=>'{}'}, {get:(o,k)=>o[k]||(()=>undefined)});localStorage.setItem('hb-profile',JSON.stringify('Kibi'));if(!localStorage.getItem('hb-comic'))localStorage.setItem('hb-comic',JSON.stringify({deck:true}));localStorage.setItem('history',JSON.stringify([{url:'https://youtu.be/12345678901',title:'Luces de medianoche',artist:'Orbital Demo',image:'mix1.png',duration:203}]))});
await p.goto(pathToFileURL(path.resolve('app/src/main/assets/index.html')).href);await p.waitForTimeout(650);
await p.evaluate(()=>networkState(true));const assert=require('assert');const click=async s=>{await p.locator(s).first().click();await p.waitForTimeout(270)};
await click('nav [data-view=settings]');await click('#hbInterfaceSetting');
for(const [i,c] of [[0,''],[1,'cx'],[2,'deck79']]){
 await click('#hbInterfacePanel .cxPal:first-child button:nth-child('+(i+1)+')');
 console.log('choice',await p.evaluate(()=>[document.documentElement.className,$('hbInterfaceName').textContent]));
 assert(await p.evaluate(c=>c?document.documentElement.classList.contains(c):!document.documentElement.matches('.cx,.deck79'),c))
}
await click('#hbInterfacePanel .cxPal:last-child button:nth-child(3)')
await p.reload();await p.waitForTimeout(500);
assert.equal(await p.evaluate(()=>get('hb-comic',{}).tint),2);
await p.evaluate(()=>{queue=history;index=0;start(history[0]);$('now').hidden=false;$('cover').src='mix2.png';put('hb-word-lrc:'+current.url,'[00:01.00]Uno\n[00:45.00]Dos\n[00:51.00]Tres');receive('ready',203000);receive('started',200);receive('playing',true);receive('progress',{position:47000,duration:203000,playing:true})})
const action=i=>'#hbPlayerTools79 button:nth-child('+i+')'
for(const [i,id,close] of [[3,'queuePanel','#queueClose'],[4,'sleepPanel','#sleepClose'],[5,'hbLab38','.labClose'],[1,'lyricsPanel','#lyricsClose'],[2,'immersive','#immersiveClose']]){
 await click(action(i));assert(await p.locator('#'+id).isVisible(),id);console.log('ok',id)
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
await p.setViewportSize({width:360,height:640});await p.waitForTimeout(200);assert(await p.evaluate(()=>Math.abs($('cover').clientWidth-$('cover').clientHeight)<=1));;
}finally{await b.close()}})()