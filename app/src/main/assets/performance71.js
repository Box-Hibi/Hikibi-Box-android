(()=>{'use strict';
const root=document.documentElement,reduce=matchMedia('(prefers-reduced-motion: reduce)'),seek=$('seek');let raf=0,last=0,at=0,dur=0,playing=false,lastValue=-1;
const visible=()=>!document.hidden&&!$('now').hidden&&!window.hbUiDormant?.();
function frame(now){raf=0;if(!visible()||!playing||seeking||audioFailed)return;const p=Math.min(dur,Math.round(last+Math.max(0,Math.min(450,now-at))));if(p!==lastValue){lastValue=p;seek.value=p;}raf=requestAnimationFrame(frame)}
function wake(){if(visible()&&playing&&!raf&&!seeking&&!audioFailed)raf=requestAnimationFrame(frame)}
function stop(){if(raf)cancelAnimationFrame(raf);raf=0}
const receive=window.receive;window.receive=function(ev,data){receive(ev,data);if(ev==='progress'){last=Number(data.position)||0;dur=Number(data.duration)||0;at=performance.now();playing=!!data.playing;if(!playing)stop();else wake()}else if(ev==='playing'){playing=!!data;last=Number(position)||0;at=performance.now();if(playing)wake();else stop()}else if(['ended','audioError','sleepEnded'].includes(ev)){playing=false;stop()}};
const startOld=start;start=function(t){stop();playing=false;last=0;dur=0;lastValue=-1;return startOld(t)};
new MutationObserver(()=>{if(visible())wake();else stop()}).observe($('now'),{attributes:true,attributeFilter:['hidden']});
document.addEventListener('visibilitychange',()=>{if(document.hidden)stop();else wake()});seek.addEventListener('change',wake);seek.addEventListener('pointerup',wake);
const css=document.createElement('style');css.textContent='html{scroll-behavior:auto}#now,#lyricsPanel{overscroll-behavior:contain}.rail,.mixRail{overscroll-behavior-x:contain}.rail img,.tile img{decoding:async}.shelf{content-visibility:auto;contain-intrinsic-size:auto 240px}.hbBackground #hbCoverGlow:before,.hbBackground #hbCoverGlow:after{animation-play-state:paused!important}button{-webkit-tap-highlight-color:transparent}#homeSearch{box-sizing:border-box}';document.head.append(css);
const originalView=openView;openView=function(v){const previous=view,r=originalView(v),el=$(v+'View');if(previous!==v&&el&&!el.hidden&&!reduce.matches&&!document.hidden&&!window.hbUiDormant?.()){el.hbTransition?.cancel();el.hbTransition=el.animate([{opacity:1,transform:'translate3d(0,8px,0)'},{opacity:1,transform:'translate3d(0,0,0)'}],{duration:180,easing:'cubic-bezier(.2,.8,.2,1)'})}return r};
})();