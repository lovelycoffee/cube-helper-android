// 方格助手 • AutoJs6 独立脚本（UTF-8），无需 root。
// 首次请选“只提示”。整屏截图仅在内存中用于识别。请先在 AutoJs6 设置中开启音量上键停止。
// 从左上角算第 1 行、第 1 列。启动后切换到游戏，保持全屏且不要旋转。
// 由 build_js.py 从 Board.java 与 autojs.in 生成。
(function () {
"use strict";
// 位置用千分之一像素记作整数，避免小数累积与跨平台取整差异。
function round(x) { return Math.floor(x + .5); }
// 长按自动时使用的步数上限。
function autoLimit() { return 5000; }
function blue(rgb) {
    var r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
    return r < 127 && g > 91 && b > 173 && g-r > 37 && b-g > 32 && b-r > 104;
}
// 沿一条扫描线找蓝色间隔隔开的六个等宽区域。返回首格中心与间距。
function spans(img, fixed, size, unit, minD, maxD, vertical) {
    var left = new Array(6), right = new Array(6);
    var start = -1, n = 0;
    for (var t = 0; t < size; t += unit) {
        var gap = blue(vertical ? img.get(fixed, t) : img.get(t, fixed));
        if (!gap) {
            if (start == -1) start = t;
            continue;
        }
        if (start < 0) continue;
        var length = t - start;
        if (start == 0 || length < minD*.75 || length > maxD*1.07) {
            n = 0;
        } else {
            if (n > 0) {
                var last = right[n-1]-left[n-1];
                if (start-right[n-1] > last*.22+unit || Math.abs(length-last) > last*.17+unit) n = 0;
            }
            left[n] = start;
            right[n] = t;
            n++;
            if (n == 6) {
                var first = (left[0]+right[0]-unit)*.5;
                var pitch = (left[5]+right[5]-left[0]-right[0])*.1;
                var valid = pitch >= minD && pitch <= maxD;
                for (var k = 0; k < 6; k++) {
                    var center = (left[k]+right[k]-unit)*.5;
                    if (Math.abs(center-first-k*pitch) > pitch*.045+unit ||
                        Math.abs((right[k]-left[k])-.93*pitch) > pitch*.103+unit) valid = false;
                }
                if (valid) return [round(first*1000),round(pitch*1000)];
                n = 0;
            }
        }
        start = -1;
    }
    return null;
}
// 1 红包、2 黄猫、3 绿鳄鱼、4 白耳机。空白和低置信度区域一律拒绝。
function piece(img, cx, cy, d) {
    var red = 0, yellow = 0, green = 0, white = 0, ink = 0, headset = 0, light = 0;
    for (var j = -7; j <= 7; j++) {
        for (var i = -7; i <= 7; i++) {
            var p = img.get(round(cx+i*d*.056),round(cy+j*d*.056));
            var r = (p >> 16) & 255, g = (p >> 8) & 255, b = p & 255;
            if (r > 174 && r-g > 82 && r-b > 67) red++;
            if (r > 174 && g > 123 && r-b > 60 && g-b > 34 && r-g < 81) yellow++;
            if (g > 90 && g-r > 32 && g-b > 34) green++;
            if (r > 213 && g > 215 && b > 214 && Math.abs(b-r) < 29) white++;
            if (r < 140 && g < 140 && b < 140) ink++;
            if (b > 165 && b-r > 55 && b-g > 26) headset++;
            if (r+g+b > 580) light++;
        }
    }
    if (light < 34) return 0;
    if (red >= 48 && green < 15 && yellow < 30) return 1;
    if (green >= 37 && red < 12 && yellow < 18) return 3;
    if (yellow >= 32 && red < 14 && green < 14 && ink >= 4) return 2;
    if (white >= 93 && headset >= 7 && ink >= 5 && red+green+yellow < 16) return 4;
    return 0;
}
// 结果 [0..35] 为棋子，[36..39] 为首格中心 x,y 与水平、垂直间距。
function read(img, w, h, xs, ys) {
    var x = xs[0]*.001, y = ys[0]*.001, dx = xs[1]*.001, dy = ys[1]*.001;
    if (x < dx*.42 || y < dy*.42 || x+5.42*dx >= w-1 || y+5.42*dy >= h-1) return null;
    var dividers = 0;
    for (var a = 0; a < 6; a++) {
        for (var b = 0; b < 5; b++) {
            if (blue(img.get(round(x+a*dx),round(y+(b+.5)*dy)))) dividers++;
            if (blue(img.get(round(x+(b+.5)*dx),round(y+a*dy)))) dividers++;
        }
    }
    if (dividers < 51) return null;
    var board = new Array(40);
    for (var k = 0; k < 36; k++) {
        board[k] = piece(img,x+(k%6)*dx,y+Math.floor(k/6.0)*dy,Math.min(dx,dy));
        if (board[k] == 0) return null;
    }
    board[36] = xs[0];
    board[37] = ys[0];
    board[38] = xs[1];
    board[39] = ys[1];
    return board;
}
function locate(img, w, h) {
    var side = Math.min(w,h), step = Math.max(1,round(side/540.0));
    var minD = Math.max(24,round(side*.039)), maxD = round(side/5.9);
    var trials = 0;
    for (var y = 0; y < h; y += step*2) {
        var xs = spans(img,y,w,step,minD,maxD,false);
        if (xs == null) continue;
        if (++trials > 18) break;
        // 耳机上的蓝色可能被当作分隔线，换列和采样位置复查。
        for (var i = 0; i < 18; i++) {
            var offset = Math.floor(i/3.0)+(i%3 == 0 ? -.381 : (i%3 == 1 ? .417 : -.174));
            var x = round((xs[0]+xs[1]*offset)*.001);
            if (x < 0 || x >= w) continue;
            var ys = spans(img,x,h,step,round(xs[1]*.000955),round(xs[1]*.001045),true);
            if (ys == null) continue;
            var board = read(img,w,h,xs,ys);
            if (board != null) return board;
        }
    }
    return null;
}
// 只复用上一帧的坐标。每次仍要重新验证蓝色间隔和全部 36 格。
function locateNear(img, w, h, hint) {
    if (hint != null) {
        var xs = [hint[36],hint[38]];
        var ys = [hint[37],hint[39]];
        var fresh = read(img,w,h,xs,ys);
        if (fresh != null) return fresh;
    }
    return locate(img,w,h);
}
function retryDelay(misses) {
    return misses < 5 ? 520 : (misses < 10 ? 1100 : 2500);
}
function sameTiles(a, b) {
    if (a == null || b == null) return false;
    for (var i = 0; i < 36; i++) if (a[i] != b[i]) return false;
    return true;
}
function same(a, b) {
    if (a == null || b == null) return false;
    for (var i = 0; i < 40; i++) {
        if (Math.abs(a[i]-b[i]) > (i < 36 ? 0 : 2600)) return false;
    }
    return true;
}
function coord(board, k, axis) {
    var index = axis == 0 ? k%6 : round(Math.floor(k/6.0));
    return round((board[36+axis]+index*board[38+axis])*.001);
}
// 标出所有水平、竖直三连。交叉位置仅计一次。
function mark(b, flags) {
    var total = 0;
    for (var i = 0; i < 36; i++) flags[i] = 0;
    for (var i = 0; i < 36; i++) {
        if (b[i] == 0) continue;
        if (i%6 < 4 && b[i] == b[i+1] && b[i] == b[i+2]) flags[i] = flags[i+1] = flags[i+2] = 1;
        if (i < 24 && b[i] == b[i+6] && b[i] == b[i+12]) flags[i] = flags[i+6] = flags[i+12] = 1;
    }
    for (var i = 0; i < 36; i++) total += flags[i];
    return total;
}
function settled(b) {
    return b != null && mark(b,new Array(36)) == 0;
}
function drop(b, flags) {
    for (var x = 0; x < 6; x++) {
        var dest = x+30;
        for (var i = dest; i >= 0; i -= 6) {
            if (flags[i] == 0 && b[i] != 0) {
                b[dest] = b[i];
                dest -= 6;
            }
        }
        for (; dest >= 0; dest -= 6) b[dest] = 0;
    }
}
// 枚举全部 60 对相邻格。优先估算可消总数，平分时优先首轮消除多的。
function best(board) {
    if (!settled(board)) return null;
    var result = null;
    var b = new Array(36), flags = new Array(36);
    var top = 0;
    for (var i = 0; i < 36; i++) {
        for (var s = 1; s <= 6; s += 5) {
            var j = i+s;
            if (j >= 36 || (s == 1 && i%6 == 5) || board[i] == board[j]) continue;
            for (var k = 0; k < 36; k++) b[k] = board[k];
            b[i] = board[j];
            b[j] = board[i];
            var first = mark(b,flags), count = first, total = 0;
            while (count > 0) {
                total += count;
                drop(b,flags);
                count = mark(b,flags);
            }
            var score = total*100+first;
            if (score > top) {
                top = score;
                result = [i,j,first,total];
            }
        }
    }
    return result;
}

function describe(m) {
    var delta=m[1]-m[0];
    return "第 " + (Math.floor(m[0]/6)+1) + " 行第 " + (m[0]%6+1) + " 列，" +
        (delta===1?"向右":delta===-1?"向左":delta===6?"向下":"向上") + "滑一格，首轮可消 " + m[2] + " 个";
}

var geometry=null;
function snapshot() {
    var shot=captureScreen();
    if (!shot) throw new Error("无法截屏");
    var w=shot.getWidth(), h=shot.getHeight();
    var dm=new android.util.DisplayMetrics();
    context.getSystemService(android.content.Context.WINDOW_SERVICE).getDefaultDisplay().getRealMetrics(dm);
    if (dm.widthPixels!==w || dm.heightPixels!==h) {
        throw new Error("截图尺寸与触控区域不一致。请使用全屏并选择共享整个屏幕。");
    }
    var bmp=shot.getBitmap();
    var pixels=java.lang.reflect.Array.newInstance(java.lang.Integer.TYPE,w*h);
    bmp.getPixels(pixels,0,w,0,0,w,h);
    var result=locateNear({get:function(x,y) {return pixels[y*w+x];}},w,h,geometry);
    if (result) geometry=result;
    pixels=null;
    return result;
}

function play() {
    var choice=dialogs.select("方格助手 · 启动后有 8 秒切回游戏",["只提示（首次推荐）","滑动 1 次","持续自动，直到手动停止","自动，最多 "+autoLimit()+" 次"]);
    if (choice<0 || choice==null) return;
    var limit=[0,1,-1,autoLimit()][choice];
    var autoMode=limit<0 || limit>1;
    if (limit!==0) auto.waitFor();
    if (!requestScreenCapture()) {toastLog("未获截屏授权");return;}
    toastLog("请在 8 秒内切到游戏，保持完整棋盘可见");
    sleep(8000);
    var pkg=limit!==0?currentPackage():"";
    if (limit!==0 && !pkg) {toastLog("无法确认前台应用，请检查无障碍服务");return;}
    var before=null, last=null, lastSwipe=0, retried=false, misses=0, n=0;
    function foreground() {
        return device.isScreenOn() && (limit===0 || pkg===currentPackage());
    }
    function waitBoard(reason) {
        last=null;
        misses++;
        if (misses===1 || misses===5 || misses===10) log(reason);
        sleep(retryDelay(misses));
    }
    while (limit<0 || n<Math.max(1,limit)) {
        if (!foreground()) {
            if (!autoMode) {toastLog("屏幕或应用已切换，已停止");return;}
            geometry=null;
            waitBoard("暂停，等待游戏回到前台");continue;
        }
        if (!autoMode && misses>=7) {toastLog("未识别到完整静止的棋盘，请稍后重试");return;}
        var b=snapshot();
        if (!settled(b)) {waitBoard("等待棋盘稳定");continue;}
        if (!same(last,b)) {last=b;if(!autoMode) misses++;sleep(520);continue;}
        var repeat=sameTiles(before,b);
        if (repeat && (retried || android.os.SystemClock.elapsedRealtime()-lastSwipe<4000)) {
            waitBoard("等待棋盘变化");continue;
        }
        var m=best(b);
        if (!m) {
            if (!autoMode) {toastLog("当前无可用三连");return;}
            waitBoard("等待棋盘重排");continue;
        }
        if (!limit) {toastLog(describe(m));return;}
        if (!foreground()) {
            if (!autoMode) {toastLog("已停止");return;}
            geometry=null;
            waitBoard("等待返回游戏");continue;
        }
        if (repeat) {var from=m[0];m[0]=m[1];m[1]=from;}
        if (!swipe(coord(b,m[0],0),coord(b,m[0],1),coord(b,m[1],0),coord(b,m[1],1),185)) {
            if (!autoMode) {toastLog("无法滑动，已停止");return;}
            waitBoard("等待手势可用");continue;
        }
        n++;
        log(n+". "+describe(m));
        lastSwipe=android.os.SystemClock.elapsedRealtime();
        retried=repeat;
        before=b;
        last=null;
        misses=0;
        sleep(950);
    }
    toastLog("已滑动 "+n+" 次");
}
if (typeof android === "undefined" && typeof module !== "undefined") {
    module.exports={locate:locate,best:best,mark:mark,coord:coord,describe:describe,same:same};
} else {
    try {play();} catch (err) {toastLog("已停止："+String(err));}
}
})();
