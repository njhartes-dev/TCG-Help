package de.gizmo.tcg;
final class Routine {
 static final int DEFAULT_MASK=0;
 static final int[] modes={Policy.PACK,Policy.WONDER,Policy.MISSIONS,Policy.GIFTS,Policy.BATTLE};
 static final String[] names={"Gratis-Booster öffnen","Wunderwahl nutzen","Missionen abholen","Geschenke abholen","Solo-Kämpfe starten"};
 static final String[] notes={"Freie Booster","Vorhandene Ausdauer","Missionen","Geschenkbox","NPC-Auto-Kampf"};
 static int bit(int mode){for(int i=0;i<modes.length;i++)if(modes[i]==mode)return 1<<i;return 0;}
 static final String[] uiNames=names;
 static int[] uiMasks(){return new int[]{1,2,4,8,16};}
 static int count(int bits){int count=0;for(int g:uiMasks())if((bits&g)!=0)count++;return count;}
 static int next(int bits,int current){boolean ready=current<0;for(int i=0;i<modes.length;i++){if(ready&&(bits&(1<<i))!=0)return modes[i];if(modes[i]==current)ready=true;}return -1;}
 static int[] order(int stars){int[] out=new int[modes.length];int k=0;for(int f=1;f>=0;f--)for(int i=0;i<modes.length;i++)if(((stars>>i)&1)==f)out[k++]=i;return out;}
 static String summary(int bits){String s="";for(int i=0;i<modes.length;i++)if((bits&(1<<i))!=0)s+=(s.isEmpty()?"":" › ")+Policy.modeName(modes[i]);return s;}
}
