const translationPattern=new RegExp(Object.keys(CampusEnglish).sort((a,b)=>b.length-a.length).map(s=>s.replace(/[.*+?^${}()|[\]\\]/g,'\\$&')).join('|'),'g');
function english(){return document.body.dataset.language==='en';}
function tr(value){const s=String(value??'');if(!english())return s;return CampusEnglish[s]??s.replace(translationPattern,k=>CampusEnglish[k]);}
// Only static template segments are translated. Runtime course names and
// personal text stay untouched in the interpolated values.
function ui(parts,...values){return parts.reduce((out,part,i)=>out+tr(part)+(i<values.length?values[i]:''),'');}
function brandLogo(){return 'anlongqing.webp';}
function brandLogoAlt(){return tr('安珑箐头像');}
function decorationLogo(){return document.body.dataset.theme==='anlongqing'?'anlongqing.webp':'ahu-logo.svg';}
function locale(){return english()?'en-GB':'zh-CN';}
function monthLabel(value){return new Intl.DateTimeFormat(locale(),{year:'numeric',month:'long',timeZone:'Asia/Shanghai'}).format(new Date(value+'-01T12:00:00Z'));}

Object.assign(window,{english,tr,ui,brandLogo,brandLogoAlt,decorationLogo,locale,monthLabel});
