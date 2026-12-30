package de.gizmo.tcg;
import java.util.*;
import static de.gizmo.tcg.Policy.*;
class LoopTest {
 static List<Line> lines(String... words){List<Line> out=new ArrayList<>();float y=.24f;for(String word:words){out.add(new Line(word,.65f,y,96));y+=.07f;}return out;}
 static void eq(String expected,Action a){if(!Objects.equals(expected,a==null?null:a.id))throw new AssertionError(expected+" != "+(a==null?null:a.id));}
 static void check(boolean value){if(!value)throw new AssertionError();}
 public static void main(String[] args){
  LoopControl c=new LoopControl();c.reset();
  check(c.retryPhase(0,PACK));check(!c.retryPhase(0,PACK));
  c.reset();check(c.retryPhase(1,PACK));check(c.retryPhase(2,PACK));
  c.reset();check(c.nextRound(5));check(!c.nextRound(5));check(!c.nextRound(0));
  check(LoopControl.isNavigation("solo"));check(!LoopControl.isNavigation("pack-open"));check(!LoopControl.isNavigation("battle-start"));
  check(LoopControl.actionDelay(6,true,false,"battle-start",false)>=1700);
  check(LoopControl.actionDelay(6,false,true,"tear",false)>=1000);
  check(LoopControl.actionDelay(2,false,false,"claim",false)>LoopControl.actionDelay(6,false,false,"claim",false));
  check(LoopControl.missLimit(BATTLE,true,new HashSet<>())>=100);
  check(LoopControl.missLimit(PACK,false,new HashSet<>(Arrays.asList("pack-open")))>LoopControl.missLimit(PACK,false,new HashSet<>()));
  Set<String> seen=new HashSet<>();
  eq("battle-start",choose(lines("Solo","Bereits erhalten","Kampf starten"),BATTLE,true,false,seen,true));
  eq(null,choose(lines("Ranked Battle","Kampf starten"),BATTLE,true,false,seen,true));
  eq(null,choose(lines("Random Battle","Start battle"),BATTLE,true,false,seen,true));
  eq("battle-start",choose(lines("Random Battle","AI opponent","Start battle"),BATTLE,true,false,seen,true));
  eq(null,choose(lines("Solo","Kampf starten","Sanduhren einsetzen"),BATTLE,true,false,seen,true));
  eq(null,choose(lines("Solo","Bereits erhalten","Kampf starten"),BATTLE,true,false,seen,false));
  eq("pack-open",choose(lines("Pack stamina full","Open 1 booster pack"),PACK,false,false,seen,true));
  eq(null,choose(lines("Open 1 booster pack","Use hourglasses"),PACK,false,false,seen,true));
  seen.add("pack-open");eq("tear",choose(lines("Swipe to open"),PACK,false,false,seen,true));
  seen.clear();eq(null,choose(lines("Swipe to open"),PACK,false,false,seen,true));
  List<Line> split=lines("Kostenlos verfügbar");split.add(new Line("1 Boosterpack",.65f,.7f,90));split.add(new Line("öffnen",.65f,.73f,90));
  eq("pack-open",choose(split,PACK,false,false,seen,true));
  check(soloLobby(lines("Solo","Kampf starten"),true));check(!soloLobby(lines("Solo","Sieg","Kampf starten"),true));
  System.out.println("26 loop, safety and recovery assertions passed");
 }
}
