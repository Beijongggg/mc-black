'use strict';

// 坐标与机身约定相同，面朝南 (+Z)，+X 在左。每个实例是一块可缩放、旋转的方块。
const canvas = document.querySelector('canvas');
const gl = canvas.getContext('webgl2', {antialias:true, alpha:false});
const caption = document.querySelector('#status');
if (!gl) {
  caption.textContent = '请在支持 WebGL 2 的浏览器中打开';
  throw Error(caption.textContent);
}
const program = gl.createProgram();
function shader(kind, source) {
  const stage = gl.createShader(kind);
  gl.shaderSource(stage, '#version 300 es\nprecision highp float;\n' + source);
  gl.compileShader(stage);
  if (!gl.getShaderParameter(stage, gl.COMPILE_STATUS)) throw Error(gl.getShaderInfoLog(stage));
  gl.attachShader(program, stage);
}

shader(gl.VERTEX_SHADER, `
  layout(location=0) in vec3 corner;
  layout(location=1) in vec3 center;
  layout(location=2) in vec3 size;
  layout(location=3) in vec3 pigment;
  layout(location=4) in vec3 style;
  uniform vec3 eye;
  uniform vec3 forward;
  out vec3 world, base;
  flat out int material;
  mat2 spin(float a) {return mat2(cos(a),sin(a),-sin(a),cos(a));}
  void main() {
    vec3 right = normalize(vec3(-forward.z,0.,forward.x));
    vec3 up = cross(right,forward);
    vec3 p = corner * size;
    if (style.x==5.) p.yz=spin(style.z)*p.yz;
    else p.xy = spin(style.z) * p.xy;
    p.xz = spin(style.y) * p.xz;
    world = center + p;
    base = pigment;
    material = int(style.x);
    vec3 d = world - eye;
    float z = dot(d,forward);
    gl_Position = vec4(dot(d,right)*1.06,dot(d,up)*1.885,z * 1.0004 - .2,z);
  }
`);

shader(gl.FRAGMENT_SHADER, `
  in vec3 world, base;
  flat in int material;
  uniform vec3 eye;
  uniform float t, eclipse, flash;
  uniform int scene;
  out vec4 color;
  float hash(vec2 uv) {
    vec3 p = fract(vec3(uv.xyx)*vec3(.1031,.1030,.0973));
    p += dot(p,p.yzx+33.33);
    return fract((p.x+p.y)*p.z);
  }
  float stars(vec2 p) {
    vec2 id=floor(p);
    float shine = hash(id);
    vec2 v=abs(fract(p)-.5);
    float r=.055+.05*sin(t*2.+shine*60.);
    return step(.92,shine)*step(max(v.x,v.y),r)*(.35+shine*.85);
  }
  void main() {
    vec3 ray=normalize(world-eye);
    vec3 n=abs(normalize(cross(dFdx(world),dFdy(world))));
    vec2 pixel=floor((world.xy + world.z*vec2(.713,.583))*5.);
    float grain=hash(pixel);
    float h=clamp(ray.y*1.4+.28,0.,1.);
    vec3 hot=mix(vec3(1.,.46,.23),vec3(.13,.028,.09),h);
    vec3 sky=scene==0 ? mix(vec3(.65,.35,.41),vec3(.10,.12,.25),h) : hot;
    if(scene==2) sky=mix(vec3(.56,.31,.71),vec3(.075,.04,.17),h);
    sky=mix(sky,vec3(.08,.052,.18)+.15*(1.-h),eclipse);
    vec3 c=base;
    if(material==1) {
      c=sky;
      c+=stars(ray.xy*135.)*max(eclipse,scene==2?.75:.0);
      float cloud=hash(floor(ray.xy*vec2(15.,50.)+vec2(t*.25,0.)));
      if(scene==0) c+=.075*step(.64,cloud);
    } else if(material==2) {
      vec2 q=world.xy;
      float r=length(q);
      float swirl=sin(.7*r+.65*sin(q.x*.69+t*1.5)+t*2.);
      if(scene==0) {
        float edge=max(abs(q.x)/17.5,abs(q.y)/14.5);
        c=mix(vec3(.08,.022,.14),vec3(1.,.17,.08),pow(edge,3.));
        c+=(.29+.26*swirl)*vec3(.49,.09,.64)+.055*grain;
        c+=step(.994,hash(pixel-vec2(0.,floor(t*4.))))*.62;
      } else {
        if(r>17.5 || r>eclipse*22.) discard;
        c=mix(vec3(.025,.04,.13),vec3(.2,.98,.85),pow(r/17.5,6.));
        c+=vec3(.14,.04,.22)*(.7+.6*swirl);
        c+=stars(q*1.9+vec2(t*.1,0.))+stars(q*4.+ray.xy*8.)*.66;
      }
    } else {
      if(material==3) {
        vec2 lava=floor(world.xz*.68);
        float heat=hash(lava+floor(t*.8));
        c=vec3(.99,.24+.42*heat+.08*grain,.055)*base;
      } else if(material==0 || material==5) {
        c*=.63+.45*n.y+.17*n.x+.17*grain;
        c+=vec3(.08,.031,.04)*n.y;
      }
      float haze=smoothstep(15.,175.,length(world-eye))*.68;
      c=mix(c,sky,haze);
    }
    if(scene==0 && eye.z<0.) {
      vec2 point=eye.xy-ray.xy*eye.z/max(.01,ray.z);
      vec2 border=abs(point)-vec2(19.,16.);
      float glow=exp(-length(max(border,vec2(0.)))*.093);
      c+=vec3(.5,.075,.015)*glow*step(-.2,world.z)*(material==2?.32:1.);
    }
    color=vec4(mix(c,vec3(1.),flash),1.);
  }
`);
gl.linkProgram(program);
if (!gl.getProgramParameter(program,gl.LINK_STATUS)) throw Error(gl.getProgramInfoLog(program));
gl.useProgram(program);
gl.enable(gl.DEPTH_TEST);
const uniform = name => gl.getUniformLocation(program,name);
const uniforms = Object.fromEntries(['eye','forward','t','eclipse','flash','scene'].map(k=>[k,uniform(k)]));

