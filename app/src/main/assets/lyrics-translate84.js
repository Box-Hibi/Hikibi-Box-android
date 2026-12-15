(()=>{'use strict';
const panel=$('lyricsPanel'),box=$('lyrics'),btn=document.createElement('button'),msg=document.createElement('small');
btn.id='hbTranslate84';btn.textContent='Traducir';msg.id='hbTranslate84Status';msg.setAttribute('role','status');panel.querySelector('.karaokeTools').append(btn);panel.querySelector('.karaokeTools').after(msg);
let token=0,request=null;
function reset(){if(request)N?.cancelLyricsTranslation84();token++;request=null;for(const x of box.querySelectorAll('.hbTranslation84'))x.remove();btn.disabled=false;btn.textContent='Traducir';msg.textContent=''}
btn.onclick=()=>{
 if(request||box.querySelector('.hbTranslation84')){reset();return}
 if(!current||box.hidden)return;
 const nodes=[...box.children].filter(e=>e.tagName==='P'||e.classList.contains('plainLyrics'));
 if(!nodes.length||nodes.some(e=>e.textContent==='No hay letras disponibles.')){msg.textContent='Se necesitan letras disponibles.';return}
 const originals=nodes.map(e=>e.textContent.trim());
 if(!originals.some(t=>t&&t!=='♪'))return;
 const id=String(++token);request={id,url:current.url,nodes};
 btn.textContent='Cancelar';msg.textContent='Traduciendo. Puede requerir descargar un modelo de idioma…';
 N?.translateLyrics84(JSON.stringify(originals),get('hb-language52','es'),id)
};
const previous=window.receive;window.receive=(ev,d)=>{
 if(ev!=='lyricsTranslation84')return previous(ev,d);
 if(!request||d.token!==request.id||request.url!==current?.url||panel.hidden)return;
 const q=request;request=null;btn.textContent='Traducir';
 if(d.error){msg.textContent=d.error;return}
 q.nodes.forEach((e,i)=>{if(!e.isConnected||!d.lines?.[i])return;const sub=document.createElement('small');sub.className='hbTranslation84';sub.textContent=d.lines[i];e.append(sub)});
 btn.textContent='Quitar traducción';msg.textContent='';
};
const oldShow=showLyrics;showLyrics=function(s){reset();return oldShow(s)};
const oldReveal=revealLyrics;revealLyrics=function(){reset();return oldReveal()};$('lyricsHint').onclick=revealLyrics;
new MutationObserver(()=>{if(panel.hidden)reset()}).observe(panel,{attributes:true,attributeFilter:['hidden']});
})();