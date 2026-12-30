package de.gizmo.tcg;
import java.nio.file.*;import java.util.*;
import static de.gizmo.tcg.Policy.*;
class Regression6 {
 static int n=0;static void check(boolean b,String m){n++;if(!b)throw new AssertionError(m);}
 static List<Line> lines(String... raw){List<Line> l=new ArrayList<>();float y=.09f;for(String x:raw){l.add(new Line(x,.5f,y,90));y+=.055f;}return l;}
 static List<Line> read(String path)throws Exception{List<Line> r=new ArrayList<>();for(String x:Files.readAllLines(Paths.get(path))){String[] a=x.split("\t",4);if(a.length==4)r.add(new Line(a[3],Float.parseFloat(a[0]),Float.parseFloat(a[1]),Float.parseFloat(a[2])));}return r;}
 static void eq(String id,Action a){check(Objects.equals(id,a==null?null:a.id),id+" != "+(a==null?null:a.id));}
 public static void main(String[] args)throws Exception{
  // Actual normalized device log; isolated OCR currency symbol simulated because v5 strips it from diagnostics.
  List<Line> home=lines("game view","lv 51","Duale Fusion","010 Std 03 Min","Wunderwahl","Shop","Missionen");
  home.add(new Line("$",.47f,.37f,31));
  check(SafetyGate.homeEvidence(home),"home anchors");
  check(blockReason(home)==null,"isolated art glyph is not a payment");
  eq("pack-menu",choose(home,PACK,false,false,new HashSet<>(),true));
  check(!packAvailable(home),"timer is not free stamina");
  check(blockReason(lines("Shop","9,99 €","Kaufen"))!=null,"real EUR price");
  check(blockReason(lines("Confirm purchase","$0.99"))!=null,"real USD price");
  check(blockReason(lines("Wartezeit verkürzen","12 Pack-Sanduhren","OK"))!=null,"spend prompt");
  check(blockReason(lines("Missions","Du hast 12 Pack-Sanduhren erhalten","OK"))==null,"earned sanduhr not purchase");
  List<Line> withMoney=new ArrayList<>(home);withMoney.add(new Line("€9",.40f,.35f,90));check(blockReason(withMoney)==null,"home amount cannot block safe menu");
  check(SafetyGate.actionBlock(new Action("pack-open","Open",.5f,.8f,false,false),withMoney)!=null,"never spend with home price evidence");
  check(SafetyGate.actionBlock(new Action("pack-menu","Duale Fusion",.5f,.4f,false,false),withMoney)==null,"safe home navigation");
  String target=Policy.TARGET,owner="de.gizmo.tcg.loop";
  check(ForegroundGate.classify(target,Arrays.asList(target),target,owner,false)==ForegroundGate.State.TARGET,"game");
  check(ForegroundGate.classify("com.android.systemui",Arrays.asList((String)null),target,owner,false)==ForegroundGate.State.UNKNOWN,"overlay transit");
  check(ForegroundGate.classify(owner,Arrays.asList(target),target,owner,false)==ForegroundGate.State.TARGET,"game active behind own overlay");
  check(ForegroundGate.classify("com.other.app",Arrays.asList("com.other.app"),target,owner,false)==ForegroundGate.State.OTHER,"actual other app");
  check(ForegroundGate.classify(target,Arrays.asList(target,"com.other.app"),target,owner,false)==ForegroundGate.State.UNKNOWN,"split screen ambiguity");
  check(ForegroundGate.classify(target,Arrays.asList(owner),target,owner,false)==ForegroundGate.State.OTHER,"owner activity is not the overlay");
  check(ForegroundGate.classify(target,Arrays.asList((String)null),target,owner,false)==ForegroundGate.State.UNKNOWN,"conflicting root and missing app window");
  check(ForegroundGate.classify(target,Arrays.asList(target),target,owner,true)==ForegroundGate.State.LOCKED,"locked");
  ForegroundGate.Wait wait=new ForegroundGate.Wait();check(!wait.stop(ForegroundGate.State.UNKNOWN,0),"unknown pause");
  check(!wait.stop(ForegroundGate.State.UNKNOWN,2000),"transient unknown no stop");check(!wait.stop(ForegroundGate.State.TARGET,2500),"recovered");
  check(!wait.stop(ForegroundGate.State.OTHER,3000),"other pending");check(wait.stop(ForegroundGate.State.OTHER,5000),"real departure stop");
  Action mission=new Action("missions","Missionen",.89f,.89f,false,false);
  check(TransitionGuard.decide(mission,home,.999f,.998f,true,false,4000)==TransitionGuard.Result.WAIT,"sent gesture not confirmed");
  check(TransitionGuard.decide(mission,home,.999f,.998f,true,false,12000)==TransitionGuard.Result.RETRY_NAVIGATION,"safe nav retry");
  Action battle=new Action("battle-start","Battle!",.5f,.8f,true,true);
  check(TransitionGuard.decide(battle,lines("Solo","Battle Rules","Battle!"),.99f,.98f,true,false,31000)==TransitionGuard.Result.UNCONFIRMED,"no phantom battle count");
  check(TransitionGuard.decide(battle,lines("Your Turn","Auto Off"),.65f,.7f,true,true,5000)==TransitionGuard.Result.CONFIRMED,"confirmed battle board");
  Action open=new Action("pack-open","Open",.5f,.8f,false,false);
  check(TransitionGuard.decide(open,lines("Open"),.99f,.98f,true,false,21000)==TransitionGuard.Result.UNCONFIRMED,"no blind repeat of resource action");
  if(args.length==2){
    List<Line> sparse=read(args[0]);Set<String> seen=new HashSet<>(Arrays.asList("missions"));
    check(choose(sparse,MISSIONS,false,false,seen,true)==null,"user image full OCR misses actionable buttons");
    check(RegionPlanner.plan(MISSIONS,sparse,seen).get(0).name.equals("mission-claim-all"),"actual screen routes targeted OCR");
    List<Line> patched=new ArrayList<>(sparse);patched.addAll(read(args[1]));
    Action claim=choose(patched,MISSIONS,false,false,seen,true);
    eq("claim-all",claim);check(SafetyGate.strongSafeTarget(claim,patched,false),"actual high-confidence mission target");check(Math.abs(claim.x-.785f)<.065&&Math.abs(claim.y-.822f)<.04,"actual target location");
    check(TransitionGuard.decide(mission,patched,.69f,.67f,true,true,2500)==TransitionGuard.Result.CONFIRMED,"user actual mission destination commits nav");
    System.out.println("User screenshot: previously missing claim-all detected at "+claim.x+", "+claim.y);
  }
  System.out.println(n+" regression assertions passed");
 }
}
