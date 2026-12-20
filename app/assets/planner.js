(function(root){
'use strict';
function validDate(s){return /^\d{4}-\d{2}-\d{2}$/.test(s)&&Number.isFinite(Date.parse(s+'T00:00:00Z'))&&new Date(s+'T00:00:00Z').toISOString().slice(0,10)===s;}
function validTime(s){return /^([01]\d|2[0-3]):[0-5]\d$/.test(s);}
function occurs(e,d){if(!validDate(e.date)||d<e.date)return false;if(e.repeat!=='weekly')return e.date===d;return d<=(e.until||e.date)&&new Date(e.date+'T00:00:00Z').getUTCDay()===new Date(d+'T00:00:00Z').getUTCDay();}
function examItems(state){const cache=state.exams||{},school=state.schedule||{};return school.account&&cache.account===school.account&&(!school.studentKey||cache.studentKey===school.studentKey)?cache.items||[]:[];}
function examTimed(e){return !e.pending&&!e.cancelled&&!e.finished&&validDate(e.date)&&validTime(e.start)&&validTime(e.end)&&e.end>e.start;}
function manualExamMatch(e,manual){const name=s=>String(s||'').replace(/\s+/g,'').toLowerCase();return (manual||[]).some(m=>m.type==='exam'&&name(m.title)===name(e.title)&&m.start===e.start&&m.end===e.end&&occurs(m,e.date));}
function hasClock(e){return validTime(e.start)&&validTime(e.end)&&e.end>e.start;}
function periodRange(e){const first=Number(e.first),last=Number(e.last??e.first);return Number.isInteger(first)&&first>=1&&Number.isInteger(last)&&last>=first?{first,last}:null;}
function compareEvents(a,b){
 const ac=hasClock(a),bc=hasClock(b),ap=periodRange(a),bp=periodRange(b),ag=ac?0:ap?1:2,bg=bc?0:bp?1:2;
 if(ag!==bg)return ag-bg;
 const order=ac?a.start.localeCompare(b.start)||a.end.localeCompare(b.end):ap?ap.first-bp.first||ap.last-bp.last:0;
 return order||String(a.title||'').localeCompare(String(b.title||''))||String(a.id||'').localeCompare(String(b.id||''));
}
function listOn(state,date){const out=(state.events||[]).filter(e=>occurs(e,date)).map(e=>({...e,date,seriesDate:e.date,occurrence:date,imported:false}));for(const e of examItems(state))if(e.date===date&&examTimed(e)&&!manualExamMatch(e,state.events))out.push({...e,type:'exam',repeat:'once',until:date,occurrence:date,imported:true,schoolExam:true});if(!state.settings.hideImported){const cfg=state.legacySettings||{};Model.lessons(state.schedule,cfg,date).forEach((c,i)=>{const index=(state.schedule.courses||[]).indexOf(c),t=cfg.times||[];out.push({id:schoolId(c),title:c.name,type:'course',date,occurrence:date,place:c.info,note:c.weeks+' · 第'+c.first+'–'+c.last+'节',start:cfg.timeConfirmed&&t[c.first-1]?t[c.first-1][0]:'',end:cfg.timeConfirmed&&t[c.last-1]?t[c.last-1][1]:'',first:c.first,last:c.last,imported:true});});}const changes=(state.overrides||[]);const active=new Map(changes.map(c=>[c.sourceId+'@'+c.sourceDate,c]));const filtered=out.filter(e=>!active.has(e.id+'@'+date));for(const c of active.values())if(c.action==='move'&&c.date===date)filtered.push({id:'adjust-'+changeKey(c.sourceId,c.sourceDate),sourceId:c.sourceId,sourceDate:c.sourceDate,title:c.title,type:c.type,date,start:c.start,end:c.end,place:c.place,lead:c.lead,repeat:'once',until:date,adjusted:true,imported:c.sourceId.startsWith('imported-')});return filtered.sort(compareEvents);}
function focus(list,now){const min=Model.dateParts(now).minutes;return list.find(e=>hasClock(e)&&Model.minute(e.start)<=min&&Model.minute(e.end)>min)||list.find(e=>hasClock(e)&&Model.minute(e.start)>min)||null;}
function hash(s){let h=0x811c9dc5;for(let i=0;i<s.length;i++)h=Math.imul(h^s.charCodeAt(i),0x01000193);return (h>>>0).toString(16);}
function schoolId(c){return 'imported-'+hash([c.lessonId||'',c.name,c.day,c.first,c.last].join('\u001f'));}
function changeKey(id,date){return hash(id+'@'+date);}
const api={validDate,validTime,occurs,listOn,focus,hash,schoolId,changeKey,examItems,examTimed,manualExamMatch,hasClock,periodRange,compareEvents};if(typeof module!=='undefined')module.exports=api;else root.LocalPlanner=api;
})(this);
