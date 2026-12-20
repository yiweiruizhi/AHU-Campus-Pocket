(function(click,officialRoot){
 'use strict';
 const root=new URL(officialRoot);
 if(location.origin!==root.origin||location.pathname.replace(/\/$/,'')!==root.pathname.replace(/\/$/,''))
  return {kind:'blocked'};
 const normalize=s=>(s||'').replace(/\s/g,'');
 const visible=e=>!!e.getClientRects().length&&getComputedStyle(e).visibility==='visible'&&!e.closest('[hidden],[inert],[aria-hidden=true]');
 // AHU's public academic landing page has Student and Teacher radio labels.
 // Use the school's Student control and let it navigate on its own.
 const roles=Array.from(document.querySelectorAll('label')).filter(e=>visible(e)&&e.control?.type==='radio');
 const student=roles.filter(e=>normalize(e.innerText||e.textContent)==='学生');
 if(!roles.some(e=>normalize(e.innerText||e.textContent)==='教师')||!student.length)
  return {kind:document.readyState==='complete'?'missing':'waiting'};
 if(student.length!==1)return {kind:'ambiguous'};
 const button=student[0];
 if(button.dataset.campusEntry==='yes')return {kind:'started'};
 if(button.control.disabled||button.control.checked)return {kind:'disabled'};
 if(!click)return {kind:'ready'};
 button.dataset.campusEntry='yes';
 try{button.click();return {kind:'started'};}catch(_){return {kind:'script-error'};}
})
