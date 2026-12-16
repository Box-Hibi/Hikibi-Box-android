const {chromium}=require('playwright'),assert=require('node:assert/strict'),path=require('node:path'),{pathToFileURL}=require('node:url');
(async()=>{
 const browser=await chromium.launch({...(process.env.CHROME?{executablePath:process.env.CHROME}:{channel:'chrome'})});
 try{
 const page=await browser.newPage({viewport:{width:393,height:852},isMobile:true,hasTouch:true,reducedMotion:'reduce'});
 const errors=[];page.on('pageerror',e=>errors.push(e.message));
 await page.route('https://**',r=>r.abort());
 await page.addInitScript(()=>{
  localStorage.setItem('hb-profile',JSON.stringify('Nova'));
  window.Native=new Proxy({edition:()=>'B',initialNetwork:()=>true,readLocalState:()=>'{}',initialOffline:()=>'[]',perfState:s=>{if(s)window.model4=JSON.parse(s)},exportPerf:s=>window.backup=JSON.parse(s),notice4:s=>window.message=s},{get:(o,k)=>o[k]||(()=>undefined)});
 });
 await page.goto(pathToFileURL(path.resolve('app/src/main/assets/index.html')).href);
 await page.waitForTimeout(800);
 assert.deepEqual(errors,[]);
 const radio10=await page.evaluate(()=>{
  const a={artist:"Aimer",title:"Anime opening",url:"a"};
  return hbRelated10(a,[{artist:"B",title:"Salsa",url:"b"},{artist:"C",title:"Opening 2",url:"c"},{artist:"D",title:"Vallenato",url:"d"},{artist:"Aimer - Topic",title:"Brave",url:"e"}]).map(t=>t.url)
 });
 assert.deepEqual(radio10,["e","c"]);
 const result=await page.evaluate(()=>{
  hbp('nova',JSON.stringify(['amoled',true]));
  hbp('audioChange',JSON.stringify(['gapless',true]));
  const cfg=JSON.parse(localStorage.getItem('hb-eq'));
  const song={url:'https://youtu.be/12345678901',title:'Prueba',artist:'Nova'};
  const b={nova:4,playlists:[{name:'Mix',tracks:[song]}],favorites:[song]};
  receive('novaImport',b);receive('novaImport',b);hbp('export4');
  hbp('lyricsChange',JSON.stringify(['adjustment',350]));
  return {cfg,copy:window.backup,notice:window.message};
 });
 assert.equal(result.cfg.gapless,true);assert.equal(result.cfg.crossfadeEnabled,false);
 assert.equal(result.copy.favorites.length,1);assert.equal(result.copy.playlists.length,1);
 assert.equal(result.copy.playlists[0].tracks.length,1);assert.equal(result.copy.prefs.amoled,true);
 assert.deepEqual(errors,[]);
 await page.evaluate(()=>{current={url:"https://youtu.be/12345678901",title:"Error"};queue=[current,{url:"https://youtu.be/22222222222",title:"Next"}];index=0;window.playAttempts=0;start=()=>{playAttempts++};receive("audioError","Error de audio 1004 · prueba")});
 await page.waitForTimeout(1200);assert.equal(await page.evaluate(()=>window.playAttempts),0);assert.deepEqual(errors,[]);
 const js=require('node:fs').readFileSync("app/src/main/assets/performance.js","utf8");
 const pool=Function(js.slice(js.indexOf('function mixPool8'),js.indexOf('window.hbp=(cmd'))+';return mixPool8')();
 const songs=Array.from({length:60},(_,i)=>({url:String(i),artist:String(i%4)}));
 const picked=pool({suggested:songs,favorites:songs,top:[],local:[],downloads:[],history:songs.slice(0,10)},songs[10],t=>t.url!=="11");
 assert.equal(picked.length,30);assert.equal(new Set(picked.map(t=>t.url)).size,30);
 assert.ok(Number(picked[0].url)>11);assert.ok(!picked.some(t=>['10','11'].includes(t.url)));
 const switches=await page.evaluate(()=>{
   let interrupted=0;
   for(const k of ['launcherStyle84','play','pause','stop','toggle'])Native[k]=()=>interrupted++;
   const track=current;
   hbp('nova',JSON.stringify(['intro',false]));
   for(const id of ['classic','comic','flow','ahorro']){
     hbp('skin',id);
     if(model4.style!=='nova12')throw Error('A previous UI was mounted');
   }
   hbp('nova',JSON.stringify(['accent12','Iris']));
   hbp('nova',JSON.stringify(['disc12',false]));
   if(current!==track||model4.nova.accent12!=='Iris'||model4.nova.disc12!==false)throw Error('Appearance interrupted playback');
   const whenPlaying=current;
   hbp('saveTrack12',JSON.stringify(['favorites','https://youtu.be/12345678901','','Guardadas']));
   hbp('export4');
   if(!backup.playlists.some(p=>p.name==='Guardadas'&&p.tracks[0].title==='Prueba')||current!==whenPlaying)throw Error('Context action');
   return interrupted;
 });
 assert.equal(switches,0);assert.deepEqual(errors,[]);
 await page.emulateMedia({reducedMotion:'no-preference'});
 await page.reload();
 assert.equal(await page.evaluate(()=>JSON.parse(localStorage.getItem('nova-ui')).intro),false);
 assert.equal(await page.locator('#hbIntro').count(),0);
 await page.evaluate(()=>hbp('nova',JSON.stringify(['intro',true])));
 await page.reload();
 await page.waitForTimeout(1100);
 assert.equal(await page.locator('#hbIntro').count(),1);
 await page.locator('#hbIntro').tap();
 assert.equal(await page.locator('#hbIntro').count(),0);
 assert.deepEqual(errors,[]);
 const back10=await page.evaluate(()=>{
   const tracks10=['11111111111','22222222222','33333333333'].map((id,i)=>({url:'https://www.youtube.com/watch?v='+id,title:'Opening '+i,artist:'Aimer'}));
   pick(tracks10[0],tracks10);start(tracks10[2]);position=50000;started=true;shuffle=true;
   hbp('prev');const prev=current.title;hbp('next');return [prev,current.title]
 });
 assert.deepEqual(back10,['Opening 0','Opening 2']);
 assert.deepEqual(errors,[]);
 console.log('Nova 12 controls, audio options and backup merge OK');
 }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1});
