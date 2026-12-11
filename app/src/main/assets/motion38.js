(()=>{
const panel=$('immersive'),shade=panel.querySelector('.immersiveShade'),info=panel.querySelector('.immersiveInfo');
const video=document.createElement('video');video.id='hbOfficialVideo';video.muted=true;video.playsInline=true;video.preload='auto';video.style.cssText='position:absolute;inset:0;width:100%;height:100%;object-fit:cover;pointer-events:none;display:none';panel.insertBefore(video,shade);
$('immersiveArt').style.display='none';
const logo=document.createElement('div');logo.style.cssText='position:absolute;inset:0;display:grid;place-items:center;pointer-events:none;color:white';logo.innerHTML='<svg viewBox="0 0 1024 1024" style="width:min(54vw,240px);height:auto;aspect-ratio:1;max-width:none;max-height:none"><use href="#glyph-logo"/></svg>';panel.insertBefore(logo,shade);
const lyrics=document.createElement('div');lyrics.style.cssText='position:absolute;top:16%;left:7%;right:7%;bottom:36%;overflow-y:auto;display:none;flex-direction:column;gap:16px;scrollbar-width:none;mask-image:linear-gradient(transparent,#000 8%,#000 92%,transparent);padding:30px 0;font-size:clamp(22px,5.8vw,34px);font-weight:750;line-height:1.3';panel.insertBefore(lyrics,info);
let token=0,key='',playing=false,videoReady=false,videoFailed=false,rows=[],active=-1,manualUntil=0;
const memo=new Map();
function display(){video.style.display=videoReady?'block':'none';lyrics.style.display=!videoReady&&rows.length?'flex':'none';logo.style.display=!videoReady&&!rows.length?'grid':'none'}
function clear(){token++;video.pause();video.removeAttribute('src');video.load();videoReady=false;videoFailed=false;rows=[];lyrics.replaceChildren();active=-1;key='';display()}
function showLyrics(raw){rows=[];lyrics.replaceChildren();active=-1;raw=String(raw||'').trim();if(!raw||/^No hay letras disponibles/i.test(raw)){display();return}for(const line of raw.split(/\r?\n/)){let m=line.match(/^\[(\d+):(\d+(?:[.,]\d+)?)\](.*)$/);if(!m&&/^\[[a-z]+:/i.test(line))continue;const text=(m?m[3]:line).replace(/<\d+:\d+(?:[.,]\d+)?>/g,'').trim();if(!text)continue;const p=document.createElement('div');p.textContent=text;p.style.opacity=m?'.42':'1';const ms=m?(+m[1]*60+Number(m[2].replace(',','.')))*1000:null;rows.push({ms,p});lyrics.append(p)}display();highlight()}
function highlight(){if(videoReady||!rows.length)return;let next=-1;for(let i=0;i<rows.length;i++)if(rows[i].ms!==null&&rows[i].ms<=position)next=i;if(next===active)return;active=next;rows.forEach((r,i)=>{if(r.ms!==null)r.p.style.opacity=i===next?'1':'.42'});if(next>=0&&Date.now()>manualUntil){const p=rows[next].p;lyrics.scrollTo({top:Math.max(0,p.offsetTop-lyrics.clientHeight*.32),behavior:'smooth'})}}
lyrics.addEventListener('touchstart',()=>manualUntil=Date.now()+5000,{passive:true});
function sync(){if(panel.hidden||document.hidden||!current){if(key)clear();return}
if(key!==current.url){clear();key=current.url;const id=String(token),secs=Math.round((duration||current.duration*1000||0)/1000);if(memo.has(key))showLyrics(memo.get(key));if(connected){N?.officialVideo(current.title,current.artist||'',secs,id);N?.lyrics(current.title,current.artist||'','immersive-'+id,secs)}return}
if(!connected&&video.getAttribute('src')){video.pause();video.removeAttribute('src');video.load();videoReady=false;display()}
if(video.getAttribute('src')&&!videoFailed){if(video.readyState>=1){const t=position/1000;if(Number.isFinite(video.duration)&&t<video.duration&&Math.abs(video.currentTime-t)>1.2)try{video.currentTime=t}catch{}}if(playing){if(video.paused)video.play().catch(()=>{})}else video.pause()}highlight()}
video.onloadeddata=()=>{if(panel.hidden||!key||!video.getAttribute('src'))return;videoReady=true;display();sync()};
video.onerror=()=>{videoFailed=true;videoReady=false;display()};video.onended=()=>{videoReady=false;display()};
const old=window.receive;window.receive=(ev,d)=>{if(ev==='officialVideo:'+token){if(d&&key&&!panel.hidden){video.src=d;video.load();sync()}return}if(ev.startsWith('officialVideo:'))return;if(ev==='lyrics:immersive-'+token){if(key){memo.set(key,d);if(memo.size>30)memo.delete(memo.keys().next().value);showLyrics(d)}return}if(ev.startsWith('lyrics:immersive-'))return;old(ev,d);if(ev==='progress')playing=!!d.playing;if(ev==='playing')playing=!!d;if(ev==='network'&&connected&&!panel.hidden){clear()}if(['progress','playing','started','network'].includes(ev))sync()};
let quietTimer=0;
function showControls(){panel.classList.remove('hbQuiet');clearTimeout(quietTimer);if(!panel.hidden)quietTimer=setTimeout(()=>{if(!panel.hidden)panel.classList.add('hbQuiet')},3500)}
$('fullAction').onclick=()=>{menu.hidden=true;$('now').hidden=true;panel.hidden=false;showControls();sync()};
$('immersiveClose').onclick=()=>{panel.hidden=true;clearTimeout(quietTimer);panel.classList.remove('hbQuiet');if(current)$('now').hidden=false};
panel.addEventListener('click',showControls);panel.addEventListener('touchstart',showControls,{passive:true});
new MutationObserver(()=>{if(panel.hidden){clearTimeout(quietTimer);panel.classList.remove('hbQuiet')}else showControls()}).observe(panel,{attributes:true,attributeFilter:['hidden']});
new MutationObserver(sync).observe(panel,{attributes:true,attributeFilter:['hidden']});document.addEventListener('visibilitychange',sync);const startOld=start;start=function(t){clear();startOld(t);sync()};sync();
const prevArt=art;art=function(img,t){const saved=t&&savedOffline[t.url]?.track?.cachedImage;if(saved){img.onerror=null;img.src=saved;return}prevArt(img,t)};
})();