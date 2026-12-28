package dev.echopantheons;

import dev.echopantheons.Archive.Profile;
import static dev.echopantheons.SandboxWorld.*;
import static dev.echopantheons.Waystones.*;
import static dev.echopantheons.JournalChecks.*;

public final class WaystoneChecks {
    static final Point A=CENTER,B=CENTER.offset(2064,-416);
    static final class Road extends InterworldChecks.Plane {
        boolean cold,refuse;
        Road(){
            far=new InterworldChecks.Plane();far.interworld=true;far.far=this;
            place(A,BLOCK,0);place(B,BLOCK,0);
        }
        public boolean ready(int x,int z){return !(cold&&x>=B.x-4);}
        public boolean request(Point point,int radius){
            check(B.equals(point)&&radius==0,"only the visited target");
            return super.request(point,radius);
        }
        public boolean cross(Pilgrim passenger,Point to,float yaw,float pitch){
            return !refuse&&super.cross(passenger,to,yaw,pitch);
        }
        void wait(Guest p,int n){for(int i=0;i<n;i++){now++;p.state().tick(p);}}
        Guest walker(){
            Guest p=guest();p.position=A.offset(0,2);visit(p,A);
            p.position=B.offset(-2,0);visit(p,B);p.position=A.offset(0,2);
            p.hold("ender_pearl");charge(p,A);
            return p;
        }
    }
    static void book(){
        Road w=new Road();Guest p=w.guest(),other=w.guest();
        check(Journal.block(p,A)&&index(p.data(),A)==0,"remember first");
        render(p.page);
        check(visit(p,B)<0&&index(p.data(),B)<0,"no remote record");
        p.position=B.offset(-2,0);
        check(Journal.block(p,B)&&index(p.data(),B)==1&&index(other.data(),B)==-1,"personal visit");
        p.hold("ender_pearl");
        p.named[p.selected()]=true;click(p,"4 перехода за");
        check(fuel(p.data())==0,"protect named items");
        p.named[p.selected()]=false;
        p.give("ender_pearl",1,"");
        click(p,"4 перехода за");render(p.page);
        check(fuel(p.data())==4&&p.count("ender_pearl")==1,"one pearl");
        charge(p,B);check(p.count("ender_pearl")==1,"full charge");
        Page old=p.page;int btn=find(old,"К знаку");
        click(p,"К знаку");w.now++;
        Journal.click(p,old.nonce,btn);
        w.wait(p,7);check(p.position.distanceSq(B)<9&&fuel(p.data())==4,"windup and replay");
        w.wait(p,3);check(p.position.distanceSq(A)==1&&fuel(p.data())==3,"single transfer");
        check(depart(p,A,1)!=null,"cooldown");w.reload();w.now+=105;
        check(fuel(p.data())==3&&known(p,1)&&known(p,0),"restart");
        for(int i=1;i<=3;i++){
            int slot=i%2;Point from=slot==1?A:B,to=slot==1?B:A;
            check(depart(p,from,slot)==null,"travel "+i);
            w.wait(p,12);
            check(p.position.distanceSq(to)==1&&fuel(p.data())==3-i,"spent "+i);
            w.now+=101;
        }
        check(depart(p,B,0)!=null,"finite");
        check(Journal.block(p,B),"edit");click(p,"Изменить список");render(p.page);click(p,"№1");
        check(!known(p,0)&&known(p,1)&&w.at(A).equals(BLOCK),"forget mark, keep block");
    }
    static void interruption(){
        Road w=new Road();Guest p=w.walker();Profile d=p.data();
        p.engaged();
        check(depart(p,A,1)!=null,"combat");
        w.now+=101;check(depart(p,A,1)==null,"start");
        w.wait(p,5);p.engaged();w.wait(p,6);
        check(p.state().route==null&&fuel(d)==4&&p.position.distanceSq(A)==4,"damage in flight");
        w.now+=101;check(depart(p,A,1)==null,"again");
        p.position=A.offset(0,1);w.wait(p,16);check(p.state().route==null&&fuel(d)==4,"motion");
        w.now+=35;check(depart(p,A,1)==null,"disconnect");p.logout();
        w.wait(p,35);check(p.state().route==null&&fuel(d)==4,"no offline travel");
        check(depart(p,A,1)==null,"new route");w.refuse=true;w.wait(p,34);
        check(fuel(d)==4,"failed transfer refund");w.refuse=false;
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)w.place(B.plus(x,1,z),"stone",0);
        check(depart(p,A,1)==null,"blocked");w.wait(p,36);
        check(fuel(d)==4&&p.position.distanceSq(A)==1,"no crossing walls");
        check(depart(p,A,1)==null,"replacement");
        Waystones.removed(w,B);w.place(B,BLOCK,0);w.wait(p,36);
        check(!known(p,1)&&fuel(d)==4&&depart(p,A,1)!=null,"must revisit");
        w.far.players.add(p);p.world=w.far;
        check(depart(p,A,1)!=null&&visit(p,A)<0,"same dimension");
    }
    static void returnToTrial(){
        Road w=new Road();Guest p=w.walker();
        Archive.Site site=w.archive.register(B.offset(7,0));
        java.util.UUID key=java.util.UUID.randomUUID();
        site.set("type","thor");site.set("active",key.toString());
        Encounter e=Encounter.open(w,site,site.pos,key);
        p.position=B.offset(-2,0);
        check(e.join(p),"registered fighter");
        e.damage(p.id(),5);
        w.now+=110;
        check(depart(p,B,0)!=null&&fuel(p.data())==4,"travel from inside sleeping trial");
        p.engaged();p.dead=true;Encounter.onDeath(p);p.logout();w.reload();
        p.dead=false;p.position=A.offset(0,2);w.cold=true;
        check(depart(p,A,1)!=null,"recent combat expiry");
        w.now+=105;
        check(depart(p,A,1)==null,"cannot resume unloaded fight");
        w.wait(p,11);check(w.requests==1&&fuel(p.data())==4,"pending wakeup");
        w.cold=false;w.wait(p,2);
        Encounter resumed=Encounter.forPlayer(p);
        check(resumed!=null&&resumed.involved(p)&&resumed.qualified(p.id()),"lost receipt during return");
        check(fuel(p.data())==3&&p.position.distanceSq(B)==1,"one charge to return");
        w.now+=200;
        check(depart(p,B,0)!=null,"cannot flee live fight");
    }
    static void distant(){
        Road w=new Road();Guest p=w.walker();w.cold=true;
        check(depart(p,A,1)==null,"sleeping");
        w.wait(p,23);check(w.requests==1&&fuel(p.data())==4&&p.state().route!=null,"one request");
        w.cold=false;w.wait(p,1);
        check(w.requests==1&&fuel(p.data())==3&&p.position.distanceSq(B)==1,"deferred arrival");
        w=new Road();p=w.walker();w.cold=true;w.denied=true;
        check(depart(p,A,1)==null,"denied");w.wait(p,36);
        check(w.requests==1&&p.state().route==null&&fuel(p.data())==4,"no load failure cost");
        w.denied=false;
        check(depart(p,A,1)==null,"timeout");w.wait(p,101);
        check(w.requests==2&&p.state().route==null&&fuel(p.data())==4,"bounded wait");
        w.cold=false;
        for(int i=2;i<CAPACITY+1;i++){
            Point q=A.offset(i*16,0);
            w.place(q,BLOCK,0);p.position=q.offset(-2,0);
            int slot=visit(p,q);
            check(i==CAPACITY?slot==-1:slot==i,"limit "+i);
        }
    }
    public static void main(String[] args){
        book();interruption();distant();returnToTrial();
        System.out.println("Waystones PASS personal journal, charge, interrupted trips, stale blocks, asynchronous loads and replay");
    }
}
