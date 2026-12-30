package de.gizmo.tcg;
import static de.gizmo.tcg.Policy.*;
import java.util.*;
final class WonderRoute {
 static boolean missions(List<Line> lines){
  return contains(joined(lines),"tages missionen","tagliche missionen","daily missions","abgeschlossene missionen","missions completed");
 }
 static boolean offer(String id){return id.startsWith("wonder-cost-")||id.equals("wonder-free");}
 static boolean prompt(List<Line> lines){
  for(Line l:lines)if(l.confidence>=65&&contains(l.n,"wahle eine karte","wahle 1 karte","pick a card","choose a card","select one card","entscheide dich fur eine karte"))return true;
  return false;
 }
 static boolean canPick(List<Line> lines,Set<String> seen){
  if(!seen.contains("wonder-active")||seen.contains("pick-card")||missions(lines)||WonderList.present(lines)||SafetyGate.homeEvidence(lines)||blockReason(lines)!=null)return false;
  String t=joined(lines);
  if(contains(t,"sanduhr","hourglass","pokegold","poke gold","vorhandene wunder ausdauer","current wonder stamina")||exact(lines,"ok","bestatigen","confirm","abbrechen","cancel")!=null)return false;
  return prompt(lines)||seen.contains("wonder-confirm");
 }
 static Set<String> preview(Set<String> seen,String id){
  Set<String> copy=new HashSet<>(seen);
  if(offer(id))copy.add("wonder-active");
  if(id.equals("pick-card")){copy.remove("wonder-active");copy.add("pick-card");}
  return copy;
 }
 static boolean dialog(List<Line> lines){
  return !missions(lines)&&!SafetyGate.homeEvidence(lines)&&!wonderEmpty(lines)&&blockReason(lines)==null&&
   contains(joined(lines),"vorhandene wunder ausdauer","wunder ausdauer verwenden","use wonder stamina","current wonder stamina","wunder kosten bestatigt")&&
   exact(lines,"ok","bestatigen","confirm","auswahlen","select")!=null;
 }
}
