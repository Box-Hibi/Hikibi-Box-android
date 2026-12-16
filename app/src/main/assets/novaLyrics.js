(()=>{
'use strict';
const panel=$('lyricsPanel'),video=$('immersive'),box=$('hbVideoLyrics57');
const style=document.createElement('style');
style.textContent=`
#lyricsPanel.novaFocus:not([hidden]){display:flex!important;flex-direction:column!important}
#lyricsPanel.novaFocus:not([hidden])>:not(#lyrics){display:none!important}
#lyricsPanel.novaFocus #lyrics{width:100%!important;flex:1!important;box-sizing:border-box}
#immersive.hbQuiet[data-hb-timed-lyrics="1"] #hbVideoLyrics57{
 pointer-events:auto!important;touch-action:none;user-select:none;-webkit-user-select:none;-webkit-touch-callout:none;
 width:fit-content;max-width:calc(100% - 40px);right:auto;box-sizing:border-box;
}
#immersive #hbVideoLyrics57{--novaBase:clamp(24px,7vw,36px);max-height:calc(100% - 24px)!important}
@media(orientation:landscape){#immersive #hbVideoLyrics57{--novaBase:clamp(23px,5.8vh,34px)}}
#immersive #hbVideoLyrics57 .hbVideoNow{font-size:calc(var(--novaBase) * var(--hbLyricScale58,1) * var(--novaZoom,1))!important;flex:none}
#immersive #hbVideoLyrics57 :is(.hbVideoOld,.hbVideoNext){font-size:calc(var(--novaBase) * .66 * var(--novaZoom,1))!important;min-height:0;overflow:hidden}
#immersive #hbVideoLyrics57.novaHeld{background:#16112499;outline:2px solid #d6c0ff;border-radius:10px;transition:none}
#immersive #hbVideoLyrics57.novaPlaced{bottom:auto!important;right:auto!important}
`;
document.head.append(style);
let timer,consume=false;
const pointers=new Set();
function focus(on){
 if(panel.classList.contains('novaFocus')===on)return;
 panel.classList.toggle('novaFocus',on);
 if(!panel.hidden&&activeLine>=0&&Date.now()>lyricManualUntil)centerLyric(activeLine);
}
function restart(){
 clearTimeout(timer);
 if(!panel.hidden&&!document.hidden&&!pointers.size)timer=setTimeout(()=>focus(true),4000);
}
function reset(){
 pointers.clear();consume=false;focus(false);restart();
}
new MutationObserver(reset).observe(panel,{attributes:true,attributeFilter:['hidden']});
panel.addEventListener('pointerdown',e=>{
 pointers.add(e.pointerId);clearTimeout(timer);
 consume=panel.classList.contains('novaFocus');
},true);
function release(e){
 if(!pointers.delete(e.pointerId))return;
 if(consume&&e.type==='pointerup')focus(false);
 restart();
}
window.addEventListener('pointerup',release,true);
window.addEventListener('pointercancel',release,true);
panel.addEventListener('click',e=>{
 const wake=consume||panel.classList.contains('novaFocus');
 consume=false;focus(false);restart();
 if(wake){e.preventDefault();e.stopImmediatePropagation()}
},true);
panel.addEventListener('keydown',()=>{consume=false;focus(false);restart()},true);
panel.addEventListener('input',restart,true);
$('lyrics').addEventListener('touchmove',()=>{if(!panel.classList.contains('novaFocus'))restart()},{passive:true});
document.addEventListener('visibilitychange',reset);
reset();

const clamp=(n,max)=>Math.max(0,Math.min(max,n));
let drag=null,held=false,ignoreUntil=0,frame=0,layoutKey='',pos=null;
const fingers=new Map();
let pinch=null,zoom=1,zoomKey='',badgeTimer,lastTap=null;
const badge=document.createElement('output');
badge.style.cssText='position:absolute;left:50%;top:8%;transform:translateX(-50%);padding:6px 14px;border-radius:24px;background:#101018dd;color:white;z-index:20;pointer-events:none;font:600 15px sans-serif';
badge.hidden=true;video.append(badge);
function setZoom(value,show){
 zoom=Math.max(.6,Math.min(2.5,Number(value)||1));
 box.style.setProperty('--novaZoom',String(zoom));
 if(show){
   badge.textContent=Math.round(zoom*100)+'%';badge.hidden=false;
   clearTimeout(badgeTimer);badgeTimer=setTimeout(()=>badge.hidden=true,850);
 }
}
function distance(){
 const [a,b]=fingers.values();
 return Math.max(1,Math.hypot(a.x-b.x,a.y-b.y));
}
box.addEventListener('pointerdown',e=>{
 if(e.pointerType!=='touch')return;
 fingers.set(e.pointerId,{x:e.clientX,y:e.clientY,time:performance.now()});
 if(fingers.size<2)return;
 e.stopImmediatePropagation();
 box.setPointerCapture(e.pointerId);
 if(fingers.size===2){
   end(false);place();lastTap=null;
   pinch={start:distance(),scale:zoom};
 }
},true);
box.addEventListener('pointermove',e=>{
 const f=fingers.get(e.pointerId);
 if(!f)return;
 if(Math.hypot(f.x-e.clientX,f.y-e.clientY)>4)f.moved=true;
 f.x=e.clientX;f.y=e.clientY;
 if(pinch&&fingers.size===2){
   e.stopImmediatePropagation();
   setZoom(pinch.scale*distance()/pinch.start,true);schedule();
 }
},true);
function lift(e){
 const f=fingers.get(e.pointerId);
 if(!f)return;
 fingers.delete(e.pointerId);
 if(pinch){
   ignoreUntil=performance.now()+450;
   if(fingers.size<2){
     if(e.type==='pointerup')put(zoomKey,zoom);else setZoom(pinch.scale,false);
     pinch=null;schedule();
   }
   lastTap=null;return;
 }
 if(e.type!=='pointerup'||held||f.moved||performance.now()-f.time>260||performance.now()<ignoreUntil)return;
 if(lastTap&&f.time-lastTap.time<330&&Math.hypot(f.x-lastTap.x,f.y-lastTap.y)<40){
   clearTimeout(lastTap.timer);lastTap=null;setZoom(1,true);put(zoomKey,zoom);schedule();
 }else{
   lastTap=f;
   f.timer=setTimeout(()=>{if(lastTap===f){lastTap=null;if(!video.hidden&&!pinch)window.hbVideoShowControls?.()}},335);
 }
}
for(const type of ['pointerup','pointercancel','lostpointercapture'])box.addEventListener(type,lift,true);

function limits(){
 const w=video.clientWidth,h=video.clientHeight;
 return {x:Math.max(0,w-box.offsetWidth-24),y:Math.max(0,h-box.offsetHeight-24),
 key:'nova-caption-'+(w>h?'wide':'tall')};
}
function place(){
 frame=0;
 if(video.hidden||!video.classList.contains('hbQuiet'))return;
 const m=limits();
 if(m.key!==layoutKey){
   layoutKey=m.key;zoomKey=m.key+'-zoom';setZoom(get(zoomKey,1),false);pos=get(layoutKey,null);
   if(!pos||!Number.isFinite(pos.x)||!Number.isFinite(pos.y))pos=null;
 }
 if(held&&drag){
   pos={x:m.x?clamp(drag.x-drag.dx-12,m.x)/m.x:.5,y:m.y?clamp(drag.y-drag.dy-12,m.y)/m.y:.5};
 }
 box.classList.toggle('novaPlaced',!!pos);
 box.style.left=pos?Math.round(12+m.x*clamp(pos.x,1))+'px':'';
 box.style.top=pos?Math.round(12+m.y*clamp(pos.y,1))+'px':'';
}
function schedule(){if(!frame)frame=requestAnimationFrame(place)}
function end(cancel){
 if(!drag)return;
 clearTimeout(drag.timer);
 if(held){
   if(!cancel){place();if(pos)put(layoutKey,pos)}
   else layoutKey='';
   ignoreUntil=performance.now()+500;
 }
 drag=null;held=false;box.classList.remove('novaHeld');schedule();
}
box.addEventListener('pointerdown',e=>{
 if(drag||!e.isPrimary||e.button!==0)return;
 ignoreUntil=0;
 box.setPointerCapture(e.pointerId);
 drag={id:e.pointerId,x:e.clientX,y:e.clientY};
 drag.timer=setTimeout(()=>{
   const r=box.getBoundingClientRect();
   drag.dx=drag.x-r.left;drag.dy=drag.y-r.top;
   held=true;box.classList.add('novaHeld');
 },420);
});
box.addEventListener('pointermove',e=>{
 if(!drag||drag.id!==e.pointerId)return;
 if(!held){if(Math.hypot(e.clientX-drag.x,e.clientY-drag.y)>12)end(true);return}
 drag.x=e.clientX;drag.y=e.clientY;schedule();
});
for(const type of ['pointerup','pointercancel','lostpointercapture'])box.addEventListener(type,e=>{
 if(drag?.id===e.pointerId)end(type!=='pointerup');
});
box.addEventListener('contextmenu',e=>e.preventDefault());
video.addEventListener('click',e=>{
 if(held||pinch||lastTap||performance.now()<ignoreUntil){e.preventDefault();e.stopImmediatePropagation()}
},true);
new MutationObserver(()=>{
 if(video.hidden||!video.classList.contains('hbQuiet')){end(true);pinch=null;fingers.clear();lastTap=null;badge.hidden=true;}
 else schedule();
}).observe(video,{attributes:true,attributeFilter:['hidden','class']});
window.addEventListener('resize',()=>{end(true);pinch=null;fingers.clear();schedule()});
if(window.ResizeObserver){const ro=new ResizeObserver(schedule);ro.observe(box);ro.observe(video)}
})();
