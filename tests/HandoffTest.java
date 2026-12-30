package de.gizmo.tcg;
import static de.gizmo.tcg.Policy.*;
import java.util.*;
class HandoffTest{
 static int n;
 static void check(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
 static List<Line> lines(String... txt){List<Line> out=new ArrayList<>();for(String t:txt)out.add(new Line(t,.5f,.82f,96));return out;}
 public static void main(String[] args){
  Handoff h=new Handoff();h.begin();
  List<Line> home=lines("LV 51","Wunderwahl","Shop","Missionen");
  List<Line> empty=lines("Geschenke","Keine Geschenke zum Abholen","Schließen");
  Action exit=choose(empty,GIFTS,false,false,Collections.singleton("gifts"),true);
  check(exit!=null&&"return".equals(exit.id));check(!h.ready(empty,false));check(!h.ready(home,false));
  check(!h.ready(empty,true));check(!h.ready(home,false));check(h.ready(home,false));
  check(Handoff.exit(lines("Geschenke","Keine Geschenke zum Abholen","Schließen","1,99 €"))==null);
  check(Handoff.exit(lines("Schließen"))==null);check(Handoff.exit(lines("Boosterpack","Öffnen"))==null);
  check(TransitionGuard.destination("tear",lines("Neue Karten","Weiter")));
  check(TransitionGuard.destination("reward-close",empty));
  check(TransitionGuard.destination("battle-next",lines("Belohnung erhalten","Weiter")));
  check(TransitionGuard.destination("return",home));
  System.out.println(n+" handoff tests OK");
 }
}
