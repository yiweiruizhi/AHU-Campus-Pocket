(function(mask,action,settled,phase){
 'use strict';
 const bits={app:1,all:2,business:4,center:8,enter:16,search:32,more:64,menu:128};
 const norm=s=>String(s||'').normalize('NFKC').replace(/[\s\u200b]/g,'');
 const here=new URL(location.href);
 const scope=u=>u.protocol==='https:'&&(!u.port||u.port==='443')&&!u.username&&!u.password&&
  ((u.hostname==='one.ahu.edu.cn'&&/^\/tp_up(?:\/|$)/.test(u.pathname))||
   (u.hostname==='wvpn.ahu.edu.cn'&&/^\/https\/[a-f0-9]+\/tp_up(?:\/|$)/.test(u.pathname)));
 // Only tiny, fixed capability masks leave this document: labels, controls and search-field shapes.
 let labels=0,controls=0,fields=0,hints=0,launch='',popup='',shape='';
 const width=Math.min(4096,Math.max(0,Math.round(window.innerWidth||0)));
 const result=(result,step='')=>({kind:'portal-wait',result,step,labels,controls,fields,width,hints,launch,popup,shape});
 const text=norm(document.body?.innerText);
 const home=['校园信息','学校动态','通知公告'].every(v=>text.includes(v));
 const openMenu=['我的首页','信息中心','办事大厅','应用中心','操作菜单'].every(v=>text.includes(v));
 const catalogTabs=['收藏应用','业务系统','常用链接'].every(v=>text.includes(v));
 const knownMobile=home||openMenu||catalogTabs;
 const otherSchoolPage=here.protocol==='https:'&&!here.port&&!here.username&&!here.password&&
  (here.hostname==='one.ahu.edu.cn'||here.hostname==='wvpn.ahu.edu.cn')&&
  !/^\/(?:cas|https|http)(?:\/|$)/i.test(here.pathname);
 if(!scope(here)&&!(otherSchoolPage&&knownMobile))return result('outside');
 const visible=e=>e.getClientRects().length&&!e.closest('[hidden],[inert],[aria-hidden="true"]')&&e.ownerDocument.defaultView.getComputedStyle(e).visibility==='visible';
 const docs=[document];let embedded=false;
 for(let i=0;i<docs.length&&i<5;i++)for(const f of docs[i].querySelectorAll('iframe')){
  if(!visible(f))continue;embedded=true;
  try{const d=f.contentDocument;if(d&&new URL(d.location.href).origin===here.origin&&docs.length<5&&!docs.includes(d))docs.push(d);}catch(_){}
 }
 if(docs.some(d=>/人机验证|滑块验证|请完成验证|安全验证/.test(d.body?.innerText||'')))return result('verification');
 if(docs.some(d=>Array.from(d.querySelectorAll('input[type=password]')).some(visible))){const user=document.getElementById('user-btn-01');return result(scope(here)&&user&&visible(user)&&norm(user.textContent)&&text.includes('应用中心')?'portal-login-shell':'verification');}
 const interactive='a[href],button,[onclick],[role=button],[role=link],[role=tab],[role=menuitem],input[type=button],input[type=submit]';
 const cardSelector='li,article,.card,.app-item,.app-card';
 const nodes=docs.flatMap(d=>Array.from(d.querySelectorAll(interactive+',span,div,li,img[alt],label,h2,h3,h4,h5,p,strong,b,em,dt,dd,[title],[aria-label]')));
 const names=e=>[e.title,e.getAttribute('aria-label'),e.getAttribute('alt'),e.matches('input[type=button],input[type=submit]')?e.value:'',
  e.childElementCount<=4&&e.textContent.length<48?e.textContent:''].map(norm);
 const sets={student:new Set(),app:new Set(),plain:new Set(),all:new Set(),business:new Set(),center:new Set(),enter:new Set(),more:new Set(),direct:new Set()};
 const key=s=>s==='教务系统学生端'?'student':/^(?:新版教务系统|教务系统\(新版\))$/.test(s)?'app':s==='教务系统'?'plain':
  /^(?:全部业务|全部应用)$/.test(s)?'all':s==='业务系统'?'business':s==='应用中心'?'center':s==='进入校园综合服务门户'?'enter':'';
 function safeTarget(e){
  if(!e||!visible(e)||e.closest('[aria-disabled="true"],form')||e.matches(':disabled')||e.isContentEditable)return null;
  const a=e.closest('a[href]');if(!a)return e;
  const h=(a.getAttribute('href')||'').trim();
  if(!/^(?:#.*|javascript:\s*(?:void\(0\))?;?)$/i.test(h)){
   try{const u=new URL(h,a.ownerDocument.baseURI);if(u.protocol!=='https:'||u.username||u.password||(u.port&&u.port!=='443')||
    !(u.origin===here.origin||u.hostname==='jw.ahu.edu.cn'||u.hostname==='one.ahu.edu.cn'))return null;}catch(_){return null;}
  }
  return e;
 }
 function unique(set){return Array.from(set).filter(a=>!Array.from(set).some(b=>a!==b&&a.contains(b)));}
 function auxiliary(e){
  for(let v=e;v&&v!==e.ownerDocument.body;v=v.parentElement){
   if(v!==e&&v.matches(cardSelector))break;
   if(/收藏|favorite|favourite|uncollect|star/i.test([v.getAttribute('aria-label'),v.title,v.getAttribute('alt'),v.getAttribute('class'),v.getAttribute('data-action')].join(' '))||
     names(v).some(n=>/^(?:取消)?收藏(?:教务系统学生端)?$/.test(n)))return true;
   if(v.matches(cardSelector))break;
  }
  return false;
 }
 function target(e,k){
  if(k==='student'){
   // The caption, launch icon and favourite star can be separate controls.
   // Never leave the matched card to look for an icon.
   const a=e.closest(interactive);
   if(!safeTarget(e)||auxiliary(e)||(a&&(!safeTarget(a)||auxiliary(a)))||
      /收藏/.test(e.textContent)||e.querySelector('button,[role=button],a[href]'))return null;
   if(a||typeof e.onclick==='function')return e;
   const card=e.closest(cardSelector);
   if(card&&!/教师|研究生|旧版|管理端/.test(card.textContent)&&
      norm(card.textContent).replace(/(?:取消)?收藏/g,'')==='教务系统学生端'){
    const options=Array.from(card.querySelectorAll('a[href],button,[role=button],[role=link],img,[onclick]')).filter(b=>{
     if(b===e||b.contains(e)||!safeTarget(b)||auxiliary(b)||b.closest(cardSelector)!==card)return false;
     const owner=b.closest('a[href]');
     const direct=owner&&academicAnchor(owner);
     if(owner&&!direct&&!/^(?:#|javascript:\s*(?:void\(0\))?;?)$/i.test(owner.getAttribute('href').trim()))return false;
     return direct||names(b).some(n=>/^(?:教务系统学生端|进入|打开|进入系统|进入应用)$/.test(n))&&
      (b.matches(interactive)||typeof b.onclick==='function'||!!b.closest(interactive)||b.ownerDocument.defaultView.getComputedStyle(b).cursor==='pointer');
    });
    const distinct=unique(options);
    if(distinct.length===1)return distinct[0];
   }
   return safeTarget(e);
  }
  const ancestor=e.closest(interactive);
  if(ancestor)return safeTarget(ancestor);
  if(k==='app'||k==='plain'){
   const card=e.closest(cardSelector);
   if(card){
    const launch=Array.from(card.querySelectorAll(interactive)).filter(b=>visible(b)&&names(b).some(s=>/^(打开|进入|进入系统|新版教务系统)$/.test(s)));
    if(launch.length)return launch.length===1?safeTarget(launch[0]):null;
   }
  }
  if((k==='center'&&openMenu||k==='business'&&catalogTabs)&&!e.children.length)return safeTarget(e);
  if(k==='business'){
   // A home-page module can put its actual “更多” control next to a static heading.
   const header=e.closest('header,.panel-heading,.card-header,.module-title,[role=heading]')||e.parentElement;
   if(header&&header!==e.ownerDocument.body&&header.childElementCount<=8&&norm(header.textContent).length<36){
    const siblings=Array.from(header.querySelectorAll(interactive)).filter(b=>visible(b)&&names(b).some(v=>/^(更多|查看更多|全部业务)[>»›]*$/.test(v)));
    if(siblings.length===1&&/^业务系统(?:更多|查看更多|全部业务)[>»›]*$/.test(norm(header.textContent)))return safeTarget(siblings[0]);
   }
  }
  // Many portal tiles use delegated events. Require a pointer affordance;
  // a heading/label with the same text is not itself a navigation control.
  const item=e.closest('nav li,[role=navigation] li');
  if(item&&!item.querySelector(interactive)&&names(item).some(v=>key(v)===k))return safeTarget(item);
  if(!e.querySelector(interactive)&&e.ownerDocument.defaultView.getComputedStyle(e).cursor==='pointer')return safeTarget(e);
  return null;
 }
 // The “更多” link is often a sibling of a clickable heading. Only use it
 // from the same short module header; other modules have their own more buttons.
 function businessMore(e){
  for(let h=e.parentElement,n=0;h&&h!==e.ownerDocument.body&&n++<3;h=h.parentElement){
   if(h.childElementCount>8||!/^业务系统(?:更多|查看更多|全部业务)?[>»›]*$/.test(norm(h.textContent)))break;
   const other=Array.from(h.querySelectorAll(interactive)).filter(b=>!b.contains(e)&&!e.contains(b)&&
    names(b).some(v=>/^(?:更多|查看更多|全部业务)(?:[>»›]+)?$/.test(v))&&safeTarget(b));
   if(other.length===1)return other[0];
   if(other.length>1)break;
  }
  return null;
 }
 // A menu can consist entirely of icons. Match a school's existing entry anchor
 // by its exact read-only destination; never construct a URL, follow a query's
 // nested destination, or substitute an unrelated service for a missing entry.
 const proxy='/https/77726476706e69737468656265737421fae00f9d2f2526557a1dc7af96';
 function academicAnchor(e){
  if(!e.matches('a[href]')||!safeTarget(e)||e.hasAttribute('download'))return false;
  return academicURL(e.getAttribute('href'),e.ownerDocument.baseURI)!==null&&!/教师|研究生|旧版|管理端/.test(names(e).join(''));
 }
 function academicURL(raw,base){
  if(typeof raw!=='string'||!raw.trim())return null;
  try{const u=new URL(raw,base);
   if(u.protocol!=='https:'||u.username||u.password||u.port||u.search||u.hash)return null;
   const path=u.hostname==='jw.ahu.edu.cn'?u.pathname:u.hostname==='wvpn.ahu.edu.cn'&&(u.pathname===proxy||u.pathname.startsWith(proxy+'/'))?u.pathname.slice(proxy.length):null;
   return path!==null&&/^(?:\/?|\/student\/(?:home|login)\/?)$/.test(path)?u.href:null;
  }catch(_){return null;}
 }
 // Keep raw destinations in this document only. Recognize complete portal
 // popup shapes separately from static catalogue anchors (which stay strict).
 const receiptKey=Symbol.for('campus.pocket/student-popup-v1');
 function popupTarget(raw,base){
  if(raw==null||typeof raw==='string'&&(!raw.trim()||raw.trim().toLowerCase()==='about:blank'))return ['blank'];
  if(typeof raw!=='string'||raw.length>8192)return ['invalid-target'];
  let u;try{u=new URL(raw,base);}catch(_){return ['invalid-target'];}
  if(u.protocol!=='https:'||u.port||u.username||u.password)return ['blocked-target'];
  const academic=u.hostname==='jw.ahu.edu.cn'||(u.hostname==='wvpn.ahu.edu.cn'&&(u.pathname===proxy||u.pathname.startsWith(proxy+'/')));
  if(academic){
   const clean=new URL(u);clean.search='';clean.hash='';
   const path=u.hostname==='jw.ahu.edu.cn'?u.pathname:u.pathname.slice(proxy.length);
   const root=/^\/student\/?$/.test(path);
   // The student card opens this SSO handoff before the timetable is available.
   // Use the URL the card supplied, including its original direct/proxy context.
   if(/^\/student\/sso\/login\/?$/.test(path)){
    if(u.hash)return ['academic-fragment'];
    if(u.search)return ['academic-query'];
    return ['student-sso',u.href];
   }
   const expected=phase===3?'exam-arrange':phase===2?'grade/sheet':'course-table';
   const read=path.replace(/\/$/,'')==='/student/for-std/'+expected;
   if(!academicURL(clean.href,base)&&!root&&!read){
    // Output only a bounded vocabulary; IDs, ticket material and other segments become x.
    const words=new Set(['student','for-std','cas','sso','login','home','index','index.html','index.jsp','auth','signin','oauth','authorize','course-table','exam-arrange','grade','sheet']);
    const sketch=path.split('/').filter(Boolean).slice(0,5).map(v=>words.has(v)?v:'x').join('/')||'x';
    return ['academic-path',null,sketch+(u.search?'+q':'')+(u.hash?'+f':'')];
   }
   if(u.hash)return ['academic-fragment'];
   if(!u.search)return [root?'student-root':read?'academic-read':'same-view',u.href];
   const pairs=Array.from(u.searchParams);
   if(pairs.length===1&&pairs[0][0]==='ticket'&&/^ST-[a-zA-Z0-9_.~-]{1,2048}$/.test(pairs[0][1]))return ['academic-ticket',u.href];
   return ['academic-query'];
  }
  const casSchool=(u.hostname==='one.ahu.edu.cn'&&u.pathname==='/cas/login')||
   (u.hostname==='wvpn.ahu.edu.cn'&&(u.pathname==='/cas/login'||scope(here)&&u.origin===here.origin&&u.pathname===here.pathname.split('/tp_up')[0]+'/cas/login'));
  if(casSchool){
   const ps=Array.from(u.searchParams);
   if(!u.hash&&ps.length===1&&ps[0][0]==='service'&&/^https:\/\//.test(ps[0][1])&&academicURL(ps[0][1],base))return ['academic-cas',u.href];
   return ['cas-other'];
  }
  if(scope(u))return ['portal-link'];
  if(u.hostname==='one.ahu.edu.cn'||u.hostname==='wvpn.ahu.edu.cn')return ['school-other'];
  return ['blocked-target'];
 }
 for(const e of nodes){
  const ns=names(e);
  if(ns.some(v=>/教务/.test(v))&&visible(e))hints|=1;
  if(academicAnchor(e)){sets.direct.add(e);hints|=2;}
  const keys=new Set(ns.map(key).filter(Boolean));if(!keys.size||!visible(e))continue;
  for(const k of keys){
   if(k==='business'){const m=businessMore(e);if(m){sets.more.add(m);hints|=4;}}
   const bit=bits[k==='plain'||k==='student'?'app':k]; labels|=bit;
   const t=target(e,k);if(t){sets[k].add(t);controls|=bit;}
  }
 }

 const searches=[];
 for(const d of docs)for(const e of d.querySelectorAll('input[type=search],input[type=text],input:not([type])')){
  if(!visible(e)||e.disabled||e.readOnly)continue;
  fields|=1;
  const hint=norm([e.placeholder,e.title,e.getAttribute('aria-label'),...Array.from(e.labels||[],l=>l.textContent)].join(' '));
  const specific=/(搜索|查询|请输入).*(业务|应用|系统)|(应用|业务|系统).*(搜索|查询)/.test(hint);
  if(specific)fields|=2;
  const catalog=!!((labels|mask)&(bits.business|bits.all));
  const generic=catalog&&(e.type==='search'||/搜索|查询应用/.test(hint));
  if(!specific&&!generic)continue;
  const f=e.form;
  if(f){
   fields|=4;
   // Never submit an unrelated or credential form; the catalog may implement search locally.
   const a=new URL(f.getAttribute('action')||d.URL,d.baseURI);
   if(a.origin!==new URL(d.URL).origin||a.username||a.password||f.method.toLowerCase()!=='get'||
    Array.from(f.elements).some(x=>x!==e&&x.matches('input:not([type=submit]):not([type=button]),select,textarea')))continue;
  }
  searches.push(e);fields|=8;
 }
 function fire(step,targets){
  if(targets.length!==1)return result('ambiguous',step);
  if(action!==step)return result('ready',step);
  const e=targets[0];
  if(step==='search'){
   const w=e.ownerDocument.defaultView;
   Object.getOwnPropertyDescriptor(w.HTMLInputElement.prototype,'value').set.call(e,'教务系统');
   for(const t of ['input','change'])e.dispatchEvent(new w.Event(t,{bubbles:true}));
   // Some catalogs only filter on the magnifier. Use an explicitly named search control.
   const box=e.form||e.closest('[role=search],.search-box,.searchBox,.input-group');
   const buttons=box?Array.from(box.querySelectorAll('button,input[type=button],input[type=submit],[role=button]')).filter(b=>
    visible(b)&&!b.disabled&&!b.hasAttribute('formaction')&&!b.hasAttribute('formmethod')&&(!b.form||b.form===e.form)&&
    names(b).some(v=>/^(搜索|查询|搜索业务系统)$/.test(v))):[];
   if(e.isConnected&&buttons.length===1)buttons[0].click();
   else if(e.isConnected&&!buttons.length&&e.form&&e.name&&typeof e.form.requestSubmit==='function')e.form.requestSubmit();
   else if(e.isConnected&&!buttons.length)for(const t of ['keydown','keyup'])e.dispatchEvent(new w.KeyboardEvent(t,{key:'Enter',code:'Enter',keyCode:13,bubbles:true,cancelable:true}));
  }else{
   const a=e.closest('a[href]');
   const w=e.ownerDocument.defaultView, student=step==='app'&&sets.student.has(e);
   const click=()=>{
    if(a&&a.target.toLowerCase()==='_blank'&&/^https?:/.test(a.href)){
     const original=a.target;a.target='_self';try{e.click();}finally{a.target=original;}
    }else e.click();
   };
   if(!student)click();
   else{
    launch=e.matches('img')?'icon':a?'link':e.matches('button,[role=button]')?'button':'caption';
    const old=w.open;
    // Only during this single click. No new WebView, credentials, or external browser.
    let destination=null,consumed=false,closed=false,hasBlank=false;
    const stamp=Date.now(), doc=e.ownerDocument, base=doc.baseURI, start=doc.URL;
    const rec={launch,popup:'none',flush:()=>{
     if(!destination||consumed)return;
     if(closed||doc.URL!==start||location.href!==here.href||doc.defaultView!==w||Date.now()-stamp>10000){destination=null;rec.popup='blank-expired';return;}
     const url=destination;destination=null;consumed=true;window.location.assign(url);
    }};
    document[receiptKey]=rec;
    const choose=raw=>{
     if(closed||consumed||destination||doc.URL!==start||Date.now()-stamp>10000)return;
     const [tag,url,sketch]=popupTarget(raw,base);rec.popup=tag;rec.shape=sketch||'';
     if(url)destination=url;
    };
    const loc={set href(v){choose(v);},assign:choose,replace:choose};
    const handle={get location(){return loc;},set location(v){choose(v);},get closed(){return closed;},
     focus(){},close(){closed=true;destination=null;rec.popup='blank-closed';}};
    const route=raw=>{
     if(popupTarget(raw,base)[0]==='blank'){
      if(closed||consumed||destination)return null;
      hasBlank=true;rec.popup='blank-wait';return handle;
     }
     choose(raw);return null;
    };
    try{w.open=route;}catch(_){}
    try{click();}finally{if(w.open===route)w.open=old;}
    rec.flush();popup=rec.popup;shape=rec.shape||'';
    if(hasBlank)w.setTimeout(()=>{closed=true;if(!consumed&&(destination||rec.popup==='blank-wait'))rec.popup='blank-expired';destination=null;},10000);

   }
  }
  return result('started',step);
 }
 if(mask&bits.app){
  const rec=document[receiptKey];if(rec){rec.flush();launch=rec.launch;popup=rec.popup;shape=rec.shape||'';}
  return result('await-app');
 }
 const students=unique(sets.student);
 if(students.length)return fire('app',students);
 const apps=unique(sets.app);
 if(apps.length)return fire('app',apps);
 const catalog=!!((mask|labels)&(bits.business|bits.all));
 if(catalog&&sets.plain.size)return fire('app',unique(sets.plain));
 if(catalog&&sets.direct.size)return fire('app',unique(sets.direct));
 if(!(mask&bits.all)&&sets.all.size)return fire('all',unique(sets.all));
 if(!(mask&bits.search)&&searches.length)return fire('search',searches);
 if(settled===false&&mask)return result('settling');
 // Mobile home: the blue masthead grid expands the navigation containing 应用中心.
 // Prefer a control linked to that navigation; otherwise require an explicit
 // menu/grid affordance in the masthead. Never click a guessed screen coordinate.
 if(openMenu&&sets.center.size&&!(mask&bits.center))return fire('center',unique(sets.center));
 if((home||openMenu)&&!catalogTabs&&!sets.center.size&&!(mask&(bits.menu|bits.center))){
  const linked=new Set(),icons=new Set(),corner=new Set();
  for(const el of document.querySelectorAll('button,a,[role=button],[aria-controls],[data-target],[data-toggle],.navbar-toggle,[onclick],.glyphicon-th,.fa-th,[class*=menu i],[class*=grid i],img,svg,use')){
   if(!visible(el))continue;
   const node=el.closest(interactive+',.navbar-toggle,[data-target],[aria-controls]')||el;
   if(!safeTarget(node)||node.getAttribute('aria-expanded')==='true')continue;
   const ref=node.getAttribute('aria-controls')||node.getAttribute('data-target')||node.getAttribute('href')||'';
   const d=/^#?[\w-]+$/.test(ref)?document.getElementById(ref.replace(/^#/,'')):null;
   if(d&&['应用中心','我的首页'].every(v=>norm(d.textContent).includes(v))){linked.add(node);continue;}
   const top=node.closest('header,nav,[role=banner],.navbar,[class*=header i],[class*=topbar i],[id*=header i]');
   if(!top||typeof node.click!=='function')continue;
   // Unlabelled image button: accept only an actual compact control in a
   // branded masthead, not the news ellipsis or the floating help assistant.
   const box=node.getBoundingClientRect(),head=top.getBoundingClientRect();
   const brand=/安徽大学|ANHUI\s*UNIVERSITY/i.test(top.textContent)||Array.from(top.querySelectorAll('img')).some(im=>
    /安徽大学|\blogo\b/i.test([im.alt,im.getAttribute('src'),im.className].join(' ')));
   const isGlyph=!norm(node.textContent)&&node.matches(interactive)&&!node.matches('a[href]:not([href^="#"]):not([href^="javascript:"])')&&
    (node.querySelector('img,svg,i,use')||node.ownerDocument.defaultView.getComputedStyle(node).backgroundImage!=='none');
   if(brand&&isGlyph&&head.top>=-10&&head.top<=120&&head.height>0&&head.height<=140&&box.width>=12&&box.width<=72&&
    box.height>=12&&box.height<=72&&box.left>width*.73&&box.right<=width+2&&box.top>=head.top-1&&box.bottom<=head.bottom+1&&
    !/登录|账户|个人|消息|帮助|搜索|头像|客服|退出|user|logout|search|avatar|help|robot/i.test([node.title,node.getAttribute('aria-label'),node.className,el.getAttribute('src'),el.getAttribute('alt')].join(' ')))corner.add(node);
   const icon=[el.getAttribute('class'),el.getAttribute('src'),el.getAttribute('href'),node.getAttribute('class'),node.getAttribute('aria-label'),node.title].join(' ');
   if(/九宫格|导航菜单|展开菜单|主菜单|toggle navigation|glyphicon-th(?:\s|$)|fa-th(?:\s|$)|navbar-toggle|nav[-_]?toggle|icon[-_](?:apps|grid|menu)|(?:grid|menu)[-_.](?:icon|btn|png|svg)/i.test(icon)||
     node.getAttribute('aria-haspopup')==='menu')icons.add(node);
  }
  const choices=unique(linked.size?linked:icons.size?icons:corner);
  if(choices.length)return fire('menu',choices);
 }
 // An inert heading or an ineffective business shortcut must not lock out App Center.
 if((mask&bits.business)&&!(mask&bits.more)&&sets.more.size){
  const more=unique(sets.more).filter(x=>!sets.business.has(x));if(more.length)return fire('more',more);
 }
 for(const step of ['center','business','enter'])if(!(mask&bits[step])&&sets[step].size)return fire(step,unique(sets[step]));
 return result(embedded?'embedded':'no-entry');
})
