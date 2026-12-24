package cn.local.cube;
import java.util.Arrays;
public class Check {
    static int[] input = {
        1,4,1,3,1,2,
        2,3,2,2,3,2,
        3,3,2,2,4,1,
        1,4,3,1,2,3,
        3,4,4,1,3,4,
        3,2,4,4,1,3};
    static void check(boolean b) { if (!b) throw new AssertionError(); }
    // 抽象色块，仅用于测试几何位置和采样，不包含游戏美术。
    static class Fixture implements Board.Pixels {
        int w,h;
        double d,x0,y0;
        int style;
        Fixture(int w,int h,double d,double x0,double y0) {
            this.w=w; this.h=h; this.d=d; this.x0=x0; this.y0=y0;
        }
        public int get(int x, int y) {
            check(x>=0 && x<w && y>=0 && y<h);
            if(style==1 && x>x0 && x<x0+3*d && y>y0 && y<y0+4*d) return 0xffffff;
            double a=(x-x0)/d+.5,b=(y-y0)/d+.5;
            if(a<-.15||a>6.15||b<-.9||b>7) return 0xfafafa;
            if(a<0||a>=6||b<0||b>=6) return 0x299df5;
            int type=input[(int)b*6+(int)a];
            double u=Math.abs(a-(int)a-.5),v=Math.abs(b-(int)b-.5);
            if(u>.465||v>.465||u+v>.86) return 0x299df5;
            if(style==2) return 0xffffff;
            if(type==4 && u>.30 && u<.408 && v<.13) return 0x5397ef;
            if(type==4 && u<.31 && (b-(int)b)>.11 && (b-(int)b)<.155) return 0x5397ef;
            if(u>.335||v>.34) return 0xfff6ee;
            if((u<.1 && v<.12) || (type==4 && u>.26)) return 0x363536;
            return new int[]{0,0xff4848,0xf8cd78,0x6db642,0xffffff}[type];
        }
        void run() {
            int[] board=Board.locate(this,w,h);
            if (board==null) System.out.println("failed pitch "+d);
            check(board!=null && Arrays.equals(input,Arrays.copyOf(board,36)));
            for(int i=0;i<36;i++) {
                check(Math.abs(Board.coord(board,i,0)-x0-i%6*d)<d*.05);
                check(Math.abs(Board.coord(board,i,1)-y0-i/6*d)<d*.05);
            }
            for(style=1;style<=2;style++) check(Board.locate(this,w,h)==null);
        }
    }
    static void recovery() {
        int[] a=Board.locate(new Fixture(854,1280,76,237,190),854,1280);
        int[] original=input;
        // 手工录入第二张截图，先按原位置采样，再模拟棋盘移位。
        input="422331434312314141211414124124414422".chars().map(c->c-'0').toArray();
        Fixture f=new Fixture(854,1280,76,237,190);
        int[] b=Board.locateNear(f,854,1280,a);
        check(Arrays.equals(input,Arrays.copyOf(b,36)));
        check(Arrays.equals(Board.best(b),new int[]{15,21,7,10}));
        f.style=1;
        check(Board.locateNear(f,854,1280,a)==null);
        f.style=0; f.y0+=100;
        int[] moved=Board.locateNear(f,854,1280,b);
        check(Board.sameTiles(b,moved) && !Board.same(b,moved));
        input=original;
        Turn t=new Turn(Turn.CONTINUOUS);
        check(t.observe(a,0)==null);
        check(t.observe(a,520)!=null);
        t.completed(a,720);
        int[] falling=b.clone(); falling[0]=falling[1]=falling[2]=3;
        for(int i=0;i<100;i++){
            check(t.observe(i%2==0?null:falling,1000+i*2500)==null);
            check(t.delay>0 && t.delay<=2500 && t.done==1);
        }
        check(t.observe(b,252000)==null);
        t.invalidate(); // 切换窗口时，不能沿用旧帧。
        check(t.observe(b,253000)==null);
        check(t.observe(b,253520)[0]==15);
        t.completed(b,254000);
        check(t.observe(b,255000)==null && t.observe(b,255520)==null);
        check(t.observe(b,258000)==null && t.observe(b,258520)[0]==21);
        t.completed(b,259000);
        for(int i=0;i<50;i++) check(t.observe(b,265000+i*2500)==null && t.delay>0);
        int[] dead=a.clone();
        for(int i=0;i<36;i++) dead[i]=(i/6+i%6)%4+1;
        check(t.observe(dead,400000)==null && t.observe(dead,400520)==null && t.delay>0);
        check(t.observe(b,401000)==null && t.observe(a,401520)==null && t.observe(a,402040)!=null);
        t.completed(a,402500);
        check(t.done==4);
        for(int limit:new int[]{0,1}) {
            Turn once=new Turn(limit);
            for(int i=0;i<7;i++) check(once.observe(null,i*500)==null);
            check(once.delay==0);
        }
        for(int limit:new int[]{Turn.CONTINUOUS,Board.autoLimit()}) {
            Turn run=new Turn(limit);
            for(int i=0;i<5000;i++){
                int[] board=i%2==0?a:b;
                check(!run.finished() && run.observe(board,2000*i)==null);
                check(run.observe(board,2000*i+520)!=null);
                run.completed(board,2000*i+720);
            }
            check(run.finished()==(limit>0));
            if(limit<0){
                check(run.observe(a,10000000)==null && run.observe(a,10000520)!=null);
                run.completed(a,10000720);
                check(run.done==5001 && !run.finished());
            }
        }
        System.out.println("Recovery and run limits OK");
    }
    public static void main(String[] args) {
        recovery();
        check(Board.autoLimit()==5000);
        int[] move=Board.best(input);
        check(Arrays.equals(move,new int[]{19,20,6,6}));
        System.out.println(Arrays.toString(move));
        new Fixture(854,1280,76,237,190).run();
        new Fixture(1600,2560,142.45,444,375).run();
        new Fixture(1200,1920,185,135,395).run();
        new Fixture(2560,1600,115.22,883,252).run();
        new Fixture(1080,2400,171.2,112,455).run();
        new Fixture(768,1024,60.34,234,168).run();
        check(Board.locate((x,y)->0,1200,1920)==null);
        int[] original=input.clone();
        java.util.Random random=new java.util.Random(41);
        for(int n=0;n<120;n++) {
            for(int i=0;i<36;i++) input[i]=1+random.nextInt(4);
            if(n==0) Arrays.fill(input,4);
            double pitch=66+random.nextDouble()*67;
            Fixture fixture=new Fixture(900,1400,pitch,450-2.5*pitch,180+random.nextDouble()*175);
            int[] b=Board.locate(fixture,900,1400);
            check(b!=null && Arrays.equals(input,Arrays.copyOf(b,36)));
        }
        input=original;
        System.out.println("Detection OK");
    }
}
