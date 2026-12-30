package de.gizmo.tcg;
import java.util.*;
/** A dispatched gesture is only an attempt; destination evidence commits its state. */
final class TransitionGuard{
 enum Result{WAIT,CONFIRMED,RETRY_NAVIGATION,UNCONFIRMED}
 static boolean destination(String id,List<Policy.Line> lines){
  String t=Policy.joined(lines),n=id;
  if(WonderRoute.offer(id))return WonderRoute.dialog(lines)||WonderRoute.prompt(lines);
  switch(n){
   case "tear":return Policy.contains(t,"neue karten","karten erhalten","new cards","cards obtained","tap to proceed","zum fortfahren tippen");
   case "pack-result":case "reward-close":return SafetyGate.homeEvidence(lines)||Policy.contains(t,"tages missionen","daily missions","alle belohnungen erhalten")||Handoff.emptyGifts(lines);
   case "battle-next":return Policy.contains(t,"belohnung erhalten","rewards received","battle tasks","kampfaufgaben","spieler ep","player exp");
   case "result":return Policy.soloLobby(lines,true)||SafetyGate.homeEvidence(lines);
   case "pack-menu":return !SafetyGate.homeEvidence(lines)&&(Policy.packAvailable(lines)||Policy.contains(t,"select other booster packs","andere boosterpacks","offering rates","bereitstellungsraten","boosterpack offnen","choose a booster pack","wahle einen booster","pack opening")||Policy.exact(lines,"open","offnen","1 boosterpack offnen")!=null);
   case "wonder-result":return SafetyGate.homeEvidence(lines)||WonderList.present(lines)||Policy.wonderEmpty(lines);
   case "wonder-menu":return WonderList.present(lines)||!SafetyGate.homeEvidence(lines)&&Policy.wonderContext(lines)&&(Policy.availableWonder(lines)>=0||Policy.wonderEmpty(lines)||Policy.contains(t,"wahle eine karte","pick a card","wunderwahl","wonder pick")&&Policy.exact(lines,"ok","bestatigen","auswahlen","select")!=null);
   case "missions":return !SafetyGate.homeEvidence(lines)&&(Policy.contains(t,"tages missionen","tagliche missionen","daily missions","abgeschlossene missionen","missionen abgeschlossen","missions completed")||Policy.exact(lines,"missionen","missions")!=null&&Policy.exact(lines,"alle abschliessen","complete all")!=null);
   case "gifts":return !SafetyGate.homeEvidence(lines)&&Policy.contains(t,"geschenke","gifts","gift box","geschenkbox")&&(Policy.exact(lines,"annehmen","abholen","claim all","alle abholen","receive","claim")!=null||Policy.contains(t,"no claimable items","keine geschenke","keine abholbaren geschenke"));
   case "battle-menu":return !SafetyGate.homeEvidence(lines)&&(Policy.confirmedSoloContext(lines)||Policy.exact(lines,"solo","einzelspieler","solo battles","solo kampfe")!=null&&Policy.contains(t,"versus","spieler","ranked","pvp","zufallskampf","gegen andere","kampfe","battles"));
   case "solo":return Policy.confirmedSoloContext(lines)&&!Policy.multiplayer(lines);
   case "event-menu":return Policy.confirmedSoloContext(lines)&&!Policy.multiplayer(lines);
   case "loot-stage":return Policy.soloRules(lines)||Policy.exact(lines,"kampf starten","start battle","battle","kampfen")!=null&&Policy.confirmedSoloContext(lines);
   case "home":return SafetyGate.homeEvidence(lines);
   case "return":return SafetyGate.homeEvidence(lines);
   case "battle-start":return !Policy.multiplayer(lines)&&(Policy.soloBoard(lines)||Policy.contains(t,"munzwurf","coin flip","choose your active pokemon","wahle dein aktives pokemon","wahle ein aktives pokemon","place a basic pokemon","lege ein basis pokemon","waiting for opponent"));
   case "auto":return Policy.exact(lines,"auto an","auto on","autokampf an","auto battle on","automatisch an")!=null;
   case "pack-open":case "pack-free":return Policy.contains(t,"choose a pack","choose a booster pack","wahle ein boosterpack","wahle einen booster","swipe to open","zum offnen wischen","wische zum offnen","karten erhalten","new cards");
   case "pack-select":return Policy.contains(t,"swipe to open","zum offnen wischen","wische zum offnen","swipe along the dotted line");
   case "wonder-confirm":return Policy.contains(t,"wahle eine karte","wahle 1 karte","pick a card","choose a card","select one card");
   case "pick-card":return Policy.contains(t,"karte erhalten","card obtained","wonder pick result","wunderwahl ergebnis","tap to proceed","zum fortfahren tippen");
   case "claim":case "claim-all":case "free":case "free-labelled":return Policy.contains(t,"du hast erhalten","belohnung erhalten","belohnungen erhalten","items obtained","you received","rewards received","gratuliere","congratulations")||(Policy.contains(t,"du hast","you have")&&Policy.contains(t,"erhalten","received","bekommen","obtained"));
   default:return false;
  }
 }
 static Result decide(Policy.Action a,List<Policy.Line> lines,float similarity,float patchSimilarity,boolean stable,boolean changedAction,long elapsed){
  boolean moved=similarity<.958f||patchSimilarity<.91f;
  boolean semantic=destination(a.id,lines);
  // Battle and auto switches require semantic evidence. Never pretend a changed animation is a started battle.
  if(a.start||a.id.equals("auto")){
   if(semantic&&(moved||a.id.equals("auto")))return Result.CONFIRMED;
   return elapsed<30000?Result.WAIT:Result.UNCONFIRMED;
  }
  if(moved&&semantic)return Result.CONFIRMED;
  // Two independent frames on a new screen plus a changed actionable control
  // are acceptable for non-paid navigation and known free reveal/claim actions.
  if(moved&&stable&&changedAction)return Result.CONFIRMED;
  long timeout=LoopControl.isNavigation(a.id)?11000:20000;
  if(elapsed<timeout)return Result.WAIT;
  if(LoopControl.isNavigation(a.id)&&similarity>.965f&&patchSimilarity>.94f)return Result.RETRY_NAVIGATION;
  return Result.UNCONFIRMED;
 }
}
