// Week timetable and single-occurrence controls. School data remains a local snapshot.
let calendarView='week',weekAnchor='',weekDirection=1,weekendOpen=false,currentOccurrence=null,longPressUntil=0;
function monday(date){return Model.addDays(date,-((new Date(date+'T00:00:00Z').getUTCDay()+6)%7));}
function changeCalendar(view){if(view==='week')weekAnchor=monday(selected||today());calendarView=view;render();}
function moveWeek(step){weekAnchor=Model.addDays(weekAnchor||monday(today()),step*7);weekDirection=step<0?-1:1;render();}
function currentWeek(){weekAnchor=monday(today());selected=today();render();}
function weekLanes(events){const sorted=events.slice().sort((a,b)=>a.top-b.top||a.bottom-b.bottom);let cluster=[],end=-1;
 const flush=()=>{const lanes=[];for(const e of cluster){let lane=lanes.findIndex(x=>x<=e.top);if(lane<0)lane=lanes.length;lanes[lane]=e.bottom;e.lane=lane;}for(const e of cluster)e.columns=lanes.length;cluster=[];};
 for(const e of sorted){if(cluster.length&&e.top>=end){flush();end=-1;}cluster.push(e);end=Math.max(end,e.bottom);}if(cluster.length)flush();return sorted;}
function calendarToolbar(){return `<div class="calendar-switch"><button class="${calendarView==='week'?'on':''}" onclick="changeCalendar('week')">${tr('周课表')}</button><button class="${calendarView==='month'?'on':''}" onclick="changeCalendar('month')">${tr('月历')}</button></div>`;}
function weekCalendar(){const start=weekAnchor||monday(today());weekAnchor=start;const dates=Array.from({length:7},(_,i)=>Model.addDays(start,i)),items=dates.map(list),clock=!!state.legacySettings?.timeConfirmed||!(state.schedule.courses||[]).length;
 const days=weekendOpen||items[5].length||items[6].length?7:5;
 const timed=items.flat().filter(e=>e.start&&e.end);const low=clock?Math.min(480,...timed.map(e=>Math.floor(Model.minute(e.start)/60)*60)):0;
 const high=clock?Math.max(1320,...timed.map(e=>Math.ceil(Model.minute(e.end)/60)*60)):13;
 const scale=clock?.8:44,height=(high-low)*scale,week=state.schedule.start?Model.weekFor(start,state.schedule.start):null;
 let out=`<div class="row"><h1>${tr('一周课表')}</h1>${calendarToolbar()}</div><div class="week-controls"><button onclick="moveWeek(-1)" aria-label="${tr('上周')}">‹</button><div><b>${start.slice(5).replace('-','/')} — ${dates[6].slice(5).replace('-','/')}</b><small>${week&&week>0?tr('教学周')+' '+week:tr('按日期查看安排')}</small></div><button onclick="moveWeek(1)" aria-label="${tr('下周')}">›</button></div><div class="row week-tools"><button class="small-action" onclick="currentWeek()">${tr('回到本周')}</button><button class="small-action" onclick="weekendOpen=!weekendOpen;render()">${days===7?tr('含周末'):tr('显示周末')}</button></div>`;
 if(!clock)out+=`<div class="notice">${tr('当前按节次展示；核对校区作息后可查看精确钟点并使用提醒。')} <button class="small-action" onclick="go('settings')">${tr('去设置')}</button></div>`;
 out+=`<div class="week-board" data-low="${low}" data-scale="${scale}" style="--days:${days};--direction:${weekDirection}"><div class="week-head"><span class="axis-cap">${clock?tr('时间'):tr('节次')}</span>${dates.slice(0,days).map((d,i)=>`<button class="${d===today()?'is-today':''}" onclick="selected='${d}';openEditor()"><span>${courseDay(i+1)}</span><b>${Number(d.slice(8))}</b></button>`).join('')}</div><div class="week-body" style="height:${height}px"><div class="week-axis">`;
 for(let t=low;t<=high;t+=clock?60:1)out+=`<span style="top:${(t-low)*scale}px">${clock?String(t/60).padStart(2,'0')+':00':t<13?String(t+1):''}</span>`;
 out+='</div>';
 for(let i=0;i<days;i++){
  out+=`<div class="week-column ${dates[i]===today()?'today-column':''}">`;
  for(let t=low;t<=high;t+=clock?60:1)out+=`<i class="hour-rule" style="top:${(t-low)*scale}px"></i>`;
  const layout=weekLanes(items[i].filter(e=>clock?e.start&&e.end:e.first&&e.last).map(e=>({e,top:clock?(Model.minute(e.start)-low)*scale:(e.first-1)*scale,bottom:clock?(Model.minute(e.end)-low)*scale:e.last*scale})));
  for(const l of layout){const e=l.e,color=parseInt(LocalPlanner.hash(e.title).slice(-3),16)%5;
   out+=`<button class="week-chip tone-${color} ${e.adjusted?'changed':''}" data-occurrence="${esc(e.id)}" data-date="${dates[i]}" style="top:${l.top+2}px;height:${Math.max(27,l.bottom-l.top-4)}px;left:calc(${l.lane*100/l.columns}% + 2px);width:calc(${100/l.columns}% - 4px)" onclick="if(Date.now()>longPressUntil)openOccurrence('${e.id}','${dates[i]}')"><strong>${esc(e.title)}</strong><span>${esc(e.imported&&e.place.includes('校区')?e.place.trim().split(/\s+/).slice(1,2).join(' '):e.place||tr('地点待定'))}</span>${e.adjusted?`<em>${tr('已调整')}</em>`:''}</button>`;
  }
  if(clock&&dates[i]===today())out+=`<i class="now-rule" style="top:${(Model.dateParts(new Date()).minutes-low)*scale}px"></i>`;
  out+='</div>';
 }
 out+='</div></div>';
 const unplaced=items.flatMap((rows,i)=>rows.filter(e=>clock?!e.start:!e.first).map(e=>({e,date:dates[i]})));
 if(unplaced.length)out+=`<div class="section"><h2>${tr('其他安排')}</h2></div>`+unplaced.map(({e,date})=>`<div class="muted">${date}</div>`+card(e,date)).join('');
 const changes=(state.overrides||[]).filter(c=>c.sourceDate>=start&&c.sourceDate<=dates[6]||c.date>=start&&c.date<=dates[6]);
 if(changes.length)out+=`<details class="change-history card"><summary>${tr('本周调整')} · ${changes.length}</summary>${changeRows(changes)}</details>`;
 out+=`<p class="hint">${tr('点击或长按课程可查看详情、单次调课或停课；点击日期可添加安排。')}</p>`;return out;}
