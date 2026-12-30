package de.gizmo.tcg;
import java.util.*;
public class PolicyTest {
    static List<Policy.Line> lines(String... text){ArrayList<Policy.Line> l=new ArrayList<>();int n=0;for(String t:text)l.add(new Policy.Line(t,.52f,.12f+.07f*n++,95));return l;}
    static Policy.Action action(int p,boolean solo,boolean started,String... words){return Policy.choose(lines(words),p,solo,started,new HashSet<>());}
    static void expect(String id,Policy.Action a){if(a==null||!id.equals(a.id))throw new AssertionError(id+" expected, got "+(a==null?"null":a.id));}
    static void none(Policy.Action a){if(a!=null)throw new AssertionError("Unexpected action: "+a.id);}
    public static void main(String[] args) {
        expect("claim-all",action(0,false,false,"Missionen","Alle abholen"));
        expect("claim",action(0,false,false,"Geschenke","Erhalten"));
        expect("free",action(0,false,false,"Kostenlos öffnen"));
        expect("free-labelled",action(0,false,false,"Geschenke","Kostenlos"));
        none(action(0,false,false,"Shop","9,99 €","Kaufen","Kostenlos abholen"));
        none(action(0,false,false,"Gold","Pokégold verwenden","Alle abholen","Missionen"));
        none(action(0,false,false,"Alle abholen","Angebot"));
        none(action(0,false,false,"Öffnen","Booster"));
        none(action(0,false,false,"OK"));
        none(action(0,false,false,"Claim","Payment method","Gifts"));
        expect("solo",action(1,false,false,"Kämpfe","Solo","Ranked Match","Random Battle"));
        none(action(1,false,false,"Ranked Battle","Start battle","First clear reward"));
        none(action(1,true,false,"Solo","Kampf starten","Bereits erhalten"));
        expect("solo",action(1,false,false,"Solo"));
        expect("battle-start",action(1,true,false,"Erstabschlussbelohnung","Kampf starten"));
        none(action(1,true,false,"Erstabschlussbelohnung","Kampf starten","Sanduhren einsetzen"));
        none(action(1,false,false,"First clear reward","Start battle"));
        expect("auto",action(1,true,true,"Dein Zug","Auto"));
        none(action(1,false,true,"End turn","Auto"));
        expect("result",action(1,true,true,"Sieg","Weiter"));
        none(action(1,true,false,"Weiter"));
        System.out.println("21 safety and routing tests passed");
    }
}
