(function(click){
 'use strict';
 const host=location.hostname,path=location.pathname;
 if(location.protocol!=='https:'||(location.port&&location.port!=='443')||!(host==='ahu.edu.cn'||host.endsWith('.ahu.edu.cn'))||!/^.*\/student\/login\/?$/.test(path))return {kind:'blocked'};
 const normalize=s=>(s||'').normalize('NFKC').replace(/[\s\u200b\u2060\uE000-\uF8FF]/g,'').toLowerCase();
 const label=s=>/^(?:安徽大学|智慧安大)?统一(?:身份)?认证(?:平台)?(?:登录|登陆)$/.test(s)||/^(?:university)?(?:singlesign-on|singlesignon|sso)(?:login|signin)?$/.test(s);
 const schoolTarget=s=>{try{
  const target=new URL(s,location.href);
  return target.protocol==='https:'&&(target.hostname==='ahu.edu.cn'||target.hostname.endsWith('.ahu.edu.cn'))&&(!target.port||target.port==='443')&&!target.username&&!target.password;
 }catch(_){return false;}};
 const buttons=[],portals=[];
 for(const e of document.querySelectorAll('button,a,input[type=button],input[type=submit],[role="button"],[role="link"]')){
  const style=getComputedStyle(e);
  if(!e.getClientRects().length||style.visibility==='hidden'||style.visibility==='collapse'||e.closest('[hidden],[aria-hidden="true"],[inert]'))continue;
  if(e.matches('a[href], [role="link"][href]')){
   const href=e.getAttribute('href').trim();
   if(!schoolTarget(href)&&!/^javascript:\s*(?:void\(0\))?;?$/i.test(href))continue;
  }
  if(e.form&&e.type==='submit'&&!schoolTarget(e.getAttribute('formaction')||e.form.getAttribute('action')||location.href))continue;
  const labels=[e.innerText||e.textContent,e.value,e.getAttribute('aria-label'),e.getAttribute('title')].map(normalize);
  if(labels.some(label))buttons.push(e);
  else if(e.matches('button,[role="button"]:not(a)')&&labels.includes('智慧安大'))portals.push(e);
 }
 // If both options are visible, prefer the direct academic sign-in to a round trip through the portal.
 const targets=buttons.length?buttons:portals,entry=buttons.length?'direct':'portal';
 if(!targets.length)return {kind:document.readyState==='complete'?'missing':'waiting'};
 if(targets.length!==1)return {kind:'ambiguous'};
 const button=targets[0];
 if(button.dataset.campusSso==='yes')return {kind:'started',entry};
 if(button.matches(':disabled')||button.closest('[aria-disabled="true"]'))return {kind:'disabled',entry};
 if(!click)return {kind:'ready',entry};
 // Continue AHU's existing CAS session into the academic system. No password
 // is entered here and no new endpoint or account is manufactured.
 button.dataset.campusSso='yes';
 try{button.click();return {kind:'started',entry};}catch(_){return {kind:'script-error',entry};}
})
