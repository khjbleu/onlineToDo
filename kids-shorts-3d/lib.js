// 공통: 렌더러 · 카메라 · 조명 · 재질 · 털 셰이더 · 관절(손가락/발가락) · 절차적 텍스처
import * as THREE from 'three';
import { RoomEnvironment } from 'three/addons/environments/RoomEnvironment.js';

export const W = 1080, H = 1920, SS = 2;            // SS: 슈퍼샘플링 배율 (가로세로 2배 = 픽셀 4배)
export const V3 = THREE.Vector3;

/* ---------------- 수학 유틸 ---------------- */
export function rng(a){return function(){a|=0;a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296;}}
export const clamp=(v,a=0,b=1)=>Math.max(a,Math.min(b,v));
export const lerp=(a,b,t)=>a+(b-a)*t;
export const seg=(t,a,b)=>clamp((t-a)/(b-a));
export const smooth=(e0,e1,x)=>{const t=clamp((x-e0)/(e1-e0));return t*t*(3-2*t);};
export const mixc=(a,b,t)=>[a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t,a[2]+(b[2]-a[2])*t];
export const E={
  outBack:t=>{const c1=1.9,c3=c1+1;return 1+c3*Math.pow(t-1,3)+c1*Math.pow(t-1,2);},
  outCubic:t=>1-Math.pow(1-t,3), inCubic:t=>t*t*t,
  inOut:t=>t<.5?4*t*t*t:1-Math.pow(-2*t+2,3)/2,
  outBounce:t=>{const n=7.5625,d=2.75;if(t<1/d)return n*t*t;if(t<2/d)return n*(t-=1.5/d)*t+.75;if(t<2.5/d)return n*(t-=2.25/d)*t+.9375;return n*(t-=2.625/d)*t+.984375;},
};
export function blink(t,off){const p=((t+off)%3.3);return p<.16?Math.sin(p/.16*Math.PI):0;}
export function canvas(w,h){const c=document.createElement('canvas');c.width=w;c.height=h;return c;}
export function tex(c,rep,color=true){const t=new THREE.CanvasTexture(c);if(color)t.colorSpace=THREE.SRGBColorSpace;t.anisotropy=8;if(rep){t.wrapS=t.wrapT=THREE.RepeatWrapping;t.repeat.set(rep[0],rep[1]);}return t;}

/* ---------------- 렌더러 / 씬 / 카메라 / 조명 ---------------- */
export const glc=document.createElement('canvas');glc.width=W*SS;glc.height=H*SS;
export const renderer=new THREE.WebGLRenderer({canvas:glc,antialias:true,preserveDrawingBuffer:true});
renderer.setPixelRatio(1);renderer.setSize(W*SS,H*SS,false);
renderer.shadowMap.enabled=true;renderer.shadowMap.type=THREE.PCFSoftShadowMap;
renderer.toneMapping=THREE.ACESFilmicToneMapping;renderer.toneMappingExposure=1.0;
renderer.outputColorSpace=THREE.SRGBColorSpace;
export const scene=new THREE.Scene();
const pmrem=new THREE.PMREMGenerator(renderer);
scene.environment=pmrem.fromScene(new RoomEnvironment(),.04).texture;scene.environmentIntensity=.55;
export const camera=new THREE.PerspectiveCamera(35,W/H,.03,80);camera.position.set(0,1,5);
scene.add(new THREE.HemisphereLight(0xffffff,0xd9c7ae,1.1));
export const key=new THREE.DirectionalLight(0xfff1e0,2.4);key.position.set(2.2,5,4.2);
key.castShadow=true;key.shadow.mapSize.set(4096,4096);
Object.assign(key.shadow.camera,{left:-2.4,right:2.4,top:2.6,bottom:-1.2,near:.5,far:14});
key.shadow.bias=-.0004;key.shadow.normalBias=.015;key.shadow.radius=6;scene.add(key);
const fill=new THREE.DirectionalLight(0xdde6ff,.7);fill.position.set(-4,2,3);scene.add(fill);
const rimL=new THREE.DirectionalLight(0xffffff,1.3);rimL.position.set(-1,3,-5);scene.add(rimL);
export const KEYDIR=key.position.clone().normalize();

/* ---------------- 재질 ---------------- */
export const M={
  std:(color,o={})=>new THREE.MeshStandardMaterial({color,roughness:.6,...o}),
  phys:(color,o={})=>new THREE.MeshPhysicalMaterial({color,roughness:.5,...o}),
};
export const gold=M.phys(0xd8b24a,{metalness:1,roughness:.28});
export const chrome=M.phys(0xffffff,{metalness:1,roughness:.1});
export const glossBlack=M.phys(0x0b0b0c,{roughness:.25,clearcoat:1,clearcoatRoughness:.1});
export const white1=new THREE.MeshBasicMaterial({color:0xffffff});

