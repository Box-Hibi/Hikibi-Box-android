(()=>{const panel=$('lyricsPanel'),box=$('lyrics');let karaoke=false,hasWords=false,playing=false,timer,gesture,rawTrack=null,rawText='',lastMs=0;
function parseEnhanced(raw){try{const native=N?.parseEnhanced67(raw);if(native){const value=JSON.parse(native);if(Array.isArray(value))return value}}catch{}const offset=Number(raw.match(/\[offset:([+-]?\d+)\]/i)?.[1]||0);const ms=(m,s)=>Math.max(0,Math.round((Number(m)*60+Number(s.replace(',','.')))*1000+offset));const out=[];for(const row of raw.split(/\r?\n/)){const line=row.match(/^\s*\[(\d+):(\d+(?:[.,]\d+)?)\]/);if(!line)continue;const body=row.slice(line[0].length);const tags=[...body.matchAll(/<(\d+):(\d+(?:[.,]\d+)?)>/g)];if(!tags.length)continue;const words=[];if(body.slice(0,tags[0].index).trim())continue;for(let i=0;i<tags.length;i++){const a=tags[i],text=body.slice(a.index+a[0].length,tags[i+1]?.index??body.length);if(text.trim())words.push({ms:ms(a[1],a[2]),text});}if(words.length&&words.every((w,i)=>!i||w.ms>=words[i-1].ms))out.push({ms:ms(line[1],line[2]),words});}return out.sort((a,b)=>a.ms-b.ms)}
function setMode(){const b=$('karaokeMode');b.textContent=karaoke?'Karaoke ✓':'Karaoke';b.setAttribute('aria-pressed',String(karaoke));panel.classList.toggle('karaokeOn',karaoke);$('lyricsMode').textContent=karaoke?'KARAOKE':'LETRAS'}
function showControls(){panel.classList.remove('quietLyrics');clearTimeout(timer)}
function render(raw){rawText=String(raw||'');rawTrack=current?.url;const timed=parseEnhanced(rawText);const clean=rawText.replace(/<\d+:\d+(?:[.,]\d+)?>/g,'');originalShow(clean);hasWords=timed.some(l=>l.words.length>1);$('karaokeMode').disabled=!hasWords;karaoke=hasWords;setMode();if(lines.length&&lines[0].ms>0){lines.unshift({ms:0,text:'♪'});const p=document.createElement('p');p.textContent='♪';box.prepend(p)}Array.from(box.children).forEach((el,i)=>{if(!lines[i])return;el.dataset.index=i;const t=timed.find(x=>x.ms===lines[i].ms);if(t&&t.words.map(w=>w.text).join('').trim()===lines[i].text.trim()){el.replaceChildren();for(const w of t.words){const sp=document.createElement('span');sp.className='karaokeWord';sp.dataset.ms=w.ms;sp.textContent=w.text;el.append(sp)}}el.onclick=()=>{if(!lines[i])return;lyricManualUntil=0;N?.seek(lines[i].ms);activeLine=-1;syncLyrics(lines[i].ms);showControls()}});activeLine=-1;syncLyrics(position)}
const originalShow=showLyrics;showLyrics=function(s){render(s)};
const originalSync=syncLyrics;
let lastLine=null,words=[],cursor=-1;
syncLyrics=function(ms){
 originalSync(ms);
 if(!karaoke||panel.hidden)return;
 const line=box.children[activeLine];
 if(!line)return;
 if(lastLine!==line||words.length&&!line.contains(words[0])){
   lastLine=line;words=Array.from(line.querySelectorAll('.karaokeWord'));cursor=-1;
   for(const w of words)w.classList.remove('sung','wordNow');
 }
 let next=cursor;
 while(next+1<words.length&&Number(words[next+1].dataset.ms)<=ms)next++;
 while(next>=0&&Number(words[next].dataset.ms)>ms)next--;
 if(cursor===next)return;
 words[cursor]?.classList.remove('wordNow');
 for(let i=Math.min(next,cursor)+1;i<=Math.max(next,cursor);i++)words[i].classList.toggle('sung',i<=next);
 words[next]?.classList.add('wordNow');cursor=next;
};
centerLyric=function(i){const el=box.children[Math.max(0,i)];if(el)box.scrollTo({top:Math.max(0,el.offsetTop-box.clientHeight*.27),behavior:'smooth'})};
window.hbPrepareLyricsControls=()=>{playing=$('play').querySelector('use')?.getAttribute('href')==='#glyph-pause';if(current){$('lyricsTitle').textContent=current.title;$('lyricsArtist').textContent=current.artist||'';art($('lyArt'),current)}update(true)};
const originalReveal=revealLyrics;revealLyrics=function(){if(!current)return;window.hbPrepareLyricsControls();originalReveal();karaoke=false;hasWords=false;$('karaokeMode').disabled=true;setMode();art($('lyArt'),current);box.scrollTop=0;showControls();const saved=get('hb-word-lrc:'+current.url,'');if(saved){++lyToken;render(saved)}};
$('lyricsHint').onclick=revealLyrics;
$('karaokeMode').onclick=()=>{if(!hasWords)return;karaoke=!karaoke;setMode();syncLyrics(position);showControls()};
$('karaokeImport').onclick=()=>$('karaokeFile').click();$('karaokeFile').onchange=async e=>{const file=e.target.files[0],url=current?.url;e.target.value='';if(!file||!url)return;if(file.size>1024*1024){$('lyricsHelp').textContent='Archivo demasiado grande';return}const raw=await file.text();if(current?.url!==url)return;if(!parseEnhanced(raw).some(l=>l.words.length>1)){$('lyricsHelp').textContent='El archivo no contiene tiempos por palabra';return}put('hb-word-lrc:'+url,raw);++lyToken;render(raw);karaoke=true;setMode();syncLyrics(position)};
for(const [a,b] of [['lyPlay','play'],['lyPrev','prev'],['lyNext','next'],['lyShuffle','shuffle'],['lyRepeat','repeat'],['lyMore','more']])$(a).onclick=()=>{showControls();if(a==='lyMore')panel.hidden=true;$(b).click();update()};
$('lyQueue').onclick=()=>{panel.hidden=true;$('queueAction').click()};
$('lySeek').oninput=()=>{$('lyPos').textContent=time($('lySeek').value/1000)};$('lySeek').onchange=()=>{N?.seek(Number($('lySeek').value));showControls()};
function update(force=false){if(panel.hidden&&!force)return;const p=$('lySeek');if(!p.matches(':active')){p.max=Math.max(1,duration||current?.duration*1000||1);p.value=position}const pos=time(position/1000),dur=time((duration||current?.duration*1000||0)/1000),glyph=playing?'pause':'play';if($('lyPos').textContent!==pos)$('lyPos').textContent=pos;if($('lyDur').textContent!==dur)$('lyDur').textContent=dur;if($('lyPlay').querySelector('use')?.getAttribute('href')!=='#glyph-'+glyph)icon($('lyPlay'),glyph);$('lyShuffle').classList.toggle('on',shuffle);$('lyRepeat').classList.toggle('on',repeat!==0);$('lyRepeat').dataset.repeat=repeat===2?'1':''}
const receive=window.receive;window.receive=(e,d)=>{receive(e,d);if(e==='playing')playing=!!d;if(e==='progress'){playing=!!d.playing;lastMs=Number(d.position);/* The shared lyrics clock updates words and lines. */}if(['progress','playing','ready','started','artwork'].includes(e))update()};
panel.addEventListener('touchstart',e=>{const p=e.touches[0];gesture={x:p.clientX,y:p.clientY,top:box.scrollTop,head:!!e.target.closest('.lyHeader,.lyGrab')}},{passive:true});panel.addEventListener('touchend',e=>{if(!gesture)return;const p=e.changedTouches[0];if(p.clientY-gesture.y>75&&Math.abs(p.clientX-gesture.x)<60&&(gesture.head||gesture.top<8)){panel.hidden=true;clearTimeout(timer)}gesture=null},{passive:true});box.addEventListener('click',e=>{if(panel.classList.contains('quietLyrics'))showControls();else showControls()});
window.hbParseEnhanced=parseEnhanced;
})();