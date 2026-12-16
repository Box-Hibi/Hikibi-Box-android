(()=>{'use strict';
const now=$('now'),menu=$('playerMenu'),full=$('immersive'),profile=$('profilePanel'),like=$('like'),more=$('more');
const css=document.createElement('style');css.textContent=`
#now{z-index:40!important;isolation:isolate}#playerMenu{z-index:5100!important;animation:none!important}#playerMenu:not([hidden])>.sheet{animation:hbSheet63 220ms cubic-bezier(.2,.8,.2,1) both!important}
#now.hbUnderSheet63{pointer-events:none}#now.hbUnderSheet63 .album{transition:none!important}#immersive:not([hidden]){z-index:5000!important}
@keyframes hbSheet63{from{transform:translateY(100%)}to{transform:translateY(0)}}
#now .titleRow{gap:6px!important;min-width:0}#now .titleRow #title{flex:1 1 0;min-width:0;overflow:hidden;margin-right:0}#now .titleRow #like,#now .titleRow #more{flex:0 0 42px;width:42px;height:42px;padding:9px}#now .titleRow #like svg,#now .titleRow #more svg{width:24px;height:24px}
#now .nowhead .hbDl63{width:44px;height:44px;flex:none} .hbDl63{border:0;border-radius:50%;width:40px;height:40px;padding:3px!important;display:grid!important;place-items:center;background:conic-gradient(#22c55e var(--pct,0%),var(--line) 0)!important;color:var(--fg);flex:none}
.hbDl63{box-sizing:border-box!important;min-width:0!important;min-height:0!important;aspect-ratio:1/1!important;align-self:center;flex-shrink:0!important}.hbDl63[hidden]{display:none!important}.hbDl63 span{box-sizing:border-box;min-width:0;min-height:0;padding:0!important;aspect-ratio:1/1;background:var(--bg);border-radius:50%;width:100%;height:100%;display:grid;place-items:center;font-size:11px!important;letter-spacing:0!important;color:var(--fg)!important;font-weight:700!important}.hbDl63.hbDone63 span{color:#22c55e!important;font-size:22px!important}.hbDl63.hbUnknown63{background:conic-gradient(#22c55e 25%,var(--line) 0)!important}
#hbHomeDl63{position:absolute;right:0;top:0;display:flex;align-items:center;justify-content:center;width:44px;height:44px;z-index:2}#hbHomeDl63[hidden]{display:none!important}#homeView{position:relative}#homeView.hbDownloading63 #homeSearch{width:calc(100% - 56px)!important;max-width:calc(100% - 56px)!important;min-width:0!important;box-sizing:border-box!important}#hbHomeDl63 .hbDl63{width:40px;height:40px}#hbLibraryJobs .hbDlRing{background:conic-gradient(#22c55e var(--pct),var(--line) 0)!important}
#profileAvatar,#account{overflow:hidden!important;aspect-ratio:1;flex-shrink:0}#profileAvatar img,#account img{display:block;width:100%;height:100%;object-fit:cover;transform:none!important;animation:none!important}
#profilePanel .pAvatar.sm:before,#profilePanel .pAvatar.sm:after,#profilePanel .pBanner.mini:before,#profilePanel .pBanner.mini:after{animation:none!important}#profilePanel .pAvatar.sm,#profilePanel .pBanner.mini{filter:none!important}#profilePanel .frameGrid .frItem{contain:layout style}#profilePanel .pCard{content-visibility:auto;contain-intrinsic-size:auto 240px}
#cover,#lyArt,#miniCover,#nextPreviewArt{image-rendering:auto!important;filter:none!important}
@media(prefers-reduced-motion:reduce){#playerMenu:not([hidden])>.sheet{animation:none!important}}
`;document.head.append(css);
const top=like.parentElement;more.before(like);
function ring(id){const b=document.createElement('button');b.id=id;b.className='hbDl63';b.hidden=true;b.innerHTML='<span></span>';return b}
const playerRing=ring('hbPlayerDl63'),homeRing=ring('hbHomeRing63'),homeWrap=document.createElement('div');homeWrap.id='hbHomeDl63';homeWrap.hidden=true;homeWrap.append(homeRing);$('homeView').prepend(homeWrap);top.append(playerRing);
const goDownloads=()=>{menu.hidden=true;now.hidden=true;full.hidden=true;openView('library');lib='downloads';library()};homeRing.onclick=goDownloads;playerRing.onclick=goDownloads;
const active=new Map();let drawFrame=0;
function paint(b,d,done=false){b.hidden=!d&&!done;if(b.hidden)return;const known=d?.total>0&&d.state!=='queued',pct=done?100:known?Math.max(0,Math.min(100,Math.round(d.bytes/d.total*100))):0;b.classList.toggle('hbDone63',done);b.classList.toggle('hbUnknown63',!done&&!known);b.style.setProperty('--pct',pct+'%');b.firstElementChild.textContent=done?'✓':d?.state==='paused'?'Ⅱ':known?pct+'%':'…';b.setAttribute('aria-label',done?'Canción descargada':known?'Descarga '+pct+'%':'Descarga en progreso')}
function draw(){drawFrame=0;if(window.hbUiDormant?.())return;const list=[...active.values()].filter(d=>['queued','running','paused'].includes(d.state));const d=list.find(x=>x.state==='running')||list[0];homeWrap.hidden=view!=='home'||!d; $('homeView').classList.toggle('hbDownloading63',!homeWrap.hidden);paint(homeRing,d);const cur=current&&active.get(current.url);const job=cur&&['queued','running','paused'].includes(cur.state)?cur:null;
 const saved=!!current&&availableOffline(current);
 const button=$('novaDownload');
 if(!button){paint(playerRing,job,saved);return}
 playerRing.hidden=true;
 const meter=button.querySelector('.novaMeter');
 if(!meter)return;
 paint(meter,saved?null:job);
 const caption=button.querySelector('.novaCaption');
 if(caption)caption.textContent=saved?'Descargada':!job?'Descarga':job.state==='paused'?'Pausa':job.state==='queued'?'En cola':job.total>0?meter.firstElementChild.textContent:'Descargando';
 button.classList.toggle('meterOn',!meter.hidden);
 button.setAttribute('aria-label',saved?'Descargada':meter.hidden?'Descargar':meter.getAttribute('aria-label'));
 button.onclick=job?goDownloads:()=>$('downloadAction').click();
}
function schedule(){if(!window.hbUiDormant?.()&&!drawFrame)drawFrame=requestAnimationFrame(draw)}
window.hbSuspendDownloadPaint86=()=>{if(drawFrame)cancelAnimationFrame(drawFrame);drawFrame=0};window.hbResumeDownloadPaint86=schedule;
const begin=beginDownload;beginDownload=function(t){const ok=begin(t);if(ok){active.set(t.url,{url:t.url,state:'queued',bytes:0,total:-1});schedule()}return ok};
const v=openView;openView=function(name){v(name);schedule()};
const st=start;start=function(t){const r=st(t);if(!full.hidden)now.hidden=true;schedule();return r};
const rec=window.receive;window.receive=function(ev,d){if(ev==='downloadProgress'&&d?.url){if(['done','failed'].includes(d.state))active.delete(d.url);else active.set(d.url,d)}if(ev==='offlineResult'&&d?.url)active.delete(d.url);rec(ev,d);if(['downloadProgress','offlineResult','offlineIndex','downloadsRemoved','started','localTracks'].includes(ev))schedule()};
$('account').onclick=()=>{window.renderProfile?.();profile.hidden=false};
$('profileAvatar').onclick=()=>{window.renderProfile?.();profile.hidden=false};
const syncLayer=()=>{now.classList.toggle('hbUnderSheet63',!menu.hidden||!full.hidden);if(!full.hidden&&!now.hidden)now.hidden=true};
new MutationObserver(syncLayer).observe(menu,{attributes:true,attributeFilter:['hidden']});new MutationObserver(syncLayer).observe(full,{attributes:true,attributeFilter:['hidden']});new MutationObserver(syncLayer).observe(now,{attributes:true,attributeFilter:['hidden']});
more.onclick=()=>{now.getAnimations().forEach(a=>a.cancel());menu.hidden=false;syncLayer()};
const openFull=$('fullAction').onclick;$('fullAction').onclick=e=>{now.getAnimations().forEach(a=>a.cancel());openFull?.call($('fullAction'),e);syncLayer()};
const closeFull=$('immersiveClose').onclick;$('immersiveClose').onclick=e=>{closeFull?.call($('immersiveClose'),e);syncLayer()};
schedule();
})();