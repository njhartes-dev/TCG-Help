package de.gizmo.tcg;
import static de.gizmo.tcg.Policy.*;
import java.util.*;
/** Never interpret a previous task's dialog as the next task's controls. */
final class Handoff {
 boolean active;
 int frames,homeFrames;
 void begin(){active=true;frames=homeFrames=0;}
 boolean ready(List<Line> lines,boolean visualHome){
  if(!active)return true;
  frames++;
  boolean home=!WonderRoute.missions(lines)&&(SafetyGate.homeEvidence(lines)||visualHome)&&blockReason(lines)==null&&SafetyGate.priceLine(lines)==null
      &&exact(lines,"schliessen","close","bestatigen","confirm","ok")==null;
  homeFrames=home?homeFrames+1:0;
  if(homeFrames>=2)active=false;
  return !active;
 }
 static boolean emptyGifts(List<Line> lines){
  return contains(joined(lines),"no claimable items","keine geschenke zum abholen","keine geschenke verfugbar","keine abholbaren geschenke","no gifts to claim");
 }
 static Action exit(List<Line> lines){
  if(blockReason(lines)!=null||SafetyGate.priceLine(lines)!=null||multiplayer(lines)||SafetyGate.homeEvidence(lines))return null;
  String t=joined(lines);
  if(!emptyGifts(lines)&&!contains(t,"tages missionen","daily missions","alle belohnungen erhalten","wunderwahl","wonder pick","boosterpack","booster pack","solo kampfe","solo battles","stufenkampfe","step up battles","geschenkbox","gift box"))return null;
  Line l=exact(lines,"schliessen","close","zuruck","back","startseite","home");
  return l!=null&&l.y>.60f&&l.confidence>=80?a(l,"return",false,false):null;
 }
}
