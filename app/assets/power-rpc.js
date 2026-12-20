(function (command) {
'use strict';
if (location.origin !== 'https://ycard.ahu.edu.cn' || !location.pathname.startsWith('/plat/')) return {state:'wrong-page'};
const box = window.__campusPowerRead || (window.__campusPowerRead = Object.create(null));
if (command.op === 'poll') {
  const item = box[command.id];
  if (item) delete box[command.id];
  return item || {state:'waiting'};
}
const token = sessionStorage.getItem('access_token');
if (!token) return {state:'no-session'};
const headers = {'Accept':'application/json','Synjones-Auth':'bearer '+token};
const source = sessionStorage.getItem('agentType');
if (source && /^[a-zA-Z0-9_-]{1,20}$/.test(source)) headers['syn-access-source'] = source;
const req = async(body) => {
  const path = body ? '/charge/feeitem/getThirdData' : '/charge/feeitem/showFeeitem';
  const cfg = {headers:{...headers},credentials:'same-origin',redirect:'error',cache:'no-store'};
  if(body){cfg.method='POST';cfg.body=new URLSearchParams(body);cfg.headers['Content-Type']='application/x-www-form-urlencoded;charset=UTF-8';}
  let response;
  try { response=await fetch(path,cfg); } catch(e) { throw 'network'; }
  if(response.status===401 || response.status===403) throw 'auth';
  if(!response.ok) throw 'http-'+response.status;
  let data;
  try{ data=await response.json(); } catch(e){ throw 'format'; }
  if(!data || Number(data.code)===401 || Number(data.code)===403)throw 'auth';
  if(data.code!=null && ![0,200].includes(Number(data.code)))throw 'service';
  return data;
};
const text=(s,max)=>typeof s==='string'?s.trim().slice(0,max):'';
const optionValue=(s)=>((typeof s==='string'||typeof s==='number')&&String(s).length<=256)?String(s):'';
function cleanLevels(total) {
  if(!Array.isArray(total)||total.length<3||total.length>4)throw 'levels';
  const sorted=total.slice().sort((a,b)=>Number(a.level)-Number(b.level));
  const names=sorted.map(x=>text(x.name,48));
  const expected=sorted.length===4?[/校区|校点|区域/,/楼栋|楼宇|楼号/,/楼层/,/房间|房号/]:[/楼栋|楼宇|楼号/,/楼层/,/房间|房号/];
  const codes=new Set();
  const levels=sorted.map((row,i)=>{
    const key=text(row.code,45);
    if(Number(row.level)!==i+1||!expected[i].test(names[i])||!(/^[a-zA-Z][a-zA-Z0-9_]*$/).test(key)||
       /^(feeitemid|type|level|constructor|prototype|tostring)$/i.test(key)||codes.has(key))throw 'levels';
    codes.add(key);
    return {key,name:names[i]};
  });
  return levels;
}
(async()=>{
  if(command.op==='catalog'){
    const data=await req(null);
    if(!Array.isArray(data.list))throw 'catalog';
    const entries=data.list.flatMap(row=>{
      const title=text(row?.name,60).normalize('NFKC').replace(/\s+/g,'');
      const m=title.match(/^电控缴费([ABC])$/i);
      const id=optionValue(row?.feeitemid);
      return m&&/^\d{1,12}$/.test(id)?[{group:m[1].toUpperCase(),id}]:[];
    });
    if(!entries.length)throw 'catalog';
    return Array.from(new Map(entries.map(x=>[x.group+':'+x.id,x])).values());
  }
  const trail=command.trail;
  if(!/^\d{1,12}$/.test(command.entry)||!Array.isArray(trail)||trail.length>4)throw 'bad-request';
  const fields={feeitemid:command.entry,type:command.op==='reading'?'IEC':'select',level:String(trail.length)};
  for(const c of trail){
    if(!/^[a-zA-Z][a-zA-Z0-9_]{0,44}$/.test(c.key)||Object.prototype.hasOwnProperty.call(fields,c.key)||/^(constructor|prototype|tostring)$/i.test(c.key)||!optionValue(c.value))throw 'bad-request';
    fields[c.key]=c.value;
  }
  if(command.op==='reading'){
    if(trail.length<3)throw 'bad-request';
    const data=await req(fields);
    const raw=text(data?.map?.showData?.['信息'],500).normalize('NFKC').replace(/\s+/g,'');
    const number=raw.match(/剩余电量:?([+-]?\d+(?:\.\d+)?)(?![\d.])/)?.[1];
    if(!number || !Number.isFinite(Number(number))) throw 'reading';
    return {remaining:number,checkedAt:Date.now()};
  }
  if(command.op!=='choices')throw 'bad-request';
  const data=await req(fields);
  const levels=data.map?.total ? cleanLevels(data.map.total) : command.levels;
  if(!Array.isArray(levels)||levels.length<=trail.length||trail.some((c,i)=>c.key!==levels[i].key))throw 'levels';
  if(!Array.isArray(data.map?.data))throw 'choices';
  return {levels,options:data.map.data.slice(0,6000).flatMap(row=>{
    const label=text(row?.name,180),value=optionValue(row?.value);
    return label&&value?[{label,value}]:[];
  })};
})().then(data=>{box[command.id]={state:'ok',data};},reason=>{
  box[command.id]={state:typeof reason==='string'?reason:'format'};
});
return {state:'started'};
})