/* ---------------- 털 셰이더 (셸 텍스처링 + 스키닝 + 윤기) ---------------- */
const furVS=`
#include <common>
#include <skinning_pars_vertex>
uniform float uH,uLen; uniform vec3 uGrav;
varying vec2 vUv; varying vec3 vN; varying vec3 vWP;
void main(){
  vUv=uv;
  vec3 objectNormal=normal;
  vec3 transformed=position+normal*uH*uLen;
  #include <skinbase_vertex>
  #include <skinnormal_vertex>
  #include <skinning_vertex>
  vec4 wp=modelMatrix*vec4(transformed,1.0);
  float sc=length(modelMatrix[0].xyz);
  wp.xyz+=uGrav*uH*uH*uLen*sc;
  vN=normalize(mat3(modelMatrix)*objectNormal);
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
  float len=0.35+0.65*r;
  if(uH>len) discard;
  f+=(vec2(hash(cell+3.1),hash(cell+7.7))-0.5)*0.7*uH;
  if(length(f)>0.68*(1.0-uH/len)+0.05) discard;
  vec3 base=texture2D(uMap,vUv).rgb*uColor;
  vec3 N=normalize(vN); vec3 L=normalize(uL); vec3 V=normalize(uCam-vWP);
  float dif=max(dot(N,L),0.0);
  float rim=pow(1.0-max(dot(N,V),0.0),2.5);
  float ao=mix(0.4,1.0,uH/len);
  float clump=hash(floor(q/5.0)+11.0);
  vec3 col=base*(0.62+0.28*N.y+1.3*dif)*ao;
  col*=0.88+0.22*clump;
  col+=base*rim*0.55*uH;
  vec3 Hh=normalize(L+V);
  col+=vec3(1.0,0.97,0.92)*pow(max(dot(N,Hh),0.0),28.0)*0.22*uH*uH;
  col*=0.9+0.2*hash(cell+1.3);
  gl_FragColor=vec4(col,1.0);
  #include <tonemapping_fragment>
  #include <colorspace_fragment>
}`;
const WHITE_TEX=new THREE.DataTexture(new Uint8Array([255,255,255,255]),1,1);WHITE_TEX.needsUpdate=true;
/** 털 덩어리. o.skeleton 이 있으면 SkinnedMesh 로 만들어 뼈대를 따라 휜다. */
export function fur(geo,o){
  const grp=new THREE.Group();
  const col=new THREE.Color(o.color??0xffffff);
  const baseMat=new THREE.MeshStandardMaterial({color:col.clone().multiplyScalar(.5),map:o.map||null,roughness:1});
  const Make=o.skeleton?THREE.SkinnedMesh:THREE.Mesh;
  const base=new Make(geo,baseMat);base.castShadow=true;base.receiveShadow=true;grp.add(base);
  if(o.skeleton){base.add(o.skeleton.bones[0]);base.bind(o.skeleton);base.frustumCulled=false;}
  const layers=o.layers??18,size=o.size??.5,k=o.k??170;
  const den=new THREE.Vector2(Math.max(8,Math.round(2*Math.PI*size*k*(o.aspect??1))),Math.max(4,Math.round(Math.PI*size*k)));
  for(let i=1;i<=layers;i++){
    const m=new THREE.ShaderMaterial({vertexShader:furVS,fragmentShader:furFS,uniforms:{
      uH:{value:i/layers},uLen:{value:o.len??.06},uGrav:{value:new V3(0,o.grav??-.35,0)},
      uMap:{value:o.map||WHITE_TEX},uColor:{value:col},uDen:{value:den},uL:{value:KEYDIR},uCam:{value:camera.position}}});
    const s=new Make(geo,m);
    if(o.skeleton){s.bind(o.skeleton,base.bindMatrix);s.frustumCulled=false;}
    grp.add(s);
  }
  grp.userData.base=base;
  return grp;
}
export function sphereTex(fn,w=256,h=128){
  const c=canvas(w,h),x=c.getContext('2d'),id=x.createImageData(w,h);
  for(let j=0;j<h;j++){const th=(j+.5)/h*Math.PI;for(let i=0;i<w;i++){const ph=(i+.5)/w*Math.PI*2;
    const d=[-Math.cos(ph)*Math.sin(th),Math.cos(th),Math.sin(ph)*Math.sin(th)];const col=fn(d),k=(j*w+i)*4;
    id.data[k]=col[0];id.data[k+1]=col[1];id.data[k+2]=col[2];id.data[k+3]=255;}}
  x.putImageData(id,0,0);return tex(c);
}
export const ndot=(a,b)=>{const l=Math.hypot(...b);return (a[0]*b[0]+a[1]*b[1]+a[2]*b[2])/l;};

