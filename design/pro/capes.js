// --- Gemusterte Umhänge (Dezember 2026) ---
// Wird von build.py in die Szene eingesetzt und von tools/render_cape_swatches.js für die Kacheln im Schrank benutzt.
// Oben im Bild = an den Schultern, unten = Saum. Feste Zufallszahlen, damit das Muster immer gleich aussieht.
var CAPE_MUSTER=(function(){
function rnd(seed){let x=seed>>>0;return function(){x=(x*1664525+1013904223)>>>0;return x/4294967296;};}
function star(g,x,y,r,rot,n){n=n||5;g.beginPath();for(let i=0;i<n*2;i++){const a=rot+i*Math.PI/n,rr=i%2?r*.45:r;g.lineTo(x+Math.sin(a)*rr,y-Math.cos(a)*rr);}g.closePath();}
function heart(g,x,y,s,rot){g.save();g.translate(x,y);g.rotate(rot);g.scale(s,s);g.beginPath();g.moveTo(0,.35);
  g.bezierCurveTo(-.15,.2,-.55,0,-.5,-.3);g.bezierCurveTo(-.45,-.6,-.08,-.62,0,-.32);g.bezierCurveTo(.08,-.62,.45,-.6,.5,-.3);
  g.bezierCurveTo(.55,0,.15,.2,0,.35);g.closePath();g.restore();}
function blob(g,x,y,r,rand){const n=9,pts=[];for(let i=0;i<n;i++){const a=i/n*Math.PI*2;const k=r*(.6+rand()*.6);pts.push([x+Math.cos(a)*k*1.3,y+Math.sin(a)*k]);}
  g.beginPath();for(let i=0;i<n;i++){const p=pts[i],q=pts[(i+1)%n];const mx=(p[0]+q[0])/2,my=(p[1]+q[1])/2;if(i===0)g.moveTo(mx,my);else g.quadraticCurveTo(p[0],p[1],mx,my);}
  const p=pts[0],q=pts[1];g.quadraticCurveTo(p[0],p[1],(p[0]+q[0])/2,(p[1]+q[1])/2);g.closePath();}
const D={
  regenbogen(g,W,H){const c=['#ff3b30','#ff8a00','#ffd60a','#34c759','#1fb6ff','#2f6bff','#9b5bff'];const b=H/c.length;g.fillStyle=c[0];g.fillRect(0,0,W,H/2);g.fillStyle=c[c.length-1];g.fillRect(0,H/2,W,H/2);
    c.forEach((col,i)=>{g.fillStyle=col;g.beginPath();g.moveTo(0,i*b-4);for(let x=0;x<=W;x+=8)g.lineTo(x,i*b-4+Math.sin(x/W*Math.PI*2)*10);
      for(let x=W;x>=0;x-=8)g.lineTo(x,(i+1)*b+4+Math.sin(x/W*Math.PI*2)*10);g.closePath();g.fill();});
    g.fillStyle='rgba(255,255,255,.18)';for(let i=0;i<c.length;i++)g.fillRect(0,i*b+b*.12,W,b*.14);},
  sterne(g,W,H){const r=rnd(7);const gr=g.createLinearGradient(0,0,0,H);gr.addColorStop(0,'#1d2a78');gr.addColorStop(1,'#2f4fd8');g.fillStyle=gr;g.fillRect(0,0,W,H);
    g.fillStyle='rgba(255,255,255,.8)';for(let i=0;i<70;i++){g.beginPath();g.arc(r()*W,r()*H,1+r()*1.6,0,7);g.fill();}
    for(let j=0;j<7;j++)for(let i=0;i<4;i++){const x=(i+.5+(j%2)*.5)*W/4+(r()-.5)*14,y=(j+.5)*H/7+(r()-.5)*14;
      star(g,x,y,15+r()*7,r()*1.2);g.fillStyle=r()<.25?'#ffffff':'#ffd23f';g.fill();g.lineWidth=2.5;g.strokeStyle='#e0a400';g.stroke();}},
  streifen(g,W,H){const c=['#ff3d7f','#ffd23f','#3ee0b0','#9b5bff','#2f6bff','#ff8a00'];const s=34;g.save();g.translate(W/2,H/2);g.rotate(-Math.PI/5);
    for(let i=-30;i<30;i++){g.fillStyle=c[((i%c.length)+c.length)%c.length];g.fillRect(i*s,-H,s,H*2);g.fillStyle='rgba(255,255,255,.85)';g.fillRect(i*s+s-6,-H,6,H*2);}g.restore();},
  punkte(g,W,H){g.fillStyle='#e8322b';g.fillRect(0,0,W,H);const s=W/4;
    for(let j=-1;j<H/s*1.15+1;j++)for(let i=-1;i<5;i++){const x=(i+(j%2?.5:0))*s+s/2,y=j*s*.87+s/2;g.beginPath();g.arc(x,y,s*.27,0,7);g.fillStyle='#ffffff';g.fill();}},
  herzen(g,W,H){const r=rnd(11);g.fillStyle='#ffb3d6';g.fillRect(0,0,W,H);const s=W/3.6;
    for(let j=-1;j<H/s+1;j++)for(let i=-1;i<5;i++){const x=(i+(j%2?.5:0))*s+(r()-.5)*10,y=(j+.5)*s+(r()-.5)*10;
      heart(g,x,y,s*(.62+r()*.15),(r()-.5)*.7);g.fillStyle=['#ff2f6d','#ff2f6d','#ffffff','#c9184a'][Math.floor(r()*4)];g.fill();}},
  tarnmuster(g,W,H){const r=rnd(5);g.fillStyle='#7a8b4a';g.fillRect(0,0,W,H);
    ['#4e5f2c','#a38a5a','#2f3a1d','#5d7a3a'].forEach(col=>{g.fillStyle=col;for(let i=0;i<16;i++){blob(g,r()*W*1.2-W*.1,r()*H*1.1-H*.05,18+r()*26,r);g.fill();}});},
  galaxie(g,W,H){const r=rnd(3);g.fillStyle='#120a2e';g.fillRect(0,0,W,H);
    [['#9b5bff',.3,.25],['#ff3d7f',.75,.45],['#1fb6ff',.35,.7],['#3ee0b0',.7,.9],['#9b5bff',.5,.5]].forEach(([c,x,y])=>{
      const gr=g.createRadialGradient(x*W,y*H,0,x*W,y*H,W*.65);gr.addColorStop(0,c);gr.addColorStop(1,'rgba(0,0,0,0)');g.globalAlpha=.95;g.fillStyle=gr;g.fillRect(0,0,W,H);});
    g.globalAlpha=1;for(let i=0;i<220;i++){const a=r();g.fillStyle='rgba(255,255,255,'+(.4+a*.6)+')';g.beginPath();g.arc(r()*W,r()*H,.6+a*1.6,0,7);g.fill();}
    for(let i=0;i<9;i++){star(g,r()*W,r()*H,5+r()*5,0,4);g.fillStyle='#ffffff';g.fill();}},
  blumen(g,W,H){const r=rnd(9);g.fillStyle='#4cd9a0';g.fillRect(0,0,W,H);const s=W/3;
    const cols=['#ff3d7f','#ffd23f','#ffffff','#9b5bff','#ff8a00','#2f6bff'];
    for(let j=-1;j<H/s+1;j++)for(let i=-1;i<4;i++){const x=(i+(j%2?.5:0))*s+s/2+(r()-.5)*16,y=(j+.5)*s+(r()-.5)*16,R=s*(.26+r()*.08),c=cols[Math.floor(r()*cols.length)];
      g.fillStyle=c;for(let k=0;k<6;k++){const a=k/6*Math.PI*2+r();g.beginPath();g.ellipse(x+Math.cos(a)*R*.62,y+Math.sin(a)*R*.62,R*.45,R*.3,a,0,7);g.fill();}
      g.beginPath();g.arc(x,y,R*.32,0,7);g.fillStyle=c==='#ffd23f'?'#ff8a00':'#ffd23f';g.fill();
      g.fillStyle='rgba(255,255,255,.55)';g.beginPath();g.arc(x+s*.45,y+s*.3,3,0,7);g.fill();}},
  karo(g,W,H){const c=['#ff3d7f','#ffd23f','#3ee0b0','#2f6bff','#9b5bff','#ff8a00'];const s=W/5;
    for(let j=0;j<H/s+1;j++)for(let i=0;i<5;i++){g.fillStyle=(i+j)%2?'#ffffff':c[(i+j*2)%c.length];g.fillRect(i*s,j*s,s,s);}},
  tiger(g,W,H){const r=rnd(13);const gr=g.createLinearGradient(0,0,W,0);gr.addColorStop(0,'#ff8a00');gr.addColorStop(.5,'#ffa733');gr.addColorStop(1,'#ff8a00');g.fillStyle=gr;g.fillRect(0,0,W,H);
    // Tigerstreifen: von beiden Seiten schräg nach innen, spitz auslaufend, dazu ein paar kurze in der Mitte
    g.fillStyle='#1b1b22';for(let j=0;j<9;j++){const y=(j+.2+r()*.5)*H/9;for(const side of[-1,1]){const x0=side<0?-6:W+6,len=W*(.32+r()*.18),dy=12+r()*14,th=13+r()*6;
      g.beginPath();g.moveTo(x0,y-th);g.bezierCurveTo(x0-side*len*.5,y-th*.6+dy*.4,x0-side*len*.8,y+dy*.7,x0-side*len,y+dy);
      g.bezierCurveTo(x0-side*len*.75,y+dy*.6+th*.5,x0-side*len*.45,y+th*.9,x0,y+th);g.closePath();g.fill();}
      if(j%2){const cx=W*(.4+r()*.2),cy=y+H/18;g.beginPath();g.ellipse(cx,cy,W*.09,7,(r()-.5)*.6,0,7);g.fill();}}},
  flammen(g,W,H){const r=rnd(17);g.fillStyle='#1b1b22';g.fillRect(0,0,W,H);
    // drei Lagen Flammenzungen von unten nach oben: rot, orange, gelb
    [['#e8322b',.18],['#ff8a00',.38],['#ffd23f',.6]].forEach(([c,lv])=>{const n=5,w=W/n;g.fillStyle=c;g.beginPath();g.moveTo(-w,H);
      for(let i=-1;i<=n;i++){const x=i*w,tip=H*lv+r()*H*.12,val=H*lv+H*.2+r()*H*.08,ph=(lv*7)%1*w;
        g.lineTo(x+ph,val);g.bezierCurveTo(x+ph+w*.35,val-H*.08,x+ph+w*.1,tip+H*.08,x+ph+w*.55,tip);g.bezierCurveTo(x+ph+w*.6,tip+H*.1,x+ph+w*.95,val-H*.06,x+ph+w,val);}
      g.lineTo(W+w,H);g.closePath();g.fill();});},
  blitze(g,W,H){const r=rnd(19);const gr=g.createLinearGradient(0,0,0,H);gr.addColorStop(0,'#2f6bff');gr.addColorStop(1,'#1d2a78');g.fillStyle=gr;g.fillRect(0,0,W,H);
    for(let j=0;j<5;j++)for(let i=0;i<3;i++){const x=(i+.5+(j%2)*.5)*W/3+(r()-.5)*12,y=(j+.5)*H/5+(r()-.5)*12,s=34+r()*8,flip=r()<.5?-1:1;
      g.save();g.translate(x,y);g.rotate((r()-.5)*.5);g.scale(flip,1);g.beginPath();
      g.moveTo(-.1*s,-1*s);g.lineTo(.45*s,-1*s);g.lineTo(.12*s,-.2*s);g.lineTo(.5*s,-.2*s);g.lineTo(-.25*s,1*s);g.lineTo(0,.1*s);g.lineTo(-.4*s,.1*s);g.closePath();
      g.fillStyle='#ffd23f';g.fill();g.lineWidth=4;g.strokeStyle='#ffffff';g.stroke();g.restore();}},
};
const cache={};
return {keys:Object.keys(D),
  // Muster als Bild (Canvas) holen; gleiches Muster nur einmal malen
  canvas(k,W,H){W=W||256;H=H||512;const id=k+W+'x'+H;if(cache[id])return cache[id];const c=document.createElement('canvas');c.width=W;c.height=H;
    const g=c.getContext('2d');if(D[k])D[k](g,W,H);return cache[id]=c;}};
})();