function changeRows(rows){return rows.map(c=>`<div class="change-row"><div><b>${esc(c.title)}</b><small>${esc(c.sourceDate)} · ${c.action==='cancel'?tr('本次停课'):tr('调至')+' '+esc(c.date)+' '+esc(c.start)}</small></div><button class="small-action" onclick="restoreChange('${c.key||LocalPlanner.changeKey(c.sourceId,c.sourceDate)}')">${tr('撤销')}</button></div>`).join('');}
function openChanges(){const box=document.getElementById('editorContent');box.innerHTML=`<div class="handle"></div><div class="row"><h2>${tr('单次调整记录')}</h2><button onclick="closeEditor()">✕</button></div>`+((state.overrides||[]).length?changeRows(state.overrides):`<div class="empty">${tr('暂无单次调整')}</div>`);const d=document.getElementById('editor');if(!d.open)d.showModal();}
function openOccurrence(id,date){if(id.startsWith('school-exam-')){openSchoolExam(id);return;}const e=list(date).find(x=>x.id===id);if(!e)return;currentOccurrence={...e,sourceId:e.sourceId||e.id,sourceDate:e.sourceDate||date};const period=LocalPlanner.periodRange(e),timeLabel=LocalPlanner.hasClock(e)?e.start+' — '+e.end:period?tr('节次')+' '+period.first+(period.last!==period.first?'–'+period.last:''):tr('待定');const box=document.getElementById('editorContent');
 box.innerHTML=`<div class="handle"></div><div class="row"><span class="chip">${types[e.type]}</span><button onclick="closeEditor()">✕</button></div><h1 class="occurrence-title">${esc(e.title)}</h1><p class="muted">${esc(date)} · ${esc(timeLabel)}</p><div class="detail-place">${esc(e.place||tr('地点待定'))}</div><div class="notice">${tr('只调整本次安排。')}</div>${e.start?`<div class="occurrence-actions"><button class="button" onclick="moveOccurrenceForm()">${tr('本次调课')}</button><button class="button secondary delete" onclick="saveOccurrence('cancel')">${tr('本次停课')}</button></div>`:`<button class="button" onclick="closeEditor();go('settings')">${tr('先核对校区作息')}</button>`}${e.adjusted?`<button class="small-action" onclick="restoreChange('${LocalPlanner.changeKey(e.sourceId,e.sourceDate)}')">${tr('恢复原安排')}</button>`:''}${!e.imported&&!e.adjusted?`<button class="small-action" onclick="openEditor(state.events.find(x=>x.id==='${e.id}'), '${e.type}')">${tr('编辑整个日程')}</button>`:''}`;
 const dialog=document.getElementById('editor');if(!dialog.open)dialog.showModal();}
