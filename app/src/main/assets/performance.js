(()=>{
'use strict';
const variant=N.edition(), native=variant==='B', root=document.documentElement;
const novaPrefs=Object.assign({corner8:0,blur8:32,font8:17,preset7:null,hero6:true,quick6:true,radio6:true,round6:24,inline6:true,intro:true,playerSkin:"",skin:"ahorro",amoled:false,dynamic:true,haptic:true,wave:false,opacity:100,font:'sans-serif',quality:1080},get('nova-ui',{}));
const skins7=['classic','comic','ahorro','flow'];
if(!novaPrefs.seven||!skins7.includes(novaPrefs.skin)){
 novaPrefs.seven=true;novaPrefs.skin='classic';novaPrefs.playerSkin='';
 put('nova-ui',novaPrefs);window.selectC2('ahorro')
}
if(novaPrefs.playerSkin==='flow'){novaPrefs.playerSkin='classic';put('nova-ui',novaPrefs)}
function applyNova(){
 root.dataset.nova=novaPrefs.skin;
 const font=['sans-serif','serif','monospace'].includes(novaPrefs.font)?novaPrefs.font:'sans-serif';
 root.style.setProperty('--nova-face',font);
 root.style.setProperty('--nova-alpha',String(Math.max(.25,Math.min(1,novaPrefs.opacity/100))));
 N?.videoQuality4?.(novaPrefs.quality);N?.waveEnabled41?.(novaPrefs.wave||(novaPrefs.playerSkin||novaPrefs.skin)==="studio"||novaPrefs.playerSkin==="sleeve");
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
 for(const k of ['intro','amoled','dynamic','wave','haptic'])if(typeof data.prefs?.[k]==='boolean')novaPrefs[k]=data.prefs[k];
 if(['sans-serif','monospace','serif'].includes(data.prefs?.font))novaPrefs.font=data.prefs.font;
 if([360,480,720,1080].includes(data.prefs?.quality))novaPrefs.quality=data.prefs.quality;
 if(data.prefs?.opacity>=25&&data.prefs.opacity<=100)novaPrefs.opacity=Number(data.prefs.opacity);
 put('nova-ui',novaPrefs);applyNova();sync();
}

let shared=false,comicPlayer9=false,showStyles9=false;const preferred=()=>shared||get('hb-comic',{}).ahorro===true;
let route='Inicio',mounted=false,refresh=0,lastMeta='',lastPlaying=false,scope=null;
const dlJobs=new Map(),dlTracks=new Map(),coverRefs=new Map();let coverIds=new Map(),nextCoverIds=new Map(),coverSeq=0,lastRaw='',mixSignature='',mixLabels=[];let searchCleared=false;
window.hbCover86=id=>coverRefs.get(id)||'';
function imageRef(src){if(typeof src!=='string')return '';if(/^https:\/\//.test(src))return src;if(!/^data:image\/(jpeg|png|webp);base64,/.test(src)||src.length>5500000)return '';let id=nextCoverIds.get(src)||coverIds.get(src);if(!id)id='hbcover:'+ ++coverSeq;nextCoverIds.set(src,id);coverRefs.set(id,src);return id}
function trackImage(t){return imageRef(savedOffline[t?.url]?.track?.cachedImage||t?.cachedImage||t?.image||'')||imageRef(t?.image||'')}
function mixInfo(){const sig=JSON.stringify([history.map(t=>[t.url,counts[t.url]||0]),favorites.map(t=>t.url),Object.entries(rec).map(([k,v])=>[k,v?.at])]);if(sig!==mixSignature){mixSignature=sig;mixLabels=planMixes86().map(x=>({name:x.name,count:x.items.length}))}return mixLabels}
window.hbImportChanged86=()=>later();
window.hbUiDormant=()=>mounted;
document.querySelector('.versionLabel').textContent='HiKibi Nova 11';
const observe=()=>N.perfScreen(!$('lyricsPanel').hidden||!$('immersive').hidden||(!mounted&&!$('now').hidden));
const screen=new MutationObserver(observe);
for(const id of ['now','lyricsPanel','immersive'])screen.observe($(id),{attributes:true,attributeFilter:['hidden']});
observe();
const pauseCss=document.createElement('style');
pauseCss.textContent='.perfHidden *, .perfHidden *:before,.perfHidden *:after{animation-play-state:paused!important} .perfHidden .shuffleHero img,.perfHidden #hbCoverGlow{visibility:hidden!important}.perfHidden #now,.perfHidden #lyricsPanel{scroll-behavior:auto!important}';
pauseCss.textContent+=`
:root[data-nova]{--n10-r:24px;--n10-s:#20212a;--n10-b:1px solid #ffffff20;--n10-ink:#ffd5bf}
:root[data-nova="comic"]{--n10-r:17px;--n10-s:#301e40;--n10-b:2px solid #ffd352;--n10-ink:#ffd352}
:root[data-nova="ahorro"]{--n10-r:16px;--n10-s:#19191c;--n10-b:none;--n10-ink:#dfdfed}
:root[data-nova="flow"]{--n10-r:30px;--n10-s:#221c3c;--n10-b:1px solid #c2adff44;--n10-ink:#c4afff}
html[data-nova] :is(#playlistHero,.settingsGroup,.playlistTools,.libraryTools,.track,.hbLyricsSize58,#queuePanel .track){background:var(--n10-s)!important;border:var(--n10-b)!important;border-radius:var(--n10-r)!important;margin-block:6px}
html[data-nova] :is(.track img,.tile img,#playlistCover,#miniCover,#lyArt){object-fit:cover!important;background:#22232a;border-radius:18%!important}
html[data-nova] :is(.playlistTools,.libraryTools){flex-wrap:wrap;padding:9px}
html[data-nova] :is(#playlistView,#libraryView,#artistView,#lyricsPanel,#queuePanel) :is(button,input:not([type=range])){border-radius:30px!important}
html[data-nova="classic"] :is(.playlistTools,#playlistHero,.settingsGroup){background:linear-gradient(135deg,#34343bd9,#131318ed)!important;box-shadow:inset 0 1px #ffffff20}
html[data-nova="classic"] #lyrics>*{transition:opacity .38s,transform .44s,color .4s;transform-origin:left center}
html[data-nova="classic"] #lyrics :is(.active,.current){color:var(--n10-ink);transform:translateX(5px)}
html[data-nova="flow"] :is(#playlistHero,#artistView h1,#lyrics){text-align:center}
html[data-nova="comic"] :is(.track,.settingsGroup){box-shadow:3px 3px #10091b}
html[data-nova="ahorro"] :is(.track,.tile,#lyrics>*,.playlistTools,#playlistHero){box-shadow:none!important;transition:none!important;backdrop-filter:none!important;animation:none!important}
@media(min-width:720px){html[data-nova] :is(#playlistView,#artistView,#libraryView,#queueTracks){max-width:1080px;margin-inline:auto}html[data-nova] #playlistCover{max-width:260px}}
@media(prefers-reduced-motion:no-preference){html[data-nova]:not([data-nova="ahorro"]) :is(#playlistView,#artistView,#libraryView,#lyricsPanel,#queuePanel):not([hidden]){animation:n10enter .34s ease-out}}
@keyframes n10enter{from{opacity:0;translate:0 22px}to{opacity:1;translate:0 0}}
`;
pauseCss.textContent+=`
html[data-nova] #toast{max-width:min(90vw,440px);border:1px solid #ffffff2b!important;background:#211f25f5!important;color:#fff!important;border-radius:28px!important;padding:14px 20px!important;box-shadow:0 8px 36px #0005;font-size:14px;line-height:1.35}
html[data-nova] :is(#editDialog,#offlineBody,#queuePanel) :is(.secondary,.primary,button){border-radius:26px!important}
html[data-nova] :is(#playlistHero,#artistView,#libraryView) img{object-fit:cover}
html[data-nova] :is(#playlistHero,.playlistTools,.libraryTools){gap:12px}
html[data-nova="classic"] #lyricsPanel #lyrics p{letter-spacing:-.025em;line-height:1.24;transform-origin:left center;transition:opacity .4s,color .4s,transform .48s cubic-bezier(.2,.8,.2,1)}
html[data-nova="classic"] #lyricsPanel #lyrics p.current{color:#fff4e9;transform:translateX(4px)}
html[data-nova="flow"] #lyricsPanel #lyrics p{text-align:center;line-height:1.35}
html[data-nova="comic"] #lyricsPanel #lyrics p.current{text-shadow:2px 3px #401439;color:#ffda69}
html[data-nova="comic"] :is(.track,.tile,.settingsGroup) img{border-radius:16px!important}
html[data-nova="comic"] #playlistHero{background:linear-gradient(115deg,#532548,#291843)!important}
html[data-nova="flow"] #playlistHero{background:radial-gradient(ellipse at 10% 0,#583775,#201828)!important}
html[data-nova="ahorro"] #lyricsPanel #lyrics p{transition:none!important;text-shadow:none!important}
html[data-nova] #lyricsPanel #lyArt{aspect-ratio:1;object-fit:cover}
html[data-nova] .track .info{min-width:0}
html[data-nova] #queueTracks h3{letter-spacing:.03em;color:var(--n10-ink)}
@media(prefers-reduced-motion:reduce){html[data-nova] #lyricsPanel #lyrics p{transition:none!important}}
`;
document.head.append(pauseCss);
function visibility(){root.classList.toggle('perfHidden',mounted||document.hidden);if(mounted){window.hbSuspendLanguage84?.();window.hbSuspendArt84?.();window.hbSuspendMotion84?.();window.hbSuspendTitles86?.();window.hbSuspendDownloadPaint86?.();for(const a of document.getAnimations())a.cancel();}if(!mounted&&!document.hidden){window.hbResumeLanguage84?.();window.hbResumeTitles86?.();window.hbResumeDownloadPaint86?.();document.dispatchEvent(new Event('perfResume'))}if(document.hidden&&current&&started)saveSession()}
document.addEventListener('visibilitychange',visibility);
window.perfTrim=()=>window.perfTrimArt?.();
let liked86=new Set();const row=t=>t&&({id:t.url,title:String(t.title||'').slice(0,240),artist:String(t.artist||'').slice(0,140),image:trackImage(t),liked:liked86.has(t.url),saved:availableOffline(t)});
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
 return {...shelves,results:tracks,history,favorites,queue,upNext:queue.slice(index+1),local,top:ranked(),downloads:novaDownloads(local,savedOffline),suggested:unique(Object.values(rec).filter(r=>r&&Date.now()-r.at<86400000).flatMap(r=>r.tracks||[]))}}
let flowId='',flowToken=0,flowInfo={};
function flowTrack(t){
 if(flowId===t.url)return;
 if(!['classic','flow'].includes(novaPrefs.skin)&&!N.overlayEnabled6?.()){flowId=null;flowToken++;return}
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
 const look=get('hb-comic',{})||{};coverRefs.clear();nextCoverIds=new Map();liked86=new Set(favorites.map(t=>t.url));
 const model={shared,comicPlayer9,showStyles9,nova:novaPrefs,upcoming:row(queue[plannedNext>=0?plannedNext:index+1]),route,playFailure:audioFailed,style:look.ahorro?novaPrefs.skin:look.deck?'deck':look.on?'comic':'classic',look,online:window.hbConnected!==false,deckColor:root.style.getPropertyValue(root.dataset.theme==='light'?'--deck-day':'--deck-night'),artists:get('hb-followed-artists',[]).map(a=>typeof a==='string'?{name:a,image:''}:a).filter(a=>a?.name).slice(0,100),audio:get('hb-eq',{}),language:get('hb-language52','es'),words:window.hbNativeWords84?.()||{},importState:window.hbImportState86?.()||{},jobs:[...dlJobs.values()].filter(d=>d.state!=='done'&&!savedOffline[d.id]).map(d=>({...d,image:trackImage(dlTracks.get(d.id))})),lyricsAuto:get('hb-lyrics-auto85',false),lyricsTarget:get('hb-lyrics-target85','es'),lyricsSize:get('hb-lyrics-size58',125),lyricsWord:get('hb-lyrics-word58',true),lyricsSmooth:get('hb-lyrics-smooth58',true),lyricsAdjust:window.novaOffset?.()||0,sleepMode,sleepUntil,cacheMB:get('hb-cache-mb',512),name:get('hb-profile',''),preload:$('preloadOption').checked,listenTotal:$('listenTotal').textContent,listenToday:$('listenToday').textContent,listenWeek:$('listenWeek').textContent,playing:lastPlaying,theme:root.dataset.theme,shuffle,repeat,current:row(current),status:$('status').textContent,search:$('searchStatus').textContent,lists:[{name:'Mis favoritas',id:'fav',count:favorites.length},...collections.filter(p=>p.id!=='fav').map(p=>({name:p.name,id:p.id,count:p.tracks?.length||0,image:imageRef(p.cover)||trackImage(p.tracks?.[0])}))],mixes:mixInfo()};
 for(const [k,v] of Object.entries(groups()))model[k]=v.map(row);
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
function setting5(title,fn){
 const b=document.createElement('button');
 b.innerHTML='<svg><use href="#glyph-sparkle"/></svg><span><b>'+title+'</b><small></small></span><i class="chev"></i>';
 b.onclick=fn;$('hbInterfaceSetting').after(b);return b
}
const intro5=setting5('Animación de inicio',()=>{window.hbp('nova',JSON.stringify(['intro',!novaPrefs.intro]));refreshIntro()});
function refreshIntro(){intro5.setAttribute('role','switch');intro5.setAttribute('aria-checked',String(novaPrefs.intro));intro5.querySelector('small').textContent=novaPrefs.intro?'Activada':'Desactivada'}
refreshIntro();
setting5('Todos los ajustes',()=>{shared=true;showNative('Ajustes')});
window.hbStyleChanged=mode=>{if(mode==='ahorro')showNative('Ajustes')};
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
function nativeComic9(styles){
 if(!current||mounted||shared||scope||!get('hb-comic',{}).on)return;
 shared=true;comicPlayer9=true;showStyles9=styles;showNative("Reproductor");showStyles9=false
}
const comicNow9=$('now');
new MutationObserver(()=>{
 if(!comicNow9.hidden&&novaPrefs.playerSkin)nativeComic9(false)
}).observe(comicNow9,{attributes:true,attributeFilter:['hidden']});
let press9=0;
function stopPress9(){clearTimeout(press9);press9=0}
comicNow9.addEventListener("pointerdown",event=>{
 stopPress9();
 if(mounted||shared||scope||event.target.closest("button,input,select,a")||!get("hb-comic",{}).on)return;
 const x=event.clientX,y=event.clientY;
 const move=e=>{if(Math.hypot(e.clientX-x,e.clientY-y)>12)stopPress9()};
 comicNow9.onpointermove=move;
 press9=setTimeout(()=>{if(!comicNow9.hidden)nativeComic9(true)},500)
},{passive:true});
for(const event of ["pointerup","pointercancel","lostpointercapture"])comicNow9.addEventListener(event,stopPress9);
const originalView=openView;
openView=function(v){
 if(v==='settings'&&!scope&&!mounted&&get('hb-comic',{}).on){shared=true;showNative('Ajustes');return}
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
 if(cmd==='player8'){
   const change=JSON.parse(arg);
   if(!['classic','vinyl','flow','clock','wheel','sleeve','ahorro'].includes(change.playerSkin))return;
   for(const k of ['playerSkin','corner8','blur8','font8','inline6'])if(k in change)novaPrefs[k]=change[k];
   put('nova-ui',novaPrefs);applyNova();sync();return
 }
 if(cmd==='mix8'){
   const batch=mixPool8(groups(),current,canPlay);
   if(batch.length){window.hbRadio10(batch[0],batch);showNative('Reproductor')}
   else{if(window.hbConnected!==false)recommend();N?.notice4?.('Aún no hay recomendaciones disponibles. Prueba de nuevo en unos segundos.')}
   return
 }
 if(cmd==='requestLines6'){flowId='';if(current)flowTrack(current);return}
 if(cmd==='export4'){N?.exportPerf(JSON.stringify(novaCopy()));return}
 if(cmd==='import4'){N?.import4();return}
 if(cmd==='nova'){const [key,val]=JSON.parse(arg);if(Object.prototype.hasOwnProperty.call(novaPrefs,key)){novaPrefs[key]=val;put('nova-ui',novaPrefs);applyNova();sync()}return}
 if(cmd==='route'){route=arg;if(arg==='Inicio'||arg==='Coleccion:suggested'){openView('home');if(window.hbConnected!==false)recommend()}return}
 if(cmd==='returnLegacy'){
   shared=false;comicPlayer9=false;legacy();
   if(current)for(const id of ['cover','miniCover','immersiveArt','lyArt'])art($(id),current);
   openView('home');refreshIntro();return
 }
 if(cmd==='skin'){const modern=['flow','ahorro','classic'].includes(arg);
 if(!skins7.includes(arg))return;
 shared=false;comicPlayer9=false;novaPrefs.skin=arg;novaPrefs.playerSkin='';put('nova-ui',novaPrefs);applyNova();
 window.selectC2(modern?'ahorro':arg);
 if(modern){showNative('Inicio')}else{scope=null;scopeWatcher.disconnect();root.classList.remove('hbAhorroScope','hbAhorroPage','hbAccountScope');legacy();refreshIntro();if(current)for(const id of ['cover','miniCover','immersiveArt','lyArt'])art($(id),current);openView('home')}return}
 if(cmd==='preload'){$('preloadOption').checked=arg==='true';$('preloadOption').dispatchEvent(new Event('change'));sync();return}
 if(cmd==='comicPalette9'){scoped(from,()=>$('hbInterfaceSetting').click());return}
 if(cmd==='audio9'){shared=true;showNative('Audio');return}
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
 if(cmd==='settingsItem'){scoped(from,()=>{openView('settings');[...$('futureSettings').querySelectorAll('button')].find(el=>el.querySelector('b')?.textContent===arg)?.click();if(!panels().length&&scope){scope.detail=true;root.classList.add('hbAhorroPage')}});return}
 if(cmd==='updates'){scoped(from,()=>{openView('settings');$('updatesSettings').click()});return}
 if(cmd==='newPlaylist'){
   const [name,withSong]=JSON.parse(arg);if(name.trim()){const p=newList(name.trim());if(withSong&&current&&!p.tracks.some(t=>t.url===current.url)){p.tracks.push(current);persistLists();status('Añadida a '+p.name)}sync()}return
 }
 if(cmd==='addToPlaylist'){
   if(!current)return;if(arg==='fav'){if(!favorites.some(t=>t.url===current.url))favorite(current);sync();return}const p=collections.find(x=>x.id===arg);if(p&&!p.tracks.some(t=>t.url===current.url)){p.tracks.push(current);persistLists();status('Añadida a '+p.name);sync()}return
 }
 if(cmd==='playlistImport'){scoped(from,()=>{$('playlistImport').click()});return}
 if(cmd==='favoriteTrack'){const [key,id]=JSON.parse(arg);const t=(groups()[key]||[]).find(x=>x.url===id);if(t){favorite(t);sync()}return}
 if(cmd==='artistName'){scoped(from,()=>artistPage(arg),true);return}
 if(cmd==='artist'){scoped(from,()=>$('artist').click(),true);return}
 if(cmd==='account'||cmd==='bell'){scoped(from,()=>$(cmd).click(),false,cmd==='account');return}
 if(['settings','artists','social','library','search','home'].includes(cmd)){scoped(from,()=>openView(cmd),true);return}
 if(cmd==='playlist'){const p=arg==='fav'?{id:'fav',name:'Mis favoritas',tracks:favorites}:collections.find(x=>x.id===arg);if(p)scoped(from,()=>openPlaylist(p),true);return}
 if(cmd==='find'){searchCleared=false;tracks=[];$('q').value=arg;$('form').requestSubmit()}
 if(cmd==='select'){const [key,id]=JSON.parse(arg);const items=groups()[key]||[];const t=items.find(x=>x.url===id);if(t&&canPlay(t)){if(['suggested','history','top','results'].includes(key)||key.startsWith('radio10:')){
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
const receive=window.receive;window.receive=(ev,data)=>{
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
 receive(ev,data);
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