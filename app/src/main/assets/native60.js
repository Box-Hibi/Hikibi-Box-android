(()=>{'use strict';
const group=$('futureSettings');if(!group||!N||typeof N.openNativeSearch60!=='function')return;
const row=document.createElement('button');row.innerHTML='<svg><use href="#glyph-search"/></svg><span><b>Buscador nativo</b><small>Vista previa de la migración Android</small></span><i class="chev"></i>';group.append(row);
row.onclick=()=>N.openNativeSearch60(document.documentElement.dataset.theme==='light');
window.hbNativePick60=(items,i)=>{if(!Array.isArray(items)||!items[i])return;tracks=unique(items);const selected=items[i];openView('search');list($('results'),tracks);$('searchStatus').textContent=tracks.length+' canciones';pick(selected,tracks)};
})();