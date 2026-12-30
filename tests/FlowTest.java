package de.gizmo.tcg;
import java.awt.*;
import java.awt.image.*;
import java.util.*;
import static de.gizmo.tcg.Policy.*;
class FlowTest {
 static Set<String> seen=new HashSet<>();
 static void test(int phase,String expected,String... words){
  ArrayList<Line> lines=new ArrayList<>();float y=.64f;
  for(String word:words){lines.add(new Line(word,.68f,y,95));y+=.06f;}
  Action a=choose(lines,phase,true,phase==BATTLE,seen);
  if(!Objects.equals(expected,a==null?null:a.id))throw new AssertionError(expected+" got "+(a==null?"null":a.id));
  if(a!=null)Flow.record(seen,a.id);
 }
 public static void main(String[] args)throws Exception{
  seen.add("wonder-active");
  test(WONDER,"pick-card","Wähle eine Karte","Karte 1");
  test(WONDER,null,"Wunderwahl","3 Energie");
  test(WONDER,"wonder-reveal","Zum Fortfahren tippen");
  test(WONDER,"wonder-result","Karte erhalten","Weiter");
  test(WONDER,"wonder-cost-3","Wunderwahl","3 Energie");
  test(BATTLE,"battle-next","Sieg!","Tippe, um fortzufahren");
  test(BATTLE,"battle-next","Tap to proceed");
  test(BATTLE,"result","Spieler-EP","Weiter");
  test(BATTLE,null,"Tap to proceed");
  test(MISSIONS,"claim","Abgeschlossene Missionen","Abschließen");
  test(MISSIONS,"reward-next","Zum Fortfahren tippen");
  test(MISSIONS,"reward-close","Du hast erhalten","OK");
  test(MISSIONS,null,"Du hast erhalten","OK","Pokégold verwenden");
  test(PACK,"pack-open","Du kannst jetzt 1 Boosterpack öffnen","1 Pack öffnen");
  test(PACK,null,"Du kannst jetzt 1 Boosterpack öffnen","1 Pack öffnen","Sanduhren ausgeben");
  System.out.println("15 flow checks OK");
  if(args.length==0)return; BufferedImage im=Generate.get(args[0],12);
  for(int size:new int[]{72,84,93,99,104}){
   BufferedImage f=new BufferedImage(360,780,1);Graphics2D g=f.createGraphics();
   g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
   g.setColor(Color.WHITE);g.fillRect(0,0,360,780);
   int[] xs={70,180,290,125,235};
   for(int n=0;n<5;n++){
    g.drawImage(im,xs[n]-size/2,n<3?220:390,size,Math.round(size*1.4f),null);
    if(n<3)continue;
    int[] p=f.getRGB(0,0,360,780,null,0,360);for(int i=0;i<p.length;i++)p[i]=Generate.gray(p[i]);
    IconSearch.Hit hit=IconSearch.grid(p,780);
    if((n==4)!=(hit!=null))throw new AssertionError("size "+size+" count "+(n+1));
   }g.dispose();
  }
  System.out.println("10 grid tests OK");
 }
}
