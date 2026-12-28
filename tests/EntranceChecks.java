package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;
import static dev.echopantheons.ChoreographyChecks.*;

/** Decode every gathering clip exactly as the book and native renderers do. */
public final class EntranceChecks {
    static final int ARRIVE=Performance.ARRIVE, END=Performance.ARRIVAL_TICKS;
    static final RigView.Transform IDENTITY=new RigView.Transform(0,0,0,0,0,0);
    static final class Bounds implements RigView.Visitor {
        final Mesh model;
        double lowest=0,height,span;
        int surfaces;
        double hammer,billet;
        String bad="";
        float tick;
        Bounds(Mesh model){this.model=model;}
        public void visit(Mesh.Bone b,RigView.Transform pose){
            for(double f:pose.m)if(!Double.isFinite(f))throw new AssertionError(model.key+" "+b.name);
            float[] v=b.vertices;
            for(int i=0;i<v.length;i+=5){
                double x=v[i],y=v[i+1],z=v[i+2];
                double h=(24-pose.y(x,y,z))*model.scale;
                if(h<lowest){
                    lowest=h;bad=b.name+"@"+tick;
                }
                if(model.key.equals("cyclops_smith")){
                    if(b.name.equals("weapon"))hammer=min(hammer,h);
                    if(b.name.equals("omen_anvil"))billet=max(billet,h);
                }
                height=max(height,h);
                span=max(span,max(abs(pose.x(x,y,z)),abs(pose.z(x,y,z)))*model.scale);
            }
            surfaces+=v.length/20;
        }
    }
    static Mesh.Pose idle(Roster.Kind k){return new Mesh.Pose(k,42,0,0,0);}
    static void entersOnlyAtStart(Roster.Kind k){
        int report=BattleReport.gathering(k);
        check(BattleReport.warmup(report)==5&&BattleReport.linked(report),"initial gathering stamp");
        for(int i=0;i<8;i++){
            Mesh.Pose p=idle(k);
            if(i==1)p.hit=1;
            if(i==2)p.fallen=1;
            if(i==3)p.with(Battle.SHADE);
            Performance.enter(p,i==4?1:0,i==5?report&~BattleReport.LINKED:
                i==6?BattleReport.pack(k.hp,1,1,0,true,false):report,i==7?END+.01f:19);
            check((p.entry==19)==(i==0),k.id+" guard "+i);
        }
        Mesh.Pose late=idle(k);
        Performance.enter(late,0,report,74);
        check(late.entry==74&&abs(late.facing(-178,178)+180)<.01,k.id+" facing return");
        ClientPrefs.LOCAL.adjust(ClientPrefs.Choice.ENTRANCES,1);
        Mesh.Pose skipped=idle(k);
        Performance.enter(skipped,0,report,10);
        check(skipped.entry==-1,k.id+" opt out");
        Performance.arrival(skipped,10);
        check(skipped.entry==10,k.id+" manual replay");
        ClientPrefs.LOCAL.adjust(ClientPrefs.Choice.ENTRANCES,1);
    }
    static void returnsToRest(Mesh model,MotionBook.Take take){
        float[] last=take.data[take.time.length-1];
        for(int j=0;j<take.start.length;j++){
            int i=take.start[j];
            if(i<0)continue;
            Mesh.Bone b=model.bones.get(j);
            String at=model.key+" "+b.name;
            if(b.name.startsWith("omen_")||b.name.startsWith("orochi_")||b.name.equals("balance")){
                check(last[i+6]==0,at+" still visible");
                continue;
            }
            check(last[i+6]==1,at+" changed size");
            float[] bind={b.pitch,b.yaw,b.roll};
            for(int d=0;d<3;d++){
                check(abs(last[i+d+3])<.001,at+" changed position");
                check(gap(axis(last,i,d),axis(bind,0,d))<.003,at+" changed rotation");
            }
        }
    }
    static boolean visible(Mesh.Bone b,Mesh.Pose p){
        for(;b!=null;b=b.parent)if(!b.visible(p))return false;
        return true;
    }
    static void transition(Mesh m,Roster.Kind k,boolean print){
        for(float age:new float[]{80,129,266}){
            Mesh.Pose last=new Mesh.Pose(k,age,0,0,END),next=new Mesh.Pose(k,age,0,0,END);
            Performance.arrival(last,END);
            for(Mesh.Bone b:m.bones){
                if(!visible(b,last)&&!visible(b,next))continue;
                double diff=0;
                for(int d=0;d<3;d++){
                    double x=d==0?8:0,y=d==1?8:0,z=d==2?8:0;
                    diff=max(diff,gap(point(b,last,x,y,z),point(b,next,x,y,z))*m.scale);
                }
                boolean ok=diff<.004&&visible(b,last)==visible(b,next);
                if(!ok){
                    String issue=k.id+" "+b.name+" "+age+" discontinuity "+diff;
                    if(print)System.out.println(issue);else throw new AssertionError(issue);
                }
            }
        }
    }
    static void measure(Roster.Kind k,MotionBook.Take take,boolean print){
        Mesh m=new Mesh(k);
        check(take.lead==0&&take.time[0]==0&&take.time[take.time.length-1]==END,k.id+" timing");
        entersOnlyAtStart(k);
        returnsToRest(m,take);
        transition(m,k,print);
        Bounds bounds=new Bounds(m);
        RigView view=new RigView();
        double error=0;
        for(float t=0;t<=END;t+=.5f){
            Mesh.Pose p=new Mesh.Pose(k,t+42,0,0,t);
            Performance.enter(p,0,BattleReport.gathering(k),t);
            check(p.entry==t&&p.still>=0&&p.still<=1&&p.frame!=null,k.id+" frame "+t);
            bounds.surfaces=0;
            bounds.tick=t;
            bounds.hammer=Double.POSITIVE_INFINITY;bounds.billet=0;
            view.walk(m,p,IDENTITY,bounds);
            check(bounds.surfaces>=100,k.id+" missing body "+t);
            if(k.id.equals("cyclops_smith")&&(t==22||t==42)){
                double delta=abs(bounds.hammer-bounds.billet);
                if(print)System.out.println("hammer "+t+" "+delta);
                else check(delta<.005,"hammer contact at "+t+": "+delta);
            }
            if(k.id.equals("fujin")){
                for(String side:new String[]{"right","left"})
                    error=max(error,gap(center(m,side+"_knot",p),center(m,side+"_handle",p))*m.scale);
            }
            if(k.id.equals("mokosh")&&t>=9&&t<=57){
                Mesh.Bone silk=joint(m,"omen_silk");
                double[] a=point(joint(m,"weapon"),p,0,-4.4*31/53,0);
                double[] b=point(joint(m,"bobbin"),p,0,-2.*31/53,0);
                error=max(error,max(gap(a,point(silk,p,0,16.*31/53,0)),
                                    gap(b,point(silk,p,0,-16.*31/53,0)))*m.scale);
            }
            if(k.id.equals("stribog")&&t>=17&&t<=52){
                double unit=31./49;
                double[] mouth=point(joint(m,"head"),p,0,-1.97*unit,-7.23*unit);
                double[] tip=point(joint(m,"weapon"),p,2.35*1.07*unit,-5.42*1.07*unit,0);
                error=max(error,gap(mouth,tip)*m.scale);
            }
            if(k.id.equals("susanoo")&&t<=69){
                double[] tip=point(joint(m,"weapon"),p,0,4.53*31/49,0);
                error=max(error,gap(tip,center(m,"bracer",p))*m.scale);
            }
        }
        String info=String.format(Locale.ROOT,"%-20s min %6.3f %-24s high %.2f span %.2f grip %.4f",
            k.id,bounds.lowest,bounds.bad,bounds.height,bounds.span,error);
        if(print)System.out.println(info);
        else{
            check(bounds.lowest>-.09&&bounds.height<k.height*2.35&&bounds.span<k.height*1.6,info);
            check(error<.02,info);
        }
    }
    public static void main(String[] args){
        int scenes=0;
        boolean print=args.length!=0;
        for(Roster.Kind k:Roster.ALL.values()){
            MotionBook.Take take=MotionBook.take(k.id,ARRIVE);
            if(!print)check((take!=null)==k.elite,k.id+" coverage");
            if(take==null)continue;
            measure(k,take,print);scenes++;
        }
        if(!print)check(scenes==41&&END==80&&END<Encounter.WARMUP,"gathering duration");
        System.out.println(scenes+" four-second entrances, "+(scenes*(END*2+1))+" half-tick poses");
    }
}
