const vm=require('node:vm'),fs=require('node:fs'),assert=require('node:assert/strict');
const dir=process.argv[2]||'app/assets', read=f=>fs.readFileSync(dir+'/'+f,'utf8');
let writes=0,markup='',partial='';
const app={set innerHTML(s){writes++;markup=s}},editor={open:false};
const document={body:{dataset:{}},documentElement:{},addEventListener(){},getElementById:k=>({app,editor})[k],querySelectorAll:()=>[],querySelector:s=>s.includes('.fade')?{set innerHTML(s){partial=s}}:null};
const ctx=vm.createContext({document,setTimeout(){},setInterval(){},scrollTo(){},addEventListener(){},console});
ctx.window=ctx;
for(const match of read('index.html').matchAll(/<script(?: src="([^"]+)")?>([\s\S]*?)<\/script>/g))vm.runInContext(match[1]?read(match[1]):match[2],ctx);
let count=0;
for(const language of ['zh-CN','en'])for(const theme of ['blue','green','night','lavender','apricot','anlongqing']){
ctx.receiveState({name:'测试',language,schedule:{account:'A',courses:[]},grades:{},events:[],settings:{theme},online:{status:'success'},studyPlan:{data:{synced:1,earned:56,required:155,groups:[{name:'通识选修',earned:3,required:12,courses:['taking','passed','unread','failed'].map(status=>({name:'课程',status,credit:3}))}]}}});
for(const tab of ['today','calendar','grades','agenda','power','settings','plan']){
 ctx.go(tab);assert.equal(document.body.dataset.theme,theme);assert.equal(document.body.dataset.language,language);
 assert.equal(markup.match(/onclick="go\('/g).length>=7,true);assert.match(markup,/aria-current="page"/);
 for(const [,src] of markup.matchAll(/<img[^>]* src="([^"]+)"/g))assert.ok(fs.existsSync(dir+'/'+src),src);
 if(tab==='calendar')ctx.changeCalendar('month');
 if(tab==='today'){let n=writes;partial='';ctx.refreshClock();assert.equal(writes,n);assert.equal(partial,'');vm.runInContext("state.name='更新'",ctx);ctx.refreshClock();assert.match(partial,/更新/)}
 if(tab==='plan'){ctx.togglePlanGroup(0,false);assert.match(markup,/plan-passed/);assert.match(markup,/plan-taking/)}
 count++;
}}
console.log(count,'template combinations passed');
// Fixed Shanghai time: no classes, upcoming, in session, and finished.
vm.runInContext(`globalThis.Date=class extends Date{constructor(...args){super(...(args.length?args:['2026-12-16T10:30:00+08:00']))}}`,ctx);
const demo={settings:{theme:'blue'},schedule:{courses:[]},language:'zh-CN',name:'同学',grades:{},events:[],power:{room:'示例',meters:{general:{remaining:'15.22'},ac:{remaining:'2.56',low:true}}}};
ctx.go('today');ctx.receiveState(demo);
assert.match(markup,/postcard quiet/);assert.match(markup,/15\.22/);assert.match(markup,/2\.56/);
demo.events.push({id:'c1',title:'数据结构<测试>',type:'course',date:'2026-12-16',start:'11:00',end:'12:00',place:'教室'});
ctx.receiveState(demo);assert.match(markup,/30 分钟后/);assert.match(markup,/数据结构&lt;测试&gt;/);
demo.events[0].start='10:00';demo.events[0].end='11:00';ctx.receiveState(demo);assert.match(markup,/width:50%/);
demo.events[0].end='10:30';ctx.receiveState(demo);assert.doesNotMatch(markup,/class="hero postcard/);
console.log('PASS: empty, upcoming, in progress, finished, meters and escaping');
