(()=>{
const defaults={mono7:false,room7:false,mix7:false,orbit7:false,wet7:35,size7:55,damp7:30,width7:50,pan7:50,depth7:65,period7:8,pre7:0,pitch7:0,normalize:false,limiter:false,useTen:false,ten:[0,0,0,0,0,0,0,0,0,0],gapless:false,crossfadeEnabled:true,crossfadeSeconds:5,enabled:false,bands:[0,0,0,0,0],speed:1,preservePitch:true,bassEnabled:false,bass:400,spatialEnabled:false,spatial:500,loudEnabled:false,loudGain:200};
let cfg={...defaults,...get('hb-eq',{})};if(!get('hb-crossfade-restored-v48',false)){cfg.crossfadeEnabled=true;put('hb-eq',cfg);put('hb-crossfade-restored-v48',true)}if(!Array.isArray(cfg.bands)||cfg.bands.length!==5)cfg.bands=[0,0,0,0,0];
let timer;function save(){put('hb-eq',cfg);clearTimeout(timer);timer=setTimeout(()=>{N?.audioEffects(JSON.stringify(cfg));N?.crossfadeSettings(cfg.crossfadeEnabled,Math.round(cfg.crossfadeSeconds));if(typeof refreshUpcoming==='function')refreshUpcoming(true)},120)}
const lab=document.createElement('section');lab.id='hbLab38';lab.hidden=true;document.body.append(lab);
const style=document.createElement('style');style.textContent=`
#hbLab38:not([hidden]){display:block;position:fixed;inset:0;z-index:9999;background:var(--bg,#000);color:var(--fg,#fff);overflow:auto}
#hbLab38 .labWrap{max-width:480px;margin:auto;padding:0 16px 90px}
#hbLab38 header{display:flex;align-items:center;justify-content:space-between;position:sticky;top:0;z-index:2;background:var(--bg,#000);padding:16px 0}
#hbLab38 header h2{margin:0;font-size:22px}#hbLab38 small{display:block;color:var(--mut,#999);font-size:12px}
#hbLab38 .labCard{background:var(--card,#222);border:1px solid var(--line,#333);border-radius:22px;padding:16px;margin:14px 0}
#hbLab38 .labHead{display:flex;align-items:center;gap:12px}#hbLab38 .labHead>span{flex:1}#hbLab38 .labHead strong{font-size:16px}
#hbLab38 .labIcon{width:38px;height:38px;border-radius:12px;background:var(--soft,#333);display:grid;place-items:center;font-size:21px}
#hbLab38 .labBody{margin-top:15px}#hbLab38 .labCard.off .labBody{opacity:.35;pointer-events:none}
#hbLab38 .labRow{display:flex;justify-content:space-between;margin:8px 0}#hbLab38 input[type=range]{width:100%;accent-color:var(--fg,#fff)}
#hbLab38 .labBands{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));position:relative;height:200px}
#hbLab38 .labBands svg{position:absolute;inset:0;width:100%;height:160px;pointer-events:none}
#hbLab38 .labBand{display:flex;flex-direction:column;align-items:center;font-size:11px;z-index:1}
#hbLab38 .labBand input{writing-mode:vertical-lr;direction:rtl;width:25px;height:160px;margin:0}
#hbLab38 .labChips{display:flex;overflow:auto;gap:7px;margin-top:14px;padding-bottom:4px}
#hbLab38 .labChips button,#hbLab38 .labClose{border:1px solid var(--line,#444);border-radius:99px;padding:9px 15px;white-space:nowrap;background:var(--soft,#333);color:var(--fg,#fff)}
#hbLab38 .labChips .on{background:var(--fg,#fff);color:var(--bg,#000)}
#hbLab38 .labReset{position:sticky;bottom:0;width:100%;padding:15px;border-radius:18px;background:var(--soft,#333);color:var(--fg,#fff)}
#hbLab38 input[type=checkbox]{appearance:none;width:51px;height:31px;border-radius:40px;background:#7775;position:relative;flex:none}
#hbLab38 input[type=checkbox]:after{content:'';position:absolute;left:2px;top:2px;width:27px;height:27px;background:#fff;border-radius:50%;transition:.2s}
#hbLab38 input[type=checkbox]:checked{background:var(--fg,#fff)}#hbLab38 input[type=checkbox]:checked:after{transform:translateX(20px);background:var(--bg,#000)}
`;document.head.append(style);
function elem(tag,cls,txt){const e=document.createElement(tag);if(cls)e.className=cls;if(txt)e.textContent=txt;return e}
function draw(){cfg={...defaults,...get('hb-eq',{})};lab.replaceChildren();const wrap=elem('div','labWrap');lab.append(wrap);const header=elem('header'),title=elem('h2','','Hibi Audio');title.append(elem('small','','Laboratorio de audio'));const close=elem('button','labClose','×');close.onclick=()=>lab.hidden=true;header.append(title,close);wrap.append(header,elem('small','','Procesamiento de audio en el reproductor. Los efectos de Android dependen de tu dispositivo.'));
function card(title,desc,ico,key){const c=elem('section','labCard'),h=elem('div','labHead'),i=elem('div','labIcon',ico),t=elem('span');t.append(elem('strong','',title),elem('small','',desc));h.append(i,t);const body=elem('div','labBody');if(key){const n=elem('input');n.type='checkbox';n.checked=!!cfg[key];n.setAttribute('aria-label','Activar '+title);c.classList.toggle('off',!n.checked);n.onchange=()=>{cfg[key]=n.checked;c.classList.toggle('off',!n.checked);save()};h.append(n)}c.append(h,body);wrap.append(c);return body}
function range(body,key,label,min,max,step,scale,fmt){const row=elem('div','labRow'),v=elem('b','',fmt(cfg[key]/scale)),n=elem('input');row.append(elem('span','',label),v);n.type='range';n.min=min;n.max=max;n.step=step;n.value=cfg[key]/scale;n.oninput=()=>{cfg[key]=Number(n.value)*scale;v.textContent=fmt(+n.value);save()};body.append(row,n);return n}
const eq=card('Ecualizador','Cinco bandas con curva gráfica','∿','enabled'),bands=elem('div','labBands'),ns='http://www.w3.org/2000/svg',svg=document.createElementNS(ns,'svg'),path=document.createElementNS(ns,'path');svg.setAttribute('viewBox','0 0 300 160');svg.setAttribute('preserveAspectRatio','none');path.setAttribute('fill','none');path.setAttribute('stroke','currentColor');path.setAttribute('stroke-width','2');svg.append(path);bands.append(svg);eq.append(bands);const sliders=[],labels=[],chips=elem('div','labChips');eq.append(chips);const presets={Plano:[0,0,0,0,0],Graves:[6,4,0,0,0],Voces:[-2,1,4,3,0],Chill:[3,2,0,-1,-2],Balance:[2,1,0,1,2],Extremo:[8,5,-2,5,8]};
function update(){const pts=cfg.bands.map((v,i)=>[30+i*60,11+(12-v)*138/24]);let d='M'+pts[0].join(' ');for(let i=0;i<4;i++){const a=pts[i],b=pts[i+1],m=(a[0]+b[0])/2;d+=' C'+m+' '+a[1]+' '+m+' '+b[1]+' '+b.join(' ')}path.setAttribute('d',d);sliders.forEach((n,i)=>{n.value=cfg.bands[i];labels[i].textContent=cfg.bands[i]+' dB'});for(const b of chips.children)b.classList.toggle('on',JSON.stringify(presets[b.textContent])===JSON.stringify(cfg.bands))}
['Graves','Med. bajos','Medios','Med. altos','Agudos'].forEach((name,i)=>{const b=elem('div','labBand'),n=elem('input'),v=elem('small');n.type='range';n.min=-12;n.max=12;n.step=1;n.setAttribute('aria-label',name);n.oninput=()=>{cfg.bands[i]=+n.value;update();save()};sliders.push(n);labels.push(v);b.append(n,elem('b','',name),v);bands.append(b)});
for(const [name,values] of Object.entries(presets)){const b=elem('button','',name);b.onclick=()=>{cfg.bands=values.slice();update();save()};chips.append(b)}update();
range(card('Simulador envolvente','Virtualización estéreo; no es Dolby Atmos','◎','spatialEnabled'),'spatial','Intensidad',0,100,1,10,v=>v+'%');
range(card('Refuerzo de graves','Aumenta frecuencias bajas','∿','bassEnabled'),'bass','Intensidad',0,100,1,10,v=>v+'%');
range(card('Sonoridad','Realce de volumen, no normalización LUFS','▥','loudEnabled'),'loudGain','Ganancia',0,6,.5,100,v=>v.toFixed(1)+' dB');
const speed=card('Velocidad','Ajuste de velocidad de reproducción','◷'),sr=range(speed,'speed','Reproducción',.5,2,.05,1,v=>v.toFixed(2)+'×'),sc=elem('div','labChips');speed.append(sc);for(const v of [.75,1,1.25,1.5,2]){const b=elem('button','',v+'×');b.onclick=()=>{sr.value=v;sr.dispatchEvent(new Event('input'))};sc.append(b)}const row=elem('label','labRow','Preservar tono'),pitch=elem('input');pitch.type='checkbox';pitch.checked=cfg.preservePitch;pitch.onchange=()=>{cfg.preservePitch=pitch.checked;save()};row.append(pitch);speed.append(row);
range(card('Crossfade','Transición suave entre canciones','⇄','crossfadeEnabled'),'crossfadeSeconds','Duración',1,12,1,1,v=>v+' s');
const reset=elem('button','labReset','Restablecer audio');reset.onclick=()=>{cfg={...defaults,bands:[0,0,0,0,0]};save();draw()};wrap.append(reset)}
for(const b of $('futureSettings').querySelectorAll('button'))if(['Hibi Audio','Ecualizador'].includes(b.querySelector('b')?.textContent))b.onclick=()=>{draw();lab.hidden=false};
window.hbAudioApply=(key,value)=>{cfg={...defaults,...get('hb-eq',{})};if(key==='reset')cfg={...defaults,bands:[0,0,0,0,0]};else if(key==='ten'&&Array.isArray(value)&&value.length===10){cfg.ten=value.map(v=>Math.max(-10,Math.min(10,Number(v)||0)));cfg.useTen=true;cfg.enabled=true}
else if(key==='bands'&&Array.isArray(value)&&value.length===5)cfg.bands=value.map(v=>Math.max(-12,Math.min(12,Number(v)||0)));else if(Object.prototype.hasOwnProperty.call(defaults,key)&&key!=='bands'){if(typeof defaults[key]==='boolean')cfg[key]=!!value;else{const limits={crossfadeSeconds:[1,12],speed:[.1,8],spatial:[0,1000],bass:[0,1000],loudGain:[0,600]};const [min,max]=limits[key]||[0,1000];cfg[key]=Math.max(min,Math.min(max,Number(value)||0))}}
 if(key==='gapless'&&value)cfg.crossfadeEnabled=false;
 if(key==='crossfadeEnabled'&&value)cfg.gapless=false;
 if(key==='bands'){cfg.enabled=true;cfg.useTen=false}
 save()};
N?.audioEffects(JSON.stringify(cfg));N?.crossfadeSettings(cfg.crossfadeEnabled,Math.round(cfg.crossfadeSeconds));
const oldReceive=window.receive;window.receive=(ev,d)=>{if(ev==='localTracks'&&Array.isArray(d)){d=d.filter(t=>!t.download||!Object.values(savedOffline).some(x=>x.localUrl===t.url))}oldReceive(ev,d);if(ev==='offlineIndex'){const map=new Map((d||[]).map(x=>[x.localUrl,x.track]));history=unique(history.map(t=>map.get(t.url)||t));put('history',history);if(view==='home')renderHome()}};
const prevStart38=start;start=function(t){const original=Object.values(savedOffline).find(x=>x.localUrl===t?.url);return prevStart38(original?.track||t)};
const origTrack38=track;track=function(t,a,tile=false){const el=origTrack38(t,a,tile);if(!canPlay(t)){el.classList.add('offlineUnavailable');el.addEventListener('click',e=>{e.preventDefault();e.stopImmediatePropagation()},true)}return el};
})();