// =====================================================================
//  꾸미의 손 씻기 대작전 — three.js 3D 숏츠 (1080x1920, 15초)
//  꾸미(80cm, 등에 장도) · 팡팡(37cm, 대나무 지팡이) · 꿀꿀(35cm, 붓) · 까까벌레
// =====================================================================
import * as THREE from 'three';
import {W,H,V3,rng,clamp,lerp,seg,E,blink,canvas,tex,glc,renderer,scene,camera,M,chrome,mesh,ellip,tube,aim,setLid,curl} from './lib.js';
import {buildGumi,buildPangpang,buildGgulggul,buildGerm,buildCookie} from './characters.js';

const DUR=15;
const cv=document.getElementById('cv'),g2=cv.getContext('2d');
// 실제 키 비율 (꾸미 80cm = 모델 높이 1.64)
const SCALE={gumi:1,pang:.39,ggul:.365};

/* ===================== 무대 ===================== */
function skyTex(){const c=canvas(1024,1024),x=c.getContext('2d');
  let gr=x.createLinearGradient(0,0,0,1024);gr.addColorStop(0,'#8fd0f5');gr.addColorStop(.55,'#d8f0fb');gr.addColorStop(.62,'#eaf6e0');gr.addColorStop(1,'#b8dc96');x.fillStyle=gr;x.fillRect(0,0,1024,1024);
  const R=rng(2);x.fillStyle='rgba(255,255,255,.9)';for(let i=0;i<6;i++){const cx=R()*1024,cy=80+R()*300;for(let k=0;k<6;k++){x.beginPath();x.arc(cx+k*28-70,cy+(k%2)*-18,30+R()*22,0,7);x.fill();}}
  x.fillStyle='#a6d585';x.beginPath();x.moveTo(0,640);for(let i=0;i<=1024;i+=8)x.lineTo(i,600-Math.sin(i/160)*40-Math.sin(i/70)*10);x.lineTo(1024,1024);x.lineTo(0,1024);x.fill();
  for(const [bx,a] of [[60,.9],[130,.7],[900,.9],[970,.7]]){x.globalAlpha=a;x.fillStyle='#7fb866';x.fillRect(bx,0,22,700);x.fillStyle='#679f52';for(let y=60;y<700;y+=120){x.fillRect(bx-3,y,28,6);x.save();x.translate(bx+11,y);x.rotate(.6);x.beginPath();x.ellipse(40,0,42,8,0,0,7);x.fill();x.restore();}}
  x.globalAlpha=1;return tex(c);}
function tileTex(){const c=canvas(512,512),x=c.getContext('2d');x.fillStyle='#d6eee9';x.fillRect(0,0,512,512);
  for(let i=0;i<8;i++)for(let j=0;j<8;j++){x.fillStyle=(i+j)%2?'#e7f6f2':'#cfe9e3';x.fillRect(i*64+3,j*64+3,58,58);}
  return tex(c,[6,3]);}
