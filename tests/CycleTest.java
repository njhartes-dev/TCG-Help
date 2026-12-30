package de.gizmo.tcg;
class CycleTest {
 public static void main(String[] args){
  TaskCycle c=new TaskCycle();
  for(int m=1;m<=31;m++)for(int l=0;l<=31;l++){
   c.start(m,l);int next=Routine.next(m,-1);
   for(int pass=0;pass<5;pass++){
    int expected=pass==0?m:m&l;
    for(int p:Routine.modes)if((expected&Routine.bit(p))!=0){
     if(p!=next||c.repeats(p)!=((l&Routine.bit(p))!=0))throw new AssertionError();
     next=c.advance(p,0,false);
    }
    if(next!=Routine.next(m&l,-1))throw new AssertionError();
   }
   if((m&l)!=0&&c.delay!=30000)throw new AssertionError();
  }
  c.start(16,16);if(c.advance(Policy.BATTLE,1,true)!=-1)throw new AssertionError();
  System.out.println("992 combinations OK");
 }
}
