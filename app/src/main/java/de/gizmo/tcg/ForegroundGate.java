package de.gizmo.tcg;
import java.util.*;
/** Pure foreground evidence and time budget. Unknown never grants gesture permission. */
final class ForegroundGate{
 enum State{TARGET,UNKNOWN,OTHER,LOCKED}
 static boolean transientPackage(String p,String owner){
  return p==null||p.isEmpty()||p.equals(owner)||p.equals("android")||p.equals("com.android.systemui")||p.contains("inputmethod")||p.contains(".ime")||p.contains("keyboard");
 }
 static State classify(String root,List<String> activeApplications, String target,String owner,boolean locked){
  if(locked)return State.LOCKED;
  boolean targetActive=false,foreignActive=false,unknown=false;
  for(String p:activeApplications){if(target.equals(p))targetActive=true;else if(owner.equals(p))foreignActive=true;else if(transientPackage(p,owner))unknown=true;else foreignActive=true;}
  if(targetActive&&foreignActive)return State.UNKNOWN;
  if(foreignActive)return State.OTHER;
  if(targetActive)return State.TARGET;
  if(target.equals(root)&&!foreignActive&&!unknown)return State.TARGET;
  if(transientPackage(root,owner)||unknown)return State.UNKNOWN;
  // Root only, no verified application window: pause rather than guessing.
  return State.UNKNOWN;
 }
 static final class Wait{
  State previous=State.TARGET;long began=0;
  boolean stop(State state,long now){
   if(state==State.LOCKED)return true;
   if(state==State.TARGET){previous=state;began=0;return false;}
   if(state!=previous){previous=state;began=now;return false;}
   return now-began>=(state==State.OTHER?1800:18000);
  }
  void reset(){previous=State.TARGET;began=0;}
 }
}