const stage={out:new THREE.Group(),bath:new THREE.Group()};scene.add(stage.out,stage.bath);
{
  const sky=new THREE.Mesh(new THREE.PlaneGeometry(22,22),new THREE.MeshBasicMaterial({map:skyTex(),toneMapped:false}));sky.position.set(0,4.5,-8);stage.out.add(sky);
  const gc=canvas(1024,1024),gx=gc.getContext('2d');gx.fillStyle='#c4e3a4';gx.fillRect(0,0,1024,1024);const R=rng(8);
  for(let i=0;i<9000;i++){gx.fillStyle=R()<.5?'rgba(120,175,95,.35)':'rgba(230,245,210,.4)';gx.save();gx.translate(R()*1024,R()*1024);gx.rotate((R()-.5)*.6);gx.fillRect(0,0,2,7);gx.restore();}
  for(let i=0;i<120;i++){gx.fillStyle=['#ffffff','#ffd84a','#ff9bb0'][i%3];gx.beginPath();gx.arc(R()*1024,R()*1024,5,0,7);gx.fill();}
  const ground=new THREE.Mesh(new THREE.PlaneGeometry(30,30),M.std(0xffffff,{map:tex(gc,[8,8]),roughness:1}));ground.rotation.x=-Math.PI/2;ground.receiveShadow=true;stage.out.add(ground);
  const wall=new THREE.Mesh(new THREE.PlaneGeometry(14,8),M.std(0xffffff,{map:tileTex(),roughness:.4}));wall.position.set(0,4,-2.2);stage.bath.add(wall);
  const fc=canvas(256,256),fx=fc.getContext('2d');fx.fillStyle='#f3efe8';fx.fillRect(0,0,256,256);fx.fillStyle='#e4ddd2';for(let i=0;i<4;i++)for(let j=0;j<4;j++)if((i+j)%2)fx.fillRect(i*64,j*64,64,64);
  const floor=new THREE.Mesh(new THREE.PlaneGeometry(14,10),M.std(0xffffff,{map:tex(fc,[8,6]),roughness:.5}));floor.rotation.x=-Math.PI/2;floor.receiveShadow=true;stage.bath.add(floor);
}
// 세면대 (수도꼭지는 꾸미 건너편에서 꾸미 쪽으로)
const sink={g:new THREE.Group()};
{
  const S=sink.g;S.position.set(0,0,.4);stage.bath.add(S);
  const por=M.phys(0xf6f8fa,{roughness:.18,clearcoat:1,clearcoatRoughness:.1});
  mesh(new THREE.BoxGeometry(1.3,.62,.52),M.phys(0xffd9a8,{roughness:.5,clearcoat:.4}),[0,.31,0],null,null,S);
  for(const s of [-1,1]){mesh(new THREE.BoxGeometry(.6,.48,.01),M.phys(0xffc786,{roughness:.5}),[s*.32,.31,.262],null,null,S);ellip(chrome,[s*.08,.45,.27],[.03,.03,.02],S);}
  const sh=new THREE.Shape();sh.moveTo(-.68,-.29);sh.lineTo(.68,-.29);sh.lineTo(.68,.29);sh.lineTo(-.68,.29);sh.lineTo(-.68,-.29);
  const hole=new THREE.Path();hole.absarc(0,-.01,.27,0,Math.PI*2,true);sh.holes.push(hole);
  mesh(new THREE.ExtrudeGeometry(sh,{depth:.05,bevelEnabled:true,bevelSize:.012,bevelThickness:.012,bevelSegments:3,curveSegments:64}),por,[0,.62,0],null,[-Math.PI/2,0,0],S);
  const bowl=mesh(new THREE.LatheGeometry([[0,-.15],[.15,-.145],[.24,-.1],[.27,-.02],[.275,.06]].map(p=>new THREE.Vector2(...p)),64),por.clone(),[0,.62,.01],null,null,S);bowl.material.side=THREE.DoubleSide;
  mesh(new THREE.CylinderGeometry(.03,.03,.005,24),chrome,[0,.475,.01],null,null,S);
  tube([[0,.68,.22],[0,.92,.22],[0,.965,.15],[0,.94,.08]],.022,chrome,S,40);
  for(const s of [-1,1])mesh(new THREE.CylinderGeometry(.03,.035,.06,24),chrome,[s*.14,.7,.21],null,null,S);
  mesh(new THREE.CylinderGeometry(.06,.07,.2,32),M.phys(0xff8fb5,{roughness:.3,clearcoat:1}),[.5,.77,.14],null,null,S);
  mesh(new THREE.CylinderGeometry(.012,.012,.08,12),chrome,[.5,.9,.14],null,null,S);mesh(new THREE.BoxGeometry(.07,.02,.025),chrome,[.48,.94,.14],null,null,S);
  sink.water=new THREE.Mesh(new THREE.CylinderGeometry(.024,.03,1,20,1,true),new THREE.ShaderMaterial({transparent:true,depthWrite:false,uniforms:{uT:{value:0}},
    vertexShader:`varying vec2 vUv;varying vec3 vN;varying vec3 vV;void main(){vUv=uv;vN=normalize(normalMatrix*normal);vec4 mv=modelViewMatrix*vec4(position,1.);vV=normalize(-mv.xyz);gl_Position=projectionMatrix*mv;}`,
    fragmentShader:`uniform float uT;varying vec2 vUv;varying vec3 vN;varying vec3 vV;void main(){float f=pow(1.-abs(dot(vN,vV)),1.5);float s=.5+.5*sin(vUv.y*60.+uT*40.+vUv.x*6.28*2.);gl_FragColor=vec4(mix(vec3(.6,.85,1.),vec3(1.),f*.7+s*.2),.35+.45*f);}`}));
  S.add(sink.water);
}
const foamMat=M.phys(0xffffff,{roughness:.55,sheen:1,sheenColor:new THREE.Color(0xe0f0ff)});
const foam=new THREE.InstancedMesh(new THREE.SphereGeometry(1,20,14),foamMat,120);scene.add(foam);
const bubbleMat=M.phys(0xffffff,{roughness:0,transparent:true,opacity:.28,iridescence:1,iridescenceIOR:1.3,clearcoat:1,depthWrite:false});
const bubbles=new THREE.InstancedMesh(new THREE.SphereGeometry(1,32,20),bubbleMat,40);scene.add(bubbles);
const bigBubble=new THREE.Mesh(new THREE.SphereGeometry(1,64,40),bubbleMat);scene.add(bigBubble);
const FOAM=(()=>{const R=rng(17);return Array.from({length:120},(_,i)=>({h:i%2,d:new V3(R()-.5,R()-.5,R()-.5).normalize(),r:.02+R()*.035}));})();
const BUB=(()=>{const R=rng(19);return Array.from({length:40},()=>({x:(R()-.5)*.9,z:(R()-.5)*.4,r:.03+R()*.06,d:R()*1.6,sp:.25+R()*.35,w:R()*6}));})();

/* ===================== 캐릭터 생성 ===================== */
const gumi=buildGumi(),pang=buildPangpang(),ggul=buildGgulggul(),germ=buildGerm();
scene.add(gumi.root,pang.root,ggul.root,germ.root);
const cookie=buildCookie();scene.add(cookie);
const minis=[];for(let i=0;i<6;i++){const m=buildGerm({mini:true});m.root.scale.setScalar(.13);scene.add(m.root);minis.push(m);}
// 손바닥 위 자리 (tw 로컬)
const MINI_OFF=[[-.035,-.045,.075],[.04,-.07,.075],[0,-.125,.06]];

