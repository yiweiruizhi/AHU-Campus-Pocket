'use strict';
let powerDraft=null;
const powerNames={general:'寝室用电',ac:'空调用电'};
function powerCall(method,...args){
  const f=window.Campus?.[method];
  if(typeof f==='function')f.apply(window.Campus,args);
}
function powerThreshold(which,value){
  if(!powerDraft)powerDraft={general:String(state.power?.meters?.general?.threshold??'5'),ac:String(state.power?.meters?.ac?.threshold??'5')};
  powerDraft[which]=value;
}
function savePowerThresholds(){
  const a=document.getElementById('power-general'),b=document.getElementById('power-ac');
  if(!a||!b)return;
  if(!a.value||!b.value||!a.validity.valid||!b.validity.valid){notify(tr('请输入 0–9999 之间的电量，最多两位小数'));return;}
  powerDraft=null;
  powerCall('powerThresholds',a.value,b.value);
}
function powerStamp(at){
  return new Intl.DateTimeFormat(locale(),{month:'2-digit',day:'2-digit',hour:'2-digit',minute:'2-digit',hourCycle:'h23',timeZone:'Asia/Shanghai'}).format(new Date(at));
}
function powerAmount(meter){
  return typeof meter?.remaining==='string'&&meter.remaining!==''?esc(meter.remaining):'—';
}
function meterGlyph(k){
 const d=k==='general'?'M14 2 4 14h7l-1 8 10-13h-7z':'M12 2v20M3.34 7l17.32 10M3.34 17 20.66 7M9 4l3 3 3-3M9 20l3-3 3 3M4 10l4-1-1-4M20 14l-4 1 1 4M4 14l4 1-1 4M20 10l-4-1 1-4';
 return `<svg class="meter-glyph" aria-hidden="true" viewBox="0 0 24 24"><path d="${d}"/></svg>`;
}

