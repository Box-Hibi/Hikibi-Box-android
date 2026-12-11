(()=>{
const panel=$('immersive'),video=document.createElement('video');video.id='hbOfficialVideo';video.muted=true;video.playsInline=true;video.preload='none';video.style.cssText='position:absolute;inset:0;width:100%;height:100%;object-fit:cover;pointer-events:none;display:none';panel.insertBefore(video,panel.querySelector('.immersiveShade'));
const modes=document.createElement('div');modes.style.cssText='display:flex;gap:6px;justify-content:center;margin:12px 0';const song=document.createElement('button'),clip=document.createElement('button');song.textContent='Canción';clip.textContent='Video';song.className=clip.className='secondary';modes.append(song,clip);panel.querySelector('.immersiveInfo').prepend(modes);
let mode=get('hb-official-video',true),token=0,key='',pending=false,playing=false,failed=false;
function clear(){token++;pending=false;video.pause();video.removeAttribute('src');video.load();video.style.display='none';key='';failed=false}
function sync(){song.setAttribute('aria-pressed',String(!mode));clip.setAttribute('aria-pressed',String(mode));song.classList.toggle('on',!mode);clip.classList.toggle('on',mode);
if(!mode||panel.hidden||document.hidden||!current||!connected){if(key||pending)clear();return}
if(key!==current.url){clear();key=current.url;pending=true;clip.textContent='Buscando…';N?.officialVideo(current.title,current.artist||'',Math.round((duration||current.duration*1000||0)/1000),String(token));return}
if(pending||failed||!video.getAttribute('src'))return;
if(video.readyState>=1){const t=position/1000;if(Number.isFinite(video.duration)&&t<video.duration&&Math.abs(video.currentTime-t)>1.2)try{video.currentTime=t}catch{}}
if(playing){if(video.paused)video.play().catch(()=>{})}else video.pause()}
song.onclick=()=>{mode=false;put('hb-official-video',false);clip.textContent='Video';sync()};clip.onclick=()=>{mode=true;put('hb-official-video',true);if(failed)clear();sync()};
video.onloadeddata=()=>{if(panel.hidden||!mode)return;video.style.display='block';sync()};video.onerror=()=>{video.style.display='none';failed=true;clip.textContent='Video no disponible'};video.onended=()=>{video.style.display='none'};
const old=window.receive;window.receive=(ev,d)=>{if(ev==='officialVideo:'+token){pending=false;clip.textContent=d?'Video':'Video no disponible';if(!d||!mode||panel.hidden){failed=true;return}video.src=d;video.load();sync();return}if(ev.startsWith('officialVideo:'))return;old(ev,d);if(ev==='progress')playing=!!d.playing;if(ev==='playing')playing=!!d;if(['progress','playing','started','network'].includes(ev))sync()};
new MutationObserver(sync).observe(panel,{attributes:true,attributeFilter:['hidden']});document.addEventListener('visibilitychange',sync);const startOld=start;start=function(t){clear();clip.textContent='Video';startOld(t);sync()};sync();
const prevArt=art;art=function(img,t){const saved=t&&savedOffline[t.url]?.track?.cachedImage;if(saved){img.onerror=null;img.src=saved;return}prevArt(img,t)};
})();