// =====================================================================
//  꾸미의 손 씻기 대작전 — three.js 3D 숏츠 (1080x1920, 15초)
//  꾸미(꼬마 닌자, 등에 장도) · 팡팡(레서판다, 대나무 지팡이)
//  꿀꿀(개구리, 붓) · 까까벌레(보라 세균)
//  모든 모델은 three.js 기본 도형 + 셰이더(털)로 코드에서 직접 만든다.
// =====================================================================
import * as THREE from 'three';
import { RoomEnvironment } from 'three/addons/environments/RoomEnvironment.js';

const W = 1080, H = 1920, DUR = 15;
const V3 = THREE.Vector3;
const cv = document.getElementById('cv'), g2 = cv.getContext('2d');

/* ---------------- 유틸 ---------------- */
function rng(a){return function(){a|=0;a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296;}}
const clamp=(v,a=0,b=1)=>Math.max(a,Math.min(b,v));
const lerp=(a,b,t)=>a+(b-a)*t;
const seg=(t,a,b)=>clamp((t-a)/(b-a));
const E={
  outBack:t=>{const c1=1.9,c3=c1+1;return 1+c3*Math.pow(t-1,3)+c1*Math.pow(t-1,2);},
  outCubic:t=>1-Math.pow(1-t,3), inCubic:t=>t*t*t,
  inOut:t=>t<.5?4*t*t*t:1-Math.pow(-2*t+2,3)/2,
  outBounce:t=>{const n=7.5625,d=2.75;if(t<1/d)return n*t*t;if(t<2/d)return n*(t-=1.5/d)*t+.75;if(t<2.5/d)return n*(t-=2.25/d)*t+.9375;return n*(t-=2.625/d)*t+.984375;},
};
const smooth=(e0,e1,x)=>{const t=clamp((x-e0)/(e1-e0));return t*t*(3-2*t);};
const mixc=(a,b,t)=>[a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t,a[2]+(b[2]-a[2])*t];
function canvas(w,h){const c=document.createElement('canvas');c.width=w;c.height=h;return c;}
function tex(c,rep){const t=new THREE.CanvasTexture(c);t.colorSpace=THREE.SRGBColorSpace;t.anisotropy=4;if(rep){t.wrapS=t.wrapT=THREE.RepeatWrapping;t.repeat.set(rep[0],rep[1]);}return t;}
function blink(t,off){const p=((t+off)%3.3);return p<.14?Math.sin(p/.14*Math.PI):0;}

/* ---------------- 렌더러 / 씬 ---------------- */
const glc = document.createElement('canvas'); glc.width=W; glc.height=H;
const renderer = new THREE.WebGLRenderer({canvas:glc,antialias:true,preserveDrawingBuffer:true});
renderer.setPixelRatio(1); renderer.setSize(W,H,false);
renderer.shadowMap.enabled=true; renderer.shadowMap.type=THREE.PCFSoftShadowMap;
renderer.toneMapping=THREE.ACESFilmicToneMapping; renderer.toneMappingExposure=1.0;
renderer.outputColorSpace=THREE.SRGBColorSpace;
const scene = new THREE.Scene();
const pmrem = new THREE.PMREMGenerator(renderer);
scene.environment = pmrem.fromScene(new RoomEnvironment(), 0.04).texture;
scene.environmentIntensity = 0.55;
const camera = new THREE.PerspectiveCamera(35, W/H, 0.05, 80);
camera.position.set(0,1,5);

const hemi = new THREE.HemisphereLight(0xffffff, 0xd9c7ae, 1.1); scene.add(hemi);
const key = new THREE.DirectionalLight(0xfff1e0, 2.4); key.position.set(2.2,5,4.2);
key.castShadow=true; key.shadow.mapSize.set(2048,2048);
Object.assign(key.shadow.camera,{left:-3,right:3,top:3,bottom:-3,near:.5,far:16});
key.shadow.bias=-0.0006; key.shadow.normalBias=0.02; key.shadow.radius=5; scene.add(key);
const fill = new THREE.DirectionalLight(0xdde6ff, 0.7); fill.position.set(-4,2,3); scene.add(fill);
const rim = new THREE.DirectionalLight(0xffffff, 1.3); rim.position.set(-1,3,-5); scene.add(rim);
const KEYDIR = key.position.clone().normalize();

/* ---------------- 재질 ---------------- */
const M = {
  std:(color,o={})=>new THREE.MeshStandardMaterial({color,roughness:.6,...o}),
  phys:(color,o={})=>new THREE.MeshPhysicalMaterial({color,roughness:.5,...o}),
};
const gold = M.phys(0xd8b24a,{metalness:1,roughness:.28});
const chrome = M.phys(0xffffff,{metalness:1,roughness:.12});
const glossBlack = M.phys(0x0b0b0c,{roughness:.25,clearcoat:1,clearcoatRoughness:.1});
const white1 = new THREE.MeshBasicMaterial({color:0xffffff});

/* ---------------- 털 셰이더 (셸 텍스처링) ---------------- */
const furVS=`
uniform float uH,uLen; uniform vec3 uGrav;
varying vec2 vUv; varying vec3 vN; varying vec3 vWP;
void main(){
  vUv=uv;
  vec3 p=position+normal*uH*uLen;
  vec4 wp=modelMatrix*vec4(p,1.0);
  float sc=length(modelMatrix[0].xyz);
  wp.xyz+=uGrav*uH*uH*uLen*sc;
  vN=normalize(mat3(modelMatrix)*normal);
  vWP=wp.xyz;
  gl_Position=projectionMatrix*viewMatrix*wp;
}`;
const furFS=`
uniform float uH; uniform vec2 uDen; uniform sampler2D uMap; uniform vec3 uColor; uniform vec3 uL; uniform vec3 uCam;
varying vec2 vUv; varying vec3 vN; varying vec3 vWP;
float hash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
void main(){
  vec2 q=vUv*uDen; vec2 cell=floor(q); vec2 f=fract(q)-0.5;
  float r=hash(cell);
  float len=0.4+0.6*r;
  if(uH>len) discard;
  f+=(vec2(hash(cell+3.1),hash(cell+7.7))-0.5)*0.6*uH;
  if(length(f)>0.66*(1.0-uH/len)+0.06) discard;
  vec3 base=texture2D(uMap,vUv).rgb*uColor;
  vec3 N=normalize(vN);
  float dif=max(dot(N,normalize(uL)),0.0);
  vec3 V=normalize(uCam-vWP);
  float rim=pow(1.0-max(dot(N,V),0.0),2.5);
  float ao=mix(0.42,1.0,uH/len);
  vec3 col=base*(0.62+0.28*N.y+1.35*dif)*ao;
  col+=base*rim*0.55*uH;
  col*=0.86+0.28*hash(cell+1.3);
  gl_FragColor=vec4(col,1.0);
  #include <tonemapping_fragment>
  #include <colorspace_fragment>
}`;
const WHITE_TEX = new THREE.DataTexture(new Uint8Array([255,255,255,255]),1,1); WHITE_TEX.needsUpdate=true;
function fur(geo,o){
  const grp=new THREE.Group();
  const col=new THREE.Color(o.color??0xffffff);
  const baseMat=new THREE.MeshStandardMaterial({color:col.clone().multiplyScalar(.5),map:o.map||null,roughness:1});
  const base=new THREE.Mesh(geo,baseMat);base.castShadow=true;base.receiveShadow=true;grp.add(base);
  const layers=o.layers??16, size=o.size??.5, k=o.k??150;
  const den=new THREE.Vector2(Math.max(8,Math.round(2*Math.PI*size*k)),Math.max(4,Math.round(Math.PI*size*k)));
  for(let i=1;i<=layers;i++){
    const m=new THREE.ShaderMaterial({vertexShader:furVS,fragmentShader:furFS,uniforms:{
      uH:{value:i/layers},uLen:{value:o.len??.06},uGrav:{value:new V3(0,o.grav??-.35,0)},
      uMap:{value:o.map||WHITE_TEX},uColor:{value:col},uDen:{value:den},uL:{value:KEYDIR},uCam:{value:camera.position}}});
    const s=new THREE.Mesh(geo,m);grp.add(s);
  }
  return grp;
}
// 구(球) UV에 맞춘 무늬 텍스처: fn(방향벡터) → [r,g,b]
function sphereTex(fn,w=256,h=128){
  const c=canvas(w,h),x=c.getContext('2d'),id=x.createImageData(w,h);
  for(let j=0;j<h;j++){const th=(j+.5)/h*Math.PI;for(let i=0;i<w;i++){const ph=(i+.5)/w*Math.PI*2;
    const d=[-Math.cos(ph)*Math.sin(th),Math.cos(th),Math.sin(ph)*Math.sin(th)];const col=fn(d),k=(j*w+i)*4;
    id.data[k]=col[0];id.data[k+1]=col[1];id.data[k+2]=col[2];id.data[k+3]=255;}}
  x.putImageData(id,0,0);return tex(c);
}
const ndot=(a,b)=>{const l=Math.hypot(...b);return (a[0]*b[0]+a[1]*b[1]+a[2]*b[2])/l;};

