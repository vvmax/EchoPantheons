package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;

/** Exercise the decoded joints and the exact local matrices used in game. */
public final class ChoreographyChecks {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static Mesh.Bone joint(Mesh m,String name){
        for(Mesh.Bone b:m.bones)if(name.equals(b.name))return b;
        throw new AssertionError(m.key+" missing "+name);
    }
    static double[] point(Mesh.Bone node,Mesh.Pose p,double x,double y,double z){
        for(Mesh.Bone b=node;b!=null;b=b.parent){
            double s=b.size(p);
            x*=s;y*=s;z*=s;
            double u=toRadians(b.pitch(p)),v=toRadians(b.yaw(p)),w=toRadians(b.roll(p));
            double a=cos(u)*y-sin(u)*z,d=sin(u)*y+cos(u)*z;
            double c=cos(v)*x+sin(v)*d,e=-sin(v)*x+cos(v)*d;
            x=b.lateral(p)+cos(w)*c-sin(w)*a;
            y=b.height(p)+sin(w)*c+cos(w)*a;
            z=b.depth(p)+e;
        }
        return new double[]{x,y,z};
    }
    static double gap(double[] a,double[] b){
        return hypot(hypot(a[0]-b[0],a[1]-b[1]),a[2]-b[2]);
    }
    static double[] center(Mesh m,String key,Mesh.Pose p){
        return point(joint(m,key),p,0,0,0);
    }
    static void archery(String name){
        Roster.Kind k=Roster.ALL.get(name);
        Mesh m=new Mesh(k);
        Cue c=new Cue(k,1,1,0,0,80,0,0,1,12);
        c.pitch=-.085;
        Mesh.Bone nocked=joint(m,"nocked"),flying=joint(m,"loosed");
        double s=(name.startsWith("draugr")?.93:1.08)*31/39;
        double maxGap=0,cordError=0,zStart=0;
        for(int i=-24*8;i<=c.duration*8;i++){
            float t=i/8f;
            Mesh.Pose p=new Mesh.Pose(k,12,0,1,c.wind+t,c);
            check(nocked.visible(p)==(t>=-16&&t<0),name+" nock "+t);
            check(flying.visible(p)==(t>=0&&t<c.duration),name+" flight "+t);
            if(t>=-16&&t<0){
                double[] n=center(m,"nocked",p);
                maxGap=max(maxGap,gap(n,center(m,"string_hand",p)));
                if(t==-16)zStart=gap(n,center(m,"bow",p));
                if(t==-2)check(gap(n,center(m,"bow",p))>zStart+5,"bow did not bend");
            }
            if(t>=-16&&t<9){
                double[] a=point(joint(m,"cord_left"),p,0,10.93*s,0);
                double[] b=point(joint(m,"cord_right"),p,0,-14.19*s,0);
                cordError=max(cordError,gap(a,b));
            }
            if(t>=0&&t<c.duration){
                double[] a=center(m,"loosed",p);
                double depth=Motion.distance(c,t);
                check(abs(-a[2]*m.scale-depth)<.001&&abs((24-a[1])*m.scale-c.origin()-depth*c.pitch)<.001,"ballistics "+name);
            }
        }
        System.out.printf(Locale.ROOT,"%s max hand/nock %.4fm, cord seam %.4fm%n",name,maxGap*m.scale,cordError*m.scale);
        check(maxGap*m.scale<.014,"missed nock");
        check(cordError*m.scale<.001,"bowstring disconnected");
    }
    static void acting(){
        int fallen=0,talk=0;
        Performance act=new Performance();
        for(Roster.Kind k:Roster.ALL.values()){
            Mesh m=new Mesh(k);
            for(int t=1;t<=20;t++){
                Mesh.Pose p=act.apply(new Mesh.Pose(k,15,0,0,0),0,100,.2f,0,7,t);
                check(p.frame!=null&&p.hit==0&&p.fallen>0,k.id+" defeat");
                for(Mesh.Bone b:m.bones){
                    if(!b.visible(p))continue;
                    check(Float.isFinite(b.height(p)+b.lateral(p)+b.depth(p)+b.pitch(p)+b.yaw(p)+b.roll(p))
                        &&b.size(p)>=0,k.id+" "+b.name);
                }
            }
            fallen++;
            if(!Market.social(k))continue;
            for(int slot=Performance.HELLO;slot<=Performance.GUIDE;slot++){
                if(slot==Performance.GUIDE&&(k.id.equals("satyr")||k.id.equals("dvergr_smith")))continue;
                int signal=Performance.signal(0x7ffffffcL,slot);
                Mesh.Pose p=act.apply(new Mesh.Pose(k,16,0,0,0),0,0x80000002L,0,signal,0,0);
                check(p.frame!=null,k.id+" missing conversation "+slot);
                check(act.apply(new Mesh.Pose(k,24,0,0,0),0,0x80000040L,0,signal,0,0).frame==null,"expired");
                check(act.apply(new Mesh.Pose(k,24,0,0,0),0,0x80000004L,0,signal,7,0).frame==null,"interrupted");
                talk++;
            }
        }
        check(fallen==73&&talk==28,"social or death coverage");
        System.out.println(fallen+" defeat and "+talk+" social clips");
    }
    static void recovery(){
        Roster.Kind k=Roster.ALL.get("draugr_archer");
        Performance actor=new Performance();
        Cue cue=new Cue(k,1,1,0,0,80,0,0,1,5);
        actor.tick(k,0,3,cue);
        actor.tick(k,0,6,null);
        Mesh.Pose miss=new Mesh.Pose(k,35,0,0,0);
        actor.apply(miss,0,29,.7f,0,0,0);
        check(miss.frame==null,"cancelled bow fired");
        actor.tick(k,100,124,cue);
        actor.tick(k,100,127,null);
        Mesh.Pose after=new Mesh.Pose(k,130,0,0,0);
        actor.apply(after,0,127,.1f,0,0,0);
        check(after.frame!=null&&after.cue==null&&!after.arrow,"a recovery is just a pose");
        check(abs(after.facing(179,-179)-180)<1,"yaw across zero");
        check(actor.apply(new Mesh.Pose(k,140,0,0,0),0,140,0,0,0,0).frame==null,"stuck after release");
    }
    public static void main(String[] args){
        acting();recovery();
        archery("draugr_archer");archery("spartoi_archer");
    }
}
