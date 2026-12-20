// 水镜。只在小面积控件上使用折射；页面文字始终在镜片上方。
(function () {
  'use strict';
  if (!document.createElement || !window.requestAnimationFrame) return;
  const root = document.getElementById('app');
  const screen = document.createElement('div');
  const reduce = window.matchMedia?.('(prefers-reduced-motion: reduce)');
  const moving = () => document.body.dataset.motion !== 'off' && !reduce?.matches;
  const clamp = (v,min,max) => Math.min(max,Math.max(min,v));
  let dock, lens, items, page, language, selected = 0, focus = -1;
  let pitch = 0, left = 0, x = 0, target = 0, speed = 0, last = 0, raf = 0;
  let contact = null, suppressUntil = 0;
  root.append(screen);

  // R/G encode horizontal and vertical sampling offsets. Keep the optical axis neutral.
  function optics() {
    if (!window.CSS?.supports('backdrop-filter','url("#refraction")')) return;
    const size = 120, map = document.createElement('canvas');
    map.width = map.height = size;
    const ctx = map.getContext('2d');
    if (!ctx) return;
    const pixels = ctx.createImageData(size,size);
    for (let j=0;j<size;j++) for (let i=0;i<size;i++) {
      const u=(i+.5)*2/size-1, v=(j+.5)*2/size-1;
      const r=Math.hypot(u,v), edge=clamp((r-.58)/.42,0,1);
      const bend = r>1 ? 0 : (14 + 122*Math.sin(edge*Math.PI)*edge);
      pixels.data.set([128-bend*u,128-bend*v,128,255],4*(j*size+i));
    }
    ctx.putImageData(pixels,0,0);
    const ns='http://www.w3.org/2000/svg', svg=document.createElementNS(ns,'svg');
    svg.setAttribute('aria-hidden','true');
    svg.style.cssText='position:absolute;width:0;height:0;pointer-events:none;top:0';
    svg.innerHTML='<defs><filter id="refraction" x="0%" y="0%" width="100%" height="100%" color-interpolation-filters="sRGB">'+
      '<feImage x="0" y="0" width="100%" height="100%" preserveAspectRatio="none" result="field"/>'+
      '<feDisplacementMap in="SourceGraphic" in2="field" scale="17" xChannelSelector="R" yChannelSelector="G"/></filter></defs>';
    svg.querySelector('feImage').setAttributeNS('http://www.w3.org/1999/xlink','href',map.toDataURL());
    document.body.prepend(svg);
    document.body.classList.add('optics');
  }

  function paint() {
    const drag = contact && contact.dragging && moving();
    const squash = moving() ? Math.min(.27,Math.abs(speed)*.00012) : 0;
    const k = drag ? 1.11 : 1;
    lens.style.transform='translate3d('+(left+x*pitch)+'px,0,0) scale('+(k+squash)+','+(k-squash*.52)+')';
    lens.style.setProperty('--shine',clamp(32-speed*.022,8,86)+'%');
    const nearest = clamp(Math.round(x),0,items.length-1);
    if (nearest !== focus) {
      items[focus]?.classList.remove('in-lens');
      items[nearest].classList.add('in-lens');
      focus = nearest;
    }
  }

  function tick(now) {
    const dt = last ? clamp((now-last)/1000,.001,.033) : .016;
    last=now;
    // Integrate in small steps so high-refresh phones and dropped frames settle alike.
    const steps=Math.ceil(dt/.006), h=dt/steps;
    for(let i=0;i<steps;i++) {
      speed+=((target-x)*pitch*430-speed*31)*h;
      x+=speed*h/pitch;
    }
    x=clamp(x,-.09,items.length-.91);
    raf=0;
    if ((Math.abs(target-x)*pitch<.15 && Math.abs(speed)<3) || !moving()) {
      x=target;speed=last=0;
    } else raf=requestAnimationFrame(tick);
    paint();
  }
  function settle(to,instant=false) {
    target=to;
    if (instant || !moving()) {
      cancelAnimationFrame(raf);raf=speed=last=0;x=to;paint();
    } else if (!raf && pitch) raf=requestAnimationFrame(tick);
  }
  function layout() {
    if (!dock) return;
    const first=items[0];
    const width=first.getBoundingClientRect().width;
    if (!width) return;
    pitch=width;
    left=first.offsetLeft;
    lens.style.width=pitch+'px';
    settle(selected,true);
  }
  function at(e) {
    return (e.clientX-dock.getBoundingClientRect().left-dock.clientLeft-left)/pitch-.5;
  }
  function release(e) {
    if (!contact || e.pointerId!==contact.id) return;
    const dragged=contact.dragging;
    contact=null;
    dock.classList.remove('tracking');
    if (!dragged) return;
    if (e.type!=='pointerup') return settle(selected);
    suppressUntil=performance.now()+450;
    const r=dock.getBoundingClientRect();
    const id=clamp(Math.round(at(e)),0,items.length-1);
    if (e.clientY<r.top-35 || e.clientY>r.bottom+35 || id===selected) return settle(selected);
    window.go(items[id].dataset.tab);
  }
  function bindDock() {
    items=Array.from(dock.querySelectorAll('button'));
    lens=document.createElement('i');
    lens.className='liquid-lens';
    lens.setAttribute('aria-hidden','true');
    dock.append(lens);
    dock.addEventListener('pointerdown',e=>{
      if (!pitch || contact || e.isPrimary===false || e.button!==0) return;
      suppressUntil=0;
      contact={id:e.pointerId,start:e.clientX,dragging:false};
      // Capture on the original button: preserving its click also preserves keyboard activation.
      const button=e.target.closest('button');
      if (button) { try { button.setPointerCapture(e.pointerId); } catch (_) {} }
    });
    dock.addEventListener('pointermove',e=>{
      if (!contact || e.pointerId!==contact.id) return;
      if (!contact.dragging && Math.abs(e.clientX-contact.start)<5) return;
      contact.dragging=true;
      dock.classList.add('tracking');
      const n=clamp(at(e),0,items.length-1);
      speed=clamp((n-x)*pitch*35,-1650,1650);
      cancelAnimationFrame(raf);raf=last=0;
      x=moving()?n:Math.round(n);
      paint();
    });
    for(const name of ['pointerup','pointercancel','lostpointercapture']) dock.addEventListener(name,release);
    dock.addEventListener('click',e=>{
      if(e.detail && performance.now()<suppressUntil) {e.stopImmediatePropagation();e.preventDefault();}
    },true);
  }
  function show(html,nav,current) {
    const previous=selected, first=!dock || language!==document.body.dataset.language;
    const local = !first && page===current && moving();
    const prevSwitch = local && screen.querySelector('.seg .on,.calendar-switch .on');
    const from = prevSwitch && prevSwitch.offsetLeft;
    screen.innerHTML=html;
    if (prevSwitch) {
      const next=screen.querySelector('.seg .on,.calendar-switch .on');
      if (next && Math.abs(next.offsetLeft-from)>1) {
        next.style.setProperty('--start',(from-next.offsetLeft)+'px');
        next.classList.add('sliding');
      }
    }
    if (first) {
      dock?.remove();
      root.insertAdjacentHTML('beforeend',nav);
      dock=root.querySelector('nav');
      focus=-1; contact=null;language=document.body.dataset.language;
      bindDock();
    }
    selected=items.findIndex(b=>b.dataset.tab===current);
    if (selected<0) selected=0;
    items.forEach((b,i)=>{
      b.classList.toggle('active',i===selected);
      if (i===selected) b.setAttribute('aria-current','page');
      else b.removeAttribute('aria-current');
    });
    if (first || !pitch) layout();
    else if (!contact && (previous!==selected || !moving())) settle(selected);
    if (page && page!==current && moving()) {
      const dx=previous<selected?23:-23;
      screen.querySelector('.fade')?.animate?.([
        {opacity:.42,transform:'translate3d('+dx+'px,4px,0) scale(.989)'},
        {opacity:1,transform:'translate3d(0,0,0) scale(1)'}
      ],{duration:320,easing:'cubic-bezier(.18,.82,.2,1)'});
    }
    page=current;
  }
  window.LiquidUI={show};
  window.addEventListener('resize',layout);
  try { optics(); } catch (_) { /* CSS highlights remain available without SVG filters. */ }

  // A moving surface reflection, local to the pressed control. No scroll lock.
  let surface=null;
  function reflect(e) {
    if(!surface) return;
    const r=surface.getBoundingClientRect();
    surface.style.setProperty('--px',(e.clientX-r.left)+'px');
    surface.style.setProperty('--py',(e.clientY-r.top)+'px');
    if(surface.classList.contains('postcard')) {
      surface.style.setProperty('--sway',clamp((e.clientX-r.left-r.width/2)*.09,-13,13)+'px');
      surface.style.setProperty('--rise',clamp((e.clientY-r.top-r.height/2)*.1,-11,11)+'px');
    }
  }
  function clear() {
    surface?.classList.remove('lit');
    surface=null;
  }
  document.addEventListener('pointerdown',e=>{
    clear();
    if (!moving()) return;
    surface=e.target.closest('.postcard,button.card,.plan-hero,.fab,.button,.plan-group,.power-meter,.week-chip');
    if (surface) {reflect(e);surface.classList.add('lit');}
  },{passive:true});
  document.addEventListener('pointermove',reflect,{passive:true});
  for(const name of ['pointerup','pointercancel']) document.addEventListener(name,clear,{passive:true});
})();
