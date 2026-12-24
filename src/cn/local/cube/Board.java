package cn.local.cube;

// 纯计算部分。build_js.py 将同一份逻辑导出到 AutoJs6。
final class Board {
    interface Pixels { int get(int x, int y); }
    // 位置用千分之一像素记作整数，避免小数累积与跨平台取整差异。
    static int round(double x) { return (int)Math.floor(x + .5); }
    // 长按自动时使用的步数上限。
    static int autoLimit() { return 5000; }
    static boolean blue(int rgb) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        return r < 127 && g > 91 && b > 173 && g-r > 37 && b-g > 32 && b-r > 104;
    }
    // 沿一条扫描线找蓝色间隔隔开的六个等宽区域。返回首格中心与间距。
    static int[] spans(Pixels img, int fixed, int size, int unit, int minD, int maxD, boolean vertical) {
        int[] left = new int[6], right = new int[6];
        int start = -1, n = 0;
        for (int t = 0; t < size; t += unit) {
            boolean gap = blue(vertical ? img.get(fixed, t) : img.get(t, fixed));
            if (!gap) {
                if (start == -1) start = t;
                continue;
            }
            if (start < 0) continue;
            int length = t - start;
            if (start == 0 || length < minD*.75 || length > maxD*1.07) {
                n = 0;
            } else {
                if (n > 0) {
                    int last = right[n-1]-left[n-1];
                    if (start-right[n-1] > last*.22+unit || Math.abs(length-last) > last*.17+unit) n = 0;
                }
                left[n] = start;
                right[n] = t;
                n++;
                if (n == 6) {
                    double first = (left[0]+right[0]-unit)*.5;
                    double pitch = (left[5]+right[5]-left[0]-right[0])*.1;
                    boolean valid = pitch >= minD && pitch <= maxD;
                    for (int k = 0; k < 6; k++) {
                        double center = (left[k]+right[k]-unit)*.5;
                        if (Math.abs(center-first-k*pitch) > pitch*.045+unit ||
                            Math.abs((right[k]-left[k])-.93*pitch) > pitch*.103+unit) valid = false;
                    }
                    if (valid) return new int[]{round(first*1000),round(pitch*1000)};
                    n = 0;
                }
            }
            start = -1;
        }
        return null;
    }
    // 1 红包、2 黄猫、3 绿鳄鱼、4 白耳机。空白和低置信度区域一律拒绝。
    static int piece(Pixels img, double cx, double cy, double d) {
        int red = 0, yellow = 0, green = 0, white = 0, ink = 0, headset = 0, light = 0;
        for (int j = -7; j <= 7; j++) {
            for (int i = -7; i <= 7; i++) {
                int p = img.get(round(cx+i*d*.056),round(cy+j*d*.056));
                int r = (p >> 16) & 255, g = (p >> 8) & 255, b = p & 255;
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
    static int[] read(Pixels img, int w, int h, int[] xs, int[] ys) {
        double x = xs[0]*.001, y = ys[0]*.001, dx = xs[1]*.001, dy = ys[1]*.001;
        if (x < dx*.42 || y < dy*.42 || x+5.42*dx >= w-1 || y+5.42*dy >= h-1) return null;
        int dividers = 0;
        for (int a = 0; a < 6; a++) {
            for (int b = 0; b < 5; b++) {
                if (blue(img.get(round(x+a*dx),round(y+(b+.5)*dy)))) dividers++;
                if (blue(img.get(round(x+(b+.5)*dx),round(y+a*dy)))) dividers++;
            }
        }
        if (dividers < 51) return null;
        int[] board = new int[40];
        for (int k = 0; k < 36; k++) {
            board[k] = piece(img,x+(k%6)*dx,y+Math.floor(k/6.0)*dy,Math.min(dx,dy));
            if (board[k] == 0) return null;
        }
        board[36] = xs[0];
        board[37] = ys[0];
        board[38] = xs[1];
        board[39] = ys[1];
        return board;
    }
    static int[] locate(Pixels img, int w, int h) {
        int side = Math.min(w,h), step = Math.max(1,round(side/540.0));
        int minD = Math.max(24,round(side*.039)), maxD = round(side/5.9);
        int trials = 0;
        for (int y = 0; y < h; y += step*2) {
            int[] xs = spans(img,y,w,step,minD,maxD,false);
            if (xs == null) continue;
            if (++trials > 18) break;
            // 耳机上的蓝色可能被当作分隔线，换列和采样位置复查。
            for (int i = 0; i < 18; i++) {
                double offset = Math.floor(i/3.0)+(i%3 == 0 ? -.381 : (i%3 == 1 ? .417 : -.174));
                int x = round((xs[0]+xs[1]*offset)*.001);
                if (x < 0 || x >= w) continue;
                int[] ys = spans(img,x,h,step,round(xs[1]*.000955),round(xs[1]*.001045),true);
                if (ys == null) continue;
                int[] board = read(img,w,h,xs,ys);
                if (board != null) return board;
            }
        }
        return null;
    }
    // 只复用上一帧的坐标。每次仍要重新验证蓝色间隔和全部 36 格。
    static int[] locateNear(Pixels img, int w, int h, int[] hint) {
        if (hint != null) {
            int[] xs = new int[]{hint[36],hint[38]};
            int[] ys = new int[]{hint[37],hint[39]};
            int[] fresh = read(img,w,h,xs,ys);
            if (fresh != null) return fresh;
        }
        return locate(img,w,h);
    }
    static int retryDelay(int misses) {
        return misses < 5 ? 520 : (misses < 10 ? 1100 : 2500);
    }
    static boolean sameTiles(int[] a, int[] b) {
        if (a == null || b == null) return false;
        for (int i = 0; i < 36; i++) if (a[i] != b[i]) return false;
        return true;
    }
    static boolean same(int[] a, int[] b) {
        if (a == null || b == null) return false;
        for (int i = 0; i < 40; i++) {
            if (Math.abs(a[i]-b[i]) > (i < 36 ? 0 : 2600)) return false;
        }
        return true;
    }
    static int coord(int[] board, int k, int axis) {
        int index = axis == 0 ? k%6 : round(Math.floor(k/6.0));
        return round((board[36+axis]+index*board[38+axis])*.001);
    }
    // 标出所有水平、竖直三连。交叉位置仅计一次。
    static int mark(int[] b, int[] flags) {
        int total = 0;
        for (int i = 0; i < 36; i++) flags[i] = 0;
        for (int i = 0; i < 36; i++) {
            if (b[i] == 0) continue;
            if (i%6 < 4 && b[i] == b[i+1] && b[i] == b[i+2]) flags[i] = flags[i+1] = flags[i+2] = 1;
            if (i < 24 && b[i] == b[i+6] && b[i] == b[i+12]) flags[i] = flags[i+6] = flags[i+12] = 1;
        }
        for (int i = 0; i < 36; i++) total += flags[i];
        return total;
    }
    static boolean settled(int[] b) {
        return b != null && mark(b,new int[36]) == 0;
    }
    static void drop(int[] b, int[] flags) {
        for (int x = 0; x < 6; x++) {
            int dest = x+30;
            for (int i = dest; i >= 0; i -= 6) {
                if (flags[i] == 0 && b[i] != 0) {
                    b[dest] = b[i];
                    dest -= 6;
                }
            }
            for (; dest >= 0; dest -= 6) b[dest] = 0;
        }
    }
    // 枚举全部 60 对相邻格。优先估算可消总数，平分时优先首轮消除多的。
    static int[] best(int[] board) {
        if (!settled(board)) return null;
        int[] result = null;
        int[] b = new int[36], flags = new int[36];
        int top = 0;
        for (int i = 0; i < 36; i++) {
            for (int s = 1; s <= 6; s += 5) {
                int j = i+s;
                if (j >= 36 || (s == 1 && i%6 == 5) || board[i] == board[j]) continue;
                for (int k = 0; k < 36; k++) b[k] = board[k];
                b[i] = board[j];
                b[j] = board[i];
                int first = mark(b,flags), count = first, total = 0;
                while (count > 0) {
                    total += count;
                    drop(b,flags);
                    count = mark(b,flags);
                }
                int score = total*100+first;
                if (score > top) {
                    top = score;
                    result = new int[]{i,j,first,total};
                }
            }
        }
        return result;
    }
}
