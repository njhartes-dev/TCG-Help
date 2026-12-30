package de.gizmo.tcg;
import static de.gizmo.tcg.Policy.*;
import java.util.*;
class WonderRouteTest{
 static int n;
 static void ok(boolean v){if(!v)throw new AssertionError("case "+n);n++;}
 static List<Line> lines(String... text){List<Line> out=new ArrayList<>();for(String t:text)out.add(new Line(t,.5f,.77f,95));return out;}
 static Action step(Set<String> seen,List<Line> l){return choose(l,WONDER,false,false,seen,true);}
 public static void main(String[] args){
  Set<String> seen=new HashSet<>();seen.add("wonder-menu");
  List<Line> missions=lines("Tages Missionen","Abgeschlossene Missionen 2","Führe 2 Wunderwahl","Alle abschließen");
  ok(step(seen,missions)==null);ok(WonderRoute.missions(missions));
  Handoff h=new Handoff();h.begin();ok(!h.ready(missions,true));ok(!h.ready(missions,true));
  List<Line> grid=lines("Wähle eine Karte","Karte 1");
  ok(!WonderRoute.canPick(grid,seen));ok(step(seen,grid)==null);
  List<Line> offer=lines("Wunderwahl","1 Energie");
  Action a=step(seen,offer);ok(a.id.equals("wonder-cost-1"));
  List<Line> dialog=lines("Vorhandene Wunder-Ausdauer","OK");
  ok(TransitionGuard.destination(a.id,dialog));
  Set<String> projected=WonderRoute.preview(seen,a.id);
  ok(!seen.contains("wonder-active"));ok(step(projected,dialog).id.equals("wonder-confirm"));
  ok(!WonderRoute.canPick(dialog,projected));ok(!WonderRoute.canPick(offer,projected));
  projected.add("wonder-confirm");
  ok(!WonderRoute.canPick(missions,projected));ok(!WonderRoute.canPick(lines("Wunderwahl Angebotsliste"),projected));
  ok(!WonderRoute.canPick(lines("Sanduhr","OK"),projected));
  ok(step(projected,grid).id.equals("pick-card"));
  Set<String> after=WonderRoute.preview(projected,"pick-card");
  ok(step(after,lines("Karte erhalten","Weiter")).id.equals("wonder-result"));
  ok(step(after,grid)==null);
  System.out.println(n+" wonder route checks passed");
 }
}
