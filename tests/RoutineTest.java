package de.gizmo.tcg;
import java.util.*;
public class RoutineTest {
 public static void main(String[] args){
  for(int m=0;m<(1<<Routine.modes.length);m++){
   int cursor=-1;
   Set<Integer> ids=new HashSet<>();
   boolean plain=false;
   for(int i:Routine.order(m)){
    boolean star=(m&(1<<i))!=0;
    if(star&&plain||!ids.add(i))throw new AssertionError();
    if(!star)plain=true;
   }
   if(ids.size()!=Routine.modes.length)throw new AssertionError();
   for(int i=0;i<Routine.modes.length;i++)if((m&(1<<i))!=0){
    cursor=Routine.next(m,cursor);
    if(cursor!=Routine.modes[i]||!Routine.summary(m).contains(Policy.modeName(cursor)))throw new AssertionError();
   }
   if(Routine.next(m,cursor)!=-1)throw new AssertionError();
  }
  System.out.println("32 routes and favorites combinations OK");
 }
}
