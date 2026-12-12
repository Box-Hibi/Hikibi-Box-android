(()=>{'use strict';if(!N?.nativeLibrary)return;
const minimal=t=>({url:t.url,title:t.title,artist:t.artist||''});
function open(){N.nativeLibrary(JSON.stringify({favorites:favorites.map(minimal),history:history.map(minimal),downloads:local.filter(t=>t.download).map(minimal),playlists:collections.map(p=>({id:p.id,name:p.name,tracks:p.tracks.map(minimal)}))}),document.documentElement.dataset.theme!=="light")}
const b=document.createElement('button');b.className='secondary';b.textContent='Biblioteca nativa';b.onclick=open;$('libraryView').querySelector('h1').after(b);
const prev=window.receive;window.receive=(ev,d)=>{if(ev!=='nativeLibraryAction')return prev(ev,d);
if(d.kind==='create'){ $('newPlaylist').click();return }
const p=d.id==='fav'?{id:'fav',name:'Mis favoritas',tracks:favorites}:d.id==='hist'?{id:'hist',tracks:history}:d.id==='downloads'?{id:'downloads',tracks:local.filter(t=>t.download)}:collections.find(x=>x.id===d.id);
if(!p)return;if(d.kind==='manage'){if(d.id==='hist'||d.id==='downloads'){$(d.id).click()}else openPlaylist(p);return}
const list=p.tracks.filter(t=>typeof canPlay!=='function'||canPlay(t));if(!list.length)return;
if(d.kind==='shuffle'){shuffle=true;syncModes();pick(list[Math.floor(Math.random()*list.length)],list)}
else if(d.kind==='play'){const t=list.find(x=>x.url===d.url);if(t)pick(t,list)}
};})();