package de.gizmo.tcg;
import android.content.Context;
import android.graphics.*;
import java.util.*;
final class DeviceCheck {
 static String run(Context c){
  Ocr reader=new Ocr(c);StringBuilder out=new StringBuilder("Simulierte Menüs · OCR und Zielwahl\n");
  try{
   int[] modes={Policy.PACK,Policy.WONDER,Policy.MISSIONS,Policy.GIFTS,Policy.BATTLE};
   String[][] cases={{"Boosterpack","Du kannst ein Boosterpack öffnen","Öffnen","pack-open","pack-menu"},
    {"Karte erhalten","Wunderwahl abgeschlossen","Weiter","wonder-result","pick-card"},
    {"Tages-Missionen","Missionen","Alle abschließen","claim-all","missions"},
    {"Geschenke","Keine Geschenke zum Abholen","Schließen","return","gifts"},
    {"Stufenkämpfe","Solo","Anfänger","loot-stage","event-menu"}};
   for(int i=0;i<modes.length;i++){
    String[] row=cases[i];Bitmap b=Bitmap.createBitmap(900,1800,Bitmap.Config.ARGB_8888);
    try{
     Canvas canvas=new Canvas(b);canvas.drawColor(0xffedf5f8);Paint p=new Paint(3);p.setTextAlign(Paint.Align.CENTER);p.setColor(0xff283849);p.setTextSize(58);
     canvas.drawText(row[0],450,240,p);p.setTextSize(38);canvas.drawText(row[1],450,640,p);
     p.setColor(0xff13c8c9);canvas.drawRoundRect(175,1400,725,1520,42,42,p);p.setColor(0xff283849);p.setTextSize(43);canvas.drawText(row[2],450,1474,p);
     Set<String> seen=new HashSet<>();seen.add(row[4]);
     List<Policy.Line> lines=reader.scan(b,modes[i],seen);
     Policy.Action a=Policy.choose(lines,modes[i],i==4,false,seen,true);
     boolean ok=a!=null&&a.id.equals(row[3])&&a.y>.77&&a.y<.85&&a.x>.2&&a.x<.8&&SafetyGate.actionBlock(a,lines)==null;
     out.append(Policy.modeName(modes[i])).append(ok?" ✓":" · Ziel verfehlt").append("\n");
    }finally{b.recycle();}
   }
  }catch(Exception|LinkageError e){out.append("OCR-Fehler · "+e.getClass().getSimpleName());}finally{reader.close();}
  return out.toString();
 }
}
