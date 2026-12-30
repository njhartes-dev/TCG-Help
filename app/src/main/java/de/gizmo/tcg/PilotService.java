package de.gizmo.tcg;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.KeyguardManager;
import android.content.Intent;
import android.graphics.*;
import android.hardware.HardwareBuffer;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class PilotService extends AccessibilityService {
    static volatile PilotService instance;
    private final Handler h=new Handler(Looper.getMainLooper());
    private ExecutorService worker,ocrWorker;
    private final java.util.concurrent.atomic.AtomicBoolean ocrBusy=new java.util.concurrent.atomic.AtomicBoolean(false);
    private volatile long ocrRetryAfter=0;
    private Ocr ocr;
    private WindowManager wm;
    private LinearLayout overlay;
    private TextView title;
    private Button start,menu;

    private TrainingRecorder recorder;
    private final Handoff handoff=new Handoff();
    private long busySince,lastProgress;
    private int speed=2,loopBits; private final TaskCycle cycle=new TaskCycle();
    private long lastShot=-1000,lastInput;
    private void pause(int base){schedule(Math.max(100,base/speed));}
    private boolean expanded=true,allModes,loopMode;
    private long notAllowedSince;
    private final ForegroundGate.Wait foregroundWait=new ForegroundGate.Wait();
    private final Runnable windowUpdate=this::onWindowUpdate;
    private void onWindowUpdate(){visible();}
    private Pending pending;
    private static final class Pending {
        final Policy.Action action; final byte[] before,beforePatch;final long since; final VisualRule learned;
        byte[] last;
        Pending(Policy.Action a,byte[] before,byte[] patch,VisualRule learned){this.action=a;this.before=before;this.beforePatch=patch;this.learned=learned;this.since=SystemClock.elapsedRealtime();}
    }
    private final LoopControl loop=new LoopControl();
    private long sessionStart;
    private int captureFailures, recoveryAttempts;
    private final Map<String,Integer> sequence=new HashMap<>();
    private String preferredSession="";
    private boolean running,busy,capturing,teaching,solo,battleStarted;
    private int generation,phase,actions,misses,confirm,attempts,startedBattles;

    private Policy.Action previous;
    private byte[] previousScreen,previousPatch,lastTappedScreen;
    private String lastTapId="";
    private List<VisualRule> rules=Collections.emptyList();
    private final Set<String> visited=new HashSet<>();
    private final List<byte[]> battleScreens=new ArrayList<>();
    private final Runnable tick=this::tick;

    @Override public void onServiceConnected(){
        instance=this;
        wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        worker=Executors.newSingleThreadExecutor();
        ocrWorker=Executors.newSingleThreadExecutor();
        ocr=new Ocr(this);
        // Preload OCR before the first game frame so the very first menu
        // does not time out during the language-model extraction.
        ocrWorker.execute(()->{try{ocr.warmup();}catch(Throwable ex){}});
        recorder=new TrainingRecorder(this,h,wm);
        makeOverlay();
        schedule(400);
    }
    private android.content.SharedPreferences prefs;
    private WindowManager.LayoutParams window;
    private LinearLayout head,content,tabs;
    private ScrollView scroll;
    private int page,mask,stars,limit,behavior=0;
    private Button launchButton;
    private boolean preview,oneStep;
    private int dp(int size){return Ui.dp(this,size);}
    private void makeOverlay(){
        if(overlay!=null)return;
        prefs=getSharedPreferences("pilot_status",0);
        speed=prefs.getInt("tempo7",1);loopBits=0;mask=Routine.DEFAULT_MASK;stars=0;limit=3;
        overlay=Ui.col(this);
        window=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
             WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        window.gravity=Gravity.TOP|Gravity.START;
        window.x=prefs.getInt("x",dp(6));window.y=prefs.getInt("y",dp(60));
        head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);overlay.addView(head);
        menu=smallButton("☰",true);menu.setTextSize(19);menu.setContentDescription("TCG Help öffnen oder verschieben");
        head.addView(menu,dp(46),dp(46));
        menu.setOnClickListener(v->{if(!running){expanded=!expanded;refreshControls();}});
        title=Ui.text(this,"TCG Help  /  8.2",14,Ui.TEAL,true);
        title.setPadding(dp(9),0,dp(4),0);title.setMaxLines(3);
        head.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        start=smallButton("Stopp",false);start.setTextColor(0xffffb1a7);start.setOnClickListener(v->stop("Gestoppt"));head.addView(start);
        View.OnTouchListener drag=new View.OnTouchListener(){
          float sx,sy;int x,y;boolean moved;
          public boolean onTouch(View v,MotionEvent e){
            switch(e.getActionMasked()){
             case MotionEvent.ACTION_DOWN:sx=e.getRawX();sy=e.getRawY();x=window.x;y=window.y;moved=false;break;
             case MotionEvent.ACTION_MOVE:
              int dx=Math.round(e.getRawX()-sx),dy=Math.round(e.getRawY()-sy);
              if(moved||Math.abs(dx)+Math.abs(dy)>dp(7)){moved=true;place(x+dx,y+dy);}break;
             case MotionEvent.ACTION_UP:
              if(!moved)v.performClick();else prefs.edit().putInt("x",window.x).putInt("y",window.y).apply();break;
            }return true;
          }
        };
        title.setOnTouchListener(drag);menu.setOnTouchListener(drag);
        tabs=new LinearLayout(this);Ui.put(overlay,tabs,5);
        scroll=new ScrollView(this);content=Ui.col(this);scroll.addView(content);Ui.put(overlay,scroll,3);
        overlay.setVisibility(View.GONE);
        try{wm.addView(overlay,window);}catch(Exception e){overlay=null;return;}
        refreshControls();
    }
    private void place(int x,int y){
        if(overlay==null||!overlay.isAttachedToWindow())return;
        android.util.DisplayMetrics d=getResources().getDisplayMetrics();
        window.x=Math.max(0,Math.min(x,d.widthPixels-overlay.getWidth()));
        window.y=Math.max(0,Math.min(y,d.heightPixels-overlay.getHeight()-dp(48)));
        try{wm.updateViewLayout(overlay,window);}catch(IllegalArgumentException ignored){}
    }
    private void refreshControls(){
        if(overlay==null)return;
        boolean open=expanded&&!running,mini=!open&&!running;
        int pad=mini?0:dp(8);overlay.setPadding(pad,pad,pad,pad);
        overlay.setBackground(Ui.bg(prefs.getBoolean("glass",false)?0xd3152022:0xfb151e20,mini?23:17,this));
        menu.setVisibility(running?View.GONE:View.VISIBLE);menu.setText(open?"‹":"☰");
        menu.setContentDescription(open?"Menü einklappen oder ziehen":"TCG Help öffnen oder ziehen");
        title.setVisibility(mini?View.GONE:View.VISIBLE);
        start.setVisibility(running?View.VISIBLE:View.GONE);
        tabs.setVisibility(View.GONE);scroll.setVisibility(open?View.VISIBLE:View.GONE);
        android.util.DisplayMetrics d=getResources().getDisplayMetrics();
        window.width=mini?dp(46):Math.min(d.widthPixels-dp(12),dp(open?320:220));
        scroll.getLayoutParams().height=Math.min(dp(475),Math.max(dp(180),d.heightPixels-dp(150)));
        if(open)render();
        wm.updateViewLayout(overlay,window);
        overlay.post(()->place(window.x,window.y));
    }
    private Button line(String label,boolean primary,Runnable click){
        Button b=Ui.button(this,label,primary);b.setTextSize(14);b.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        b.setOnClickListener(v->click.run());Ui.put(content,b,5);return b;
    }
    private void info(String s){Ui.put(content,Ui.text(this,s,13,Ui.MUTED,false),9);}
    private void toggle(String label,boolean active,CompoundButton.OnCheckedChangeListener listener){
        Switch sw=new Switch(this);sw.setText(label);sw.setTextSize(14);sw.setTextColor(Ui.WHITE);
        sw.setThumbTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{Ui.TEAL,Ui.MUTED}));
        sw.setChecked(active);sw.setMinHeight(dp(46));sw.setOnCheckedChangeListener(listener);Ui.put(content,sw,2);
    }
    private void choices(LinearLayout row,String[] labels,int selected,java.util.function.IntConsumer listener){
        row.removeAllViews();
        for(int i=0;i<labels.length;i++){
            int n=i;Button b=smallButton(labels[i],i==selected);b.setPadding(0,0,0,0);b.setSelected(i==selected);
            b.setOnClickListener(v->listener.accept(n));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(41),1);lp.setMarginEnd(dp(2));row.addView(b,lp);
        }
    }
    private LinearLayout strip(){LinearLayout row=new LinearLayout(this);Ui.put(content,row,6);return row;}
    private void history(String text){
        String time=new java.text.SimpleDateFormat("HH:mm:ss",Locale.GERMANY).format(new Date());
        String[] old=prefs.getString("history","").split("\n");
        StringBuilder out=new StringBuilder(time+"   "+text.replace('\n',' '));
        for(int i=0;i<Math.min(29,old.length);i++)if(!old[i].isEmpty())out.append('\n').append(old[i]);
        prefs.edit().putString("history",out.toString()).apply();
    }
    private void refreshStart(){
        if(launchButton==null)return;
        launchButton.setEnabled(mask!=0);launchButton.setAlpha(mask==0?.45f:1f);
        launchButton.setText(mask==0?"Aufgabe auswählen":"▶ Start · "+Routine.count(mask)+((loopBits&mask)!=0?" · Loop":""));
    }
    private void render(){
        content.removeAllViews();
        info("Aufgabe aktivieren, dann bei Bedarf ↻ wählen. Wunderwahl kann Ausdauer verbrauchen.");
        final int[] groups=Routine.uiMasks();
        for(int j=0;j<groups.length;j++){
            final int i=j;toggle(Routine.uiNames[i],(mask&groups[i])!=0,(v,on)->{
                mask=on?mask|groups[i]:mask&~groups[i];
                if(!on)loopBits&=~groups[i];
                render();
            });
            if((mask&groups[i])!=0)toggle("    ↻ Wiederholen",(loopBits&groups[i])!=0,(v,on)->{
                loopBits=on?loopBits|groups[i]:loopBits&~groups[i];render();
            });
        }
        if(mask!=0)toggle("↻ Alle ausgewählten wiederholen",(loopBits&mask)==mask,(v,on)->{
            loopBits=on?mask:0;render();
        });
        info("Tempo (nur Bot, nicht Spiel)");
        final int[] speedValues={1,2,4,6};
        choices(strip(),new String[]{"1×","2×","4×","6×"},speed==1?0:speed==2?1:speed==4?2:3,i->{speed=speedValues[i];prefs.edit().putInt("tempo7",speed).apply();render();});
        if((mask&Routine.bit(Policy.BATTLE))!=0){
            info("Solo-Kämpfe pro Sitzung");
            final int[] limits={1,3,6,12};
            choices(strip(),new String[]{"1","3","6","12"},limit==1?0:limit==3?1:limit==6?2:3,i->{limit=limits[i];render();});
        }
        launchButton=line("▶ Start",true,()->{
            if(mask==0)return;
            begin(Routine.next(mask,-1),Integer.bitCount(mask)>1);
        });
        refreshStart();
        line("Diagnose kopieren",false,()->{
            android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            if(cm!=null){cm.setPrimaryClip(android.content.ClipData.newPlainText("TCG Help Diagnose",prefs.getString("diagnostic","")+"\n"+prefs.getString("ocr_summary","")+"\n"+prefs.getString("history","")));
                Toast.makeText(this,"Diagnose kopiert",Toast.LENGTH_SHORT).show();}
        });
    }
    private void startRecording(){
        if(busy||teaching||!allowed()||recorder==null)return;
        if(running)stop("Lernmodus");
        if(recorder.pending()>0){say("Lernspeicher wird verarbeitet");return;}
        recorder.start(Policy.PACK);
        visible();
    }
    void recordChanged(){visible();}
    void recordFinished(String text){say(text);expanded=true;refreshControls();visible();}
    interface RecordResult {void finished(boolean stored,String reason);}
    void processRecording(Bitmap image,List<Policy.Line> nativeText,int mode,String session,int order,float[] path,long duration,RecordResult callback){
        worker.execute(()->{
            boolean stored=false;String reason="";
            try{
                ArrayList<Policy.Line> lines=new ArrayList<>(nativeText);
                List<Policy.Line> result=boundedOcr(image,1750);if(result!=null)lines.addAll(result);
                String block=Policy.blockReason(lines);
                if(block!=null)reason=block;
                else if(Policy.multiplayer(lines)){
                    Policy.Action a=Policy.choose(lines,Policy.BATTLE,false,false,new HashSet<>());
                    if(mode!=Policy.BATTLE||a==null||!a.id.equals("solo")||Math.abs(a.x-path[0])>.1f||Math.abs(a.y-path[1])>.07f)reason="Mehrspieler";
                }
                if(reason.isEmpty()&&mode==Policy.WONDER&&Policy.wonderEmpty(lines))reason="Keine Ausdauer";
                if(reason.isEmpty()){
                    VisualRule rule=VisualRule.record(image,mode,session,order,path,duration,lines);
                    VisualRule.appendRecord(this,rule);stored=true;
                }
            }catch(Throwable ex){reason="Lernspeicherung fehlgeschlagen";}
            finally{image.recycle();}
            final boolean ok=stored;final String result=reason;h.post(()->callback.finished(ok,result));
        });
    }
    private Button smallButton(String text,boolean primary){
        Button b=Ui.button(this,text,primary);b.setTextSize(12);b.setMinimumHeight(0);b.setMinHeight(Ui.dp(this,35));b.setMinimumWidth(0);b.setMinWidth(0);b.setPadding(Ui.dp(this,9),Ui.dp(this,6),Ui.dp(this,9),Ui.dp(this,6));return b;
    }
    private ForegroundGate.State foreground(){
        PowerManager power=(PowerManager)getSystemService(POWER_SERVICE);
        KeyguardManager keyguard=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);
        if(power==null||keyguard==null||!power.isInteractive()||keyguard.isKeyguardLocked())return ForegroundGate.State.LOCKED;
        String rootPkg=null;AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root!=null){try{if(root.getPackageName()!=null)rootPkg=root.getPackageName().toString();}finally{root.recycle();}}
        List<String> apps=new ArrayList<>();
        for(AccessibilityWindowInfo win:getWindows()){
            try{if(win.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION||(!win.isActive()&&!win.isFocused()))continue;
                AccessibilityNodeInfo r=win.getRoot();if(r==null){apps.add(null);continue;}
                try{apps.add(r.getPackageName()==null?null:r.getPackageName().toString());}finally{r.recycle();}
            }finally{win.recycle();}
        }
        return ForegroundGate.classify(rootPkg,apps,Policy.TARGET,getPackageName(),false);
    }
    boolean allowed(){return foreground()==ForegroundGate.State.TARGET;}
    private void pauseForeground(int g){
        if(!running||g!=generation)return;
        busy=false;ForegroundGate.State state=foreground();
        if(state==ForegroundGate.State.TARGET){foregroundWait.reset();schedule(350);return;}
        if(foregroundWait.stop(state,SystemClock.elapsedRealtime())){
            stop(state==ForegroundGate.State.OTHER?"Andere App im Vordergrund":state==ForegroundGate.State.LOCKED?"Bildschirm gesperrt":"Pocket-Fenster nicht bestätigt");return;
        }
        say(state==ForegroundGate.State.OTHER?"App-Wechsel · warte":"Pocket-Fenster lädt · warte");schedule(500);visible();
    }
    private void visible(){
        if(overlay==null)return;
        boolean show=!teaching&&!capturing&&(recorder==null||!recorder.active())&&allowed();
        if(show&&overlay.getVisibility()!=View.VISIBLE&&!running)overlay.post(()->place(window.x,window.y));
        overlay.setVisibility(show?View.VISIBLE:View.GONE);
    }
    private void say(String s){
        if(title!=null)title.setText((running?speed+"× · ":"")+(s.length()>96?s.substring(0,96):s));
        getSharedPreferences("pilot_status",0).edit().putString("last",s).apply();
    }
    private void begin(int selected,boolean all) {
        if(busy||capturing||teaching||!allowed()||(recorder!=null&&(recorder.active()||recorder.pending()>0))){say("Warte auf aktuelles Spielfenster");return;}
        rules=Collections.emptyList();
        generation++;phase=selected;allModes=all;cycle.start(mask,loopBits);loopMode=cycle.repeats(phase);
        preview=false;oneStep=false;
        handoff.active=false;lastProgress=sessionStart=SystemClock.elapsedRealtime();loop.reset();foregroundWait.reset();pending=null;captureFailures=0;recoveryAttempts=0;notAllowedSince=0;
        history((preview?"Prüfung":oneStep?"Einzelschritt":loopMode?"Loop":"Start")+" · "+(all?Routine.summary(mask):Policy.modeName(phase)));
        actions=misses=confirm=attempts=startedBattles=0;solo=false;battleStarted=false;
        previous=null;previousScreen=null;lastTappedScreen=null;lastTapId="";
        visited.clear();battleScreens.clear();sequence.clear();preferredSession=latestSession(phase);
        running=true;expanded=false;refreshControls();
        say(Policy.modeName(phase)+(loopMode?" · Loop läuft":" · läuft"));
        schedule(80);
    }
    private String latestSession(int selected){
        for(int i=rules.size()-1;i>=0;i--){VisualRule r=rules.get(i);if(r.recorded()&&LearningLogic.modeMatches(selected,r.phase))return r.session;}
        return "";
    }
    private void resetPhase(int next){
        lastProgress=SystemClock.elapsedRealtime();phase=next;loopMode=cycle.repeats(next);pending=null;misses=0;confirm=0;previous=null;previousScreen=null;lastTappedScreen=null;lastTapId="";
        attempts=0;recoveryAttempts=0;visited.clear();solo=false;battleStarted=false;sequence.clear();
        preferredSession=latestSession(phase);
    }
    private void finishPhase(String why){finishPhase(why,false);}
    private void finishPhase(String why, boolean exhausted){
        if(preview||oneStep){stop(why);return;}
        history(Policy.modeName(phase)+" · "+why);
        int next=cycle.advance(phase,actions,startedBattles>=limit);
        if(next<0){stop(why);return;}
        if(next!=phase||phase!=Policy.BATTLE)handoff.begin();
        resetPhase(next);
        say(why+" · "+Policy.modeName(next)+" in "+cycle.delay/1000+" s");schedule(cycle.delay);
    }
    void stop(String reason){
        if(recorder!=null&&recorder.active())recorder.stop(reason);
        if(running)history(reason+" · "+actions+" Gesten");
        running=false;generation++;busy=false;pending=null;confirm=0;previous=null;previousScreen=null;foregroundWait.reset();
        expanded=true;refreshControls();
        say(reason+" · "+actions);schedule(500);visible();
    }
    void clearLearned(){
        if(recorder!=null&&recorder.pending()>0){say("Lernspeicherung läuft");return;}
        stop("Regeln zurückgesetzt");VisualRule.clear(this);
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        h.removeCallbacks(windowUpdate);h.postDelayed(windowUpdate,100);
        // No per-event delayed stop: a brief overlay/root transition isn't leaving the game.
        // Tick and actual dispatch independently require foreground evidence.
    }
    @Override public void onInterrupt(){stop("Unterbrochen");}
    @Override public void onDestroy(){
        running=false;generation++;instance=null;if(recorder!=null&&recorder.active())recorder.stop("Unterbrochen");h.removeCallbacksAndMessages(null);
        if(overlay!=null)try{wm.removeView(overlay);}catch(Exception ignored){}
        if(worker!=null)worker.shutdown();
        if(ocrWorker!=null){ocrWorker.execute(()->ocr.close());ocrWorker.shutdown();}
        super.onDestroy();
    }
    private void schedule(long ms){h.removeCallbacks(tick);h.postDelayed(tick,ms);}
    List<Policy.Line> nativeLines(int width,int height){
        List<Policy.Line> out=new ArrayList<>();AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root!=null){try{if(Policy.TARGET.contentEquals(root.getPackageName()==null?"":root.getPackageName())){walk(root,out,width,height,0);return out;}}finally{root.recycle();}}
        for(AccessibilityWindowInfo win:getWindows()){
            try{if(win.getType()!=AccessibilityWindowInfo.TYPE_APPLICATION||(!win.isActive()&&!win.isFocused()))continue;
                AccessibilityNodeInfo r=win.getRoot();if(r!=null)try{if(Policy.TARGET.contentEquals(r.getPackageName()==null?"":r.getPackageName())){walk(r,out,width,height,0);return out;}}finally{r.recycle();}
            }finally{win.recycle();}
        }return out;
    }
    private void walk(AccessibilityNodeInfo n,List<Policy.Line> out,int w,int h,int depth){
        if(n==null||depth>24||out.size()>150)return;
        Rect b=new Rect();n.getBoundsInScreen(b);
        String t=n.getText()==null?"":n.getText().toString();
        if(t.isEmpty()&&n.getContentDescription()!=null)t=n.getContentDescription().toString();
        if(!t.trim().isEmpty()&&b.width()>0&&b.height()>0&&n.isVisibleToUser())out.add(new Policy.Line(t,b.exactCenterX()/w,b.exactCenterY()/h,100));
        for(int i=0;i<n.getChildCount()&&i<80;i++){AccessibilityNodeInfo ch=n.getChild(i);if(ch!=null)try{walk(ch,out,w,h,depth+1);}finally{ch.recycle();}}
    }
    private void tick(){
        visible();
        if(running&&busy&&SystemClock.elapsedRealtime()-busySince>=45000){
            capturing=false;stop("Zeitüberschreitung bei Bild oder Geste");return;
        }
        if(!running||busy||teaching||(recorder!=null&&recorder.active())){schedule(550);return;}
        if(!allowed()){pauseForeground(generation);return;}
        foregroundWait.reset();notAllowedSince=0;
        if(actions>=500||SystemClock.elapsedRealtime()-sessionStart>45*60*1000L){stop("Sitzungslimit erreicht");return;}
        if(!handoff.active&&phase==Policy.BATTLE&&!battleStarted&&startedBattles>=limit){finishPhase("Solo-Limit erreicht",true);return;}
        busy=true;busySince=SystemClock.elapsedRealtime();int g=generation;
        schedule(46000);
        capture(new Capture(){
            public void success(Bitmap b){
                if(!running||g!=generation){b.recycle();return;}
                if(!allowed()){b.recycle();pauseForeground(g);return;}
                if(b.getWidth()>=b.getHeight()){b.recycle();busy=false;stop("Hochformat erforderlich");return;}
                List<Policy.Line> nativeText=nativeLines(b.getWidth(),b.getHeight());
                final int currentPhase=phase;final List<VisualRule> currentRules=new ArrayList<>(rules);
                final Set<String> already=new HashSet<>(visited);
                // Only a recognition hypothesis, never commit this to visited before confirmation.
                if(battleStarted)already.add("battle-start");
                if(currentPhase==Policy.WONDER&&pending!=null&&pending.action.id.equals("wonder-confirm"))already.add("wonder-confirm");
                if(currentPhase==Policy.WONDER&&pending!=null&&WonderRoute.offer(pending.action.id))already.add("wonder-active");
                if(pending!=null&&pending.action.id.equals("tear"))already.add("tear");
                if(pending!=null&&LoopControl.isNavigation(pending.action.id))already.add(pending.action.id);
                if(pending!=null&&(pending.action.id.equals("pack-open")||pending.action.id.equals("pack-free")))already.add("pack-open");
                final Map<String,Integer> cursors=new HashMap<>(sequence);
                final String preferred=preferredSession;
                final boolean fighting=battleStarted,atSolo=solo,round=true,repeat=loopMode;
                final int missed=misses;
                worker.execute(()->{
                    ArrayList<Policy.Line> lines=new ArrayList<>(nativeText);
                    boolean ocrOk;String error=null;
                    long began=SystemClock.elapsedRealtime();
                    Policy.Action quick=null;
                    try{quick=Navigation.fast(b,currentPhase,already,fighting);}catch(RuntimeException ignored){}
                    // OCR is needed inside menus; never let a fast icon skip purchase checks.
                    List<Policy.Line> result=boundedOcr(b,21000,currentPhase,already);ocrOk=result!=null;if(ocrOk)lines.addAll(result);
                    // Pure, independently verified navigation is safe without OCR;
                    // a purchase/claim/pack-open cannot use this shortcut.
                    if(quick!=null&&!ocrOk&&nativeText.isEmpty()&&!LoopControl.isNavigation(quick.id)&&!quick.id.equals("timer"))quick=null;
                    if(currentPhase==Policy.WONDER&&!Policy.wonderEmpty(lines)&&Policy.blockReason(lines)==null&&(Policy.wonderContext(lines)||already.contains("wonder-menu")||already.contains("wonder-active"))){
                        try{lines.addAll(Navigation.wonderVision(b,lines,already));}catch(RuntimeException ignored){}
                    }
                    byte[] signature=null;VisualRule candidate=null;
                    try{
                        signature=VisualRule.whole(b);byte[] detail=currentRules.isEmpty()?null:VisualRule.detail(b);int[] ctx=LearningLogic.hashContext(lines);
                        float best=0;final int available=currentPhase==Policy.WONDER?Policy.availableWonder(lines):-1;
                        if(!currentRules.isEmpty()&&quick==null&&Policy.blockReason(lines)==null&&!Policy.multiplayer(lines))for(VisualRule r:currentRules){
                            if(!LearningLogic.modeMatches(currentPhase,r.phase)||already.contains("learned:"+r.id))continue;
                            if(available>=0&&r.priority>available)continue;
                            if(r.recorded()&&r.order<=cursors.getOrDefault(r.session+":"+r.phase,0))continue;
                            float score=r.match(b,signature,detail,ctx,ocrOk&&!lines.isEmpty());
                            if(score<=0)continue;
                            boolean same=r.recorded()&&r.session.equals(preferred);
                            boolean bestSame=candidate!=null&&candidate.recorded()&&candidate.session.equals(preferred);
                            if(candidate==null||LearningLogic.prefer(same,r.order,score,r.priority,bestSame,candidate.order,best,candidate.priority,currentPhase)){best=score;candidate=r;}
                        }
                    }catch(Exception e){error="Bilderkennung fehlgeschlagen";}
                    Policy.Action found=quick;
                    try{
                      Policy.Action textAction=Policy.choose(lines,currentPhase,atSolo,fighting,already,repeat);
                      if(quick==null&&(textAction==null||LoopControl.isNavigation(textAction.id)&&!SafetyGate.strongSafeTarget(textAction,lines,false)||textAction.id.equals("tear")))
                        found=Navigation.scan(b,currentPhase,already,fighting,atSolo,round,missed,lines);
                    }catch(Exception e){error="Symbolsuche fehlgeschlagen";}
                    final Policy.Action icon=found;final boolean fast=quick!=null;final long elapsed=SystemClock.elapsedRealtime()-began;
                    final VisualRule match=candidate;final byte[] sig=signature;final String err=error;final boolean recognized=!lines.isEmpty();final float confidence=bestScore(match,b,signature,lines,recognized);
                    h.post(()->{try{
                        if(!running||g!=generation)return;
                        if(!allowed()){pauseForeground(g);return;}
                        if(err!=null){busy=false;if(++captureFailures<=3){say(err+" · neuer Versuch");schedule(1300);}else stop(err);return;}
                        captureFailures=0;
                        getSharedPreferences("pilot_status",0).edit().putString("diagnostic",Policy.modeName(phase)+" · "+elapsed+" ms · "+lines.size()+" Textzeilen · "+(recognized?"OCR aktiv":"nur Bildvergleich")+" · "+(icon!=null?icon.label:match==null?"kein Symboltreffer":"Lernregel "+Math.round(confidence*100)+"%")).apply();
                        StringBuilder ocrText=new StringBuilder();for(Policy.Line l:lines){if(ocrText.length()>800)break;if(l.confidence>=55)ocrText.append(l.n).append(" | ");}
                        prefs.edit().putString("ocr_summary",ocrText.toString()).apply();
                        evaluate(b,lines,sig,match,g,recognized,icon,fast);
                    }catch(Exception e){if(running&&g==generation){busy=false;stop("Erkennungsfehler");}}
                    finally{b.recycle();}});
                });
            }
            public void fail(int code){if(!running||g!=generation)return;busy=false;if(code==-2||!allowed()){pauseForeground(g);return;}if(++captureFailures<=4){say("Screenshot-Wiederholung "+captureFailures);schedule(1200);}else stop("Screenshot nicht möglich ("+code+")");}
        });
    }
    private List<Policy.Line> boundedOcr(Bitmap image,long timeoutMs){return boundedOcr(image,timeoutMs,-1,Collections.emptySet());}
    private List<Policy.Line> boundedOcr(Bitmap image,long timeoutMs,int phase,Set<String> seen){
        if(SystemClock.elapsedRealtime()<ocrRetryAfter||ocrWorker==null||ocrWorker.isShutdown()||!ocrBusy.compareAndSet(false,true))return null;
        final Bitmap copy;
        try{
            int w=Math.min(900,image.getWidth()),ht=Math.max(1,Math.round(image.getHeight()*w/(float)image.getWidth()));
            Bitmap scaled=Bitmap.createScaledBitmap(image,w,ht,true);
            if(scaled==image)copy=image.copy(Bitmap.Config.ARGB_8888,false);else copy=scaled;
        }catch(Throwable e){ocrBusy.set(false);return null;}
        Future<List<Policy.Line>> f;
        try{f=ocrWorker.submit(()->{try{return ocr.scan(copy,phase,seen);}catch(Throwable e){ocrRetryAfter=SystemClock.elapsedRealtime()+15000;return null;}finally{copy.recycle();ocrBusy.set(false);}});}
        catch(Exception e){copy.recycle();ocrBusy.set(false);return null;}
        try{return f.get(timeoutMs,TimeUnit.MILLISECONDS);}
        catch(TimeoutException e){return null;}catch(Exception e){return null;}
    }
    private float bestScore(VisualRule r,Bitmap b,byte[] sig,List<Policy.Line> lines,boolean recognized){
        if(r==null||sig==null)return 0;try{return r.match(b,sig,VisualRule.detail(b),LearningLogic.hashContext(lines),recognized);}catch(Exception e){return 0;}
    }
    private void evaluate(Bitmap b,List<Policy.Line> lines,byte[] sig,VisualRule visual,int g,boolean recognized,Policy.Action icon,boolean fast){
        String guard=Policy.blockReason(lines);
        if(guard!=null){busy=false;pending=null;history(guard+SafetyGate.describe(lines));stop(guard);return;}
        if(pending!=null){
            Pending p=pending;
            Set<String> projected=phase==Policy.WONDER?WonderRoute.preview(visited,p.action.id):visited;
            Policy.Action candidate=Policy.choose(lines,phase,solo,battleStarted,projected,loopMode);
            if(candidate==null&&phase!=Policy.WONDER)candidate=icon;
            if(phase==Policy.WONDER&&p.action.id.equals("wonder-confirm")&&icon!=null&&icon.id.equals("pick-card"))candidate=icon;
            boolean readable=lines.stream().filter(l->l.confidence>=62&&l.n.length()>=3).count()>=3;
            boolean changedAction=candidate!=null&&(!candidate.id.equals(p.action.id)||Math.abs(candidate.x-p.action.x)>.05f||Math.abs(candidate.y-p.action.y)>.04f);
            if(candidate==null&&readable&&LoopControl.isNavigation(p.action.id))changedAction=true;
            float similarity=VisualRule.score(sig,p.before),patchSimilarity=VisualRule.score(VisualRule.patch(b,p.action.x,p.action.y),p.beforePatch);
            boolean stable=p.last!=null&&VisualRule.score(sig,p.last)>.91; p.last=sig;
            TransitionGuard.Result result=TransitionGuard.decide(p.action,lines,similarity,patchSimilarity,stable,changedAction,SystemClock.elapsedRealtime()-p.since);
            if(p.action.id.equals("wonder-menu")&&WonderList.present(lines)&&(stable||similarity<.958f))
                result=TransitionGuard.Result.CONFIRMED;
            if(similarity<.958f&&candidate!=null&&(
                 (p.action.id.equals("pack-open")||p.action.id.equals("pack-free"))&&candidate.id.equals("tear")||
                 p.action.id.equals("wonder-confirm")&&candidate.id.equals("pick-card")))result=TransitionGuard.Result.CONFIRMED;
            if(result==TransitionGuard.Result.UNCONFIRMED&&LoopControl.isNavigation(p.action.id)&&SystemClock.elapsedRealtime()-p.since<35000)result=TransitionGuard.Result.WAIT;
            if(result==TransitionGuard.Result.WAIT){busy=false;say("Warte auf "+p.action.label+" · Ziel noch nicht bestätigt");schedule(750);return;}
            pending=null;
            if(result==TransitionGuard.Result.RETRY_NAVIGATION&&!handoff.active&&recoveryAttempts<2){
                lastTapId=p.action.id;recoverNavigation();busy=false;return;
            }
            if(result!=TransitionGuard.Result.CONFIRMED&&handoff.active){busy=false;handoff.frames=6;schedule(800);return;}
            if(result!=TransitionGuard.Result.CONFIRMED){busy=false;history("Ziel unbelegt: "+p.action.label+" · Bild "+Math.round(similarity*100)+"%");stop("Übergang nicht bestätigt: "+p.action.label);return;}
            busy=false; schedule(450);commitAction(p.action,p.before,p.learned);return;
        }
        boolean returning=handoff.active;
        boolean homeHint=!WonderRoute.missions(lines)&&fast&&icon!=null&&Arrays.asList("battle-menu","pack-menu","wonder-menu","missions","gifts").contains(icon.id);
        if(returning&&handoff.ready(lines,homeHint)){
            history("Startseite bestätigt · "+Policy.modeName(phase));
            resetPhase(phase);busy=false;schedule(350);return;
        }
        if(returning&&handoff.homeFrames>0){busy=false;say("Prüfe Startseite");schedule(600);return;}
        if(returning&&handoff.frames>6){
            busy=false;say("Bitte Pocket-Startseite öffnen · warte");schedule(2200);return;
        }
        if(!returning&&!battleStarted&&SystemClock.elapsedRealtime()-lastProgress>100000){
            busy=false;finishPhase("Kein bestätigter Fortschritt");return;
        }
        if(!returning){
        if((phase==Policy.MISSIONS||phase==Policy.GIFTS)&&SafetyGate.homeEvidence(lines)&&(visited.contains("return")||visited.contains("reward-closed")&&visited.contains("claimed"))){busy=false;finishPhase("Belohnungsmenü beendet",true);return;}
        if(phase==Policy.BATTLE&&Policy.exact(lines,"auto an","auto on","autokampf an","auto battle on","automatisch an")!=null)visited.add("auto");
        if(phase==Policy.PACK&&(Policy.packAvailable(lines)||Policy.packMaxOnDetail(lines,visited)))visited.add("pack-free-context");
        if(phase==Policy.WONDER&&WonderRoute.missions(lines)){
            history("Tagesmissionen offen · zurück zur Startseite");handoff.begin();resetPhase(phase);busy=false;schedule(250);return;
        }
        if(phase==Policy.GIFTS&&Handoff.emptyGifts(lines)&&Handoff.exit(lines)==null){busy=false;finishPhase("Geschenkbox leer",true);return;}
        if(phase==Policy.WONDER&&visited.contains("wonder-menu")&&!visited.contains("wonder-active")&&!visited.contains("pick-card")&&SafetyGate.homeEvidence(lines)){visited.remove("wonder-menu");}
        if(phase==Policy.WONDER&&!visited.contains("pick-card")&&!visited.contains("wonder-active")&&Policy.wonderEmpty(lines)){busy=false;finishPhase("Keine Wunder-Ausdauer",true);return;}
        String blocked=Policy.blockReason(lines);
        if(blocked!=null){busy=false;stop(blocked);return;}
        if(phase==Policy.BATTLE&&Policy.confirmedSoloContext(lines)&&!Policy.multiplayer(lines))solo=true;
        if(phase==Policy.BATTLE&&!battleStarted&&Policy.soloBoard(lines)&&(solo||Policy.exact(lines,"auto aus","auto off","auto an","auto on","autokampf aus","auto battle off")!=null)){solo=true;battleStarted=true;visited.add("auto-started-board");}
        if(phase==Policy.BATTLE&&battleStarted&&visited.contains("battle-result")&&Policy.soloLobby(lines,solo)){
            battleStarted=false;visited.remove("auto");visited.remove("loot-stage");visited.remove("event-menu");
            visited.remove("battle-end");visited.remove("battle-result");visited.remove("battle-start");loop.progress();
            if(startedBattles>=limit||!loopMode||allModes){busy=false;finishPhase(startedBattles>=limit?"Solo-Limit erreicht":"Solo beendet",true);return;}
        }
        }
        Policy.Action action=returning?Handoff.exit(lines):Policy.choose(lines,phase,solo,battleStarted,visited,loopMode);
        if(returning){
            if(action==null&&icon!=null&&(icon.id.equals("home")||icon.id.equals("return")&&WonderRoute.missions(lines))&&!Policy.multiplayer(lines))action=icon;
            icon=null;visual=null;fast=false;
            if(action==null){busy=false;misses++;say("Suche Startseite · "+handoff.frames+"/6");schedule(1200);return;}
        }
        VisualRule chosen=null;
        if(fast&&icon!=null&&icon.id.equals("timer")&&action==null){busy=false;finishPhase("Booster-Timer erkannt",true);return;}
        if(icon!=null&&icon.id.equals("timer"))icon=null;
        if(icon!=null&&(action==null||icon.id.equals(action.id)))action=icon;
        final boolean verifyFast=fast&&icon!=null&&action==icon;
        if(action==null&&visual!=null&&recognized&&!visited.contains("learned:"+visual.id)&&misses>=2){
            if(phase!=Policy.BATTLE||solo&&Policy.lootScreen(lines)){
                action=visual.action();chosen=visual;
            }
        }
        if(phase==Policy.WONDER&&action!=null&&action.id.equals("pick-card")&&!WonderRoute.canPick(lines,visited))action=null;
        String veto=SafetyGate.actionBlock(action,lines);if(veto!=null){busy=false;history(veto+SafetyGate.describe(lines));stop(veto);return;}
        if(action!=null)prefs.edit().putString("diagnostic",Policy.modeName(phase)+" · erkannt: "+action.label+" ("+Math.round(action.x*100)+"%, "+Math.round(action.y*100)+"%)").apply();
        if(action!=null&&action.start&&startedBattles>=limit){busy=false;finishPhase("Solo-Limit erreicht",true);return;}
        if(action!=null&&action.start&&!loopMode){
            for(byte[] used:battleScreens)if(VisualRule.score(sig,used)>.95f){action=null;break;}
        }
        if(action==null){
            previous=null;confirm=0;misses++;busy=false;
            // A gesture acknowledgement does not mean the menu actually changed.
            if(misses>=4&&lastTappedScreen!=null&&LoopControl.isNavigation(lastTapId)&&recoveryAttempts<2&&
                SystemClock.elapsedRealtime()-lastInput>2200&&VisualRule.score(sig,lastTappedScreen)>.965f){
                recoverNavigation();return;
            }
            if(misses>=LoopControl.missLimit(phase,battleStarted,visited)){
                if(battleStarted){stop("Solo-Ergebnis nicht eindeutig · keine neue Eingabe");return;}
                finishPhase(recognized?"Keine weitere sichere "+Policy.modeName(phase)+"-Aktion":"Bild und Text unklar");
                return;
            }
            if(phase==Policy.WONDER){
                String stage=visited.contains("pick-card")?"Ergebnis":visited.contains("wonder-confirm")?"Kartenrückseiten":visited.contains("wonder-active")?"Bestätigung":visited.contains("wonder-menu")?"Angebot mit Kosten":"Wunderwahl-Menü";
                if(misses==1||misses==4)history("Warte auf "+stage+" · OCR "+(recognized?"aktiv":"ohne Text"));
                say("Suche "+stage+" · "+misses);
            }else if(battleStarted) say("Solo · warte auf Auto/Ergebnis");
            else say(Policy.modeName(phase)+" · "+(recognized?"suche":"kein sicherer Treffer")+" ("+misses+")");
            schedule(LoopControl.searchDelay(speed,battleStarted));return;
        }
        misses=0;
        byte[] currentPatch=VisualRule.patch(b,action.x,action.y);
        if(previous!=null&&previous.id.equals(action.id)&&Math.abs(previous.x-action.x)<.045f&&Math.abs(previous.y-action.y)<.030f&&
            VisualRule.score(currentPatch,previousPatch)>.91f&&VisualRule.score(sig,previousScreen)>.84f)confirm++;
        else confirm=SafetyGate.strongSafeTarget(action,lines,verifyFast)?2:1;
        previous=action;previousScreen=sig;previousPatch=currentPatch;
        if(confirm<2){busy=false;say("Prüfe: "+action.label);schedule(LoopControl.confirmDelay(speed));return;}
        previous=null;confirm=0;Policy.Action picked=action;final VisualRule matchedRule=chosen;
        byte[] fullDetail=matchedRule==null?null:VisualRule.detail(b);byte[] patch=VisualRule.patch(b,picked.x,picked.y);
        say("Prüfe Ziel: "+picked.label);
        // Verify the live screen again after OCR: don't tap if it changed.
        capture(new Capture(){
            public void success(Bitmap now){
                try{
                    if(!running||g!=generation)return;
                    if(!allowed()){pauseForeground(g);return;}
                    if(verifyFast){
                        Policy.Action check=Navigation.fast(now,phase,visited,battleStarted);
                        if(check==null||!check.id.equals(picked.id)){busy=false;pause(700);return;}
                    }
                    float contextThreshold=(picked.id.equals("pack-open")||picked.id.equals("pack-free")||picked.start||picked.id.startsWith("wonder-cost-")||picked.id.equals("wonder-confirm")||picked.id.equals("shop-free"))?.91f:.84f;
                    if(VisualRule.score(sig,VisualRule.whole(now))<(matchedRule!=null?.967f:contextThreshold)||VisualRule.score(patch,VisualRule.patch(now,picked.x,picked.y))<(matchedRule!=null?.975f:.925f)||(matchedRule!=null&&VisualRule.score(fullDetail,VisualRule.detail(now))<.968f)){
                        busy=false;say("Bild geändert · prüfe neu");pause(700);return;
                    }
                    if(preview){busy=false;stop("Ziel "+picked.label+" · "+Math.round(picked.x*100)+"% / "+Math.round(picked.y*100)+"%");return;}
                    tap(picked,now.getWidth(),now.getHeight(),VisualRule.whole(now),VisualRule.patch(now,picked.x,picked.y),g,matchedRule);
                } finally{now.recycle();}
            }
            public void fail(int code){if(!running||g!=generation)return;busy=false;if(code==-2||!allowed())pauseForeground(g);else if(++captureFailures<=3){say("Screenshotprüfung wiederholen");schedule(950);}else stop("Screenshotprüfung fehlgeschlagen");}
        });
    }
    private void recoverNavigation(){
        visited.remove(lastTapId);if(lastTapId.equals("solo"))solo=false;
        lastTapId="";lastTappedScreen=null;attempts=0;misses=0;previous=null;confirm=0;
        recoveryAttempts++;history("Menü erneut prüfen · "+recoveryAttempts);say("Menü hängt · prüfe neu");schedule(1400);
    }
    private void tap(Policy.Action a,int w,int hgt,byte[] sig,byte[] patch,int g,VisualRule learned){
        if(!running||g!=generation)return;
        if(!allowed()){pauseForeground(g);return;}
        if(preview){busy=false;stop("Prüfmodus");return;}
        if(a.trajectory==null||a.trajectory.length<2||a.trajectory.length%2!=0){busy=false;stop("Geste ungültig");return;}
        for(float point:a.trajectory)if(!Float.isFinite(point)||point<0||point>=1){busy=false;stop("Ziel ungültig");return;}
        Path path=new Path();path.moveTo(a.trajectory[0]*w,a.trajectory[1]*hgt);
        for(int i=2;i<a.trajectory.length;i+=2)path.lineTo(a.trajectory[i]*w,a.trajectory[i+1]*hgt);
        GestureDescription.Builder builder=new GestureDescription.Builder();builder.addStroke(new GestureDescription.StrokeDescription(path,0,Math.max(65,Math.min(3000,a.duration))));
        // The small overlay is removed only for the actual gesture. This avoids
        // intercepting taps even when the target is under its former position.
        capturing=true;visible();
        h.postDelayed(()->{
            if(!running||g!=generation){capturing=false;visible();return;}
            if(preview||!allowed()){capturing=false;pauseForeground(g);return;}
            boolean accepted=dispatchGesture(builder.build(),new GestureResultCallback(){
                @Override public void onCompleted(GestureDescription ignored){
                    capturing=false;visible();
                    if(!running||g!=generation)return;
                    busy=false;
                    actions++;pending=new Pending(a,sig,patch,learned);
                    history(Policy.modeName(phase)+" › Geste gesendet: "+a.label);
                    say("Warte auf "+a.label);
                    schedule(LoopControl.actionDelay(speed,a.start,a.swipe(),a.id,learned!=null));
                }
                @Override public void onCancelled(GestureDescription ignored){capturing=false;visible();if(running&&g==generation){busy=false;if(++recoveryAttempts<=3){say("Geste abgebrochen · prüfe neu");schedule(1500);}else stop("Geste abgebrochen");}}
            },h);
            if(!accepted){capturing=false;visible();if(running&&g==generation){busy=false;stop("Tippen nicht verfügbar");}}
        },70);
    }
    private void commitAction(Policy.Action a,byte[] sig,VisualRule learned){
        lastProgress=SystemClock.elapsedRealtime();
        if(handoff.active){handoff.frames=6;history("Rückweg · "+a.label);return;}
        if(a.id.equals("home")){visited.clear();solo=false;battleStarted=false;sequence.clear();}
                    Flow.record(visited,a.id);
                    if(a.id.equals(lastTapId)&&lastTappedScreen!=null&&VisualRule.score(lastTappedScreen,sig)>.965f)attempts++;else attempts=1;
                    lastTapId=a.id;lastTappedScreen=sig;lastInput=SystemClock.elapsedRealtime();recoveryAttempts=0;
                    if(a.id.equals("pack-select")||a.id.equals("pack-skip")||a.id.equals("shop-menu")||a.id.equals("shop-gifts")||a.id.equals("shop-free")||a.id.equals("home")||a.id.equals("tear")||a.id.equals("missions")||a.id.equals("gifts")||a.id.equals("return")||a.id.equals("battle-menu")||a.id.equals("solo")||a.id.equals("event-menu")||a.id.equals("loot-stage")||a.id.equals("auto")||a.id.equals("pack-menu")||a.id.equals("wonder-menu")||a.id.startsWith("learned:"))visited.add(a.id);
                    if(learned!=null&&learned.recorded()){sequence.put(learned.session+":"+learned.phase,learned.order);preferredSession=learned.session;}
                    if(a.solo)solo=true;if(a.start){battleStarted=true;startedBattles++;visited.add("battle-start");battleScreens.add(sig);}
                    if(a.id.equals("result")){visited.add("battle-result");visited.add("battle-end");}
                    if(a.id.equals("shop-free"))loop.progress();
                    if(a.id.equals("wonder-confirm"))visited.add("wonder-confirm");
                    if(a.id.startsWith("wonder-cost-")||a.id.equals("wonder-confirm")||a.id.equals("wonder-free"))visited.add("wonder-active");
                    if(a.id.equals("pick-card")||a.id.equals("wonder-result"))visited.remove("wonder-active");
                    if(a.id.equals("pack-open")||a.id.equals("pack-free")){visited.add("pack-open");visited.remove("tear");visited.remove("pack-free-context");}
                    if(a.id.equals("wonder-result")){visited.remove("wonder-menu");loop.progress();finishPhase("Wunderwahl abgeschlossen",true);return;}
                    if(a.id.equals("pack-result")){visited.remove("pack-menu");visited.remove("pack-open");loop.progress();finishPhase("Gratisbooster abgeschlossen",true);return;}
                    if(a.id.equals("reward-close")){visited.add("reward-closed");loop.progress();if(phase==Policy.SHOP_FREE&&visited.contains("shop-free")){finishPhase("Gratisgeschenk abgeholt",true);return;}}
                    history(Policy.modeName(phase)+" › bestätigt: "+a.label);
                    say(a.label+" · "+actions);
    }
    interface Capture {void success(Bitmap b);void fail(int error);}
    void capture(Capture cb){
        long wait=365-(SystemClock.uptimeMillis()-lastShot);
        if(wait>90){h.postDelayed(()->capture(cb),wait-85);return;}
        capturing=true;visible();
        h.postDelayed(()->{
            if(!allowed()){capturing=false;visible();cb.fail(-2);return;}
            try{
                lastShot=SystemClock.uptimeMillis();
                takeScreenshot(Display.DEFAULT_DISPLAY,getMainExecutor(),new TakeScreenshotCallback(){
                    @Override public void onSuccess(ScreenshotResult r){
                        Bitmap copy=null,hardware=null;HardwareBuffer buffer=r.getHardwareBuffer();
                        try{hardware=Bitmap.wrapHardwareBuffer(buffer,r.getColorSpace());if(hardware!=null)copy=hardware.copy(Bitmap.Config.ARGB_8888,false);}
                        catch(Exception ignored){}finally{if(hardware!=null)hardware.recycle();buffer.close();}
                        capturing=false;visible();if(copy==null)cb.fail(-1);else cb.success(copy);
                    }
                    @Override public void onFailure(int err){capturing=false;visible();cb.fail(err);}
                });
            }catch(Exception e){capturing=false;visible();cb.fail(-1);}
        },95);
    }
    private void learnScreen(){
        if(busy||teaching||!allowed()||(recorder!=null&&(recorder.active()||recorder.pending()>0)))return;
        if(running)stop("Lernmodus");
        teaching=true;busy=true;visible();
        capture(new Capture(){
            public void success(Bitmap b){
                if(!allowed()){b.recycle();finishTeach("Spiel verlassen");return;}
                List<Policy.Line> nativeText=nativeLines(b.getWidth(),b.getHeight());
                worker.execute(()->{
                    String message=null;
                    try{
                        List<Policy.Line> lines=new ArrayList<>(nativeText);List<Policy.Line> recognized=boundedOcr(b,2600);if(recognized!=null)lines.addAll(recognized);
                        message=Policy.blockReason(lines);
                        if(message==null&&lines.isEmpty())message="Kein prüfbarer Bildschirmtext";
                        if(message==null){File f=new File(getCacheDir(),"training.png");try(FileOutputStream out=new FileOutputStream(f)){if(!b.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();}}
                    }catch(Throwable e){message="Lernaufnahme fehlgeschlagen";}
                    finally{b.recycle();}
                    final String msg=message;
                    h.post(()->{
                        if(msg!=null){finishTeach(msg);return;}
                        if(!allowed()){finishTeach("Spiel verlassen");return;}
                        try{
                            Intent i=new Intent(PilotService.this,TeachActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);startActivity(i);
                            finishTeach("Lernregel aufnehmen");
                        }catch(Exception e){finishTeach("Lernansicht nicht verfügbar");}
                    });
                });
            }
            public void fail(int error){finishTeach("Screenshot nicht möglich");}
        });
    }
    private void finishTeach(String text){
        teaching=false;busy=false;say(text);schedule(1000);visible();
    }
}