const cube = [];
for (let axis=0; axis<3; axis++) for (const sign of [-.5,.5]) {
  for (const i of [0,1,3,3,2,0]) {
    const p = [sign, (i&1)-.5, (i>>1)-.5];
    cube.push(...p.slice(axis),...p.slice(0,axis));
  }
}
gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(cube), gl.STATIC_DRAW);
gl.enableVertexAttribArray(0);
gl.vertexAttribPointer(0,3,gl.FLOAT,false,0,0);
gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
for (let i=1; i<=4; i++) {
  gl.enableVertexAttribArray(i);
  gl.vertexAttribPointer(i,3,gl.FLOAT,false,48,(i-1)*12);
  gl.vertexAttribDivisor(i,1);
}

const {sin, cos, PI, floor} = Math;
const rand = i => (sin(i*67.17)*997.1+1000)%1;
function ease(t,a,b) {
  const f=Math.min(1,Math.max(0,(t-a)/(b-a)));
  return f*f*(3-2*f);
}
const mix=(a,b,k)=>a+(b-a)*k;
let boxes=[];
function box(x,y,z,w,h,d,rgb,material=0,yaw=0,roll=0) {
  boxes.push(x,y,z,w,h,d,(rgb>>16)/255,((rgb>>8)&255)/255,(rgb&255)/255,material,yaw,roll);
}
function camera(x,y,z,tx,ty,tz) {
  const length=Math.hypot(tx-x,ty-y,tz-z);
  gl.uniform3f(uniforms.eye,x,y,z);
  gl.uniform3f(uniforms.forward,(tx-x)/length,(ty-y)/length,(tz-z)/length);
}

// 模型色与原版方块名对应。珠位按排练时间从黑色方块切到海晶灯。
const palette = {
  obsidian:0x24182F, shroomlight:0xffb94f, magma_block:0xff6d43, red_stained_glass:0xff4428,
  polished_blackstone_bricks:0x4c4254, crying_obsidian:0x664e9a, gold_block:0xfcc263,
  black_concrete:0x15131e, sea_lantern:0x77fff6,
};
function gate(end, pearls, eclipse) {
  const rows = framesByMaterial[end ? 'end' : 'nether'];
  for (const [name, runs] of Object.entries(rows)) {
    for (let i=0; i<runs.length; i+=4) {
      const [x,y,z,count] = runs.slice(i,i+4);
      const lit = end && sockets.some(([sx,sy,sz], index) => index < pearls && sx===x && sy===y && sz===z);
      const id = lit ? 'sea_lantern' : name;
      const glow = lit || id==='red_stained_glass' || id==='shroomlight';
      box(x+(count-1)*.5,y,z,count,1,1,palette[id],glow ? 4 : 0);
      if (lit) {
        box(x,y+.7,z,.52,.52,.52,0xa3fff6,4,.78);
        box(x,y+.7,z-.35,.19,.24,.05,0x136675);
      } else if (id==='black_concrete') {
        for(const sign of [-1,1]) {
          box(x+sign*.43,y+.52,z,.15,.07,1,0xf7bf61);
          box(x,y+.52,z+sign*.43,.72,.07,.15,0xf7bf61);
        }
      }
    }
  }
  if (!end) box(0,0,.25,35.05,29.05,.1,0,2);
  else if (eclipse>0) box(0,0,.25,35,35,.1,0,2);
}

