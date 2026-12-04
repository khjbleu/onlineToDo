// 캐릭터 모델: 꾸미 · 팡팡 · 꿀꿀 · 까까벌레 + 소품
// 손가락·발가락은 관절 체인(chain), 팡팡 꼬리는 뼈대 7개짜리 SkinnedMesh.
import * as THREE from 'three';
import {V3,M,gold,chrome,glossBlack,fur,sphereTex,ndot,SPH,mesh,ellip,tube,zOn,capsule,makeEye,blush,chain,
  rng,lerp,clamp,smooth,mixc,canvas,tex,foldNormal,strandNormal} from './lib.js';

/* ---------------- 텍스처 ---------------- */
const strawTex=(()=>{const c=canvas(256,256),x=c.getContext('2d');x.fillStyle='#a87a42';x.fillRect(0,0,256,256);
  for(let row=0;row<21;row++)for(let col=-1;col<21;col++){const cx=col*13+(row%2?6.5:0),cy=row*12.8;x.save();x.translate(cx,cy);x.rotate(row%2?.75:-.75);
    x.beginPath();x.ellipse(0,0,8,4,0,0,Math.PI*2);x.fillStyle=row%2?'#ddb57c':'#cfa267';x.fill();x.strokeStyle='rgba(100,62,30,.8)';x.lineWidth=1.3;x.stroke();
    x.strokeStyle='rgba(255,240,200,.35)';x.beginPath();x.moveTo(-5,-1);x.lineTo(5,-1);x.stroke();x.restore();}
  return tex(c,[3,3]);})();
const bambooTex=(()=>{const c=canvas(64,256),x=c.getContext('2d');const gr=x.createLinearGradient(0,0,64,0);gr.addColorStop(0,'#c99a5c');gr.addColorStop(.5,'#e8c690');gr.addColorStop(1,'#c99a5c');x.fillStyle=gr;x.fillRect(0,0,64,256);
  const R=rng(9);for(let i=0;i<40;i++){x.strokeStyle=`rgba(140,95,50,${.1+R()*.2})`;x.lineWidth=1;const xx=R()*64;x.beginPath();x.moveTo(xx,0);x.lineTo(xx+R()*2,256);x.stroke();}return tex(c);})();
const tsukaTex=(()=>{const c=canvas(128,256),x=c.getContext('2d');x.fillStyle='#141414';x.fillRect(0,0,128,256);
  for(let k=0;k<9;k++){const y=14+k*28;for(const cx of [32,96]){x.fillStyle='#caa24a';x.beginPath();x.moveTo(cx,y-12);x.lineTo(cx+16,y);x.lineTo(cx,y+12);x.lineTo(cx-16,y);x.closePath();x.fill();}}
  return tex(c);})();
const frogSkin=(()=>{const c=canvas(512,256),x=c.getContext('2d');x.fillStyle='#5fae46';x.fillRect(0,0,512,256);const R=rng(21);
  for(let i=0;i<700;i++){const r=1+R()*3.5;x.fillStyle=R()<.6?`rgba(60,120,40,${.25+R()*.3})`:`rgba(170,215,120,${.25+R()*.3})`;x.beginPath();x.arc(R()*512,R()*256,r,0,7);x.fill();}
  return tex(c);})();
const CLOTH_N=foldNormal(5,[5,9,14],1.4), PANTS_N=foldNormal(7,[4,8,13],1.6), HAIR_N=strandNormal(3);
HAIR_N.repeat.set(1,1);

