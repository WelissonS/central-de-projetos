package app.centralprojetos.identity;
import java.util.Arrays;
public final class TestProjectsTest {
 static int n;
 static void ok(boolean b,String s){if(!b)throw new AssertionError(s);n++;System.out.println("OK "+s);}
 static void reject(Runnable r,String s){boolean rejected=false;try{r.run();}catch(IllegalArgumentException|IllegalStateException e){rejected=true;}ok(rejected,s);}
 public static void main(String[] args){
  TestProjects a=TestProjects.empty(),b=a.add(),c=b.advance(0),d=c.advance(0);
  ok(a.count()==0&&b.count()==1,"immutable add");
  ok(b.stage(0)==0&&c.stage(0)==1&&d.stage(0)==2,"status transitions");
  ok(d.advance(0).stage(0)==0,"status cycle");
  ok(Arrays.equals(d.encode(),TestProjects.decode(d.encode()).encode()),"round trip");
  reject(()->TestProjects.decode(new byte[]{2,0}),"wrong format");
  reject(()->TestProjects.decode(new byte[]{1,1}),"truncated");
  reject(()->TestProjects.decode(new byte[]{1,0,0}),"trailing data");
  reject(()->TestProjects.decode(new byte[]{1,1,3}),"invalid status");
  reject(()->a.advance(0),"unknown project");
  TestProjects full=a;for(int i=0;i<TestProjects.MAX;i++)full=full.add();
  final TestProjects limit=full;reject(limit::add,"bounded project count");
  System.out.println(n+" offline catalogue checks passed");
 }
}
