(()=>{
'use strict';
const variant=N.edition(), native=variant==='B', root=document.documentElement;
const preferred=()=>get('hb-adaptive-mode','normal')==='native';
let route='Inicio',mounted=false, refresh=0, lastMeta='', lastPlaying=false;
const modeButton=document.createElement('label');
modeButton.className='settingsSwitch';modeButton.id='hbAdaptiveMode';
modeButton.innerHTML='<svg><use href="#glyph-sparkle"/></svg><span><b>Interfaz Ahorro</b><small id="hbAdaptiveLabel"></small></span><input id="hbAdaptiveToggle" type="checkbox" role="switch">';
function updateMode(){ $('hbAdaptiveLabel').textContent=preferred()?'Kotlin nativo':'Interfaz original';$('hbAdaptiveToggle').checked=preferred();if(returnButton)returnButton.hidden=!preferred(); }
let returnButton=null;
$('hbInterfaceSetting').after(modeButton);
$('hbAdaptiveToggle').onchange=()=>{
 const next=$('hbAdaptiveToggle').checked;
 put('hb-adaptive-mode',next?'native':'normal');updateMode();
 if(next)showNative('Inicio');else legacy();
};
document.querySelector('.versionLabel').textContent='HiKibi B2 · Ahorro 0.82';
updateMode();
const observe=()=>N.perfScreen(!$('lyricsPanel').hidden||!$('immersive').hidden||(!mounted&&!$('now').hidden));
const screen=new MutationObserver(observe);
for(const id of ['now','lyricsPanel','immersive'])screen.observe($(id),{attributes:true,attributeFilter:['hidden']});
observe();
const pauseCss=document.createElement('style');
pauseCss.textContent='.perfHidden *, .perfHidden *:before,.perfHidden *:after{animation-play-state:paused!important} .perfHidden .shuffleHero img,.perfHidden #hbCoverGlow{visibility:hidden!important}.perfHidden #now,.perfHidden #lyricsPanel{scroll-behavior:auto!important}';
document.head.append(pauseCss);
function visibility(){root.classList.toggle('perfHidden',mounted||document.hidden);if(!mounted&&!document.hidden)document.dispatchEvent(new Event('perfResume'));if(document.hidden&&current&&started)saveSession()}
document.addEventListener('visibilitychange',visibility);
window.perfTrim=()=>window.perfTrimArt?.();
const row=t=>t&&({id:t.url,title:String(t.title||'').slice(0,240),artist:String(t.artist||'').slice(0,140),image:/^https:\/\//.test(t.image)?t.image.slice(0,700):'',liked:favorites.some(x=>x.url===t.url)});
function groups(){return {results:tracks,history,favorites,queue,local,top:ranked(),downloads:unique([...local.filter(t=>t.download),...Object.values(savedOffline).map(x=>x.track).filter(Boolean)]),suggested:unique(Object.values(rec).flatMap(r=>r.tracks||[]))}}
function sync(force=false){
 clearTimeout(refresh);
 if(variant!=='A'&&current){
  const meta=JSON.stringify({title:current.title,artist:current.artist,image:current.image?.startsWith('https://')?current.image:''});
  if(meta!==lastMeta){lastMeta=meta;N.perfMeta(meta)}
 }
 if(!mounted)return;
 const look=get('hb-comic',{})||{};
 const model={upcoming:row(queue[plannedNext>=0?plannedNext:index+1]),route,style:look.deck?'deck':look.on?'comic':'classic',look,online:window.hbConnected!==false,deckColor:root.style.getPropertyValue(root.dataset.theme==='light'?'--deck-day':'--deck-night'),artists:get('hb-followed-artists',[]).map(a=>typeof a==='string'?{name:a,image:''}:a).filter(a=>a?.name).slice(0,100),cacheMB:get('hb-cache-mb',512),name:get('hb-profile',''),preload:$('preloadOption').checked,listenTotal:$('listenTotal').textContent,listenToday:$('listenToday').textContent,listenWeek:$('listenWeek').textContent,playing:lastPlaying,theme:root.dataset.theme,shuffle,repeat,current:row(current),status:$('status').textContent,search:$('searchStatus').textContent,lists:collections.slice(0,100).map(p=>({name:p.name,id:p.id,count:p.tracks?.length||0})),mixes:[...document.querySelectorAll('.mixCard small')].map(x=>x.textContent)};
 for(const [k,v] of Object.entries(groups()))model[k]=v.slice(0,90).map(row);
 N.perfState(JSON.stringify(model),force);
}
function later(){clearTimeout(refresh);refresh=setTimeout(()=>sync(),100)}
function showNative(target='Inicio'){route=target;mounted=true;$('now').hidden=true;visibility();observe();sync(true)}
function legacy(){mounted=false;visibility();observe();N.perfState('',false)}
window.hbp=(cmd,arg='')=>{
 const full=()=>{legacy();$('now').hidden=false};
 if(cmd==='web'){put('hb-adaptive-mode','normal');legacy();updateMode();openView('settings');return}
 if(cmd==='preload'){$('preloadOption').checked=arg==='true';$('preloadOption').dispatchEvent(new Event('change'));sync();return}
 if(cmd==='settingsItem'){legacy();openView('settings');[...$('futureSettings').querySelectorAll('button')].find(el=>el.querySelector('b')?.textContent===arg)?.click();return}
 if(cmd==='updates'){legacy();openView('settings');$('updatesSettings').click();return}
 if(['newPlaylist','playlistImport','importAudio'].includes(cmd)){legacy();openView('library');if(cmd==='importAudio')$('settingsImport').click();else $(cmd).click();return}
 if(cmd==='favoriteTrack'){const [key,id]=JSON.parse(arg);const t=(groups()[key]||[]).find(x=>x.url===id);if(t){favorite(t);sync()}return}
 if(cmd==='artistName'){legacy();artistPage(arg);return}
 if(cmd==='skin'){window.selectC2(arg);sync();return}
 if(cmd==='theme'){$('theme').click();sync();return}
 if(cmd==='customize'){legacy();openView('settings');$('hbInterfaceSetting').click();return}
 if(['bell','account'].includes(cmd)){legacy();openView('home');$(cmd).click();return}
 if(cmd==='artist'){legacy();$('artist').click();return}
 if(cmd==='audio'){full();[...$('hbPlayerTools79').children].find(el=>/Hibi Audio|Gibi Audio/i.test(el.textContent))?.click();return}
 if(['settings','artists','social','library','search','home'].includes(cmd)){legacy();openView(cmd);return}
 if(cmd==='playlist'){const p=collections.find(x=>x.id===arg);if(p){legacy();openView('library');openPlaylist(p)}return}
 if(cmd==='find'){tracks=[];$('q').value=arg;$('form').requestSubmit()}
 if(cmd==='select'){const [key,id]=JSON.parse(arg);const items=groups()[key]||[];const t=items.find(x=>x.url===id);if(t&&canPlay(t))pick(t,items);else status('No disponible sin conexión')}
 if(cmd==='mix'||cmd==='random'){openView('home');if(cmd==='mix')document.querySelectorAll('.mixCard')[Number(arg)]?.click();else $('random').click();if(view==='search'){showNative('Buscar');return}if(current&&started){showNative('Reproductor');return}}
 
 if(cmd==='seek')N.seek(Math.max(0,Number(arg)||0));
 if(['play','like','shuffle','prev','next','repeat'].includes(cmd))$(cmd).click();
 if(['lyricsHint','fullAction','more','downloadAction','queueAction','sleepAction'].includes(cmd)){if(!current&&cmd!=='sleepAction')return;full();$(cmd).click();return}
 if(mounted)$('now').hidden=true;
 later()
};
const original=start;start=function(t){const r=original(t);if(mounted)$('now').hidden=true;later();return r};
const receive=window.receive;window.receive=(ev,data)=>{
 if(ev==='perfBackup'){return}
 receive(ev,data);
 if(ev==='progress'){if(lastPlaying!==!!data.playing){lastPlaying=!!data.playing;later()}return}
 if(ev==='playing')lastPlaying=!!data;
 if(['playing','started','recommend','results','searchError','status','artwork','localTracks','offlineIndex','ended','audioError','ready','artistPhoto'].includes(ev))later()
};
new MutationObserver(later).observe($('miniCover'),{attributes:true,attributeFilter:['src']});
if(native){
 const views={home:'Inicio',search:'Buscar',library:'Biblioteca',settings:'Ajustes'};
 document.querySelector('nav').addEventListener('click',e=>{
   const tab=e.target.closest('[data-view]')?.dataset.view;
   if(preferred()&&!mounted&&views[tab]){
     e.preventDefault();e.stopImmediatePropagation();openView(tab);showNative(views[tab])
   }
 },true);
 returnButton=document.createElement('button');returnButton.textContent='←';returnButton.title='Volver a interfaz de ahorro';returnButton.setAttribute('aria-label','Volver a interfaz de ahorro');returnButton.className='round';returnButton.onclick=()=>showNative(views[view]||'Inicio');document.querySelector('.headerActions').prepend(returnButton);updateMode();
 $('close').addEventListener('click',()=>{if(preferred()&&!mounted)showNative(views[view]||'Inicio')});
 $('mini').addEventListener('click',e=>{if(preferred()&&!mounted&&!e.target.closest('#miniPlay,#miniNext')){e.stopImmediatePropagation();showNative('Reproductor')}},true);
 let viaLyrics=false;
 const overlay=new MutationObserver(()=>{
   if(mounted||!preferred()){viaLyrics=false;return}
   if(!$('lyricsPanel').hidden||!$('immersive').hidden){viaLyrics=true;return}
   if(viaLyrics){viaLyrics=false;if(!$('now').hidden&&current)showNative('Reproductor')}
 });
 for(const id of ['lyricsPanel','immersive'])overlay.observe($(id),{attributes:true,attributeFilter:['hidden']});
 if(preferred()&&get('hb-profile',''))setTimeout(()=>{if(preferred())showNative()},650);
}
sync()
})();