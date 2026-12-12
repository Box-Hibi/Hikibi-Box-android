(()=>{'use strict';
const group=$('futureSettings');if(!group||!N||typeof N.openNativeShell61!=='function')return;
const row=document.createElement('button');row.innerHTML='<svg><use href="#glyph-home"/></svg><span><b>Interfaz nativa</b><small>Vista previa Android · 0.61</small></span><i class="chev"></i>';group.append(row);row.onclick=()=>N.openNativeShell61(document.documentElement.dataset.theme==='light');
let open=false,scheduled=0,artistResults=[],artistName='';
const cleanTrack=t=>({url:String(t?.url||''),title:String(t?.title||''),artist:String(t?.artist||''),duration:Number(t?.duration)||0,image:String(t?.image||'').startsWith('https://')?String(t.image):''});
const compact=(a,n=80)=>(Array.isArray(a)?a:[]).filter(clean).slice(0,n).map(cleanTrack);
function mixes(){const score=new Map();const norm=t=>(t.artist||'').replace(/ - Topic$/i,'').trim();for(const t of history)if(norm(t))score.set(norm(t),(score.get(norm(t))||0)+1+Math.log2(1+(counts[t.url]||0)));for(const t of favorites)if(norm(t))score.set(norm(t),(score.get(norm(t))||0)+2);const names=[...score.keys()].sort((a,b)=>score.get(b)-score.get(a));const seeds=['Salsa para ti','Pop latino','Electrónica','Música en vivo'];const pool=unique([...Object.values(rec).flatMap(v=>v.tracks||[]),...history,...favorites]);return seeds.map((seed,i)=>{const name=names[i]||seed;const own=unique([...(rec['Porque escuchas a '+name]?.tracks||[]),...(rec['Lo mejor de '+name]?.tracks||[]),...(rec[seed]?.tracks||[]),...pool.filter(t=>norm(t)===name),...pool.slice(i*7),...pool.slice(0,i*7)]);return {name,tracks:compact(own,30)}})}
function snapshot(){if(!open)return;try{const lyr=Array.from($('lyrics').querySelectorAll('p[data-index]')).slice(0,400).map(e=>{const i=Number(e.dataset.index);return {ms:lines[i]?.ms||0,text:e.textContent,words:Array.from(e.querySelectorAll('.karaokeWord')).map(w=>({ms:Number(w.dataset.ms)||0,text:w.textContent}))}});const artists=[...new Set([...history,...favorites].map(t=>t.artist).filter(Boolean))].slice(0,40);const downloads=typeof savedOffline==='undefined'?[]:Object.values(savedOffline).map(x=>x.track).filter(Boolean);N.nativeState61(JSON.stringify({current:current?cleanTrack(current):null,queue:compact(queue,150),index,position,duration,playing:$('play').querySelector('use')?.getAttribute('href')==='#glyph-pause',shuffle,repeat,status:$('status').textContent,theme:document.documentElement.dataset.theme||'dark',searchStatus:$('searchStatus').textContent,results:compact(tracks),favorites:compact(favorites),history:compact(history),ranked:compact(ranked()),recommendations:compact(Object.values(rec).flatMap(v=>v.tracks||[])),mixes:mixes(),playlists:collections.slice(0,40).map(p=>({id:p.id,name:p.name,tracks:compact(p.tracks,100)})),downloads:compact(downloads),local:compact(local),artists,artistName,artistResults:compact(artistResults),lyrics:lyr,lyricsText:lyr.length?'':$('lyrics').textContent.slice(0,24000),crossfade:typeof get==='function'?get('hb-crossfade',true):true}));}catch(e){N.uiError('Native snapshot: '+e.message)}}
function schedule(){if(!open||scheduled)return;scheduled=setTimeout(()=>{scheduled=0;snapshot()},90)}
window.hbNativeCommand61=(action,a)=>{try{if(action==='snapshot'){open=true;snapshot();N.localTracks();return}if(action==='close'){open=false;clearTimeout(scheduled);scheduled=0;return}if(!open)return;
switch(action){
case 'search':openView('search');$('q').value=String(a||'');$('form').requestSubmit();tracks=[];break;
case 'pick':{const list=unique(Array.isArray(a?.tracks)?a.tracks:[]);const t=list.find(x=>x.url===a.url);if(t)pick(t,list);break}
case 'toggle':$('play').click();break;
case 'next':step(1);break;case 'prev':step(-1);break;
case 'seek':N.seek(Math.max(0,Number(a)||0));break;
case 'shuffle':shuffle=!shuffle;syncModes();break;case 'repeat':repeat=(repeat+1)%3;syncModes();break;
case 'favorite':if(current)favorite(current);break;
case 'lyrics':if(current)revealLyrics();break;
case 'playlistNew':if(String(a||'').trim())newList(String(a));break;
case 'playlistAdd':{const p=collections.find(x=>x.id===a);if(p&&current&&!p.tracks.some(x=>x.url===current.url)){p.tracks.push(current);persistLists()}break}
case 'playlistRemove':{const p=collections.find(x=>x.id===a?.id);if(p){p.tracks=p.tracks.filter(x=>x.url!==a.url);persistLists()}break}
case 'playlistRename':{const p=collections.find(x=>x.id===a?.id);if(p&&String(a.name||'').trim()){p.name=String(a.name).trim();persistLists()}break}
case 'playlistDelete':collections=collections.filter(x=>x.id!==a);persistLists();break;
case 'download':if(current)N.downloadTrack(JSON.stringify(current));break;
case 'downloadPlaylist':{const p=collections.find(x=>x.id===a);if(p)p.tracks.forEach(t=>{if(!availableOffline(t))N.downloadTrack(JSON.stringify(t))});break}
case 'local':N.importAudio();break;
case 'artist':artistName=String(a||'');artistResults=[];if(artistName)N.recommend('native61:artist:'+artistName,artistName);break;
case 'theme':{const theme=a==='light'?'light':'dark';document.documentElement.dataset.theme=theme;localStorage.setItem('hb-theme',theme);N.themeIcon(theme);break}
case 'sleep':setSleep(Number(a)||0);break;
case 'sleepEnd':N.sleepAtEnd();break;
case 'quality':N.audioQuality(String(a));break;
case 'updates':N.checkVersion();break;
case 'legacy':open=false;break;
}schedule();}catch(e){N.uiError('Native command '+action+': '+e.message)}};
const oldReceive=window.receive;window.receive=function(ev,d){if(ev==='recommend'&&String(d?.key||'').startsWith('native61:artist:')){if(d.key==='native61:artist:'+artistName){artistResults=unique(d.tracks||[]);schedule()}return}oldReceive(ev,d);if(ev!=='progress'&&ev!=='status'&&ev!=='playing'&&ev!=='diagnostic')schedule();};
})();