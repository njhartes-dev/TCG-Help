package de.gizmo.tcg;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.File;

public class TeachActivity extends Activity {
    private Bitmap frame;
    private float tx=-1,ty=-1,ex=-1,ey=-1;
    private EditText name;
    private Spinner kind;
    private CheckBox verify;
    private Preview preview;
    private final String[] types={"Booster / Gratis","Wunderwahl / vorhandene Energie","Missionen / Gratis","Solo-Menü / Navigation","Solo-Kampf starten (Loot)","Solo-Auto / Ergebnis"};
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        File f=new File(getCacheDir(),"training.png");
        frame=BitmapFactory.decodeFile(f.getAbsolutePath());f.delete();
        if(frame==null){finish();return;}
        LinearLayout l=Ui.col(this);l.setBackgroundColor(Ui.BG);l.setPadding(Ui.dp(this,16),Ui.dp(this,10),Ui.dp(this,16),Ui.dp(this,10));
        Ui.put(l,Ui.text(this,"Kostenlose Aktion lernen",23,Ui.WHITE,true),0);
        Ui.put(l,Ui.text(this,"Tippe auf die Schaltfläche oder ziehe eine Wischgeste in der Vorschau.",13,Ui.MUTED,false),5);
        preview=new Preview();LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,0,1);pp.topMargin=Ui.dp(this,10);l.addView(preview,pp);
        name=new EditText(this);name.setSingleLine(true);name.setHint("Name, z. B. Geschenke");name.setTextColor(Ui.WHITE);Ui.put(l,name,4);
        kind=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,types);kind.setAdapter(adapter);Ui.put(l,kind,3);
        verify=new CheckBox(this);verify.setText("Diese Aktion ist kostenlos und verbraucht weder Gold noch Sanduhren. Vorhandene Wunder-Ausdauer ist erlaubt. Kämpfe nur Solo mit Loot.");verify.setTextColor(Ui.MUTED);verify.setTextSize(12);Ui.put(l,verify,2);
        LinearLayout row=new LinearLayout(this);Button cancel=Ui.button(this,"Abbrechen",false),save=Ui.button(this,"Speichern",true);
        row.addView(cancel,new LinearLayout.LayoutParams(0,-2,1));LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(0,-2,1);sp.leftMargin=Ui.dp(this,8);row.addView(save,sp);Ui.put(l,row,4);
        cancel.setOnClickListener(v->finish());save.setOnClickListener(v->store());setContentView(l);
    }
    private void store(){
        if(tx<.025||tx>.975||ty<.045||ty>.975||ex<.025||ex>.975||ey<.045||ey>.975){notice("Wähle die Schaltfläche in der Vorschau.");return;}
        if(!verify.isChecked()){notice("Bestätige, dass diese Aktion kostenlos ist.");return;}
        int k=kind.getSelectedItemPosition();
        String n=name.getText().toString().trim();if(n.length()<2)n=types[k];if(n.length()>60)n=n.substring(0,60);
        try{
            int mode=k==0?Policy.PACK:k==1?Policy.WONDER:k==2?Policy.MISSIONS:Policy.BATTLE;
            VisualRule.save(this,VisualRule.create(frame,n,mode,k>=3,k==4,tx,ty,ex,ey));
            Toast.makeText(this,"Regel gespeichert. Öffne den nächsten Bildschirm manuell.",Toast.LENGTH_LONG).show();
            finish();
        }catch(Exception e){notice(e.getMessage()==null?"Regel nicht gespeichert":e.getMessage());}
    }
    void notice(String t){new AlertDialog.Builder(this).setMessage(t).setPositiveButton("OK",null).show();}
    @Override public void onDestroy(){if(frame!=null)frame.recycle();super.onDestroy();}
    private class Preview extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        RectF dest=new RectF();
        Preview(){super(TeachActivity.this);setBackgroundColor(0xff081011);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);if(frame==null)return;
            float s=Math.min(getWidth()/(float)frame.getWidth(),getHeight()/(float)frame.getHeight()),w=frame.getWidth()*s,h=frame.getHeight()*s;
            dest.set((getWidth()-w)/2,(getHeight()-h)/2,(getWidth()+w)/2,(getHeight()+h)/2);
            c.drawBitmap(frame,null,dest,paint);
            if(tx>=0){
                float x=dest.left+tx*dest.width(),y=dest.top+ty*dest.height();
                paint.setColor(Ui.TEAL);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Ui.dp(TeachActivity.this,3));c.drawCircle(x,y,Ui.dp(TeachActivity.this,13),paint);float xx=dest.left+ex*dest.width(),yy=dest.top+ey*dest.height();c.drawLine(x,y,xx,yy,paint);c.drawCircle(xx,yy,Ui.dp(TeachActivity.this,7),paint);c.drawLine(x-20,y,x+20,y,paint);c.drawLine(x,y-20,x,y+20,paint);paint.setStyle(Paint.Style.FILL);
            }
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e){
            if(e.getAction()==MotionEvent.ACTION_DOWN&&dest.contains(e.getX(),e.getY())){
                tx=(e.getX()-dest.left)/dest.width();ty=(e.getY()-dest.top)/dest.height();ex=tx;ey=ty;invalidate();return true;
            }
            if((e.getAction()==MotionEvent.ACTION_MOVE||e.getAction()==MotionEvent.ACTION_UP)&&tx>=0&&dest.contains(e.getX(),e.getY())){
                ex=(e.getX()-dest.left)/dest.width();ey=(e.getY()-dest.top)/dest.height();invalidate();return true;
            }return true;
        }
    }
}
