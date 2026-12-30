package de.gizmo.tcg;
import java.awt.image.*;
import javax.imageio.ImageIO;
import java.io.*;
class Clip{
 public static void main(String[] args)throws Exception{
 for(String file:args){
 BufferedImage im=ImageIO.read(new File(file));
 BufferedImage resized=new BufferedImage(360,780,1); java.awt.Graphics2D g=resized.createGraphics();g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);g.drawImage(im,0,0,360,780,null);g.dispose();im=resized;
 int w=im.getWidth(),h=im.getHeight();
 int[] p=im.getRGB(0,0,w,h,null,0,w);
 Layout l=new Layout(p,w,h); System.out.println(file+" "+l.screen()+" "+l.closeButton()+" gifts "+l.area(Layout.DARK,237,65,263,85));
 }}
}
