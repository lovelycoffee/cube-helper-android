package cn.local.cube;

// 每次点按新建一个会话。只在主线程处理，等待期间不持有截图。
final class Turn {
    static final int CONTINUOUS=-1;
    final int limit;
    int done;
    int delay;
    String status;
    private int misses;
    private int[] candidate, previous;
    private long lastSwipe;
    private boolean retried;

    Turn(int n) { limit=n; }
    boolean automatic(){ return limit==CONTINUOUS || limit>1; }
    boolean finished(){ return limit>0 && done>=limit; }
    String progress(){ return limit==CONTINUOUS ? "已滑动 "+done+" 次" : "已滑动 "+done+" / "+limit+" 次"; }
    void invalidate(){candidate=null;}
    void waitFor(String reason){
        invalidate();
        status=reason;
        delay=Board.retryDelay(++misses);
        if(!automatic() && misses>=7) delay=0;
    }
    // 返回空时，delay > 0 表示等待下一帧，delay == 0 仅用于提示和单步超时。
    int[] observe(int[] b,long now){
        if(!Board.settled(b)){
            waitFor(b==null?"等待完整棋盘":"等待连消结束");
            return null;
        }
        if(!Board.same(b,candidate)){
            candidate=b;
            status="正在确认棋盘";
            delay=520;
            if(!automatic() && ++misses>=8) delay=0;
            return null;
        }
        boolean repeat=Board.sameTiles(b,previous);
        if(repeat && (retried || now-lastSwipe<4000)){
            waitFor(retried?"等待棋盘变化":"等待滑动生效");
            return null;
        }
        int[] move=Board.best(b);
        if(move==null){
            waitFor("等待棋盘重排");
            if(!automatic()) delay=0;
            return null;
        }
        // 首次手势可能在动画结束前被游戏忽略。只允许在同一局面反向重试一次。
        if(repeat){
            int first=move[0]; move[0]=move[1]; move[1]=first;
        }
        misses=0;
        delay=0;
        status="";
        return move;
    }
    void completed(int[] b,long now){
        retried=Board.sameTiles(b,previous);
        previous=b;
        lastSwipe=now;
        invalidate();
        done++;
    }
}
