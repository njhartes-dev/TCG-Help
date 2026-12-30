package de.gizmo.tcg;
import java.awt.image.*;import java.awt.*;import java.io.*;import javax.imageio.ImageIO;import java.util.*;
class RegionVisionTest{
 public static void main(String[] args)throws Exception{
  BufferedImage im=ImageIO.read(new File(args[0]));int w=360,h=Math.round(w*(float)im.getHeight()/im.getWidth());
  BufferedImage b=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);Graphics2D g=b.createGraphics();g.drawImage(im,0,0,w,h,null);g.dispose();
  java.util.List<RegionPlanner.Region> r=RegionPlanner.visual(b.getRGB(0,0,w,h,null,0,w),w,h,Policy.MISSIONS);
  if(r.isEmpty())throw new AssertionError("no colour candidates");RegionPlanner.Region a=r.get(0);
  float x=(a.x1+a.x2)/2,y=(a.y1+a.y2)/2;if(Math.abs(x-.79f)>.04||Math.abs(y-.84f)>.04)throw new AssertionError(x+","+y);
  System.out.println("Emulator screenshot: dynamic Missionen crop at "+x+","+y);
 }
}