/* ===================== 2D 오버레이 ===================== */
const RAINBOW=['#ff6b6b','#ff9f43','#f6c23a','#4cc36b','#3aa8e8','#8e6be0'];
function popText(ctx,str,x,y,size,p,o={}){
  if(p<=0)return;const s=E.outBack(clamp(p));
  ctx.save();ctx.translate(x,y);ctx.scale(s,s);ctx.globalAlpha=clamp(p*3)*(o.alpha??1);
  ctx.font=`${o.weight||800} ${size}px ${o.font||'NSR'}`;ctx.textBaseline='middle';ctx.lineJoin='round';
  const chars=[...str],ws=chars.map(c=>ctx.measureText(c).width),tot=ws.reduce((a,b)=>a+b,0);
  let cx=-tot/2;ctx.shadowColor='rgba(40,30,50,.25)';ctx.shadowBlur=16;ctx.shadowOffsetY=6;
  ctx.strokeStyle=o.stroke||'#fff';ctx.lineWidth=o.lw||size*.22;ctx.textAlign='left';
  chars.forEach((c,i)=>{ctx.strokeText(c,cx,0);cx+=ws[i];});ctx.shadowColor='transparent';cx=-tot/2;
  chars.forEach((c,i)=>{ctx.fillStyle=o.colors?o.colors[i%o.colors.length]:(o.fill||'#3b2b33');const wob=o.wave?Math.sin((o.t||0)*6+i*.8)*7:0;ctx.fillText(c,cx,wob);cx+=ws[i];});
  ctx.restore();
}
function speech(ctx,x,y,text,p,o={}){
  if(p<=0)return;const s=E.outBack(clamp(p));ctx.save();ctx.translate(x,y);ctx.scale(s,s);ctx.globalAlpha=clamp(p*3);
  ctx.font=`800 ${o.size||54}px NSR`;const w=ctx.measureText(text).width+60,h=(o.size||54)*1.7;const tail=o.tail??0;
  ctx.fillStyle='#fff';ctx.strokeStyle='#3b2b33';ctx.lineWidth=6;
  ctx.beginPath();ctx.roundRect(-w/2,-h,w,h,h/2);ctx.moveTo(tail-18,-4);ctx.lineTo(tail,26);ctx.lineTo(tail+18,-4);
  ctx.shadowColor='rgba(0,0,0,.2)';ctx.shadowBlur=14;ctx.fill();ctx.shadowColor='transparent';ctx.stroke();
  ctx.fillStyle='#fff';ctx.fillRect(tail-16,-10,32,8);
  ctx.fillStyle=o.color||'#3b2b33';ctx.textAlign='center';ctx.textBaseline='middle';ctx.fillText(text,0,-h/2+3);ctx.restore();
}
function chip(ctx,x,y,text,p,bg,size=52){if(p<=0)return;const s=E.outBack(clamp(p));ctx.save();ctx.translate(x,y);ctx.scale(s,s);
  ctx.font=`800 ${size}px NSR`;const w=ctx.measureText(text).width+70,h=size*1.75;ctx.fillStyle=bg;ctx.shadowColor='rgba(0,0,0,.18)';ctx.shadowBlur=16;ctx.beginPath();ctx.roundRect(-w/2,-h/2,w,h,h/2);ctx.fill();
  ctx.shadowColor='transparent';ctx.fillStyle='#fff';ctx.textAlign='center';ctx.textBaseline='middle';ctx.fillText(text,0,4);ctx.restore();}
function star(ctx,x,y,r,rot,c,a){ctx.save();ctx.translate(x,y);ctx.rotate(rot);ctx.globalAlpha=a;ctx.fillStyle=c;ctx.beginPath();
  for(let i=0;i<8;i++){const rad=i%2?r*.38:r,an=i*Math.PI/4;ctx.lineTo(Math.cos(an)*rad,Math.sin(an)*rad);}ctx.closePath();ctx.shadowColor=c;ctx.shadowBlur=20;ctx.fill();ctx.restore();}
function sparkles(ctx,cx,cy,u,seed,spread=300,col='#ffe066'){if(u<0||u>1.6)return;const R=rng(seed);
  for(let i=0;i<14;i++){const a=R()*Math.PI*2,d=spread*(.4+.6*R()),dl=R()*.4,p=clamp((u-dl)/1);if(p<=0||p>=1)continue;
    star(ctx,cx+Math.cos(a)*d*E.outCubic(p),cy+Math.sin(a)*d*E.outCubic(p),(16+R()*20)*Math.sin(p*Math.PI),p*3,i%3?col:'#fff',Math.sin(p*Math.PI));}}
const scr=v=>{const p=v.clone().project(camera);return [(p.x+1)/2*W,(1-p.y)/2*H];};
const wpos=o=>{const v=new V3();o.getWorldPosition(v);return v;};
const palm=(c,i,l=[0,-.06,0])=>c.hands[i].tw.localToWorld(new V3(...l));

/* ===================== 포즈 헬퍼 ===================== */
function armTo(char,i,target,stretch=false){
  const pv=char.arms[i];const sh=wpos(pv);const d=target.clone().sub(sh);if(stretch)pv.scale.y=clamp(d.length()/.43,.8,1.3);
  const inv=new THREE.Quaternion();pv.parent.getWorldQuaternion(inv);inv.invert();d.applyQuaternion(inv);aim(pv,d);
}
function armDir(char,i,x,y,z){aim(char.arms[i],new V3(x,y,z));}
/** 손: c=손가락 굽힘(0 펴짐~1 주먹), tw=손목 비틀기, wig=손가락마다 꼼지락 위상 */
function hand(char,i,c,tw=null,wig=0,t=0){const h=char.hands[i];if(tw!==null)h.tw.rotation.y=tw;
  (h.F||[]).forEach((ch,k)=>curl(ch,clamp(c+wig*Math.sin(t*14+k*1.3))));if(h.th&&h.th.length)curl(h.th,clamp(c*.7),[.5,.7]);}
function toes(char,c,wig=0,t=0){(char.toes||[]).forEach((ft,s)=>ft.forEach((ch,k)=>curl(ch,c+wig*Math.sin(t*16+k*1.1+s*2),[.7,.5],'z')));}
function eyes(char,b){char.eyes.forEach(e=>setLid(e,b));}
function tail(t,amp=.22,speed=5){pang.tailBones.forEach((b,i)=>{b.rotation.z=amp*Math.sin(t*speed-i*.6)*(.5+i*.12);b.rotation.x=.1+.04*Math.sin(t*speed*.5-i*.5);});}
function gumiMouth(kind){gumi.mSmile.visible=kind==='smile';gumi.mSad.visible=kind==='sad';gumi.mOpen.visible=kind==='open';}

