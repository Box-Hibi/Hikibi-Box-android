// Keep the original spiral. The launch screen animates only once.
(()=>{
 const prefs=get('nova-ui',{})||{},boot=$('hbBootCover');
 if(prefs.intro===false||prefs.motion12===false||matchMedia('(prefers-reduced-motion: reduce)').matches){
   boot?.remove();return
 }
 const layer=document.createElement('button');
 layer.id='hbIntro';layer.type='button';layer.setAttribute('aria-label','Saltar animación');
 layer.innerHTML='<svg viewBox="0 0 1024 1024" aria-hidden="true"><path pathLength="1" fill="none" stroke="currentColor" stroke-width="76" stroke-linecap="round" d="M855 545 A343 343 0 0 0 169 545 A275 275 0 0 0 718 545 A206 206 0 0 0 306 545 A137 137 0 0 0 580 545 A68 68 0 0 0 444 545"/></svg>';
 document.body.append(layer);boot?.remove();
 function finish(){
   if(!layer.isConnected)return;
   layer.remove();document.dispatchEvent(new Event('hbIntroDone85'))
 }
 layer.addEventListener('click',finish,{once:true});
 setTimeout(finish,1420)
})();
