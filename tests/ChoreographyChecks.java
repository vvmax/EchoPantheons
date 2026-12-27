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
    public static void main(String[] args){
        archery("draugr_archer");archery("spartoi_archer");
    }
}
