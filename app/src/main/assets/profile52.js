(()=>{'use strict';const root=document.documentElement;const css=document.createElement('style');css.textContent=`
#hbBio52{padding:14px 0;white-space:pre-line;line-height:1.55;color:var(--fg);font-size:14px}#hbBio52[hidden]{display:none}#hbBio52 small{display:block;color:var(--mut);margin-top:8px}
#artistTracks .track,#libraryList .track,#results .track{content-visibility:auto;contain-intrinsic-size:auto 72px}
@media(prefers-reduced-motion:no-preference){button{transition:transform 120ms ease,opacity 120ms ease}button:active{transform:scale(.97)}#artistView:not([hidden]) #hbBio52{animation:hbReveal52 180ms ease-out}@keyframes hbReveal52{from{opacity:0;transform:translateY(4px)}to{opacity:1;transform:translateY(0)}}}
`;document.head.append(css);const words={es:['Biografía','Idioma','No hay información disponible'],en:['Biography','Language','No information available'],pt:['Biografia','Idioma','Informação indisponível'],ja:['略歴','言語','情報がありません'],fr:['Biographie','Langue','Information indisponible'],de:['Biografie','Sprache','Keine Informationen verfügbar'],it:['Biografia','Lingua','Informazioni non disponibili'],ko:['소개','언어','정보 없음']};let lang=get('hb-language52','es');if(!words[lang])lang='es';window.hbArtistLanguage56=l=>{lang=l;if(view==='artist')load()};const bio=document.createElement('section');bio.id='hbBio52';bio.hidden=true;$('artistTracks').after(bio);let token=0;const cache=new Map();function draw(d){bio.replaceChildren();bio.hidden=false;const h=document.createElement('h2');h.textContent=words[lang][0];const p=document.createElement('p');p.textContent=d?.bio?d.bio.slice(0,4000):words[lang][2];const credit=document.createElement('small');credit.textContent=d?.source||'';bio.append(h,p,credit);const portrait=$('hbArtistPortrait');if(d?.photo&&portrait&&!portrait.querySelector('img')){const im=document.createElement('img');im.src=d.photo;im.alt=$('artistName').textContent;im.onerror=()=>{im.remove();portrait.textContent=$('artistName').textContent.charAt(0)};portrait.replaceChildren(im)}}const catalog=document.createElement('section');bio.after(catalog);
let primary=null,activeChannel="";
function renderCatalog(d){
 primary=d;catalog.replaceChildren();
 if(d.bio)draw(d);const portrait=$('hbArtistPortrait');if(d.photo?.startsWith("https://")&&portrait){const im=new Image();im.alt=$('artistName').textContent;im.onload=()=>{if(primary===d)portrait.replaceChildren(im)};im.src=d.photo;}
 if(d.banner?.startsWith('https://')){
   const banner=new Image();banner.src=d.banner;banner.alt='';banner.onload=()=>{if(banner.naturalWidth<banner.naturalHeight*1.4)banner.remove()};
   banner.style.cssText='display:block;width:100%;max-height:240px;object-fit:contain';
   catalog.append(banner)
 }
 for(const album of d.albums||[]){
   const row=document.createElement('button');
   row.style.cssText='display:flex;align-items:center;gap:12px;text-align:left;width:100%;padding:8px';
   if(album.image?.startsWith('https://')){
     const im=new Image();im.loading='lazy';im.width=60;im.height=60;im.style.objectFit='contain';im.src=album.image;row.append(im)
   }
   row.append(document.createTextNode(album.title+(album.year?' · '+album.year:'')));
   row.onclick=()=>{artistKey='artist:'+Date.now();N?.recommend(artistKey,$('artistName').textContent+' '+album.title)};
   catalog.append(row)
 }
}
function load(channel=activeChannel){activeChannel=channel||"";primary=null;catalog.replaceChildren();const name=$('artistName').textContent.trim(),id=String(++token);bio.hidden=true;if(!name)return;if(channel)N?.nativeArtist(channel,name,id);const k=lang+'|'+name;if(cache.has(k)){draw(cache.get(k));return}if(window.hbConnected!==false)N?.artistProfile52(name,lang,id)}const original=artistPage;artistPage=function(name,channel){original(name);load(channel||"")};const receive=window.receive;window.receive=function(ev,d){if(ev==='creditSelected'){artistPage(d.name,d.id);return}
if(ev.startsWith('nativeArtist:')){if(ev==='nativeArtist:'+token)renderCatalog(d);return}
if(ev.startsWith('artistProfile52:')){if(ev==='artistProfile52:'+token){if(cache.size>=40)cache.delete(cache.keys().next().value);if(d?.bio)cache.set(lang+'|'+$('artistName').textContent.trim(),d);if(!primary?.bio)draw(d);else if(d?.photo&&!primary?.photo){const portrait=$('hbArtistPortrait');if(portrait&&!portrait.querySelector("img")){const im=new Image();im.alt=$('artistName').textContent;im.onload=()=>{if(ev==='artistProfile52:'+token)portrait.replaceChildren(im)};im.src=d.photo;}}}return}return receive(ev,d)};})();