/* ---------------- 도형 헬퍼 ---------------- */
const SPH = new THREE.SphereGeometry(.5,48,32);
function mesh(geo,mat,p=[0,0,0],s=null,r=null,parent=null){const m=new THREE.Mesh(geo,mat);m.position.set(...p);if(s)(typeof s==='number')?m.scale.setScalar(s):m.scale.set(...s);if(r)m.rotation.set(...r);m.castShadow=true;m.receiveShadow=true;if(parent)parent.add(m);return m;}
function ellip(mat,p,s,parent,r){return mesh(SPH,mat,p,s,r,parent);} // s = 지름
function tube(pts,rad,mat,parent,seg=40){const c=new THREE.CatmullRomCurve3(pts.map(p=>new V3(...p)));const m=new THREE.Mesh(new THREE.TubeGeometry(c,seg,rad,12,false),mat);m.castShadow=true;if(parent)parent.add(m);
  for(const e of [pts[0],pts[pts.length-1]])mesh(new THREE.SphereGeometry(rad,12,8),mat,e,null,null,parent);return m;}
// 타원체 표면 위 z 좌표 (앞면)
function zOn(list,x,y){let z=-9;for(const [c,r] of list){const v=1-((x-c[0])/r[0])**2-((y-c[1])/r[1])**2;if(v>0)z=Math.max(z,c[2]+r[2]*Math.sqrt(v));}return z;}
// 눈: 공 + 홍채/동공 캡 + 하이라이트
function makeEye(r,o){
  const grp=new THREE.Group();
  mesh(new THREE.SphereGeometry(r,40,28),M.phys(o.sclera,{roughness:.15,clearcoat:1,clearcoatRoughness:.05}),[0,0,0],null,null,grp);
  if(o.iris){const cap=mesh(new THREE.SphereGeometry(r*1.004,40,16,0,Math.PI*2,0,o.irisA),M.phys(o.iris,{roughness:.2,clearcoat:1}),[0,0,0],null,[Math.PI/2,0,0],grp);cap.castShadow=false;}
  if(o.pupilA){const cap=mesh(new THREE.SphereGeometry(r*1.008,40,16,0,Math.PI*2,0,o.pupilA),M.phys(0x050403,{roughness:.15,clearcoat:1}),[0,0,0],null,[Math.PI/2,0,0],grp);cap.castShadow=false;}
  const hl=new THREE.Mesh(new THREE.SphereGeometry(r*.2,16,12),white1);hl.position.set(-r*.32,r*.38,r*.9);grp.add(hl);
  const hl2=new THREE.Mesh(new THREE.SphereGeometry(r*.09,12,8),white1);hl2.position.set(r*.3,-r*.3,r*.95);grp.add(hl2);
  return grp;
}
// 볼터치 (투명 원판)
const blushTex=(()=>{const c=canvas(128,128),x=c.getContext('2d'),gr=x.createRadialGradient(64,64,0,64,64,64);gr.addColorStop(0,'rgba(255,120,130,.75)');gr.addColorStop(1,'rgba(255,120,130,0)');x.fillStyle=gr;x.fillRect(0,0,128,128);return tex(c);})();
function blush(parent,p,r,center){const m=new THREE.Mesh(new THREE.CircleGeometry(r,24),new THREE.MeshBasicMaterial({map:blushTex,transparent:true,depthWrite:false}));m.position.set(...p);
  const n=new V3(...p).sub(new V3(...center)).normalize();m.lookAt(m.position.clone().add(n));parent.add(m);return m;}
const DOWN=new V3(0,-1,0);
function aim(obj,dir){obj.quaternion.setFromUnitVectors(DOWN,dir.clone().normalize());}

/* ---------------- 무늬 텍스처들 ---------------- */
const strawTex=(()=>{const c=canvas(128,128),x=c.getContext('2d');x.fillStyle='#a87a42';x.fillRect(0,0,128,128);
  for(let row=0;row<11;row++)for(let col=-1;col<11;col++){const cx=col*13+(row%2?6.5:0),cy=row*12.8;x.save();x.translate(cx,cy);x.rotate(row%2?.75:-.75);
    x.beginPath();x.ellipse(0,0,8,4,0,0,Math.PI*2);x.fillStyle=row%2?'#ddb57c':'#cfa267';x.fill();x.strokeStyle='rgba(100,62,30,.8)';x.lineWidth=1.3;x.stroke();x.restore();}
  return tex(c,[6,6]);})();
const bambooTex=(()=>{const c=canvas(64,256),x=c.getContext('2d');const gr=x.createLinearGradient(0,0,64,0);gr.addColorStop(0,'#c99a5c');gr.addColorStop(.5,'#e8c690');gr.addColorStop(1,'#c99a5c');x.fillStyle=gr;x.fillRect(0,0,64,256);
  const R=rng(9);for(let i=0;i<40;i++){x.strokeStyle=`rgba(140,95,50,${.1+R()*.2})`;x.lineWidth=1;const xx=R()*64;x.beginPath();x.moveTo(xx,0);x.lineTo(xx+R()*2,256);x.stroke();}return tex(c);})();
const tsukaTex=(()=>{const c=canvas(128,256),x=c.getContext('2d');x.fillStyle='#141414';x.fillRect(0,0,128,256);
  for(let k=0;k<9;k++){const y=14+k*28;for(const cx of [32,96]){x.fillStyle='#caa24a';x.beginPath();x.moveTo(cx,y-12);x.lineTo(cx+16,y);x.lineTo(cx,y+12);x.lineTo(cx-16,y);x.closePath();x.fill();}}
  return tex(c);})();

/* ===================== 소품 ===================== */
function bambooStick(len,r){
  const grp=new THREE.Group();const mat=M.phys(0xffffff,{map:bambooTex,roughness:.45,clearcoat:.4});
  mesh(new THREE.CylinderGeometry(r,r,len,20),mat,[0,0,0],null,null,grp);
  const nodeMat=M.phys(0xb8864a,{roughness:.5});
  for(const f of [-.33,0,.33].filter(()=>true))mesh(new THREE.TorusGeometry(r*1.02,r*.22,8,24),nodeMat,[0,f*len,0],null,[Math.PI/2,0,0],grp);
  return grp;
}
function buildKatana(){ // 칼집에 든 장도 — 로컬 +y 방향이 손잡이
  const k=new THREE.Group();
  mesh(new THREE.CylinderGeometry(.034,.03,.78,24),glossBlack,[0,-.2,0],null,null,k);
  ellip(glossBlack,[0,-.59,0],[.06,.06,.06],k);
  mesh(new THREE.CylinderGeometry(.039,.039,.045,24),gold,[0,.2,0],null,null,k);
  mesh(new THREE.CylinderGeometry(.078,.078,.016,32),gold,[0,.23,0],null,null,k);
  mesh(new THREE.CylinderGeometry(.031,.031,.28,24),M.phys(0xffffff,{map:tsukaTex,roughness:.6}),[0,.38,0],null,null,k);
  mesh(new THREE.CylinderGeometry(.034,.032,.035,24),gold,[0,.535,0],null,null,k);
  const red=M.phys(0xa3172a,{roughness:.55,sheen:1,sheenColor:new THREE.Color(0xff7080)});
  for(const y of [.06,.1])mesh(new THREE.TorusGeometry(.037,.009,8,24),red,[0,y,0],null,[Math.PI/2,0,0],k);
  mesh(new THREE.TorusGeometry(.028,.008,8,20),red,[-.058,.11,0],[1,1.5,1],[0,0,.5],k);
  mesh(new THREE.TorusGeometry(.028,.008,8,20),red,[-.058,.045,0],[1,1.5,1],[0,0,-.5],k);
  return k;
}
function buildBrush(){ // 붓 — 로컬 -y 방향이 붓끝
  const b=new THREE.Group();
  const stick=bambooStick(.5,.022);stick.position.y=.2;b.add(stick);
  mesh(new THREE.LatheGeometry([[0,0],[.03,0],[.034,.02],[.03,.08],[.024,.1],[0,.1]].map(p=>new THREE.Vector2(...p)),24),chrome,[0,-.13,0],null,null,b);
  const pts=[];for(let i=0;i<=16;i++){const t=i/16;pts.push(new THREE.Vector2(Math.sin(Math.pow(t,.8)*Math.PI)*.045*(1-t*.15)+0.0001,-t*.2));}
  const geo=new THREE.LatheGeometry(pts,28);const cols=[];const pa=geo.attributes.position;
  for(let i=0;i<pa.count;i++){const t=-pa.getY(i)/.2;const c=t<.55?[.93,.91,.86]:mixc([.93,.91,.86],[.03,.03,.03],smooth(.55,.85,t));cols.push(...c);}
  geo.setAttribute('color',new THREE.Float32BufferAttribute(cols,3));
  mesh(geo,M.phys(0xffffff,{vertexColors:true,roughness:.8,sheen:1}),[0,-.13,0],null,null,b);
  return b;
}
function buildCookie(){
  const c=new THREE.Group();
  mesh(new THREE.CylinderGeometry(.11,.11,.035,32),M.phys(0xd9a05a,{roughness:.8}),[0,0,0],null,null,c);
  const R=rng(4);for(let i=0;i<7;i++){const a=R()*6.28,d=R()*.08;ellip(M.phys(0x4a2a17,{roughness:.6}),[Math.cos(a)*d,.018,Math.sin(a)*d],[.03,.018,.03],c);}
  return c;
}

