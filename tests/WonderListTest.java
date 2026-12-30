package de.gizmo.tcg;
import static de.gizmo.tcg.Policy.*;
import java.util.*;
import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.imageio.ImageIO;
import java.io.File;
class WonderListTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 static List<Line> read(int[] p,int h,String... extra){
  List<Line> lines=new ArrayList<>();
  for(String label:extra)lines.add(new Line(label,.5f,.12f,95));
  lines.addAll(ScreenGeometry.wonderLines(p,360,h,lines,true,false));return lines;
 }
 static void verify(int[] p,int h){
  List<Line> lines=read(p,h);Set<String> seen=new HashSet<>();seen.add("wonder-menu");
  check(TransitionGuard.destination("wonder-menu",lines));
  Action a=choose(lines,WONDER,false,false,seen,true);
  check(a!=null&&a.id.equals("wonder-cost-1")&&Math.abs(a.y-.661)<.01&&SafetyGate.actionBlock(a,lines)==null);
  System.out.println(a.id+" at "+a.x+","+a.y);
  check(choose(read(p,h,"Wunder-Ausdauer aktuell 0"),WONDER,false,false,seen,true)==null);
  check(choose(read(p,h,"Ausdauer auffüllen"),WONDER,false,false,seen,true)==null);
  seen.add("wonder-active");check(choose(lines,WONDER,false,false,seen,true)==null);
  List<Line> dialog=Arrays.asList(new Line("Vorhandene Wunder-Ausdauer",.5f,.45f,97),new Line("OK",.7f,.8f,97));
  check(choose(dialog,WONDER,false,false,seen,true).id.equals("wonder-confirm"));
  check(choose(Arrays.asList(new Line("Wunder-Ausdauer verwenden",.4f,.4f,96),new Line("Sanduhr",.5f,.5f,96),new Line("OK",.7f,.8f,96)),WONDER,false,false,seen,true)==null);
  seen.add("wonder-confirm");check(choose(dialog,WONDER,false,false,seen,true)==null);
  check(choose(Arrays.asList(new Line("Wunder Kosten Bestätigt",.4f,.4f,96),new Line("OK",.7f,.8f,96)),WONDER,false,false,seen,true)==null);
  check(choose(Arrays.asList(new Line("Wähle eine Karte",.5f,.18f,96),new Line("Karte 1",.5f,.46f,96)),WONDER,false,false,seen,true).id.equals("pick-card"));
 }
 public static void main(String[] args)throws Exception{
  int[] pix=new int[360*780];Arrays.fill(pix,0xffeeeeee);
  for(int y=0;y<13;y++)for(int x=0;x<15;x++){
   pix[(y+94)*360+202+x]=0xffed8220;pix[(y+509)*360+167+x]=0xffed8220;
  }
  for(int y=510;y<521;y++)for(int x=192;x<=193;x++)pix[y*360+x]=0xff222222;
  verify(pix,780);
  Arrays.fill(pix,0,360*155,0xffeeeeee);
  check(choose(read(pix,780),WONDER,false,false,Collections.singleton("wonder-menu"),true)==null);
  for(String file:args){
   BufferedImage b=ImageIO.read(new File(file));int h=Math.round(360f*b.getHeight()/b.getWidth());
   BufferedImage scaled=new BufferedImage(360,h,1);Graphics2D g=scaled.createGraphics();
   g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);g.drawImage(b,0,0,360,h,null);g.dispose();
   verify(scaled.getRGB(0,0,360,h,null,0,360),h);
  }
 }
}