/* ===================== 타임라인 ===================== */
const T={s2:3.0,s3:6.2,s4:7.8,s5:12.2};
function resetAll(){
  for(const c of [gumi,pang,ggul,germ]){c.root.visible=false;c.root.position.set(0,0,0);c.root.rotation.set(0,0,0);c.body.position.set(0,0,0);c.body.rotation.set(0,0,0);c.head&&c.head.rotation.set(0,0,0);}
  gumi.root.scale.setScalar(SCALE.gumi);pang.root.scale.setScalar(SCALE.pang);ggul.root.scale.setScalar(SCALE.ggul);germ.root.scale.setScalar(1);
  minis.forEach(m=>m.root.visible=false);cookie.visible=false;foam.visible=false;bubbles.visible=false;bigBubble.visible=false;sink.water.visible=false;
  gumi.mud.forEach(m=>{m.visible=true;m.scale.copy(m.userData.s);});
  for(let i=0;i<2;i++){const s=i?1:-1;gumi.arms[i].scale.y=1;
    armDir(gumi,i,s*.55,-.83,.08);armDir(pang,i,s*.45,-.88,.1);armDir(ggul,i,s*.55,-.8,.15);armDir(germ,i,s*.7,-.7,.1);
    hand(gumi,i,.25,-s*Math.PI/2);hand(pang,i,.2,0);hand(ggul,i,.15,0);hand(germ,i,.2,0);}
  toes(gumi,0);toes(pang,0);toes(ggul,0);
  for(const c of [gumi,pang,ggul,germ])eyes(c,0);
  gumiMouth('smile');germ.mouth.scale.set(1,1,1);for(const b of germ.brows)b.position.y=.32;
}
function placeMini(k,char,hi,t){
  const m=minis[k];const off=MINI_OFF[k%3].slice();off[0]*=char.hands[hi].s;
  m.root.position.copy(palm(char,hi,off));m.root.visible=true;
  m.body.rotation.z=Math.sin(t*9+k)*.25;m.body.position.y=Math.abs(Math.sin(t*8+k*1.3))*.15;
  armDir(m,0,-.7,Math.sin(t*12+k)*.6,.2);armDir(m,1,.7,Math.sin(t*12+k+1)*.6,.2);eyes(m,blink(t,k*.7));
  m.root.lookAt(camera.position.x,m.root.position.y,camera.position.z);
}
function setCam(px,py,pz,tx,ty,tz){camera.position.set(px,py,pz);camera.lookAt(tx,ty,tz);camera.updateMatrixWorld();}
function upd(...cs){cs.forEach(c=>c.root.updateMatrixWorld(true));}

