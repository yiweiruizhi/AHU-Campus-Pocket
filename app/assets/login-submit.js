(function(account,password){
'use strict';
const host=location.hostname,path=location.pathname;
if(!((host==='one.ahu.edu.cn'||host==='wvpn.ahu.edu.cn')&&path.includes('/cas/login')))return {kind:'blocked'};
const user=document.querySelector('#un'),pass=document.querySelector('#pd'),button=document.querySelector('#index_login_btn');
if(!user||!pass||pass.type!=='password'||!button)return {kind:'waiting'};
const form=button.form||pass.form;
if(!form||new URL(form.getAttribute('action')||location.href,location.href).origin!==location.origin||form.method.toLowerCase()!=='post')return {kind:'blocked'};
// CAS renders its form before the encryption script and ready handlers are usable.
// Wait without consuming the native in-memory password or sending another login.
const jq=window.jQuery;
if(document.readyState!=='complete'||!jq||!jq.isReady)return {kind:'waiting'};
if(form.querySelector('#rsa')&&typeof window.strEnc!=='function')return {kind:'waiting'};
if(typeof jq._data==='function'){
 let bound=false;
 for(let e=button;e;e=e.parentNode){const events=jq._data(e,'events');if(events&&events.click&&events.click.length){bound=true;break;}}
 if(!bound&&!button.onclick)return {kind:'waiting'};
}
if(button.dataset.campusAttempted)return {kind:'clicked',dispatched:form.dataset.campusDispatched==='yes',device:form.dataset.campusDevice||''};
let scriptError=false;
const onError=()=>{scriptError=true;};
window.addEventListener('error',onError);
// Record only a boolean. Never copy credentials, CAS tickets or request bodies.
const original=form.submit;
form.submit=function(){form.dataset.campusDispatched='yes';return original.apply(this,arguments);};
form.addEventListener('submit',event=>{Promise.resolve().then(()=>{if(!event.defaultPrevented)form.dataset.campusDispatched='yes';});});
// AHU checks /cas/device by AJAX before submitting the CAS form. Observe
// only fixed result categories; never retain response bodies or request data.
if(typeof jq==='function'){
 const devicePath=new URL('device',location.href).pathname;
 const deviceRequest=settings=>{try{const u=new URL(settings.url,location.href);return u.origin===location.origin&&u.pathname===devicePath;}catch(e){return false;}};
 jq(document).off('.campusAuth').on('ajaxSend.campusAuth',(event,xhr,settings)=>{
  if(deviceRequest(settings))form.dataset.campusDevice='checking';
 }).on('ajaxComplete.campusAuth',(event,xhr,settings)=>{
  if(!deviceRequest(settings))return;
  if(xhr.status<200||xhr.status>=300){form.dataset.campusDevice='network-error';return;}
  try{const info=(xhr.responseJSON||JSON.parse(xhr.responseText)).info;
   form.dataset.campusDevice=info==='ok'?'accepted':info==='unbind'?'confirmation':info==='nf'||info==='err'?(form.dataset.campusBinding==='yes'?'binding-failed':'rejected'):'unknown';
  }catch(e){form.dataset.campusDevice='invalid-response';}
 });
}
button.dataset.campusAttempted='yes';
try{
 const setter=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set;
 function fill(input,value){input.focus();setter.call(input,value);input.dispatchEvent(new Event('input',{bubbles:true}));input.dispatchEvent(new Event('change',{bubbles:true}));input.dispatchEvent(new KeyboardEvent('keyup',{bubbles:true,key:'Tab'}));input.blur();}
 fill(user,account);fill(pass,password);button.click();
}catch(e){scriptError=true;}
window.removeEventListener('error',onError);
return {kind:scriptError?'script-error':'clicked',dispatched:form.dataset.campusDispatched==='yes',device:form.dataset.campusDevice||''};
})
