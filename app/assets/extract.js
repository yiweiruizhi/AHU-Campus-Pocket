(function(){
  'use strict';
  const body=document.body ? document.body.innerText : '';
  const visible=e=>!!e&&e.getClientRects().length>0&&getComputedStyle(e).visibility!=='hidden';
  const waiting=()=>({kind:'waiting',shape:document.readyState==='loading'?'loading':
    /人机验证|滑块验证|安全验证|请完成验证/.test(body)?'verification':
    Array.from(document.querySelectorAll('iframe')).some(visible)?'embedded':
    Array.from(document.querySelectorAll('form,input')).some(visible)?'form':
    body.trim()?'page':'blank'});
  const deviceDialog=Array.from(document.querySelectorAll('.layui-layer-dialog')).find(e=>visible(e)&&/是否信任当前设备[？?]?/.test(e.innerText));
  if(deviceDialog&&deviceDialog.querySelector('.layui-layer-btn0'))return {kind:'device-confirm',device:(document.querySelector('#loginForm')||{dataset:{}}).dataset.campusDevice||''};
  const password=Array.from(document.querySelectorAll('input[type=password]')).find(visible);
  if(password){
    const error=document.querySelector('#errormsg');
    const rejected=/用户名或密码错误|用户名密码错误|账号或密码错误|密码不正确|账号不存在|密码错误/.test(error&&visible(error)?error.innerText:body);
    const form=password.form,button=document.querySelector('#index_login_btn');
    return {kind:'login',device:form?form.dataset.campusDevice||'':'',rejected:rejected,dispatched:!!form&&form.dataset.campusDispatched==='yes',
      challenge:Array.from(document.querySelectorAll('input')).some(e=>/验证码/.test(e.getAttribute('placeholder')||'')&&visible(e)),
      clicked:!!button&&button.dataset.campusAttempted==='yes'};
  }
  if(document.readyState==='loading')return waiting();
  const table=document.querySelector('table.courseTable');
  if(table){
    const weekControl=document.querySelector('#weeks-selectized');
    const weekText=weekControl&&weekControl.parentElement?weekControl.parentElement.innerText:'';
    if(weekText&&!weekText.includes('全部周次')) return {kind:'error',message:'请在课表页面选择“全部周次”，再点击同步此页。'};
    const account=body.match(/([^\n()（）]{1,32})\s*[（(]([A-Za-z]\d{6,}|\d{7,})[)）]/);
    if(!account) return {kind:'error',message:'未识别到学生身份，请重新登录后再同步。'};
    const start=body.match(/学期起始日期\s*[:：]\s*(\d{4}-\d{2}-\d{2})/);
    if(!start) return {kind:'error',message:'课表尚未提供学期起始日期，请稍后重试。'};
    const sem=document.querySelector('#allSemesters-selectized');
    const term=(sem&&sem.parentElement?sem.parentElement.innerText:'').trim()||(body.match(/20\d{2}-20\d{2}-[12]/)||[''])[0];
    const courses=[],seen=new Set();
    table.querySelectorAll('td.td-content').forEach(td=>{
      const day=Array.from(td.classList).find(c=>/^[1-7]$/.test(c));
      if(!day) return;
      td.querySelectorAll('.tdHtml[lessonid]').forEach(card=>{
        // One school container may hold multiple course headings. Later meetings are bare text nodes.
        const sections=[];let current=null;
        const visit=node=>{
          if(node.nodeType===3){if(current)current.parts.push(node.textContent);return;}
          if(node.nodeType!==1)return;
          if(node.matches('.tdHtml[lessonid]'))return; // Nested containers are handled by their own iteration.
          if(node.classList.contains('course-name')){current={name:node.textContent.trim(),parts:[]};sections.push(current);return;}
          if(node.classList.contains('lesson-name'))return;
          if(node.tagName==='BR'){if(current)current.parts.push('\n');return;}
          Array.from(node.childNodes).forEach(visit);
          if(current&&/^(DIV|P|LI)$/.test(node.tagName))current.parts.push('\n');
        };
        Array.from(card.childNodes).forEach(visit);
        sections.forEach(section=>{
        const name=section.name,details=section.parts.join('');if(!name)return;
        // Match every (weeks)(periods) header; a later teacher/room belongs only to that block.
        const re=/[（(\[［]\s*([^()（）\[\]［］]*周(?:\s*[（(]\s*[单双]\s*周?\s*[）)])?)\s*[）)\]］]\s*(?:[（(]\s*([单双])\s*周?\s*[）)]\s*)?[（(\[［]\s*(\d+)\s*(?:[-~～—–﹣－−至]\s*(\d+))?\s*节\s*[）)\]］]/g;
        const blocks=[];let m;
        while((m=re.exec(details))!==null)blocks.push({at:m.index,end:re.lastIndex,weeks:m[1].replace(/\s+/g,'').replace(/[﹣－−]/g,'-').replace(/至/g,'~')+(m[2]?'('+m[2]+')':''),first:Number(m[3]),last:Number(m[4]||m[3])});
        blocks.forEach((block,i)=>{
          if(block.first<1||block.last<block.first)return;
          const c={name:name,lessonId:card.getAttribute('lessonid'),day:Number(day),weeks:block.weeks,first:block.first,last:block.last,info:details.slice(block.end,i+1<blocks.length?blocks[i+1].at:details.length).replace(/\s+/g,' ').trim()};
          const k=JSON.stringify(c);if(!seen.has(k)){seen.add(k);courses.push(c);}
        });
        });
      });
    });
    if(!courses.length) return {kind:'error',message:'当前学期没有可识别课程。为防止覆盖已有课表，本次未保存；若确实无课可在“我的”中清除旧课表。'};
    return {kind:'schedule',parserVersion:3,studentKey:table.id,account:account[2],name:account[1].trim(),term:term,start:start[1],courses:courses,note:(body.match(/备注:[\s\S]*/)||[''])[0].slice(0,2000)};
  }
  const gradeTables=document.querySelectorAll('table.student-grade-table');
  if(gradeTables.length){
    const grades=[];
    gradeTables.forEach(t=>{
      const head=t.parentElement.querySelector('.semesterName');
      const term=head?head.textContent.trim():'';
      t.querySelectorAll('tbody tr').forEach(r=>{
        const c=r.querySelectorAll('td');if(c.length<4) return;
        const name=c[0].querySelector('.course-name');
        grades.push({term:term,name:(name?name.textContent:c[0].textContent).trim(),credit:c[1].textContent.trim(),gpa:c[2].textContent.trim(),score:c[3].textContent.trim(),detail:c[4]?c[4].textContent.trim():''});
      });
    });
    if(!grades.length) return waiting();
    return {kind:'grades',grades:grades,summary:(body.match(/全程总学分[\s\S]*?统计时间[^\n]*/)||[''])[0]};
  }
  if(/初始化数据|加载中/.test(body)) return waiting();
  if(/进入校园综合服务门户/.test(body))return {kind:'portal'};
  if(/您好|晚上好|早上好|下午好|上午好/.test(body)&&/快捷入口/.test(body))return {kind:'home'};
  return waiting();
})()