/* ===================== 꾸미 (꼬마 닌자) ===================== */
function buildGumi(){
  const G={root:new THREE.Group()};const root=G.root;
  const skin=M.phys(0xf6c7ad,{roughness:.55,sheen:.7,sheenColor:new THREE.Color(0xffa898)});
  const cloth=M.phys(0x1d1d21,{roughness:.88,sheen:1,sheenRoughness:.5,sheenColor:new THREE.Color(0x5a5a68)});
  const cloth2=M.phys(0x2c2c32,{roughness:.8,sheen:1,sheenColor:new THREE.Color(0x707080)});
  const hair=M.phys(0x2a1b16,{roughness:.42,clearcoat:.35,clearcoatRoughness:.4});
  G.body=new THREE.Group();root.add(G.body);const B=G.body;
  // 다리 / 발
  for(const s of [-1,1]){mesh(new THREE.CapsuleGeometry(.125,.22,8,20),cloth,[s*.13,.3,0],null,null,B);
    mesh(new THREE.TorusGeometry(.11,.028,10,24),cloth2,[s*.13,.14,0],null,[Math.PI/2,0,0],B);
    ellip(skin,[s*.13,.05,.05],[.2,.11,.28],B);}
  // 상의 (선반 회전체)
  const prof=[[.405,.4],[.39,.46],[.355,.56],[.34,.66],[.315,.75],[.24,.83],[.13,.875]];
  const jacket=mesh(new THREE.LatheGeometry(prof.map(p=>new THREE.Vector2(...p)),56),cloth,[0,0,0],[1,1,.82],null,B);jacket.material.side=THREE.DoubleSide;
  const rAt=y=>{for(let i=0;i<prof.length-1;i++){const [r0,y0]=prof[i],[r1,y1]=prof[i+1];if(y>=y0&&y<=y1)return lerp(r0,r1,(y-y0)/(y1-y0));}return .3;};
  const onJ=(x,y,off=.01)=>[x,y,.82*Math.sqrt(Math.max(0,rAt(y)**2-x*x))+off];
  const lap=[];for(let i=0;i<=10;i++){const t=i/10;lap.push(onJ(lerp(-.12,.2,t),lerp(.85,.55,t),.012));}
  tube(lap,.022,cloth2,B);
  tube(lap.map(([x,y,z])=>{const q=onJ(x+.035,y+.01,.03);return q;}),.007,M.phys(0x9a1b22,{roughness:.5}),B);
  // 띠
  const belt=mesh(new THREE.TorusGeometry(.35,.036,12,48),cloth2,[0,.55,0],[1,.82,1],[Math.PI/2,0,0],B);
  mesh(new THREE.BoxGeometry(.1,.085,.05),cloth2,[0,.55,.315],null,null,B);
  mesh(new THREE.BoxGeometry(.05,.17,.02),cloth2,[-.035,.45,.3],null,[0,0,.18],B);
  mesh(new THREE.BoxGeometry(.05,.15,.02),cloth2,[.035,.46,.3],null,[0,0,-.12],B);
  // 대나무 자수
  const emb=M.phys(0x56c43a,{roughness:.6,emissive:0x1d4d10});
  for(const [x0,h] of [[.15,.13],[.18,.1]]){const p=onJ(x0,.68,.004);mesh(new THREE.CylinderGeometry(.006,.006,h,6),emb,[p[0],.68+h/2-.05,p[2]],null,null,B);}
  for(const [x,y,a] of [[.13,.72,.8],[.2,.74,-.8],[.14,.66,1],[.21,.69,-.6]]){const p=onJ(x,y,.006);ellip(emb,p,[.045,.012,.008],B,[0,0,a]);}
  // 스카프
  mesh(new THREE.TorusGeometry(.16,.085,16,36),cloth2,[0,.87,0],[1,.92,1],[Math.PI/2,0,0],B);
  // 등에 멘 장도
  G.katana=buildKatana();G.katana.position.set(0,.66,-.34);G.katana.rotation.set(-.12,0,.62);B.add(G.katana);
  tube([[-.24,.84,.05],[-.05,.72,.29],[.2,.52,.3]],.012,M.phys(0x3a1a12,{roughness:.6}),B); // 칼 끈
  // 팔
  G.arms=[];G.hands=[];G.mud=[];
  const R=rng(31);
  for(const s of [-1,1]){
    const pv=new THREE.Group();pv.position.set(s*.29,.79,0);B.add(pv);
    mesh(new THREE.CapsuleGeometry(.095,.2,8,20),cloth,[0,-.17,0],null,null,pv);
    mesh(new THREE.TorusGeometry(.09,.026,10,24),cloth2,[0,-.32,0],null,[Math.PI/2,0,0],pv);
    const hand=new THREE.Group();hand.position.set(0,-.4,0);pv.add(hand);
    ellip(skin,[0,0,0],[.17,.18,.15],hand);ellip(skin,[s*-.07,.02,.05],[.06,.08,.06],hand);
    for(let k=0;k<5;k++){const a=R()*6.28,b=R()*1.2+.2;const n=new V3(Math.cos(a)*Math.sin(b),Math.cos(b)*.3-.2,Math.sin(a)*Math.sin(b)).normalize();
      const m=ellip(M.phys(0x6b4a2a,{roughness:.95}),[n.x*.08,n.y*.085,n.z*.07],[.045,.035,.02],hand);m.lookAt(n.clone().multiplyScalar(2));m.userData.s=m.scale.clone();G.mud.push(m);}
    G.arms.push(pv);G.hands.push(hand);
  }
  // 머리
  const hd=new THREE.Group();hd.position.set(0,1.22,0);B.add(hd);G.head=hd;
  ellip(skin,[0,0,0],[.8,.8,.8],hd);
  ellip(hair,[0,.03,-.06],[.85,.85,.85],hd);
  { // 앞머리: 끝이 뾰족뾰족한 머리 캡
    const geo=new THREE.SphereGeometry(.418,128,32,0,Math.PI*2,0,1);const pa=geo.attributes.position;
    for(let i=0;i<pa.count;i++){const v=new V3().fromBufferAttribute(pa,i);const th=Math.acos(clamp(v.y/.418,-1,1));const ph=Math.atan2(v.z,-v.x);
      let a=ph-Math.PI/2;a=Math.atan2(Math.sin(a),Math.cos(a));
      const te=1.22+.4*smooth(.55,1.5,Math.abs(a))-.1*Math.pow(.5+.5*Math.cos(a*15),3)*(1-smooth(1.2,1.6,Math.abs(a)));
      const nt=th*te,r=.418+.006*Math.sin(th*3);v.set(-Math.cos(ph)*Math.sin(nt)*r,Math.cos(nt)*r,Math.sin(ph)*Math.sin(nt)*r);pa.setXYZ(i,v.x,v.y,v.z);}
    geo.computeVertexNormals();const bm=mesh(geo,hair.clone(),[0,0,0],null,null,hd);bm.material.side=THREE.DoubleSide;
  }
  for(const s of [-1,1]){const pt=new THREE.Group();pt.position.set(s*.37,.28,-.06);hd.add(pt);
    for(let k=0;k<5;k++){const a=-.9+k*.45;const c=mesh(new THREE.ConeGeometry(.045,.19,10),hair,[0,0,0],null,null,pt);
      const d=new V3(s*Math.cos(a),Math.sin(a)+.25,-.1).normalize();c.quaternion.setFromUnitVectors(new V3(0,1,0),d);c.position.copy(d.clone().multiplyScalar(.08));}
    mesh(new THREE.TorusGeometry(.045,.018,10,20),M.phys(0x8a55c8,{roughness:.4}),[0,0,0],null,[0,Math.PI/2,0],pt);}
  const flower=(p,col)=>{const f=new THREE.Group();f.position.set(...p);f.lookAt(new V3(...p).multiplyScalar(3));hd.add(f);
    const pm=M.phys(col,{roughness:.45,sheen:.5});for(let k=0;k<5;k++){const a=k/5*Math.PI*2;ellip(pm,[Math.cos(a)*.045,Math.sin(a)*.045,0],[.07,.055,.03],f,[0,0,a]);}
    ellip(M.phys(0xf3c533,{roughness:.5}),[0,0,.012],[.04,.04,.03],f);};
  flower([-.26,.3,.25],0x9b6be0);flower([.26,.3,.25],0xf7f5f0);
  // 얼굴
  G.eyes=[];for(const s of [-1,1]){const e=makeEye(.062,{sclera:0x2b1a12});e.position.set(s*.145,-.02,.355);e.scale.set(1,1.2,.65);e.rotation.y=s*.3;hd.add(e);G.eyes.push(e);}
  for(const s of [-1,1])blush(hd,[s*.235,-.12,.315],.08,[0,0,0]);
  ellip(M.phys(0xf0b498,{roughness:.6}),[0,-.085,.395],[.045,.035,.03],hd);
  const lip=M.phys(0xc24a57,{roughness:.4});
  const curve=(fn)=>{const p=[];for(let i=0;i<=10;i++){const x=lerp(-.065,.065,i/10),y=fn(x);p.push([x,y,Math.sqrt(.4*.4-x*x-y*y)+.004]);}return p;};
  G.mSmile=tube(curve(x=>-.175-.03*(1-(x/.065)**2)),.009,lip,hd);
  G.mSad=new THREE.Group();hd.add(G.mSad);tube(curve(x=>-.205+.025*(1-(x/.065)**2)),.009,lip,G.mSad);
  G.mOpen=new THREE.Group();hd.add(G.mOpen);ellip(M.phys(0x5a1a24,{roughness:.4}),[0,-.19,.355],[.1,.075,.05],G.mOpen);ellip(M.phys(0xe9858f,{roughness:.5}),[0,-.215,.372],[.06,.03,.02],G.mOpen);
  G.mSmile.userData.ends=hd.children.slice(-0); // (끝 구슬은 tube 함수가 같은 부모에 추가)
  return G;
}