/* ---------------- 도형 헬퍼 ---------------- */
export const SPH=new THREE.SphereGeometry(.5,64,48);
export function mesh(geo,mat,p=[0,0,0],s=null,r=null,parent=null){const m=new THREE.Mesh(geo,mat);m.position.set(...p);if(s)(typeof s==='number')?m.scale.setScalar(s):m.scale.set(...s);if(r)m.rotation.set(...r);m.castShadow=true;m.receiveShadow=true;if(parent)parent.add(m);return m;}
export function ellip(mat,p,s,parent,r){return mesh(SPH,mat,p,s,r,parent);} // s = 지름
export function tube(pts,rad,mat,parent,segs=40,caps=true){const c=new THREE.CatmullRomCurve3(pts.map(p=>new V3(...p)));const m=new THREE.Mesh(new THREE.TubeGeometry(c,segs,rad,12,false),mat);m.castShadow=true;if(parent)parent.add(m);
  if(caps)for(const e of [pts[0],pts[pts.length-1]])mesh(new THREE.SphereGeometry(rad,12,8),mat,e,null,null,parent);return m;}
export function zOn(list,x,y){let z=-9;for(const [c,r] of list){const v=1-((x-c[0])/r[0])**2-((y-c[1])/r[1])**2;if(v>0)z=Math.max(z,c[2]+r[2]*Math.sqrt(v));}return z;}
const capCache={};
export function capsule(r,l){const k=r+'_'+l;return capCache[k]||(capCache[k]=new THREE.CapsuleGeometry(r,l,6,16));}

/* ---------------- 눈 + 눈꺼풀 ---------------- */
export function makeEye(r,o){
  const grp=new THREE.Group();
  mesh(new THREE.SphereGeometry(r,48,32),M.phys(o.sclera,{roughness:.12,clearcoat:1,clearcoatRoughness:.04}),[0,0,0],null,null,grp);
  const cap=(a,col,k)=>{const m=mesh(new THREE.SphereGeometry(r*k,48,16,0,Math.PI*2,0,a),M.phys(col,{roughness:.15,clearcoat:1}),[0,0,0],null,[Math.PI/2,0,0],grp);m.castShadow=false;return m;};
  if(o.iris)cap(o.irisA,o.iris,1.004);
  if(o.iris2)cap(o.iris2A,o.iris2,1.006);
  if(o.pupilA)cap(o.pupilA,0x050403,1.008);
  const hl=new THREE.Mesh(new THREE.SphereGeometry(r*.2,16,12),white1);hl.position.set(-r*.32,r*.38,r*.9);grp.add(hl);
  const hl2=new THREE.Mesh(new THREE.SphereGeometry(r*.09,12,8),white1);hl2.position.set(r*.3,-r*.3,r*.95);grp.add(hl2);
  if(o.lid){ // 눈꺼풀: 위쪽 반구 껍질이 앞으로 회전하며 눈을 덮는다
    const pv=new THREE.Group();grp.add(pv);
    mesh(new THREE.SphereGeometry(r*1.06,48,24,0,Math.PI*2,0,Math.PI/2),o.lid,[0,0,0],null,null,pv);
    if(o.lash){const lm=M.phys(0x1a100c,{roughness:.5});const pts=[];
      for(let i=0;i<=12;i++){const a=lerp(-1.25,1.25,i/12);pts.push([Math.sin(a)*r*1.09,-.004,Math.cos(a)*r*1.09]);}
      tube(pts,r*.05,lm,pv,24);
      for(const k of [0,1,2]){const a=1.0+k*.17;const b=[Math.sin(a)*r*1.09*o.lash,0,Math.cos(a)*r*1.09];
        tube([b,[b[0]*1.18,r*.18,b[2]*1.08],[b[0]*1.32,r*.3,b[2]*.98]],r*.035,lm,pv,8);}}
    grp.userData.lid=pv;
  }
  return grp;
}
export function setLid(eye,closed){const pv=eye.userData.lid;if(pv)pv.rotation.x=lerp(-1.0,1.66,clamp(closed));}

const blushTex=(()=>{const c=canvas(128,128),x=c.getContext('2d'),gr=x.createRadialGradient(64,64,0,64,64,64);gr.addColorStop(0,'rgba(255,120,130,.7)');gr.addColorStop(1,'rgba(255,120,130,0)');x.fillStyle=gr;x.fillRect(0,0,128,128);return tex(c);})();
export function blush(parent,p,r,center){const m=new THREE.Mesh(new THREE.CircleGeometry(r,24),new THREE.MeshBasicMaterial({map:blushTex,transparent:true,depthWrite:false}));m.position.set(...p);
  const n=new V3(...p).sub(new V3(...center)).normalize();m.lookAt(m.position.clone().add(n));parent.add(m);return m;}
