package de.gizmo.tcg;
import java.util.*;
/** Candidate OCR regions; never emits a gesture or presumes a button exists. */
final class RegionPlanner {
 static final class Region{final String name;final float x1,y1,x2,y2;final boolean line;Region(String n,float a,float b,float c,float d,boolean l){name=n;x1=a;y1=b;x2=c;y2=d;line=l;}}
 static List<Region> plan(int phase,List<Policy.Line> lines,Set<String> seen){
  ArrayList<Region> r=new ArrayList<>();String t=Policy.joined(lines);
  if(SafetyGate.homeEvidence(lines)){
   if(phase==Policy.PACK)r.add(new Region("pack-art-label",.15f,.26f,.85f,.58f,false));
   if(phase==Policy.BATTLE)r.add(new Region("battle-footer",.52f,.90f,.83f,.995f,false));
   return r;
  }
  if(phase==Policy.MISSIONS||phase==Policy.GIFTS){
   if(Policy.contains(t,"tages missionen","tagliche missionen","daily missions","abgeschlossene missionen")){
    // Verified on the user's actual screenshot: two upper reward pills and
    // bottom-right Complete All; cropped OCR, not blind coordinates.
    r.add(new Region("mission-claim-all",.60f,.795f,.975f,.85f,true));
    r.add(new Region("mission-claim-top-2",.56f,.137f,.72f,.166f,true));
    r.add(new Region("mission-claim-top-3",.825f,.137f,.982f,.166f,true));
    r.add(new Region("mission-claim-top-1",.29f,.137f,.47f,.166f,true));
   }else{
    r.add(new Region("rewards-bottom",.46f,.75f,.99f,.89f,true));
    r.add(new Region("rewards-row",.54f,.20f,.99f,.73f,false));
    r.add(new Region("rewards-confirm",.18f,.63f,.85f,.88f,false));
   }
  }else if(phase==Policy.PACK){
   if(seen.contains("tear")||seen.contains("pack-open")){
    r.add(new Region("reveal-caption",.06f,.76f,.94f,.965f,false));
    r.add(new Region("opening-hint",.05f,.16f,.95f,.38f,false));
   }
   r.add(new Region("pack-open",.18f,.70f,.85f,.86f,true));
   r.add(new Region("pack-stamina",.48f,.015f,.995f,.17f,false));
   r.add(new Region("pack-next",.17f,.83f,.86f,.955f,true));
   r.add(new Region("pack-instruction",.06f,.06f,.94f,.20f,false));
  }else if(phase==Policy.WONDER){
   r.add(new Region("wonder-ok",.48f,.73f,.98f,.90f,true));
   r.add(new Region("wonder-stamina",.56f,.015f,.995f,.15f,false));
   r.add(new Region("wonder-costs",.58f,.20f,.995f,.83f,false));
   r.add(new Region("wonder-instruction",.08f,.055f,.92f,.20f,false));
  }else if(phase==Policy.BATTLE){
   if(seen.contains("battle-start")||seen.contains("auto-started-board")||Policy.soloBoard(lines)){
    r.add(new Region("battle-outcome",.08f,.12f,.92f,.45f,false));
    r.add(new Region("battle-auto",.59f,.015f,.995f,.20f,false));
    r.add(new Region("battle-result",.12f,.62f,.89f,.94f,false));
   }else{
    if(seen.contains("solo")||seen.contains("event-menu")||seen.contains("loot-stage")){
     r.add(new Region("solo-stages",.025f,.17f,.975f,.63f,false));
     r.add(new Region("solo-controls",.08f,.65f,.92f,.955f,false));
    }
    r.add(new Region("solo-entry-left",.03f,.64f,.50f,.89f,false));
    r.add(new Region("solo-entry-right",.50f,.64f,.98f,.89f,false));
    r.add(new Region("battle-start",.12f,.75f,.89f,.95f,true));
    r.add(new Region("auto-toggle",.44f,.56f,.98f,.81f,false));
   }
  }return r;
 }
 static List<Region> visual(int[] pixels,int w,int h,int phase){
  boolean[] seen=new boolean[pixels.length];int[] q=new int[pixels.length];ArrayList<float[]> boxes=new ArrayList<>();
  for(int z=0;z<pixels.length;z++){
   int c=pixels[z];if(seen[z]||!teal(c))continue;seen[z]=true;int head=0,tail=0;q[tail++]=z;int lx=w,rx=-1,ty=h,by=-1;
   while(head<tail){int i=q[head++],x=i%w,y=i/w;lx=Math.min(lx,x);rx=Math.max(rx,x);ty=Math.min(ty,y);by=Math.max(by,y);
    for(int k=0;k<4;k++){int xx=x+(k==0?-1:k==1?1:0),yy=y+(k==2?-1:k==3?1:0);if(xx<0||xx>=w||yy<0||yy>=h)continue;int j=yy*w+xx;if(!seen[j]&&teal(pixels[j])){seen[j]=true;q[tail++]=j;}}
   }
   int ww=rx-lx+1,hh=by-ty+1;if(ww<w*.14f||ww>w*.90f||hh<h*.016f||hh>h*.14f||tail<ww*hh*.22f)continue;
   float x=(lx+rx+1)/(2f*w),y=(ty+by+1)/(2f*h);
   boxes.add(new float[]{lx/(float)w,ty/(float)h,(rx+1)/(float)w,(by+1)/(float)h,x,y});
  }
  float ex=phase==Policy.GIFTS?.82f:phase==Policy.WONDER?.28f:phase==Policy.MISSIONS?.80f:phase==Policy.BATTLE?.68f:.50f;
  float ey=phase==Policy.GIFTS?.12f:phase==Policy.WONDER?.68f:phase==Policy.MISSIONS?.82f:phase==Policy.BATTLE?.88f:.80f;
  boxes.sort((a,b)->Float.compare(Math.abs(a[4]-ex)+Math.abs(a[5]-ey),Math.abs(b[4]-ex)+Math.abs(b[5]-ey)));
  ArrayList<Region> out=new ArrayList<>();
  for(float[] b:boxes){
   float ww=b[2]-b[0],hh=b[3]-b[1];
   // Inset into the coloured button: exclude rounded edges, which otherwise
   // dominate autocontrast and cause the legacy recognizer to miss the word.
   out.add(new Region("visual-button",b[0]+ww*.10f,b[1]+hh*.20f,b[2]-ww*.10f,b[3]-hh*.20f,true));
   if(out.size()==3)break;
  }return out;
 }
 private static boolean teal(int c){int r=c>>>16&255,g=c>>>8&255,b=c&255;return r<105&&g>130&&b>115&&g-r>48&&b-r>45&&Math.abs(g-b)<85;}

}