/* ===================== 팡팡 (레서판다) ===================== */
function buildPangpang(){
  const P={root:new THREE.Group()};const root=P.root;
  const OR=[214,98,30],ORL=[232,140,58],BR=[104,46,20],WH=[246,242,236];
  P.body=new THREE.Group();root.add(P.body);const B=P.body;
  // 꼬리 (줄무늬)
  P.tail=new THREE.Group();P.tail.position.set(.22,.38,-.25);B.add(P.tail);
  for(let i=0;i<8;i++){const t=i/7;const p=[Math.sin(t*1.9)*.38,t*.75,-Math.sin(t*2.2)*.12];const r=lerp(.15,.115,t);
    const f=fur(SPH,{color:i%2?0x6a2c12:0xd8661f,len:.05,layers:12,size:r,k:150});f.scale.setScalar(r*2);f.position.set(...p);P.tail.add(f);}
  const bodyTex=sphereTex(d=>d[1]<-.1?mixc(OR,[150,62,22],smooth(-.1,-.6,d[1])):mixc(ORL,OR,smooth(.6,-.1,d[1])));
  const body=fur(SPH,{map:bodyTex,len:.06,layers:16,size:.45,k:150});body.scale.set(.86,.98,.78);body.position.set(0,.63,0);B.add(body);
  for(const s of [-1,1]){const l=fur(SPH,{color:0x5e2810,len:.045,layers:12,size:.2,k:150});l.scale.set(.36,.4,.38);l.position.set(s*.2,.17,.07);B.add(l);}
  // 팔
  P.arms=[];P.hands=[];
  for(const s of [-1,1]){const pv=new THREE.Group();pv.position.set(s*.33,.9,.06);B.add(pv);
    const a=fur(new THREE.CapsuleGeometry(.105,.24,8,20),{color:0x63290f,len:.045,layers:12,size:.15,k:150});a.position.y=-.17;pv.add(a);
    const hand=new THREE.Group();hand.position.set(0,-.33,.02);pv.add(hand);P.arms.push(pv);P.hands.push(hand);}
  // 머리
  const hd=new THREE.Group();hd.position.set(0,1.38,0);B.add(hd);P.head=hd;
  const pts={brow:[[-.36,.42,.83],[.36,.42,.83]],cheek:[[-.66,-.25,.7],[.66,-.25,.7]],muz:[0,-.38,.92]};
  const headTex=sphereTex(d=>{let w=0;
    for(const b of pts.brow)w=Math.max(w,smooth(.975,.988,ndot(d,b)));
    for(const c of pts.cheek)w=Math.max(w,smooth(.88,.92,ndot(d,c)));
    w=Math.max(w,smooth(.9,.94,ndot(d,pts.muz)));
    const base=mixc(ORL,OR,smooth(.7,-.4,d[1]));return mixc(base,WH,w);});
  const head=fur(SPH,{map:headTex,len:.065,layers:18,size:.5,k:150});head.scale.set(1.1,.95,.95);hd.add(head);
  for(const s of [-1,1]){const e=fur(SPH,{color:0xf3eee6,len:.05,layers:12,size:.2,k:150});e.scale.set(.36,.42,.15);e.position.set(s*.38,.36,-.05);e.rotation.z=-s*.45;hd.add(e);
    const ei=fur(SPH,{color:0x8a3a14,len:.03,layers:8,size:.12,k:150});ei.scale.set(.2,.26,.08);ei.position.set(s*.37,.34,.02);ei.rotation.z=-s*.45;hd.add(ei);}
  const muz=fur(SPH,{color:0xf6f1ea,len:.04,layers:12,size:.2,k:160});muz.scale.set(.42,.3,.28);muz.position.set(0,-.14,.37);hd.add(muz);
  ellip(glossBlack,[0,-.065,.5],[.13,.09,.09],hd);
  P.mouth=new THREE.Group();hd.add(P.mouth);
  ellip(M.phys(0x4a161c,{roughness:.4}),[0,-.215,.48],[.15,.1,.05],P.mouth);ellip(M.phys(0xec8d95,{roughness:.5}),[0,-.245,.5],[.09,.045,.03],P.mouth);
  P.eyes=[];for(const s of [-1,1]){const e=makeEye(.085,{sclera:0xf3e9dc,iris:0x7a3d18,irisA:1.15,pupilA:.6});e.position.set(s*.205,.04,.45);e.rotation.y=s*.25;hd.add(e);P.eyes.push(e);}
  // 대나무 지팡이
  P.staff=bambooStick(1.7,.03);P.hands[0].add(P.staff);P.staff.position.set(0,.1,.03);
  return P;
}

