package de.gizmo.tcg;
import java.awt.image.*;import java.awt.*;import java.io.*;import javax.imageio.ImageIO;import java.util.*;
class ScreenGeometryTest{
 static void check(boolean b){if(!b)throw new AssertionError();}
 static int[] pixels(BufferedImage b){return b.getRGB(0,0,b.getWidth(),b.getHeight(),null,0,b.getWidth());}
 public static void main(String[] args)throws Exception{
  int w=360,h=780;BufferedImage b=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);Graphics2D g=b.createGraphics();
  g.setColor(Color.WHITE);g.fillRect(0,0,w,h);g.setColor(new Color(235,125,35));for(int x=238;x<=310;x+=18)g.fillOval(x,28,12,10);g.fillOval(98,660,17,14);
  int[] pix=pixels(b);check(ScreenGeometry.stamina(ScreenGeometry.orangeBlobs(pix,w,h),w,h)==5);
  java.util.List<Policy.Line> lines=Arrays.asList(new Policy.Line("Wunderwahl",.5f,.08f,95),new Policy.Line("1",.33f,.853f,95),new Policy.Line("OK",.70f,.85f,95));
  java.util.List<Policy.Line> extra=ScreenGeometry.wonderLines(pix,w,h,lines,true,true);
  check(Policy.availableWonder(extra)==5);check(Policy.contains(Policy.joined(extra),"Wunder Kosten Bestätigt"));check(extra.stream().anyMatch(x->x.n.equals("1 wunder ausdauer")));
  g.setColor(Color.WHITE);g.fillRect(0,0,w,h);g.setColor(new Color(245,30,225));g.fillRect(70,210,210,3);
  float[] line=ScreenGeometry.cutLine(pixels(b),w,h);check(line!=null&&Math.abs(line[1]-210f/h)<.01&&line[2]>line[0]);
  g.setColor(Color.WHITE);g.fillRect(0,0,w,h);g.setColor(new Color(245,30,225));g.fillRect(50,210,25,30);check(ScreenGeometry.cutLine(pixels(b),w,h)==null);
  g.dispose();System.out.println("6 geometry tests passed");
  if(args.length>0){
   BufferedImage actual=ImageIO.read(new File(args[0]));int ht=Math.round(360f*actual.getHeight()/actual.getWidth());
   BufferedImage scaled=new BufferedImage(360,ht,BufferedImage.TYPE_INT_RGB);Graphics2D ga=scaled.createGraphics();ga.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);ga.drawImage(actual,0,0,360,ht,null);ga.dispose();
   check(ScreenGeometry.stamina(ScreenGeometry.orangeBlobs(pixels(scaled),360,ht),360,ht)==5);
   System.out.println("Actual current game screenshot: 5 stamina icons recognized");
  }
 }
}
