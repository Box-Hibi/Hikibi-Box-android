(()=>{
let busy=false,source='',lastProgress=0,notice86='',noticeTimer86=0;
function publishImport86(notice=''){notice86=notice;clearTimeout(noticeTimer86);window.hbImportChanged86?.();if(notice)noticeTimer86=setTimeout(()=>{notice86='';window.hbImportChanged86?.()},6000)}
const panel=document.createElement('div');panel.id='hbImportProgress';panel.hidden=true;const label=document.createElement('span'),progress=document.createElement('progress');panel.append(label,progress);$('libraryTools')?.after(panel);if(!panel.isConnected)$('collectionGrid').before(panel);
window.hbImportState86=()=>({active:busy,processed:lastProgress,total:Number(progress.getAttribute('max'))||0,notice:notice86});
function key(link){try{const u=new URL(link);if(u.hostname.includes('youtube.com'))return 'youtube:'+u.searchParams.get('list');if(u.hostname==='open.spotify.com')return 'spotify:'+u.pathname.split('/').filter(Boolean).pop();if(u.hostname.endsWith('deezer.com'))return 'deezer:'+u.pathname.split('/').filter(Boolean).pop()}catch{}return link}
$('playlistImport').onclick=()=>{if(busy){offlineToast('Ya hay una importación en curso');return}
const body=settingPanel('Importar por enlace');
const form=document.createElement('form');form.className='hbImportForm';form.innerHTML='<div class="hbImportBrands"><div><img src="https://cdn.simpleicons.org/youtubemusic/FF0000" alt=""><span>YouTube Music</span></div><div><img src="https://cdn.simpleicons.org/spotify/1ED760" alt=""><span>Spotify</span></div><div><img src="https://cdn.simpleicons.org/deezer/A238FF" alt=""><span>Deezer</span></div></div><label for="hbImportUrl">Enlace de la playlist</label><input id="hbImportUrl" type="url" placeholder="Pega el enlace aquí" required autocomplete="off" autocapitalize="off" spellcheck="false"><button type="submit" class="primary">Importar playlist</button><small>La playlist aparecerá en tu biblioteca al terminar.</small>';
// Keep import choices legible when the CDN is unavailable.
for(const [i,icon] of [...form.querySelectorAll('.hbImportBrands img')].entries()){
 const fallback=()=>{
   const tag=document.createElement('b');
   tag.className='service12';
   tag.textContent=['YT','S','D'][i];
   tag.style.color=['#ff969e','#83edaf','#d1a2ff'][i];
   icon.replaceWith(tag)
 };
 icon.addEventListener('error',fallback,{once:true});
 if(icon.complete&&!icon.naturalWidth)fallback()
}
body.append(form);
form.onsubmit=e=>{e.preventDefault();if(busy)return;const link=form.querySelector('input').value.trim();if(!link)return;let url;try{url=new URL(link)}catch{offlineToast('Enlace inválido');return}if(url.protocol!=='https:'){offlineToast('Usa un enlace HTTPS');return}source=key(link);if(collections.some(p=>p.sourceId===source)){offlineToast('Esta playlist ya está en tu biblioteca');return}busy=true;lastProgress=0;panel.hidden=false;label.textContent='Analizando enlace…';progress.removeAttribute('value');progress.removeAttribute('max');publishImport86();$('editDialog').hidden=true;try{if(typeof N?.importPublic!=='function')throw Error('Importador no disponible');N.importPublic(link)}catch(err){busy=false;panel.hidden=true;publishImport86('error');offlineToast(err.message||'No se pudo iniciar la importación')}};
};
const receive=window.receive;window.receive=(ev,d)=>{if(ev==='importProgress'){if(!busy)return;const n=Math.max(lastProgress,Number(d.processed)||0);lastProgress=n;label.textContent='Importando playlist · '+n+(d.total?' de '+d.total:' canciones');if(d.total){progress.max=d.total;progress.value=Math.min(n,d.total)}else{progress.removeAttribute('value');progress.removeAttribute('max')}publishImport86();return}if(ev==='importError'){busy=false;panel.hidden=true;publishImport86('error');offlineToast(String(d));return}if(ev==='importList'){busy=false;panel.hidden=true;const id=d.sourceId||source;source='';let p=collections.find(x=>id&&x.sourceId===id);if(!p){p=newList(d.name);p.sourceId=id}p.tracks=unique(d.tracks||[]);if(/^https:\/\//.test(d.cover||''))p.cover=d.cover;persistLists();if(view==='library')library();lastProgress=p.tracks.length;publishImport86('done');offlineToast('Playlist importada · '+p.tracks.length+' canciones');return}receive(ev,d)};
})();
(()=>{
const tools=$('playlistTools')||document.querySelector('.playlistTools'),target=$('playlistTracks');let selecting=false,selected=new Set(),owner=null;
const bar=document.createElement('div');bar.hidden=true;bar.className='hbDownloadSelect';target.before(bar);
function btn(label,fn){const b=document.createElement('button');b.textContent=label;b.className='secondary';b.onclick=fn;return b}
function remove(keys){const p=activePlaylist;if(!p||!keys.length)return;if(!confirm('¿Quitar '+keys.length+' canción(es) de esta playlist? Las descargas se conservan.'))return;p.tracks=p.tracks.filter(t=>!keys.includes(t.url));if(p.id==='fav'){favorites=p.tracks;put('favorites',favorites)}else persistLists();selected.clear();selecting=false;renderPlaylist()}
function drawBar(){bar.hidden=!selecting;bar.replaceChildren();if(!selecting)return;bar.append(btn('Cancelar',()=>{selecting=false;selected.clear();renderPlaylist()}),btn('Seleccionar todo',()=>{selected=new Set(activePlaylist.tracks.map(t=>t.url));renderPlaylist()}));const b=btn('Quitar ('+selected.size+')',()=>remove([...selected]));b.disabled=!selected.size;bar.append(b);const downloaded=[...selected].filter(k=>savedOffline[k]);const d=btn('Eliminar descargas ('+downloaded.length+')',()=>{if(downloaded.length&&confirm('¿Eliminar los archivos descargados y conservar las canciones en la playlist?'))N?.removeDownloads(JSON.stringify(downloaded))});d.disabled=!downloaded.length;bar.append(d)}
function options(t){const b=settingPanel(t.title);const close=()=>$('editDialog').hidden=true;if(savedOffline[t.url])b.append(btn('Eliminar descarga',()=>{close();if(confirm('¿Eliminar esta descarga?'))N?.removeDownloads(JSON.stringify([t.url]))}));else if(!t.url.startsWith('local:'))b.append(btn('Descargar música',()=>{close();offerDownload(t)}));if(view==='playlist'&&activePlaylist?.tracks.some(x=>x.url===t.url))b.append(btn('Quitar de playlist',()=>{close();remove([t.url])}));b.append(btn('Cancelar',close))}
trackOptions=options;
const more=btn('•••',()=>{const p=activePlaylist;if(!p)return;const b=settingPanel(p.name);b.append(btn('Seleccionar canciones',()=>{$('editDialog').hidden=true;selecting=true;selected.clear();renderPlaylist()}),btn('Compartir playlist',()=>{$('editDialog').hidden=true;$('playlistShare').click()}));if(p.id!=='fav')b.append(btn('Eliminar playlist',()=>{$('editDialog').hidden=true;if(confirm('¿Eliminar esta playlist? Las descargas se conservan.')){collections=collections.filter(x=>x.id!==p.id);persistLists();lib='collections';openView('library')}}))});more.setAttribute('aria-label','Opciones de playlist');tools.append(more);$('deletePlaylist').style.display='none';$('playlistShare').style.display='none';
let rowCache=new Map(),lastOwner=null;renderPlaylist=function(){if(owner!==activePlaylist){owner=activePlaylist;selecting=false;selected.clear();rowCache.clear()}if(!owner)return;const q=$('playlistQuery').value.toLowerCase(),items=owner.tracks.filter(t=>(t.title+' '+t.artist).toLowerCase().includes(q));$('playlistCount').textContent=owner.tracks.length+' canciones';const next=new Map(),retained=new Set();let cursor=target.firstElementChild;for(const t of items){const k=t.url,sig=JSON.stringify([t.title,t.artist,t.image,t.cachedImage,t.duration,connected,availableOffline(t),favorites.some(x=>x.url===k),selecting,selected.has(k)]);let hit=rowCache.get(k),row=hit?.sig===sig&&hit.row.parentNode===target?hit.row:null;if(!row){row=track(t,owner.tracks);row.querySelectorAll('button[aria-label="Quitar canción"],.offlineDownload').forEach(b=>b.remove());const play=row.querySelector('.info');if(play)play.onclick=()=>pick(t,owner.tracks);if(selecting){const c=document.createElement('input');c.type='checkbox';c.checked=selected.has(k);c.style.cssText='width:22px;height:22px;flex:none';c.onchange=()=>{c.checked?selected.add(k):selected.delete(k);drawBar()};row.prepend(c);row.querySelectorAll('button').forEach(b=>b.disabled=true)}else row.append(btn('•••',()=>options(t)))}if(row!==cursor)target.insertBefore(row,cursor);cursor=row.nextElementSibling;retained.add(row);next.set(k,{sig,row})}for(const node of Array.from(target.childNodes))if(!retained.has(node))node.remove();rowCache=next;updatePlaylistOffline();drawBar()};
$('playlistQuery').oninput=()=>renderPlaylist();
})();
(()=>{
for(const b of $('futureSettings').querySelectorAll('button'))if(b.querySelector('b')?.textContent.trim()==='Ecualizador')b.remove();
const batches=new Map(),individuals=new Map();let dismissed=new Set();
const card=document.createElement('div');card.className='hbBatchProgress';card.hidden=true;$('playlistTracks').before(card);
const single=document.createElement('div');single.className='hbBatchProgress';single.hidden=true;$('libraryList').before(single);
function makeCard(el){el.innerHTML='<div class="hbDlStatus"><span></span><button aria-label="Ocultar progreso">×</button></div><progress></progress><small></small>';return el}
makeCard(card);makeCard(single);
function state(t){if(availableOffline(t))return {state:'done',bytes:1,total:1};return downloadStates.get(t.url)||{state:downloadBusy.has(t.url)?'queued':'failed',bytes:0,total:1}}
function update(el,tracks,title,id){if(!tracks.length||dismissed.has(id)){el.hidden=true;return}const a=tracks.map(state),done=a.filter(d=>d.state==='done').length,failed=a.filter(d=>d.state==='failed').length,active=a.length-done-failed;el.hidden=false;el.querySelector('span').textContent=title;const p=el.querySelector('progress');p.max=a.length;p.value=a.reduce((sum,d)=>sum+(d.state==='done'?1:d.state==='running'&&d.total>0?Math.max(0,Math.min(1,d.bytes/d.total)):0),0);el.querySelector('small').textContent=done+' de '+a.length+' guardadas'+(active?' · '+active+' pendientes':'')+(failed?' · '+failed+' con error':'');el.querySelector('button').onclick=()=>{dismissed.add(id);el.hidden=true}}
function draw(){if(window.hbUiDormant?.())return;if(view==='playlist'&&activePlaylist&&batches.has(activePlaylist.id))update(card,batches.get(activePlaylist.id),'Descarga de playlist','p:'+activePlaylist.id);else card.hidden=true;if(view==='library'&&lib==='downloads'&&individuals.size)update(single,[...individuals.values()],'Descargas de música','individual');else single.hidden=true}
const origBegin=beginDownload;beginDownload=function(t){const ok=origBegin(t);if(ok){individuals.set(t.url,t);downloadStates.set(t.url,{state:'queued',bytes:0,total:-1});dismissed.delete('individual');draw()}return ok};
const origOffer=offerDownload;offerDownload=function(t){if(!t||downloadBusy.has(t.url))return;origOffer(t)};
const oldBatch=$('playlistDownload').onclick;$('playlistDownload').onclick=()=>{if(!activePlaylist||!connected)return;const p=activePlaylist;const a=unique(p.tracks);dismissed.delete('p:'+p.id);batches.set(p.id,a);oldBatch();draw()};
const priorTrack=track;track=function(t,a,tile=false){const el=priorTrack(t,a,tile);if(!tile){el.dataset.hbDownloadUrl=t.url;const d=downloadStates.get(t.url);if(d&&['queued','running','paused'].includes(d.state)&&!availableOffline(t)){const b=document.createElement('button');b.className='hbTrackDl';b.textContent=d.state==='running'&&d.total>0?Math.round(d.bytes/d.total*100)+'%':d.state==='paused'?'Ⅱ':'↓';b.setAttribute('aria-label','Progreso de descarga');b.onclick=e=>{e.stopPropagation();showDownload(t)};el.append(b)}}return el};
function refreshRow(key){if(window.hbUiDormant?.())return;const d=downloadStates.get(key);if(!d)return;for(const el of document.querySelectorAll('[data-hb-download-url]'))if(el.dataset.hbDownloadUrl===key){let b=el.querySelector('.hbTrackDl');if(!['queued','running','paused'].includes(d.state)){b?.remove();continue}if(!b){const t=individuals.get(key)||activePlaylist?.tracks.find(x=>x.url===key);if(!t)continue;b=document.createElement('button');b.className='hbTrackDl';b.setAttribute('aria-label','Progreso de descarga');b.onclick=e=>{e.stopPropagation();showDownload(t)};el.append(b)}b.textContent=d.state==='running'&&d.total>0?Math.round(d.bytes/d.total*100)+'%':d.state==='paused'?'Ⅱ':'↓'}}
const oldReceive=window.receive;window.receive=(ev,d)=>{oldReceive(ev,d);if(ev==='downloadProgress'){refreshRow(d.url);draw()}if(['offlineIndex','offlineResult','downloadsRemoved'].includes(ev))draw()};
const oldRender=renderPlaylist;renderPlaylist=function(){oldRender();draw()};const oldLibrary=library;library=function(){oldLibrary();draw()};const oldView=openView;openView=function(v){oldView(v);draw()};draw();
})();

(()=>{
let context='finite',session=0,requestId=0,pending='',attempt=0,waiting=false,lastRequest=0,playlistId=null;
const visited=new Set();const key=t=>String(t?.url||'');const identity=t=>(String(t?.title||'')+'|'+String(t?.artist||'')).toLowerCase().replace(/\s+/g,' ').trim();
const autoEnabled=()=>connected&&context!=='finite'&&(context==='infinite'||get('hb-playlist-autoplay',false));
const upcoming=()=>queue.filter((t,i)=>(shuffle?i!==index:i>index)&&!visited.has(key(t))&&canPlay(t));
function choose(){if(repeat===2)return index;const valid=queue.map((t,i)=>canPlay(t)?i:-1).filter(i=>i>=0),fresh=shuffle?valid.filter(i=>i!==index&&!visited.has(key(queue[i]))):[];try{const n=N?.chooseQueue65(queue.length,index,plannedNext,repeat,shuffle,JSON.stringify(valid),JSON.stringify(fresh));if(Number.isInteger(n)&&n>=-1&&n<queue.length){if(shuffle&&fresh.length&&n>=0)plannedNext=n;else if(shuffle&&!fresh.length&&repeat===1){visited.clear();if(current)visited.add(key(current))}return n}}catch{}if(shuffle){const available=queue.map((t,i)=>i!==index&&!visited.has(key(t))&&canPlay(t)?i:-1).filter(i=>i>=0);if(available.includes(plannedNext))return plannedNext;if(available.length)return plannedNext=available[Math.floor(Math.random()*available.length)];if(repeat===1){visited.clear();if(current)visited.add(key(current));return queue.findIndex((t,i)=>i!==index&&canPlay(t))}return -1}for(let i=index+1;i<queue.length;i++)if(canPlay(queue[i]))return i;return repeat===1?queue.findIndex(canPlay):-1}
let seed10=null,trail10=[],redo10=[],rewinding10=false;
const clean10=s=>String(s||'').normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase().replace(/ - topic$/,'').trim();
function genre10(t,hint=''){
 const s=clean10([t?.title,t?.artist,t?.genre,hint].join(' '));
 if(/\b(anime|opening|ending|anisong|anison|anime op|j-pop|jpop|op [0-9]+|yoasobi|aimer|kenshi yonezu|eve mv)\b|[ぁ-ヿ]/.test(s))return 'anime opening';
 const found=s.match(/\b(salsa|bachata|vallenato|cumbia|reggaeton|metal|rock|jazz|blues|reggae|trap|rap|k-pop|lofi|electronica|country|bolero|merengue|pop)\b/);
 return found?.[1]||''
}
function related10(t,items,hint='',remote=false){
 const artist=clean10(t?.artist),g=genre10(t,hint);
 const buckets=[[],[],[]];
 for(const x of items){
  if(!x?.url||x.url===t?.url)continue;
  const other=genre10(x),match=artist&&clean10(x.artist)===artist;
  if(g&&other&&g!==other)continue;
  if(match)buckets[0].push(x);
  else if(g&&g===other)buckets[1].push(x);
  else if(remote&&!other)buckets[2].push(x)
 }
 return buckets.flat()
}
window.hbRelated10=related10;
window.hbRadio10=(t,items,hint='')=>{
 const group=genre10(t,hint);
 const initial=related10(t,items,hint).slice(0,18);
 pick(t,[t,...initial],group);
};
function extend(force=false){if(!autoEnabled()||!current||repeat===2||pending||(!force&&upcoming().length>5))return;
if(Date.now()-lastRequest<1500){if(force){const token=session;setTimeout(()=>{if(token===session&&waiting)extend(true)},1550)}return}
const t=seed10||current,artist=(t.artist||'').replace(/ - Topic$/i,''),g=genre10(t),queries=[
 [artist,g||t.title,'canciones'].join(' '),
 g?g+' canciones similares':artist+' mejores canciones',
 t.title+' '+artist+' '+g+' radio',
 g?g+' playlist':artist+' artistas similares',
 artist+' '+g+' mix'
];
const q=queries[attempt++%queries.length];if(!q||attempt>15)return;lastRequest=Date.now();const id='hbQueue:'+session+':'+(++requestId);pending=id;N?.recommend(id,q);setTimeout(()=>{if(pending===id){pending='';extend(waiting)}},45000)}
function drawQueue(){if($('queuePanel').hidden)return;const target=$('queueTracks');const a=shuffle?upcoming():queue.slice(index+1).filter(canPlay);target.replaceChildren();const base=a.filter(t=>!t.hbAuto),auto=a.filter(t=>t.hbAuto);function section(title,items){if(!items.length)return;const h=document.createElement('h3');h.textContent=title;h.style.cssText='font-size:14px;margin:12px 0';target.append(h);for(const t of items){const row=track(t,queue);const play=row.querySelector('.info');if(play)play.onclick=e=>{e.stopPropagation();index=queue.findIndex(x=>key(x)===key(t));plannedNext=-1;waiting=false;start(t);$('queuePanel').hidden=true};target.append(row)}}section('A continuación',base);section('Recomendadas para ti',auto);if(context==='playlist'){const label=document.createElement('label');label.style.cssText='display:flex;align-items:center;gap:12px;padding:12px 0';const input=document.createElement('input');input.type='checkbox';input.checked=get('hb-playlist-autoplay',false);input.style.cssText='width:22px;height:22px;flex:none';const caption=document.createElement('span');caption.textContent='Reproducción automática al terminar la playlist';label.append(input,caption);label.onclick=e=>e.stopPropagation();input.onchange=()=>{put('hb-playlist-autoplay',input.checked);if(!input.checked){pending='';waiting=false;const cur=key(current);queue=queue.filter(t=>!t.hbAuto||key(t)===cur);index=queue.findIndex(t=>key(t)===cur)}else{attempt=0;extend(true)}plannedNext=-1;refreshUpcoming(true);drawQueue()};target.append(label)}if(!a.length){const p=document.createElement('p');p.textContent=pending?'Buscando más canciones…':'No hay más canciones en la cola.';target.append(p)}}
const oldPick=pick;pick=function(t,a,genre=''){if(!canPlay(t))return;
seed10={...t,genre:genre||genre10(t)};redo10=[];session++;pending='';attempt=0;waiting=false;lastRequest=0;visited.clear();playlistId=view==='playlist'?activePlaylist?.id:null;context=view==='playlist'||view==='library'&&lib==='fav'?'playlist':view==='library'&&['local','downloads'].includes(lib)||t.url?.startsWith('local:')?'finite':'infinite';oldPick(t,a);visited.add(key(t));extend();drawQueue()};
const oldStart=start;start=function(t){if(t){
 if(!rewinding10&&current&&current.url!==t.url){
  trail10.push(current);if(trail10.length>100)trail10.shift();
  if(redo10.at(-1)?.url===t.url)redo10.pop();else redo10=[]
 }
 visited.add(key(t));waiting=false}oldStart(t);extend();drawQueue()};
refreshUpcoming=function(preload=false){if(!current||!queue.length){$('nextPreview').hidden=true;return}const n=choose(),t=queue[n];$('nextPreview').hidden=!t;if(t){art($('nextPreviewArt'),t);$('nextPreviewTitle').textContent=t.title;$('nextPreviewArtist').textContent=t.artist||''}if(preload)N?.prepareNext(JSON.stringify(t&&repeat!==2&&(get('hb-preload',true)||get('hb-eq',{}).crossfadeEnabled!==false)?[offlineSource(t),...(!shuffle&&get("hb-preload",true)&&queue[n+1]?[offlineSource(queue[n+1])]:[])]:[]));extend()};
step=function(d){
 if(!queue.length)return;
 if(d<0){
  let t;
  while(trail10.length&&!t){const x=trail10.pop();if(x.url!==current?.url&&canPlay(x))t=x}
  if(!t)for(let i=index-1;i>=0;i--)if(canPlay(queue[i])){t=queue[i];break}
  if(!t)t=history.find(x=>x.url!==current?.url&&canPlay(x));
  if(!t){N?.seek(0);return}
  if(current)redo10.push(current);
  index=queue.findIndex(x=>x.url===t.url);
  if(index<0){queue.unshift(t);index=0}
  plannedNext=-1;rewinding10=true;
  try{start(t)}finally{rewinding10=false}
  return
 }
 const forward=redo10.at(-1);
 if(forward&&canPlay(forward)){
  const n=queue.findIndex(x=>x.url===forward.url);
  if(n>=0){index=n;plannedNext=-1;start(queue[n]);return}
 }
if(repeat===2){const old=repeat;repeat=0;const n=choose();repeat=old;if(n>=0){index=n;plannedNext=-1;start(queue[index])}return}const n=choose();if(n>=0){index=n;plannedNext=-1;start(queue[index]);return}if(autoEnabled()){waiting=true;extend(true);drawQueue()}else setPlaying(false)};
const oldReceive=window.receive;window.receive=(ev,d)=>{if(ev==='recommend'&&String(d.key).startsWith('hbQueue:')){if(d.key!==pending)return;pending='';if(!autoEnabled())return;const urls=new Set(queue.map(key)),names=new Set(queue.map(identity)),recent=new Set(history.slice(0,25).map(key));let extra;try{const raw=N?.extendQueue65(JSON.stringify({input:d.tracks||[],queue,history}));if(raw)extra=JSON.parse(raw)}catch{}if(!Array.isArray(extra))extra=unique(d.tracks||[]).filter(t=>!urls.has(key(t))&&!names.has(identity(t))&&!recent.has(key(t))).slice(0,20).map(t=>({...t,hbAuto:true}));const sorted=related10(seed10||current,extra,'',attempt>=2);
if(sorted.length||attempt<5)extra=sorted;
if(extra.length){queue.push(...extra);attempt=0;saveSession();if(waiting){waiting=false;step(1)}else refreshUpcoming(true);drawQueue()}else{drawQueue();if(attempt<15)setTimeout(()=>extend(waiting),1800)}return}if(ev==='crossfadeReady'){const n=choose();if(n>=0&&repeat!==2&&offlineSource(queue[n])===d){index=n;plannedNext=-1;start(queue[index])}return}if(ev==='ended'&&repeat!==2&&choose()<0&&autoEnabled()){setPlaying(false);waiting=true;extend(true);drawQueue();return}oldReceive(ev,d);if(ev==='started'){extend();drawQueue()}if(ev==='network'&&connected)extend()};
$('queueAction').onclick=()=>{menu.hidden=true;$('queuePanel').hidden=false;drawQueue();extend()};
$('queueTracks').addEventListener('click',e=>{if(e.target.closest('input,label')){$('queuePanel').hidden=false;e.stopImmediatePropagation()}},true);
if(restored&&current){context='finite';visited.add(key(current))}
})();

(()=>{
let loading=false,loadingTimer=0,loadingEpoch=0;
const buttons=['play','miniPlay','immersivePlay','lyPlay'].map($).filter(Boolean);
function renderLoading(){for(const b of buttons){b.classList.toggle('hbBuffering',loading);b.setAttribute('aria-busy',String(loading));if(loading)b.setAttribute('aria-label','Cargando canción');else b.setAttribute('aria-label','Reproducir o pausar')}}
for(const b of buttons){const svg=document.createElementNS('http://www.w3.org/2000/svg','svg');svg.setAttribute('viewBox','100 130 824 824');svg.setAttribute('class','hbLoadingSpiral');svg.setAttribute('aria-hidden','true');const p=document.createElementNS('http://www.w3.org/2000/svg','path');p.setAttribute('d','M855 545A343 343 0 00169 545A275 275 0 00718 545A206 206 0 00306 545A137 137 0 00580 545A68 68 0 00444 545');p.setAttribute('fill','none');p.setAttribute('stroke','currentColor');p.setAttribute('stroke-width','78');p.setAttribute('stroke-linecap','round');svg.append(p);b.append(svg)}
function done(){++loadingEpoch;clearTimeout(loadingTimer);if(loading){loading=false;renderLoading()}}
function prepare(){done();const epoch=loadingEpoch;loadingTimer=setTimeout(()=>{if(epoch!==loadingEpoch)return;loading=true;renderLoading()},180)}
const oldStart=start;start=function(t){if(!t||!canPlay(t)){done();return}prepare();try{return oldStart(t)}catch(e){done();throw e}};
const recv=window.receive;window.receive=(ev,d)=>{recv(ev,d);if(ev==='started'||ev==='audioError'||ev==='sleepEnded'||ev==='ended')done();else if(ev==='status'&&started&&/almacenando audio/i.test(String(d)))prepare();else if(ev==='progress'&&d.playing&&started)done();else if(ev==='status'&&/audio listo|en pausa/i.test(String(d)))done()};
})();
