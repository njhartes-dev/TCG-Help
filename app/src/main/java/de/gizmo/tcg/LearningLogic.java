package de.gizmo.tcg;

import java.util.*;

/** Pure matching/ordering helpers, with no Android or network dependency. */
final class LearningLogic {
    static int[] hashContext(List<Policy.Line> lines){
        TreeSet<Integer> set=new TreeSet<>();
        for(Policy.Line l:lines)if(l.confidence>=50)for(String w:l.n.split(" ")){
            if(w.length()>=3&&w.matches("[a-z]+"))set.add(w.hashCode());
        }
        int[] a=new int[Math.min(96,set.size())];int i=0;for(int v:set){if(i==a.length)break;a[i++]=v;}return a;
    }
    static float contextOverlap(int[] a,int[] b){
        if(a.length==0||b.length==0)return 0;int i=0,j=0,both=0;
        while(i<a.length&&j<b.length){if(a[i]==b[j]){both++;i++;j++;}else if(a[i]<b[j])i++;else j++;}
        return both/(float)Math.max(a.length,b.length);
    }
    static boolean modeMatches(int requested,int learned){
        return requested==learned||(requested==Policy.MISSIONS&&learned==Policy.REWARD);
    }
    static boolean prefer(boolean sameSession,int order,float score,int cost,boolean bestSame,int bestOrder,float bestScore,int bestCost,int mode){
        if(mode==Policy.WONDER&&cost>0&&bestCost>0&&cost!=bestCost)return cost>bestCost;
        if(sameSession!=bestSame)return sameSession;
        // Two strongly matching frames often correspond to successive gestures on one board.
        // Respect demonstrated order instead of selecting an arbitrary gesture.
        if(sameSession&&Math.abs(score-bestScore)<.035f)return order<bestOrder;
        return score>bestScore;
    }
}