// 简化的红白救援机。尾灯、机外木平台与黄黑桨尖在出门后保持不变。
function crew(x,y,z,jacket,lift=0) {
  box(x,y+1.51,z,.51,.54,.52,0xf5c19d);
  box(x,y+1.78,z,.59,.17,.58,jacket);
  box(x,y+.95,z,.57,.65,.35,jacket);
  for (const side of [-1,1]) {
    box(x+side*.145,y+.32,z-side*lift*.18,.25,.65,.28,0x272239);
    box(x+side*.36,y+.95+side*lift*.32,z,.17,.67,.22,jacket);
  }
}
function helicopter(t,x,y,z) {
  const red=0xe53726, white=0xfff3df, dark=0x282536, amber=0xffc332;
  function part(dx,dy,dz,w,h,d,rgb,mat=0) {box(x+dx,y+dy,z+dz,w,h,d,rgb,mat);}
  part(0,-.18,0,5,.38,7,dark);
  part(0,-.5,0,4.65,.3,6.7,red);
  part(0,2.63,0,5,.25,7,white);
  part(0,1.25,-3.38,4.57,2.5,.24,white);
  part(0,1.43,-4.08,3.5,1.95,1.16,red);
  part(0,1.61,-5.18,2.1,1.3,1.04,white);
  part(0,1.82,-7.7,.98,.75,4,red);
  part(0,1.81,-7.55,1,.8,.46,white);
  part(0,1.28,-8.74,3.4,.24,.95,dark);
  part(0,2.26,-9.62,.55,2.72,1.16,red);
  part(0,3.83,-9.62,.6,.42,1.16,white);
  part(0,4.14,-9.76,.31,.2,.38,sin(t*7)>.35?0xffffff:0xff2012,4);
  part(0,.26,3.42,4.7,.52,.4,red);
  part(0,.12,3.83,3.8,.68,.42,white);
  part(0,3.08,-.35,1.29,.68,4.55,red);
  part(0,3.8,0,.34,.76,.34,dark);
  for (const side of [-1,1]) {
    part(side*1.75,-.9,0,.22,.2,7.2,dark);
    part(side*2.22,1.51,3.4,.19,2,.2,dark);
    part(side*2.39,1.25,1.47,.22,2.5,.2,red);
    part(side*2.39,1.25,-2.44,.22,2.5,2.12,red);
    part(side*2.51,1.25,-2.44,.04,.45,2.1,white);
    part(side*1.11,3,-.8,.92,.52,3.8,dark);
    for (let row=0;row<3;row++) crew(x+side,y,z+2-row*1.45,row?0x5597b3:amber);
  }
  for(let i=0;i<3;i++) for(let k=-1;k<=1;k++) {
    part(i+3,-.35,k,.98,.7,.98,k===0?0xe1a560:0xb37540);
  }

  for (let i=0;i<4;i++) {
    const a=t*13+i*PI/2;
    for(const [r,w,c] of [[3.38,6.76,0x171624],[6.93,.34,white],[7.48,.76,amber]]) {
      box(x+r*cos(a),y+4.3,z+r*sin(a),w,.16,.47,c,0,a);
    }
  }
}

function canyon(t,parting) {
  box(0,-34,-25,78,6,220,0x281730);
  // 熔岩面退到裂谷壁，雾沿两条曲线向门内加速。
  for (const side of [-1,1]) {
    const gap=parting*17;
    box(side*(gap+36)/2,-23,-25,36-gap,2,220,0xffffff,3);
    for(let i=0;i<42;i++) {
      const width=23+rand(i+side)*11;
      const top=-14+rand(i+66)*12;
      const depth=55-i*5;
      box(side*width,top-20,depth,9,40,6,0x331f3d);
      box(side*(width+14),top-8+rand(i+4)*17,depth,21,50,7,0x36253c);
      if(i%3===0) box(side*(width-4.5),top-12,depth,.3,22,1,0xff6d22,4);
    }
    for(let i=0;i<170;i++) {
      const f=(rand(i)+t*.19)%1;
      const x=side*(5+rand(i+21)*7+sin(f*12+t)*3);
      const y=-22+13*f*f*parting+rand(i+57)*3;
      const w=.65+rand(i+414)*2.55;
      box(x,y,-62*(1-f)+rand(i+25)*4,w,w*.72,w,0x191322,0,f*5);
      if (parting>0) box(x*.84,y+2,-58*(1-f),.21,.21,.21,0xe24832,4);
    }
  }
}

