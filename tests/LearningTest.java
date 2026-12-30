package de.gizmo.tcg;
import java.util.*;
public class LearningTest {
    static List<Policy.Line> lines(String... text){ArrayList<Policy.Line> l=new ArrayList<>();int n=0;for(String t:text)l.add(new Policy.Line(t,.52f,.12f+.07f*n++,95));return l;}
    static Policy.Action action(int p,String... words){return Policy.choose(lines(words),p,false,false,new HashSet<>());}
    static void expect(String id,Policy.Action a){if(a==null||!id.equals(a.id))throw new AssertionError(id+" expected, got "+(a==null?"null":a.id));}
    static void none(Policy.Action a){if(a!=null)throw new AssertionError("Unexpected action: "+a.id);}
    static void check(boolean ok){if(!ok)throw new AssertionError("failed");}
    public static void main(String[] args){
        expect("pack-free",action(Policy.PACK,"Kostenlos öffnen"));
        none(action(Policy.PACK,"Booster öffnen","Gold kaufen"));
        none(action(Policy.PACK,"Booster öffnen"));
        expect("wonder-cost-3",action(Policy.WONDER,"Wunderwahl","1 Energie","3 Energie","2 Energie"));
        expect("wonder-cost-2",action(Policy.WONDER,"Wunderwahl","Wunder-Ausdauer aktuell 2","3 Energie","2 Energie","1 Energie"));
        expect("wonder-cost-1",action(Policy.WONDER,"Wunderwahl","Wunder-Ausdauer 1/5","3 Energie","1 Energie"));
        none(action(Policy.WONDER,"Wunderwahl","Wunder-Ausdauer aktuell 0","3 Energie"));
        none(action(Policy.WONDER,"Wunderwahl","3 Energie","Sanduhren einsetzen"));
        none(action(Policy.WONDER,"Wunderwahl","3 Energie","Wunder-Ausdauer auffüllen"));
        none(action(Policy.WONDER,"Wunderwahl","3 Energie","Pokégold verwenden"));
        check(Policy.wonderEmpty(lines("Wunder-Ausdauer aktuell 0")));
        check(Policy.availableWonder(lines("Wunder-Ausdauer 2/5"))==2);
        expect("claim-all",action(Policy.MISSIONS,"Missionen","Alle abholen"));
        check(LearningLogic.modeMatches(Policy.MISSIONS,Policy.REWARD));
        check(!LearningLogic.modeMatches(Policy.WONDER,Policy.PACK));
        int[] a=LearningLogic.hashContext(lines("Wunderwahl Energie kostenlos"));
        int[] b=LearningLogic.hashContext(lines("Energie kostenlos Wunderwahl"));
        check(LearningLogic.contextOverlap(a,b)==1);
        check(LearningLogic.contextOverlap(a,LearningLogic.hashContext(lines("Buy Premium Gold")))==0);
        check(LearningLogic.prefer(true,8,.97f,3,true,7,.98f,1,Policy.WONDER));
        check(LearningLogic.prefer(true,7,.97f,0,true,8,.98f,0,Policy.PACK));
        check(!LearningLogic.prefer(false,1,.99f,0,true,2,.97f,0,Policy.PACK));
        Policy.Action swipe=new Policy.Action("test","test",.1f,.2f,.1f,.2f,false,false,new float[]{.1f,.2f,.6f,.2f,.1f,.2f},400);
        check(swipe.swipe());
        System.out.println("21 new mode and learning tests passed");
    }
}