function powerHome(){
  const p=state.power||{};
  return `<button type="button" class="card power-home" onclick="go('power')">
    <span class="row power-home-title"><strong>${esc(tr('寝室电量'))}</strong><span class="muted">${p.room?'':esc(tr('未绑定寝室'))} <span aria-hidden="true">›</span></span></span>
    <span class="power-home-meters">${['general','ac'].map(k=>{
      const meter=p.room?p.meters?.[k]:null;
      return `<span class="power-home-meter"><span class="power-home-label">${meterGlyph(k)}${esc(tr(powerNames[k]))}${meter?.low?` <small class="power-pill">${esc(tr('电量偏低'))}</small>`:''}</span>
        <strong class="power-home-amount">${powerAmount(meter)} <small>${esc(english()?'kWh':'度')}</small></strong></span>`;
    }).join('')}</span>
  </button>`;
}
function powerAutomation(p){
  const active=p.autoEnabled, needsLogin=['verify','password','login'].includes(p.autoProblem);
  const summary=p.autoRunning?'正在刷新电量':p.autoProblem==='verify'?'学校要求验证，自动刷新已暂停':
    p.autoProblem==='password'?'登录已失效，请重新登录':
    p.autoProblem==='login'?'请登录智慧安大后刷新':
    p.autoProblem==='connection'?'暂未连上校园卡，将稍后重试':
    p.autoProblem==='readings'?'部分电量未更新，将稍后重试':
    active?'每天自动查询一次':'每天自动更新两项电量';
  return `<section class="card power-auto"><div class="row power-auto-header"><div>
      <h2>${esc(tr('自动刷新'))}</h2><p role="status">${esc(tr(p.autoAvailable?summary:'登录智慧安大后可开启'))}</p></div>
      ${p.autoAvailable?`<button type="button" class="button secondary small" onclick="powerCall('${active?'powerDisableAuto':'powerConfigureAuto'}')" ${p.busy?'disabled':''}>${esc(tr(active?'关闭':'开启'))}</button>`:''}
      </div>${active&&needsLogin?`<button type="button" class="small-action power-auto-credential" onclick="powerCall('powerLogin')" ${p.busy||p.autoRunning?'disabled':''}>${esc(tr('继续登录'))}</button>`:''}</section>`;
}
function powerPanel(){
  const p=state.power||{}, found=Boolean(p.room), disabled=p.busy?'disabled':'';
  const label=found?'更换寝室':'绑定寝室';
  const meters=['general','ac'].map(k=>{
    const x=p.meters?.[k]||{};
    const status=x.low?tr('电量偏低'):found&&!x.bound?tr('未找到电表'):'';
    return `<section class="card power-meter ${x.low?'power-low':''}">
      <div class="power-meter-name">${meterGlyph(k)}${esc(tr(powerNames[k]))}${status?`<span class="power-pill">${esc(status)}</span>`:''}</div>
      <div class="power-number">${powerAmount(found?x:null)} <small>${esc(english()?'kWh':'度')}</small></div>
      ${x.checkedAt?`<span class="power-time">${esc(tr('更新于'))} ${esc(powerStamp(x.checkedAt))}</span>`:''}
    </section>`;
  }).join('');
  const limits=['general','ac'].map(k=>{
    const n=powerDraft?.[k]??p.meters?.[k]?.threshold??'5';
    return `<label class="power-limit" for="power-${k}"><span>${meterGlyph(k)}${esc(tr(powerNames[k]))}<small>${esc(tr(k==='general'?'全年开启':'6–9 月开启'))}</small></span><span class="power-limit-value"><input id="power-${k}" type="number" min="0" max="9999" step="0.01" inputmode="decimal" required value="${esc(n)}" oninput="powerThreshold('${k}',this.value)" aria-label="${esc(tr(powerNames[k]+'预警阈值'))}"><small>${esc(english()?'kWh':'度')}</small></span></label>`;
  }).join('');
  return `<div class="power-room card"><div class="power-room-inner"><h3>${esc(tr('寝室'))}</h3><p>${esc(p.room||tr('未绑定寝室'))}</p></div>
    <div class="power-actions"><button class="button secondary small" onclick="powerCall('powerBind')" ${disabled}>${esc(tr(label))}</button>
    ${found?`<button class="button small" onclick="powerCall('powerRefresh')" ${disabled||p.autoRunning?'disabled':''}>${esc(tr('刷新电量'))}</button>`:''}</div>
    ${found?`<button class="small-action power-unlink" onclick="powerCall('powerUnbind')" ${disabled}>${esc(tr('解绑寝室'))}</button>`:''}</div>
    ${p.status?`<p class="power-status" role="status">${esc(tr(p.status))}</p>`:''}
    ${!p.autoEnabled&&!p.signedIn&&found&&!p.busy&&p.status?`<button class="small-action power-sign-in" onclick="powerCall('powerLogin')">${esc(tr('登录智慧安大'))}</button>`:''}
    <div class="power-meters">${meters}</div>
    ${found?powerAutomation(p):''}
    <section class="card power-alerts"><div class="row power-alert-header"><h2>${esc(tr('电量预警'))}</h2><button class="small-action" onclick="savePowerThresholds()">${esc(tr('保存阈值'))}</button></div>
      <p class="hint">${esc(tr('低于以下度数时提醒'))}</p>${limits}
      ${!p.notifications?`<button class="small-action power-permission" onclick="powerCall('powerPermission')">${esc(tr('开启系统通知'))}</button>`:''}
    </section>`;
}
function powerPage(){
  return `<h1>${esc(tr('寝室电量'))}</h1><div id="powerPanel">${powerPanel()}</div>`;
}
function powerSettingsLink(){
  const p=state.power||{};
  return `<button id="powerSettingsLink" class="card row power-entry" onclick="go('power')"><span>${esc(tr('寝室电量'))}${p.meters?.general?.low||p.meters?.ac?.low?` <small class="power-entry-low">${esc(tr('电量偏低'))}</small>`:''}</span><span aria-hidden="true">→</span></button>`;
}
window.powerStateReceived=function(p){
  state.power=p;
  if(tab==='power'){
    const e=document.getElementById('powerPanel');
    if(e){
      const old=document.activeElement;
      const id=old?.id;
      e.innerHTML=powerPanel();
      if(id==='power-general'||id==='power-ac')document.getElementById(id)?.focus();
    }
  }else if(tab==='today'){
    const e=document.getElementById('powerHome');
    if(e)e.innerHTML=powerHome();
  }else if(tab==='settings'){
    const e=document.getElementById('powerSettingsLink');
    if(e)e.outerHTML=powerSettingsLink();
  }
};
window.openPowerNotification=()=>go('power');
