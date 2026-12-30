package de.gizmo.tcg;
import java.io.*;import java.awt.image.*;import javax.imageio.*;import java.util.*;
class Generate{
 static String[] keys={"missions","gifts","battle-menu","solo","wonder-menu","missions-b","gifts-b","home","pack-menu","battle-b","solo-b","wonder-b","card-back"};
 static String[] files={"missions_1","gifts","battle","battle_solo_1","wonder_pick","home_missions_btn_0_mark","home_gifts_btn","home_btn_0","home_pack_expansion_btn","home_battle_btn_0","battle_solo_btn_1","home_wonder_pick_btn","wonder_pick_pick_a_card_back"};
 static double[] trims={.76,1,1,.71,.72,.76,1,1,1,1,.71,.72,1};
 static BufferedImage get(String root,int i)throws Exception{
  BufferedImage im=ImageIO.read(new File(i<5?root:root+"/../../Auto-Pokemon-TCGP-auto_pokemon_tcgp_0_1_0_beta/images",files[i]+(i<5?".jpg":".png")));return im.getSubimage(0,0,im.getWidth(),(int)(im.getHeight()*trims[i]));
 }
 static int gray(int c){return ((c>>16&255)*3+(c>>8&255)*6+(c&255))/10;}
 static int at(BufferedImage im,int x,int y){return gray(im.getRGB(x*im.getWidth()/256,y*im.getHeight()/256));}
 public static void main(String[] args)throws Exception{
  System.out.println("package de.gizmo.tcg;\nfinal class Fingerprints {static final String[] names={\""+String.join("\",\"",keys)+"\"};");
  System.out.print("static final float[] ratios={");
  for(int i=0;i<keys.length;i++){BufferedImage im=get(args[0],i);System.out.print(im.getHeight()/(float)im.getWidth()+"f,");}
  System.out.println("}; static final int[][] features={");
  for(int i=0;i<keys.length;i++){
   BufferedImage im=get(args[0],i); Random gen=new Random(4321+i);
   System.out.print("{");int n=0;
   for(int j=0;j<100000&&n<128;j++){
    int x=5+gen.nextInt(246),y=5+gen.nextInt(246),u=5+gen.nextInt(246),v=5+gen.nextInt(246);
    if(at(im,x,y)-at(im,u,v)<56)continue;
    int d=4;if(at(im,x+d,y)-at(im,u+d,v)<30||at(im,x-d,y)-at(im,u-d,v)<30||at(im,x,y+d)-at(im,u,v+d)<30||at(im,x,y-d)-at(im,u,v-d)<30)continue;
    System.out.print(x+","+y+","+u+","+v+",");n++;
   }if(n!=128)throw new IOException(keys[i]);System.out.println("},");
  }System.out.println("};}");
 }
}
