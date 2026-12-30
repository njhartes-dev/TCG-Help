package de.gizmo.tcg;
import java.util.*;
final class IconSearch {
 static final int WIDTH=360;
 static final class Hit{
  final String id; final float x,y,confidence;
  Hit(String id,float x,float y,float confidence){this.id=id;this.x=x;this.y=y;this.confidence=confidence;}
 }
 // Each feature describes a luminance ordering between two normalized locations.
 static Hit find(int[] grey,int h,String id){
  return find(grey,h,id,0,1);
 }
 static Hit menu(int[] grey,int h,String id){
  float min=id.startsWith("battle")||id.equals("home")?.75f:id.startsWith("missions")?.53f:id.startsWith("wonder")?.39f:0;
  float max=id.startsWith("gifts")?.37f:id.startsWith("solo")?.87f:1;
  return find(grey,h,id,min,max);
 }
 static Hit find(int[] grey,int h,String id,float min,float max){
  return search(grey,h,id,min,max,null);
 }
 static Hit grid(int[] grey,int h){
  List<Hit> hits=new ArrayList<>();
  search(grey,h,"card-back",.22f,.81f,hits);
  if(hits.size()!=5)return null;
  Collections.sort(hits,(a,b)->Float.compare(a.y,b.y));
  List<Hit> top=hits.subList(0,3), bottom=hits.subList(3,5);
  if(top.get(2).y-top.get(0).y>.04||bottom.get(1).y-bottom.get(0).y>.04)return null;
  float dy=bottom.get(0).y-top.get(2).y;
  if(dy<.10||dy>.32)return null;
  top.sort((a,b)->Float.compare(a.x,b.x));bottom.sort((a,b)->Float.compare(a.x,b.x));
  if(Math.abs(top.get(1).x-.5)>.08||top.get(0).x>.31||top.get(2).x<.69||
     Math.abs(bottom.get(0).x-.35)>.09||Math.abs(bottom.get(1).x-.65)>.09)return null;
  return top.get(1);
 }
 static Hit search(int[] grey,int h,String id,float min,float max,List<Hit> hits){
  int w=WIDTH;int k=Arrays.asList(Fingerprints.names).indexOf(id);if(k<0)return null;
  int[] f=Fingerprints.features[k];int n=f.length/4;
  int best=0;float bx=0,by=0;int other=0;
  int[] a=new int[n],b=new int[n];
  for(int size=hits==null?16:60;size<=(hits==null?106:116);size+=hits==null?(size<32?1:Math.max(1,size/14)):2){
   int ht=Math.round(size*Fingerprints.ratios[k]);
   for(int i=0;i<n;i++){
    a[i]=f[4*i]*size/256+w*(f[4*i+1]*ht/256);
    b[i]=f[4*i+2]*size/256+w*(f[4*i+3]*ht/256);
   }
   int step=Math.max(1,size/32);
   int first=h/25;first+=Math.max(0,((int)(min*h)-ht/2-first)/step)*step;
   int end=Math.min(h-h/50-ht,(int)(max*h)-ht/2+1);
   for(int y=first;y<end;y+=step)for(int x=0;x+size<w;x+=step){
    int base=y*w+x,miss=0;
    for(int j=0;j<n;j++){
     if(grey[base+a[j]]-grey[base+b[j]]<12)miss++;
     if((j==4&&miss==5)||(j==11&&miss>4)||(j==39&&miss>9)||miss>n/6){miss=n;break;}
    }
    int score=n-miss;if(score<n*0.84)continue;
    float cx=(x+size*.5f)/w,cy=(y+ht*.5f)/h;
    if(hits!=null&&score>=n*.90){
     boolean duplicate=false;
     for(Hit hit:hits)if(Math.abs(cx-hit.x)<.09&&Math.abs(cy-hit.y)<.06){duplicate=true;break;}
     if(!duplicate)hits.add(new Hit(id,cx,cy,score/(float)n));
     if(hits.size()>5)return null;
    }
    boolean far=Math.abs(cx-bx)>.075||Math.abs(cy-by)>.045;
    if(score>best){if(far)other=Math.max(other,best);best=score;bx=cx;by=cy;}
    else if(far)other=Math.max(other,score);
   }
  }
  return best>=n*(id.startsWith("solo")?.94:.90)&&(id.equals("card-back")||best-other>=n*.045)?new Hit(id,bx,by,best/(float)n):null;
 }
}
