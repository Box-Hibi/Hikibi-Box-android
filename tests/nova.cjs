const {chromium}=require('playwright'),assert=require('node:assert/strict'),path=require('node:path');
(async()=>{
 const browser=await chromium.launch({channel:'chrome'});
 try{
 const page=await browser.newPage({viewport:{width:390,height:844}});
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
 console.log('Nova controls, tap, long press and rotation OK');
 }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1});