/* ===================== 꿀꿀 (개구리) ===================== */
function buildGgulggul(){
  const F={root:new THREE.Group()};const root=F.root;
  const green=M.phys(0x5fae46,{roughness:.36,clearcoat:.7,clearcoatRoughness:.25});
  const cream=M.phys(0xf1e4ad,{roughness:.4,clearcoat:.5,clearcoatRoughness:.3});
  F.body=new THREE.Group();root.add(F.body);const B=F.body;
  for(const s of [-1,1]){mesh(new THREE.CapsuleGeometry(.11,.12,8,16),green,[s*.17,.18,0],null,null,B);
    ellip(green,[s*.2,.045,.07],[.26,.09,.3],B);for(const k of [-1,0,1])ellip(green,[s*.2+k*.075,.04,.21],[.07,.06,.08],B);}
  ellip(green,[0,.55,0],[.84,1.0,.76],B);
  ellip(cream,[0,.52,.1],[.64,.78,.6],B);
  // 가방끈 + 가방
  const leather=M.phys(0x7a4a2a,{roughness:.55,clearcoat:.2});
  tube([[-.3,.92,.12],[-.12,.8,.37],[.12,.62,.4],[.32,.46,.26]],.02,leather,B);
  const bag=new THREE.Group();bag.position.set(.37,.4,.26);bag.rotation.set(0,.55,.05);B.add(bag);
  mesh(new THREE.BoxGeometry(.22,.18,.08),M.phys(0x80502b,{roughness:.6}),[0,0,0],null,null,bag);
  mesh(new THREE.BoxGeometry(.23,.1,.088),M.phys(0x6a3f20,{roughness:.6}),[0,.045,.003],null,null,bag);
  ellip(gold,[0,0,.05],[.03,.03,.02],bag);
  // 팔
  F.arms=[];F.hands=[];
  for(const s of [-1,1]){const pv=new THREE.Group();pv.position.set(s*.36,.8,0);B.add(pv);
    mesh(new THREE.CapsuleGeometry(.07,.2,8,16),green,[0,-.15,0],null,null,pv);
    const hand=new THREE.Group();hand.position.set(0,-.3,0);pv.add(hand);ellip(green,[0,0,0],[.15,.14,.13],hand);
    for(const k of [-1,0,1])ellip(green,[k*.05,-.06,.02],[.06,.08,.06],hand);F.arms.push(pv);F.hands.push(hand);}
  // 머리
  const hd=new THREE.Group();hd.position.set(0,1.1,0);B.add(hd);F.head=hd;
  ellip(green,[0,0,0],[1.12,.86,.9],hd);
  ellip(cream,[0,-.1,.07],[.9,.55,.78],hd);
  const surf=[[[0,0,0],[.56,.43,.45]],[[0,-.1,.07],[.45,.275,.39]]];
  const mp=[];for(let i=0;i<=16;i++){const x=lerp(-.3,.3,i/16),y=-.02-.06*(1-(x/.3)**2);mp.push([x,y,zOn(surf,x,y)+.004]);}
  tube(mp,.011,M.phys(0x3f7334,{roughness:.4}),hd);
  for(const s of [-1,1])ellip(M.phys(0x2f5a28),[s*.05,.1,zOn(surf,s*.05,.1)-.004],[.025,.018,.02],hd);
  F.eyes=[];for(const s of [-1,1]){ellip(green,[s*.25,.3,.12],[.4,.4,.38],hd);
    const e=makeEye(.16,{sclera:0xf7f5e6,iris:0x3a4224,irisA:1.0,pupilA:.75});e.position.set(s*.25,.31,.2);e.rotation.y=s*.15;hd.add(e);F.eyes.push(e);}
  // 밀짚모자
  const hat=new THREE.Group();hat.position.set(0,.5,.02);hat.rotation.x=-.24;hd.add(hat);F.hat=hat;
  const sm=M.phys(0xffffff,{map:strawTex,roughness:.85,side:THREE.DoubleSide});
  mesh(new THREE.CylinderGeometry(.6,.62,.028,64),sm,[0,0,0],null,null,hat);
  mesh(new THREE.SphereGeometry(.5,48,24,0,Math.PI*2,0,Math.PI/2),sm,[0,.01,0],[.7,.62,.7],null,hat);
  mesh(new THREE.CylinderGeometry(.352,.352,.075,48,1,true),M.phys(0x4e3a30,{roughness:.6,side:THREE.DoubleSide}),[0,.05,0],null,null,hat);
  // 붓
  F.brush=buildBrush();F.hands[0].add(F.brush);F.brush.position.set(0,0,.05);
  return F;
}

/* ===================== 까까벌레 (보라 세균) ===================== */
function buildGerm(o={}){
  const Z={root:new THREE.Group()};const root=Z.root;const mini=!!o.mini;
  const purple=0xa384e6, limb=M.phys(0x3a2342,{roughness:.45,clearcoat:.3});
  Z.body=new THREE.Group();root.add(Z.body);const B=Z.body;
  const body=fur(SPH,{color:purple,len:mini?.09:.075,layers:mini?7:16,size:.5,k:mini?34:150,grav:-.2});B.add(body);
  for(const [x,y,rz,len] of [[-.07,.55,.55,.12],[.05,.58,-.15,.18]]){const t=fur(new THREE.CapsuleGeometry(.045,len,6,12),{color:purple,len:.03,layers:mini?4:10,size:.08,k:mini?40:150});t.position.set(x,y,0);t.rotation.z=rz;B.add(t);}
  Z.eyes=[];for(const s of [-1,1]){const e=makeEye(.165,{sclera:0xffffff,iris:0x0c0a0e,irisA:.5});e.position.set(s*.185,.09,.46);e.rotation.y=s*.2;B.add(e);Z.eyes.push(e);}
  Z.brows=[];for(const s of [-1,1]){const b=mesh(new THREE.CapsuleGeometry(.018,.1,6,10),limb,[s*.19,.32,.47],null,[0,0,Math.PI/2+s*.3],B);Z.brows.push(b);}
  Z.mouth=new THREE.Group();Z.mouth.position.set(0,-.17,.53);B.add(Z.mouth);
  ellip(M.phys(0x3d1530,{roughness:.4}),[0,0,0],[.36,.22,.12],Z.mouth);
  ellip(M.phys(0xe8737f,{roughness:.5}),[0,-.05,.04],[.18,.07,.05],Z.mouth);
  mesh(new THREE.BoxGeometry(.06,.06,.03),M.phys(0xffffff,{roughness:.3}),[-.03,.07,.045],null,null,Z.mouth);
  for(const s of [-1,1])blush(B,[s*.33,-.08,.39],.1,[0,0,0]);
  Z.arms=[];for(const s of [-1,1]){const pv=new THREE.Group();pv.position.set(s*.4,-.12,0);B.add(pv);
    mesh(new THREE.CapsuleGeometry(.024,.3,6,10),limb,[0,-.17,0],null,null,pv);
    const h=new THREE.Group();h.position.set(0,-.34,0);pv.add(h);ellip(limb,[0,0,0],[.08,.08,.07],h);
    for(const k of [-1,0,1])ellip(limb,[k*.03,-.04,0],[.03,.06,.03],h);Z.arms.push(pv);}
  if(!mini){Z.legs=[];for(const s of [-1,1]){mesh(new THREE.CapsuleGeometry(.03,.24,6,10),limb,[s*.15,-.6,0],null,null,B);ellip(limb,[s*.17,-.78,.04],[.16,.08,.2],B);}}
  return Z;
}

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
  const gc=canvas(512,512),gx=gc.getContext('2d');gx.fillStyle='#c4e3a4';gx.fillRect(0,0,512,512);const R=rng(8);
  for(let i=0;i<2500;i++){gx.fillStyle=R()<.5?'rgba(130,180,100,.35)':'rgba(230,245,210,.4)';gx.fillRect(R()*512,R()*512,2,5);}
  for(let i=0;i<60;i++){gx.fillStyle=['#ffffff','#ffd84a','#ff9bb0'][i%3];gx.beginPath();gx.arc(R()*512,R()*512,4,0,7);gx.fill();}
  const ground=new THREE.Mesh(new THREE.PlaneGeometry(30,30),M.std(0xffffff,{map:tex(gc,[10,10]),roughness:1}));ground.rotation.x=-Math.PI/2;ground.receiveShadow=true;stage.out.add(ground);
  const wall=new THREE.Mesh(new THREE.PlaneGeometry(14,8),M.std(0xffffff,{map:tileTex(),roughness:.4}));wall.position.set(0,4,-2.2);stage.bath.add(wall);
  const fc=canvas(256,256),fx=fc.getContext('2d');fx.fillStyle='#f3efe8';fx.fillRect(0,0,256,256);fx.fillStyle='#e4ddd2';for(let i=0;i<4;i++)for(let j=0;j<4;j++)if((i+j)%2)fx.fillRect(i*64,j*64,64,64);
  const floor=new THREE.Mesh(new THREE.PlaneGeometry(14,10),M.std(0xffffff,{map:tex(fc,[8,6]),roughness:.5}));floor.rotation.x=-Math.PI/2;floor.receiveShadow=true;stage.bath.add(floor);
}
// 세면대
const sink={g:new THREE.Group()};
{
  const S=sink.g;S.position.set(0,0,.4);stage.bath.add(S);
  const por=M.phys(0xf6f8fa,{roughness:.18,clearcoat:1,clearcoatRoughness:.1});
  mesh(new THREE.BoxGeometry(1.3,.62,.52),M.phys(0xffd9a8,{roughness:.5,clearcoat:.4}),[0,.31,0],null,null,S);
  for(const s of [-1,1])mesh(new THREE.BoxGeometry(.6,.48,.01),M.phys(0xffc786,{roughness:.5}),[s*.32,.31,.262],null,null,S);
  const sh=new THREE.Shape();sh.moveTo(-.68,-.29);sh.lineTo(.68,-.29);sh.lineTo(.68,.29);sh.lineTo(-.68,.29);sh.lineTo(-.68,-.29);
  const hole=new THREE.Path();hole.absarc(0,-.01,.27,0,Math.PI*2,true);sh.holes.push(hole);
  const top=mesh(new THREE.ExtrudeGeometry(sh,{depth:.05,bevelEnabled:true,bevelSize:.012,bevelThickness:.012,bevelSegments:3}),por,[0,.62,0],null,[-Math.PI/2,0,0],S);
  const bowl=mesh(new THREE.LatheGeometry([[0,-.15],[.15,-.145],[.24,-.1],[.27,-.02],[.275,.06]].map(p=>new THREE.Vector2(...p)),48),por,[0,.62,.01],null,null,S);bowl.material=por.clone();bowl.material.side=THREE.DoubleSide;
  ellip(M.phys(0x9fd8f0,{roughness:.05,transparent:true,opacity:.55}),[0,.5,.01],[.4,.01,.4],S);
  tube([[0,.68,.22],[0,.92,.22],[0,.965,.15],[0,.94,.08]],.022,chrome,S,30);
  for(const s of [-1,1])mesh(new THREE.CylinderGeometry(.03,.035,.06,20),chrome,[s*.14,.7,.21],null,null,S);
  mesh(new THREE.CylinderGeometry(.06,.07,.2,24),M.phys(0xff8fb5,{roughness:.3,clearcoat:1}),[.5,.77,.14],null,null,S);
  mesh(new THREE.CylinderGeometry(.012,.012,.08,10),chrome,[.5,.9,.14],null,null,S);mesh(new THREE.BoxGeometry(.07,.02,.025),chrome,[.48,.94,.14],null,null,S);
  sink.water=new THREE.Mesh(new THREE.CylinderGeometry(.024,.03,1,16,1,true),new THREE.ShaderMaterial({transparent:true,depthWrite:false,uniforms:{uT:{value:0}},
    vertexShader:`varying vec2 vUv;varying vec3 vN;varying vec3 vV;void main(){vUv=uv;vN=normalize(normalMatrix*normal);vec4 mv=modelViewMatrix*vec4(position,1.);vV=normalize(-mv.xyz);gl_Position=projectionMatrix*mv;}`,
    fragmentShader:`uniform float uT;varying vec2 vUv;varying vec3 vN;varying vec3 vV;void main(){float f=pow(1.-abs(dot(vN,vV)),1.5);float s=.5+.5*sin(vUv.y*60.+uT*40.+vUv.x*6.28*2.);gl_FragColor=vec4(mix(vec3(.6,.85,1.),vec3(1.),f*.7+s*.2),.35+.45*f);}`}));
  S.add(sink.water);
}
// 비누 거품 / 방울
const foamMat=M.phys(0xffffff,{roughness:.55,sheen:1,sheenColor:new THREE.Color(0xe0f0ff)});
const foam=new THREE.InstancedMesh(new THREE.SphereGeometry(1,16,12),foamMat,90);foam.castShadow=false;scene.add(foam);
const bubbleMat=M.phys(0xffffff,{roughness:0,transparent:true,opacity:.28,iridescence:1,iridescenceIOR:1.3,clearcoat:1,depthWrite:false});
const bubbles=new THREE.InstancedMesh(new THREE.SphereGeometry(1,32,20),bubbleMat,40);scene.add(bubbles);
const bigBubble=new THREE.Mesh(new THREE.SphereGeometry(1,48,32),bubbleMat);scene.add(bigBubble);
const FOAM=(()=>{const R=rng(17);return Array.from({length:90},(_,i)=>({h:i%2,d:new V3(R()-.5,R()-.3,R()-.5).normalize(),r:.025+R()*.04,o:R()}));})();
const BUB=(()=>{const R=rng(19);return Array.from({length:40},()=>({x:(R()-.5)*.9,z:(R()-.5)*.4,r:.03+R()*.06,d:R()*1.6,sp:.25+R()*.35,w:R()*6}));})();

