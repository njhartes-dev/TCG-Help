package de.gizmo.tcg;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Base64;
import org.json.*;
import java.util.*;
import java.io.*;

final class VisualRule {
    final String name,id,session,variant;
    final int phase,order,priority;
    final long duration;
    final boolean solo,start;
    final float x,y,endX,endY,aspect;
    final byte[] screen,patch,detail;
    final float[] trajectory;
    final int[] context;
    VisualRule(String n,String id,int p,boolean s,boolean b,float x,float y,float endX,float endY,float a,byte[] sc,byte[] pt){
        this(n,id,p,s,b,x,y,endX,endY,a,sc,pt,new byte[0],new float[]{x,y,endX,endY},Math.abs(x-endX)>.024f||Math.abs(y-endY)>.024f?520:85,"",0,new int[0],"",0);
    }
    VisualRule(String n,String id,int p,boolean s,boolean b,float x,float y,float endX,float endY,float a,byte[] sc,byte[] pt,byte[] detail,float[] trajectory,long duration,String session,int order,int[] context,String variant,int priority){
        this.name=n;this.id=id;phase=p;solo=s;start=b;this.x=x;this.y=y;this.endX=endX;this.endY=endY;aspect=a;screen=sc;patch=pt;this.detail=detail;this.trajectory=trajectory;this.duration=duration;this.session=session;this.order=order;this.context=context;this.variant=variant;this.priority=priority;
    }
    boolean recorded(){return !session.isEmpty();}
    static byte[] sample(Bitmap image,float l,float t,float r,float b,int cols,int rows){
        int w=image.getWidth(),h=image.getHeight();byte[] out=new byte[cols*rows*3];int i=0;
        for(int yy=0;yy<rows;yy++)for(int xx=0;xx<cols;xx++){
            int p=image.getPixel(Math.max(0,Math.min(w-1,(int)((l+(r-l)*(xx+.5f)/cols)*w))),Math.max(0,Math.min(h-1,(int)((t+(b-t)*(yy+.5f)/rows)*h))));
            out[i++]=(byte)(p>>16);out[i++]=(byte)(p>>8);out[i++]=(byte)p;
        }return out;
    }
    static byte[] whole(Bitmap b){return sample(b,.02f,.045f,.98f,.97f,32,64);}
    static byte[] detail(Bitmap b){return sample(b,.015f,.04f,.985f,.98f,72,144);}
    static byte[] patch(Bitmap b,float px,float py) {
        return sample(b,Math.max(0,px-.10f),Math.max(0,py-.035f),Math.min(1,px+.10f),Math.min(1,py+.035f),32,24);
    }
    static float score(byte[] a,byte[] b){
        if(a==null||b==null||a.length!=b.length||a.length==0)return 0;long sum=0;
        for(int i=0;i<a.length;i++)sum+=Math.abs((a[i]&255)-(b[i]&255));return 1-sum/(255f*a.length);
    }
    static float contrast(byte[] a){long sum=0;for(byte p:a)sum+=p&255;float mean=sum/(float)a.length;float v=0;for(byte p:a)v+=Math.abs((p&255)-mean);return v/(255*a.length);}
    static VisualRule create(Bitmap b,String name,int phase,boolean solo,boolean start,float x,float y,float endX,float endY){
        byte[] patch=patch(b,x,y);if(contrast(patch)<.035f)throw new IllegalArgumentException("Schaltfläche nicht deutlich genug");
        return new VisualRule(name,UUID.randomUUID().toString(),phase,solo,start,x,y,endX,endY,b.getWidth()/(float)b.getHeight(),whole(b),patch);
    }
    static VisualRule record(Bitmap b,int mode,String session,int order,float[] path,long duration,List<Policy.Line> lines){
        if(path.length<4||path.length>128||path.length%2!=0)throw new IllegalArgumentException("Geste ungültig");
        for(float p:path)if(!Float.isFinite(p)||p<0||p>1)throw new IllegalArgumentException("Geste außerhalb");
        float x=path[0],y=path[1],ex=path[path.length-2],ey=path[path.length-1];
        byte[] local=patch(b,x,y);
        if(contrast(local)<.012f&&contrast(whole(b))<.035f)throw new IllegalArgumentException("Bild nicht unterscheidbar");
        Policy.Action guessed=Policy.choose(lines,mode,mode==Policy.BATTLE,false,new HashSet<>());
        boolean start=guessed!=null&&guessed.start&&Math.abs(guessed.x-x)<.10f&&Math.abs(guessed.y-y)<.07f;
        int cost=mode==Policy.WONDER?Policy.wonderCostAt(lines,x,y):0;
        String label=Policy.modeName(mode)+" · Schritt "+order+(cost>0?" ("+cost+" Energie)":"");
        String v=cost>0?"wonder-pick":"";
        return new VisualRule(label,UUID.randomUUID().toString(),mode,mode==Policy.BATTLE,start,x,y,ex,ey,b.getWidth()/(float)b.getHeight(),whole(b),local,detail(b),path,Math.max(65,Math.min(3000,duration)),session,order,LearningLogic.hashContext(lines),v,cost);
    }
    float match(Bitmap b,byte[] current,byte[] currentDetail,int[] currentContext,boolean ocrUsable){
        if(Math.abs(b.getWidth()/(float)b.getHeight()-aspect)>.009f)return 0;
        float screenScore=score(screen,current);
        if(!recorded()){
            if(!ocrUsable||screenScore<.96f)return 0;
            float patchScore=score(patch,patch(b,x,y));return patchScore>=.97f?Math.min(screenScore,patchScore):0;
        }
        // A missing OCR line is not a license to guess. Visual-only replay must be
        // especially close to an explicitly demonstrated, known-free screen.
        boolean contextOk=context.length>=2&&currentContext.length>=2&&LearningLogic.contextOverlap(context,currentContext)>=.58f;
        boolean strict=!contextOk||!ocrUsable;
        if(screenScore<(strict?.979f:.945f))return 0;
        float patchScore=score(patch,patch(b,x,y));
        if(patchScore<(strict?.986f:.973f))return 0;
        float detailScore=score(detail,currentDetail);
        if(detailScore<(strict?.979f:.954f))return 0;
        return Math.min(screenScore,Math.min(patchScore,detailScore));
    }
    Policy.Action action(){return new Policy.Action("learned:"+id,name,x,y,endX,endY,solo,start,trajectory,duration);}
    JSONObject json() throws JSONException {
        JSONObject o=new JSONObject();o.put("name",name).put("id",id).put("phase",phase).put("solo",solo).put("start",start).put("x",x).put("y",y).put("endX",endX).put("endY",endY).put("aspect",aspect)
        .put("screen",Base64.encodeToString(screen,Base64.NO_WRAP)).put("patch",Base64.encodeToString(patch,Base64.NO_WRAP));
        if(recorded()){JSONArray p=new JSONArray(),t=new JSONArray();for(float v:trajectory)p.put((double)v);for(int v:context)t.put(v);
            o.put("session",session).put("order",order).put("duration",duration).put("trajectory",p).put("context",t).put("detail",Base64.encodeToString(detail,Base64.NO_WRAP)).put("variant",variant).put("priority",priority);}
        return o;
    }
    static VisualRule from(JSONObject o) throws JSONException{
        float x=(float)o.getDouble("x"),y=(float)o.getDouble("y"),ex=(float)o.optDouble("endX",x),ey=(float)o.optDouble("endY",y);
        JSONArray p=o.optJSONArray("trajectory"),c=o.optJSONArray("context");
        float[] path=new float[]{x,y,ex,ey};if(p!=null){path=new float[p.length()];for(int i=0;i<path.length;i++)path[i]=(float)p.getDouble(i);}
        int[] context=c==null?new int[0]:new int[c.length()];for(int i=0;i<context.length;i++)context[i]=c.getInt(i);
        return new VisualRule(o.getString("name"),o.getString("id"),o.getInt("phase"),o.getBoolean("solo"),o.getBoolean("start"),x,y,ex,ey,(float)o.getDouble("aspect"),
        Base64.decode(o.getString("screen"),Base64.NO_WRAP),Base64.decode(o.getString("patch"),Base64.NO_WRAP),Base64.decode(o.optString("detail",""),Base64.NO_WRAP),path,o.optLong("duration",Math.abs(x-ex)>.024f||Math.abs(y-ey)>.024f?520:85),o.optString("session",""),o.optInt("order",0),context,o.optString("variant",""),o.optInt("priority",0));
    }
    static final String FILE="visual-rules.json", RECORD_FILE="recorded-rules.jsonl";
    static List<VisualRule> loadManual(Context c) throws Exception {
        ArrayList<VisualRule> out=new ArrayList<>();File f=new File(c.getFilesDir(),FILE);if(!f.exists())return out;
        try(InputStream in=new FileInputStream(f);ByteArrayOutputStream buf=new ByteArrayOutputStream()){
            byte[] data=new byte[8192];int n;while((n=in.read(data))!=-1)buf.write(data,0,n);
            JSONArray a=new JSONArray(buf.toString("UTF-8"));for(int i=0;i<a.length();i++)out.add(from(a.getJSONObject(i)));
        }return out;
    }
    static synchronized List<VisualRule> load(Context c){
        try {
            List<VisualRule> out=loadManual(c);File f=new File(c.getFilesDir(),RECORD_FILE);if(!f.exists())return out;
            try(BufferedReader br=new BufferedReader(new InputStreamReader(new FileInputStream(f),"UTF-8"))){
                String line;while((line=br.readLine())!=null)if(!line.isEmpty()){
                    try{out.add(from(new JSONObject(line)));}catch(JSONException bad){/* a torn final write is skipped */}
                }
            }return out;
        }catch(Exception e){throw new IllegalStateException("Regeln konnten nicht gelesen werden",e);}
    }
    static synchronized void save(Context c,VisualRule added) throws Exception {
        List<VisualRule> all=loadManual(c);if(all.size()>=80)throw new IllegalStateException("Maximal 80 manuelle Regeln");
        all.add(added);JSONArray a=new JSONArray();for(VisualRule r:all)a.put(r.json());
        File tmp=new File(c.getFilesDir(),FILE+".tmp"),dest=new File(c.getFilesDir(),FILE);
        try(OutputStream out=new FileOutputStream(tmp)){out.write(a.toString().getBytes("UTF-8"));}
        if(!tmp.renameTo(dest))throw new IOException("Regel nicht gespeichert");
    }
    static synchronized void appendRecord(Context c,VisualRule rule) throws Exception {
        File f=new File(c.getFilesDir(),RECORD_FILE);
        if(f.length()>64*1024*1024L)throw new IOException("Lernspeicher voll");
        try(OutputStream out=new FileOutputStream(f,true)){out.write((rule.json().toString()+"\n").getBytes("UTF-8"));out.flush();}
    }
    static synchronized void clear(Context c){new File(c.getFilesDir(),FILE).delete();new File(c.getFilesDir(),RECORD_FILE).delete();}
}
