package de.gizmo.tcg;
import java.util.*;
import static de.gizmo.tcg.Policy.*;
/** Inspect the centred stamina chip at the foot of a five-card offer. */
final class WonderList {
 static final String MARK="Wunderwahl Angebotsliste";
 static boolean present(List<Line> lines){return exact(lines,MARK)!=null;}
 static boolean dark(int c){return ((c>>16&255)*3+(c>>8&255)*6+(c&255))<1400;}
 static boolean singleStroke(int[] p,int w,ScreenGeometry.Blob b){
  int cx=Math.round(b.x()),cy=Math.round(b.y());
  int left=w,right=0,top=p.length,bottom=0,n=0;
  for(int y=cy-9;y<=cy+9;y++)for(int x=cx+11;x<=cx+31;x++){
   if(!dark(p[y*w+x]))continue;
   left=Math.min(left,x);right=Math.max(right,x);top=Math.min(top,y);bottom=Math.max(bottom,y);n++;
  }
  return right-left>=1&&right-left<=4&&bottom-top>=8&&bottom-top<=13&&n>=15&&n<=39&&
     left-cx>=13&&right-cx<=23&&Math.abs((top+bottom)/2f-cy)<3;
 }
 static void inspect(int[] p,int w,int h,List<ScreenGeometry.Blob> blobs,List<Line> lines,List<Line> out,boolean choosing,boolean active){
  if(w!=360||h<580||active||blockReason(lines)!=null||SafetyGate.homeEvidence(lines)||wonderEmpty(lines))return;
  Line title=exact(lines,"wunderwahl","wonder pick","wunder wahl");
  if(!choosing&&(title==null||title.y>.16f))return;
  boolean top=false;
  for(ScreenGeometry.Blob b:blobs)if(b.y()>.085*h&&b.y()<.155*h&&b.x()>.30*w&&b.x()<.61*w&&b.w()>=11&&b.w()<=18&&b.h()>=9&&b.h()<=16&&b.count>=55)top=true;
  for(ScreenGeometry.Blob b:blobs){
   if(b.x()<.45*w||b.x()>.50*w||b.y()<.27*h||b.y()>.91*h||b.w()<13||b.w()>21||b.h()<10||b.h()>18||b.count<75)continue;
   if(!singleStroke(p,w,b))continue;
   int y=Math.round(b.y());int bright=0;
   for(int x=136;x<224;x++)if((p[y*w+x]>>8&255)>210)bright++;
   if(bright<55)continue;
   out.add(new Line(MARK,.5f,b.y()/h,96));
   int available=availableWonder(lines);
   if(available==0||(!top&&available<1))continue;
   out.add(new Line("1 Wunder-Ausdauer",.5f,b.y()/h,95));
  }
 }
}
