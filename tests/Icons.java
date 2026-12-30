package de.gizmo.tcg;
import java.awt.*;import java.awt.image.*;import java.util.*;
class Icons {
 public static void main(String[] args)throws Exception{
  int hits=0,falsePos=0;
  for(int i=0;i<Generate.keys.length;i++)for(int size:new int[]{29,48,75}){
   BufferedImage im=Generate.get(args[0],i);int h=Math.round(size*im.getHeight()/(float)im.getWidth());
   BufferedImage frame=new BufferedImage(360,780,1);Graphics2D g=frame.createGraphics();
   g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
   g.setColor(Color.LIGHT_GRAY);g.fillRect(0,0,360,780);
   int x=34+(i%5)*38,y=50+size*7;g.drawImage(im,x,y,size,h,null);g.dispose();
   int[] p=frame.getRGB(0,0,360,780,null,0,360);for(int j=0;j<p.length;j++)p[j]=Generate.gray(p[j]);
   for(String id:Generate.keys){if(!id.equals(Generate.keys[i])&&(i>=5||Arrays.asList(Generate.keys).indexOf(id)>=5))continue;
    IconSearch.Hit hit=IconSearch.find(p,780,id);
    if(id.equals(Generate.keys[i])){
     if(hit!=null&&Math.abs(hit.x*360-x-size*.5)<5&&Math.abs(hit.y*780-y-h*.5)<5)hits++;else System.out.println("miss "+id+" "+size);
    }else if(hit!=null){falsePos++;System.out.println("false "+id+" in "+Generate.keys[i]);}
   }
  }
  System.out.println(hits+"/39 correct, "+falsePos+"/60 false positives");if(falsePos>0||hits<30)throw new AssertionError();
 }
}
