(function(){
 'use strict';
 if(document.readyState==='loading')return {kind:'waiting'};
 // Observed school route and server-rendered table. Never read browser storage.
 const path=location.pathname.match(/\/student\/for-std\/exam-arrange\/info\/(\d+)\/?$/);
 const table=document.querySelector('table#exams.exam-table');
 if(!path||!table)return {kind:'waiting'};
 const clean=s=>(s||'').replace(/\s+/g,' ').trim();
 const hash=s=>{let h=0x811c9dc5;for(let i=0;i<s.length;i++)h=Math.imul(h^s.charCodeAt(i),0x01000193);return (h>>>0).toString(16);};
 const validDate=s=>/^\d{4}-\d{2}-\d{2}$/.test(s)&&Number.isFinite(Date.parse(s+'T00:00:00Z'))&&new Date(s+'T00:00:00Z').toISOString().slice(0,10)===s;
 const items=[],seen=new Set();let invalid=0;
 table.querySelectorAll('tbody tr').forEach(row=>{
  if(row.classList.contains('tr-empty'))return;
  const cells=row.querySelectorAll('td');if(cells.length<3){invalid++;return;}
  const first=cells[1].firstElementChild,title=clean(first&&first.textContent),timeNode=cells[0].querySelector('.time');
  if(!title||!timeNode){invalid++;return;}
  const rawTime=clean(timeNode.textContent).replace(/[：]/g,':');
  const datePart=rawTime.match(/(\d{4})[-/.年](\d{1,2})[-/.月](\d{1,2})日?/);
  const date=datePart?[datePart[1],datePart[2].padStart(2,'0'),datePart[3].padStart(2,'0')].join('-'):'';
  const times=Array.from(rawTime.matchAll(/(\d{1,2}):([0-5]\d)/g)).map(m=>m[1].padStart(2,'0')+':'+m[2]);
  const start=times[0]||'',end=times[1]||'';
  const scheduled=validDate(date)&&/^(?:[01]\d|2[0-3]):[0-5]\d$/.test(start)&&/^(?:[01]\d|2[0-3]):[0-5]\d$/.test(end)&&end>start;
  const seatNode=cells[0].querySelector('[id^="seat-"]'),source=seatNode&&seatNode.id.match(/^seat-(\d+)$/);
  const seat=seatNode?clean(seatNode.textContent).replace(/^座位号\s*[:：]?\s*[（(]?/,'').replace(/[)）]$/,'').trim():'';
  const place=Array.from(cells[0].querySelectorAll('span')).filter(e=>e!==seatNode&&!e.querySelector('[id^="seat-"]')).map(e=>clean(e.textContent)).filter(Boolean).join(' ');
  const examType=Array.from(cells[1].querySelectorAll('.tag-span')).map(e=>clean(e.textContent)).filter(Boolean).join(' · ');
  const status=clean(cells[2].textContent),cancelled=/取消|作废/.test(status),finished=row.getAttribute('data-finished')==='true'||cancelled||/^已结束$/.test(status);
  const sourceKey=source?source[1]:'fallback-'+hash(title+'\u001f'+examType+'\u001f'+date+'\u001f'+start+'\u001f'+end);
  if(seen.has(sourceKey))return;seen.add(sourceKey);
  items.push({sourceKey,title,date:validDate(date)?date:'',start:scheduled?start:'',end:scheduled?end:'',place,seat,examType,finished,cancelled,pending:!scheduled,rawTime,status});
 });
 if(invalid)return {kind:'error',message:'考试页面有未能识别的记录，已有考试安排已保留'};
 if(!items.length){
  const empty=table.querySelector('.tr-empty');
  if(!empty||empty.classList.contains('hide')||!/暂无/.test(empty.textContent))return {kind:'waiting'};
 }
 return {kind:'exams',parserVersion:1,studentKey:path[1],complete:true,items};
})()
