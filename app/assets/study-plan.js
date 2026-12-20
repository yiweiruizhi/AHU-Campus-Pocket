'use strict';
const planStatuses={passed:'已通过',taking:'在读',unread:'未修读',failed:'未通过',unknown:'待核对'};
const planErrors={network:'未能连接教务系统',denied:'学校暂未允许读取培养方案',unsupported:'教务系统未提供此查询',format:'未识别学校返回的方案格式',storage:'未能保存培养方案',identity:'未能确认当前学籍'};
let planAttemptAccount=null;
function enterStudyPlan(){const a=state.schedule?.account,p=state.studyPlan||{};if(!a||planAttemptAccount===a||p.data?.synced||state.localStudyPlan||p.status&&p.status!=='idle'||state.online?.status==='syncing')return;planAttemptAccount=a;if(window.Campus)Campus.refreshSchool();}
let planGroups=new Set(),planFilter='all',planSource='',planOwner=null;
function resetPlanView(){planAttemptAccount=null;planGroups.clear();planFilter='all';planSource='';planOwner=null;if(document.querySelector('#planTable')&&document.getElementById('gradeSheet').open)document.getElementById('gradeSheet').close();}
const planNumber=x=>typeof x==='number'&&Number.isFinite(x)&&x>=0;
const planFmt=x=>planNumber(x)?String(+x.toFixed(2)):'—';
const planKey=x=>String(x||'').normalize('NFKC').replace(/\s/g,'').toLowerCase();
// Optional pasted spreadsheet: category, minimum credits, course, course credits, optional code.
// Keep unrecognized/ambiguous records unverified rather than treating them as failed or not taken.
function planTable(raw,target,s){
 if(!/^\d{1,3}(?:\.\d{1,2})?$/.test(String(target))||+target<=0)throw Error('请填写方案要求的总学分');
 if(raw.length>180000)throw Error('表格过大');
 let groups=new Map(),names=new Map(),codes=new Set(),rows=raw.trim().split(/\r?\n/);
 if(rows.length>2000)throw Error('表格过大');
 for(let i=0;i<rows.length;i++){
  if(!rows[i].trim())continue;
  const a=rows[i].split(rows[i].includes('\t')?'\t':/[,，]/).map(v=>v.trim());
  if(i===0&&/^(类别|课程类别)$/.test(a[0])&&/名称|课程/.test(a[2]))continue;
  if(a.length<4||a.length>6||!a[0]||!a[2]||a[2].length>240||a[0].length>180||[a[1],a[3]].some(v=>!/^\d{1,3}(?:\.\d{1,2})?$/.test(v)))throw Error(tr('请核对第 ')+(i+1)+tr(' 行的列数或学分'));
  const [name,req,title,credit,code='',manual='']=a;if(manual&&!['未修','未修读'].includes(manual))throw Error('第六列请填未修或留空');let g=groups.get(name);
  if(!g){g={name,required:+req,earned:0,courses:[]};groups.set(name,g);}
  if(g.required!==+req)throw Error('同一类别的要求学分不一致');
  const k=planKey(title);if(code&&codes.has(code))throw Error('表格中有重复课程代码');if(code)codes.add(code);
  if(g.courses.some(c=>planKey(c.name)===k&&(!code||!c.code||code===c.code)))throw Error('表格中有重复课程');
  names.set(k,(names.get(k)||0)+1);g.courses.push({name:title,code,manual,credit:+credit});
 }
 if(!groups.size)throw Error('请粘贴课程表格');
 const grade=s.grades||{},sch=s.schedule||{};
 const marks=grade.account&&planKey(grade.account)===planKey(sch.account)?(grade.grades||[]):[];
 const nowWeek=sch.start?Model.weekFor(today(),sch.start):0;
 const active=nowWeek>=1&&nowWeek<=Math.max(0,...(sch.courses||[]).flatMap(c=>(String(c.weeks||'').match(/\d+/g)||[]).map(Number)))?(sch.courses||[]):[];
 function result(score){let v=String(score??'').trim();if(/^\d+(?:\.\d+)?$/.test(v)&&+v<=100)return +v>=60?'passed':'failed';return /^(优|优秀|良|良好|中|中等|及格|合格|通过|已通过)$/.test(v)?'passed':/^(不及格|不合格|未通过)$/.test(v)?'failed':'unknown';}
 let sum=0;
 for(const g of groups.values()){
  for(const c of g.courses){let k=planKey(c.name),valid=names.get(k)===1;
   const matches=marks.filter(r=>planKey(r.name)===k&&r.credit!==''&&r.credit!=null&&Number(r.credit)===c.credit);
   const statuses=matches.map(r=>result(r.score));
   c.status=!valid?'unknown':statuses.includes('passed')?'passed':active.some(r=>planKey(r.name)===k)?'taking':statuses.includes('failed')?'failed':!matches.length&&c.manual?'unread':'unknown';
   if(c.status==='passed')g.earned+=c.credit;
  }
  sum+=Math.min(g.earned,g.required);
 }
 return {required:+target,earned:+sum.toFixed(2),groups:[...groups.values()],local:true};
}
function planBar(n,d){return planNumber(n)&&planNumber(d)&&d>0?'<progress max="'+d+'" value="'+Math.min(n,d)+'"></progress>':'';}
function setPlanFilter(f){planFilter=f;render();}
function setPlanSource(f){planGroups.clear();planFilter='all';planSource=f;render();}
function studyPlanPage(){
 const p=state.studyPlan||{},official=p.data?.groups?.length?p.data:null,local=state.localStudyPlan;let data=official,stamp=official?.synced;
 if(local&&(!official||planSource==='local')){try{data=planTable(local.table,local.required,state);stamp=local.synced;}catch(_){}}
 const busy=p.status==='loading'||state.online?.status==='syncing',error=planErrors[p.status];
 let h='<div class="row plan-title"><h1>'+tr('培养方案')+'</h1><button class="small-action" onclick="refreshSchool()" '+(busy?'disabled':'')+'>'+tr(busy?'正在同步…':'同步培养方案')+'</button></div>';
 if(error)h+='<p class="muted" role="status">'+tr(error)+(official?' · '+tr('显示上次同步的数据'):'')+'</p>';
 if(official&&local)h+='<div class="seg">'+[['school','教务方案'],['local','本机方案']].map(([v,n])=>'<button class="'+((data.local?v==='local':v==='school')?'on':'')+'" onclick="setPlanSource(\''+v+'\')">'+tr(n)+'</button>').join('')+'</div>';
 if(!data){h+='<div class="card plan-empty"><h2>'+tr(busy?'正在读取培养方案':'还没有培养方案')+'</h2><p class="muted">'+tr('同步后可查看各类别的要求学分和课程明细。')+'</p></div>';}
 else{
  const n=data.earned,d=data.required,ready=planNumber(n)&&planNumber(d)&&d>0;
  const pct=ready?Math.min(100,n/d*100):null;
  h+='<section class="card plan-hero"><div class="row"><b>'+tr('学分进度')+'</b><small>'+tr(data.local?'本机核对':'教务方案')+'</small></div><div class="plan-total"><strong>'+planFmt(n)+'</strong> / '+planFmt(d)+' '+tr('学分')+'</div>'+planBar(n,d)+'<div class="row"><span>'+tr('已修 / 要求')+'</span><b>'+(ready?planFmt(+pct.toFixed(1))+'% · '+tr('还差 ')+planFmt(Math.max(0,d-n))+' '+tr('学分'):tr('总进度待确认'))+'</b></div></section>';
  h+='<p class="muted">'+(data.local?tr('按本机成绩与课表核对，未匹配课程标为待核对。'):tr('上次同步')+' '+esc(syncStamp(stamp)))+'</p>';
  h+='<div class="row"><h2>'+tr('课程类别')+'</h2><select class="plan-select" aria-label="'+tr('修读状态')+'" onchange="setPlanFilter(this.value)">'+[['all','全部状态'],...Object.entries(planStatuses)].map(([v,t])=>'<option value="'+v+'" '+(planFilter===v?'selected':'')+'>'+tr(t)+'</option>').join('')+'</select></div>';
  let count=0;
  data.groups.forEach((g,i)=>{
   const courses=(g.courses||[]).filter(c=>planFilter==='all'||c.status===planFilter);if(planFilter!=='all'&&!courses.length)return;count++;
   const open=planGroups.has(i)||(planFilter!=='all'&&!planGroups.has(~i));
   h+='<section class="card plan-group"><button class="plan-summary" aria-expanded="'+open+'" onclick="togglePlanGroup('+i+','+open+')"><span><b>'+esc(g.name)+'</b><small>'+planFmt(g.earned)+' / '+planFmt(g.required)+' '+tr('学分')+'</small></span><span aria-hidden="true">'+(open?'⌃':'⌄')+'</span></button>'+planBar(g.earned,g.required);
   if(open&&!data.local&&(g.nature==='elective'||/选修|任选|限选/.test(g.name)))h+='<p class="muted">'+tr('这里显示教务返回的课程明细，可能不含完整选修目录。')+'</p>';
   if(open)h+=courses.length?courses.map(c=>'<div class="plan-course"><span><b>'+esc(c.name)+'</b><small>'+esc(c.code)+(c.code?' · ':'')+planFmt(c.credit)+' '+tr('学分')+'</small></span><em class="plan-'+esc(c.status)+'">'+tr(planStatuses[c.status]||planStatuses.unknown)+'</em></div>').join(''):'<p class="muted">'+tr(data.local?'此类别没有单列课程':'教务未返回此类别的课程明细')+'</p>';
   h+='</section>';
  });
  if(!count)h+='<p class="muted">'+tr('没有此状态的课程')+'</p>';
 }
 if(state.schedule?.account)h+='<button class="small-action" onclick="openPlanImport()">'+tr(local?'编辑本机方案':'从表格导入方案')+'</button>';
 return h;
}
function togglePlanGroup(i,open){planGroups.delete(i);planGroups.delete(~i);planGroups.add(open?~i:i);render();}
function openPlanImport(){const local=state.localStudyPlan||{};planOwner={account:state.schedule.account,key:state.schedule.studentKey};
 document.getElementById('gradeContent').innerHTML='<h2>'+tr('从表格导入方案')+'</h2><label>'+tr('方案要求总学分')+'<input id="planRequired" type="number" min="0.01" step="0.01" value="'+esc(local.required)+'"></label><label>'+tr('课程表格')+'<textarea id="planTable" rows="8" maxlength="180000">'+esc(local.table)+'</textarea></label><p class="muted">'+tr('按类别、类别要求学分、课程名称、课程学分、课程代码（可省略）的顺序，从表格复制，或用逗号分隔。')+' '+tr('已确认未修的课程可在第六列填“未修”。')+'</p><p id="planImportError" role="alert"></p><div class="row"><button class="small-action" onclick="finishPlanImport()">'+tr('取消')+'</button><button class="small-action" onclick="savePlanImport()">'+tr('保存')+'</button></div>';
 document.getElementById('gradeSheet').showModal();
}
function finishPlanImport(){planOwner=null;document.getElementById('gradeSheet').close();}
function savePlanImport(){if(!planOwner)return;let raw=document.getElementById('planTable').value,target=document.getElementById('planRequired').value;
 try{planTable(raw,target,state);if(window.Campus)Campus.saveStudyTable(planOwner.account,planOwner.key,raw,target);else throw Error('请在安卓应用中保存');planSource='local';}
 catch(e){document.getElementById('planImportError').textContent=tr(e.message);}
}