function moveOccurrenceForm(){const e=currentOccurrence;if(!e)return;document.getElementById('editorContent').innerHTML=`<div class="handle"></div><div class="row"><h2>${tr('本次调课')}</h2><button onclick="closeEditor()">✕</button></div><p class="muted">${esc(e.title)} · ${esc(e.sourceDate)}</p><div class="field"><label>${tr('调整到日期')}</label><input id="changeDate" type="date" value="${e.date}"></div><div class="fields"><div class="field"><label>${tr('开始时间')}</label><input id="changeStart" type="time" value="${e.start}"></div><div class="field"><label>${tr('结束时间')}</label><input id="changeEnd" type="time" value="${e.end}"></div></div><div class="field"><label>${tr('地点')}</label><input id="changePlace" maxlength="200" value="${esc(e.place)}"></div><p class="hint">${tr('保存后，首页、小组件和提醒会一起更新。')}</p><button class="button" onclick="saveOccurrence('move')">${tr('保存本次调整')}</button>`;}
function saveOccurrence(action){const e=currentOccurrence;if(!e)return;let row={sourceId:e.sourceId,sourceDate:e.sourceDate,action};if(action==='cancel'&&!confirm(tr('仅取消这一次安排和提醒？')))return;
 if(action==='move'){Object.assign(row,{date:document.getElementById('changeDate').value,start:document.getElementById('changeStart').value,end:document.getElementById('changeEnd').value,place:document.getElementById('changePlace').value.trim()});if(!LocalPlanner.validDate(row.date)||!LocalPlanner.validTime(row.start)||!LocalPlanner.validTime(row.end)||row.end<=row.start){notify(tr('请填写名称，并选择有效的日期和起止时间'));return;}const collision=list(row.date).some(x=>!(x.id===e.id&&row.date===e.date)&&x.start&&x.start<row.end&&x.end>row.start);if(collision&&!confirm(tr('这一天有时间重叠的安排，仍要保存吗？')))return;}
 if(window.Campus)Campus.saveOccurrenceChange(JSON.stringify(row));else{Object.assign(row,{key:LocalPlanner.changeKey(e.sourceId,e.sourceDate),title:e.title,type:e.type,lead:e.lead??-2});state.overrides=(state.overrides||[]).filter(x=>x.key!==row.key);state.overrides.push(row);closeEditor();render();notify(tr('已保存'));}}
