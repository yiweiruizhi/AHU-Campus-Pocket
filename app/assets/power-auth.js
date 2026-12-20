(function(){
  if(location.origin==='https://ycard.ahu.edu.cn'&&location.pathname.startsWith('/plat/'))return {ready:!!sessionStorage.getItem('access_token')};
  if(location.origin!=='https://one.ahu.edu.cn'||location.pathname!=='/cas/login')return {};
  const visible=e=>!!e&&e.getClientRects().length>0&&getComputedStyle(e).visibility!=='hidden';
  const dialog=Array.from(document.querySelectorAll('.layui-layer-dialog')).some(e=>visible(e)&&/是否信任当前设备/.test(e.innerText)&&e.querySelector('.layui-layer-btn0'));
  const pass=document.querySelector('#pd'), button=document.querySelector('#index_login_btn');
  const form=pass&&pass.form,err=document.querySelector('#errormsg');
  return {login:visible(pass)&&visible(button),device:dialog,
    dispatched:form?.dataset?.campusDispatched==='yes',clicked:button?.dataset?.campusAttempted==='yes',
    rejected:form?.dataset?.campusDevice==='rejected'||(visible(err)&&/密码|账号|用户名/.test(err.innerText)),
    challenge:Array.from(document.querySelectorAll('input')).some(e=>visible(e)&&/验证码/.test(e.placeholder||''))};
})()
