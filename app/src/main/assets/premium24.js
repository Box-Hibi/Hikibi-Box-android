(()=>{
const SV=n=>`<svg viewBox="0 0 24 24"><use href="#glyph-${n}"/></svg>`;
const esc=s=>String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const toast=s=>{const e=$('toast');e.textContent=s;e.hidden=false;clearTimeout(toast.t);toast.t=setTimeout(()=>e.hidden=true,2400)};
function readImage(file,max,square){return new Promise((res,rej)=>{const r=new FileReader();r.onerror=rej;r.onload=()=>{const i=new Image();i.onerror=rej;i.onload=()=>{const c=document.createElement('canvas'),x=c.getContext('2d');if(square){const m=Math.min(i.width,i.height),s=Math.min(1,max/m),z=Math.round(m*s);c.width=c.height=z;x.drawImage(i,(i.width-m)/2,(i.height-m)/2,m,m,0,0,z,z)}else{const s=Math.min(1,max/Math.max(i.width,i.height));c.width=Math.max(1,Math.round(i.width*s));c.height=Math.max(1,Math.round(i.height*s));x.drawImage(i,0,0,c.width,c.height)}res(c.toDataURL('image/jpeg',.86))};i.src=r.result};r.readAsDataURL(file)})}
function pickFile(cb){const f=document.createElement('input');f.type='file';f.accept='image/*';f.onchange=()=>f.files[0]&&cb(f.files[0]);f.click()}

/* ---- tema con fundido ---- */
$('theme')?.addEventListener('click',()=>{document.documentElement.classList.add('tfade');setTimeout(()=>document.documentElement.classList.remove('tfade'),600);const m=document.querySelector('meta[name=theme-color]');setTimeout(()=>m&&m.setAttribute('content',document.documentElement.dataset.theme==='dark'?'#000000':'#ffffff'),30)},true);

/* ---- mascota chibi: toque = mezclar, mantener = cambiar imagen ---- */
const mp=$('mascotPick');
if(mp){let timer=0,long=false;const start=()=>{long=false;timer=setTimeout(()=>{long=true;if(navigator.vibrate)navigator.vibrate(15);$('mascotFile').click()},650)};const end=()=>clearTimeout(timer);
mp.addEventListener('touchstart',start,{passive:true});mp.addEventListener('touchend',end);mp.addEventListener('touchmove',end,{passive:true});mp.addEventListener('mousedown',start);mp.addEventListener('mouseup',end);mp.addEventListener('mouseleave',end);mp.addEventListener('contextmenu',e=>e.preventDefault());
mp.onclick=e=>{e.preventDefault();if(long){long=false;return}mp.classList.remove('hop');void mp.offsetWidth;mp.classList.add('hop');setTimeout(()=>$('random').click(),260)}}

/* ---- insignias ---- */
const badges=[
{id:'first',icon:'star',label:'Primera escucha',c1:'#ffd35a',c2:'#ff9a1f',ok:()=>{try{return history.length>0}catch{return false}}},
{id:'hours',icon:'headphones',label:'100 horas',c1:'#5bd0ff',c2:'#3a6bff',ok:()=>(get('hb-listening-v1',{total:0}).total||0)>=360000000},
{id:'night',icon:'moon',label:'Nocturno',c1:'#8b7bff',c2:'#3a2a9a',ok:()=>!!get('hb-badge-night',false)},
{id:'creator',icon:'sparkle',label:'Creador',c1:'#ff8ad0',c2:'#c23aff',ok:()=>{try{return collections.length>0}catch{return false}}},
{id:'founder',icon:'crown',label:'Fundador',c1:'#fff2a8',c2:'#e0a100',ok:()=>false}];
setInterval(()=>{const h=new Date().getHours();if(document.body.classList.contains('hbPlaying')&&h<5)put('hb-badge-night',true)},30000);
const badgeEl=(b,cls='')=>`<button class="nBadge ${cls}" style="--c1:${b.c1};--c2:${b.c2}" data-b="${b.id}" aria-label="${b.label}">${SV(b.icon)}</button>`;

/* ---- estilos de nombre ---- */
const nameStyles=[['default','Normal'],['gold','Oro'],['silver','Plata'],['neon','Neón'],['sakura','Sakura'],['rainbow','Arcoíris'],['fire','Fuego'],['ice','Hielo'],['aurora','Aurora'],['blood','Sangre'],['custom','Mi color']];
const effects=[['shimmer','Brillo'],['blink','Parpadeo'],['glow','Resplandor'],['wave','Ola'],['none','Fijo']];
const avFrames=['Ninguno','Anillo','Doble','Punteado','Oro','Neón','Arcoíris','Aurora','Holo','Fuego','Hielo'];
const bnFrames=['Ninguno','Línea','Doble línea','Exterior','Oro','Neón','Aurora','Holo','Cromado','Fuego'];
const presets=[['','Mi imagen','#444'],['aurora','Aurora','linear-gradient(120deg,#00ffa3,#00b8ff,#a855f7)'],['sunset','Atardecer','linear-gradient(160deg,#ffb400,#ff4d2e,#7a1fa2)'],['ocean','Océano','linear-gradient(160deg,#00e0ff,#0066ff,#0a1a5c)'],['sakura','Sakura','linear-gradient(135deg,#ffc2d9,#ff6ea1,#c23a7a)'],['cyber','Cyber','linear-gradient(135deg,#0b0b1f,#2a1066,#ff2bd6)'],['mono','Mono','linear-gradient(135deg,#0a0a0a,#555,#dcdcdc)'],['fire','Fuego','linear-gradient(0deg,#ffd000,#ff5a00,#6b0000)']];
const nameAttrs=()=>{const ns=get('hb-name-style','default'),fx=get('hb-name-fx','shimmer');return `data-ns="${ns}" data-fx="${fx}" style="--cc:${esc(get('hb-name-color','#ff3d6e'))}"`};

function avatarHTML(name,frame,cls=''){const av=get('hb-avatar','');return `<div class="pAvatar ${cls}" data-af="${frame}">${av?`<img class="avImg" src="${esc(av)}" alt="">`:`<div class="avImg">${esc((name||'H')[0].toUpperCase())}</div>`}</div>`}
function bannerHTML(frame,cls='',preset){const img=get('hb-banner','');const pr=preset===undefined?get('hb-banner-preset',''):preset;const use=!pr&&img;return `<div class="pBanner ${cls}" data-bf="${frame}" ${pr?`data-preset="${pr}"`:''}><div class="bg" ${use?`style="--bgimg:url('${img}')"`:''}></div></div>`}

function renderProfile(){
const p=$('profilePanel');if(!p)return;const top=p.scrollTop;
const name=get('hb-profile','')||'Mi perfil',bio=get('hb-bio','')||'Tu música, a tu manera.';
const af=get('hb-avatar-frame',0),bf=get('hb-banner-frame',0),ns=get('hb-name-style','default'),fx=get('hb-name-fx','shimmer');
const own=badges.filter(b=>b.ok());
p.innerHTML=`<div class="pTop"><button class="iconBtn" id="profileBack" aria-label="Volver">${SV('back')}</button><button class="iconBtn" id="profileEdit" aria-label="Editar perfil">${SV('edit')}</button></div>
${bannerHTML(bf)}
<div class="pHead">${avatarHTML(name,af)}<div class="pName"><div class="nameRow"><h1 class="nameFx" id="profileDisplay" ${nameAttrs()}>${esc(name)}</h1><div class="nameBadges" id="nameBadges">${own.map(b=>badgeEl(b)).join('')}</div></div></div></div>
<p class="pBio muted" id="profileBio">${esc(bio)}</p>
<div class="pActions"><button class="secondary" id="pBannerBtn">${SV('image')} Cambiar banner</button><button class="secondary" id="pPhotoBtn">${SV('camera')} Cambiar foto</button></div>

<section class="pCard"><h2>Insignias</h2><p>Se muestran junto a tu nombre cuando las desbloqueas.</p><div class="badgeGrid">${badges.map(b=>{const o=b.ok();return `<div class="badgeItem ${o?'':'locked'}">${badgeEl(b)}<b>${b.label}</b><small>${o?'Desbloqueada':'Bloqueada'}</small></div>`}).join('')}</div></section>

<section class="pCard"><h2>Estilo del nombre</h2><p>Colores y efectos para que tu nombre brille.</p>
<div class="nameStyles">${nameStyles.map(([id,l])=>`<button class="nsItem ${ns===id?'selected':''}" data-ns="${id}"><span class="aa nameFx" ${id==='default'?'':`data-ns="${id}"`} data-fx="${id==='default'?'none':fx}" style="--cc:${esc(get('hb-name-color','#ff3d6e'))}">Aa</span>${l}</button>`).join('')}</div>
<div class="chipRow">${effects.map(([id,l])=>`<button class="chip ${fx===id?'selected':''}" data-fx="${id}">${l}</button>`).join('')}<label class="colorPick"><input type="color" id="nameColor" value="${esc(get('hb-name-color','#ff3d6e'))}">Color propio</label></div></section>

<section class="pCard"><h2>Marco de avatar</h2><p>Anillos animados alrededor de tu foto.</p><div class="frameGrid">${avFrames.map((l,i)=>`<button class="frItem ${af===i?'selected':''}" data-af="${i}">${avatarHTML(name,i,'sm')}${l}</button>`).join('')}</div></section>

<section class="pCard"><h2>Marco de banner</h2><p>Bordes animados para tu portada.</p><div class="frameGrid wide">${bnFrames.map((l,i)=>`<button class="frItem ${bf===i?'selected':''}" data-bf="${i}">${bannerHTML(i,'mini')}${l}</button>`).join('')}</div></section>

<section class="pCard"><h2>Fondo del banner</h2><p>Elige un fondo animado o usa tu propia imagen.</p><div class="presetRow">${presets.map(([id,l,bg])=>`<button data-preset="${id}" class="${get('hb-banner-preset','')===id?'selected':''}"><div class="pb" style="background:${bg}"></div><span>${l}</span></button>`).join('')}</div></section>`;
const redo=()=>renderProfile();
p.querySelector('#profileBack').onclick=()=>p.hidden=true;
p.querySelector('#profileEdit').onclick=editProfile;
p.querySelector('#pPhotoBtn').onclick=()=>$('profilePhoto').click();
p.querySelector('#pBannerBtn').onclick=()=>pickFile(async f=>{try{put('hb-banner',await readImage(f,900));put('hb-banner-preset','');redo()}catch{toast('No se pudo guardar el banner')}});
p.querySelectorAll('.nBadge').forEach(b=>b.onclick=()=>{const x=badges.find(y=>y.id===b.dataset.b);toast(x.label+(x.ok()?'':' · aún bloqueada'))});
p.querySelectorAll('[data-ns].nsItem').forEach(b=>b.onclick=()=>{put('hb-name-style',b.dataset.ns);if(b.dataset.ns==='gold'&&get('hb-name-fx','shimmer')==='none')put('hb-name-fx','blink');redo()});
p.querySelectorAll('.chip[data-fx]').forEach(b=>b.onclick=()=>{put('hb-name-fx',b.dataset.fx);redo()});
p.querySelector('#nameColor').oninput=e=>{put('hb-name-color',e.target.value);put('hb-name-style','custom');const h=p.querySelector('#profileDisplay');h.dataset.ns='custom';h.style.setProperty('--cc',e.target.value)};
p.querySelector('#nameColor').onchange=redo;
p.querySelectorAll('[data-af].frItem').forEach(b=>b.onclick=()=>{put('hb-avatar-frame',+b.dataset.af);redo()});
p.querySelectorAll('[data-bf].frItem').forEach(b=>b.onclick=()=>{put('hb-banner-frame',+b.dataset.bf);redo()});
p.querySelectorAll('.presetRow button').forEach(b=>b.onclick=()=>{if(!b.dataset.preset&&!get('hb-banner','')){p.querySelector('#pBannerBtn').click();return}put('hb-banner-preset',b.dataset.preset);redo()});
p.scrollTop=top}
window.renderProfile=renderProfile;

function editProfile(){const d=$('editDialog'),body=$('dialogBody');$('dialogTitle').textContent='Editar perfil';body.replaceChildren();
const f=document.createElement('form');f.className='dialogForm';
f.innerHTML=`<input type="text" id="epName" maxlength="40" placeholder="Nombre" value="${esc(get('hb-profile',''))}"><textarea id="epBio" placeholder="Descripción" maxlength="140">${esc(get('hb-bio',''))}</textarea><button type="submit" class="primary">Guardar</button>`;
f.onsubmit=e=>{e.preventDefault();put('hb-profile',f.querySelector('#epName').value.trim());put('hb-bio',f.querySelector('#epBio').value.trim());$('profileName').value=get('hb-profile','');d.hidden=true;renderProfile()};
body.append(f);d.hidden=false}
$('account').onclick=()=>{renderProfile();$('profilePanel').hidden=false};

/* ---- notificaciones: tarjeta de novedades + campana ---- */
const news=$('premiumNews');
if(news)news.innerHTML=`<article class="newsCard"><span class="nIco">${SV('sparkle')}</span><span class="tag">NOVEDADES 0.24</span><h3>Nueva interfaz premium</h3><ul><li>${SV('check')}Mixes con portada cuadrada y bordes redondeados</li><li>${SV('check')}Perfil con insignias, nombres con efectos y marcos animados</li><li>${SV('check')}Iconos nuevos y animaciones más fluidas</li></ul></article>`;
const dot=$('noticeDot'),bell=$('bell');if(dot&&bell){const sync=()=>bell.classList.toggle('ring',!dot.hidden);new MutationObserver(sync).observe(dot,{attributes:true,attributeFilter:['hidden']});sync()}

/* ---- bienvenida ---- */
function welcome(){const nm=get('hb-profile','');if(nm&&nm.trim()&&nm!=='ti')return;
const w=document.createElement('section');w.className='hbWelcome';let avFile=null,bnData='';
w.innerHTML=`<div class="wStage"><div class="wPeek"><img src="wave.png" alt="" draggable="false"></div><div class="wWindow"><div class="wBar"><i></i><i></i><i></i><span>HIKIBI NOVA</span></div><form class="wBody"><h1>Bienvenido a <b>HiKibi Nova</b></h1><p class="muted">Crea tu perfil para empezar a escuchar.</p><div class="wPreview" id="wPrev"><button type="button" class="wAv" id="wAv" aria-label="Elegir foto de perfil">${SV('camera')}</button><button type="button" class="wBn" id="wBn">${SV('image')} Fondo</button></div><input type="text" id="wName" maxlength="40" autocomplete="nickname" placeholder="Nombre de usuario"><button class="primary" id="wGo" disabled>Continuar</button><p class="wHint muted">Puedes cambiar todo después en tu perfil.</p></form></div></div>`;
document.body.append(w);
const $w=s=>w.querySelector(s);
$w('#wAv').onclick=()=>pickFile(f=>{avFile=f;$w('#wAv').style.backgroundImage=`url(${URL.createObjectURL(f)})`;$w('#wAv').innerHTML=''});
$w('#wBn').onclick=()=>pickFile(async f=>{try{bnData=await readImage(f,900);$w('#wPrev').style.backgroundImage=`url(${bnData})`}catch{toast('No se pudo cargar la imagen')}});
$w('#wName').oninput=e=>$w('#wGo').disabled=!e.target.value.trim();
$w('.wBody').onsubmit=async e=>{e.preventDefault();const v=$w('#wName').value.trim();if(!v)return;
put('hb-profile',v);$('profileName').value=v;if(bnData){put('hb-banner',bnData);put('hb-banner-preset','')}
if(avFile){try{const dt=new DataTransfer();dt.items.add(avFile);$('profilePhoto').files=dt.files;$('profilePhoto').dispatchEvent(new Event('change'))}catch{try{put('hb-avatar',await readImage(avFile,256,true))}catch{}}}
w.classList.add('out');setTimeout(()=>{w.remove();window.dispatchEvent(new Event('novaProfileReady'))},600);toast('¡Bienvenido, '+v+'!')};
const back=window.hbBack;window.hbBack=()=>document.body.contains(w)?true:back()}
welcome();
})();