/* ===================== 소품 ===================== */
export function bambooStick(len,r){
  const grp=new THREE.Group();const mat=M.phys(0xffffff,{map:bambooTex,roughness:.45,clearcoat:.4});
  mesh(new THREE.CylinderGeometry(r,r,len,24),mat,[0,0,0],null,null,grp);
  const nodeMat=M.phys(0xb8864a,{roughness:.5});
  for(const f of [-.33,0,.33])mesh(new THREE.TorusGeometry(r*1.02,r*.22,10,28),nodeMat,[0,f*len,0],null,[Math.PI/2,0,0],grp);
  for(const s of [-1,1])ellip(M.phys(0xc9985a,{roughness:.5}),[0,s*len/2,0],[r*2,r*.6,r*2],grp);
  return grp;
}
export function buildKatana(){
  const k=new THREE.Group();
  mesh(new THREE.CylinderGeometry(.034,.03,.78,32),glossBlack,[0,-.2,0],null,null,k);
  ellip(glossBlack,[0,-.59,0],[.06,.06,.06],k);
  mesh(new THREE.CylinderGeometry(.039,.039,.045,32),gold,[0,.2,0],null,null,k);
  mesh(new THREE.CylinderGeometry(.078,.078,.016,40),gold,[0,.23,0],null,null,k);
  mesh(new THREE.CylinderGeometry(.031,.031,.28,32),M.phys(0xffffff,{map:tsukaTex,roughness:.6}),[0,.38,0],null,null,k);
  mesh(new THREE.CylinderGeometry(.034,.032,.035,32),gold,[0,.535,0],null,null,k);
  const red=M.phys(0xa3172a,{roughness:.55,sheen:1,sheenColor:new THREE.Color(0xff7080)});
  for(const y of [.06,.1])mesh(new THREE.TorusGeometry(.037,.009,10,28),red,[0,y,0],null,[Math.PI/2,0,0],k);
  mesh(new THREE.TorusGeometry(.028,.008,10,24),red,[-.058,.11,0],[1,1.5,1],[0,0,.5],k);
  mesh(new THREE.TorusGeometry(.028,.008,10,24),red,[-.058,.045,0],[1,1.5,1],[0,0,-.5],k);
  return k;
}
export function buildBrush(){
  const b=new THREE.Group();
  const stick=bambooStick(.5,.022);stick.position.y=.2;b.add(stick);
  mesh(new THREE.LatheGeometry([[0,0],[.03,0],[.034,.02],[.03,.08],[.024,.1],[0,.1]].map(p=>new THREE.Vector2(...p)),32),chrome,[0,-.13,0],null,null,b);
  const pts=[];for(let i=0;i<=24;i++){const t=i/24;pts.push(new THREE.Vector2(Math.sin(Math.pow(t,.8)*Math.PI)*.045*(1-t*.15)+.0001,-t*.2));}
  const geo=new THREE.LatheGeometry(pts,36);const cols=[];const pa=geo.attributes.position;
  for(let i=0;i<pa.count;i++){const t=-pa.getY(i)/.2;const c=t<.55?[.93,.91,.86]:mixc([.93,.91,.86],[.03,.03,.03],smooth(.55,.85,t));cols.push(...c);}
  geo.setAttribute('color',new THREE.Float32BufferAttribute(cols,3));
  mesh(geo,M.phys(0xffffff,{vertexColors:true,roughness:.8,sheen:1}),[0,-.13,0],null,null,b);
  return b;
}
export function buildCookie(){
  const c=new THREE.Group();
  mesh(new THREE.CylinderGeometry(.11,.11,.035,40),M.phys(0xd9a05a,{roughness:.8}),[0,0,0],null,null,c);
  const R=rng(4);for(let i=0;i<7;i++){const a=R()*6.28,d=R()*.08;ellip(M.phys(0x4a2a17,{roughness:.6}),[Math.cos(a)*d,.018,Math.sin(a)*d],[.03,.018,.03],c);}
  return c;
}

