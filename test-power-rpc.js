const vm=require('node:vm');
const fs=require('node:fs');
const assert=require('node:assert/strict');
const src=fs.readFileSync(require('node:path').join(__dirname,'app/assets/power-rpc.js'),'utf8');
const responses=[], sent=[];
let token='test-session-only';
const window={};
const host={window,location:{origin:'https://ycard.ahu.edu.cn',pathname:'/plat/shouyeUser'},URLSearchParams,
  sessionStorage:{getItem:k=>k==='access_token'?token:'h5'},
  fetch:async(path,config)=>{
   sent.push({path, method:config.method, body:Object.fromEntries(config.body||[]), auth:config.headers['Synjones-Auth'],redirect:config.redirect});
   const {status=200,body}=responses.shift();
   return {status,ok:status===200,json:async()=>body};
  }
};
const rpc=vm.runInNewContext(src,host);
async function run(op,body,h={}) {
 const id=String(sent.length+1);
 if(body)responses.push(body);
 const started=rpc({op,id,...h});
 if(started.state!=='started')return started;
 await new Promise(setImmediate);
 return rpc({op:'poll',id});
}
const lev=(names,codes)=>names.map((name,i)=>({name,level:i+1,code:codes[i]}));
(async()=>{
 const catalog=await run('catalog',{body:{code:200,list:[
  {name:'电控缴费A',feeitemid:'101'},
  {name:'电控缴费B',feeitemid:'102'},
  {name:'电控缴费Ｃ',feeitemid:488},
  {name:'网费',feeitemid:'239'}]}});
 assert.equal(catalog.state,'ok');
 assert.deepEqual(JSON.parse(JSON.stringify(catalog.data)),[{group:'A',id:'101'},{group:'B',id:'102'},{group:'C',id:'488'}]);
 assert.equal(sent[0].path,'/charge/feeitem/showFeeitem');
 const defs=lev(['校区','楼栋','楼层','房间'],['campus','building','floor','room']);
 let trail=[], levels=[];
 for(let i=0;i<defs.length;i++){
  const options=[{name:['示例校区','示例楼照明','1层','示例楼照明-1-109'][i],value:'fixture-'+i}];
  const o=await run('choices',{body:{code:200,map:{total:i===0?defs:undefined,data:options}}},{entry:'488',levels,trail});
  assert.equal(o.state,'ok');
  assert.equal(sent.at(-1).body.level,String(i));
  assert.equal(sent.at(-1).body.type,'select');
  levels=o.data.levels;trail=[...trail,{key:levels[i].key,value:o.data.options[0].value}];
 }
 const pass=await run('reading',{body:{code:200,map:{showData:{信息:'信息：房间当前剩余电量32.50，电量单价0.56'}}}},{entry:'488',levels,trail});
 assert.equal(pass.state,'ok');
 assert.equal(pass.data.remaining,'32.50');
 assert.equal(sent.at(-1).body.type,'IEC');
 assert.equal(sent.at(-1).body.level,'4');
 assert.equal(sent.at(-1).redirect,'error');
 assert.equal(sent.at(-1).auth,'bearer test-session-only');
 assert(!JSON.stringify(pass).includes('test-session-only'));
 const abi=lev(['楼栋','楼层','房间'],['building','floor','room']);
 const three=await run('choices',{body:{code:0,map:{total:abi,data:[{name:'桃园一号楼空调',value:'b'}]}}},{entry:'101',levels:[],trail:[]});
 assert.equal(three.data.levels.length,3);
 const aTrail=[{key:'building',value:'b'},{key:'floor',value:'f'},{key:'room',value:'r'}];
 const z=await run('reading',{body:{code:0,map:{showData:{信息:'剩余电量：0 度，单价0.56'}}}},{entry:'101',trail:aTrail});
 assert.equal(z.data.remaining,'0');
 const err=await run('reading',{body:{code:200,map:{showData:{信息:'电量单价0.56'}}}},{entry:'101',trail:aTrail});
 assert.equal(err.state,'reading');
 assert.equal((await run('catalog',{status:401})).state,'auth');
 token='';
 assert.equal((await run('catalog')).state,'no-session');
 assert(sent.every(x=>/^\/charge\/feeitem\/(showFeeitem|getThirdData)$/.test(x.path)));
 console.log('PASS：目录筛选、三/四级房间、读数解析、401、无登录拦截及无支付路径');
})().catch(e=>{console.error(e);process.exitCode=1;});
