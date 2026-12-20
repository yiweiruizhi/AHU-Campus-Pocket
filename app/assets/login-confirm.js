(function(){
 'use strict';
 if(!((location.hostname==='one.ahu.edu.cn'||location.hostname==='wvpn.ahu.edu.cn')&&location.pathname.includes('/cas/login')))return {kind:'blocked'};
 const visible=e=>e.getClientRects().length>0&&getComputedStyle(e).visibility!=='hidden';
 const dialog=Array.from(document.querySelectorAll('.layui-layer-dialog')).find(e=>visible(e)&&/是否信任当前设备[？?]?/.test(e.innerText));
 const button=dialog&&dialog.querySelector('.layui-layer-btn0');
 if(!button||dialog.dataset.campusConfirmed)return {kind:'unavailable'};
 // Keep the school's optional persistent binding disabled. Its original
 // button handler performs bind2 and submits only on the school's success.
 document.querySelectorAll('input#saveDevice').forEach(e=>{e.checked=false;});
 const form=document.querySelector('#loginForm');if(form)form.dataset.campusBinding='yes';
 dialog.dataset.campusConfirmed='yes';button.click();return {kind:'confirmed'};
})()
