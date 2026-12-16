const {chromium}=require('playwright'),assert=require('node:assert/strict'),path=require('node:path');
(async()=>{
 const browser=await chromium.launch({...(process.env.CHROME?{executablePath:process.env.CHROME}:{channel:'chrome'})});
 try{
 const page=await browser.newPage({hasTouch:true,viewport:{width:390,height:844}});
 await page.setContent(`<style>#immersive{position:fixed;inset:0}#hbVideoLyrics57{position:absolute;left:20px;bottom:30px}</style>
 <section id="lyricsPanel"><div class="lyHeader">Título</div><div id="lyrics"><p>Letra</p></div><div class="lyFooter">Control</div></section>
 <div id="immersive" hidden class="hbQuiet" data-hb-timed-lyrics="1"><div id="hbVideoLyrics57">Línea de prueba</div></div>`);
 await page.evaluate(()=>{
   window.$=id=>document.getElementById(id);window.activeLine=-1;window.memory={};
   window.get=k=>memory[k];window.put=(k,v)=>memory[k]=v;window.seeks=0;
   $('lyrics').onclick=()=>seeks++;
 });
 await page.addScriptTag({path:path.resolve('app/src/main/assets/novaLyrics.js')});
 await page.waitForSelector('.lyHeader',{state:'hidden',timeout:5400});
 assert(!await page.isVisible('.lyFooter'));
 await page.click('#lyrics p');assert(await page.isVisible('.lyHeader'));
 assert.equal(await page.evaluate(()=>seeks),0);
 await page.click('#lyrics p');assert.equal(await page.evaluate(()=>seeks),1);
 await page.evaluate(()=>{$('lyricsPanel').hidden=true;$('immersive').hidden=false});
 const box=page.locator('#hbVideoLyrics57'),r=await box.boundingBox();
 await page.mouse.move(r.x+5,r.y+5);await page.mouse.down();
 await page.waitForSelector('.novaHeld',{timeout:1200});
 await page.mouse.move(180,165);await page.mouse.up();
 const saved=await box.boundingBox();
 assert(Math.abs(saved.y-160)<2&&Math.abs(saved.x-175)<2);
 await page.setViewportSize({width:844,height:390});await page.waitForTimeout(120);
 assert((await box.boundingBox()).y<390);
 await page.setViewportSize({width:390,height:844});await page.waitForTimeout(120);
 assert.equal((await box.boundingBox()).y,saved.y);
 const cdp=await page.context().newCDPSession(page);
 const touch=(type,points)=>cdp.send('Input.dispatchTouchEvent',{type,touchPoints:points.map(([x,y],id)=>({x,y,id}))});
 await touch('touchStart',[[185,166],[225,166]]);
 await touch('touchMove',[[165,166],[245,166]]);
 await page.waitForTimeout(120);
 await touch('touchEnd',[]);
 await page.waitForTimeout(150);
 assert.equal(await page.evaluate(()=>memory['nova-caption-tall-zoom']),2);
 await page.setViewportSize({width:844,height:390});await page.waitForTimeout(150);
 assert.equal(await box.evaluate(b=>b.style.getPropertyValue('--novaZoom')),'1');
 await page.setViewportSize({width:390,height:844});await page.waitForTimeout(150);
 assert.equal(await box.evaluate(b=>b.style.getPropertyValue('--novaZoom')),'2');
 const fs=require('fs'),read=file=>fs.readFileSync('app/src/main/assets/'+file,'utf8');
 const perf=read('performance.js'),repair=read('repair63.js');
 const rows=Function('unique',perf.slice(perf.indexOf('function novaDownloads'),perf.indexOf('function groups'))+';return novaDownloads')(a=>a);
 const downloaded={url:'remote',title:'A',image:'cover'};
 const legacy={url:'local:legacy',title:'A',download:true};
 assert.deepEqual(rows([{url:'local:1',download:true},legacy,{url:'local:import'}],{remote:{localUrl:'local:1',track:downloaded}}),[downloaded,legacy]);
 await page.setContent('<div id="homeView"></div><div id="now"><div id="hbPlayerTools79"><button id="novaDownload"><span class="novaCaption">Descargar</span><span class="novaMeter"><span></span></span></button></div></div>');
 await page.addStyleTag({content:read('deck79.css')});
 await page.addScriptTag({content:`const $=id=>document.getElementById(id),current={url:'one'},active=new Map(),view='now',homeWrap={},homeRing=document.createElement('button'),playerRing={},goDownloads=()=>{};homeRing.innerHTML='<span></span>';let drawFrame=0,savedSong=false;function availableOffline(){return savedSong}
 ${repair.slice(repair.indexOf('function paint('),repair.indexOf('function schedule()',repair.indexOf('function paint(')))}
 window.check=(theme,pct,state)=>{document.documentElement.className=theme;savedSong=state==='done';active.set('one',{state,total:100,bytes:pct});draw();return $('novaDownload').querySelector('.novaCaption').innerText}`});
 for(const theme of ['','cx','deck79']){
   assert.equal(await page.evaluate(t=>check(t,47,'running'),theme),'47%');
   assert.equal(await page.evaluate(t=>check(t,47,'paused'),theme),'Pausa');
   assert.equal(await page.evaluate(t=>check(t,100,'done'),theme),'Descargada');
 }
 console.log('Nova controls, tap, long press and rotation OK');
 }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1});
