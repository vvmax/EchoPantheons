package dev.echopantheons;

import static java.lang.Math.*;

/** Collision policy independent of platform raycasting. Block coordinates,
 * including negatives, are traversed exactly once. Never load a remote chunk. */
public final class Sight {
    private Sight(){}
    private static double first(double p,double d){
        if(abs(d)<1e-10)return Double.POSITIVE_INFINITY;
        return ((d>0?floor(p)+1:floor(p))-p)/d;
    }
    public static boolean clear(Realm w,double x,double y,double z,double X,double Y,double Z,boolean gaze){
        return trace(w,x,y,z,X-x,Y-y,Z-z,gaze)==1;
    }
    static double reach(Realm w,double x,double y,double z,double dx,double dy,double dz,double length){
        if(length<=0||!Double.isFinite(length))return 0;
        double fraction=trace(w,x,y,z,dx*length,dy*length,dz*length,false);
        return fraction>=1?length:max(0,length*fraction-.02);
    }
    /** A player may see the face of an opaque target. A normal ray for
     * damage or movement must still stop when it enters that same voxel. */
    static boolean toBlock(Pilgrim p,Point block){
        double x=p.x(),y=p.y()+1.47,z=p.z();
        return trace(p.world(),x,y,z,block.x+.5-x,block.y+.5-y,block.z+.5-z,false,true)==1;
    }
    private static double trace(Realm w,double x,double y,double z,double a,double b,double c,boolean gaze){
        return trace(w,x,y,z,a,b,c,gaze,false);
    }
    private static double trace(Realm w,double x,double y,double z,double a,double b,double c,boolean gaze,boolean face){
        double X=x+a,Y=y+b,Z=z+c;
        if(!Double.isFinite(a+b+c)||a*a+b*b+c*c>128*128)return 0;
        int i=(int)floor(x),j=(int)floor(y),k=(int)floor(z);
        int ei=(int)floor(X),ej=(int)floor(Y),ek=(int)floor(Z);
        double tx=first(x,a),ty=first(y,b),tz=first(z,c);
        double ix=abs(1/a),iy=abs(1/b),iz=abs(1/c);
        for(int steps=0;steps<228;steps++){
            if(i==ei&&j==ej&&k==ek)return 1;
            double near=min(tx,min(ty,tz));
            if(near>1)return 1;
            if(tx<=near+1e-9){i+=a>0?1:-1;tx+=ix;}
            if(ty<=near+1e-9){j+=b>0?1:-1;ty+=iy;}
            if(tz<=near+1e-9){k+=c>0?1:-1;tz+=iz;}
            if(face&&i==ei&&j==ej&&k==ek)return 1;
            Point p=new Point(i,j,k);
            if(!w.loaded(p)||w.barrier(p,gaze))return min(.9999999,max(0,near));
        }
        return 0;
    }
    static boolean shelter(Hero p){
        Realm w=p.world();Point at=p.pos().plus(0,2,0);
        if(!w.loaded(at)||w.sky(at))return false;
        int max=w instanceof Land?((Land)w).ceiling():255;
        for(int j=at.y;j<=max;j++){
            Point q=new Point(at.x,j,at.z);
            if(!w.solid(q))continue;
            String id=w.at(q);
            if(!id.endsWith("leaves")&&!id.contains("glass")&&!id.equals("ice"))return true;
        }
        return false;
    }
    static boolean clear(Realm w,Cue cue,Hero player){
        if(cue.has(Cue.PIERCING))return true;
        if(cue.has(Cue.SKY))return !shelter(player);
        double eye=cue.kind.height*(cue.has(Cue.GAZE)?.83:.59);
        double target=cue.has(Cue.GAZE)?player.eye():player.y()+.94;
        return clear(w,cue.x,(Motion.breach(cue)?cue.floor:cue.y)+eye,cue.z,player.x(),target,player.z(),cue.has(Cue.GAZE));
    }
}