/* ===================== 꾸미 (꼬마 닌자 · 80cm) ===================== */
export function buildGumi(){
  const G={root:new THREE.Group()};
  const skin=M.phys(0xf6c7ad,{roughness:.5,sheen:.8,sheenColor:new THREE.Color(0xffa898),sheenRoughness:.4});
  const cloth=M.phys(0x1d1d21,{roughness:.88,sheen:1,sheenRoughness:.5,sheenColor:new THREE.Color(0x5a5a68),normalMap:CLOTH_N,normalScale:new THREE.Vector2(.9,.9)});
  const pantsM=cloth.clone();pantsM.normalMap=PANTS_N;
  const cloth2=M.phys(0x2c2c32,{roughness:.8,sheen:1,sheenColor:new THREE.Color(0x707080),normalMap:CLOTH_N,normalScale:new THREE.Vector2(.5,.5)});
  const hair=M.phys(0x2a1b16,{roughness:.38,clearcoat:.35,clearcoatRoughness:.35,normalMap:HAIR_N,normalScale:new THREE.Vector2(.7,.7),anisotropy:.8,anisotropyRotation:Math.PI/2});
  G.body=new THREE.Group();G.root.add(G.body);const B=G.body;
  // 다리 + 발 (발가락 5개씩)
  G.toes=[];
  for(const s of [-1,1]){mesh(capsule(.125,.22),pantsM,[s*.13,.3,0],null,null,B);
    mesh(new THREE.TorusGeometry(.11,.028,12,32),cloth2,[s*.13,.14,0],null,[Math.PI/2,0,0],B);
    const ft=new THREE.Group();ft.position.set(s*.13,0,.0);B.add(ft);
    ellip(skin,[0,.048,.03],[.2,.1,.27],ft);ellip(skin,[0,.08,-.05],[.13,.07,.12],ft);
    const b=-s;const xs=[.062,.03,.004,-.021,-.043],rs=[.026,.0195,.018,.0165,.015],zs=[.152,.158,.15,.138,.122];
    const toes=xs.map((x,i)=>chain(ft,[b*x,.036,zs[i]-.02],[0,b*(.08-i*.04),0],[[rs[i]*.9,rs[i]]],skin,{axis:'z'}));
    G.toes.push(toes);}
  // 상의
  const prof=[[.405,.4],[.39,.46],[.355,.56],[.34,.66],[.315,.75],[.24,.83],[.13,.875]];
  const jacket=mesh(new THREE.LatheGeometry(prof.map(p=>new THREE.Vector2(...p)),96),cloth,[0,0,0],[1,1,.82],null,B);jacket.material=cloth.clone();jacket.material.side=THREE.DoubleSide;
  const rAt=y=>{for(let i=0;i<prof.length-1;i++){const [r0,y0]=prof[i],[r1,y1]=prof[i+1];if(y>=y0&&y<=y1)return lerp(r0,r1,(y-y0)/(y1-y0));}return .3;};
  const onJ=(x,y,off=.01)=>[x,y,.82*Math.sqrt(Math.max(0,rAt(y)**2-x*x))+off];
  const lap=[];for(let i=0;i<=14;i++){const t=i/14;lap.push(onJ(lerp(-.12,.2,t),lerp(.85,.55,t),.012));}
  tube(lap,.022,cloth2,B);
  tube(lap.map(([x,y])=>onJ(x+.032,y+.01,.026)),.007,M.phys(0x9a1b22,{roughness:.5}),B);
  // 밑단 바느질선
  {const pts=[];for(let i=0;i<=64;i++){const a=i/64*Math.PI*2;pts.push([Math.sin(a)*.4,.425,Math.cos(a)*.4*.82]);}tube(pts,.005,cloth2,B,96,false);}
  // 띠
  mesh(new THREE.TorusGeometry(.35,.036,16,64),cloth2,[0,.55,0],[1,.82,1],[Math.PI/2,0,0],B);
  mesh(new THREE.BoxGeometry(.1,.085,.05),cloth2,[0,.55,.315],null,null,B);
  mesh(new THREE.BoxGeometry(.05,.17,.02),cloth2,[-.035,.45,.3],null,[0,0,.18],B);
  mesh(new THREE.BoxGeometry(.05,.15,.02),cloth2,[.035,.46,.3],null,[0,0,-.12],B);
  // 대나무 자수
  const emb=M.phys(0x56c43a,{roughness:.6,emissive:0x1d4d10});
  for(const [x0,h] of [[.15,.13],[.18,.1]]){const p=onJ(x0,.68,.004);mesh(new THREE.CylinderGeometry(.006,.006,h,8),emb,[p[0],.68+h/2-.05,p[2]],null,null,B);
    for(const yy of [.66,.7])mesh(new THREE.TorusGeometry(.0065,.002,6,12),emb,[p[0],yy,p[2]],null,[Math.PI/2,0,0],B);}
  for(const [x,y,a] of [[.13,.72,.8],[.2,.74,-.8],[.14,.66,1],[.21,.69,-.6],[.12,.76,.6]]){const p=onJ(x,y,.006);ellip(emb,p,[.045,.012,.008],B,[0,0,a]);}
  // 스카프
  mesh(new THREE.TorusGeometry(.16,.085,24,48),cloth2,[0,.87,0],[1,.92,1],[Math.PI/2,0,0],B);
  mesh(new THREE.TorusGeometry(.14,.05,16,40),cloth2,[0,.93,.01],[1,.9,1],[Math.PI/2+.1,0,0],B);
  // 등에 멘 장도
  G.katana=buildKatana();G.katana.position.set(0,.66,-.34);G.katana.rotation.set(-.12,0,.62);B.add(G.katana);
  tube([[-.24,.84,.05],[-.05,.72,.29],[.2,.52,.3]],.012,M.phys(0x3a1a12,{roughness:.6}),B);
  // 팔 + 손 (손가락 4 + 엄지)
  G.arms=[];G.hands=[];G.mud=[];
  const mudM=M.phys(0x6b4a2a,{roughness:.95});const R=rng(31);
  for(const s of [-1,1]){
    const pv=new THREE.Group();pv.position.set(s*.29,.79,0);B.add(pv);
    mesh(capsule(.095,.2),cloth,[0,-.17,0],null,null,pv);
    mesh(new THREE.TorusGeometry(.09,.026,12,32),cloth2,[0,-.32,0],null,[Math.PI/2,0,0],pv);
    const wrist=new THREE.Group();wrist.position.set(0,-.36,0);pv.add(wrist);
    const tw=new THREE.Group();wrist.add(tw);
    ellip(skin,[0,-.012,0],[.1,.06,.085],tw);
    ellip(skin,[0,-.06,0],[.15,.125,.088],tw);
    const specs=[[.044,.12,[.03,.022,.018],.0165],[.015,.04,[.034,.025,.019],.017],[-.015,-.04,[.031,.023,.018],.0165],[-.043,-.13,[.025,.018,.015],.015]];
    const F=specs.map(([x,rz,ls,r])=>chain(tw,[s*x,-.108,.004],[0,0,s*rz],ls.map(l=>[l,r]),skin));
    const th=chain(tw,[s*.058,-.045,.022],[-.45,0,s*.95],[[.028,.019],[.022,.018]],skin);
    for(let k=0;k<6;k++){const host=k<4?tw:F[k-4][1];const a=R()*6.28;
      const p=k<4?[Math.cos(a)*.045,-.06+Math.sin(a)*.035,.043]:[0,-.012,.014];
      const m=ellip(mudM,p,[.032,.024,.012],host);m.userData.s=m.scale.clone();G.mud.push(m);}
    G.arms.push(pv);G.hands.push({wrist,tw,F,th,s});
  }
  // 머리 (통통한 볼로 변형한 구)
  const hd=new THREE.Group();hd.position.set(0,1.22,0);B.add(hd);G.head=hd;
  const bumps=[[[.55,-.42,.72],.04,.12],[[-.55,-.42,.72],.04,.12],[[0,-.8,.6],.018,.1],[[0,.45,.89],-.012,.2]];
  const bumpAt=n=>bumps.reduce((a,[c,h,w])=>a+h*Math.exp(-(1-ndot(n,c))/w*3),0);
  const headSurf=(x,y,z,off=0)=>{const n=new V3(x,y,z).normalize();return n.multiplyScalar(.4+bumpAt(n.toArray())+off).toArray();};
  {const geo=new THREE.SphereGeometry(.4,128,96);const pa=geo.attributes.position;
    for(let i=0;i<pa.count;i++){const v=new V3().fromBufferAttribute(pa,i);const n=v.clone().normalize();v.addScaledVector(n,bumpAt(n.toArray()));pa.setXYZ(i,v.x,v.y,v.z);}
    geo.computeVertexNormals();mesh(geo,skin,[0,0,0],null,null,hd);}
  ellip(hair,[0,.03,-.06],[.79,.85,.85],hd);
  // 귀
  for(const s of [-1,1]){ellip(skin,[s*.402,-.035,-.02],[.075,.13,.06],hd,[0,0,s*.15]);ellip(M.phys(0xe9a88f,{roughness:.6}),[s*.42,-.035,-.005],[.035,.075,.03],hd);}
  // 앞머리: 끝이 뾰족한 머리 캡
  {const geo=new THREE.SphereGeometry(.418,192,48,0,Math.PI*2,0,1);const pa=geo.attributes.position;
    for(let i=0;i<pa.count;i++){const v=new V3().fromBufferAttribute(pa,i);const th=Math.acos(clamp(v.y/.418,-1,1));const ph=Math.atan2(v.z,-v.x);
      let a=ph-Math.PI/2;a=Math.atan2(Math.sin(a),Math.cos(a));
      const te=1.22+.32*smooth(.55,1.5,Math.abs(a))-.1*Math.pow(.5+.5*Math.cos(a*15),3)*(1-smooth(1.2,1.6,Math.abs(a)));
      const nt=th*te,r=.418+.006*Math.sin(th*3);v.set(-Math.cos(ph)*Math.sin(nt)*r,Math.cos(nt)*r,Math.sin(ph)*Math.sin(nt)*r);pa.setXYZ(i,v.x,v.y,v.z);}
    geo.computeVertexNormals();const bm=mesh(geo,hair.clone(),[0,0,0],null,null,hd);bm.material.side=THREE.DoubleSide;}
  // 가르마
  tube([[0,.41,.06],[0,.4,.13],[0,.37,.2]],.004,M.phys(0x6a4c40,{roughness:.6}),hd,10);
  // 양갈래
  for(const s of [-1,1]){const pt=new THREE.Group();pt.position.set(s*.37,.28,-.06);hd.add(pt);
    for(let k=0;k<7;k++){const a=-.95+k*.32;const c=mesh(new THREE.ConeGeometry(.042,.2,16),hair,[0,0,0],null,null,pt);
      const d=new V3(s*Math.cos(a),Math.sin(a)+.25,-.1+(k%2)*.12).normalize();c.quaternion.setFromUnitVectors(new V3(0,1,0),d);c.position.copy(d.clone().multiplyScalar(.08));}
    mesh(new THREE.TorusGeometry(.045,.018,12,28),M.phys(0x8a55c8,{roughness:.35,clearcoat:.6}),[0,0,0],null,[0,Math.PI/2,0],pt);}
  const flower=(p,col)=>{const f=new THREE.Group();f.position.set(...p);f.lookAt(new V3(...p).multiplyScalar(3));hd.add(f);
    const pm=M.phys(col,{roughness:.45,sheen:.6,clearcoat:.3});for(let k=0;k<5;k++){const a=k/5*Math.PI*2;ellip(pm,[Math.cos(a)*.045,Math.sin(a)*.045,0],[.07,.055,.03],f,[0,0,a]);}
    ellip(M.phys(0xf3c533,{roughness:.5}),[0,0,.012],[.04,.04,.03],f);for(let k=0;k<6;k++){const a=k/6*6.28;ellip(M.phys(0xe0a020),[Math.cos(a)*.01,Math.sin(a)*.01,.026],[.008,.008,.008],f);}};
  flower([-.26,.3,.25],0x9b6be0);flower([.26,.3,.25],0xf7f5f0);
  // 얼굴: 눈(눈꺼풀+속눈썹)·볼·코·입
  G.eyes=[];for(const s of [-1,1]){const e=makeEye(.062,{sclera:0x2b1a12,iris:0x6a4028,irisA:.95,iris2:0x3a2418,iris2A:.7,pupilA:.42,lid:skin,lash:s});
    e.position.set(s*.145,-.02,.352);e.scale.set(1,1.2,.65);e.rotation.y=s*.3;hd.add(e);G.eyes.push(e);}
  for(const s of [-1,1])blush(hd,headSurf(s*.55,-.38,.74,.006),.085,[0,0,0]);
  ellip(M.phys(0xf0b498,{roughness:.55}),headSurf(0,-.2,.98,-.012),[.05,.036,.034],hd);
  for(const s of [-1,1])ellip(M.phys(0xd9967c,{roughness:.6}),headSurf(s*.04,-.24,.97,-.004),[.012,.008,.008],hd);
  const lip=M.phys(0xc24a57,{roughness:.35,clearcoat:.4});
  const curve=(fn)=>{const p=[];for(let i=0;i<=14;i++){const x=lerp(-.065,.065,i/14),y=fn(x);p.push(headSurf(x,y,Math.sqrt(Math.max(0,.16-x*x-y*y)),.002));}return p;};
  G.mSmile=new THREE.Group();hd.add(G.mSmile);tube(curve(x=>-.175-.03*(1-(x/.065)**2)),.009,lip,G.mSmile);
  ellip(M.phys(0xf2a7a4,{roughness:.5}),headSurf(0,-.53,.85,-.004),[.05,.02,.015],G.mSmile);
  G.mSad=new THREE.Group();hd.add(G.mSad);tube(curve(x=>-.205+.025*(1-(x/.065)**2)),.009,lip,G.mSad);
  G.mOpen=new THREE.Group();hd.add(G.mOpen);
  ellip(M.phys(0x5a1a24,{roughness:.4}),headSurf(0,-.47,.88,-.03),[.1,.075,.05],G.mOpen);
  ellip(M.phys(0xe9858f,{roughness:.5}),headSurf(0,-.53,.85,-.02),[.06,.03,.02],G.mOpen);
  ellip(M.phys(0xffffff,{roughness:.3}),headSurf(0,-.4,.92,-.022),[.05,.015,.015],G.mOpen);
  return G;
}

