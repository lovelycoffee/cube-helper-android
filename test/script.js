'use strict';
const assert=require('node:assert/strict');
const vm=require('node:vm'), fs=require('node:fs');
const source=fs.readFileSync(__dirname+'/../Cube.js','utf8');
const solver=require('../Cube.js');
const pieces=Array.from('141312232232332241143123344134324413', Number);
assert.deepEqual(solver.best(pieces),[19,20,6,6]);
assert.equal(solver.best(Array(36).fill(2)),null);
assert.equal(solver.best(Array.from({length:36},(_,i)=>(i%6+Math.floor(i/6))%4+1)),null);
const flags=[];
const cross=Array(36).fill(0);
for(const i of [2,8,14,13,12,15,16]) cross[i]=1;
assert.equal(solver.mark(cross,flags),7);
let rng=2;
function rand(){rng=(Math.imul(1664525,rng)+1013904223)>>>0;return rng%17%4+1;}
for(let num=0;num<400;num++) {
    const b=[];
    for(let i=0;i<36;i++){
        let p;
        do p=rand();while((i%6>1 && p===b[i-2] && p===b[i-1])||(i>=12 && p===b[i-6] && p===b[i-12]));
        b.push(p);
    }
    const m=solver.best(b);
    let legal=0;
    for(let i=0;i<36;i++)for(let j=i+1;j<36;j++){
        if(Math.abs(i%6-j%6)+Math.abs(Math.floor(i/6)-Math.floor(j/6))!==1) continue;
        const a=b.slice();
        [a[i],a[j]]=[a[j],a[i]];
        const count=solver.mark(a,flags);
        if(count) {
            legal++;
            if(m && m[0]===i && m[1]===j) assert.equal(count,m[2]);
        }
    }
    assert.equal(!!legal,!!m);
    if(m) {
        assert.ok(m[2]>=3 && m[3]>=m[2] && m[3]<=36);
        assert.ok((m[1]===m[0]+1 && m[0]%6<5)||m[1]===m[0]+6);
    }
}
// 测试替身模拟截图、切换应用和滑动 API，不依赖安卓运行时。
const w=854,h=1280;
function fake(x,y){
    const a=(x-237)/76+.5, b=(y-190)/76+.5;
    if(a<-.15||a>6.15||b<-.9||b>7) return 0xfafafa;
    if(a<0||a>=6||b<0||b>=6) return 0x299df5;
    const type=pieces[Math.floor(b)*6+Math.floor(a)];
    const u=Math.abs(a%1-.5),v=Math.abs(b%1-.5);
    if(u>.465||v>.465||u+v>.86) return 0x299df5;
    if(type===4 && u>.3 && u<.408 && v<.13) return 0x5397ef;
    if(u>.335||v>.34) return 0xfff6ee;
    if((u<.1 && v<.12) || (type===4 && u>.26)) return 0x363536;
    return [0,0xff4848,0xf8cd78,0x6db642,0xffffff][type];
}
const frame=Int32Array.from({length:w*h},(_,i)=>fake(i%w,Math.floor(i/w)));
function test(choice,mode){
    let swipes=[], messages=[],frames=0,now=0,ticks=0;
    function paused(){return mode==='pause' && ticks>=2 && ticks<14;}
    const mock={
        dialogs:{select:()=>choice},auto:{waitFor(){}},requestScreenCapture:()=>true,
        toastLog:s=>messages.push(s),log(){}, sleep(ms){
            now+=ms;ticks++;
            if(choice===2 && (mode==='continuous' ? swipes.length===5001 || ticks>11000 : ticks>60))
                throw Error('mock stop');
        },
        device:{isScreenOn:()=>true},
        currentPackage:()=>paused() || (mode==='switch'&&frames>=2)?'another':'game',
        android:{os:{SystemClock:{elapsedRealtime:()=>now}},util:{DisplayMetrics:class {}},content:{Context:{WINDOW_SERVICE:0}}},
        java:{lang:{reflect:{Array:{newInstance:(t,n)=>new Int32Array(n)}},Integer:{TYPE:0}}},
        context:{getSystemService:()=>({getDefaultDisplay:()=>({getRealMetrics:dm=>{
            dm.widthPixels=w;dm.heightPixels=h;
        }})})},
        captureScreen:()=>{frames++;return {getWidth:()=>w,getHeight:()=>h,getBitmap:()=>({
            getPixels:p=>{if(mode!=='blank')p.set(frame);}
        })};},
        swipe:(...args)=>{
            if(paused()) throw Error("gesture in another app");
            swipes.push(args);return true;
        }
    };
    // 长循环交替提供两种稳定棋盘，跳过实际截图，保留选步和停止逻辑。
    const program=['limit','continuous','pause','recovery','unchanged','blank'].includes(mode) ? source.replace('var b=snapshot();','var b=fixture();') : source;
    mock.fixture=()=>{
        frames++;
        if(paused()) throw Error("capture in another app");
        if(mode==='blank'||(mode==='recovery' && frames>2 && frames<20)) return null;
        const flipped=mode==='unchanged'?false:mode==='recovery'?frames>=20:swipes.length%2;
        return pieces.map(p=>flipped?5-p:p).concat([237000,190000,76000,76000]);
    };
    vm.runInNewContext(program,mock,{timeout:20000});
    if(choice===2) assert.match(messages.at(-1),/mock stop/);
    console.log(choice,mode,messages.at(-1),swipes.length);
    return {swipes,msg:messages.at(-1)};
}
assert.match(test(0,'hint').msg,/第 4 行第 2 列，向右/);
const one=test(1,'single');
assert.equal(one.swipes.length,1);
[313,418,389,418].forEach((v,i)=>assert.ok(Math.abs(one.swipes[0][i]-v)<3));
const repeat=test(2,'unchanged');
assert.match(repeat.msg,/mock stop/);assert.equal(repeat.swipes.length,2);
assert.deepEqual(repeat.swipes[1].slice(0,4),[389,418,313,418]);
assert.equal(test(2,'switch').swipes.length,0);
assert.equal(test(2,'blank').swipes.length,0);
assert.equal(test(0,'blank').swipes.length,0);
assert.ok(test(2,'pause').swipes.length>0);
assert.equal(test(2,'recovery').swipes.length,3);
assert.equal(test(2,'continuous').swipes.length,5001);
const full=test(3,'limit');
assert.equal(full.swipes.length,5000);
assert.match(full.msg,/已滑动 5000 次/);
console.log('Script tests passed');