function lavaSea(t,opening) {
  box(0,-30,-14,350,2,340,opening>.65?0x603357:0xffffff,3);
  for(let i=0;i<110;i++) {
    const side=i%2?1:-1;
    const x=side*(23+rand(i+9)*44);
    const z=-88+rand(i+22)*142;
    const h=15+rand(i+88)*30;
    const w=5+rand(i+24)*8;
    box(x,-30,z,w,h,w,0x35182a);
    if (i%2) box(x,36,z,w,h*.93,w,0x362032);
    if (i%3===0) box(x-side*w*.5,4,z,.96,65,1.25,opening>.65?0x65264d:0xff8e2c,4);
  }
  for(let i=0;i<80;i++) {
    const x=(i%2?1:-1)*(20+rand(i+17)*16);
    const y=-33+opening*(21+rand(i+56)*34);
    const s=.75+rand(i+97)*2;
    box(x,y,rand(i)*28-19,s,s,s,0x644b6d,0,t*.5,opening*i);
  }
}

// 出场镜头保留净空。远端的塔与原创翼龙剪影只用于标示目的地。
function island(t) {
  for(let i=0;i<70;i++) {
    const x=rand(i)*110-55,z=62+rand(i+3)*62;
    box(x,-35+rand(i+2)*7,z,18,31,20,0xdfcb9b);
  }
  for(let i=0;i<10;i++) {
    const a=i*.2*PI;
    const x=40*sin(a),z=90+37*cos(a),h=33+rand(i+7)*15;
    box(x,h/2-25,z,6,h,6,0x191328);
    box(x,h-24,z,1.3,1.3,1.3,0xff96ff,4,t,PI/4);
  }
  // 绕过最近的塔。翼面分段绕翼根转动，左右翼保持连在身上。
  const x=19-10*t, y=8.4+sin(t*2)*.85, z=48-2.2*t;
  const yaw=1.08;
  function dragon(dx,dy,dz,w,h,d,color,pitch=0) {
    box(x+dx*cos(yaw)-dz*sin(yaw),y+dy,z+dx*sin(yaw)+dz*cos(yaw),
      w,h,d,color,5,yaw,pitch);
  }
  dragon(0,0,0,8,2,2,0x24182f);
  dragon(-5,.35,0,3,1.7,1.7,0x271634);
  dragon(-7,.14,0,2,1,1.3,0x23182e);
  for(const side of [-1,1]) {
    dragon(-5.5,.58,side*.89,.62,.32,.15,0xff8dff);
    dragon(-4.25,1.41,side*.52,.6,.88,.4,0x5f537c);
    let wy=.35,wz=side*.66;
    for(let i=0;i<8;i++) {
      const angle=sin(t*3.3-i*.12)*.48+.50-i*.092;
      const dy=sin(angle)*1.7, dz=side*cos(angle)*1.7;
      const length=6-i*.63;
      dragon(i*.66,wy+dy/2,wz+dz/2,length,.36,1.85,0x3d2754,-angle*side);
      dragon(i*.66-length/2,wy+dy/2,wz+dz/2,.59,.59,1.9,0x201628,-angle*side);
      wy+=dy;
      wz+=dz;
    }
  }
  for(let i=0;i<10;i++) dragon(4+i,-.13*i,sin(t*2+i*.32),1.35,1.25-i*.08,1.4-i*.08,0x24162f);
}

function rescue(t,x,y,z) {
  // 第七人从木平台穿过机舱，下梯放珠，再从同一侧返回机上。
  const stretch=ease(t,3.7,4.8)-ease(t,16,16.85);
  const length=10.9*stretch;
  if (length>0) {
    for (const sign of [-1,1]) box(.43*sign,y-length/2,z,.08,length,.08,0xdeb56e);
    for (let i=1; i<=length*2; i++) box(0,y-i*.5,z,.86,.1,.1,0xe1a256);
  }
  const onDeck=1-ease(t,3.5,4.8)+ease(t,15.9,17.1);
  const onGround=ease(t,4.8,7.4)-ease(t,13,15.9);
  const walking=ease(t,7.4,8.45)-ease(t,11.8,13);
  const slot=mix(mix(sockets[0][0],sockets[1][0],ease(t,9,10.15)),sockets[2][0],ease(t,10.25,11.4));
  const px=mix(x-2.65,x+3.6,onDeck)+(slot-1.16)*walking;
  const py=mix(y,-15.5,onGround);
  const pz=z-.3+2.14*walking;
  crew(px,py,pz,0x45f9d1,sin(t*13)*(1-onDeck));
  if (t>=8 && t<11.5) box(px+.59,py+1.27,pz+.31,.30,.30,.30,0x8ffcf5,4,t,PI/4);
}

