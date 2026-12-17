(()=>{
'use strict';
const variant=N.edition(), native=variant==='B', root=document.documentElement;
const palette12={Menta:'#00f5bc',Glaciar:'#16caff',Iris:'#a175ff',Sakura:'#ff419a','Ámbar':'#ff8032',Plata:'#b3caff'};
const defaults12={
 corner8:24,font8:25,preset7:null,hero6:true,quick6:true,radio6:true,round6:24,inline6:true,intro:true,
 amoled:false,dynamic:false,haptic:true,opacity:100,font:'sans-serif',quality:1080,
 motion12:true,hz12:true,accent12:'Menta',glass12:72,compact12:false,disc12:true,mini12:false,showMini12:true,sort12:0,orbitMode12:1,
 style12:0,face12:0,weight12:2,italic12:false,transition12:1,speed12:1,back12:0,
 depth12:65,lyricScale12:28,rail1x12:true,rail2x12:false,rail3x12:true,rail4x12:false,rail5x12:false,rail6x12:false,rail7x12:false,heart12:true,align12:0
};
const stored=get('nova-ui',{})||{};
const novaPrefs={...defaults12};
function mergePrefs12(prefs){
 if(!prefs)return;
 for(const [k,d] of Object.entries(defaults12)){
   const v=prefs[k];
   if(typeof d==='boolean' && typeof v==='boolean')novaPrefs[k]=v;
   if(typeof d==='number' && Number.isFinite(v))novaPrefs[k]=v;
 }
 if(Object.prototype.hasOwnProperty.call(palette12,prefs.accent12))novaPrefs.accent12=prefs.accent12;
 if(['sans-serif','serif','monospace','cursive','sans-serif-condensed'].includes(prefs.font))novaPrefs.font=prefs.font;
 if(![360,480,720,1080].includes(novaPrefs.quality))novaPrefs.quality=1080;
 if(Array.isArray(prefs.preset7)&&[5,10].includes(prefs.preset7.length))novaPrefs.preset7=prefs.preset7;
}
mergePrefs12(stored);
if(!stored.accent12){
 novaPrefs.dynamic=false;
 if(!stored.corner8)novaPrefs.corner8=24;
 if(stored.font8===17)novaPrefs.font8=25;
}
put('nova-ui',novaPrefs);
function applyNova(){
 root.dataset.nova='12';
 root.dataset.theme='dark';
 root.style.setProperty('--n-accent',palette12[novaPrefs.accent12]);
 root.style.setProperty('--n-bg',novaPrefs.amoled?'#000':'#090b10');
 root.style.setProperty('--n-corner',Math.max(8,Math.min(36,novaPrefs.round6))+'px');
 root.classList.toggle('still12',!novaPrefs.motion12);
 root.classList.toggle('hideMini12',!novaPrefs.showMini12);
 const font=['sans-serif','serif','monospace','cursive','sans-serif-condensed'].includes(novaPrefs.font)?novaPrefs.font:'sans-serif';
 root.style.setProperty('--nova-face',font);
 root.style.setProperty('--nova-alpha',String(Math.max(.25,Math.min(1,novaPrefs.opacity/100))));
 N?.videoQuality4?.(novaPrefs.quality);N?.waveEnabled41?.(novaPrefs.orbitMode12!==0);
}
const novaStyle=document.createElement('style');
novaStyle.textContent=`
html.novaSleeping *{animation-play-state:paused!important;transition:none!important}
#lyricsPanel #lyrics p,#lyricsPanel #lyrics p span,#lyricsPanel #lyrics .plainLyrics,#immersive #hbVideoLyrics57 div{font-family:var(--nova-face)!important}
#immersive.hbQuiet[data-hb-timed-lyrics="1"] #hbVideoLyrics57{opacity:var(--nova-alpha,1)!important}
`;
document.head.append(novaStyle);applyNova();
function novaTrack(t){
 if(!t||typeof t.url!=='string'||!/^https:\/\//.test(t.url)||!t.title)return null;
 return {url:t.url,title:String(t.title).slice(0,500),artist:String(t.artist||'').slice(0,400),
 duration:Math.max(0,Number(t.duration)||0),image:typeof t.image==='string'&&t.image.startsWith('https://')?t.image:''};
}
function novaCopy(){
 const cleanTracks=rows=>rows.map(novaTrack).filter(Boolean);
 return {nova:4,favorites:cleanTracks(favorites),playlists:collections.map(p=>({name:p.name,desc:p.desc,tracks:cleanTracks(p.tracks||[])})),prefs:novaPrefs};
}
function novaRestore(data){
 if(data?.nova!==4||!Array.isArray(data.favorites)||!Array.isArray(data.playlists))throw Error();
 const additions=data.favorites.map(novaTrack).filter(Boolean);
 const lists=collections.slice();
 for(const p of data.playlists){
  if(!p||typeof p.name!=='string'||!Array.isArray(p.tracks))throw Error();
  const name=p.name.slice(0,140),items=p.tracks.map(novaTrack).filter(Boolean);
  const index=lists.findIndex(l=>l.name===name);
  if(index<0)lists.push({id:'nova-'+Date.now()+'-'+lists.length,name,desc:String(p.desc||'').slice(0,500),tracks:unique(items)});
  else lists[index]={...lists[index],tracks:unique([...items,...lists[index].tracks])};
 }
 const merged=unique([...additions,...favorites]);
 if(JSON.stringify(lists).length>7800000||JSON.stringify(merged).length>7800000)throw Error();
 collections=lists;favorites=merged;persistLists();put('favorites',favorites);
 mergePrefs12(data.prefs);
 put('nova-ui',novaPrefs);applyNova();sync();
}

const preferred=()=>native;
let route='Inicio',mounted=false,refresh=0,lastMeta='',lastPlaying=false,scope=null;
const dlJobs=new Map(),dlTracks=new Map(),coverRefs=new Map();let coverIds=new Map(),nextCoverIds=new Map(),coverSeq=0,lastRaw='',mixSignature='',mixLabels=[];let searchCleared=false;
window.hbCover86=id=>coverRefs.get(id)||'';
function imageRef(src){if(typeof src!=='string')return '';if(/^https:\/\//.test(src))return src;if(!/^data:image\/(jpeg|png|webp);base64,/.test(src)||src.length>5500000)return '';let id=nextCoverIds.get(src)||coverIds.get(src);if(!id)id='hbcover:'+ ++coverSeq;nextCoverIds.set(src,id);coverRefs.set(id,src);return id}
function trackImage(t){return imageRef(savedOffline[t?.url]?.track?.cachedImage||t?.cachedImage||t?.image||'')||imageRef(t?.image||'')}
function mixInfo(){const sig=JSON.stringify([history.map(t=>[t.url,counts[t.url]||0]),favorites.map(t=>t.url),Object.entries(rec).map(([k,v])=>[k,v?.at])]);if(sig!==mixSignature){mixSignature=sig;mixLabels=planMixes86().map(x=>({name:x.name,count:x.items.length}))}return mixLabels}
window.hbImportChanged86=()=>later();
window.hbUiDormant=()=>mounted;
document.querySelector('.versionLabel').textContent='HiKibi Nova 12';
const observe=()=>N.perfScreen(!$('lyricsPanel').hidden||!$('immersive').hidden||(!mounted&&!$('now').hidden));
const screen=new MutationObserver(observe);
for(const id of ['now','lyricsPanel','immersive'])screen.observe($(id),{attributes:true,attributeFilter:['hidden']});
observe();
const pauseCss=document.createElement('style');
pauseCss.textContent='.perfHidden *, .perfHidden *:before,.perfHidden *:after{animation-play-state:paused!important} .perfHidden .shuffleHero img,.perfHidden #hbCoverGlow{visibility:hidden!important}.perfHidden #now,.perfHidden #lyricsPanel{scroll-behavior:auto!important}';
document.head.append(pauseCss);
function visibility(){root.classList.toggle('perfHidden',mounted||document.hidden);if(mounted){window.hbSuspendLanguage84?.();window.hbSuspendArt84?.();window.hbSuspendMotion84?.();window.hbSuspendTitles86?.();window.hbSuspendDownloadPaint86?.();for(const a of document.getAnimations())a.cancel();}if(!mounted&&!document.hidden){window.hbResumeLanguage84?.();window.hbResumeTitles86?.();window.hbResumeDownloadPaint86?.();document.dispatchEvent(new Event('perfResume'))}if(document.hidden&&current&&started)saveSession()}
document.addEventListener('visibilitychange',visibility);
window.perfTrim=()=>window.perfTrimArt?.();
function credits122(track){
 const named=Array.isArray(track?.artists)?track.artists.map(a=>typeof a==='string'?a:a?.name).filter(Boolean):[];
 const people=named.length?named:String(track?.artist||'').split(/\s*(?:[,;、·]|\s+(?:feat\.?|ft\.?|featuring|x|×|&|vs\.?|con)\s+)\s*/i);
 return [...new Set(people.map(n=>String(n).replace(/ - Topic$/i,'').trim().slice(0,140)).filter(Boolean))].slice(0,24);
}
window.hbCredits122=credits122;
function pins122(){
 const saved=get('hb-pins122',null);
 return Array.isArray(saved)?saved:collections.slice(-2).map(p=>p.id);
}
function enqueue122(t){
 if(!t||!canPlay(t)){offlineToast('Canción no disponible');return}
 if(!current||!queue.length||index<0){pick(t,[t]);return}
 if(queue.slice(index+1).some(e=>e.url===t.url)){offlineToast('Ya está en la cola');return}
 queue.push(t);
 refreshUpcoming(index+1===queue.length-1);
 saveSession();sync();offlineToast('Añadida a la cola')
}
let liked86=new Set();const row=t=>t&&({id:t.url,people:credits122(t),title:String(t.title||'').slice(0,240),artist:String(t.artist||'').slice(0,140),image:trackImage(t),liked:liked86.has(t.url),saved:availableOffline(t)});
// A library view, independent of favourites, playlists and the user's files.
const hiddenIds12=get('hb-library-hidden12',[]);
const hidden12=new Set(Array.isArray(hiddenIds12)?hiddenIds12:[]);
const byTitle12=new Intl.Collator('es',{sensitivity:'base',numeric:true});
function libraryTracks12(){
 const copies=new Set(Object.values(savedOffline).map(v=>v.localUrl));
 return unique([...favorites,...collections.flatMap(p=>p.tracks||[]),...novaDownloads(local,savedOffline),...local.filter(t=>!copies.has(t.url))])
   .sort((a,b)=>byTitle12.compare(a.title,b.title));
}
function novaDownloads(localRows,index){
 const saved=Object.values(index).filter(x=>x?.track?.url&&x.localUrl);
 const files=new Set(saved.map(x=>x.localUrl));
 return unique([...saved.map(x=>x.track),...localRows.filter(t=>t.download&&!files.has(t.url))]);
}
function groups(){
 const shelves={};
 for(const [title,data] of Object.entries(rec)){
  if(data?.tracks?.length && Date.now()-data.at<86400000)shelves['radio10:'+title]=unique(data.tracks).slice(0,14)
 }
 const data={...shelves,results:tracks,history,favorites,queue,upNext:queue.slice(index+1),local,top:ranked(),downloads:novaDownloads(local,savedOffline),suggested:unique(Object.values(rec).filter(r=>r&&Date.now()-r.at<86400000).flatMap(r=>r.tracks||[]))};
 // Resolve on demand so routine model updates do not sort the entire catalogue.
 Object.defineProperty(data,'all12',{get:libraryTracks12});
 return data
}
let flowId='',flowToken=0,flowInfo={};
function flowTrack(t){
 if(flowId===t.url)return;
 if(!novaPrefs.inline6&&!N.overlayEnabled6?.()){flowId=null;flowToken++;return}
 flowId=t.url;flowToken++;
 flowInfo={id:t.url,title:t.title,artist:t.artist,offset:window.novaOffset?.()||0};
 N.flowLines?.(JSON.stringify(flowInfo));
 N.lyrics?.(t.title||'',t.artist||'','flow6-'+flowToken,Math.round(Number(t.duration)||0))
}
function publishMeta86(t=current,source=t?offlineSource(t):''){if(!t)return;try{flowTrack(t)}catch(e){console.warn("lyrics",e)}const meta=JSON.stringify({id:t.url,liked:favorites.some(x=>x.url===t.url),shuffle,source,title:String(t.title||'HiKibi').slice(0,500),artist:String(t.artist||'').slice(0,500),image:/^https:\/\//.test(t.image||'')?t.image:'',duration:Number(t.duration)||0});if(meta!==lastMeta){N.perfMeta(meta);lastMeta=meta}}
window.hbPublishMeta86=publishMeta86;
function sync(force=false){
 clearTimeout(refresh);refresh=0;publishMeta86();
 if(!mounted)return;
 coverRefs.clear();nextCoverIds=new Map();liked86=new Set(favorites.map(t=>t.url));
 const model={nova:novaPrefs,upcoming:row(queue[plannedNext>=0?plannedNext:index+1]),route,playFailure:audioFailed,style:'nova12',online:window.hbConnected!==false,avatar:imageRef(get('hb-avatar','')),artists:get('hb-followed-artists',[]).map(a=>typeof a==='string'?{name:a,image:''}:a).filter(a=>a?.name).slice(0,100),audio:get('hb-eq',{}),language:get('hb-language52','es'),words:window.hbNativeWords84?.()||{},importState:window.hbImportState86?.()||{},jobs:[...dlJobs.values()].filter(d=>d.state!=='done'&&!savedOffline[d.id]).map(d=>({...d,image:trackImage(dlTracks.get(d.id))})),lyricsAuto:get('hb-lyrics-auto85',false),lyricsTarget:get('hb-lyrics-target85','es'),lyricsSize:get('hb-lyrics-size58',125),lyricsWord:get('hb-lyrics-word58',true),lyricsSmooth:get('hb-lyrics-smooth58',true),lyricsAdjust:window.novaOffset?.()||0,sleepMode,sleepUntil,cacheMB:get('hb-cache-mb',512),name:get('hb-profile',''),preload:$('preloadOption').checked,listenTotal:$('listenTotal').textContent,listenToday:$('listenToday').textContent,listenWeek:$('listenWeek').textContent,playing:lastPlaying,theme:root.dataset.theme,shuffle,repeat,current:row(current),status:$('status').textContent,search:$('searchStatus').textContent,searchText12:$('q').value,lists:[{name:'Mis favoritas',id:'fav',count:favorites.length},...collections.filter(p=>p.id!=='fav').map(p=>({name:p.name,id:p.id,count:p.tracks?.length||0,image:imageRef(p.cover)||trackImage(p.tracks?.[0])}))],mixes:mixInfo()};
 const pins=new Set(pins122());
 for(const p of model.lists)p.pinned=pins.has(p.id);
 for(const [k,v] of Object.entries(groups()))model[k]=v.map(row);
 if(['Coleccion:all12','Biblioteca','Artistas'].includes(route))model.all12=libraryTracks12().map(t=>({...row(t),hidden12:hidden12.has(t.url)}));
 coverIds=nextCoverIds;const raw=JSON.stringify(model);if(force||raw!==lastRaw){lastRaw=raw;N.perfState(raw,force)}
}
let background4=false;
window.novaBackground=hidden=>{
 background4=hidden;
 root.classList.toggle('novaSleeping',hidden);
 if(hidden){clearTimeout(refresh);refresh=0;if(current)saveSession()}
 else{if(mounted)sync();window.hbWakeLyrics79?.()}
};
function later(){if(refresh||background4)return;refresh=setTimeout(()=>{refresh=0;sync()},180)}
for(const el of $('futureSettings').querySelectorAll('button'))el.dataset.novaSetting=el.querySelector('b')?.textContent||'';
const panels=()=>[...document.querySelectorAll('section.overlay,#lyricsPanel,#immersive,#noticePanel,#profilePanel')].filter(el=>!el.hidden);
function showNative(target='Inicio'){
 if(!preferred())return;
 scope=null;scopeWatcher.disconnect();root.classList.remove('hbAhorroScope','hbAhorroPage','hbAccountScope');
 for(const p of panels())p.hidden=true;
 route=target;mounted=true;$('now').hidden=true;
 if(homeFrame){cancelAnimationFrame(homeFrame);homeFrame=0}homeSignature='';for(const id of ['sections','results','collectionGrid','libraryList','artistTracks','playlistTracks','playlistSuggestions','queueTracks']){const el=$(id);if(el){listRows.delete(el);el.replaceChildren()}}for(const id of ['cover','miniCover','immersiveArt','lyArt','nextPreviewArt'])$(id)?.removeAttribute('src');window.perfTrimArt?.();
 if(target==='Inicio'||target==='Coleccion:suggested'){openView('home');if(window.hbConnected!==false)recommend()}
 visibility();observe();sync(true)
}
function legacy(){mounted=false;visibility();observe();N.perfState('',false)}
function finishScope(target){
 const dest=target||scope?.from||route;
 scope=null;scopeWatcher.disconnect();
 root.classList.remove('hbAhorroScope','hbAhorroPage','hbAccountScope');
 if(preferred())showNative(dest)
}
function scoped(from,fn,detail=false,account=false){
 if(!preferred()){fn();return}
 for(const p of panels())p.hidden=true;
 scope={from,detail,view:null,account,ready:false};
 root.classList.add('hbAhorroScope');root.classList.toggle('hbAhorroPage',detail);root.classList.toggle('hbAccountScope',account);
 // Open the requested surface before exposing the web layer. Never reveal the old player.
 try{mounted=false;root.classList.remove('perfHidden');if(current)for(const id of ['cover','miniCover','immersiveArt','lyArt'])art($(id),current);fn()}catch(err){scope=null;root.classList.remove('hbAhorroScope','hbAhorroPage','hbAccountScope');status(String(err));showNative(from);return}
 if(!scope)return;
 scope.view=view;scope.ready=true;
 if(!scope.detail&&!panels().length){finishScope(from);return}
 scopeWatcher.observe(document.body,{subtree:true,childList:true,attributes:true,attributeFilter:['hidden']});
 legacy();
}
const checkScope=()=>{
 if(!scope?.ready||mounted||!preferred())return;
 if(!panels().length&&!scope.detail)finishScope();
};
const scopeWatcher=new MutationObserver(checkScope);
const originalView=openView;
openView=function(v){
 const res=originalView(v);
 if(scope?.ready&&scope.detail&&!mounted&&v!==scope.view){
   if(v==='playlist'||v==='artist')scope.view=v;
   else {scope.detail=false;root.classList.remove('hbAhorroPage');if(!panels().length)finishScope()}
 }
 return res;
};
const scopedBack=window.hbBack;
window.hbBack=()=>{
 if(scope&&preferred()){
   if(panels().length){const r=scopedBack();checkScope();return r}
   finishScope();return true
 }
 return scopedBack()
};
window.hbOpenUpdates87=()=>{const open=()=>mounted?window.hbp('bell'):$('bell').click();if($('hbIntro'))document.addEventListener('hbIntroDone85',open,{once:true});else open()};
function mixPool8(groups,active,playable){
 const known=new Set(groups.history.slice(0,12).map(t=>t.url)),seen=new Set([active?.url]);
 const draw=items=>{
   const pool=items.filter(t=>{if(!t?.url||seen.has(t.url)||!playable(t))return false;seen.add(t.url);return true});
   for(let i=pool.length-1;i>0;i--){const j=Math.floor(Math.random()*(i+1));[pool[i],pool[j]]=[pool[j],pool[i]]}
   return pool
 };
 const fresh=draw(groups.suggested.filter(t=>!known.has(t.url)));
 const more=draw([...groups.suggested,...groups.favorites,...groups.top,...groups.downloads,...groups.history,...groups.local]);
 const result=[];
 while(result.length<30&&(fresh.length||more.length)){
   const source=fresh.length&&(result.length%4!==3||!more.length)?fresh:more;
   let i=source.findIndex(t=>!result.length||t.artist!==result.at(-1).artist);
   result.push(...source.splice(Math.max(i,0),1))
 }
 return result
}
window.hbp=(cmd,arg='',from=route)=>{
 if(cmd==='mix8'){
   const batch=mixPool8(groups(),current,canPlay);
   if(batch.length){window.hbRadio10(batch[0],batch);showNative('Reproductor')}
   else{if(window.hbConnected!==false)recommend();N?.notice4?.('Aún no hay recomendaciones disponibles. Prueba de nuevo en unos segundos.')}
   return
 }
 if(cmd==='requestLines6'){flowId='';if(current)flowTrack(current);return}
 if(cmd==='export4'){N?.exportPerf(JSON.stringify(novaCopy()));return}
 if(cmd==='import4'){N?.import4();return}
 if(cmd==='studio12'){
   const patch=JSON.parse(arg);
   const keys=['orbitMode12','showMini12','style12','face12','weight12','italic12','transition12','speed12','back12','depth12','lyricScale12','rail1x12','rail2x12','rail3x12','rail4x12','rail5x12','rail6x12','rail7x12','heart12','align12','font8','corner8','inline6','disc12','motion12','accent12','dynamic','glass12','haptic','hz12'];
   const wasInline=novaPrefs.inline6;
   mergePrefs12(Object.fromEntries(keys.filter(k=>Object.prototype.hasOwnProperty.call(patch,k)).map(k=>[k,patch[k]])));
   novaPrefs.font=['sans-serif','serif','monospace','cursive','sans-serif-condensed'][novaPrefs.face12]||'sans-serif';
   if(!wasInline&&novaPrefs.inline6&&current){flowId='';flowTrack(current)}
   put('nova-ui',novaPrefs);applyNova();sync();return
 }
 if(cmd==='pin122'){
   const pins=pins122();
   put('hb-pins122',pins.includes(arg)?pins.filter(v=>v!==arg):[arg,...pins]);
   sync();return
 }
 if(cmd==='enqueue122'){
   const [source,id]=JSON.parse(arg);
   enqueue122((groups()[source]||[]).find(t=>t.url===id));return
 }
 if(cmd==='queueMove12'){
   const [playing,src,dest,track,target]=JSON.parse(arg);
   const a=index+1+src,b=index+1+dest;
   if(current?.url!==playing||!Number.isInteger(src)||!Number.isInteger(dest)||src<0||dest<0||a===b||
      a>=queue.length||b>=queue.length||queue[a]?.url!==track||queue[b]?.url!==target)return;
   queue.splice(b,0,queue.splice(a,1)[0]);
   plannedNext=-1;refreshUpcoming(false);saveSession();sync();return
 }
 if(cmd==='nova'){const [key,val]=JSON.parse(arg);if(Object.prototype.hasOwnProperty.call(novaPrefs,key)){mergePrefs12({[key]:val});
   if(key==='accent12')novaPrefs.dynamic=false;
   if(key==='font')novaPrefs.face12=Math.max(0,['sans-serif','serif','monospace','cursive','sans-serif-condensed'].indexOf(novaPrefs.font));
   if(key==='inline6'&&val&&current){flowId='';flowTrack(current)}
   put('nova-ui',novaPrefs);applyNova();sync()}return}
 if(cmd==='hideTrack12'){
   const [id,hide]=JSON.parse(arg);
   if(typeof hide!=='boolean'||!libraryTracks12().some(t=>t.url===id))return;
   if(hide)hidden12.add(id);else hidden12.delete(id);
   put('hb-library-hidden12',[...hidden12]);sync();return
 }
 if(cmd==='route'){route=arg;if(['Coleccion:all12','Biblioteca','Artistas'].includes(arg))sync();if(arg==='Inicio'||arg==='Coleccion:suggested'){openView('home');if(window.hbConnected!==false)recommend()}return}
 if(cmd==='preload'){$('preloadOption').checked=arg==='true';$('preloadOption').dispatchEvent(new Event('change'));sync();return}
 if(cmd==='audio9'){showNative('Audio');return}
 if(cmd==='language'){window.hbSetLanguage84?.(arg);sync();return}
 if(cmd==='clearSearch'){searchCleared=true;N?.cancelSearch84();tracks=[];$('q').value='';$('results').replaceChildren();$('searchStatus').textContent='';sync();return}
 if(cmd==='downloadAction'){if(current&&!availableOffline(current)&&(!dlJobs.has(current.url)||dlJobs.get(current.url).state==='failed')){beginDownload(current);sync()}return}
 if(cmd==='retryDownload'){const t=dlTracks.get(arg);if(t&&dlJobs.get(arg)?.state==='failed'){beginDownload(t);sync()}return}
 if(cmd==='removeDownload'){N?.removeOffline(arg);return}
 if(cmd==='pauseDownload'){N?.pauseDownload(arg);return}
 if(cmd==='resumeDownload'){N?.resumeDownload(arg);return}
 if(cmd==='audioChange'){const [key,value]=JSON.parse(arg);window.hbAudioApply?.(key,value);sync();return}
 if(cmd==='lyricsChange'){const [key,value]=JSON.parse(arg);if(key==='auto'||key==='target'){window.hbTranslateSettings85?.(key,value)}else{window.hbLyricsApply?.(key,value);if(key==='reset'){window.hbTranslateSettings85?.('auto',false);window.hbTranslateSettings85?.('target','es')}}sync();return}
 if(cmd==='sleepSet'){setSleep(Math.min(608399,Math.max(0,Number(arg)||0)));sync();return}
 if(cmd==='sleepEnd'){$('sleepTrackEnd').click();sync();return}
 if(cmd==='importFiles'){N?.importAudio();return}
 if(cmd==='importFolder'){N?.importFolder();return}
 if(cmd==='settingsItem'){scoped(from,()=>{openView('settings');[...$('futureSettings').querySelectorAll('button')].find(el=>el.querySelector('b')?.textContent===arg||el.dataset.novaSetting===arg)?.click();if(!panels().length&&scope){scope.detail=true;root.classList.add('hbAhorroPage')}});return}
 if(cmd==='updates'){scoped(from,()=>{openView('settings');$('updatesSettings').click()});return}
 if(cmd==='newPlaylist'){
   const [name,withSong]=JSON.parse(arg);if(name.trim()){const p=newList(name.trim());if(withSong&&current&&!p.tracks.some(t=>t.url===current.url)){p.tracks.push(current);persistLists();status('Añadida a '+p.name)}sync()}return
 }
 if(cmd==='addToPlaylist'){
   if(!current)return;if(arg==='fav'){if(!favorites.some(t=>t.url===current.url))favorite(current);sync();return}const p=collections.find(x=>x.id===arg);if(p&&!p.tracks.some(t=>t.url===current.url)){p.tracks.push(current);persistLists();status('Añadida a '+p.name);sync()}return
 }
 if(cmd==='playlistImport'){scoped(from,()=>{$('playlistImport').click()});return}
 // Operate on the row that opened the sheet, never on an unrelated current track.
 if(cmd==='saveTrack12'||cmd==='downloadTrack12'){
   const [kind,id,dest,name]=JSON.parse(arg);
   const item=kind?(groups()[kind]||[]).find(t=>t.url===id):current?.url===id?current:null;
   if(!item){N?.notice4?.('La canción ya no está disponible');return}
   if(cmd==='downloadTrack12'){
     if(!availableOffline(item)&&!item.url.startsWith('local:')&&!dlJobs.has(id))beginDownload(item);
   }else if(dest==='fav'){
     if(!favorites.some(t=>t.url===id))favorite(item);
   }else{
     const target=dest?collections.find(p=>p.id===dest):name?.trim()?newList(name.trim().slice(0,140)):null;
     if(!target)return;
     if(target.tracks.some(t=>t.url===id))N?.notice4?.('Ya está en la playlist');
     else{target.tracks.push(item);persistLists();N?.notice4?.('Añadida a '+target.name)}
   }
   sync();return
 }
 if(cmd==='favoriteTrack'){const [key,id]=JSON.parse(arg);const t=(groups()[key]||[]).find(x=>x.url===id);if(t){favorite(t);sync()}return}
 if(cmd==='artistName'){scoped(from,()=>artistPage(arg),true);return}
 if(cmd==='artist'){scoped(from,()=>$('artist').click(),true);return}
 if(cmd==='account'||cmd==='bell'){scoped(from,()=>$(cmd).click(),false,cmd==='account');return}
 if(['settings','artists','social','library','search','home'].includes(cmd)){scoped(from,()=>openView(cmd),true);return}
 if(cmd==='playlist'){const p=arg==='fav'?{id:'fav',name:'Mis favoritas',tracks:favorites}:collections.find(x=>x.id===arg);if(p)scoped(from,()=>openPlaylist(p),true);return}
 if(cmd==='find'){searchCleared=false;tracks=[];$('q').value=arg;$('form').requestSubmit()}
 if(cmd==='select'){const [key,id]=JSON.parse(arg);const items=key==='all12'?libraryTracks12().filter(t=>hidden12.has(t.url)===hidden12.has(id)):groups()[key]||[];const t=items.find(x=>x.url===id);if(t&&canPlay(t)){if(['suggested','history','top','results'].includes(key)||key.startsWith('radio10:')){
 const hint=key==='results'?$('q').value:key.startsWith('radio10:')?key.slice(8):'';
 const origin=Object.entries(rec).find(([k,v])=>v?.tracks?.some(x=>x.url===id));
 window.hbRadio10(t,items,hint||origin?.[0]||'')
}else pick(t,items);sync()}else{status('No disponible sin conexión');N.notice4?.('Esta canción no está disponible sin conexión')}}
 if(cmd==='mix'||cmd==='random'){openView('home');if(cmd==='mix'){if(!document.querySelector('.mixCard'))renderMixes();document.querySelectorAll('.mixCard')[Number(arg)]?.click();$('sections').replaceChildren();}else $('random').click();if(view==='search'){showNative('Buscar');return}if(current){showNative('Reproductor');return}}
 if(cmd==='seek')N.seek(Math.max(0,Number(arg)||0));
 if(cmd==='play'){
   if(!current)return;
   if(arg==='pause'){N.control9('pause');return}
   if(audioFailed||restored){const resume=restored?position:0;start(current);resumeAt=resume;return}
   N.control9(arg||'');return
 }
 if(cmd==='next'||cmd==='prev'){step(cmd==='next'?1:-1);return}
 if(['like','shuffle','repeat'].includes(cmd))$(cmd).click();
 if(cmd==='like'||cmd==='shuffle'){sync();return}
 if(['lyricsHint','fullAction'].includes(cmd)){
   if(!current)return;
   scoped(from,()=>{$('now').hidden=false;$(cmd).click()});return
 }
 if(mounted)$('now').hidden=true;
 later()
};
$('form').addEventListener('submit',()=>{searchCleared=false},true);
const begin86=beginDownload;beginDownload=function(t){const ok=begin86(t);if(ok){dlTracks.set(t.url,t);dlJobs.set(t.url,{id:t.url,title:t.title||'Canción',artist:t.artist||'',state:'queued',bytes:0,total:-1});later()}return ok};
const renderHome84=renderHome;renderHome=function(){if(!mounted)renderHome84()};
const library84=library;library=function(){if(!mounted)library84()};
const list84=list;list=function(el,items){if(!mounted||!['results','libraryList','queueTracks','artistTracks','playlistTracks'].includes(el.id))return list84(el,items)};
const original=start;start=function(t){const r=original(t);publishMeta86();if(mounted)$('now').hidden=true;if(scope?.ready&&scope.detail)finishScope('Reproductor');later();return r};
// A free-text result can match the title alone. Artist playback must use credits.
const creditKey122=value=>String(value||'').normalize('NFC').toLowerCase()
  .replace(/ - topic$/,'').replace(/\s+/g,' ').trim();
function credited122(track,person){
 const key=creditKey122(person);
 return !!key&&credits122(track).some(n=>creditKey122(n)===key);
}
function artistRows122(person,results){
 const localMatches=libraryTracks12().filter(t=>!hidden12.has(t.url));
 const matches=unique([...localMatches,current,...history,...tracks,...results].filter(t=>t?.url&&credited122(t,person)));
 return window.hbConnected===false?matches.filter(canPlay):matches;
}
// Keep album and video discovery on the current artist page. Track actions use
// the existing player, search and follow handlers, including offline checks.
function profile12(){
 const viewEl=$('artistView'),hero=viewEl.querySelector('.hero');
 const make=(tag,cls,txt)=>{const e=document.createElement(tag);e.className=cls;if(txt)e.textContent=txt;return e};
 const bar=make('div','artistBar12'),name=make('span','artistPin12');
 viewEl.prepend(bar);bar.append($('artistBack'),name);
 const controls=make('div','artistControls12'),play=make('button','artistPlay12','Reproducir');
 play.id='artistPlay12';
 play.insertAdjacentHTML('afterbegin','<svg aria-hidden="true"><use href="#glyph-play"/></svg>');
 const random=make('button','random122');
 random.innerHTML='<svg><use href="#glyph-shuffle"/></svg>';random.setAttribute('aria-label','Aleatorio');
 random.onclick=()=>{const available=rows.filter(canPlay);if(available.length){shuffle=true;syncModes();pick(available[Math.floor(Math.random()*available.length)],available)}};
 const follow=$('followArtist');
 const reflect=()=>{
    const currentName=$('artistName').textContent.trim().toLowerCase();
    const followed=get('hb-followed-artists',[]).some(v=>(typeof v==='string'?v:v?.name||'').trim().toLowerCase()===currentName);
    follow.setAttribute('aria-label',followed?'Dejar de seguir':'Seguir artista');
    follow.setAttribute('aria-pressed',String(followed));
 };
 new MutationObserver(reflect).observe(follow,{childList:true,characterData:true,subtree:true});
 controls.append(random,play,follow);hero.append(controls);
 const section=make('div','artistExtras12'),lead=make('div','artistLead12');
 const load=make('button','artistLoad12','Ver discografía y artistas similares · Deezer');
 load.id='artistLoad12';hero.after(load,lead);$('artistTracks').after(section);
 const active=make('button','artistClip12');active.hidden=true;
 section.before(active);
 const videoArt=make('img',''),caption=make('span','');
 videoArt.alt='';active.append(videoArt,caption);
 active.onclick=()=>{
   if(!current)return;
   finishScope('Reproductor');window.hbp('fullAction','','Reproductor');
 };
 let serial=0,artist='',rows=[],cache=new Map();

 const playFirst=()=>{const first=rows.find(t=>canPlay(t));if(first)pick(first,rows);else N?.notice4?.('No hay canciones disponibles')};
 play.onclick=playFirst;
 const observeName=new IntersectionObserver(([e])=>bar.classList.toggle('pinned12',!e.isIntersecting&&e.boundingClientRect.bottom<62),{rootMargin:'-56px 0px 0px 0px'});
 observeName.observe($('artistName'));
 const lookup=entry=>{
   const query=artist+' '+entry.title;
   window.hbp('find',query,'Buscar');finishScope('Buscar');
 };
 function card(entry,person=false){
   const button=make('button','artistCard12'+(person?' artistPerson12':''));
   const img=make('img','');img.alt='';img.loading='lazy';
   img.src=/^https:\/\//.test(entry.image||'')?entry.image:'chibi.png';
   img.onerror=()=>{img.onerror=null;img.src='chibi.png'};
   const description=make('span','');description.append(make('b','',entry.title));
   if(!person){
     description.append(make('small','',String(entry.date||'').slice(0,4)));
     button.setAttribute('aria-label','Buscar '+entry.title+' de '+artist);
   }
   button.append(img,description);
   button.onclick=()=>{if(person)artistPage(entry.title);else lookup(entry)};
   return button
 }
 function renderCatalog(data){
   section.replaceChildren();lead.replaceChildren();
   const releases=(data?.releases||[]).filter(item=>item?.title).sort((a,b)=>String(b.date||'').localeCompare(String(a.date||'')));
   const related=(data?.related||[]).filter(item=>item?.title);
   load.disabled=false;load.hidden=!!(releases.length||related.length);
   if(!load.hidden){load.textContent='Catálogo no disponible · Reintentar';return}
   if(releases.length){
     const recent=card(releases[0]);
     recent.querySelector('span').prepend(make('small','latest12',releases[0].date?'Último lanzamiento':'Discografía'));
     recent.append(make('strong','','→'));lead.append(recent);
   }
   function rail(label,items,person=false){
     if(!items.length)return;
     const rail=make('div','artistRail12');
     for(const item of items)rail.append(card(item,person));
     section.append(make('h2','',label),rail)
   }
   rail('Álbumes',releases.filter(r=>!['ep','single'].includes(r.kind)));
   rail('Sencillos y EP',releases.filter(r=>['ep','single'].includes(r.kind)));
   rail('Artistas similares',related,true);
   section.append(make('small','catalogSource12','Discografía y artistas similares de Deezer'));
   if(cache.size>=16)cache.delete(cache.keys().next().value);
   cache.set(artist,data)
 }
 load.onclick=()=>{
   if(window.hbConnected===false){N?.notice4?.('Conéctate para consultar la discografía');return}
   load.textContent='Buscando en Deezer…';load.disabled=true;
   const token=++serial;
   N.catalog12(artist,token);
   setTimeout(()=>{if(serial===token&&load.disabled)renderCatalog({})},21000)
 };
 const open=artistPage;
 artistPage=function(n){
   if(!n)return;
   serial++;rows=[];random.disabled=play.disabled=true;section.replaceChildren();lead.replaceChildren();
   load.hidden=false;load.disabled=false;load.textContent='Ver discografía y artistas similares · Deezer';
   open(n);
   artist=name.textContent=$('artistName').textContent.trim();reflect();
   viewEl.querySelector('h2').textContent='Canciones';
   $('artistTracks').scrollLeft=0;
   window.scrollTo(0,0);
   active.hidden=!current||!credited122(current,artist);
   // Show matching library items as soon as the page opens, including offline.
   rows=artistRows122(artist,[]);
   if(rows.length){
     list($('artistTracks'),rows);random.disabled=play.disabled=!rows.some(canPlay);
     $('artistStatus').textContent=rows.length===1?'1 canción':rows.length+' canciones';
   }else if(window.hbConnected===false)$('artistStatus').textContent='Sin canciones disponibles sin conexión';
   if(!active.hidden){art(videoArt,current);caption.textContent='Ver video · '+current.title}
   if(cache.has(artist))renderCatalog(cache.get(artist));
 };
 return (ev,data)=>{
   if(ev==='catalog12:'+serial)renderCatalog(data);
   if(ev==='recommend'&&data?.key===artistKey&&view==='artist'&&!mounted){
     rows=unique(data.tracks||[]);random.disabled=play.disabled=!rows.some(t=>canPlay(t));
     if(rows.length)$('artistStatus').textContent=rows.length===1?'1 canción':rows.length+' canciones';
   }
 };
}
const profileEvent12=profile12();
// The original playlist actions retain their own download, edit, share and selection handlers.
function detail122(){
 const tools=document.querySelector('.playlistTools'), hero=$('playlistHero');
 const primary=document.createElement('div');primary.className='playlistPrimary122';
 const play=$('playlistPlay');
 play.append(document.createTextNode('Reproducir'));
 primary.append($('playlistShuffle'),play,$('playlistDownload'));
 hero.append(primary);
 const top=document.createElement('div');top.className='playlistNav122';
 const back=$('playlistBack');back.setAttribute('aria-label','Volver');
 top.append(back,tools);hero.before(top);
 const artistIdentity=$('hbArtistHeader77');
 const portrait=$('hbArtistPortrait');
 const photo=document.createElement('img');photo.className='portrait122';photo.alt='';
 artistIdentity.prepend(photo);
 const update=()=>{
    const src=portrait.querySelector('img')?.getAttribute('src')||
       ($('hbArtistBannerFrame76').hidden&&$('artistTracks').querySelector('img')?.getAttribute('src'));
    if(!src){photo.hidden=true;photo.removeAttribute('src');return}
    if(photo.getAttribute('src')!==src){photo.hidden=false;photo.src=src}
 };
 photo.onerror=()=>{photo.hidden=true};
 new MutationObserver(update).observe(portrait,{childList:true,subtree:true,attributes:true,attributeFilter:['src']});
 new MutationObserver(update).observe($('artistTracks'),{childList:true,subtree:true,attributes:true,attributeFilter:['src']});
 new MutationObserver(update).observe($('hbArtistBannerFrame76'),{attributes:true,attributeFilter:['hidden']});update();
 let expanded=null;
 function reset(){if(expanded)expanded.close();expanded=null}
 function attach(el,t){
   let g,offset=0,block=0;
   const btn=document.createElement('button');btn.type='button';btn.hidden=true;
   btn.className='reveal122';el.append(btn);
   el.classList.add('swipe122');
   function draw(dx,drag){
     offset=dx;
     el.classList.toggle('drag122',drag);
     el.style.setProperty('--drag122',dx+'px');
     btn.hidden=!dx;
     const action=dx>0?'A la cola':availableOffline(t)||t.url.startsWith('local:')?'Disponible':'Descargar';
     if(dx&&btn.textContent!==action)btn.textContent=action;
     btn.classList.toggle('right122',dx<0);
     btn.style.opacity=String(Math.min(1,Math.abs(dx)/94));
   }
   const state={close:()=>draw(0,false)};
   btn.onclick=e=>{
     e.stopPropagation();const right=offset>0;reset();
     if(right)enqueue122(t);
     else if(t.url.startsWith('local:')||availableOffline(t))offlineToast('Ya está en tu dispositivo');
     else if(!beginDownload(t))offlineToast('Comprueba tu conexión y la cola de descargas');
     else offlineToast('Preparando descarga')
   };
   el.addEventListener('touchstart',e=>{
     if(e.touches.length!==1||e.target===btn||el.querySelector('input[type=checkbox]')){g=null;return}
     if(expanded&&expanded!==state)reset();
     const p=e.touches[0];g={x:p.clientX,y:p.clientY,first:offset,active:false}
   },{passive:true});
   el.addEventListener('touchmove',e=>{
     if(!g)return;
     if(e.touches.length!==1){g=null;reset();return}
     const p=e.touches[0],dx=p.clientX-g.x,dy=p.clientY-g.y;
     if(!g.active){
       if(Math.abs(dy)>8&&Math.abs(dx)<=Math.abs(dy)*1.25){g=null;return}
       if(Math.abs(dx)<9)return;
       g.active=true;expanded=state
     }
     if(e.cancelable)e.preventDefault();e.stopPropagation();
     draw(Math.min(118,Math.max(-118,g.first+dx)),true)
   },{passive:false});
   el.addEventListener('touchend',e=>{
     if(!g)return;const active=g.active;g=null;
     if(!active)return;
     e.stopPropagation();block=Date.now()+380;
     if(Math.abs(offset)<47)reset();else draw(Math.sign(offset)*114,false)
   });
   el.addEventListener('touchcancel',()=>{if(g?.active)reset();g=null});
   el.addEventListener('click',e=>{
     if(e.target===btn)return;
     if(offset||Date.now()<block){e.preventDefault();e.stopImmediatePropagation();reset()}
   },true);
 }
 const originalTrack=track;
 window.hbSwipe122=true;
 track=function(t,items,tile=false){
    const el=originalTrack(t,items,tile);
    if(!tile&&(view==='playlist'||view==='artist'))attach(el,t);
    return el;
 };
 document.addEventListener('pointerdown',e=>{if(expanded&&!e.target.closest('.swipe122'))reset()},true);
 document.addEventListener('scroll',()=>{if(expanded)reset()},true)
}
detail122();

const receive=window.receive;window.receive=(ev,data)=>{
 if(String(ev).startsWith("catalog12:")){profileEvent12(ev,data);return}
 if(String(ev).startsWith('lyrics:flow6-')){
   if(ev==='lyrics:flow6-'+flowToken)N.flowLines?.(JSON.stringify({...flowInfo,raw:String(data||'').slice(0,75000)}));
   return
 }
 if(ev==='audioError'){
   lastPlaying=false;
   if(current&&savedOffline[current.url]?.localUrl&&/archivo local|audio local/i.test(String(data))&&window.hbConnected!==false){
     delete savedOffline[current.url];const failed=current;
     setTimeout(()=>{if(current===failed)start(failed)},0);return
   }
 }
 if(ev==='perfBackup'){N?.notice4?.(String(data));return}
 if(ev==='novaImport'){try{novaRestore(data);N?.notice4?.('Favoritos y listas combinados')}catch{N?.notice4?.('No se pudo importar la copia')}return}
 if(ev==='novaQueued'){dlTracks.set(data.url,data);downloadBusy.add(data.url);return}
 if(searchCleared&&['results','searchError'].includes(ev))return;
 if(ev==='downloadProgress'){const old=dlJobs.get(data.url)||{};const t=dlTracks.get(data.url)||[current,...local,...history,...favorites,...tracks,...queue,...collections.flatMap(p=>p.tracks||[])].find(t=>t?.url===data.url);if(t)dlTracks.set(data.url,t);dlJobs.set(data.url,{...old,id:data.url,title:t?.title||old.title||'Canción',artist:t?.artist||old.artist||'',state:data.state,rate:data.rate||"",bytes:data.bytes,total:data.total});if(data.state==='done'){dlJobs.delete(data.url);dlTracks.delete(data.url)}later()}
 if(ev==='recommend'&&data?.key===artistKey&&view==='artist'&&!mounted){
    data={...data,tracks:artistRows122($('artistName').textContent,Array.isArray(data.tracks)?data.tracks:[])};
 }
 receive(ev,data);
 if(ev==="recommend")profileEvent12(ev,data);
 if(['artwork','started','ready','nativeRestore75','offlineIndex'].includes(ev))publishMeta86();
 if(ev==='offlineIndex'){for(const id of dlJobs.keys())if(savedOffline[id]){dlJobs.delete(id);dlTracks.delete(id)}}
 if(ev==='progress'){if(lastPlaying!==!!data.playing){lastPlaying=!!data.playing;later()}return}
 if(ev==='playing')lastPlaying=!!data;
 if(['playing','started','recommend','results','searchError','status','artwork','localTracks','offlineIndex','ended','audioError','ready','artistPhoto','importList','importError','importProgress','network','nativeRestore75','sleepEnded','downloadsRemoved','offlineResult'].includes(ev))later()
};
new MutationObserver(()=>{if(!mounted)later()}).observe($('miniCover'),{attributes:true,attributeFilter:['src']});
if(native){
 window.addEventListener('novaProfileReady',()=>{if(preferred()&&!mounted)showNative()},{once:true});
 if(preferred()&&get('hb-profile','')){const activate=()=>{if(preferred()&&!mounted)showNative()};if($('hbIntro'))document.addEventListener('hbIntroDone85',activate,{once:true});else setTimeout(activate,0)}
}
sync()
})();