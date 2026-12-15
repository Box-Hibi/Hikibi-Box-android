(()=>{'use strict';
const panel=$('lyricsPanel'),box=$('lyrics'),btn=document.createElement('button'),msg=document.createElement('small');
btn.id='hbTranslate84';btn.textContent='Traducir';msg.id='hbTranslate84Status';msg.setAttribute('role','status');const strip=document.createElement('div');strip.id='hbTranslationBar85';strip.append(btn,msg);box.before(strip);
const languages={es:'Español',en:'English',pt:'Português',ja:'日本語',fr:'Français',de:'Deutsch',it:'Italiano',ko:'한국어',zh:'中文'};
const settings=document.querySelector('.hbLyricsSettings58'),auto=document.createElement('input'),select=document.createElement('select');
auto.type='checkbox';auto.setAttribute('role','switch');auto.checked=get('hb-lyrics-auto85',false);
for(const [code,name] of Object.entries(languages)){const opt=document.createElement('option');opt.value=code;opt.textContent=name;select.append(opt)}
select.value=get('hb-lyrics-target85','es');
if(settings){const group=document.createElement('div');group.className='hbLyricsSize58';const title=document.createElement('b');title.textContent='Traducción de letras';const label=document.createElement('label');label.className='settingsSwitch';const span=document.createElement('span');span.textContent='Traducir automáticamente';label.append(span,auto);const target=document.createElement('label');target.textContent='Idioma de traducción';target.append(select);group.append(title,label,target);settings.append(group)}
window.hbTranslateSettings85=(key,value)=>{if(key==='auto'){put('hb-lyrics-auto85',!!value);auto.checked=!!value}else if(key==='target'&&languages[value]){put('hb-lyrics-target85',value);select.value=value}};
auto.onchange=()=>window.hbTranslateSettings85('auto',auto.checked);select.onchange=()=>window.hbTranslateSettings85('target',select.value);
let token=0,request=null;
function reset(){if(request)N?.cancelLyricsTranslation84();token++;request=null;for(const x of box.querySelectorAll('.hbTranslation84'))x.remove();btn.disabled=false;btn.textContent='Traducir';msg.textContent=''}
function translateNow(){
 if(request||box.querySelector('.hbTranslation84')){reset();return}
 if(!current||box.hidden)return;
 const nodes=[...box.children].filter(e=>e.tagName==='P'||e.classList.contains('plainLyrics'));
 if(!nodes.length||nodes.some(e=>e.textContent==='No hay letras disponibles.')){msg.textContent='Se necesitan letras disponibles.';return}
 const originals=nodes.map(e=>e.textContent.trim());
 if(!originals.some(t=>t&&t!=='♪'))return;
 const id=String(++token);request={id,url:current.url,nodes,originals};
 btn.textContent='Cancelar';msg.textContent='Traduciendo. Puede requerir descargar un modelo de idioma…';
 N?.translateLyrics84(JSON.stringify(originals),get('hb-lyrics-target85','es'),id)
}
btn.onclick=translateNow;
const previous=window.receive;window.receive=(ev,d)=>{
 if(ev!=='lyricsTranslation84')return previous(ev,d);
 if(!request||d.token!==request.id||request.url!==current?.url||panel.hidden)return;
 const q=request;request=null;btn.textContent='Traducir';
 if(d.error){msg.textContent=d.error;return}
 let added=0;q.nodes.forEach((e,i)=>{const translated=String(d.lines?.[i]||'').trim();if(!e.isConnected||!translated||translated===q.originals[i]?.trim())return;const sub=document.createElement('small');sub.className='hbTranslation84';sub.textContent=translated;e.append(sub);added++});
 btn.textContent=added?'Quitar traducción':'Traducir';msg.textContent=added?'':'Las letras ya están en el idioma seleccionado o no requieren traducción.';
};
const oldShow=showLyrics;showLyrics=function(s){reset();const result=oldShow(s);if(get('hb-lyrics-auto85',false)&&!panel.hidden&&s){const expected=token;setTimeout(()=>{if(expected===token&&!panel.hidden&&!request)translateNow()},0)}return result};
const oldReveal=revealLyrics;revealLyrics=function(){reset();return oldReveal()};$('lyricsHint').onclick=revealLyrics;
new MutationObserver(()=>{if(panel.hidden)reset()}).observe(panel,{attributes:true,attributeFilter:['hidden']});
})();