/* ===================== 팡팡 (레서판다 · 37cm) ===================== */
function pandaTail(){
  const n=7,L=1.0,segL=L/n;
  const prof=[];for(let i=0;i<=80;i++){const t=i/80;const r=(.125+.045*Math.sin(Math.PI*t)-.04*t)*Math.pow(Math.sin(Math.PI*t),.32);prof.push(new THREE.Vector2(Math.max(r,.0005),t*L));}
  const geo=new THREE.LatheGeometry(prof,40);
  const pa=geo.attributes.position,si=[],sw=[];
  for(let i=0;i<pa.count;i++){const f=pa.getY(i)/segL;let k=Math.floor(f);const w=f-k;
    if(k>=n-1){si.push(n-1,n-1,0,0);sw.push(1,0,0,0);}else{k=Math.max(0,k);si.push(k,k+1,0,0);sw.push(1-w,w,0,0);}}
  geo.setAttribute('skinIndex',new THREE.Uint16BufferAttribute(si,4));geo.setAttribute('skinWeight',new THREE.Float32BufferAttribute(sw,4));
  const bones=[];for(let i=0;i<n;i++){const b=new THREE.Bone();b.position.y=i?segL:0;if(i)bones[i-1].add(b);bones.push(b);}
  bones[0].updateMatrixWorld(true);const skel=new THREE.Skeleton(bones);
  const sc=canvas(8,256),sx=sc.getContext('2d');
  for(let j=0;j<256;j++){const t=1-j/256;const band=Math.floor(t*7.5);const dark=band%2===1||t>.93;
    sx.fillStyle=dark?'#6a2c12':(t<.12?'#c95e1c':'#da6a22');sx.fillRect(0,j,8,1);}
  const stripe=tex(sc);
  const f=fur(geo,{map:stripe,len:.075,layers:22,size:.14,k:170,skeleton:skel,grav:-.12});
  f.userData.bones=bones;f.userData.denFix=true;
  // 세로 방향 털 밀도 보정
  f.children.forEach(c=>{if(c.material.uniforms)c.material.uniforms.uDen.value.y=Math.round(L*170*1.1);});
  return f;
}
function pandaPaw(s){
  const tw=new THREE.Group();const DK=0x5a250e;
  const p=fur(SPH,{color:DK,len:.028,layers:12,size:.09,k:240});p.scale.set(.19,.17,.15);p.position.set(0,-.06,0);tw.add(p);
  ellip(M.phys(0x3a2422,{roughness:.35,clearcoat:.6}),[0,-.065,.07],[.085,.065,.02],tw);
  const F=[-.06,-.02,.02,.06].map((x,i)=>chain(tw,[s*x,-.115,.02],[0,0,-s*x*1.6],[[.032,.03]],null,{fur:DK,furLen:.02,layers:9,k:300}));
  F.forEach(ch=>ellip(M.phys(0x3a2422,{roughness:.35,clearcoat:.6}),[0,-.045,.028],[.034,.03,.012],ch[0]));
  return {tw,F};
}
export function buildPangpang(){
  const P={root:new THREE.Group()};
  const OR=[214,98,30],ORL=[232,140,58],WH=[246,242,236];
  P.body=new THREE.Group();P.root.add(P.body);const B=P.body;
  // 꼬리 (뼈대 7개)
  P.tailRoot=new THREE.Group();P.tailRoot.position.set(.1,.36,-.24);P.tailRoot.rotation.set(-1.25,0,-.35);B.add(P.tailRoot);
  P.tail=pandaTail();P.tailRoot.add(P.tail);P.tailBones=P.tail.userData.bones;
  const bodyTex=sphereTex(d=>d[1]<-.1?mixc(OR,[150,62,22],smooth(-.1,-.6,d[1])):mixc(ORL,OR,smooth(.6,-.1,d[1])));
  const body=fur(SPH,{map:bodyTex,len:.065,layers:22,size:.45,k:170});body.scale.set(.86,.98,.78);body.position.set(0,.63,0);B.add(body);
  // 다리 + 발 (발가락 4개)
  P.toes=[];
  for(const s of [-1,1]){const l=fur(SPH,{color:0x5e2810,len:.045,layers:14,size:.2,k:170});l.scale.set(.36,.4,.38);l.position.set(s*.2,.19,.05);B.add(l);
    const ft=new THREE.Group();ft.position.set(s*.2,0,.1);B.add(ft);
    const fb=fur(SPH,{color:0x52230d,len:.03,layers:12,size:.12,k:220});fb.scale.set(.24,.12,.26);fb.position.set(0,.06,.04);ft.add(fb);
    P.toes.push([-.07,-.024,.024,.07].map(x=>chain(ft,[x,.045,.14],[0,x*1.4,0],[[.03,.03]],null,{axis:'z',fur:0x52230d,furLen:.018,layers:8,k:300})));}
  // 팔 + 앞발
  P.arms=[];P.hands=[];
  for(const s of [-1,1]){const pv=new THREE.Group();pv.position.set(s*.33,.9,.06);B.add(pv);
    const a=fur(capsule(.105,.22),{color:0x63290f,len:.045,layers:14,size:.15,k:170});a.position.y=-.16;pv.add(a);
    const wrist=new THREE.Group();wrist.position.set(0,-.3,.01);pv.add(wrist);const paw=pandaPaw(s);wrist.add(paw.tw);
    P.arms.push(pv);P.hands.push({wrist,tw:paw.tw,F:paw.F,s});}
  // 머리
  const hd=new THREE.Group();hd.position.set(0,1.38,0);B.add(hd);P.head=hd;
  const pts={brow:[[-.36,.42,.83],[.36,.42,.83]],cheek:[[-.66,-.25,.7],[.66,-.25,.7]],muz:[0,-.38,.92]};
  const headTex=sphereTex(d=>{let w=0;
    for(const b of pts.brow)w=Math.max(w,smooth(.975,.988,ndot(d,b)));
    for(const c of pts.cheek)w=Math.max(w,smooth(.88,.92,ndot(d,c)));
    w=Math.max(w,smooth(.9,.94,ndot(d,pts.muz)));
    return mixc(mixc(ORL,OR,smooth(.7,-.4,d[1])),WH,w);},512,256);
  const head=fur(SPH,{map:headTex,len:.07,layers:24,size:.5,k:170});head.scale.set(1.1,.95,.95);hd.add(head);
  for(const s of [-1,1]){const e=fur(SPH,{color:0xf3eee6,len:.055,layers:14,size:.2,k:170});e.scale.set(.36,.42,.15);e.position.set(s*.38,.36,-.05);e.rotation.z=-s*.45;hd.add(e);
    const ei=fur(SPH,{color:0x8a3a14,len:.03,layers:10,size:.12,k:170});ei.scale.set(.2,.26,.08);ei.position.set(s*.37,.34,.02);ei.rotation.z=-s*.45;hd.add(ei);
    const tuft=fur(SPH,{color:0xfaf6f0,len:.05,layers:10,size:.08,k:200});tuft.scale.set(.1,.16,.06);tuft.position.set(s*.37,.3,.06);tuft.rotation.z=-s*.45;hd.add(tuft);}
  const muz=fur(SPH,{color:0xf6f1ea,len:.04,layers:14,size:.2,k:180});muz.scale.set(.42,.3,.28);muz.position.set(0,-.14,.37);hd.add(muz);
  ellip(glossBlack,[0,-.065,.5],[.13,.09,.09],hd);
  for(const s of [-1,1])ellip(M.phys(0x000000,{roughness:.6}),[s*.025,-.075,.545],[.022,.014,.01],hd);
  // 수염
  const wm=M.phys(0xffffff,{roughness:.4});
  for(const s of [-1,1])for(let k=0;k<3;k++){const y=-.1-k*.03;tube([[s*.12,y,.47],[s*.25,y+.01-k*.01,.47],[s*.36,y-.01-k*.03,.42]],.0035,wm,hd,12,false);}
  P.mouth=new THREE.Group();hd.add(P.mouth);
  ellip(M.phys(0x4a161c,{roughness:.4}),[0,-.215,.48],[.15,.1,.05],P.mouth);ellip(M.phys(0xec8d95,{roughness:.5}),[0,-.245,.5],[.09,.045,.03],P.mouth);
  const lidM=M.phys(0x9a4216,{roughness:.8,sheen:1,sheenColor:new THREE.Color(0xffb070)});
  P.eyes=[];for(const s of [-1,1]){const e=makeEye(.085,{sclera:0xf3e9dc,iris:0x7a3d18,irisA:1.15,iris2:0x5a2a10,iris2A:.85,pupilA:.6,lid:lidM});e.position.set(s*.205,.04,.45);e.rotation.y=s*.25;hd.add(e);P.eyes.push(e);}
  // 대나무 지팡이
  P.staff=bambooStick(1.7,.03);P.hands[0].tw.add(P.staff);P.staff.position.set(0,-.08,.035);
  return P;
}