function update(t){
  resetAll();
  const ov=[];
  sink.water.material.uniforms.uT.value=t;
  if(t<T.s2){ /* ---------- 장면1: 신나게 놀고 난 손 ---------- */
    stage.out.visible=true;stage.bath.visible=false;const u=t;
    gumi.root.visible=true;
    const play=u<1.15;const jump=Math.abs(Math.sin(u*Math.PI*2.4));
    gumi.body.position.y=play?jump*.16:0;gumi.body.rotation.y=play?Math.sin(u*5)*.15:0;
    const w=seg(u,1.0,1.35);
    for(let i=0;i<2;i++){const s=i?1:-1;
      const up=new V3(s*.65,.72+Math.sin(u*14+i)*.15,.15),front=new V3(-s*.32,.18,.93);armDir(gumi,i,...up.lerp(front,E.inOut(w)).toArray());
      hand(gumi,i,lerp(.05,.12,w),lerp(0,0,w),play?.25:.05,t);}
    toes(gumi,play?-.3+jump*.5:0,play?.3:.15,t);
    gumi.head.rotation.x=lerp(0,.3,E.inOut(w));eyes(gumi,blink(t,.4));
    gumiMouth(u>1.6?'open':'smile');
    const zoom=E.inOut(seg(u,1.15,2.3));
    setCam(0,lerp(1.05,1.02,zoom),lerp(5.6,2.3,zoom),0,lerp(.95,.9,zoom),lerp(0,.3,zoom));
    upd(gumi);
    for(let k=0;k<6;k++){const hi=k<3?0:1;const ap=E.outBack(seg(u,1.35+k*.09,1.6+k*.09));placeMini(k,gumi,hi,t);minis[k].root.scale.setScalar(.13*ap);minis[k].root.visible=ap>.01;}
    ov.push(c=>{popText(c,'꾸미는 밖에서',W/2,215,92,seg(u,.15,.45),{alpha:1-seg(u,1.2,1.35)});popText(c,'신나게 놀았어요!',W/2,335,104,seg(u,.35,.65),{fill:'#2f8f4e',alpha:1-seg(u,1.2,1.35)});
      popText(c,'앗! 손에 뭐가 있지?',W/2,250,96,seg(u,1.4,1.7),{alpha:1-seg(u,2.15,2.3)});
      popText(c,'까까벌레',W/2,230,130,seg(u,2.25,2.55),{fill:'#8a5cd6'});popText(c,'가 숨어 있어요!',W/2,370,92,seg(u,2.4,2.7));
      if(u>1.7){const p=scr(wpos(minis[1].root).add(new V3(0,.09,0)));speech(c,p[0]+40,p[1]-30,'히히!',seg(u,1.75,1.95),{size:48,color:'#7b4fc8'});
        const q=scr(wpos(minis[4].root).add(new V3(0,.09,0)));speech(c,q[0]-30,q[1]-20,'킥킥',seg(u,1.95,2.15),{size:44,color:'#7b4fc8'});}});
  }
  else if(t<T.s3){ /* ---------- 장면2: 안 씻고 까까 먹으면? ---------- */
    stage.out.visible=true;stage.bath.visible=false;const u=t-T.s2;
    setCam(0,1.02,lerp(4.4,4.0,u/3.2),0,.92,0);
    gumi.root.visible=true;gumi.root.position.set(.32,0,0);gumi.root.rotation.y=-.18;
    const ache=seg(u,1.95,2.2);upd(gumi);
    const mouthW=wpos(gumi.head).add(new V3(-.03,-.17,.38));
    if(ache<1){const raise=E.inOut(seg(u,.1,.6));const tgt=wpos(gumi.arms[0]).add(new V3(lerp(-.35,.12,raise),lerp(-.25,.15,raise),lerp(.15,.42,raise)));
      armTo(gumi,0,tgt);hand(gumi,0,.55,lerp(Math.PI/2,.3,raise));upd(gumi);
      cookie.visible=true;cookie.position.copy(palm(gumi,0,[0,-.09,.075]));cookie.quaternion.copy(gumi.hands[0].tw.getWorldQuaternion(new THREE.Quaternion()));cookie.rotateX(Math.PI/2);}
    if(ache>0){const tm=wpos(gumi.body).add(new V3(0,.55,.36));
      for(let i=0;i<2;i++){armTo(gumi,i,tm.clone().add(new V3((i?1:-1)*.1,0,0)));hand(gumi,i,.1,(i?-1:1)*Math.PI/2);}
      gumi.body.rotation.z=Math.sin(u*38)*.03*ache;gumi.body.rotation.x=.12*ache;gumi.head.rotation.x=.1*ache;toes(gumi,.5*ache);}
    gumiMouth(ache>0?'sad':(u>1.25&&u<1.95?'open':'smile'));eyes(gumi,ache>0?.45:blink(t,.9));
    upd(gumi);
    [0,1,2].forEach(k=>{const st=1.3+k*.18,p=seg(u,st,st+.35);if(p>=1)return;placeMini(k,gumi,0,t);const m=minis[k].root;m.scale.setScalar(.13);
      if(p>0){const a=m.position.clone();m.position.lerpVectors(a,mouthW,E.inOut(p));m.position.y+=Math.sin(p*Math.PI)*.18;m.scale.setScalar(.13*(1-p*.6));}});
    [3,4,5].forEach(k=>{placeMini(k,gumi,1,t);minis[k].root.scale.setScalar(.13);});
    germ.root.visible=u>.45;const gp=seg(u,.45,1.0);germ.root.scale.setScalar(.55);
    germ.root.position.set(-.55,lerp(3.2,.44,E.outBounce(gp))+(ache>0?Math.abs(Math.sin(u*9))*.12:0),.15);germ.root.rotation.y=.35;
    germ.mouth.scale.set(1,1+.35*Math.abs(Math.sin(u*10)),1);
    armDir(germ,0,-.6,.6+Math.sin(u*12)*.2,.2);armDir(germ,1,.6,ache>0?.7+Math.sin(u*12)*.2:-.6,.2);
    hand(germ,0,.3,null,.35,t);hand(germ,1,.3,null,.35,t+1);eyes(germ,blink(t,1.7));
    ov.push(c=>{
      c.fillStyle=`rgba(90,50,140,${.18*ache})`;c.fillRect(0,0,W,H);
      popText(c,'손 안 씻고',W/2,215,96,seg(u,.1,.4),{alpha:1-seg(u,1.85,1.95)});popText(c,'까까를 먹으면…?',W/2,340,104,seg(u,.25,.55),{alpha:1-seg(u,1.85,1.95)});
      const gp2=scr(wpos(germ.body).add(new V3(0,.4,0)));speech(c,gp2[0]+60,gp2[1]-40,'히히! 배 속으로 쏙!',seg(u,1.05,1.3),{size:46,color:'#6b3fc0',tail:-80});
      popText(c,'배가 아야 해요',W/2,240,108,seg(u,2.05,2.35),{fill:'#d9483b'});popText(c,'ㅠㅠ',W/2,370,100,seg(u,2.2,2.5),{fill:'#3aa8e8'});
      if(ache>0){const tp=scr(wpos(gumi.body).add(new V3(.32,.55,.4)));popText(c,'꾸르륵~',tp[0]+90,tp[1],62,seg(u,2.3,2.55),{fill:'#7b4fc8'});}
    });
  }
  else if(t<T.s4){ /* ---------- 장면3: 친구들 등장 ---------- */
    stage.out.visible=true;stage.bath.visible=false;const u=t-T.s3;
    setCam(0,1.0,lerp(4.9,4.6,u/1.6),0,.72,0);
    gumi.root.visible=true;gumi.root.position.set(0,0,-.35);gumiMouth(u>.9?'smile':'sad');eyes(gumi,u>.9?blink(t,.2):.35);
    gumi.head.rotation.y=Math.sin(u*3)*.15;gumi.head.rotation.x=.12;
    upd(gumi);[3,4,5].forEach(k=>{placeMini(k,gumi,1,t);minis[k].root.scale.setScalar(.13);});
    pang.root.visible=true;const pp=seg(u,0,.45);
    pang.root.position.set(lerp(-1.6,-.42,pp),Math.sin(pp*Math.PI)*.3,.35);pang.root.rotation.y=lerp(1.3,.55,E.inOut(seg(u,.35,.8)));
    const thump=u>.55?Math.abs(Math.sin((u-.55)*9))*(u<1.2?1:0):0;
    armDir(pang,0,-.3,-.9+thump*.6,.3);hand(pang,0,.85);armDir(pang,1,.5,.6+Math.sin(u*12)*.25,.2);hand(pang,1,.05,0,.15,t);
    tail(t,.3,6);toes(pang,pp<1?.5:0,.2,t);eyes(pang,blink(t,.8));
    ggul.root.visible=true;const fp=seg(u,.12,.55);
    ggul.root.position.set(lerp(1.6,.42,fp),Math.sin(fp*Math.PI)*.35,.35);ggul.root.rotation.y=-.3;
    armDir(ggul,0,-.4,.4+Math.sin(u*11)*.25,.5);hand(ggul,0,.8);armDir(ggul,1,.5,.6+Math.sin(u*12+1)*.25,.2);hand(ggul,1,0,0,.12,t);
    toes(ggul,fp<1?.6:0,.15,t);eyes(ggul,blink(t,1.4));
    germ.root.visible=true;germ.root.scale.setScalar(.42);germ.root.position.set(-.38+Math.sin(u*30)*.01,.34,-.95);
    for(const b of germ.brows)b.position.y=.38;germ.mouth.scale.set(.6,.6,1);armDir(germ,0,-.6,.8,.1);armDir(germ,1,.6,.8,.1);hand(germ,0,0,null,.3,t);hand(germ,1,0,null,.3,t+2);
    ov.push(c=>{const a=scr(wpos(pang.head).add(new V3(0,.28,0)));speech(c,a[0]+20,a[1]-10,'잠깐!',seg(u,.45,.7),{size:60,tail:-20});
      const b=scr(wpos(ggul.head).add(new V3(0,.32,0)));speech(c,b[0]-50,b[1]-10,'손부터 씻자!',seg(u,.7,.95),{size:52,tail:50});
      popText(c,'까까벌레를 없애려면?',W/2,215,90,seg(u,.15,.45));popText(c,'손 씻기!',W/2,350,130,seg(u,.95,1.2),{colors:['#3aa8e8','#4cc36b','#3aa8e8','#ff9f43']});
      const g=scr(wpos(germ.body).add(new V3(.1,.3,0)));popText(c,'헉!',g[0]+30,g[1]-20,56,seg(u,1.0,1.2),{fill:'#7b4fc8'});});
  }
  else if(t<T.s5){ /* ---------- 장면4: 손 씻기 4단계 ---------- */
    stage.out.visible=false;stage.bath.visible=true;const u=t-T.s4;
    setCam(-.78+Math.sin(u*.4)*.05,1.3,1.42,.04,.86,.4);
    gumi.root.visible=true;gumi.root.position.set(0,0,-.14);gumiMouth('smile');eyes(gumi,blink(t,1.1));
    gumi.head.rotation.x=.35;
    const soap=seg(u,1.0,1.6)*(1-seg(u,3.4,3.9));const rub=u>1.0&&u<3.5;const ww=u<1.1||u>3.3;
    sink.water.visible=ww;sink.water.scale.set(1,.28,1);sink.water.position.set(0,.79,.08);
    upd(gumi);
    const C=new V3(0,.79,.43);const sp=rub?(u>2.2?16:10):0;
    for(let i=0;i<2;i++){const s=i?1:-1;const ph=t*sp+(i?Math.PI:0);
      armTo(gumi,i,C.clone().add(new V3(s*.075+Math.cos(ph)*.035*(rub?1:0),Math.sin(ph)*.03*(rub?1:0)+(ww&&!rub?.02:0),0)),true);
      hand(gumi,i,rub?.3:.12,-s*Math.PI/2,rub?.25:.05,t+i);}
    toes(gumi,0,.1,t);
    upd(gumi);
    const clean=seg(u,3.4,3.8);gumi.mud.forEach(m=>{m.visible=clean<1;m.scale.copy(m.userData.s).multiplyScalar(1-clean);});
    foam.visible=soap>0;if(soap>0){const mt=new THREE.Matrix4();FOAM.forEach((f,k)=>{const hp=palm(gumi,f.h,[0,-.08,0]);const r=f.r*.55*soap*(1+.15*Math.sin(t*8+k));
      const p=hp.add(f.d.clone().multiplyScalar(.055+f.r*.3));mt.compose(p,new THREE.Quaternion(),new V3(r,r,r));foam.setMatrixAt(k,mt);});foam.instanceMatrix.needsUpdate=true;}
    bubbles.visible=u>1.2;if(bubbles.visible){const mt=new THREE.Matrix4();BUB.forEach((b,k)=>{const lu=(u-1.2-b.d);const r=lu>0?b.r:.0001;
      const p=new V3(b.x+Math.sin(lu*2+b.w)*.08,.82+Math.max(0,lu)*b.sp*1.3,.43+b.z);mt.compose(p,new THREE.Quaternion(),new V3(r,r,r));bubbles.setMatrixAt(k,mt);});bubbles.instanceMatrix.needsUpdate=true;}
    [3,4,5].forEach((k,j)=>{const st=2.1+j*.25,p=seg(u,st,st+1.4);placeMini(k,gumi,1,t);const m=minis[k].root;m.scale.setScalar(.13);
      if(p>0){m.position.add(new V3((j-1)*.25*p,p*1.1,.1*p));m.rotation.z=p*4;}m.visible=p<1;});
    germ.root.visible=true;germ.root.scale.setScalar(.2);const bp=seg(u,2.6,4.4);
    germ.root.position.set(.42+bp*.06,.9+bp*1.3+Math.sin(u*3)*.02*bp,.42);germ.root.rotation.y=-.4;germ.root.rotation.z=bp*.6;
    germ.mouth.scale.set(bp>0?.7:1,bp>0?1.3:1,1);for(const b of germ.brows)b.position.y=bp>0?.38:.32;
    armDir(germ,0,-.6,bp>0?.8:-.5,.1);armDir(germ,1,.6,bp>0?.8:-.5,.1);hand(germ,0,.2,null,bp>0?.4:.2,t);hand(germ,1,.2,null,bp>0?.4:.2,t+1);eyes(germ,blink(t,.3));
    bigBubble.visible=bp>0;if(bp>0){bigBubble.position.copy(germ.root.position);bigBubble.scale.setScalar(.19*E.outBack(seg(u,2.6,2.9)));}
    ov.push(c=>{
      const steps=[['① 물로 손을 적셔요',0],['② 비누로 거품 뽀글뽀글',1.0],['③ 손가락 사이사이 싹싹!',2.2],['④ 깨끗한 물로 헹궈요',3.4]];
      const cur=steps.reduce((a,s,i)=>u>=s[1]?i:a,0);
      steps.forEach((s,i)=>{if(i!==cur)return;popText(c,s[0],W/2,230,82,seg(u,s[1],s[1]+.3),{fill:['#2a8fd0','#e25c9a','#7b4fc8','#2f9f5e'][i]});});
      chip(c,W/2,350,'30초 동안!',seg(u,2.35,2.6),'#ff9f43',46);
      for(let i=0;i<4;i++){c.fillStyle=i<=cur?'#3aa8e8':'rgba(255,255,255,.85)';c.beginPath();c.arc(W/2+(i-1.5)*60,110,18,0,7);c.fill();c.strokeStyle='rgba(0,0,0,.15)';c.lineWidth=3;c.stroke();}
      if(u>2.2){const m=minis[4].root;if(m.visible){const p=scr(m.position.clone().add(new V3(0,.08,0)));speech(c,p[0],p[1]-20,'으악!',seg(u,2.4,2.6)*(1-seg(u,3.5,3.7)),{size:44,color:'#7b4fc8'});}}
      if(u>2.8){const p=scr(wpos(germ.root).add(new V3(0,.4,0)));speech(c,p[0]-60,p[1]-20,'거품이다~!',seg(u,2.85,3.1),{size:46,color:'#7b4fc8',tail:60});}
      if(u>3.5){const hp=scr(C.clone());sparkles(c,hp[0],hp[1],u-3.5,55,260);}
    });
  }
  else{ /* ---------- 장면5: 반짝반짝! ---------- */
    stage.out.visible=true;stage.bath.visible=false;const u=t-T.s5;
    setCam(0,1.0,lerp(4.6,4.9,u/2.8),0,.75,0);
    gumi.root.visible=true;gumi.root.position.set(0,0,-.35);gumi.mud.forEach(m=>m.visible=false);
    const j=Math.abs(Math.sin(u*6.5));gumi.body.position.y=j*.14*clamp(u*3);
    for(let i=0;i<2;i++){armDir(gumi,i,(i?1:-1)*.6,.75+Math.sin(u*13+i)*.12,.25);hand(gumi,i,0,0,.12,t+i);}
    toes(gumi,-.3+j*.6,.25,t);gumiMouth('open');eyes(gumi,blink(t,.6));
    pang.root.visible=true;pang.root.position.set(-.42,Math.abs(Math.sin(u*6.5+1))*.1,.35);pang.root.rotation.y=.75+Math.sin(u*2.2)*.25;
    armDir(pang,0,-.5,.2+Math.sin(u*10)*.3,.4);hand(pang,0,.85);armDir(pang,1,.5,.7+Math.sin(u*12)*.2,.2);hand(pang,1,0,0,.2,t);
    tail(t,.35,8);toes(pang,0,.3,t);eyes(pang,blink(t,.1));
    ggul.root.visible=true;ggul.root.position.set(.42,Math.abs(Math.sin(u*6.5+2))*.1,.35);ggul.root.rotation.y=-.3;
    armDir(ggul,0,-.5,.6+Math.sin(u*11)*.25,.3);hand(ggul,0,.8);armDir(ggul,1,.5,.6+Math.sin(u*12)*.2,.2);hand(ggul,1,0,0,.15,t);
    toes(ggul,0,.3,t);eyes(ggul,blink(t,2.2));
    germ.root.visible=u<2.0;germ.root.scale.setScalar(.25*(1-seg(u,1.4,2.0)));germ.root.position.set(.28+u*.12,1.55+u*.3,-1.4);bigBubble.visible=germ.root.visible;
    bigBubble.position.copy(germ.root.position);bigBubble.scale.setScalar(.25*(1-seg(u,1.4,2.0)));germ.mouth.scale.set(.6,1,1);
    ov.push(c=>{
      popText(c,'반짝반짝',W/2,200,96,seg(u,.1,.4),{fill:'#2aa0d8',alpha:1-seg(u,.95,1.05)});popText(c,'깨끗한 손!',W/2,325,110,seg(u,.25,.55),{fill:'#2f9f5e',alpha:1-seg(u,.95,1.05)});
      popText(c,'손 씻기 짱!',W/2,250,140,seg(u,1.05,1.35),{colors:RAINBOW,wave:true,t});
      chip(c,W/2,1660,'놀고 나서 · 먹기 전에 꼭!',seg(u,1.5,1.8),'#3aa8e8',52);
      for(let i=0;i<2;i++){const hp=scr(palm(gumi,i));sparkles(c,hp[0],hp[1],(u%1.2)-.05,70+i+Math.floor(u/1.2)*3,140);}
      if(germ.root.visible){const p=scr(wpos(germ.root).add(new V3(0,.35,0)));popText(c,'안녕~',p[0],p[1],48,seg(u,1.1,1.35),{fill:'#7b4fc8',alpha:1-seg(u,1.6,1.9)});}
      if(u>1.05){const R=rng(9);for(let k=0;k<90;k++){const x0=R()*W,dl=R()*1.2,sp=420+R()*420,uu=u-1.05-dl;if(uu<0)continue;const yy=-40+uu*sp;if(yy>H)continue;
        c.save();c.translate(x0+Math.sin(uu*3+k)*40,yy);c.rotate(uu*5+k);c.fillStyle=RAINBOW[k%6];c.fillRect(-10,-6,20,12*Math.abs(Math.cos(uu*6+k)));c.restore();}}
    });
  }
  return ov;
}

