package de.gizmo.tcg;
import java.util.*;
import static de.gizmo.tcg.Policy.*;
final class Flow {
 static boolean cue(String t){
  return contains(t,"tippe um fortzufahren","zum fortfahren tippen","tippen um fortzufahren","tippe auf den bildschirm","tap to proceed","tap to continue","tap the screen to continue","tippe um weiterzumachen","zum weitermachen tippen","tippe zum fortfahren","tippe auf den bildschirm um fortzufahren","zum fortfahren antippen","tap to advance","touch to continue","touch to proceed");
 }
 static Action proceed(List<Line> lines,String id,boolean battle){
  for(Line l:lines)if(l.confidence>=65&&l.x>.16&&l.x<.84&&l.y>.60&&l.y<.977&&cue(l.n))
    return new Action(id,"Weiter",l.x,l.y,battle,false);
  return null;
 }
 static Action follow(List<Line> lines,int phase,boolean solo,boolean fighting,Set<String> seen){
  String t=joined(lines);
  if(Policy.blockReason(lines)!=null)return null;
  if(phase==WONDER){
   if(seen.contains("wonder-active")&&contains(t,"sanduhr","hourglass","pokegold","poke gold","nachfullen","refill"))return null;
   if(seen.contains("pick-card")){
    Action a=proceed(lines,"wonder-reveal",false);if(a!=null)return a;
    if(contains(t,"karte erhalten","ergebnis der wunderwahl","wunderwahl ergebnis","wunderwahl abgeschlossen","wonder pick results","card obtained","wonder pick complete","danke senden","send thanks","in deiner sammlung"))
      return find(lines,"wonder-result",false,false,"weiter","next","schliessen","close","ok","fertig","done","zuruck","back");
    Action next=find(lines,"wonder-result",false,false,"weiter","next","fertig","done","ok");if(next!=null&&next.y>.65f)return next;
   }
   if(!wonderEmpty(lines)&&seen.contains("wonder-active")&&!seen.contains("wonder-confirm")&&contains(t,"wunder kosten bestatigt")){
    Action a=find(lines,"wonder-confirm",false,false,"ok","bestatigen","confirm");if(a!=null&&a.y>.6f)return a;
   }
   if(!wonderEmpty(lines)&&seen.contains("wonder-active")&&!seen.contains("wonder-confirm")&&contains(t,"wunder ausdauer verwenden","use wonder stamina","vorhandene wunder ausdauer","current wonder stamina")){
    Action a=find(lines,"wonder-confirm",false,false,"auswahlen","select","bestatigen","confirm","ok","wunderwahl","wonder pick");
    if(a!=null&&a.y>.5f)return a;
   }
  }
  if(phase==MISSIONS||phase==REWARD||phase==GIFTS||phase==SHOP_FREE){
   boolean claimed=seen.contains("claimed");
   if(claimed){
    Action a=proceed(lines,"reward-next",false);if(a!=null)return a;
    if(contains(t,"du hast","erhalten","belohnung","reward","you received","items obtained","mission abgeschlossen","missionen abgeschlossen","missions completed")){
     a=find(lines,"reward-close",false,false,"ok","weiter","next","schliessen","close","fertig","done");if(a!=null)return a;
    }
   }
   if(contains(t,"abgeschlossene missionen","tagliche missionen","daily missions","missions completed","missionen abgeschlossen")||seen.contains("missions")&&has(t,"missionen","missions")){
    Action a=find(lines,"claim-all",false,false,"alle abschliessen","complete all","alles abholen","alle abholen","claim all");
    if(a!=null)return a;
    for(Line l:lines)if(l.confidence>=74&&l.x>.58&&l.y>.21&&l.y<.89&&(l.n.equals("abschliessen")||l.n.equals("complete")))return a(l,"claim",false,false);
   }
  }
  if(phase==PACK&&seen.contains("tear")){
   Action skip=find(lines,"pack-skip",false,false,"uberspringen","skip","animation uberspringen","skip animation");if(skip!=null&&!seen.contains("pack-skip"))return skip;
   Action a=proceed(lines,"pack-next",false);if(a!=null)return a;
   if(contains(t,"karten erhalten","neue karten","cards obtained","new cards","offnungsergebnis","ergebnis der offnung","pack results","pack opening results","booster ergebnis","alle karten","kartenubersicht","card overview","new card registered","card registered","pokedex","karten registriert","deiner sammlung hinzugefugt","added to your collection"))
    return find(lines,"pack-result",false,false,"weiter","next","schliessen","close","ok","fertig","done","zuruck","back");
   Action next=find(lines,"pack-next",false,false,"weiter","next","fertig","done");if(next!=null&&next.y>.65f)return next;
  }
  if(phase==BATTLE&&solo&&fighting){
   boolean end=contains(t,"sieg","victory","niederlage","defeat","unentschieden","draw","kampf beendet","battle complete","ergebnis","result");
   if(end||seen.contains("battle-end")){
    Action a=proceed(lines,"battle-next",true);if(a!=null&&(!seen.contains("battle-result")||end||contains(t,"belohnung","reward","erfahrungspunkte","player exp","kampfaufgaben","battle tasks","spieler ep")))return a;
    if(seen.contains("battle-end")&&contains(t,"belohnung","reward","erfahrungspunkte","player exp","kampfaufgaben","battle tasks","spieler ep","sieg","victory","niederlage","defeat","ergebnis","result"))
      return find(lines,"result",true,false,"belohnung abholen","claim reward","ok","weiter","next","schliessen","close","zuruck","back");
   }
  }
  return null;
 }
 static void record(Set<String> seen,String id){
  if(id.equals("claim")||id.equals("claim-all")||id.equals("free")||id.equals("shop-free"))seen.add("claimed");
  if(id.equals("battle-next"))seen.add("battle-end");
  if(id.equals("result")){seen.add("battle-end");seen.add("battle-result");}
  if(id.equals("pick-card")){seen.remove("wonder-active");seen.add("pick-card");}
  if(id.equals("wonder-result")){seen.remove("pick-card");seen.remove("wonder-active");seen.remove("wonder-menu");}
  if(id.equals("pack-result"))seen.remove("tear");
 }
}
