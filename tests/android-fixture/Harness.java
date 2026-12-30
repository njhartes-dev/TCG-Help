package jp.pokemon.pokemontcgp;
import android.app.Activity;import android.os.*;import android.content.*;import android.graphics.*;import android.view.*;import android.util.Log;import java.io.*;
public class Harness extends Activity{
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().getDecorView().setSystemUiVisibility(5894|1024|512);setContentView(new Game(this,getIntent().getStringExtra("screen")));}
 static class Game extends View{
  Paint p=new Paint(3);String s="home";boolean packDone=false,wonderDone=false,missionDone=false,auto=false;Bitmap mission;
  Game(Context c,String init){super(c);if(init!=null)s=init;setContentDescription("Game View");try(InputStream f=c.getAssets().open("mission.jpg")){mission=BitmapFactory.decodeStream(f);}catch(Exception e){}Log.i("TCGFixture","stage="+s);}
  void text(Canvas c,String t,float x,float y,float sp){p.setColor(0xff283849);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(getWidth()*sp);c.drawText(t,x*getWidth(),y*getHeight(),p);}
  void button(Canvas c,String t,float x,float y,float w){p.setColor(0xff13c8c9);RectF r=new RectF((x-w/2)*getWidth(),(y-.032f)*getHeight(),(x+w/2)*getWidth(),(y+.032f)*getHeight());c.drawRoundRect(r,28,28,p);text(c,t,x,y+.007f,.046f);}
  void go(String n){s=n;Log.i("TCGFixture","stage="+s);invalidate();}
  @Override protected void onDraw(Canvas c){super.onDraw(c);c.drawColor(0xffedf5f8);
   switch(s){
    case "home":text(c,"LV 51",.13f,.06f,.06f);text(c,"Duale Fusion",.5f,.39f,.075f);text(c,"$",.5f,.44f,.055f);
      if(packDone)text(c,"Booster verfügbar in 11 Std 58 Min",.50f,.53f,.044f);
      button(c,"Wunderwahl",.27f,.68f,.42f);button(c,"Shop",.80f,.68f,.30f);button(c,"Missionen",.79f,.84f,.34f);button(c,"Geschenke",.80f,.12f,.33f);button(c,"Kampf",.68f,.935f,.33f);break;
    case "mission":if(mission!=null)c.drawBitmap(mission,null,new Rect(0,0,getWidth(),getHeight()),p);break;
    case "mission-reward":text(c,"Belohnung erhalten",.5f,.30f,.065f);text(c,"Du hast 3 Pack-Sanduhren erhalten",.5f,.43f,.04f);button(c,"OK",.5f,.81f,.5f);break;
    case "mission-finished":text(c,"Tages-Missionen",.5f,.10f,.075f);text(c,"Alle Belohnungen erhalten",.5f,.55f,.054f);button(c,"Schließen",.50f,.90f,.45f);break;
    case "gifts":text(c,"Geschenke",.5f,.12f,.075f);text(c,"Keine Geschenke zum Abholen",.5f,.48f,.05f);button(c,"Schließen",.5f,.90f,.45f);break;
    case "pack-detail":text(c,"Boosterpack",.5f,.13f,.075f);text(c,packDone?"Booster verfügbar in 11 Std 58 Min":"Du kannst ein Boosterpack öffnen",.5f,.65f,.046f);button(c,"Öffnen",.50f,.80f,.47f);break;
    case "pack-select":text(c,"Wähle ein Boosterpack",.50f,.18f,.06f);p.setColor(0xff55aacc);c.drawRect(.35f*getWidth(),.29f*getHeight(),.65f*getWidth(),.65f*getHeight(),p);text(c,"Duale Fusion",.5f,.46f,.052f);break;
    case "pack-tear":text(c,"Wische zum Öffnen",.5f,.18f,.065f);p.setColor(0xffff35e7);c.drawRect(.20f*getWidth(),.29f*getHeight(),.80f*getWidth(),.296f*getHeight(),p);break;
    case "pack-result":text(c,"Neue Karten",.5f,.15f,.075f);button(c,"Weiter",.5f,.82f,.47f);break;
    case "wonder-menu":text(c,"Wunderwahl",.5f,.12f,.075f);text(c,wonderDone?"Wunder-Ausdauer aktuell 0":"Wunder-Ausdauer aktuell 3",.5f,.20f,.052f);if(!wonderDone)button(c,"3 Energie",.70f,.45f,.40f);break;
    case "wonder-confirm":text(c,"Wunderwahl",.5f,.12f,.075f);text(c,"Wunder-Ausdauer aktuell 3",.5f,.22f,.054f);text(c,"Vorhandene Wunder-Ausdauer",.5f,.45f,.049f);button(c,"Bestätigen",.63f,.82f,.49f);break;
    case "wonder-pick":text(c,"Wähle eine Karte",.5f,.17f,.07f);button(c,"Karte 1",.5f,.46f,.42f);break;
    case "wonder-result":text(c,"Karte erhalten",.5f,.20f,.07f);button(c,"Weiter",.5f,.82f,.47f);break;
    case "battle-menu":text(c,"Kämpfe",.5f,.15f,.075f);button(c,"Solo",.28f,.73f,.42f);button(c,"Versus",.76f,.73f,.42f);break;
    case "solo-menu":text(c,"Solo",.5f,.12f,.075f);button(c,"Stufenkämpfe",.70f,.74f,.52f);button(c,"Zufallskämpfe",.25f,.62f,.48f);break;
    case "solo-stage":text(c,"Stufenkämpfe",.5f,.12f,.075f);button(c,"Anfänger",.5f,.70f,.48f);break;
    case "battle-rules":text(c,"Kampfregeln",.5f,.15f,.075f);button(c,auto?"Auto an":"Auto aus",.74f,.65f,.42f);button(c,"Kampf starten",.5f,.83f,.62f);break;
    case "battle-board":text(c,"Dein Zug",.5f,.20f,.074f);button(c,"Auto an",.80f,.12f,.30f);button(c,"Zug beenden",.70f,.85f,.48f);break;
    case "battle-victory":text(c,"Sieg",.5f,.29f,.095f);button(c,"Zum Fortfahren tippen",.5f,.82f,.80f);break;
    case "battle-reward":text(c,"Belohnung erhalten",.5f,.28f,.064f);button(c,"Weiter",.5f,.82f,.55f);break;
   }}
  @Override public boolean onTouchEvent(android.view.MotionEvent e){if(e.getAction()!=MotionEvent.ACTION_UP)return true;float x=e.getX()/getWidth(),y=e.getY()/getHeight();Log.i("TCGFixture","touch="+s+":"+x+","+y);
   switch(s){
    case "home":if(y>.78&&y<.91&&x>.55)go(missionDone?"mission-finished":"mission");else if(y>.89&&x>.4&&x<.89)go("battle-menu");else if(y<.20&&x>.60)go("gifts");else if(y>.58&&y<.76&&x<.53)go("wonder-menu");else if(y>.22&&y<.58)go("pack-detail");break;
    case "mission":if(y>.79&&y<.86&&x>.59||y>.13&&y<.23&&x>.54){missionDone=true;go("mission-reward");}break;
    case "mission-reward":go("mission-finished");break;case "mission-finished":go("home");break;case "gifts":go("home");break;
    case "pack-detail":if(!packDone&&y>.69)go("pack-select");break;case "pack-select":go("pack-tear");break;case "pack-tear":go("pack-result");break;case "pack-result":packDone=true;go("home");break;
    case "wonder-menu":if(!wonderDone)go("wonder-confirm");break;case "wonder-confirm":go("wonder-pick");break;case "wonder-pick":go("wonder-result");break;case "wonder-result":wonderDone=true;go("home");break;
    case "battle-menu":if(x<.55)go("solo-menu");break;case "solo-menu":go("solo-stage");break;case "solo-stage":go("battle-rules");break;case "battle-rules":if(y<.73){auto=true;invalidate();}else if(auto){go("battle-board");new Handler().postDelayed(()->{if(s.equals("battle-board"))go("battle-victory");},4500);}break;case "battle-victory":go("battle-reward");break;case "battle-reward":go("solo-stage");break;
   }return true;}
 }
}