/* ===================== 꿀꿀 (개구리 · 35cm) ===================== */
export function buildGgulggul(){
  const F={root:new THREE.Group()};
  const green=M.phys(0xffffff,{map:frogSkin,roughness:.34,clearcoat:.75,clearcoatRoughness:.22});
  const greenL=M.phys(0x7cc45e,{roughness:.34,clearcoat:.75,clearcoatRoughness:.22});
  const cream=M.phys(0xf1e4ad,{roughness:.4,clearcoat:.5,clearcoatRoughness:.3});
  const pad=M.phys(0xb9dc8a,{roughness:.3,clearcoat:.8});
  F.body=new THREE.Group();F.root.add(F.body);const B=F.body;
  // 다리 + 물갈퀴 발 (발가락 5개)
  F.toes=[];
  for(const s of [-1,1]){mesh(capsule(.11,.12),green,[s*.17,.18,0],null,null,B);
    const ft=new THREE.Group();ft.position.set(s*.2,0,.05);B.add(ft);ellip(green,[0,.035,0],[.2,.07,.2],ft);
    const angs=[-.75,-.38,0,.38,.75].map(a=>a+s*.15);
    const toes=angs.map(a=>chain(ft,[Math.sin(a)*.06,.03,Math.cos(a)*.06],[0,a,0],[[.06,.019],[.05,.017]],green,{axis:'z',tip:[.04,.026,.04],tipMat:pad}));
    for(let i=0;i<4;i++){const a=(angs[i]+angs[i+1])/2;ellip(greenL,[Math.sin(a)*.12,.03,Math.cos(a)*.12],[.06,.012,.1],ft,[0,a,0]);}
    F.toes.push(toes);}
  ellip(green,[0,.55,0],[.84,1.0,.76],B);
  ellip(cream,[0,.52,.1],[.64,.78,.6],B);
  // 가방끈 + 가방
  const leather=M.phys(0x7a4a2a,{roughness:.55,clearcoat:.2});
  tube([[-.3,.92,.12],[-.12,.8,.37],[.12,.62,.4],[.32,.46,.26]],.02,leather,B);
  mesh(new THREE.TorusGeometry(.028,.006,8,20),gold,[-.06,.76,.38],[1,1.3,1],[.2,.6,.9],B);
  const bag=new THREE.Group();bag.position.set(.37,.4,.26);bag.rotation.set(0,.55,.05);B.add(bag);
  mesh(new THREE.BoxGeometry(.22,.18,.08,4,4,4),M.phys(0x80502b,{roughness:.6}),[0,0,0],null,null,bag);
  mesh(new THREE.BoxGeometry(.23,.1,.088),M.phys(0x6a3f20,{roughness:.6}),[0,.045,.003],null,null,bag);
  tube([[-.1,-.005,.048],[0,-.01,.048],[.1,-.005,.048]],.002,M.phys(0xe8c89a),bag,10,false);
  ellip(gold,[0,0,.05],[.03,.03,.02],bag);
  // 팔 + 손 (손가락 4개, 끝에 빨판)
  F.arms=[];F.hands=[];
  for(const s of [-1,1]){const pv=new THREE.Group();pv.position.set(s*.36,.8,0);B.add(pv);
    mesh(capsule(.07,.18),green,[0,-.14,0],null,null,pv);
    const wrist=new THREE.Group();wrist.position.set(0,-.26,0);pv.add(wrist);const tw=new THREE.Group();wrist.add(tw);
    ellip(green,[0,-.035,0],[.12,.09,.07],tw);
    const Fi=[.045,.015,-.015,-.045].map((x,i)=>chain(tw,[s*x,-.07,0],[0,0,s*[.55,.18,-.18,-.55][i]],[[.04,.017],[.034,.016]],green,{tip:[.036,.03,.036],tipMat:pad}));
    F.arms.push(pv);F.hands.push({wrist,tw,F:Fi,s});}
  // 머리
  const hd=new THREE.Group();hd.position.set(0,1.1,0);B.add(hd);F.head=hd;
  ellip(green,[0,0,0],[1.12,.86,.9],hd);
  ellip(cream,[0,-.1,.07],[.9,.55,.78],hd);
  const surf=[[[0,0,0],[.56,.43,.45]],[[0,-.1,.07],[.45,.275,.39]]];
  const mp=[];for(let i=0;i<=24;i++){const x=lerp(-.3,.3,i/24),y=-.02-.06*(1-(x/.3)**2);mp.push([x,y,zOn(surf,x,y)+.004]);}
  tube(mp,.011,M.phys(0x3f7334,{roughness:.4}),hd);
  for(const s of [-1,1])tube([[s*.3,-.02,zOn(surf,s*.3,-.02)+.004],[s*.325,.0,zOn(surf,s*.325,0)+.004]],.009,M.phys(0x3f7334),hd,6);
  for(const s of [-1,1])ellip(M.phys(0x2f5a28),[s*.05,.1,zOn(surf,s*.05,.1)-.004],[.025,.018,.02],hd);
  F.eyes=[];for(const s of [-1,1]){ellip(green,[s*.25,.3,.12],[.4,.4,.38],hd);
    const e=makeEye(.16,{sclera:0xf7f5e6,iris:0x3a4224,irisA:1.0,iris2:0x6b6a30,iris2A:.85,pupilA:.72,lid:greenL});e.position.set(s*.25,.31,.2);e.rotation.y=s*.15;hd.add(e);F.eyes.push(e);}
  // 밀짚모자
  const hat=new THREE.Group();hat.position.set(0,.5,.02);hat.rotation.x=-.24;hd.add(hat);F.hat=hat;
  const sm=M.phys(0xffffff,{map:strawTex,bumpMap:strawTex,bumpScale:3,roughness:.85,side:THREE.DoubleSide});
  mesh(new THREE.CylinderGeometry(.6,.62,.028,96),sm,[0,0,0],null,null,hat);
  mesh(new THREE.TorusGeometry(.61,.018,12,120),sm,[0,0,0],null,[Math.PI/2,0,0],hat);
  mesh(new THREE.SphereGeometry(.5,64,32,0,Math.PI*2,0,Math.PI/2),sm,[0,.01,0],[.7,.62,.7],null,hat);
  mesh(new THREE.CylinderGeometry(.352,.352,.075,64,1,true),M.phys(0x4e3a30,{roughness:.6,side:THREE.DoubleSide}),[0,.05,0],null,null,hat);
  // 붓
  F.brush=buildBrush();F.hands[0].tw.add(F.brush);F.brush.position.set(0,-.07,.035);
  return F;
}

