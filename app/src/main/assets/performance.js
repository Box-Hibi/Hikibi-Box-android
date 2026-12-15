(()=>{
'use strict';
const variant=N.edition(), native=variant==='C', root=document.documentElement;
let mounted=false, refresh=0, lastMeta='', lastPlaying=false;
const opts=$('settingsView'), group=document.createElement('div');
group.className='settingsGroup';
const make=(label,fn)=>{const el=document.createElement('button');el.type='button';el.textContent=label;el.onclick=fn;group.append(el)};
const header=document.createElement('h3');header.textContent='Performance '+variant+' · Prueba independiente';
// The B-based adaptive experiment must not expose test-only backup controls.
if (variant !== 'B') opts.querySelector('.settingsHead').after(header,group);
document.querySelector('.versionLabel').textContent='HiKibi Performance '+variant+' · 0.80';
const input=document.createElement('input');input.type='file';input.accept='application/json';input.hidden=true;group.append(input);
const portable=t=>t&&typeof t.url==='string'&&/^https:\/\/(?:www\.|music\.|m\.)?(?:youtube\.com|youtu\.be)\//i.test(t.url)&&t.url.length<=400&&typeof t.title==='string';
const cleanList=a=>unique((Array.isArray(a)?a:[]).filter(portable).map(t=>({title:t.title.slice(0,220),artist:String(t.artist||'').slice(0,180),duration:Math.max(0,Number(t.duration)||0),url:t.url,image:/^https:\/\/([a-z0-9-]+\.)*(ytimg\.com|googleusercontent\.com|ggpht\.com)\//i.test(t.image)?String(t.image).slice(0,1000):''})));
function backup(){
 const data={format:'HiKibi1',name:get('hb-profile',''),theme:root.dataset.theme,look:get('hb-comic',{}),favorites:cleanList(favorites),lists:collections.map(p=>({name:p.name,tracks:cleanList(p.tracks)}))};
 const json=JSON.stringify(data);
 if(json.length>4000000)return offlineToast('La copia supera el límite de exportación');
 N.exportPerf(json);
}
input.onchange=async()=>{
 const f=input.files[0];input.value='';if(!f)return;
 try{
  if(f.size>16000000)throw Error();
  const obj=JSON.parse(await f.text());
  if(obj.format!=='HiKibi1'||!Array.isArray(obj.lists)||!Array.isArray(obj.favorites))throw Error();
  const merged=unique([...favorites,...cleanList(obj.favorites)]);
  const added=obj.lists.flatMap(p=>{const name=String(p.name||'').trim().slice(0,100);if(!name)return [];
    const items=cleanList(p.tracks);
    if(collections.some(x=>x.name===name&&x.tracks.length===items.length&&x.tracks.every((t,i)=>t.url===items[i].url)))return [];
    return [{name,tracks:items,desc:'',id:'copy-'+Date.now().toString(36)+Math.random().toString(36).slice(2)}]});
  if(JSON.stringify([...collections,...added]).length>7900000||JSON.stringify(merged).length>7900000)throw Error();
  const b=document.createElement('button');b.textContent='Añadir '+added.length+' listas y '+(merged.length-favorites.length)+' favoritas y aplicar apariencia';group.querySelector('.perfConfirm')?.remove();b.className='perfConfirm';
  b.onclick=()=>{favorites=unique([...favorites,...merged]);put('favorites',favorites);collections.push(...added);persistLists();
   const look=obj.look||{};put('hb-comic',{deck:look.deck===true,on:look.deck!==true&&look.on===true,tint:Math.max(0,Math.min(5,parseInt(look.tint)||0)),pal:Math.max(0,Math.min(7,parseInt(look.pal)||0)),...(Array.isArray(look.c)&&look.c.length===3&&look.c.every(x=>/^#[a-f0-9]{6}$/i.test(x))?{c:look.c}:{})});
   if(['dark','light'].includes(obj.theme))localStorage.setItem('hb-theme',obj.theme);
   b.remove();renderHome();offlineToast('Copia importada. La apariencia se aplicará al reiniciar.')};group.append(b);
 }catch{offlineToast('Copia no válida. Usa un archivo de HiKibi Performance.')}
};
if(native)make('Abrir interfaz Kotlin · Compose',()=>{put('perf-enabled',true);showNative()});
make('Importar copia de Performance',()=>input.click());make('Exportar listas, favoritas y apariencia',backup);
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
function groups(){return {results:tracks,history,favorites,queue,local,downloads:Object.values(savedOffline).map(x=>x.track).filter(Boolean),suggested:unique(Object.values(rec).flatMap(r=>r.tracks||[]))}}
function sync(force=false){
 clearTimeout(refresh);
 if(variant!=='A'&&current){
  const meta=JSON.stringify({title:current.title,artist:current.artist,image:current.image?.startsWith('https://')?current.image:''});
  if(meta!==lastMeta){lastMeta=meta;N.perfMeta(meta)}
 }
 if(!mounted)return;
 const model={name:get('hb-profile',''),playing:lastPlaying,theme:root.dataset.theme,shuffle,repeat,current:row(current),status:$('status').textContent,search:$('searchStatus').textContent,lists:collections.slice(0,100).map(p=>({name:p.name,id:p.id})),mixes:[...document.querySelectorAll('.mixCard small')].map(x=>x.textContent)};
 for(const [k,v] of Object.entries(groups()))model[k]=v.slice(0,90).map(row);
 N.perfState(JSON.stringify(model),force);
}
function later(){clearTimeout(refresh);refresh=setTimeout(()=>sync(),100)}
function showNative(){mounted=true;$('now').hidden=true;visibility();observe();sync(true)}
function legacy(){mounted=false;visibility();observe();N.perfState('',false)}
window.hbp=(cmd,arg='')=>{
 const full=()=>{legacy();$('now').hidden=false};
 if(cmd==='web'){legacy();put('perf-enabled',false);openView('home');return}
 if(['settings','artists','social','library','search','home'].includes(cmd)){legacy();openView(cmd);return}
 if(cmd==='playlist'){const p=collections.find(x=>x.id===arg);if(p){legacy();openView('library');openPlaylist(p)}return}
 if(cmd==='find'){tracks=[];$('q').value=arg;$('form').requestSubmit()}
 if(cmd==='select'){const [key,id]=JSON.parse(arg);const items=groups()[key]||[];const t=items.find(x=>x.url===id);if(t&&canPlay(t))pick(t,items);else offlineToast('No disponible sin conexión')}
 if(cmd==='mix'){document.querySelectorAll('.mixCard')[Number(arg)]?.click();if(view==='search')legacy()}
 if(cmd==='random')$('random').click();
 if(cmd==='seek')N.seek(Math.max(0,Number(arg)||0));
 if(['play','like','shuffle','prev','next','repeat'].includes(cmd))$(cmd).click();
 if(['lyricsHint','fullAction','more','downloadAction','queueAction','sleepAction'].includes(cmd)){full();$(cmd).click();return}
 if(mounted)$('now').hidden=true;
 later()
};
const original=start;start=function(t){const r=original(t);if(mounted)$('now').hidden=true;later();return r};
const receive=window.receive;window.receive=(ev,data)=>{
 if(ev==='perfBackup'){offlineToast(data);return}
 receive(ev,data);
 if(ev==='progress'){if(lastPlaying!==!!data.playing){lastPlaying=!!data.playing;later()}return}
 if(ev==='playing')lastPlaying=!!data;
 if(['playing','started','recommend','results','searchError','status','artwork','localTracks','offlineIndex','ended','audioError','ready'].includes(ev))later()
};
new MutationObserver(later).observe($('miniCover'),{attributes:true,attributeFilter:['src']});
if(native){
 const launch=document.createElement('button');launch.textContent='C';launch.title='Abrir Compose';launch.setAttribute('aria-label','Abrir Compose');launch.className='round';launch.onclick=()=>{put('perf-enabled',true);showNative()};document.querySelector('.headerActions').prepend(launch);
 if(get('perf-enabled',true)&&get('hb-profile',''))setTimeout(showNative,600);
 else if(!get('hb-profile','')){const done=()=>{if(get('hb-profile','')){document.removeEventListener('click',done);setTimeout(showNative,700)}};document.addEventListener('click',done)}
}
sync()
})();