// Deck vectors from HiKibi-Deck-Compose / DeckIcons.kt
(()=>{
'use strict';
const icons={"Home": [false, ["M3,11 L12,3 L21,11 M5,10 L5,21 L19,21 L19,10 M10,21 L10,14 L14,14 L14,21"]], "Search": [false, ["M6,4 L13,4 L16,7 L16,12 L13,15 L6,15 L3,12 L3,7 Z M14,13 L21,20"]], "Library": [false, ["M4,4 H8 V20 H4 Z M10,4 H14 V20 H10 Z M16,6 L20,5 L22,19 L18,20 Z"]], "Social": [false, ["M3,4 H21 V16 H11 L6,20 V16 H3 Z M7,9 H17 M7,12 H13"]], "Settings": [false, ["M3,7 H10 M14,7 H21 M3,12 H5 M9,12 H21 M3,17 H14 M18,17 H21 M10,5 V9 H14 V5 Z M5,10 V14 H9 V10 Z M14,15 V19 H18 V15 Z"]], "Bell": [false, ["M5,17 L8,14 L8,9 L10,5 L14,5 L16,9 L16,14 L19,17 Z M10,20 H14"]], "User": [false, ["M8,3 H16 V11 H8 Z M4,21 V17 L8,14 H16 L20,17 V21 Z"]], "Users": [false, ["M8,4 H14 V10 H8 Z M3,20 V16 L6,13 H16 L19,16 V20 Z M17,5 H21 V10 H17 Z"]], "Play": [true, ["M7,4 L20,12 L7,20 Z"]], "Pause": [true, ["M6,4 H10 V20 H6 Z M14,4 H18 V20 H14 Z"]], "Prev": [true, ["M18,5 L8,12 L18,19 Z M5,5 H7 V19 H5 Z"]], "Next": [true, ["M6,5 L16,12 L6,19 Z M17,5 H19 V19 H17 Z"]], "Shuffle": [false, ["M3,6 H8 L16,18 H21 M3,18 H8 L10,15 M14,9 L16,6 H21 M18,3 L21,6 L18,9 M18,15 L21,18 L18,21"]], "Repeat": [false, ["M4,10 V7 H19 M16,4 L19,7 L16,10 M20,14 V17 H5 M8,14 L5,17 L8,20"]], "RepeatOne": [false, ["M4,10 V7 H19 M16,4 L19,7 L16,10 M20,14 V17 H5 M8,14 L5,17 L8,20 M11,11 L12,10 V14"]], "Heart": [false, ["M12,20 L4,12 V8 L7,5 H10 L12,7 L14,5 H17 L20,8 V12 Z"]], "HeartFilled": [true, ["M12,20 L4,12 V8 L7,5 H10 L12,7 L14,5 H17 L20,8 V12 Z"]], "More": [true, ["M4,10 H7 V13 H4 Z M10.5,10 H13.5 V13 H10.5 Z M17,10 H20 V13 H17 Z"]], "Close": [false, ["M5,5 L19,19 M19,5 L5,19"]], "Back": [false, ["M20,12 H5 M11,6 L5,12 L11,18"]], "Chevron": [false, ["M9,5 L16,12 L9,19"]], "Download": [false, ["M12,4 V16 M6,11 L12,17 L18,11 M5,21 H19"]], "Done": [false, ["M4,4 H20 V20 H4 Z M8,12 L11,15 L16,9"]], "Trash": [false, ["M4,6 H20 M9,6 V3 H15 V6 M6,6 L7,21 H17 L18,6 M10,10 V17 M14,10 V17"]], "Plus": [false, ["M12,4 V20 M4,12 H20"]], "Link": [false, ["M9,15 L15,9 M7,11 L5,13 V17 L7,19 H11 L13,17 M17,13 L19,11 V7 L17,5 H13 L11,7"]], "Share": [false, ["M12,15 V3 M7,8 L12,3 L17,8 M5,12 V21 H19 V12"]], "Edit": [false, ["M4,20 L5,15 L16,4 L20,8 L9,19 Z M14,6 L18,10"]], "Queue": [false, ["M4,6 H15 M4,12 H15 M4,18 H10 M17,13 L21,16 L17,19 Z"]], "Timer": [false, ["M7,5 H17 L20,8 V18 L17,21 H7 L4,18 V8 Z M12,9 V13 L15,15 M9,2 H15"]], "Lyrics": [false, ["M3,4 H21 V17 H10 L6,21 V17 H3 Z M7,9 H17 M7,13 H13"]], "Mic": [false, ["M9,3 H15 V13 H9 Z M5,11 V15 L9,18 H15 L19,15 V11 M12,18 V21 M8,21 H16"]], "Video": [false, ["M3,5 H21 V19 H3 Z M10,9 L15,12 L10,15 Z"]], "Expand": [false, ["M4,9 V4 H9 M15,4 H20 V9 M20,15 V20 H15 M9,20 H4 V15"]], "Minimize": [false, ["M4,14 H10 V20 M20,10 H14 V4 M14,10 L21,3 M3,21 L10,14"]], "Folder": [false, ["M3,6 H10 L12,8 H21 V19 H3 Z"]], "Phone": [false, ["M7,2 H17 V22 H7 Z M10,19 H14"]], "CloudOff": [false, ["M6,18 H18 L21,15 V12 L18,9 L15,7 L10,7 L8,10 L4,12 V15 Z M3,3 L21,21"]], "Wave": [false, ["M4,10 V14 M8,6 V18 M12,3 V21 M16,7 V17 M20,10 V14"]], "Bass": [false, ["M3,12 H6 L8,6 L11,18 L14,8 L16,12 H21"]], "Surround": [false, ["M10,10 H14 V14 H10 Z M6,6 L4,9 V15 L6,18 M18,6 L20,9 V15 L18,18"]], "Speed": [false, ["M4,18 L4,14 L8,8 L12,6 L16,8 L20,14 L20,18 M12,15 L16,9"]], "Loud": [false, ["M3,9 H7 L12,5 V19 L7,15 H3 Z M16,8 L18,10 V14 L16,16 M19,5 L22,9 V15 L19,19"]], "Fade": [false, ["M3,19 L9,5 L15,5 L21,19"]], "Check": [false, ["M4,12 L9,17 L20,6"]], "Lock": [false, ["M5,11 H19 V21 H5 Z M8,11 V7 L10,4 H14 L16,7 V11"]], "Shield": [false, ["M12,3 L20,6 V13 L12,21 L4,13 V6 Z M9,12 L11,14 L15,10"]], "Globe": [false, ["M12,3 L19,6 L21,12 L19,18 L12,21 L5,18 L3,12 L5,6 Z M3,12 H21 M12,3 V21"]], "Info": [false, ["M4,4 H20 V20 H4 Z M12,11 V17 M12,7 V8"]], "Help": [false, ["M4,4 H20 V20 H4 Z M9,9 L11,7 H13 L15,9 V11 L12,13 V15 M12,17 V18"]], "Star": [false, ["M12,3 L14,9 L21,9 L15,13 L18,20 L12,16 L6,20 L9,13 L3,9 L10,9 Z"]], "Note": [false, ["M9,17 V5 L20,3 V15 M4,17 H9 V21 H4 Z M15,15 H20 V19 H15 Z"]], "Disc": [false, ["M12,3 L19,6 L21,12 L19,18 L12,21 L5,18 L3,12 L5,6 Z M10,10 H14 V14 H10 Z"]], "Camera": [false, ["M3,8 H7 L9,5 H15 L17,8 H21 V19 H3 Z M9,13 L12,10 L15,13 L12,16 Z"]], "Image": [false, ["M3,4 H21 V20 H3 Z M7,17 L11,12 L14,15 L17,11 L21,16"]], "Clock": [false, ["M4,4 H20 V20 H4 Z M12,7 V12 L16,14"]], "Flame": [false, ["M12,3 L16,9 L18,13 L16,19 L12,21 L8,19 L6,13 L9,10 L10,13 L12,9 Z"]], "Moon": [false, ["M16,3 L12,6 L11,11 L14,16 L20,17 L16,20 L10,21 L5,17 L3,11 L6,5 L11,3 Z"]], "Sun": [false, ["M9,9 H15 V15 H9 Z M12,2 V5 M12,19 V22 M2,12 H5 M19,12 H22 M5,5 L7,7 M17,17 L19,19 M5,19 L7,17 M17,7 L19,5"]], "Refresh": [false, ["M20,8 V3 M20,8 H15 M19,9 L17,6 L13,4 L8,5 L5,9 L5,15 L8,19 L13,20 L17,18 L19,15"]], "Grid": [false, ["M4,4 H10 V10 H4 Z M14,4 H20 V10 H14 Z M4,14 H10 V20 H4 Z M14,14 H20 V20 H14 Z"]], "List": [false, ["M8,6 H21 M8,12 H21 M8,18 H21 M3,6 H5 M3,12 H5 M3,18 H5"]], "PauseCircle": [false, ["M4,4 H20 V20 H4 Z M10,9 V15 M14,9 V15"]], "PlayCircle": [false, ["M4,4 H20 V20 H4 Z M10,8 L16,12 L10,16 Z"]], "Palette": [false, ["M12,3 L19,5 L21,11 L18,14 L14,14 L13,17 L14,21 L9,20 L4,16 L3,10 L6,5 Z M8,10 H9 M11,7 H12 M15,8 H16"]], "Equalizer": [false, ["M6,3 V21 M12,3 V21 M18,3 V21 M4,15 H8 V11 H4 Z M10,9 H14 V5 H10 Z M16,18 H20 V14 H16 Z"]], "Swipe": [false, ["M7,11 L12,6 L17,11 M7,18 L12,13 L17,18"]], "Gift": [false, ["M3,9 H21 V13 H3 Z M5,13 V21 H19 V13 M12,9 V21 M12,9 L8,5 L6,7 L12,9 L16,5 L18,7 L12,9"]], "Storage": [false, ["M3,13 H21 V20 H3 Z M5,13 L7,5 H17 L19,13 M7,17 H8"]], "Cassette": [false, ["M3,5 H21 V19 H3 Z M6,8 H18 V12 H6 Z M9,16 H15 M8,19 L9,15 M16,19 L15,15"]], "Reel": [false, ["M12,3 L18,6 L21,12 L18,18 L12,21 L6,18 L3,12 L6,6 Z M12,9 V15 M9,12 H15"]]};
const palettes=[['Ámbar','#ffb32b','#994600'],['Coral','#ff8170','#ac2e28'],['Menta','#58dec2','#006958'],['Azul','#80baff','#155ea2'],['Lila','#c6a2ff','#6642a6'],['Rosa','#ff91c9','#982660']];
const root=document.documentElement;
const paths=name=>{
 const [fill,ds]=icons[name];
 return ds.map(d=>'<path d="'+d+'" fill="'+(fill?'currentColor':'none')+'" stroke="'+(fill?'none':'currentColor')+'" stroke-width="2" stroke-linejoin="miter" stroke-linecap="butt"/>').join('');
};
const aliases={add:'Plus',grab:'Minimize',hdd:'Storage',sparkle:'Palette'};
const glyphs=[];
for(const symbol of document.querySelectorAll('symbol[id^="glyph-"]')){
 const key=symbol.id.slice(6), name=aliases[key]||key[0].toUpperCase()+key.slice(1);
 if(icons[name])glyphs.push([symbol,symbol.innerHTML,paths(name)]);
}
const heartSymbol=document.createElementNS('http://www.w3.org/2000/svg','symbol');
heartSymbol.id='glyph-deck-heart-filled87';heartSymbol.setAttribute('viewBox','0 0 24 24');heartSymbol.innerHTML=paths('HeartFilled');document.getElementById('glyph-heart').after(heartSymbol);
const favoriteButton=$('like');
function syncHeart87(){const liked=favoriteButton.classList.contains('on'),deck=root.classList.contains('deck79');const use=favoriteButton.querySelector('use');const href=deck&&liked?'#glyph-deck-heart-filled87':'#glyph-heart';if(use&&use.getAttribute('href')!==href)use.setAttribute('href',href);favoriteButton.setAttribute('aria-pressed',String(liked))}
new MutationObserver(syncHeart87).observe(favoriteButton,{attributes:true,attributeFilter:['class']});
new MutationObserver(syncHeart87).observe(root,{attributes:true,attributeFilter:['class']});
syncHeart87();
const greeting=document.createElement('div');
greeting.id='deckGreeting';greeting.hidden=true;greeting.innerHTML='<small></small><strong></strong>';
$('homeSearch').before(greeting);
function greet(){
 const h=new Date().getHours(),user=get('hb-profile','');
 greeting.firstChild.textContent=h<6||h>=20?'Buenas noches':h<13?'Buenos días':'Buenas tardes';
 greeting.lastChild.textContent=(user?user+', ':'')+'¿qué suena hoy?';
}
const reels=document.createElement('div');
reels.className='deckReels';reels.hidden=true;reels.setAttribute('aria-hidden','true');
reels.innerHTML='<i></i><span>HIKIBI · A</span><i></i>';
$('cover').after(reels);
const actions=document.createElement('div');
actions.id='hbPlayerTools79';actions.setAttribute('role','group');actions.setAttribute('aria-label','Reproductor');
const audio=[...$('futureSettings').querySelectorAll('button')].find(b=>b.querySelector('b')?.textContent==='Hibi Audio');
for(const [label,icon,target] of [['Letras','Lyrics',$('lyricsHint')],['Video','Video',$('fullAction')],['Descargar','Download',$('downloadAction')]]){
 if(!target)continue;
 const b=document.createElement('button');
 b.type='button';b.innerHTML='<svg aria-hidden="true" viewBox="0 0 24 24">'+paths(icon)+'</svg>';
 b.append(label);b.onclick=()=>target.click();actions.append(b);
 if(icon==='Download'){
   b.id='novaDownload';b.lastChild.remove();const caption=document.createElement('span');caption.className='novaCaption';caption.textContent=label;b.append(caption);
   const ring=document.createElement('span');
   ring.className='novaMeter';ring.hidden=true;
   ring.innerHTML='<span></span>';b.append(ring);
   window.hbResumeDownloadPaint86?.();
 }
}
$('nextPreview').before(actions);
// Only the three direct controls remain below transport in every style.
$('downloadAction').hidden=true;$('fullAction').hidden=true;
if(audio){
 const b=document.createElement('button');b.id='hbAudioMenu83';b.innerHTML='<svg aria-hidden="true" viewBox="0 0 24 24">'+paths('Equalizer')+'</svg><span>Hibi Audio</span>';
 b.onclick=()=>{$('playerMenu').hidden=true;window.hbp('audio9')};
 $('sleepAction').after(b);
}
// Single menu entry at top right: move existing button without changing handlers.
const head=$('now').querySelector('.nowhead'), title=$('now').querySelector('.titleRow');
if(head&&title){const like=$('like'),more=$('more');head.append(more);title.append(like)}

for(const type of ['touchstart','touchmove','touchend'])actions.addEventListener(type,e=>e.stopPropagation(),{passive:true});
window.hbDeckOptions=(panel,cfg,commit)=>{
 const heading=document.createElement('h3');heading.textContent='Color de Deck';
 const colors=document.createElement('div');colors.className='cxPal';
 palettes.forEach(([name,color],i)=>{
  const b=document.createElement('button');b.textContent=name;
  b.style.borderLeft='8px solid '+color;b.setAttribute('aria-pressed',String((cfg.tint||0)===i));
  b.onclick=()=>{cfg.tint=i;commit()};colors.append(b);
 });
 panel.append(heading,colors);
};
let active=false;
window.hbDeckApply=(on,tint)=>{
 const [,night,day]=palettes[tint]||palettes[0];
 root.style.setProperty('--deck-night',night);root.style.setProperty('--deck-day',day);
 if(active===on)return;
 active=on;
 for(const [node,original,deck] of glyphs)node.innerHTML=on?deck:original;
 greeting.hidden=reels.hidden=!on;
 if(on)greet();
};
const cfg=get('hb-comic',{})||{};
window.hbDeckApply(root.classList.contains('deck79'),cfg.tint);
document.querySelector('nav [data-view="home"]').addEventListener('click',()=>{if(active)greet()});
})();