function restoreChange(key){if(!confirm(tr('撤销这次调整，恢复原安排？')))return;if(window.Campus)Campus.restoreOccurrence(key);else{state.overrides=(state.overrides||[]).filter(c=>(c.key||LocalPlanner.changeKey(c.sourceId,c.sourceDate))!==key);closeEditor();render();}}
function refreshExams(){if(window.Campus&&Campus.refreshExams)Campus.refreshExams();else notify(tr('请在安卓应用中查询学校考试安排'));}
function schoolExamCard(e){
 const date=e.date||tr('日期待公布');
 if(!e.pending)return `<div class="muted exam-date">${esc(date)}</div>`+card({...e,type:'exam',schoolExam:true,imported:true},e.date);
 return `<button class="card exam-pending" onclick="openSchoolExam('${e.id}')"><div class="row"><h3>${esc(e.title)}</h3><span class="chip exam">${tr('时间待公布')}</span></div><p class="muted">${esc(date)} · ${esc(e.place||tr('地点待定'))}</p><span class="chip">${tr('教务导入')}</span>${e.examType?`<span class="chip">${esc(tr(e.examType))}</span>`:''}</button>`;
}
function examPage(){
 const all=LocalPlanner.examItems(state),d=today(),minute=Model.dateParts(new Date()).minutes;
 const ended=e=>e.finished||e.cancelled||e.date&&(e.date<d||e.date===d&&e.end&&Model.minute(e.end)<=minute);
 const future=all.filter(e=>!ended(e)).sort((a,b)=>(a.date||'9999').localeCompare(b.date||'9999')||(a.start||'99').localeCompare(b.start||'99'));
 const past=all.filter(ended).sort((a,b)=>(b.date||'').localeCompare(a.date||''));
 const manual=state.events.filter(e=>e.type==='exam').sort((a,b)=>a.date.localeCompare(b.date)||a.start.localeCompare(b.start));
 const unmatched=future.filter(e=>!LocalPlanner.manualExamMatch(e,manual)),matched=future.length-unmatched.length;
 const next=future.find(LocalPlanner.examTimed),cache=state.exams||{};
 let h=`<h1>${tr('考试')}</h1><section class="exam-sync-card"><div class="row"><div><h2>${tr('教务考试安排')}</h2></div><span class="exam-count">${future.length}<small>${tr('场待考')}</small></span></div><p>${tr('同步后自动加入日程。')}</p>${next?`<div class="exam-next"><span>${tr('最近一场')}</span><strong>${esc(next.title)}</strong><small>${esc(next.date)} · ${esc(next.start)} — ${esc(next.end)}</small></div>`:''}<div class="row"><span class="muted">${cache.synced?tr('最近查询：')+syncStamp(cache.synced):tr('尚未查询学校考试安排')}</span><button class="button small" data-refresh onclick="refreshExams()">${tr('查询并更新')}</button></div></section>`;
 if(matched)h+=`<div class="notice">${tr('同时间的手动考试已保留，未重复添加。')}${future.filter(e=>LocalPlanner.manualExamMatch(e,manual)).map(e=>`<br><button class="small-action" onclick="openSchoolExam('${e.id}')">${esc(e.title)} · ${tr('查看教务详情')} →</button>`).join('')}</div>`;
 h+=unmatched.map(schoolExamCard).join('');
 if(cache.synced&&!future.length)h+=`<div class="notice">${tr('暂无待考的教务安排。')}</div>`;
 if(future.some(e=>e.pending))h+=`<p class="hint">${tr('未公布时间的考试暂不提醒。')}</p>`;
 h+=`<div class="section row"><h2>${tr('手动考试')}</h2><button class="small-action" onclick="openEditor(null,'exam')">${tr('＋ 添加')}</button></div>`;
 h+=manual.length?manual.map(e=>`<div class="muted exam-date">${esc(e.date)}</div>`+card(e,e.date)).join(''):`<p class="muted">${tr('暂无手动考试')}</p>`;
 if(past.length)h+=`<details class="card exam-history"><summary>${tr('已结束的教务考试')} · ${past.length}</summary>${past.map(schoolExamCard).join('')}</details>`;
 return h;
}
function openSchoolExam(id){
 const e=LocalPlanner.examItems(state).find(e=>e.id===id);if(!e)return;
 const box=document.getElementById('editorContent');box.innerHTML=`<div class="handle"></div><div class="row"><span class="chip exam">${tr('教务导入')}</span><button onclick="closeEditor()" aria-label="${tr('关闭')}">✕</button></div><h1 class="occurrence-title">${esc(e.title)}</h1><dl class="exam-detail"><dt>${tr('考试类型')}</dt><dd>${esc(e.examType?tr(e.examType):tr('待公布'))}</dd><dt>${tr('考试日期')}</dt><dd>${esc(e.date||tr('日期待公布'))}</dd><dt>${tr('考试时间')}</dt><dd>${e.pending?esc(e.rawTime||tr('时间待公布')):esc(e.start+' — '+e.end)}</dd><dt>${tr('考试地点')}</dt><dd>${esc(e.place||tr('地点待定'))}</dd><dt>${tr('座位号')}</dt><dd class="exam-seat">${esc(e.seat||tr('待公布'))}</dd></dl><p class="hint">${tr('提醒沿用应用设置。')}</p>${LocalPlanner.examTimed(e)?`<button class="button" onclick="closeEditor();openFromWidget('calendar','${e.date}')">${tr('查看所在周的日程')}</button>`:''}`;
 const dialog=document.getElementById('editor');if(!dialog.open)dialog.showModal();
}
function openWidgetSetup(){
 const box=document.getElementById('editorContent');box.innerHTML=`<div class="handle"></div><div class="row"><h2>${tr('添加桌面小组件')}</h2><button onclick="closeEditor()" aria-label="${tr('关闭')}">✕</button></div><div class="widget-setup" data-widget-setup><img class="widget-setup-art" src="widget-mascot.webp" alt="${tr('安珑箐举牌')}"><p id="widgetSetupStatus" class="notice" role="status">${tr('正在检查桌面支持…')}</p><button class="button" onclick="requestDesktopWidget()">${tr('一键添加')}</button><div class="widget-manual"><h3>${tr('手动添加')}</h3><ol><li>${tr('长按桌面空白处，打开小组件。')}</li><li>${tr('若显示“原子组件”，找到其中的“安卓小组件”入口。')}</li><li>${tr('找到“安珑箐 · 下节课”，拖到桌面空位，建议 4×2。')}</li></ol><button class="small-action" onclick="if(window.Campus)Campus.widgetHome();else notify(tr('请在安卓应用中添加小组件'))">${tr('前往桌面 →')}</button></div><p class="hint">${tr('组件加载失败时，可先修复，再尝试移除并重新添加。')}</p><div class="row widget-support"><button class="button secondary small" onclick="repairDesktopWidget()">${tr('修复已添加组件')}</button><button class="small-action" onclick="if(window.Campus)Campus.widgetDiagnostic();else notify(tr('请在安卓应用中添加小组件'))">${tr('复制诊断')}</button></div></div>`;
 const d=document.getElementById('editor');if(!d.open)d.showModal();if(window.Campus&&Campus.widgetStatus)Campus.widgetStatus();else widgetStatusReceived({},'preview');
}
function requestDesktopWidget(){if(window.Campus&&Campus.addWidget)Campus.addWidget();else widgetStatusReceived({},'preview');}
function repairDesktopWidget(){const el=document.getElementById('widgetSetupStatus');if(el)el.textContent=tr('正在重新发送组件…');if(window.Campus&&Campus.repairWidget)Campus.repairWidget();else widgetStatusReceived({},'preview');}
window.widgetStatusReceived=(s,result)=>{
 const el=document.getElementById('widgetSetupStatus');if(!el||!document.getElementById('editor').open)return;
 let message='';
 if(result==='preview')message=tr('请在安卓应用中添加小组件');
 else if(result==='requested')message=tr('请在系统弹窗确认；未弹出时可手动添加。');
 else if(result==='unsupported')message=tr('当前桌面不支持一键添加，请手动添加。');
 else if(result==='unregistered'||s.registered===false)message=tr('系统未识别组件。覆盖安装后打开应用，无需卸载。');
 else if(result==='error')message=tr('一键添加失败，请手动添加。');
 else if(result==='repaired')message=s.count?tr('已发起修复。若仍加载失败，请重新添加。'):tr('暂无小组件，请先添加。');
 else if(s.count)message=tr('桌面已有组件。若显示加载失败，可点击下方修复。');
 else if(s.request==='requested')message=tr('添加请求已发送，尚未确认。没有弹窗可按下方步骤手动添加。');
 else message=s.supported?tr('桌面支持一键添加，也可以按下方步骤手动添加。'):tr('当前桌面不支持一键添加，请手动添加。');
 if(s.vivo)message+=' '+tr('vivo 使用兼容布局。');
 el.textContent=message;
};
window.openFromWidget=(target,date)=>{if(target==='calendar'){const d=LocalPlanner.validDate(date)?date:today();weekAnchor=monday(d);selected=d;calendarView='week';}go(target==='calendar'?'calendar':target==='settings'?'settings':'today');};
let pressTimer,pressOrigin,swipeOrigin;
document.addEventListener('pointerdown',e=>{const item=e.target.closest('[data-occurrence]');swipeOrigin=e.target.closest('.week-board')?[e.clientX,e.clientY]:null;if(!item)return;pressOrigin=[e.clientX,e.clientY];pressTimer=setTimeout(()=>{longPressUntil=Date.now()+600;openOccurrence(item.dataset.occurrence,item.dataset.date);},480);});
document.addEventListener('pointermove',e=>{if(pressOrigin&&Math.hypot(e.clientX-pressOrigin[0],e.clientY-pressOrigin[1])>12)clearTimeout(pressTimer);});
document.addEventListener('pointerup',e=>{clearTimeout(pressTimer);pressOrigin=null;if(swipeOrigin&&!document.getElementById('editor').open){const dx=e.clientX-swipeOrigin[0],dy=e.clientY-swipeOrigin[1];if(Math.abs(dx)>90&&Math.abs(dy)<40)moveWeek(dx>0?-1:1);}swipeOrigin=null;});document.addEventListener('pointercancel',()=>{clearTimeout(pressTimer);pressOrigin=null;swipeOrigin=null;});

function updateWeekNow(){const b=document.querySelector('.week-board'),line=b?.querySelector('.now-rule');if(line){const y=(Model.dateParts(new Date()).minutes-Number(b.dataset.low))*Number(b.dataset.scale);line.style.top=y+'px';line.style.display=y>=0&&y<=b.querySelector('.week-body').offsetHeight?'block':'none';}}