function transitions(ctx,t){for(const T0 of [T.s2,T.s3,T.s4,T.s5]){const p=seg(t,T0-.22,T0+.22);if(p<=0||p>=1)continue;
  const a=Math.sin(p*Math.PI);const R=rng(Math.round(T0*10));ctx.save();ctx.fillStyle='rgba(255,255,255,.96)';
  for(let i=0;i<26;i++){const x=R()*W,y=R()*H,r=(180+R()*260)*a;ctx.beginPath();ctx.arc(x,y,r,0,7);ctx.fill();}
  ctx.globalAlpha=a*a;ctx.fillRect(0,0,W,H);ctx.restore();}}
function vignette(ctx){const gr=ctx.createRadialGradient(W/2,H*.5,H*.35,W/2,H*.5,H*.75);gr.addColorStop(0,'rgba(0,0,0,0)');gr.addColorStop(1,'rgba(30,20,40,.18)');ctx.fillStyle=gr;ctx.fillRect(0,0,W,H);}

function render(t){
  const ov=update(t);
  renderer.render(scene,camera);
  g2.setTransform(1,0,0,1,0,0);g2.clearRect(0,0,W,H);g2.imageSmoothingEnabled=true;g2.imageSmoothingQuality='high';
  g2.drawImage(glc,0,0,W,H);vignette(g2);
  for(const f of ov)f(g2);
  transitions(g2,t);
}
window.renderFrame=render;
// 썸네일 (1080x1920): 마지막 장면 포즈 + 큰 제목
window.renderThumb=()=>{
  update(T.s5+.9);
  gumi.body.position.y=.05;gumiMouth('open');eyes(gumi,0);eyes(pang,0);eyes(ggul,0);eyes(germ,0);
  for(let i=0;i<2;i++){armDir(gumi,i,(i?1:-1)*.62,.72,.3);hand(gumi,i,0,0);}
  germ.root.visible=true;bigBubble.visible=true;germ.root.scale.setScalar(.2);germ.root.position.set(.6,1.5,-.5);germ.root.rotation.set(0,-.3,.25);
  for(const b of germ.brows)b.position.y=.38;germ.mouth.scale.set(.7,1.4,1);armDir(germ,0,-.6,.8,.1);armDir(germ,1,.6,.8,.1);
  bigBubble.position.copy(germ.root.position);bigBubble.scale.setScalar(.2);
  pang.root.position.y=0;ggul.root.position.y=0;tail(1.2,.35,8);
  setCam(0,.95,4.45,0,1.1,0);
  renderer.render(scene,camera);
  g2.setTransform(1,0,0,1,0,0);g2.clearRect(0,0,W,H);g2.imageSmoothingQuality='high';g2.drawImage(glc,0,0,W,H);vignette(g2);
  const c=g2;
  const gr=c.createLinearGradient(0,0,0,700);gr.addColorStop(0,'rgba(255,255,255,.75)');gr.addColorStop(1,'rgba(255,255,255,0)');c.fillStyle=gr;c.fillRect(0,0,W,700);
  popText(c,'손 씻기 싫은 친구?',W/2,170,84,1,{fill:'#3b2b33'});
  popText(c,'까까벌레',W/2,345,190,1,{fill:'#8a5cd6',lw:44});
  popText(c,'물리치자!',W/2,540,160,1,{colors:RAINBOW,lw:40});
  for(let i=0;i<2;i++){const hp=scr(palm(gumi,i));sparkles(c,hp[0],hp[1],.55,80+i,170);}
  chip(c,W/2,1790,'손 씻기 4단계 · 놀고 나서 꼭!',1,'#3aa8e8',56);
};
// 디버그: 특정 캐릭터만 보는 턴테이블
window.debugView=(name,ang=0,dist=2.2,y=.8)=>{update(7.0);for(const c of [gumi,pang,ggul,germ]){c.root.visible=false;}minis.forEach(m=>m.root.visible=false);
  const c={gumi,pang,ggul,germ}[name];c.root.visible=true;c.root.position.set(0,0,0);c.root.rotation.set(0,ang,0);if(name==='germ'){c.root.scale.setScalar(.6);c.root.position.y=.48;}
  stage.out.visible=true;stage.bath.visible=false;setCam(0,y+.15,dist,0,y,0);renderer.render(scene,camera);g2.drawImage(glc,0,0,W,H);};
(async()=>{
  await Promise.all([document.fonts.load('800 100px NSR'),document.fonts.load('700 100px NSR')]);
  render(0);window.READY=true;
  const qs=new URLSearchParams(location.search);
  if(qs.has('capture')){document.body.classList.add('capture');return;}
  if(qs.has('t')){render(parseFloat(qs.get('t')));return;}
  const t0=performance.now();const loop=()=>{render(((performance.now()-t0)/1000)%DUR);requestAnimationFrame(loop);};loop();
})();
