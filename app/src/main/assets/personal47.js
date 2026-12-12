(()=>{
const style=document.createElement('style');style.textContent=`
#now.hbAnimatedCover{background:var(--bg)!important;isolation:isolate}
#hbCoverGlow{position:absolute;inset:0;overflow:hidden;pointer-events:none;z-index:-1}
#hbCoverGlow[hidden]{display:none!important}
#now[hidden] #hbCoverGlow:before,#now[hidden] #hbCoverGlow:after,html.hbBackground #hbCoverGlow:before,html.hbBackground #hbCoverGlow:after{animation-play-state:paused!important}
#hbCoverGlow:before,#hbCoverGlow:after{content:'';position:absolute;inset:-30%;background:radial-gradient(ellipse at 25% 30%,var(--hbC1,#34435d),transparent 55%),radial-gradient(ellipse at 75% 65%,var(--hbC2,#725170),transparent 55%);filter:blur(32px);opacity:.62;animation:hbGlow47 8s ease-in-out infinite alternate}
#hbCoverGlow:after{animation-direction:alternate-reverse;animation-duration:11s;opacity:.42;background:radial-gradient(ellipse at 55% 40%,var(--hbC3,#345267),transparent 60%)}
@keyframes hbGlow47{0%{transform:translate(-17%,-12%) rotate(-25deg) scale(1.08)}50%{transform:translate(12%,-8%) rotate(5deg) scale(1.24)}100%{transform:translate(17%,15%) rotate(32deg) scale(1.1)}}
@media(prefers-reduced-motion:reduce){#hbCoverGlow:before,#hbCoverGlow:after{animation:none}}
#hbArtistPortrait{width:132px;height:132px;border-radius:50%;object-fit:cover;background:var(--soft);display:grid;place-items:center;margin:12px auto;font-size:44px}
#hbArtistPortrait img{width:100%;height:100%;object-fit:cover;border-radius:50%}
#hbArtistSource{text-align:center;color:var(--mut);font-size:12px;margin:6px 0}
`;document.head.append(style);
const glow=document.createElement('div');glow.id='hbCoverGlow';glow.hidden=true;$('now').prepend(glow);
let enabled=get('hb-animated-cover',true),paletteToken=0,lastCover='';
function applyColors(colors){const a=colors.length?colors:['#34435d','#725170','#345267'];a.forEach((c,i)=>glow.style.setProperty('--hbC'+(i+1),c));for(let i=a.length;i<3;i++)glow.style.setProperty('--hbC'+(i+1),a[i%a.length]);}
function palette(){glow.hidden=!enabled;$('now').classList.toggle('hbAnimatedCover',enabled);if(!enabled||!current||$('now').hidden||document.hidden)return;const cached=typeof savedOffline!=='undefined'?savedOffline[current.url]?.track?.cachedImage:'';const source=cached||current.cachedImage||current.image||'';if(source===lastCover)return;lastCover=source;applyColors([]);if(source)N?.coverPalette(source,String(++paletteToken));}
const pref=$('preloadOption').closest('.settingsGroup');const row=document.createElement('label');row.className='settingsSwitch';row.innerHTML='<svg><use href="#glyph-sparkle"/></svg><span><b>Fondo animado</b><small>Colores de la portada en el reproductor</small></span><input type="checkbox" role="switch">';const input=row.querySelector('input');input.checked=enabled;input.onchange=()=>{enabled=input.checked;put('hb-animated-cover',enabled);lastCover='';palette()};pref?.append(row);
const creator=document.createElement('button');creator.innerHTML='<svg><use href="#glyph-user"/></svg><span><b>Sobre el creador</b><small>Desarrollo de HiKibi Box</small></span><i class="chev"></i>';creator.onclick=()=>{const b=settingPanel('Sobre el creador');const h=document.createElement('h2');h.textContent='HiKibi Box';const p=document.createElement('p');p.textContent='Proyecto independiente de Box-Hibi. Una experiencia musical desarrollada para disfrutar, descubrir y organizar tu música.';b.append(h,p)};$('futureSettings').append(creator);
const portrait=document.createElement('div');portrait.id='hbArtistPortrait';const sourceLabel=document.createElement('div');sourceLabel.id='hbArtistSource';$('artistName').before(portrait);$('artistName').after(sourceLabel);
let artistToken=0;const cache=get('hb-artist-portraits',{});
function photo(name,d){portrait.replaceChildren();sourceLabel.textContent='';if(d?.photo){const img=document.createElement('img');img.src=d.photo;img.alt=name;img.onerror=()=>{portrait.textContent=name.charAt(0).toUpperCase()};portrait.append(img);sourceLabel.textContent=d.source?'Foto · '+d.source:''}else portrait.textContent=name.charAt(0).toUpperCase();}
const artistOld=artistPage;artistPage=function(name){artistOld(name);if(!name)return;const a=name.replace(/ - Topic$/i,'').trim();const token=String(++artistToken);photo(a,cache[a]);if(!cache[a]&&window.hbConnected!==false)N?.artistDetails(a,token)};
const oldReceive=window.receive;window.receive=(ev,d)=>{if(ev.startsWith('coverPalette:')){if(ev==='coverPalette:'+paletteToken&&enabled&&Array.isArray(d))applyColors(d);return}if(ev.startsWith('artistDetails:')){if(ev==='artistDetails:'+artistToken&&d?.photo){const a=$('artistName').textContent.trim();cache[a]=d;put('hb-artist-portraits',cache);photo(a,d)}return}oldReceive(ev,d);if(['started','offlineIndex','artwork'].includes(ev))palette()};
const syncVisibility=()=>{document.documentElement.classList.toggle('hbBackground',document.hidden);if(!document.hidden&&!$('now').hidden)palette()};new MutationObserver(syncVisibility).observe($('now'),{attributes:true,attributeFilter:['hidden']});document.addEventListener('visibilitychange',syncVisibility);
const previousStart=start;start=function(t){const result=previousStart(t);palette();return result};palette();
})();