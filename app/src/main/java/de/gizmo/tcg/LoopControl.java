package de.gizmo.tcg;
import java.util.*;
/** Bounded, screen-aware retry budget; not a blind tap loop. */
final class LoopControl {
 private int roundActions,rounds,noProgress; private final Map<Integer,Integer> retryActions=new HashMap<>();
 private final Map<Integer,Integer> retries=new HashMap<>();
 void reset(){roundActions=rounds=noProgress=0;retryActions.clear();retries.clear();}
 void progress(){noProgress=0;}
 boolean retryPhase(int actions,int phase){
  int previous=retryActions.getOrDefault(phase,0),count=retries.getOrDefault(phase,0);
  retryActions.put(phase,actions);count=actions>previous?0:count+1;retries.put(phase,count);
  // One extra pass with no gestures, never repeat indefinitely on an unknown UI.
  return actions<500&&count<=1&&++noProgress<=6;
 }
 boolean nextRound(int actions){
  boolean progressed=actions>roundActions;roundActions=actions;
  return ++rounds<=12&&progressed&&actions<500;
 }
 static boolean isNavigation(String x){
  return Arrays.asList("home","pack-menu","wonder-menu","missions","gifts","return","battle-menu","solo","event-menu","loot-stage","solo-tab","shop-menu","shop-gifts").contains(x);
 }
 static int missLimit(int phase,boolean battle,Set<String> seen){
  if(battle)return 180;
  if(seen.contains("pack-open")||seen.contains("tear")||seen.contains("pick-card")||seen.contains("wonder-active"))return 30;
  if(phase==Policy.BATTLE)return 28;
  return 16;
 }
 static int searchDelay(int speed,boolean battle){return battle?1600:Math.max(550,1700/Math.max(1,speed));}
 static int confirmDelay(int speed){return Math.max(370,850/Math.max(1,speed));}
 static int actionDelay(int speed,boolean start,boolean swipe,String id,boolean learned){
  speed=Math.max(1,speed);
  if(start)return Math.max(1700,4500/speed);
  if(swipe)return Math.max(1000,2200/speed);
  if(id.contains("result")||id.contains("reveal")||id.contains("next"))return Math.max(650,1900/speed);
  if(isNavigation(id))return Math.max(900,2000/speed);
  return Math.max(540,(learned?1350:1800)/speed);
 }
}
