package de.gizmo.tcg;
import java.awt.*;import java.awt.image.*;import java.io.*;import javax.imageio.ImageIO;
class NewIconTest {
 public static void main(String[] args)throws Exception{
  String[] keys={"close-x","skip-icon","back-arrow"},files={"task_click_x.jpg","task_click_skip.jpg","task_click_back.jpg"};int n=0,f=0;
  for(int k=0;k<keys.length;k++)for(int size:new int[]{29,48,75}){
   BufferedImage im=ImageIO.read(new File(args[0],files[k]));int ht=Math.round(size*im.getHeight()/(float)im.getWidth());
   BufferedImage frame=new BufferedImage(360,780,1);Graphics2D g=frame.createGraphics();
   g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);g.setColor(Color.LIGHT_GRAY);g.fillRect(0,0,360,780);
   int x=k==1?270:140,y=k==1?62:680;g.drawImage(im,x,y,size,ht,null);g.dispose();
   int[] p=frame.getRGB(0,0,360,780,null,0,360);for(int j=0;j<p.length;j++)p[j]=Generate.gray(p[j]);
   for(int a=0;a<keys.length;a++){IconSearch.Hit hit=IconSearch.find(p,780,keys[a],k==1?.03f:.78f,k==1?.25f:.98f);
    if(k==a){if(hit!=null&&Math.abs(hit.x*360-x-size*.5)<5&&Math.abs(hit.y*780-y-ht*.5)<5)n++;else System.out.println("miss "+keys[k]+" "+size);}
    else if(hit!=null){f++;System.out.println("false "+keys[a]+" in "+keys[k]);}}
  }
  System.out.println(n+"/9 new icon locations, "+f+" false matches");if(n<8||f>0)throw new AssertionError();
 }
}
