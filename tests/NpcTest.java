package de.gizmo.tcg;
import static de.gizmo.tcg.Policy.*;
import java.util.*;
public class NpcTest{
 static List<Line> screen(String title,String button){
  return Arrays.asList(new Line(title,.5f,.12f,95),new Line(button,.5f,.70f,95));
 }
 static void expect(String id,Action a){
  if(a==null||!id.equals(a.id)||a.y<.2f)throw new AssertionError(id+" got "+(a==null?"null":a.id+" "+a.label+" y="+a.y));
 }
 public static void main(String[] args){
  for(boolean repeat:new boolean[]{true,false})for(String menu:new String[]{"Stufenkämpfe","Step Up Battles","Event Battles"}){
   Set<String> seen=new HashSet<>(Arrays.asList("battle-menu","solo"));
   List<Line> list=screen("Solo",menu);
   Action enter=choose(list,BATTLE,true,false,seen,repeat);
   expect("event-menu",enter);seen.add(enter.id);
   List<Line> stage=screen(menu,menu.equals("Stufenkämpfe")?"Anfänger":"Beginner");
   if(!TransitionGuard.destination(enter.id,stage))throw new AssertionError("stage list");
   Action pick=choose(stage,BATTLE,true,false,seen,repeat);
   expect("loot-stage",pick);seen.add(pick.id);
   if(choose(stage,BATTLE,true,false,seen,repeat)!=null)throw new AssertionError("double action");
   List<Line> rules=Arrays.asList(new Line("Kampfregeln",.5f,.15f,97),new Line("Auto aus",.72f,.65f,95),new Line("Kampf starten",.5f,.83f,95));
   if(!TransitionGuard.destination(pick.id,rules))throw new AssertionError("rules");
   expect("auto",choose(rules,BATTLE,true,false,seen,repeat));
   seen.add("auto");rules.set(1,new Line("Auto an",.72f,.65f,95));
   expect("battle-start",choose(rules,BATTLE,true,false,seen,repeat));
   if(choose(screen(menu,""),BATTLE,true,false,new HashSet<>(),repeat)!=null)throw new AssertionError("header");
  }
  System.out.println("6 NPC paths OK");
 }
}