/* ===================== 캐릭터 생성 ===================== */
const gumi=buildGumi(), pang=buildPangpang(), ggul=buildGgulggul(), germ=buildGerm();
scene.add(gumi.root,pang.root,ggul.root,germ.root);
const cookie=buildCookie();scene.add(cookie);
const minis=[];for(let i=0;i<6;i++){const m=buildGerm({mini:true});m.root.scale.setScalar(.13);scene.add(m.root);minis.push(m);}
const MINI_OFF=[[-.05,.06,.07],[.06,.03,.07],[0,-.07,.06],[.05,.07,.06],[-.06,.02,.07],[.01,-.07,.07]].map(a=>new V3(...a));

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
  ctx.fillStyle=o.bg||'#fff';ctx.strokeStyle=o.border||'#3b2b33';ctx.lineWidth=6;
  ctx.beginPath();ctx.roundRect(-w/2,-h,w,h,h/2);ctx.moveTo(tail-18,-4);ctx.lineTo(tail+o.tx||tail,26);ctx.lineTo(tail+18,-4);
  ctx.shadowColor='rgba(0,0,0,.2)';ctx.shadowBlur=14;ctx.fill();ctx.shadowColor='transparent';ctx.stroke();
  ctx.fillStyle=o.bg||'#fff';ctx.fillRect(tail-16,-10,32,8);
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

/* ===================== 포즈 헬퍼 ===================== */
function armTo(char,i,a,b){ // 손이 target(월드)을 향하도록 (stretch=true면 팔 길이도 맞춤)
  const stretch=b!==undefined,target=stretch?b:a;
  const pv=char.arms[i];const sh=wpos(pv);const d=target.clone().sub(sh);if(stretch)pv.scale.y=clamp(d.length()/.4,.8,1.3);
  const inv=new THREE.Quaternion();pv.parent.getWorldQuaternion(inv);inv.invert();d.applyQuaternion(inv);aim(pv,d);
}
function armDir(char,i,x,y,z){aim(char.arms[i],new V3(x,y,z));}
function setEyes(char,b){for(const e of char.eyes)e.scale.y=(char===gumi?1.2:1)*(1-b*.9);}
function gumiMouth(kind){gumi.mSmile.visible=false;gumi.mSad.visible=kind==='sad';gumi.mOpen.visible=kind==='open';
  // tube()가 만든 끝 구슬까지 함께 처리
  gumi.head.children.forEach(c=>{if(c.userData.smileCap)c.visible=kind==='smile';});gumi.mSmile.visible=kind==='smile';}
// 웃는 입 끝 구슬 표시
{const caps=gumi.head.children.filter(c=>c.geometry&&c.geometry.type==='SphereGeometry'&&c.geometry.parameters.radius===.009);caps.forEach(c=>c.userData.smileCap=true);}

/* ===================== 타임라인 ===================== */
const T={s2:3.0,s3:6.2,s4:7.8,s5:12.2};
function resetAll(){
  for(const c of [gumi,pang,ggul,germ]){c.root.visible=false;c.root.position.set(0,0,0);c.root.rotation.set(0,0,0);c.root.scale.setScalar(1);c.body.position.set(0,0,0);c.body.rotation.set(0,0,0);c.head&&c.head.rotation.set(0,0,0);}
  minis.forEach(m=>m.root.visible=false);cookie.visible=false;foam.visible=false;bubbles.visible=false;bigBubble.visible=false;sink.water.visible=false;
  gumi.mud.forEach(m=>{m.visible=true;m.scale.copy(m.userData.s);});
  for(let i=0;i<2;i++){gumi.arms[i].scale.y=1;armDir(gumi,i,(i?1:-1)*.55,-.83,.08);armDir(pang,i,(i?1:-1)*.45,-.88,.1);armDir(ggul,i,(i?1:-1)*.55,-.8,.15);armDir(germ,i,(i?1:-1)*.7,-.7,.1);}
  gumiMouth('smile');germ.mouth.scale.set(1,1,1);pang.mouth.scale.set(1,1,1);
}
function placeMinis(handIdx,list,t,alive=true){
  const hand=gumi.hands[handIdx];hand.updateWorldMatrix(true,false);
  list.forEach((k)=>{const m=minis[k];const off=MINI_OFF[k].clone();const p=off.applyMatrix4(hand.matrixWorld);m.root.position.copy(p);
    m.root.visible=alive;m.body.rotation.z=Math.sin(t*9+k)*.25;m.body.position.y=Math.abs(Math.sin(t*8+k*1.3))*.15;
    armDir(m,0,-.7,Math.sin(t*12+k)*.6,.2);armDir(m,1,.7,Math.sin(t*12+k+1)*.6,.2);});
}
function setCam(px,py,pz,tx,ty,tz){camera.position.set(px,py,pz);camera.lookAt(tx,ty,tz);camera.updateMatrixWorld();}

