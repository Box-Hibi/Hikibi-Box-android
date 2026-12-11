(()=>{
const now=$('now'),lyrics=$('lyricsPanel'),reduce=matchMedia('(prefers-reduced-motion: reduce)');
const css=document.createElement('style');css.textContent=`
#now .album img,#miniCover,#immersiveArt{transition:opacity 120ms ease}
#now.hbDragLyrics{touch-action:none}
@media(prefers-reduced-motion:reduce){#now .album img,#miniCover,#immersiveArt{transition:none!important}.hb-scroll-text{animation:none!important}}
`;document.head.append(css);
const previousArt=art;
art=function(img,t){if(!img)return;const source=typeof savedOffline!=='undefined'&&savedOffline[t?.url]?.track?.cachedImage||t?.image||'';if(img.hbSource===source&&((source&&img.hasAttribute('src'))||(!source&&!img.hasAttribute('src'))))return;img.hbSource=source;const animate=!reduce.matches&&['cover','miniCover','immersiveArt'].includes(img.id)&&img.isConnected&&!document.hidden;const before=img.getAttribute('src');previousArt(img,t);if(animate&&before!==img.getAttribute('src')){img.hbFade?.cancel();const expected=img.getAttribute('src');const show=()=>{if(img.getAttribute('src')===expected&&!document.hidden&&!reduce.matches)img.hbFade=img.animate([{opacity:.45},{opacity:1}],{duration:140,easing:'ease-out'})};if(img.complete)show();else img.addEventListener('load',show,{once:true})}};
let playerAnim=null;
function openPlayer(){playerAnim?.cancel();now.hidden=false;if(reduce.matches||document.hidden)return;playerAnim=now.animate([{transform:'translateY(28px) scale(.985)',opacity:.75},{transform:'translateY(0) scale(1)',opacity:1}],{duration:180,easing:'cubic-bezier(.2,.75,.25,1)'})}
function closePlayer(){playerAnim?.cancel();if(reduce.matches||document.hidden){now.hidden=true;return}const animation=now.animate([{transform:'translateY(0)',opacity:1},{transform:'translateY(28px)',opacity:.75}],{duration:140,easing:'ease-in'});playerAnim=animation;animation.onfinish=()=>{if(playerAnim===animation){now.hidden=true;playerAnim=null}}}
$('mini').onclick=openPlayer;$('close').onclick=closePlayer;
let drag=null,frame=0,lyAnimation=null;
function reset(){cancelAnimationFrame(frame);frame=0;lyrics.style.transform='';lyrics.style.willChange='';drag=null}
function paint(y){if(frame)cancelAnimationFrame(frame);frame=requestAnimationFrame(()=>{frame=0;lyrics.style.transform='translateY('+Math.max(0,y)+'px)'})}
function settle(close){const from=lyrics.style.transform||'translateY(0px)';reset();lyAnimation?.cancel();if(reduce.matches){if(close)lyrics.hidden=true;return}lyAnimation=lyrics.animate([{transform:from},{transform:close?'translateY(100%)':'translateY(0)'}],{duration:180,easing:'cubic-bezier(.2,.75,.25,1)'});if(close)lyAnimation.onfinish=()=>{lyrics.hidden=true}}
lyrics.addEventListener('touchstart',e=>{if(reduce.matches||e.touches.length!==1||e.target.closest('button,input'))return;const p=e.touches[0];if(!e.target.closest('.lyGrab,.lyHeader')&&$('lyrics').scrollTop>8)return;lyAnimation?.cancel();drag={x:p.clientX,y:p.clientY,active:false,dy:0}},true);
lyrics.addEventListener('touchmove',e=>{if(!drag)return;const p=e.touches[0],dy=p.clientY-drag.y,dx=p.clientX-drag.x;if(!drag.active){if(Math.abs(dx)>12&&Math.abs(dx)>Math.abs(dy)){reset();return}if(dy<10)return;drag.active=true;lyrics.style.willChange='transform'}if(e.cancelable)e.preventDefault();drag.dy=Math.max(0,dy);paint(drag.dy)},{capture:true,passive:false});
lyrics.addEventListener('touchend',e=>{if(!drag)return;if(!drag.active){reset();return}e.stopImmediatePropagation();settle(drag.dy>75)},{capture:true});
lyrics.addEventListener('touchcancel',()=>{if(drag)settle(false)},true);
let wasHidden=lyrics.hidden;
new MutationObserver(()=>{if(wasHidden&&!lyrics.hidden&&!reduce.matches&&!document.hidden&&!drag){lyAnimation?.cancel();lyAnimation=lyrics.animate([{transform:'translateY(35px)',opacity:.85},{transform:'translateY(0)',opacity:1}],{duration:170,easing:'ease-out'})}if(lyrics.hidden){reset();lyAnimation?.cancel()}wasHidden=lyrics.hidden}).observe(lyrics,{attributes:true,attributeFilter:['hidden']});
document.addEventListener('visibilitychange',()=>{if(document.hidden){reset();playerAnim?.cancel();lyAnimation?.cancel()}});
})();