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
    public static void main(String[] args) {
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
