(()=>{
const root=document.documentElement,lyricsBox=$('lyrics'),panel=$('lyricsPanel'),results=$('results');
const reduced=matchMedia('(prefers-reduced-motion: reduce)');
const style=document.createElement('style');style.textContent=`
.hbEmpty51{min-height:220px;display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;padding:24px 16px;gap:9px}
.hbEmpty51 img{width:min(60vw,190px);height:190px;object-fit:contain}
.hbEmpty51 h3{font-size:19px;margin:0;color:inherit}.hbEmpty51 p{font-size:13px;opacity:.75;margin:0;color:inherit}
#hbCreator51{position:fixed;inset:0;z-index:999;background:var(--bg);color:var(--fg);overflow:auto;padding:20px 20px max(35px,env(safe-area-inset-bottom))}
#hbCreator51[hidden],.hbEmpty51[hidden]{display:none!important}
#hbCreator51 .creatorWrap{max-width:460px;margin:auto}#hbCreator51 header{padding:0 0 12px;border:0}
#hbCreator51 .creatorArt{display:block;width:min(100%,270px);max-height:300px;object-fit:contain;margin:12px auto;border-radius:22px}
#hbCreator51 .creatorSocial{display:flex;align-items:center;gap:12px;text-align:left;width:100%;margin:14px 0;padding:16px;border-radius:18px;background:var(--card);border:1px solid var(--line)}
#hbCreator51 .creatorSocial span{flex:1}#hbCreator51 .creatorSocial small{display:block}
html.cx #hbCreator51 .creatorSocial{border:var(--bw) solid var(--ink);box-shadow:var(--sh) var(--sh) 0 var(--ink)}
#hbArtistBanner51{height:115px;border-radius:20px;overflow:hidden;background:var(--soft);margin:0 0 -42px;position:relative}
#hbArtistBanner51 img{width:100%;height:100%;object-fit:cover;filter:blur(14px);opacity:.55}
#hbArtistPortrait{position:relative;z-index:1}
html.cx #hbArtistBanner51{border:var(--bw) solid var(--ink)}
`;document.head.append(style);
function empty(kind){const e=document.createElement('div');e.className='hbEmpty51';const img=document.createElement('img');img.alt='';img.hidden=true;img.onload=()=>{img.hidden=reduced.matches};img.onerror=()=>{img.remove()};img.src=kind==='lyrics'?'chibi_baile.gif':'chibi_sin_internet.gif';const h=document.createElement('h3');h.textContent=kind==='lyrics'?'No hay letra disponible':'No hay conexión a internet';const p=document.createElement('p');p.textContent=kind==='lyrics'?'Disfruta la música mientras tanto.':'Conéctate a internet para buscar música.';e.append(img,h,p);return e}
const oldShow=showLyrics;showLyrics=function(s){const raw=String(s||'').trim();if(!raw||/^no hay letras? disponibles/i.test(raw)){oldShow('');lyricsBox.classList.remove('synced');lyricsBox.replaceChildren(empty('lyrics'));lyricsBox.hidden=false;$('lyricsHelp').textContent='';return}oldShow(s)};
const offlineEmpty=empty('network');offlineEmpty.hidden=true;results.before(offlineEmpty);
function searchState(){const offline=view==='search'&&window.hbConnected===false&&!!$('q').value.trim();offlineEmpty.hidden=!offline;results.hidden=offline;if(offline)$('searchStatus').textContent='';}
$('form').addEventListener('submit',e=>{if(window.hbConnected===false){e.preventDefault();e.stopImmediatePropagation();searchState()}},true);
$('q').addEventListener('input',searchState);const ov=openView;openView=function(v){ov(v);searchState()};
const creator=document.createElement('section');creator.id='hbCreator51';creator.hidden=true;
const wrap=document.createElement('div');wrap.className='creatorWrap';
const back=document.createElement('button');back.className='secondary';back.textContent='← Volver';back.onclick=()=>creator.hidden=true;wrap.append(back);
const pic=document.createElement('img');pic.className='creatorArt';pic.alt='Personaje del creador';pic.hidden=true;pic.onload=()=>pic.hidden=reduced.matches;pic.onerror=()=>pic.remove();pic.src='creator51.gif';wrap.append(pic);
const title=document.createElement('h1');title.textContent='¡Te saluda el creador!';wrap.append(title);
const p=document.createElement('p');p.textContent='HiKibi Box nació pensando en quienes quieren disfrutar de su música sin anuncios de la aplicación ni cuotas mensuales. Mi objetivo es construir una experiencia musical cómoda, personalizable y centrada en ti.';wrap.append(p);
const p2=document.createElement('p');p2.textContent='Tu apoyo y tus ideas ayudan a que este proyecto independiente siga creciendo.';wrap.append(p2);
for(const [key,label,desc,path] of [['tiktok','TikTok','Sigue al creador y apoya el proyecto.','M15 3c.3 3 2 4.7 5 5v4c-2 0-3.5-.5-5-1.5V17a6 6 0 1 1-6-6h1v4H9a2 2 0 1 0 2 2V3z'],['discord','Discord','Reporta errores y comparte sugerencias.','M19.7 5.3A18 18 0 0 0 15 4l-.6 1.2a16 16 0 0 0-4.8 0L9 4a18 18 0 0 0-4.7 1.3C1.3 9.7.5 14 1 18.2a18 18 0 0 0 5.8 2.9l1.2-2a10 10 0 0 1-1.8-.9l.5-.4c3.4 1.6 7.2 1.6 10.6 0l.5.4-1.8.9 1.2 2a18 18 0 0 0 5.8-2.9c.6-4.9-1-9.1-3.3-12.9zM8.5 15.8c-1 0-1.7-.9-1.7-2s.7-2 1.7-2 1.7.9 1.7 2-.7 2-1.7 2zm7 0c-1 0-1.7-.9-1.7-2s.7-2 1.7-2 1.7.9 1.7 2-.7 2-1.7 2z']]){
 const b=document.createElement('button');b.className='creatorSocial';const svg=document.createElementNS('http://www.w3.org/2000/svg','svg');svg.setAttribute('viewBox','0 0 24 24');const shape=document.createElementNS(svg.namespaceURI,'path');shape.setAttribute('d',path);shape.setAttribute('fill','currentColor');shape.setAttribute('stroke','none');svg.append(shape);svg.style.color=key==='discord'?'#5865F2':'var(--fg)';const span=document.createElement('span'),strong=document.createElement('b'),small=document.createElement('small');strong.textContent=label;small.textContent=desc;span.append(strong,small);b.append(svg,span);b.onclick=()=>N?.openCommunity(key);wrap.append(b)
}creator.append(wrap);document.body.append(creator);
let found=false;for(const b of $('futureSettings').querySelectorAll('button')){const label=b.querySelector('b');if(!label)continue;if(['Información de la app','Sobre el creador','Sobre el desarrollador','Ayuda'].includes(label.textContent)){if(found){b.remove();continue}found=true;label.textContent='Sobre el desarrollador';b.onclick=()=>{creator.hidden=false}}}const oldBack=window.hbBack;window.hbBack=()=>{if(!creator.hidden){creator.hidden=true;return true}return oldBack?.()};
const portrait=$('hbArtistPortrait');if(portrait){const banner=document.createElement('div');banner.id='hbArtistBanner51';portrait.before(banner);const mirror=()=>{const photo=portrait.querySelector('img');if(photo&&banner.firstElementChild?.src!==photo.src){const im=document.createElement('img');im.src=photo.src;im.alt='';banner.replaceChildren(im)}else if(!photo)banner.replaceChildren()};new MutationObserver(mirror).observe(portrait,{childList:true});mirror()}
let failed=new Set(),timer=0,attempts=0,retried=new Set();
const oldStart=start;start=function(t){clearTimeout(timer);return oldStart(t)};
const oldPick=pick;pick=function(t,a){failed.clear();retried.clear();attempts=0;return oldPick(t,a)};
const oldReceive=window.receive;window.receive=(ev,d)=>{oldReceive(ev,d);if(ev==='network'||ev==='results'||ev==='searchError')searchState();if(ev==='started'){failed.clear();retried.clear();attempts=0}if(ev!=='audioError'||!current)return;
const u=current.url,reason=String(d||''),blocked=/LOGIN_REQUIRED|not a bot|iniciar sesi[oó]n|rechaz[oó] el acceso|\b(?:401|403)\b/i.test(reason);
if(blocked||window.hbConnected===false&&!u.startsWith('local:')){clearTimeout(timer);return}
if(!retried.has(u)){retried.add(u);offlineToast('Reintentando la misma canción…');timer=setTimeout(()=>{if(current?.url===u&&audioFailed){const t=current;start(t)}},900);return}
failed.add(u);attempts++;if(attempts>=Math.min(3,queue.length))return;
const next=queue.findIndex((t,i)=>i>index&&!failed.has(t.url)&&canPlay(t));if(next>=0){offlineToast('No se pudo reproducir tras dos intentos. Siguiente canción…');timer=setTimeout(()=>{if(current?.url!==u||!audioFailed)return;index=next;plannedNext=-1;start(queue[next])},500)}};
})();