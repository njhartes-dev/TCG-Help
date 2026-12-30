package de.gizmo.tcg;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.AlertDialog;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/**
 * An explicitly started, app-scoped teaching session.
 * The transparent window receives the user's single-finger gesture, captures its
 * pre-action game screen and then forwards the same path to the game.
 * No recording outside Pocket; no raw video or full screenshots are written.
 */
final class TrainingRecorder {
    private final PilotService service;
    private final Handler h;
    private final WindowManager wm;
    private FrameLayout root;
    private LinearLayout hud;
    private TextView status;
    private final ArrayList<Button> modeButtons=new ArrayList<>();
    private boolean active,inFlight,single;
    private int mode=Policy.PACK,index,saved,skipped,pending;
    private long started,downAt;
    private String session="";
    private final ArrayList<Float> points=new ArrayList<>();
    private final Runnable clock=this::updateClock;
    TrainingRecorder(PilotService s,Handler h,WindowManager wm){service=s;this.h=h;this.wm=wm;}
    boolean active(){return active;}
    int pending(){return pending+(inFlight?1:0);}
    void start(int initial){
        if(active||pending>0||!service.allowed())return;
        mode=initial;index=saved=skipped=0;started=SystemClock.elapsedRealtime();session=UUID.randomUUID().toString();
        root=new FrameLayout(service);root.setBackgroundColor(Color.TRANSPARENT);root.setFocusable(false);
        View touch=new View(service);touch.setBackgroundColor(Color.TRANSPARENT);
        root.addView(touch,new FrameLayout.LayoutParams(-1,-1));
        touch.setOnTouchListener((v,e)->handle(e));
        hud=Ui.col(service);hud.setPadding(Ui.dp(service,8),Ui.dp(service,6),Ui.dp(service,8),Ui.dp(service,8));hud.setBackground(Ui.bg(0xf0203033,12,service));
        status=Ui.text(service,"Lernen · 20:00",12,Ui.TEAL,true);status.setMaxLines(2);hud.addView(status);
        Ui.put(hud,Ui.text(service,"Nur Gratis, vorhandene Ausdauer und Solo-Loot vormachen.",11,Ui.MUTED,false),3);
        LinearLayout row1=new LinearLayout(service);LinearLayout row2=new LinearLayout(service);
        modeButtons.clear();
        addMode(row1,"Booster",Policy.PACK);
        addMode(row1,"Wunder",Policy.WONDER);
        addMode(row2,"Missionen",Policy.MISSIONS);
        addMode(row2,"Solo",Policy.BATTLE);
        hud.addView(row1);hud.addView(row2);
        Button done=Ui.button(service,"Aufnahme stoppen",true);done.setTextSize(13);done.setMinHeight(Ui.dp(service,36));done.setOnClickListener(v->stop("Aufnahme beendet"));Ui.put(hud,done,4);
        FrameLayout.LayoutParams hp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.START);
        hp.leftMargin=Ui.dp(service,8);hp.topMargin=Ui.dp(service,36);root.addView(hud,hp);
        status.setOnLongClickListener(v->{hp.gravity=hp.gravity==(Gravity.TOP|Gravity.START)?Gravity.BOTTOM|Gravity.START:Gravity.TOP|Gravity.START;hp.bottomMargin=Ui.dp(service,36);hud.setLayoutParams(hp);return true;});
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.START;
        try{wm.addView(root,p);active=true;inFlight=false;service.recordChanged();updateClock();}
        catch(Exception e){root=null;hud=null;service.recordFinished("Aufnahme-Overlay nicht verfügbar");}
    }
    private void addMode(LinearLayout row,String label,int value){
        Button b=Ui.button(service,label,value==mode);b.setTextSize(12);b.setMinHeight(Ui.dp(service,32));b.setMinimumHeight(0);b.setPadding(Ui.dp(service,9),Ui.dp(service,6),Ui.dp(service,9),Ui.dp(service,6));b.setTag(value);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.rightMargin=Ui.dp(service,4);p.topMargin=Ui.dp(service,3);row.addView(b,p);modeButtons.add(b);
        b.setOnClickListener(v->{if(!inFlight){mode=value;refreshModes();updateStatus();}});
    }
    private void refreshModes(){
        for(Button b:modeButtons){boolean selected=(Integer)b.getTag()==mode;b.setTextColor(selected?Ui.BG:Ui.WHITE);b.setBackground(Ui.bg(selected?Ui.TEAL:Ui.PANEL,13,service));}
    }
    private void updateStatus(){
        if(status==null)return;long left=Math.max(0,1200-(SystemClock.elapsedRealtime()-started)/1000);
        status.setText(String.format(Locale.GERMAN,"%s · %02d:%02d\n%d gelernt · %d geprüft · %d ausgelassen",Policy.modeName(mode),left/60,left%60,saved,pending,skipped));
    }
    private void updateClock(){
        h.removeCallbacks(clock);if(!active)return;
        if(!service.allowed()){stop("Pocket verlassen");return;}
        if(SystemClock.elapsedRealtime()-started>=20*60*1000L){stop("20 Minuten abgeschlossen");return;}
        if(index>=500){stop("500 Gesten aufgezeichnet");return;}
        updateStatus();h.postDelayed(clock,1000);
    }
    void stop(String reason){
        if(!active)return;
        active=false;h.removeCallbacks(clock);
        if(root!=null)try{wm.removeView(root);}catch(Exception ignored){}
        root=null;hud=null;status=null;
        service.recordFinished(reason+" · "+saved+" gespeichert"+(pending>0?" · "+pending+" in Prüfung":""));
    }
    private boolean handle(MotionEvent e){
        if(!active)return true;
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                single=!inFlight&&e.getPointerCount()==1;
                points.clear();downAt=e.getEventTime();
                if(single)addPoint(e.getRawX(),e.getRawY());return true;
            case MotionEvent.ACTION_POINTER_DOWN:single=false;return true;
            case MotionEvent.ACTION_MOVE:
                if(single){
                    // Store a compact path; raw coordinates remain screen-relative.
                    float x=e.getRawX(),y=e.getRawY();int n=points.size();
                    if(n<124&&(n==0||Math.hypot(x-points.get(n-2),y-points.get(n-1))>5))addPoint(x,y);
                }return true;
            case MotionEvent.ACTION_CANCEL:single=false;points.clear();return true;
            case MotionEvent.ACTION_UP:
                if(single&&!inFlight&&service.allowed()){
                    addPoint(e.getRawX(),e.getRawY());
                    float[] raw=new float[points.size()];for(int i=0;i<raw.length;i++)raw[i]=points.get(i);
                    long duration=Math.max(65,Math.min(3000,e.getEventTime()-downAt));single=false;points.clear();
                    captureAndForward(raw,duration,mode);
                }else{single=false;points.clear();}
                return true;
            default:return true;
        }
    }
    private void addPoint(float x,float y){points.add(x);points.add(y);}
    private void captureAndForward(float[] raw,long duration,int selected){
        if(!active||inFlight)return;
        inFlight=true;final String token=session;int seq=++index;
        if(hud!=null)hud.setVisibility(View.INVISIBLE);
        service.capture(new PilotService.Capture(){
            @Override public void success(Bitmap b){
                if(!active||!token.equals(session)||!service.allowed()){b.recycle();inFlight=false;if(active)stop("Pocket verlassen");return;}
                int w=b.getWidth(),ht=b.getHeight();if(w>=ht){b.recycle();inFlight=false;stop("Hochformat notwendig");return;}
                float[] path=new float[raw.length];
                for(int i=0;i<raw.length;i+=2){path[i]=raw[i]/w;path[i+1]=raw[i+1]/ht;}
                boolean valid=path.length>=4;
                for(float value:path)valid=valid&&value>=0&&value<=1&&Float.isFinite(value);
                if(!valid){b.recycle();inFlight=false;showHud();return;}
                List<Policy.Line> nativeLines=service.nativeLines(w,ht);
                // Temporarily remove the touch shield so the forwarded gesture reaches Pocket.
                if(root!=null)root.setVisibility(View.GONE);
                h.postDelayed(()->{
                    if(!active||!token.equals(session)||!service.allowed()){b.recycle();inFlight=false;if(active)stop("Pocket verlassen");else service.recordChanged();return;}
                    Path p=new Path();p.moveTo(raw[0],raw[1]);for(int i=2;i<raw.length;i+=2)p.lineTo(raw[i],raw[i+1]);
                    GestureDescription g=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,duration)).build();
                    boolean ok=service.dispatchGesture(g,new AccessibilityService.GestureResultCallback(){
                        @Override public void onCompleted(GestureDescription ignored){
                            inFlight=false;
                            if(!token.equals(session)){b.recycle();return;}
                            if(pending>=4){b.recycle();skipped++;showHud();return;}
                            pending++;showHud();
                            service.processRecording(b,nativeLines,selected,token,seq,path,duration,(stored,why)->{
                                pending=Math.max(0,pending-1);
                                if(stored)saved++;else skipped++;
                                if(active&&token.equals(session))updateStatus();
                                else service.recordFinished("Aufnahme · "+saved+" gespeichert · "+skipped+" ausgelassen"+(pending>0?" · "+pending+" in Prüfung":""));
                            });
                        }
                        @Override public void onCancelled(GestureDescription ignored){b.recycle();inFlight=false;skipped++;if(active)stop("Geste abgebrochen");else service.recordChanged();}
                    },h);
                    if(!ok){b.recycle();inFlight=false;skipped++;if(active)stop("Geste nicht verfügbar");else service.recordChanged();}
                },80);
            }
            @Override public void fail(int error){
                inFlight=false;skipped++;if(active)stop("Screenshotaufnahme fehlgeschlagen ("+error+")");else service.recordChanged();
            }
        });
    }
    private void showHud(){
        if(!active||root==null)return;root.setVisibility(View.VISIBLE);if(hud!=null)hud.setVisibility(View.VISIBLE);updateStatus();
    }
}
