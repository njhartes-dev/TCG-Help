package de.gizmo.tcg;
import java.util.*;
import static de.gizmo.tcg.Policy.*;
class SimpleUiTest{
 static int n=0;
 static void check(boolean b){n++;if(!b)throw new AssertionError("case "+n);}
 static List<Line> lines(String... raw){List<Line> l=new ArrayList<>();float y=.20f;for(String x:raw){l.add(new Line(x,.65f,y,95));y+=.075f;}return l;}
 static void eq(String id,Action a){check(Objects.equals(id,a==null?null:a.id));}
 public static void main(String[] args){
  check(Routine.DEFAULT_MASK==0);check(Routine.next(Routine.DEFAULT_MASK,-1)==-1);check(Routine.count(0)==0);
  check(Routine.uiNames.length==5);int all=0;for(int g:Routine.uiMasks()){check((all&g)==0);all|=g;}check(all==31);check(Routine.count(all)==5);
  check(Routine.count(Routine.bit(MISSIONS)|Routine.bit(GIFTS))==2);
  check(Routine.next(Routine.bit(MISSIONS)|Routine.bit(GIFTS),-1)==MISSIONS);check(Routine.next(Routine.bit(MISSIONS)|Routine.bit(GIFTS),MISSIONS)==GIFTS);
  Set<String> seen=new HashSet<>();
  eq("pack-open",choose(lines("You can open a booster pack","Open"),PACK,false,false,seen,false));
  eq(null,choose(lines("Booster verfügbar in 11h 58m","Öffnen"),PACK,false,false,seen,false));
  eq(null,choose(lines("MAX","Open 10 packs"),PACK,false,false,seen,false));
  eq(null,choose(lines("Use 12 Pack Hourglasses to shorten the waiting time","OK","Open"),PACK,false,false,seen,true));
  eq(null,choose(lines("Wartezeit verkürzen","12 Pack-Sanduhren","OK"),PACK,false,false,seen,true));
  seen.add("pack-open");eq("pack-select",choose(lines("Choose a booster pack"),PACK,false,false,seen,true));seen.clear();
  seen.add("claimed");eq("reward-close",choose(lines("Du hast 12 Pack-Sanduhren erhalten","OK"),MISSIONS,false,false,seen,true));seen.clear();
  eq("claim",choose(lines("Tägliche Missionen","Annehmen"),MISSIONS,false,false,seen,false));
  eq("claim",choose(lines("Geschenke","Annehmen"),GIFTS,false,false,seen,false));
  eq(null,choose(lines("Missionen"),GIFTS,false,false,seen,false));
  eq("solo",choose(lines("Battle","Versus","Solo"),BATTLE,false,false,seen,false));
  check(!confirmedSoloContext(lines("Battle","Solo","Versus")));
  check(confirmedSoloContext(lines("Solo","Step Up Battles","Random Battles")));
  check(!multiplayer(lines("Solo","Step Up Battles","Random Battles")));
  check(multiplayer(lines("Ranked Battle","Random Battles")));
  eq("event-menu",choose(lines("Solo","Step Up Battles","Random Battles"),BATTLE,true,false,seen,false));
  eq("auto",choose(lines("Battle Rules","Auto Off","Battle!"),BATTLE,true,false,seen,false));
  seen.add("auto");eq("battle-start",choose(lines("Battle Rules","Auto On","Battle!"),BATTLE,true,false,seen,false));seen.clear();
  check(soloBoard(lines("Your Turn","Auto Off")));
  check(!soloBoard(lines("Ranked Battles","Your Turn","Auto Off")));
  System.out.println(n+" new UI defaults, stage navigation, free-resource safety and reward tests passed");
 }
}