function update(t){
  resetAll();
  const ov=[]; // 2D 오버레이 작업 목록
  sink.water.material.uniforms.uT.value=t;
  if(t<T.s2){ /* ---------- 장면1: 신나게 놀고 난 손 ---------- */
    stage.out.visible=true;stage.bath.visible=false;const u=t;
    gumi.root.visible=true;
    const play=u<1.15;
    gumi.body.position.y=play?Math.abs(Math.sin(u*Math.PI*2.4))*.16:0;
    gumi.body.rotation.y=play?Math.sin(u*5)*.15:0;
    const w=seg(u,1.0,1.35);
    for(let i=0;i<2;i++){const s=i?1:-1;
      const up=new V3(s*.65,.72+Math.sin(u*14+i)*.15,.15),front=new V3(-s*.32,.18,.93);armDir(gumi,i,...up.lerp(front,E.inOut(w)).toArray());}
    gumi.head.rotation.x=lerp(0,.32,E.inOut(w));setEyes(gumi,blink(t,.4));
    gumiMouth(u>1.6?'open':'smile');
    const zoom=E.inOut(seg(u,1.15,2.3));
    setCam(0,lerp(1.05,1.05,zoom),lerp(5.6,2.25,zoom),0,lerp(.95,.97,zoom),lerp(0,.3,zoom));
    gumi.root.updateMatrixWorld(true);
    const ks=[0,1,2,3,4,5];
    ks.forEach(k=>{const hi=k<3?0:1;const ap=E.outBack(seg(u,1.35+k*.09,1.6+k*.09));placeMinis(hi,[k],t);minis[k].root.scale.setScalar(.13*ap);minis[k].root.visible=ap>0.01;
      minis[k].root.lookAt(camera.position.x,minis[k].root.position.y,camera.position.z);});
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
    const ache=seg(u,1.95,2.2);
    gumi.root.updateMatrixWorld(true);
    const mouthW=wpos(gumi.head).add(new V3(-.03,-.17,.38));
    if(ache<1){ // 까까 들고 먹기
      const raise=E.inOut(seg(u,.1,.6));const tgt=wpos(gumi.arms[0]).add(new V3(lerp(-.35,.12,raise),lerp(-.25,.15,raise),lerp(.15,.42,raise)));
      armTo(gumi,0,tgt);gumi.root.updateMatrixWorld(true);
      cookie.visible=true;const hp=wpos(gumi.hands[0]);cookie.position.copy(hp).add(new V3(.03,.05,.07));cookie.rotation.set(1.2,0,.3);
    }
    if(ache>0){const tm=wpos(gumi.body).add(new V3(0,.55,.35));
      for(let i=0;i<2;i++)armTo(gumi,i,tm.clone().add(new V3((i?1:-1)*.09,0,0)));
      gumi.body.rotation.z=Math.sin(u*38)*.03*ache;gumi.body.rotation.x=.12*ache;gumi.head.rotation.x=.1*ache;}
    gumiMouth(ache>0?'sad':(u>1.25&&u<1.95?'open':'smile'));setEyes(gumi,ache>0?.55:blink(t,.9));
    gumi.root.updateMatrixWorld(true);
    // 꼬마 까까벌레 3마리 → 입 속으로
    [0,1,2].forEach(k=>{const st=1.3+k*.18,p=seg(u,st,st+.35);if(p>=1)return;placeMinis(0,[k],t);const m=minis[k].root;m.scale.setScalar(.13);
      if(p>0){const a=m.position.clone();m.position.lerpVectors(a,mouthW,E.inOut(p));m.position.y+=Math.sin(p*Math.PI)*.18;m.scale.setScalar(.13*(1-p*.6));}
      m.lookAt(camera.position.x,m.position.y,camera.position.z);});
    [3,4,5].forEach(k=>{placeMinis(1,[k],t);minis[k].root.scale.setScalar(.13);minis[k].root.lookAt(camera.position.x,minis[k].root.position.y,camera.position.z);});
    // 큰 까까벌레 등장
    germ.root.visible=u>.45;const gp=seg(u,.45,1.0);germ.root.scale.setScalar(.55);
    germ.root.position.set(-.55,lerp(3.2,.44,E.outBounce(gp))+(ache>0?Math.abs(Math.sin(u*9))*.12:0),.15);germ.root.rotation.y=.35;
    germ.mouth.scale.set(1,1+.35*Math.abs(Math.sin(u*10)),1);
    armDir(germ,0,-.6,.6+Math.sin(u*12)*.2,.2);armDir(germ,1,.6,ache>0?.7+Math.sin(u*12)*.2:-.6,.2);setEyes(germ,blink(t,1.7));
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
    setCam(0,1.2,lerp(6.6,6.2,u/1.6),0,1.0,0);
    gumi.root.visible=true;gumi.root.position.set(0,0,-.55);gumiMouth(u>.9?'smile':'sad');setEyes(gumi,blink(t,.2));
    gumi.head.rotation.y=Math.sin(u*3)*.15;
    gumi.root.updateMatrixWorld(true);
    [3,4,5].forEach(k=>{placeMinis(1,[k],t);minis[k].root.scale.setScalar(.13);});
    pang.root.visible=true;const pp=seg(u,0,.45);pang.root.scale.setScalar(.82);
    pang.root.position.set(lerp(-2.2,-.62,pp),Math.sin(pp*Math.PI)*.6,.45);pang.root.rotation.y=.25;
    const thump=u>.55?Math.abs(Math.sin((u-.55)*9))*(u<1.2?1:0):0;
    armDir(pang,0,-.3,-.9+thump*.6,.3);armDir(pang,1,.5,.6+Math.sin(u*12)*.25,.2);
    pang.tail.rotation.z=Math.sin(u*6)*.15;setEyes(pang,blink(t,.8));
    ggul.root.visible=true;const fp=seg(u,.12,.55);ggul.root.scale.setScalar(.82);
    ggul.root.position.set(lerp(2.2,.62,fp),Math.sin(fp*Math.PI)*.7,.45);ggul.root.rotation.y=-.25;
    armDir(ggul,0,-.4,.4+Math.sin(u*11)*.25,.5);armDir(ggul,1,.5,.6+Math.sin(u*12+1)*.25,.2);setEyes(ggul,blink(t,1.4));
    germ.root.visible=true;germ.root.scale.setScalar(.45);germ.root.position.set(-.38+Math.sin(u*30)*.01,.36,-1.0);
    for(const b of germ.brows)b.position.y=.38;germ.mouth.scale.set(.6,.6,1);armDir(germ,0,-.6,.8,.1);armDir(germ,1,.6,.8,.1);
    ov.push(c=>{const a=scr(wpos(pang.head).add(new V3(0,.5,0)));speech(c,a[0]+40,a[1]-10,'잠깐!',seg(u,.45,.7),{size:60,tail:-30});
      const b=scr(wpos(ggul.head).add(new V3(0,.55,0)));speech(c,b[0]-60,b[1]-10,'손부터 씻자!',seg(u,.7,.95),{size:52,tail:50});
      popText(c,'까까벌레를 없애려면?',W/2,215,90,seg(u,.15,.45));popText(c,'손 씻기!',W/2,350,130,seg(u,.95,1.2),{colors:['#3aa8e8','#4cc36b','#3aa8e8','#ff9f43']});
      const g=scr(wpos(germ.body).add(new V3(.1,.3,0)));popText(c,'헉!',g[0]+30,g[1]-20,56,seg(u,1.0,1.2),{fill:'#7b4fc8'});});
  }
  else if(t<T.s5){ /* ---------- 장면4: 손 씻기 4단계 ---------- */
    stage.out.visible=false;stage.bath.visible=true;const u=t-T.s4;
    setCam(-.62+Math.sin(u*.4)*.06,1.8,2.4,-.04,.84,.25);
    gumi.root.visible=true;gumi.root.position.set(0,0,-.14);gumiMouth(u>.6?'smile':'smile');setEyes(gumi,blink(t,1.1));
    gumi.head.rotation.x=.35;
    const soap=seg(u,1.0,1.6)*(1-seg(u,3.4,3.9));const rub=u>1.0&&u<3.5;const ww=u<1.1||u>3.3;
    sink.water.visible=ww;sink.water.scale.set(1,.28,1);sink.water.position.set(0,.79,.08);
    gumi.root.updateMatrixWorld(true);
    const C=new V3(0,.79,.43);const sp=rub?(u>2.2?16:10):0;
    for(let i=0;i<2;i++){const s=i?1:-1;const ph=t*sp+(i?Math.PI:0);
      armTo(gumi,i,true,C.clone().add(new V3(s*.08+Math.cos(ph)*.04*(rub?1:0),Math.sin(ph)*.03*(rub?1:0)+(ww&&!rub?.02:0),0)));}
    gumi.root.updateMatrixWorld(true);
    const clean=seg(u,3.4,3.8);gumi.mud.forEach(m=>{m.visible=clean<1;m.scale.copy(m.userData.s).multiplyScalar(1-clean);});
    // 거품
    foam.visible=soap>0;if(soap>0){const mt=new THREE.Matrix4();FOAM.forEach((f,k)=>{const hp=wpos(gumi.hands[f.h]);const r=f.r*soap*(1+.15*Math.sin(t*8+k));
      const p=hp.add(f.d.clone().multiplyScalar(.075+f.r*.6));mt.compose(p,new THREE.Quaternion(),new V3(r,r,r));foam.setMatrixAt(k,mt);});foam.instanceMatrix.needsUpdate=true;}
    // 날아가는 방울
    bubbles.visible=u>1.2;if(bubbles.visible){const mt=new THREE.Matrix4();BUB.forEach((b,k)=>{const lu=(u-1.2-b.d);const r=lu>0?b.r:0.0001;
      const p=new V3(b.x+Math.sin(lu*2+b.w)*.08,.82+Math.max(0,lu)*b.sp*1.3,.27+b.z);mt.compose(p,new THREE.Quaternion(),new V3(r,r,r));bubbles.setMatrixAt(k,mt);});bubbles.instanceMatrix.needsUpdate=true;}
    // 꼬마 까까벌레: 거품에 갇혀 날아감
    [3,4,5].forEach((k,j)=>{const st=2.1+j*.25,p=seg(u,st,st+1.4);placeMinis(1,[k],t);const m=minis[k].root;m.scale.setScalar(.13);
      if(p>0){m.position.add(new V3((j-1)*.25*p,p*1.1,.1*p));m.rotation.z=p*4;}m.visible=p<1;});
    // 큰 까까벌레: 세면대 위에서 → 큰 방울에 갇혀 둥실
    germ.root.visible=true;germ.root.scale.setScalar(.27);const bp=seg(u,2.6,4.4);
    germ.root.position.set(.24+bp*.06,.67+.22+bp*1.3+Math.sin(u*3)*.02*bp,.5);germ.root.rotation.y=-.4;germ.root.rotation.z=bp*.6;
    germ.mouth.scale.set(bp>0?.7:1,bp>0?1.3:1,1);for(const b of germ.brows)b.position.y=bp>0?.38:.32;
    armDir(germ,0,-.6,bp>0?.8:-.5,.1);armDir(germ,1,.6,bp>0?.8:-.5,.1);setEyes(germ,blink(t,.3));
    bigBubble.visible=bp>0;if(bp>0){bigBubble.position.copy(germ.root.position);bigBubble.scale.setScalar(.25*E.outBack(seg(u,2.6,2.9)));}
    ov.push(c=>{
      const steps=[['① 물로 손을 적셔요',0],['② 비누로 거품 뽀글뽀글',1.0],['③ 손가락 사이사이 싹싹!',2.2],['④ 깨끗한 물로 헹궈요',3.4]];
      const cur=steps.reduce((a,s,i)=>u>=s[1]?i:a,0);
      steps.forEach((s,i)=>{if(i!==cur)return;popText(c,s[0],W/2,230,82,seg(u,s[1],s[1]+.3),{fill:['#2a8fd0','#e25c9a','#7b4fc8','#2f9f5e'][i]});});
      chip(c,W/2,350,'30초 동안!',seg(u,2.35,2.6),'#ff9f43',46);
      // 단계 진행 점
      for(let i=0;i<4;i++){c.fillStyle=i<=cur?'#3aa8e8':'rgba(255,255,255,.85)';c.beginPath();c.arc(W/2+(i-1.5)*60,110,18,0,7);c.fill();c.strokeStyle='rgba(0,0,0,.15)';c.lineWidth=3;c.stroke();}
      if(u>2.2){[3,4,5].forEach((k,j)=>{const m=minis[k].root;if(!m.visible)return;const p=scr(m.position.clone().add(new V3(0,.08,0)));if(j===1)speech(c,p[0],p[1]-20,'으악!',seg(u,2.4,2.6)*(1-seg(u,3.5,3.7)),{size:44,color:'#7b4fc8'});});}
      if(u>2.8){const p=scr(wpos(germ.root).add(new V3(0,.4,0)));speech(c,p[0]-60,p[1]-20,'거품이다~!',seg(u,2.85,3.1),{size:46,color:'#7b4fc8',tail:60});}
      if(u>3.5){const hp=scr(C.clone());sparkles(c,hp[0],hp[1],u-3.5,55,260);}
    });
  }
  else{ /* ---------- 장면5: 반짝반짝! ---------- */
    stage.out.visible=true;stage.bath.visible=false;const u=t-T.s5;
    setCam(0,1.2,lerp(6.0,6.4,u/2.8),0,1.02,0);
    gumi.root.visible=true;gumi.root.position.set(0,0,-.5);gumi.mud.forEach(m=>m.visible=false);
    const j=Math.abs(Math.sin(u*6.5));gumi.body.position.y=j*.14*clamp(u*3);
    for(let i=0;i<2;i++)armDir(gumi,i,(i?1:-1)*.6,.75+Math.sin(u*13+i)*.12,.25);gumiMouth('open');setEyes(gumi,blink(t,.6));
    pang.root.visible=true;pang.root.scale.setScalar(.82);pang.root.position.set(-.62,Math.abs(Math.sin(u*6.5+1))*.12,.45);pang.root.rotation.y=.25;
    armDir(pang,0,-.5,.2+Math.sin(u*10)*.3,.4);armDir(pang,1,.5,.7+Math.sin(u*12)*.2,.2);pang.tail.rotation.z=Math.sin(u*7)*.2;setEyes(pang,blink(t,.1));
    ggul.root.visible=true;ggul.root.scale.setScalar(.82);ggul.root.position.set(.62,Math.abs(Math.sin(u*6.5+2))*.14,.45);ggul.root.rotation.y=-.25;
    armDir(ggul,0,-.5,.6+Math.sin(u*11)*.25,.3);armDir(ggul,1,.5,.6+Math.sin(u*12)*.2,.2);setEyes(ggul,blink(t,2.2));
    germ.root.visible=u<2.0;germ.root.scale.setScalar(.25*(1-seg(u,1.4,2.0)));germ.root.position.set(.75+u*.25,2.25+u*.35,-1.5);bigBubble.visible=germ.root.visible;
    bigBubble.position.copy(germ.root.position);bigBubble.scale.setScalar(.25*(1-seg(u,1.4,2.0)));germ.mouth.scale.set(.6,1,1);
    ov.push(c=>{
      popText(c,'반짝반짝',W/2,200,96,seg(u,.1,.4),{fill:'#2aa0d8',alpha:1-seg(u,.95,1.05)});popText(c,'깨끗한 손!',W/2,325,110,seg(u,.25,.55),{fill:'#2f9f5e',alpha:1-seg(u,.95,1.05)});
      popText(c,'손 씻기 짱!',W/2,250,140,seg(u,1.05,1.35),{colors:RAINBOW,wave:true,t});
      chip(c,W/2,1660,'놀고 나서 · 먹기 전에 꼭!',seg(u,1.5,1.8),'#3aa8e8',52);
      for(let i=0;i<2;i++){const hp=scr(wpos(gumi.hands[i]));sparkles(c,hp[0],hp[1],(u%1.2)-.05,70+i+Math.floor(u/1.2)*3,140);}
      if(germ.root.visible){const p=scr(wpos(germ.root).add(new V3(0,.35,0)));popText(c,'안녕~',p[0],p[1],48,seg(u,.3,.6),{fill:'#7b4fc8',alpha:1-seg(u,1.4,1.8)});}
      if(u>1.05){const R=rng(9);for(let k=0;k<90;k++){const x0=R()*W,dl=R()*1.2,sp=420+R()*420,uu=u-1.05-dl;if(uu<0)continue;const yy=-40+uu*sp;if(yy>H)continue;
        c.save();c.translate(x0+Math.sin(uu*3+k)*40,yy);c.rotate(uu*5+k);c.fillStyle=RAINBOW[k%6];c.fillRect(-10,-6,20,12*Math.abs(Math.cos(uu*6+k)));c.restore();}}
    });
  }
  return ov;
}

