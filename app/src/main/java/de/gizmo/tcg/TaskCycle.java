package de.gizmo.tcg;
final class TaskCycle {
 int remaining,repeats,delay,empty,baseline;
 void start(int tasks,int loops){remaining=tasks;repeats=tasks&loops;baseline=empty=delay=0;}
 boolean repeats(int phase){return (repeats&Routine.bit(phase))!=0;}
 int advance(int phase,int actions,boolean capped){
  remaining&=~Routine.bit(phase);
  if(capped){repeats&=~Routine.bit(Policy.BATTLE);remaining&=~Routine.bit(Policy.BATTLE);}
  delay=1000;
  if(remaining==0){
   remaining=repeats;
   empty=actions==baseline?Math.min(3,empty+1):0;baseline=actions;
   delay=empty==0?3000:empty==1?8000:empty==2?15000:30000;
  }
  return Routine.next(remaining,-1);
 }
}
