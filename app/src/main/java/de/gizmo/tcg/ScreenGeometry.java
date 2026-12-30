package de.gizmo.tcg;
import java.util.*;
/** Language-independent small coloured controls; no card art is bundled. */
final class ScreenGeometry {
 static final class Blob {int minX,minY,maxX,maxY,count; Blob(int x,int y){minX=maxX=x;minY=maxY=y;} void add(int x,int y){minX=Math.min(minX,x);maxX=Math.max(maxX,x);minY=Math.min(minY,y);maxY=Math.max(maxY,y);count++;}float x(){return (minX+maxX+1)/2f;}float y(){return(minY+maxY+1)/2f;}int w(){return maxX-minX+1;}int h(){return maxY-minY+1;}}
 static boolean orange(int c){int r=c>>>16&255,g=c>>>8&255,b=c&255;return r>=175&&g>=55&&g<=195&&b<=120&&r-g>=35&&g-b>=15;}
 static List<Blob> orangeBlobs(int[] p,int w,int h){
  boolean[] seen=new boolean[p.length];ArrayList<Blob> result=new ArrayList<>();int[] q=new int[p.length];
  for(int z=0;z<p.length;z++){
   if(seen[z]||!orange(p[z]))continue;seen[z]=true;int head=0,tail=0;q[tail++]=z;Blob blob=new Blob(z%w,z/w);
   while(head<tail){int i=q[head++],x=i%w,y=i/w;blob.add(x,y);
    for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
     int xx=x+dx,yy=y+dy;if(xx<0||xx>=w||yy<0||yy>=h)continue;int j=yy*w+xx;
     if(!seen[j]&&orange(p[j])){seen[j]=true;q[tail++]=j;}
    }
   }
   if(blob.count>=16&&blob.w()>=w*.017&&blob.w()<=w*.07&&blob.h()>=w*.012&&blob.h()<=w*.06)result.add(blob);
  }
  return result;
 }
 static int stamina(List<Blob> blobs,int w,int h){
  ArrayList<Blob> top=new ArrayList<>();for(Blob b:blobs)if(b.x()>w*.57&&b.x()<w*.94&&b.y()>h*.015&&b.y()<h*.15&&b.w()>=w*.020&&b.w()<=w*.052&&b.h()>=w*.016&&b.h()<=w*.042)top.add(b);
  top.sort((a,b)->Float.compare(a.x(),b.x()));int best=0;
  for(int i=0;i<top.size();i++){int n=1;Blob prev=top.get(i);
   for(int j=i+1;j<top.size();j++){Blob b=top.get(j);float dx=b.x()-prev.x();
    if(dx>w*.08)break;if(dx<w*.026||Math.abs(b.y()-prev.y())>w*.014||Math.abs(b.h()-prev.h())>w*.012)continue;
    n++;prev=b;
   }best=Math.max(best,n);
  }
  // With only one orange object the visual confidence is insufficient.
  return best>=2&&best<=5?best:-1;
 }
 static List<Policy.Line> wonderLines(int[] p,int w,int h,List<Policy.Line> lines,boolean choosing,boolean active){
  if(!choosing&&!active&&!Policy.wonderContext(lines))return Collections.emptyList();
  List<Blob> bs=orangeBlobs(p,w,h);int available=stamina(bs,w,h);int numeric=Policy.availableWonder(lines);
  if(numeric>=0)available=numeric;ArrayList<Policy.Line> out=new ArrayList<>();
  WonderList.inspect(p,w,h,bs,lines,out,choosing,active);
  if(available<0)return out;if(numeric<0)out.add(new Policy.Line("Wunder-Ausdauer aktuell "+available,.80f,.08f,82));
  for(Policy.Line l:lines){if(l.confidence<65||!l.n.matches("[123]")||l.y<.20||l.y>.94)continue;
   int cost=Integer.parseInt(l.n);if(cost>available)continue;
   for(Blob b:bs){float x=b.x()/w,y=b.y()/h;float dx=l.x-x;
    if(dx>.015&&dx<.13&&Math.abs(l.y-y)<.022&&b.w()>w*.025&&b.h()>w*.018){
     out.add(new Policy.Line(cost+" Wunder-Ausdauer",l.x,l.y,82));
     Policy.Line ok=Policy.exact(lines,"OK","Bestätigen","Confirm");
     if(active&&l.y>.64&&ok!=null&&ok.x>.48&&Math.abs(ok.y-l.y)<.085)out.add(new Policy.Line("Wunder Kosten Bestätigt",ok.x,ok.y,90));
     break;
    }
   }
  }
  return out;
 }
 static float[] cutLine(int[] p,int w,int h){
  int best=0,left=0,right=0,by=0,adjacent=0;
  for(int y=h/8;y<h*3/4;y++){
   int count=0,x1=w,x2=-1,run=0,longest=0;
   for(int x=0;x<w;x++){int c=p[y*w+x],r=c>>16&255,g=c>>8&255,b=c&255;
    if(r>195&&b>180&&g<150&&r-g>60&&b-g>50){count++;x1=Math.min(x1,x);x2=x;run++;longest=Math.max(longest,run);}else run=0;}
   if(count>w*.38&&longest>w*.18&&x2-x1>w*.39){
    if(best>0&&Math.abs(y-by)<5)adjacent++;
    if(count>best){best=count;left=x1;right=x2;by=y;}
   }
  }
  if(best==0||adjacent==0)return null;
  return new float[]{Math.max(.03f,(left-w*.03f)/w),(by+.5f)/h,Math.min(.97f,(right+w*.03f)/w),(by+.5f)/h};
 }
}
