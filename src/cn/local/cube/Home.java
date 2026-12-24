package cn.local.cube;
import android.app.Activity;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Typeface;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class Home extends Activity {
    static final int NAVY=0xff102748, BLUE=0xff145aca, MUTED=0xff526580, WHITE=0xffffffff;
    static int dp(Context c,int i) { return Math.round(c.getResources().getDisplayMetrics().density*i); }
    static GradientDrawable fill(Context c,int color,int radius) {
        GradientDrawable bg=new GradientDrawable();
        bg.setCornerRadius(dp(c,radius));
        bg.setColor(color);
        return bg;
    }
    static TextView label(Context c,String s,int size,int color,boolean bold) {
        TextView t=new TextView(c);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(0,1.15f);
        return t;
    }
    static Button button(Context c,String s,int bg,int fg,int size) {
        Button b=new Button(c);
        b.setText(s); b.setTextSize(size); b.setTextColor(fg);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setMinWidth(0); b.setMinimumWidth(0);
        b.setPadding(dp(c,3),dp(c,5),dp(c,3),dp(c,5));
        b.setMinHeight(dp(c,46));
        b.setBackground(fill(c,bg,12));
        b.setStateListAnimator(null);
        b.setOnTouchListener((v,e)->{ v.setAlpha(e.getAction()==MotionEvent.ACTION_DOWN ? .72f : 1f); return false; });
        return b;
    }
    TextView status;
    Button launch;
    final Handler main=new Handler(Looper.getMainLooper());
    final Runnable refresh=new Runnable(){
        public void run(){
            boolean on=Player.live!=null;
            status.setText(on ? "●   服务已连接" : "○   等待开启无障碍服务");
            status.setTextColor(on ? 0xff007359 : BLUE);
            launch.setEnabled(on);
            launch.setAlpha(on ? 1f : .43f);
            main.postDelayed(this,600);
        }
    };
    void add(LinearLayout box,View v,int gap){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(this,gap); box.addView(v,p);
    }
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        ScrollView scroll=new ScrollView(this);
        scroll.setOnApplyWindowInsetsListener((v,ins)->{
            android.graphics.Insets area=ins.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(area.left,area.top,area.right,area.bottom); return ins;
        });
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad=dp(this,22);
        box.setPadding(pad,pad,pad,dp(this,42));
        scroll.addView(box,new FrameLayout.LayoutParams(Math.min(getResources().getDisplayMetrics().widthPixels,dp(this,550)),-2,Gravity.CENTER_HORIZONTAL));
        add(box,label(this,"CUBE     /     6 × 6",13,BLUE,true),12);
        add(box,label(this,"方格助手",32,NAVY,true),6);
        add(box,label(this,"识别红包、黄猫、绿鳄鱼和白耳机，找出能凑成横竖三连的交换。",16,MUTED,false),8);
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL); card.setBackground(fill(this,WHITE,22));
        card.setPadding(pad,pad,pad,pad); add(box,card,22);
        status=label(this,"",16,BLUE,true); add(card,status,0);
        add(card,label(this,getString(R.string.disclosure),14,MUTED,false),10);
        Button settings=button(this,"打开无障碍设置",0xffe9f1ff,BLUE,16);
        settings.setOnClickListener(v->{
            try {startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}
            catch(ActivityNotFoundException ex){Toast.makeText(this,"请在系统设置里搜索无障碍",Toast.LENGTH_LONG).show();}
        });
        add(card,settings,18);
        launch=button(this,"显示控制条",BLUE,WHITE,16);
        launch.setOnClickListener(v->{
            if(Player.live!=null && Player.live.showPanel()) moveTaskToBack(true);
        }); add(card,launch,10);
        add(box,label(this,"使用方法",19,NAVY,true),26);
        add(box,label(this,"1   在无障碍设置的已安装服务中开启「方格助手」，再返回这里显示控制条。",15,NAVY,false),12);
        add(box,label(this,"2   切到游戏，保持完整棋盘可见。先按「提示」核对方向，行列从左上角的第 1 格算起。",15,NAVY,false),12);
        add(box,label(this,"3   「单步」滑动一次。点「自动」持续运行，识别中断会等待并恢复。点「停止」结束。长按「自动」可选最多 "+Board.autoLimit()+" 次。",15,NAVY,false),12);
        add(box,label(this,"4   切到其他应用或锁屏会暂停，返回原游戏后重新识别。长按控制条文字可换到屏幕另一侧。",15,NAVY,false),12);
        add(box,label(this,"仅在活动规则允许时使用。结束后关闭控制条，并在系统设置中停用服务。",14,MUTED,false),22);
        setContentView(scroll);
    }
    protected void onResume(){super.onResume();main.post(refresh);}
    protected void onPause(){main.removeCallbacks(refresh);super.onPause();}
}
