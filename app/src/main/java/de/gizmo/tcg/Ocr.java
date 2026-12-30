package de.gizmo.tcg;
import android.content.Context;
import android.graphics.Bitmap;
import com.googlecode.tesseract.android.TessBaseAPI;
import com.googlecode.tesseract.android.ResultIterator;
import java.io.*;import java.util.*;
final class Ocr {
    private final Context context;private TessBaseAPI api;
    Ocr(Context c){context=c;}
    private void prepare() throws IOException {
        if(api!=null)return;
        File root=new File(context.getFilesDir(),"ocr"),td=new File(root,"tessdata");
        if(!td.isDirectory()&&!td.mkdirs())throw new IOException("OCR directory");
        for(String lang:new String[]{"deu","eng"}){
            String name=lang+".traineddata";File dest=new File(td,name);
            if(dest.length()>1000000)continue;
            File partial=new File(td,name+".tmp");
            try(InputStream in=context.getAssets().open("tessdata/"+name);OutputStream out=new FileOutputStream(partial)){
                byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
            }
            if(!partial.renameTo(dest))throw new IOException("OCR data");
        }
        TessBaseAPI a=new TessBaseAPI();
        if(!a.init(root.getAbsolutePath(),"deu+eng")){a.end();throw new IOException("OCR model initialization failed");}
        api=a;
    }
    void warmup() throws IOException {prepare();}
    List<Policy.Line> scan(Bitmap image) throws IOException{return scan(image,-1,Collections.emptySet());}
    List<Policy.Line> scan(Bitmap image,int phase,Set<String> seen) throws IOException{
        prepare();ArrayList<Policy.Line> list=new ArrayList<>();
        int w=Math.min(900,image.getWidth()),h=Math.max(1,Math.round(image.getHeight()*w/(float)image.getWidth()));
        Bitmap small=Bitmap.createScaledBitmap(image,w,h,true);
        try{
            list.addAll(read(small,false,0,0,1,1));
            if(phase>=0){
                List<RegionPlanner.Region> textRegions=RegionPlanner.plan(phase,list,seen);
                int vw=360,vh=Math.round(360f*small.getHeight()/small.getWidth());Bitmap v=Bitmap.createScaledBitmap(small,vw,vh,true);int[] colors=new int[vw*vh];v.getPixels(colors,0,vw,0,0,vw,vh);if(v!=small)v.recycle();
                List<RegionPlanner.Region> regions=new ArrayList<>();
                boolean daily=phase==Policy.MISSIONS&&Policy.contains(Policy.joined(list),"tages missionen","tagliche missionen","daily missions","abgeschlossene missionen");
                boolean menu=!seen.isEmpty()&&!SafetyGate.homeEvidence(list);
                if(daily)regions.addAll(textRegions);
                else if(menu)regions.addAll(textRegions.subList(0,Math.min(2,textRegions.size())));
                regions.addAll(RegionPlanner.visual(colors,vw,vh,phase));
                if(!daily)regions.addAll(textRegions.subList(menu?Math.min(2,textRegions.size()):0,textRegions.size()));
                int count=0;
                for(RegionPlanner.Region r:regions){
                    if(count++>=(menu?8:5))break;
                    Bitmap crop=contrastCrop(small,r);
                    if(crop==null)continue;
                    boolean decisive=false;
                    try{
                        for(Policy.Line line:read(crop,r.line,r.x1,r.y1,r.x2-r.x1,r.y2-r.y1)){
                            if(line.confidence<58||line.n.length()<1)continue;
                            boolean dup=false;
                            for(Policy.Line already:list)if(already.n.equals(line.n)&&Math.abs(already.x-line.x)<.035&&Math.abs(already.y-line.y)<.022){dup=true;break;}
                            if(!dup)list.add(line);
                            if(line.confidence>=80&&(phase==Policy.MISSIONS&&Policy.has(line.n,"missionen","alle abschliessen","complete all")||phase==Policy.GIFTS&&Policy.has(line.n,"geschenke","gifts","claim all")||phase==Policy.BATTLE&&Policy.has(line.n,"solo","kampf","battle")||phase==Policy.WONDER&&Policy.has(line.n,"wunderwahl","wonder pick")))decisive=true;
                        }
                    }finally{crop.recycle();}
                    if(decisive)break;
                }
            }
        }finally{if(small!=image)small.recycle();}
        return list;
    }
    private Bitmap contrastCrop(Bitmap b,RegionPlanner.Region r){
        int w=b.getWidth(),h=b.getHeight(),x=Math.max(0,Math.round(r.x1*w)),y=Math.max(0,Math.round(r.y1*h));
        int cw=Math.min(w-x,Math.round((r.x2-r.x1)*w)),ch=Math.min(h-y,Math.round((r.y2-r.y1)*h));
        if(cw<20||ch<12)return null;
        int[] p=new int[cw*ch];b.getPixels(p,0,cw,x,y,cw,ch);int lo=255,hi=0;
        for(int i=0;i<p.length;i++){int c=p[i],g=((c>>16&255)*299+(c>>8&255)*587+(c&255)*114)/1000;p[i]=g;lo=Math.min(lo,g);hi=Math.max(hi,g);}
        if(hi-lo<24)return null;for(int i=0;i<p.length;i++){int v=(p[i]-lo)*255/(hi-lo);p[i]=0xff000000|v<<16|v<<8|v;}
        Bitmap contrast=Bitmap.createBitmap(p,cw,ch,Bitmap.Config.ARGB_8888);
        float scale=Math.min(2f,Math.min(1100f/cw,520f/ch));if(scale<=1)return contrast;
        Bitmap enlarged=Bitmap.createScaledBitmap(contrast,Math.round(cw*scale),Math.round(ch*scale),true);if(enlarged!=contrast)contrast.recycle();return enlarged;
    }
    private List<Policy.Line> read(Bitmap im,boolean line,float ox,float oy,float sx,float sy){
        ArrayList<Policy.Line> list=new ArrayList<>();int w=im.getWidth(),h=im.getHeight();
        api.setPageSegMode(line?TessBaseAPI.PageSegMode.PSM_SINGLE_LINE:TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT);
        try{
            api.setImage(im);api.getUTF8Text();ResultIterator it=api.getResultIterator();
            if(it!=null){int level=TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE;
                try{it.begin();do{
                    String t=it.getUTF8Text(level);int[] box=it.getBoundingBox(level);float c=it.confidence(level);
                    if(t!=null&&box!=null&&box.length==4&&box[2]>box[0]&&box[3]>box[1]&&!t.trim().isEmpty())
                        list.add(new Policy.Line(t.trim(),ox+sx*(box[0]+box[2])/(2f*w),oy+sy*(box[1]+box[3])/(2f*h),c));
                }while(it.next(level));}finally{it.delete();}
            }
        }finally{api.clear();}
        return list;
    }
    void close(){if(api!=null){api.end();api=null;}}
}
