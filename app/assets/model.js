(function(root){
'use strict';
const shanghaiTime=new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Shanghai',year:'numeric',month:'2-digit',day:'2-digit',hour:'2-digit',minute:'2-digit',hourCycle:'h23'});
function dateParts(d){const p=shanghaiTime.formatToParts(d);const v={};p.forEach(x=>v[x.type]=x.value);return {date:v.year+'-'+v.month+'-'+v.day,minutes:Number(v.hour)*60+Number(v.minute)};}
function dayNumber(s){return Math.floor(Date.parse(s+'T00:00:00Z')/86400000);}
function addDays(s,n){return new Date((dayNumber(s)+n)*86400000).toISOString().slice(0,10);}
function weekFor(date,start){return Math.floor((dayNumber(date)-dayNumber(start))/7)+1;}
function weekMatches(rule,week){if(week<1)return false;const odd=/单/.test(rule),even=/双/.test(rule);if(odd&&week%2===0||even&&week%2!==0)return false;return rule.replace(/[（(][^）)]*[）)]/g,'').replace(/[单双周\s]/g,'').split(/[,，、]/).some(part=>{const m=part.match(/^(\d+)(?:[~～—–-](\d+))?$/);return m&&week>=+m[1]&&week<=+(m[2]||m[1]);});}
function minute(t){const a=t.split(':');return +a[0]*60 + +a[1];}
function lessons(schedule,settings,date){if(!schedule||!schedule.start)return[];const mapped=settings.exceptions&&settings.exceptions[date];if(mapped==='off')return[];const actual=mapped||date;let day=new Date(actual+'T00:00:00Z').getUTCDay()||7;if(!mapped&&settings.hideWeekend!==false&&day>=6)return[];const week=weekFor(actual,schedule.start);return(schedule.courses||[]).filter(c=>c.day===day&&weekMatches(c.weeks,week)).sort((a,b)=>a.first-b.first||a.name.localeCompare(b.name));}
function focus(courses,settings,minutes){if(!settings.timeConfirmed)return null;const times=settings.times||[];const ongoing=courses.find(c=>times[c.first-1]&&times[c.last-1]&&minute(times[c.first-1][0])<=minutes&&minute(times[c.last-1][1])>minutes);return ongoing||courses.find(c=>times[c.first-1]&&minute(times[c.first-1][0])>minutes)||null;}
// Group only for presentation. Keep every distinct meeting, without altering the stored course array.
function courseGroups(courses){
 const groups=new Map();
 for(const c of courses||[]){
  const key=JSON.stringify([c.lessonId||'',c.name]);
  if(!groups.has(key))groups.set(key,{name:c.name,segments:[],seen:new Set()});
  const group=groups.get(key),meeting=JSON.stringify([c.day,c.weeks,c.first,c.last,c.info]);
  if(!group.seen.has(meeting)){group.seen.add(meeting);group.segments.push(c);}
 }
 return Array.from(groups.values(),g=>({name:g.name,segments:g.segments.sort((a,b)=>a.day-b.day||a.first-b.first||String(a.weeks).localeCompare(String(b.weeks),undefined,{numeric:true}))}));
}
const api={dateParts,dayNumber,addDays,weekFor,weekMatches,minute,lessons,focus,courseGroups};if(typeof module!=='undefined')module.exports=api;else root.Model=api;
})(this);
