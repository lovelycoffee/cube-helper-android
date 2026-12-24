package cn.local.cube;

import android.accessibilityservice.*;
import android.app.KeyguardManager;
import android.graphics.*;
import android.hardware.HardwareBuffer;
import android.os.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;
import java.util.concurrent.*;
import static cn.local.cube.Home.*;

public class Player extends AccessibilityService {
    static Player live;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private WindowManager wm;
    private WindowManager.LayoutParams params;
    private LinearLayout panel;
    private TextView note;
    private Button hint,step,run;
    private int session;
    private Turn turn;
    private boolean active;
    private int[] geometry;
    private String current="",target="";

    protected void onServiceConnected(){ live=this; }
    public void onInterrupt(){ stop("服务已中断"); }
    public void onDestroy(){
        if(live==this) live=null;
        hide(); worker.shutdown(); super.onDestroy();
    }
    public void onAccessibilityEvent(AccessibilityEvent event){
        if(panel==null || event.getPackageName()==null) return;
        String p=event.getPackageName().toString();
        if(p.equals(getPackageName())) return;
        if(p.equals(current)) return;
        current=p;
        if(!active) return;
        if(target.isEmpty()) target=p;
        if(!turn.automatic()){stop("窗口已切换，已停止"); return;}
        // 使正在处理的旧截图和手势回调失效。离开原应用后不进行截屏。
        session++;
        main.removeCallbacksAndMessages(null);
        turn.invalidate();
        geometry=null;
        if(!target.equals(p)) note.setText("已暂停，等待返回游戏");
        else {note.setText("正在重新识别"); later(session,600);}
    }
    private void addKey(LinearLayout row,Button b){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);
        p.setMargins(dp(this,2),0,dp(this,2),0); row.addView(b,p);
    }
    boolean showPanel(){
        if(panel!=null) return true;
        wm=getSystemService(WindowManager.class);
        panel=new LinearLayout(this); panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(fill(this,NAVY,18));
        int pad=dp(this,8);
        panel.setPadding(pad,pad,pad,pad);
        note=label(this,"打开游戏后，先点提示",14,WHITE,true);
        note.setGravity(Gravity.CENTER); note.setPadding(0,0,0,pad);
        panel.addView(note,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout row=new LinearLayout(this); panel.addView(row);
        hint=button(this,"提示",WHITE,NAVY,14);
        step=button(this,"单步",WHITE,NAVY,14);
        run=button(this,"自动",BLUE,WHITE,14);
        Button close=button(this,"关闭",0xff334b6d,WHITE,14);
        addKey(row,hint); addKey(row,step); addKey(row,run); addKey(row,close);
        hint.setOnClickListener(v->begin(0));
        step.setOnClickListener(v->begin(1));
        run.setOnClickListener(v->{if(active) stop("已停止"); else begin(Turn.CONTINUOUS);});
        run.setOnLongClickListener(v->{
            if(active) stop("已停止"); else begin(Board.autoLimit());
            return true;
        });
        close.setOnClickListener(v->hide());
        params=new WindowManager.LayoutParams(
            Math.min(dp(this,370),getResources().getDisplayMetrics().widthPixels-dp(this,12)),
            -2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL; params.y=pad;
        note.setOnLongClickListener(v->{
            if(active) return false;
            params.gravity=((params.gravity & Gravity.VERTICAL_GRAVITY_MASK)==Gravity.TOP ? Gravity.BOTTOM : Gravity.TOP)|Gravity.CENTER_HORIZONTAL;
            wm.updateViewLayout(panel,params); return true;
        });
        try { wm.addView(panel,params); return true; }
        catch(RuntimeException ex) {
            panel=null; Toast.makeText(this,"无法显示控制条，请重新开启服务",Toast.LENGTH_LONG).show(); return false;
        }
    }
    private void hide(){
        stop("");
        if(panel!=null){ wm.removeView(panel); panel=null; }
    }
    private void toggle(boolean busy) {
        active=busy; session++;
        main.removeCallbacksAndMessages(null);
        if(panel==null) return;
        hint.setEnabled(!busy); step.setEnabled(!busy);
        hint.setAlpha(busy?.45f:1); step.setAlpha(busy?.45f:1);
        run.setText(busy?"停止":"自动"); run.setBackground(fill(this,busy?0xffcf3c3c:BLUE,12));
    }
    private void stop(String msg) {
        toggle(false);
        if(panel!=null) note.setText(msg);
        turn=null;
        geometry=null;
    }
    private void begin(int n){
        if(active) return;
        turn=new Turn(n);
        target=current;
        geometry=null;
        toggle(true); note.setText(n>1?"最多 "+n+" 次 · 正在核对棋盘":"正在核对棋盘…");
        later(session,180);
    }
    private boolean valid(int token){
        if(token!=session || !active) return false;
        if(getSystemService(KeyguardManager.class).isKeyguardLocked() ||
           !getSystemService(PowerManager.class).isInteractive()){
            if(!turn.automatic()) stop("屏幕已锁定");
            else {
                turn.invalidate();
                geometry=null;
                note.setText("已暂停，等待解锁");
                later(token,2000);
            }
            return false;
        }
        return true;
    }
    private void later(int token,long delay){
        main.postDelayed(()->capture(token),delay);
    }
    private void capture(int token){
        if(!valid(token)) return;
        final int[] hintGeometry=geometry;
        final long started=SystemClock.elapsedRealtime();
        try{
            takeScreenshot(Display.DEFAULT_DISPLAY,worker,new TakeScreenshotCallback(){
                public void onSuccess(ScreenshotResult result){
                    int[] value=null;
                    Bitmap hw=null,bmp=null;
                    try(HardwareBuffer buf=result.getHardwareBuffer()){
                        hw=Bitmap.wrapHardwareBuffer(buf,result.getColorSpace());
                        if(hw!=null) bmp=hw.copy(Bitmap.Config.ARGB_8888,false);
                        if(bmp!=null) value=Board.locateNear(bmp::getPixel,bmp.getWidth(),bmp.getHeight(),hintGeometry);
                    } catch(RuntimeException ex){ value=null; }
                    finally{
                        if(bmp!=null) bmp.recycle();
                        if(hw!=null) hw.recycle();
                    }
                    int[] next=value;
                    main.post(()->evaluate(token,SystemClock.elapsedRealtime()-started>2500 ? null : next));
                }
                public void onFailure(int code){
                    main.post(()->{
                        if(!valid(token)) return;
                        if(code==ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT || code==ERROR_TAKE_SCREENSHOT_INTERNAL_ERROR){
                            turn.waitFor("等待系统截屏");
                            retry(token);
                        } else stop("截屏失败（"+code+"），已停止");
                    });
                }
            });
        } catch(RuntimeException ex){stop("系统未允许截屏，已停止");}
    }
    private void retry(int token){
        if(turn.delay==0){stop(turn.status+"，请稍后重试");return;}
        if(turn.automatic()) note.setText(turn.status+" · "+turn.progress());
        later(token,turn.delay);
    }
    private String describe(int[] m) {
        int d=m[1]-m[0];
        String dir=d==1?"向右 →":d==-1?"向左 ←":d==6?"向下 ↓":"向上 ↑";
        return "第 "+(m[0]/6+1)+" 行第 "+(m[0]%6+1)+" 列   "+dir+"   首轮 "+m[2]+" 个";
    }
    private void gestureFailure(int token){
        if(!valid(token)) return;
        if(!turn.automatic()){stop("手势被中断，已停止");return;}
        turn.waitFor("等待手势可用");
        note.setText(turn.status+" · "+turn.progress());
        later(token,2500);
    }
    private void evaluate(int token,int[] b){
        if(!valid(token)) return;
        if(b!=null) geometry=b;
        int[] move=turn.observe(b,SystemClock.elapsedRealtime());
        if(move==null){retry(token);return;}
        String desc=describe(move);
        if(turn.limit==0){stop(desc);return;}
        Path path=new Path();
        path.moveTo(Board.coord(b,move[0],0),Board.coord(b,move[0],1));
        path.lineTo(Board.coord(b,move[1],0),Board.coord(b,move[1],1));
        GestureDescription g=new GestureDescription.Builder()
          .addStroke(new GestureDescription.StrokeDescription(path,0,185)).build();
        note.setText(desc);
        try {
            boolean ok=dispatchGesture(g,new GestureResultCallback(){
                public void onCompleted(GestureDescription gesture){
                    if(token!=session || !active) return;
                    turn.completed(b,SystemClock.elapsedRealtime());
                    if(turn.finished()) stop(turn.limit==1?"已滑动 1 次，请核对棋盘":"已滑动 "+turn.done+" 次，已停止");
                    else {note.setText(turn.progress()); later(token,900);}
                }
                public void onCancelled(GestureDescription gesture){ gestureFailure(token); }
            },main);
            if(!ok) gestureFailure(token);
        } catch(RuntimeException ex){stop("无法发送手势，已停止");}
    }
}
