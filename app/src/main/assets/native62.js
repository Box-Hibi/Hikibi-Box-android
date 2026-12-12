(()=>{'use strict';if(!N?.nativeSearch)return;
const b=document.createElement('button');b.className='secondary';b.textContent='Buscador nativo';b.onclick=()=>N.nativeSearch(document.documentElement.dataset.theme!=="light");$('form').after(b);
const prev=window.receive;window.receive=(ev,d)=>{if(ev!=='nativeSearchPick')return prev(ev,d);const all=Array.isArray(d.tracks)?d.tracks.filter(clean):[];const t=d.tracks?.[d.index];if(t&&all.some(x=>x.url===t.url))pick(t,all);};
})();