/* ===================== 까까벌레 (보라 세균) ===================== */
export function buildGerm(o={}){
  const Z={root:new THREE.Group()};const mini=!!o.mini;
  const purple=0xa384e6,limb=M.phys(0x3a2342,{roughness:.42,clearcoat:.3});
  Z.body=new THREE.Group();Z.root.add(Z.body);const B=Z.body;
  B.add(fur(SPH,{color:purple,len:mini?.09:.08,layers:mini?8:24,size:.5,k:mini?40:170,grav:-.2}));
  for(const [x,y,rz,len] of [[-.07,.55,.55,.12],[.05,.58,-.15,.18]]){const t=fur(capsule(.045,len),{color:purple,len:.03,layers:mini?4:12,size:.08,k:mini?40:200});t.position.set(x,y,0);t.rotation.z=rz;B.add(t);}
  const lidM=M.phys(0x9a7ed8,{roughness:.8,sheen:1,sheenColor:new THREE.Color(0xd8c8ff)});
  Z.eyes=[];for(const s of [-1,1]){const e=makeEye(.165,{sclera:0xffffff,iris:0x0c0a0e,irisA:.5,lid:lidM});e.position.set(s*.185,.09,.46);e.rotation.y=s*.2;B.add(e);Z.eyes.push(e);}
  Z.brows=[];for(const s of [-1,1])Z.brows.push(mesh(capsule(.018,.1),limb,[s*.19,.32,.5],null,[0,0,Math.PI/2+s*.3],B));
  Z.mouth=new THREE.Group();Z.mouth.position.set(0,-.17,.53);B.add(Z.mouth);
  ellip(M.phys(0x3d1530,{roughness:.4}),[0,0,0],[.36,.22,.12],Z.mouth);
  ellip(M.phys(0xe8737f,{roughness:.5}),[0,-.05,.04],[.18,.07,.05],Z.mouth);
  mesh(new THREE.BoxGeometry(.06,.06,.03),M.phys(0xffffff,{roughness:.3}),[-.03,.07,.045],null,null,Z.mouth);
  for(const s of [-1,1])blush(B,[s*.33,-.08,.42],.1,[0,0,0]);
  Z.arms=[];Z.hands=[];
  for(const s of [-1,1]){const pv=new THREE.Group();pv.position.set(s*.4,-.12,0);B.add(pv);
    mesh(capsule(.024,.3),limb,[0,-.17,0],null,null,pv);
    const wrist=new THREE.Group();wrist.position.set(0,-.33,0);pv.add(wrist);const tw=new THREE.Group();wrist.add(tw);
    ellip(limb,[0,-.02,0],[.075,.07,.06],tw);
    const Fi=mini?[]:[.022,0,-.022].map((x,i)=>chain(tw,[s*x,-.045,0],[0,0,s*(.35-i*.35)],[[.028,.012],[.022,.011]],limb));
    const th=mini?[]:chain(tw,[s*.035,-.02,.02],[-.4,0,s*1.0],[[.022,.012]],limb);
    Z.arms.push(pv);Z.hands.push({wrist,tw,F:Fi,th,s});}
  if(!mini){for(const s of [-1,1]){mesh(capsule(.03,.24),limb,[s*.15,-.6,0],null,null,B);ellip(limb,[s*.17,-.78,.04],[.16,.08,.2],B);
    for(const k of [-1,0,1])ellip(limb,[s*.17+k*.045,-.79,.13],[.05,.045,.05],B);}}
  return Z;
}