export const DOWN=new V3(0,-1,0);
export function aim(obj,dir){obj.quaternion.setFromUnitVectors(DOWN,dir.clone().normalize());}

/* ---------------- 관절 체인 (손가락 · 발가락) ----------------
   각 관절은 Group 이고, 마디는 로컬 -y 방향(axis='y') 또는 +z 방향(axis='z')으로 뻗는다.
   curl(체인, 0~1) 로 손바닥(+z) 쪽 / 아래쪽으로 굽힌다. */
export function chain(parent,base,rot,segs,mat,o={}){
  const joints=[];let p=parent;const ax=o.axis||'y';
  segs.forEach((s,i)=>{
    const j=new THREE.Group();
    if(i===0){j.position.set(...base);j.rotation.set(...(rot||[0,0,0]));}
    else ax==='y'?j.position.set(0,-segs[i-1][0],0):j.position.set(0,0,segs[i-1][0]);
    j.userData.r0=j.rotation.clone();p.add(j);
    const m=o.fur?fur(capsule(s[1],s[0]),{color:o.fur,len:o.furLen??.012,layers:o.layers??8,size:s[1]*2,k:o.k??400}):new THREE.Mesh(capsule(s[1],s[0]),mat);
    if(!o.fur){m.castShadow=true;m.receiveShadow=true;}
    if(ax==='y')m.position.y=-s[0]/2;else{m.rotation.x=Math.PI/2;m.position.z=s[0]/2;}
    j.add(m);joints.push(j);p=j;
  });
  if(o.tip){const last=segs[segs.length-1];const tp=ax==='y'?[0,-last[0]-last[1]*.4,o.tipZ??0]:[0,o.tipZ??0,last[0]+last[1]*.4];ellip(o.tipMat||mat,tp,o.tip,p);}
  return joints;
}
export function curl(ch,c,angles=[1.15,1.35,1.0],ax='y'){
  ch.forEach((j,i)=>{const a=(angles[i]??angles[angles.length-1])*c;
    if(ax==='y'){j.rotation.x=j.userData.r0.x-a;}else{j.rotation.x=j.userData.r0.x+a;}});
}

/* ---------------- 절차적 텍스처 ---------------- */
// 천 주름 노멀맵 (u 방향으로 주기적인 세로 주름)
export function foldNormal(seed=1,fr=[6,11,17],amp=1.2,size=256){
  const R=rng(seed),c=canvas(size,size),x=c.getContext('2d'),id=x.createImageData(size,size);
  const waves=fr.map(f=>({f,ph:R()*6.28,w:R()*3+1,wp:R()*6.28,a:.5+R()*.5}));
  const h=(u,v)=>waves.reduce((s,w)=>s+w.a/w.f*Math.sin(2*Math.PI*(w.f*u+.04*Math.sin(2*Math.PI*w.w*v+w.wp))+w.ph),0);
  const e=1/size;
  for(let j=0;j<size;j++)for(let i=0;i<size;i++){const u=i/size,v=j/size;
    const dx=(h(u+e,v)-h(u-e,v))/(2*e)*amp*.02,dy=(h(u,v+e)-h(u,v-e))/(2*e)*amp*.02;
    const n=new V3(-dx,-dy,1).normalize(),k=(j*size+i)*4;
    id.data[k]=(n.x*.5+.5)*255;id.data[k+1]=(n.y*.5+.5)*255;id.data[k+2]=(n.z*.5+.5)*255;id.data[k+3]=255;}
  x.putImageData(id,0,0);const t=tex(c,null,false);t.wrapS=t.wrapT=THREE.RepeatWrapping;return t;
}
// 머리카락 결 노멀맵 (가는 세로 결)
export function strandNormal(seed=3,size=512){
  const R=rng(seed),c=canvas(size,64),x=c.getContext('2d'),id=x.createImageData(size,64);
  const fr=Array.from({length:14},()=>({f:Math.round(30+R()*220),ph:R()*6.28,a:.3+R()*.7}));
  for(let i=0;i<size;i++){const u=i/size;let d=0;for(const w of fr)d+=w.a*Math.cos(2*Math.PI*w.f*u+w.ph);d*=.11;
    const n=new V3(-d,0,1).normalize();for(let j=0;j<64;j++){const k=(j*size+i)*4;id.data[k]=(n.x*.5+.5)*255;id.data[k+1]=128;id.data[k+2]=(n.z*.5+.5)*255;id.data[k+3]=255;}}
  x.putImageData(id,0,0);const t=tex(c,null,false);t.wrapS=t.wrapT=THREE.RepeatWrapping;return t;
}
