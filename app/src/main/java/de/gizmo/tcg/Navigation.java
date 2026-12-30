package de.gizmo.tcg;
import android.graphics.Bitmap;
import java.util.*;
final class Navigation {
 static Policy.Action fast(Bitmap b,int mode,Set<String> seen,boolean fighting){
  if(fighting)return null;
  int w=360,h=Math.round(w*(float)b.getHeight()/b.getWidth());
  if(h<720||h>825)return null;
  Bitmap small=Bitmap.createScaledBitmap(b,w,h,true);int[] p=new int[w*h];
  small.getPixels(p,0,w,0,0,w,h);if(small!=b)small.recycle();
  Layout layout=new Layout(p,w,h);
  int screen=layout.screen();
  if(screen==2&&mode==Policy.MISSIONS)
    return new Policy.Action("claim-all","Alle abschließen",.785f,.822f,false,false);
  if(screen!=1)return null;
  if(mode==Policy.PACK&&!seen.contains("pack-menu")){
   // A countdown can coexist with a free pack; inspect the detail screen.
   return new Policy.Action("pack-menu","Booster prüfen",.50f,.43f,false,false);
  }
  if(mode==Policy.MISSIONS&&!seen.contains("missions"))return new Policy.Action("missions","Missionen",.89f,.89f,false,false);
  if(mode==Policy.GIFTS&&!seen.contains("gifts")&&layout.area(Layout.DARK,237,65,263,85)>.08f)
    return new Policy.Action("gifts","Geschenkbox",.89f,.12f,false,false);
  if(mode==Policy.WONDER&&!seen.contains("wonder-menu")&&!seen.contains("pick-card"))return new Policy.Action("wonder-menu","Wunderwahl",.27f,.70f,false,false);
  if(mode==Policy.BATTLE&&!seen.contains("battle-menu"))return new Policy.Action("battle-menu","Kampfmenü",.686f,.969f,false,false);
  return null;
 }
 static Policy.Action scan(Bitmap b,int mode,Set<String> seen,boolean fighting,boolean atSolo,boolean round,int misses,List<Policy.Line> lines){
  if(fighting||Policy.blockReason(lines)!=null||Policy.multiplayer(lines))return null;
  int w=IconSearch.WIDTH,h=Math.round(w*(float)b.getHeight()/b.getWidth());
  if(h<w||h>1100)return null;
  Bitmap small=Bitmap.createScaledBitmap(b,w,h,true);int[] p=new int[w*h];
  small.getPixels(p,0,w,0,0,w,h);if(small!=b)small.recycle();
  if((mode==Policy.MISSIONS||mode==Policy.GIFTS)&&misses>=2&&(seen.contains("missions")||seen.contains("gifts"))&&!seen.contains("return")){
   Layout layout=new Layout(p,w,h);
   String t=Policy.joined(lines);
   if(layout.screen()==0&&layout.closeButton()&&layout.area(Layout.BLUE,178,10,269,138)>.40&&
      Policy.contains(t,"abgeschlossene missionen","tagliche missionen","daily missions","missions completed","keine missionen")&&
      !Policy.has(t,"abschliessen","complete","abholen","claim","erhalten","receive"))
    return new Policy.Action("return","Missionsliste schließen",.50f,.953f,false,false);
  }
  int[] colors=mode==Policy.PACK?p.clone():null;
  for(int j=0;j<p.length;j++){int c=p[j];p[j]=((c>>16&255)*3+(c>>8&255)*6+(c&255))/10;}
  String text=Policy.joined(lines);
  if(misses>=2&&!seen.contains("return")){
   boolean rewards=Policy.has(text,"missionen","missions","gifts","geschenke","geschenkbox","gift box")||
       Policy.contains(text,"no claimable items","keine abholbaren geschenke","tagliche missionen","daily missions");
   boolean packDialog=Policy.contains(text,"boosterpack","booster pack","select other booster packs","andere boosterpacks")&&mode!=Policy.PACK;
   if(rewards||packDialog){
    IconSearch.Hit x=IconSearch.find(p,h,"close-x",.78f,.98f);
    if(x!=null&&x.confidence>=.94f&&Math.abs(x.x-.5f)<.12f)
        return new Policy.Action("return","Dialog schließen",x.x,x.y,false,false);
   }
  }
  if(mode==Policy.PACK&&seen.contains("tear")&&!seen.contains("pack-skip")&&misses>=2){
   IconSearch.Hit skip=IconSearch.find(p,h,"skip-icon",.03f,.25f);
   if(skip!=null&&skip.x>.72f&&skip.confidence>=.95f)return new Policy.Action("pack-skip","Animation überspringen",skip.x,skip.y,false,false);
  }

  if(mode==Policy.PACK&&!seen.contains("tear")&&(seen.contains("pack-open")||Policy.contains(Policy.joined(lines),"swipe to open","zum offnen wischen","wische zum offnen","swipe along the dotted line"))){
   float[] line=ScreenGeometry.cutLine(colors,w,h);
   if(line!=null)return new Policy.Action("tear","Booster aufreißen",line[0],line[1],line[2],line[3],false,false);
  }
  if(mode==Policy.WONDER&&seen.contains("pick-card"))return null;
  if(mode==Policy.WONDER&&(seen.contains("wonder-active")||Policy.contains(Policy.joined(lines),"wahle eine karte","wahle 1 karte","pick a card","choose a card"))){
   IconSearch.Hit hit=IconSearch.grid(p,h);
   if(hit!=null)return new Policy.Action("pick-card","Wunderwahl · fünf Karten",hit.x,hit.y,false,false);
  }
  if(mode==Policy.WONDER&&seen.contains("wonder-active")&&Policy.contains(Policy.joined(lines),"wahle eine karte","wahle 1 karte","pick a card","choose a card")){
   IconSearch.Hit card=IconSearch.find(p,h,"card-back");
   if(card!=null&&card.y>.17f&&card.y<.85f)return new Policy.Action("pick-card","Karte wählen",card.x,card.y,false,false);
  }
  String[][] ids=mode==Policy.MISSIONS?new String[][]{{"missions","missions-b"}}:mode==Policy.GIFTS?new String[][]{{"gifts","gifts-b"}}:mode==Policy.SHOP_FREE?new String[][]{}:
   mode==Policy.PACK?new String[][]{{"pack-menu"}}:mode==Policy.WONDER?new String[][]{{"wonder-menu","wonder-b"}}:
   seen.contains("battle-menu")?new String[][]{{"solo","solo-b"}}:new String[][]{{"battle-menu","battle-b"},{"solo","solo-b"}};
  for(String[] pair:ids){
   String id=pair[0];if(seen.contains(id)||atSolo&&mode==Policy.BATTLE)continue;
   for(String k:pair){
    IconSearch.Hit hit=IconSearch.menu(p,h,k);
    if(hit==null)continue;
    if(id.equals("battle-menu")&&hit.y<.76f||id.equals("gifts")&&hit.y>.36f||id.equals("solo")&&hit.y>.86f)continue;
    return new Policy.Action(id,"Symbol "+id,hit.x,hit.y,id.equals("solo"),false);
   }
  }
  if(round&&misses>=2&&!seen.contains("home")){
   IconSearch.Hit hit=IconSearch.menu(p,h,"home");
   if(hit!=null&&hit.y>.82f&&hit.x<.3f)return new Policy.Action("home","Startseite",hit.x,hit.y,false,false);
  }
  return null;
 }
 static List<Policy.Line> wonderVision(Bitmap b,List<Policy.Line> lines,Set<String> seen){
  int w=360,h=Math.round(w*(float)b.getHeight()/b.getWidth());if(h<500||h>1100)return Collections.emptyList();
  Bitmap small=Bitmap.createScaledBitmap(b,w,h,true);int[] p=new int[w*h];small.getPixels(p,0,w,0,0,w,h);if(small!=b)small.recycle();
  return ScreenGeometry.wonderLines(p,w,h,lines,seen.contains("wonder-menu"),seen.contains("wonder-active"));
 }
}
