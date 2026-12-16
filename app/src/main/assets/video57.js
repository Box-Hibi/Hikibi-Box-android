(()=>{'use strict';
const panel=$('immersive'),info=panel.querySelector('.immersiveInfo'),box=document.createElement('div');box.id='hbVideoLyrics57';box.setAttribute('aria-hidden','true');box.innerHTML='<div class="hbVideoOld"></div><div class="hbVideoNow"></div><div class="hbVideoNext"></div>';panel.append(box);
const [oldLine,nowLine,nextLine]=box.children;
const style=document.createElement('style');style.textContent=`
#immersive #hbVideoLyrics57{position:absolute;left:26px;right:26px;bottom:max(30px,env(safe-area-inset-bottom));z-index:3;pointer-events:none;opacity:0;transform:translateY(12px);transition:opacity .42s ease,transform .42s ease;display:flex;flex-direction:column;gap:12px;text-align:left;color:#fff;max-height:38%;overflow:hidden}
#immersive.hbQuiet[data-hb-timed-lyrics="1"] #hbVideoLyrics57{opacity:1;transform:translateY(0)}
#immersive #hbVideoLyrics57>div{overflow-wrap:anywhere;text-wrap:pretty;line-height:1.24;font-weight:750;letter-spacing:-.025em;text-shadow:0 2px 18px #000b}
#immersive .hbVideoOld{font-size:clamp(15px,4.4vw,22px);opacity:.28}
#immersive .hbVideoNow{font-size:clamp(24px,7vw,36px);opacity:1}
#immersive .hbVideoNext{font-size:clamp(17px,5.2vw,26px);opacity:.47}
#immersive .hbVideoNow.hbVideoEnter{animation:hbVideoLine57 .16s cubic-bezier(.2,.8,.2,1)}
@keyframes hbVideoLine57{from{opacity:.28;transform:translateY(10px)}to{opacity:1;transform:translateY(0)}}
#immersive .hbVideoWord{opacity:.48;transition:opacity .06s ease}
#immersive .hbVideoWord.sung{opacity:1}
@media(orientation:landscape){#immersive #hbVideoLyrics57{left:6%;right:6%;bottom:20px;max-height:46%;gap:5px}#immersive .hbVideoNow{font-size:clamp(20px,4.4vh,30px)}#immersive .hbVideoOld,#immersive .hbVideoNext{font-size:clamp(14px,3.2vh,21px)}}
@media(prefers-reduced-motion:reduce){#immersive #hbVideoLyrics57,#immersive .hbVideoWord{transition:none}#immersive .hbVideoNow.hbVideoEnter{animation:none}}
`;document.head.append(style);
let sungCount=0;let track='',token=0,timed=[],last=-2,playing=false,lastRequest=0;const cache=new Map();
function parse(raw){const text=String(raw||''),offset=Number(text.match(/\[offset:([+-]?\d+)\]/i)?.[1]||0),out=[];const toMs=(m,s)=>Math.max(0,Math.round((Number(m)*60+Number(s.replace(',','.')))*1000+offset));let enhanced=[];try{enhanced=window.hbParseEnhanced?.(text)||[]}catch{}for(const row of text.split(/\r?\n/)){const tags=[...row.matchAll(/\[(\d+):(\d+(?:[.,]\d+)?)\]/g)];if(!tags.length)continue;const body=row.slice(tags[tags.length-1].index+tags[tags.length-1][0].length).replace(/<\d+:\d+(?:[.,]\d+)?>/g,'').trim();if(!body)continue;for(const tag of tags){const ms=toMs(tag[1],tag[2]);out.push({ms,text:body,words:enhanced.find(x=>x.ms===ms)?.words||[]})}}return out.sort((a,b)=>a.ms-b.ms)}
function reset(){timed=[];last=-2;for(const el of box.children)el.replaceChildren();panel.dataset.hbTimedLyrics='0';panel.classList.remove('hbQuiet')}
function accept(raw){timed=parse(raw);last=-2;panel.dataset.hbTimedLyrics=timed.length?'1':'0';if(timed.length){render(position);window.hbWakeLyrics79?.();window.hbVideoShowControls?.()}else panel.classList.remove('hbQuiet')}
function request(){if(panel.hidden||!current)return;const url=current.url;if(url===track)return;track=url;reset();const id=++token;const saved=get('hb-word-lrc:'+url,'');if(saved){accept(saved);return}if(cache.has(url)){accept(cache.get(url));return}if(window.hbConnected===false)return;lastRequest=Date.now();N?.lyrics(current.title,current.artist||'','video57-'+id,Math.round((duration||current.duration*1000||0)/1000))}
window.hbVideoRender58=ms=>render(ms);function render(ms){if(panel.hidden||!timed.length)return;let lo=0,hi=timed.length-1,idx=-1;while(lo<=hi){const mid=(lo+hi)>>1;if(timed[mid].ms<=ms){idx=mid;lo=mid+1}else hi=mid-1}if(idx!==last){last=idx;oldLine.textContent=timed[idx-1]?.text||'';nextLine.textContent=timed[idx+1]?.text||'';nowLine.replaceChildren();sungCount=0;const line=timed[idx];if(line?.words?.length){for(const w of line.words){const span=document.createElement('span');span.className='hbVideoWord';span.dataset.ms=w.ms;span.textContent=w.text;nowLine.append(span)}}else nowLine.textContent=line?.text||'♪';nowLine.classList.remove('hbVideoEnter');void nowLine.offsetWidth;nowLine.classList.add('hbVideoEnter')}const words=nowLine.children;
while(sungCount<words.length&&ms>=Number(words[sungCount].dataset.ms))words[sungCount++].classList.add('sung');
while(sungCount&&ms<Number(words[sungCount-1].dataset.ms))words[--sungCount].classList.remove('sung')}
const receive=window.receive;window.receive=(ev,d)=>{if(ev.startsWith('videoLyrics57:')){if(ev==='videoLyrics57:video57-'+token&&current?.url===track&&!panel.hidden){if(cache.size>=24)cache.delete(cache.keys().next().value);if(parse(d).length)cache.set(track,d);accept(d)}return}receive(ev,d);if(ev==='progress'){playing=!!d.playing;if(!panel.hidden){request()}}else if(ev==='started'||ev==='ready'){if(!panel.hidden){request();render(position)}}else if(ev==='playing'){playing=!!d;if(!playing&&!panel.hidden)window.hbVideoShowControls?.()}else if(ev==='network'&&!panel.hidden&&window.hbConnected!==false&&!timed.length&&Date.now()-lastRequest>5000){track='';request()}};
new MutationObserver(()=>{if(panel.hidden){track='';++token;reset()}else{request();render(position)}}).observe(panel,{attributes:true,attributeFilter:['hidden']});
panel.addEventListener('click',e=>{if(e.target.closest('button'))return;if(panel.dataset.hbTimedLyrics==='1'&&playing&&panel.classList.contains('hbQuiet'))window.hbVideoShowControls?.()});
})();