function draw(end,t) {
  boxes=[];
  const crossing=end?19.5:12.5;
  const crossed=t>=crossing;
  const pearls=[9,10.25,11.5].filter(time => t>=time).length;
  const eclipse=end && !crossed ? ease(t,11.5,14.5) : 0;
  const aboard=!end || t<4.8 || t>=16;
  const scene=crossed ? (end?2:1) : (end?1:0);
  box(0,0,0,460,340,510,0,1);
  const phase = crossed ? (end?'末地　·　主岛整备':'下界　·　穿出净空')
    : !end ? (t<3.8?'裂谷　·　地狱门':t<10?'熔岩退开　·　黑雾倒卷':'整机穿越')
    : t<4.8?'熔岩海　·　末地门':t<8?'放珠者下梯':t<11.5?'末影珍珠　'+pearls+' / 3'
    : t<16?'星空开启　·　接回放珠者':'全员登机　·　整机穿越';
  const text=phase+'　　　登机 '+(aboard?7:6)+' / 7';
  if (caption.textContent!==text) caption.textContent=text;
  let x=0,y=0,z=0;
  if (crossed) {
    z=(t-crossing)*5;
    const cameraX=15-ease(t-crossing,0,4.5)*5;
    camera(cameraX,7,z-19,0,1,z+6);
    if (end) island(t-crossing);
    else lavaSea(t,0);
  } else {
    gate(end,pearls,eclipse);
    if (!end) {
      z=-93+7.45*t;
      x=4*(1-ease(t,1,10));
      y=4-5*ease(t,1,8);
      camera(14,6,z-23,x,0,z+11);
      canyon(t,ease(t,3.9,6.9));
    } else {
      lavaSea(t,eclipse);
      const approach=ease(t,0,4.8), departure=ease(t,16.6,19.55);
      x=2.65*(1-departure);
      y=mix(2,-4.6,approach)+4.6*departure;
      z=mix(-85,-6,approach)+6*departure;
      const wide=ease(t,4.8,7.9)-ease(t,11.5,14.7);
      camera(mix(-15,-5.1,wide),mix(6,-10.9,wide),z-mix(25,8.8,wide),
             0,mix(0,-14.5,wide),z+mix(11,2.5,wide));
    }
  }
  y+=sin(t*4)*.06;
  helicopter(t,x,y,z);
  if (end) rescue(t,x,y,z);
  else crew(x+3.6,y,z-.3,0x45f9d1);
  gl.clear(gl.COLOR_BUFFER_BIT|gl.DEPTH_BUFFER_BIT);
  gl.uniform1f(uniforms.t,t);
  gl.uniform1i(uniforms.scene,scene);
  gl.uniform1f(uniforms.eclipse,eclipse);
  gl.uniform1f(uniforms.flash,1-ease(Math.abs(t-crossing),0,.35));
  gl.bufferData(gl.ARRAY_BUFFER,new Float32Array(boxes),gl.DYNAMIC_DRAW);
  gl.drawArraysInstanced(gl.TRIANGLES,0,36,boxes.length/12);
}

const first = document.querySelector('#first'), second = document.querySelector('#second');
const play = document.querySelector('#play'), timeline = document.querySelector('#timeline');
const clock = document.querySelector('time');
let end=false, t=0, stamp=0, playing=!matchMedia('(prefers-reduced-motion: reduce)').matches;
function refresh() {
  timeline.value=t;
  play.textContent=playing?'暂停':'播放';
  clock.textContent=t.toFixed(1).padStart(4,'0')+' / '+timeline.max+'.0 s';
  draw(end,t);
}
function select(secondLeg) {
  end=secondLeg;
  timeline.max=end?24:17;
  t=0;
  first.setAttribute('aria-pressed',String(!end));
  second.setAttribute('aria-pressed',String(end));
  document.documentElement.style.setProperty('--signal',end?'#7ee2d5':'#ff895d');
  refresh();
}
first.onclick=()=>select(false);
second.onclick=()=>select(true);
timeline.oninput=()=>{playing=false; t=Number(timeline.value); refresh();};
play.onclick=()=>{playing=!playing; refresh();};
function tick(now) {
  if (playing && stamp && !document.hidden) {
    t+=Math.min(.15,(now-stamp)/1000);
    if (t>=Number(timeline.max)) select(!end);
    else refresh();
  }
  stamp=now;
  requestAnimationFrame(tick);
}
select(false);
requestAnimationFrame(tick);
