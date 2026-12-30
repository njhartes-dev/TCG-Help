package de.gizmo.tcg;
// Relative regions for the tall phone layout. Reject dimmed dialogs and partial matches.
final class Layout {
 final int[] p;final int w,h;
 Layout(int[] p,int w,int h){this.p=p;this.w=w;this.h=h;}
 static final int LIGHT=0,TEAL=1,ORANGE=2,BLUE=3,COLOR=4,DARK=5,INK=6;
 float area(int kind,int x1,int y1,int x2,int y2){
  int yes=0,total=0;
  for(int y=y1*h/607;y<y2*h/607;y++)for(int x=x1*w/280;x<x2*w/280;x++){
   int c=p[y*w+x],r=c>>16&255,g=c>>8&255,b=c&255;total++;
   boolean ok=kind==LIGHT?r>183&&g>198&&b>205:
    kind==TEAL?r<85&&g>150&&b>142&&Math.abs(g-b)<60:
    kind==ORANGE?r>195&&g>92&&g<220&&b<130:
    kind==BLUE?b>135&&b-r>45&&b-g>35:
    kind==COLOR?Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b))>65:
    kind==7?r<190&&g<202&&b<219:kind==INK?g-r>36&&b-r>36&&r<166:r<133&&g<150&&b<170;
   if(ok)yes++;
  }
  return yes/(float)Math.max(1,total);
 }
 boolean closeButton(){
  if(h<2*w||h>2.29*w||area(LIGHT,123,562,157,594)<.75)return false;
  int cross=0,noise=0;
  for(int y=572*h/607;y<585*h/607;y++)for(int x=133*w/280;x<147*w/280;x++){
   int c=p[y*w+x];if((c>>16&255)>165||(c>>8&255)>180||(c&255)>195)continue;
   float dx=Math.abs((x+.5f)*280/w-140),dy=Math.abs((y+.5f)*607/h-578.5f);
   if(Math.abs(dx-dy)<1.9f)cross++;else noise++;
  }
  return cross>24&&noise<cross/4;
 }
 boolean timer(){return area(7,111,354,166,363)>.085&&area(ORANGE,104,342,116,354)>.019;}
 int screen(){
  if(h<2*w||h>2.29*w)return 0;
  if(area(LIGHT,16,130,263,168)>.85&&area(LIGHT,18,480,220,558)>.86
   &&area(ORANGE,40,455,110,468)>.08&&area(TEAL,231,525,266,554)>.31
   &&area(LIGHT,148,384,262,470)>.85&&area(DARK,24,579,46,600)>.12
   &&area(COLOR,29,198,92,326)>.28&&area(COLOR,109,198,171,326)>.28
   &&area(COLOR,186,198,251,326)>.28)return 1;
  if(area(BLUE,178,10,269,138)>.40&&area(LIGHT,5,190,270,218)>.75
   &&area(TEAL,22,237,175,300)>.69&&area(LIGHT,28,529,189,599)>.72
   &&area(TEAL,181,483,252,488)>.52&&area(TEAL,181,510,252,515)>.52
   &&area(LIGHT,181,489,259,509)>.71&&area(INK,186,494,255,504)>.13
   &&area(INK,176,491,183,506)<.1&&area(INK,256,491,263,506)<.1)return 2;
  return 0;
 }
}