/* 장면 전환: 흰 방울 와이프 */
function transitions(ctx,t){for(const T0 of [T.s2,T.s3,T.s4,T.s5]){const p=seg(t,T0-.22,T0+.22);if(p<=0||p>=1)continue;
  const a=Math.sin(p*Math.PI);const R=rng(Math.round(T0*10));ctx.save();ctx.fillStyle='rgba(255,255,255,.96)';
  for(let i=0;i<26;i++){const x=R()*W,y=R()*H,r=(180+R()*260)*a;ctx.beginPath();ctx.arc(x,y,r,0,7);ctx.fill();}
  ctx.globalAlpha=a*a;ctx.fillRect(0,0,W,H);ctx.restore();}}

function render(t){
  const ov=update(t);
  renderer.render(scene,camera);
  g2.setTransform(1,0,0,1,0,0);g2.clearRect(0,0,W,H);g2.drawImage(glc,0,0);
  for(const f of ov)f(g2);
  transitions(g2,t);
}

window.renderFrame=render;
(async()=>{
  await Promise.all([document.fonts.load('800 100px NSR'),document.fonts.load('700 100px NSR')]);
  render(0);window.READY=true;
  const qs=new URLSearchParams(location.search);
  if(qs.has('capture')){document.body.classList.add('capture');return;}
  if(qs.has('t')){render(parseFloat(qs.get('t')));return;}
  const t0=performance.now();const loop=()=>{render(((performance.now()-t0)/1000)%DUR);requestAnimationFrame(loop);};loop();
})();
