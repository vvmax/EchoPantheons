package dev.echopantheons;

import static java.lang.Math.*;

/** Collision policy independent of platform raycasting. Block coordinates,
 * including negatives, are traversed exactly once. Never load a remote chunk. */
public final class Sight {
    private Sight(){}
    private static double first(double p,double d){
        if(d==0)return Double.POSITIVE_INFINITY;
        return ((d>0?floor(p)+1:floor(p))-p)/d;
    }
    public static boolean clear(Realm w,double x,double y,double z,double X,double Y,double Z,boolean gaze){
        return trace(w,x,y,z,X,Y,Z,gaze,false)==1;
    }
    static double reach(Realm w,double x,double y,double z,double dx,double dy,double dz,double length){
        if(length<=0||!Double.isFinite(length))return 0;
        double fraction=trace(w,x,y,z,x+dx*length,y+dy*length,z+dz*length,false,false);
        return fraction>=1?length:max(0,length*fraction-.02);
    }
    /** A player may see the face of an opaque target. A normal ray for
     * damage or movement must still stop when it enters that same voxel. */
    static boolean toBlock(Pilgrim p,Point block){
        double x=p.x(),y=p.y()+1.47,z=p.z();
        return trace(p.world(),x,y,z,block.x+.5,block.y+.5,block.z+.5,false,true)==1;
    }
    private static double trace(Realm w,double x,double y,double z,double X,double Y,double Z,boolean gaze,boolean face){
        // Keep the supplied endpoint for floor(). Reconstructing it by adding
        // a delta can turn a point exactly on a face into its neighbour.
        double a=X-x,b=Y-y,c=Z-z;
        if(!Double.isFinite(x+y+z+a+b+c)||a*a+b*b+c*c>128*128)return 0;
        int i=(int)floor(x),j=(int)floor(y),k=(int)floor(z);
        int ei=(int)floor(X),ej=(int)floor(Y),ek=(int)floor(Z);
        double tx=first(x,a),ty=first(y,b),tz=first(z,c);
        double ix=abs(1/a),iy=abs(1/b),iz=abs(1/c);
        for(int steps=0;steps<228;steps++){
            if(i==ei&&j==ej&&k==ek)return 1;
            // A ray ending exactly on a grid edge can finish one axis
            // earlier than the others. Never step out of its last cell.
            if(i==ei)tx=Double.POSITIVE_INFINITY;
            if(j==ej)ty=Double.POSITIVE_INFINITY;
            if(k==ek)tz=Double.POSITIVE_INFINITY;
            double near=min(tx,min(ty,tz)),edge=near+1e-12;
            if(i!=ei&&tx<=edge){i+=a>0?1:-1;tx+=ix;}
            if(j!=ej&&ty<=edge){j+=b>0?1:-1;ty+=iy;}
            if(k!=ek&&tz<=edge){k+=c>0?1:-1;tz+=iz;}
            if(face&&i==ei&&j==ej&&k==ek)return 1;
            if(w.blocksRay(i,j,k,gaze))return min(.9999999,max(0,near));
        }
        return 0;
    }
    static boolean shade(String id){
        return !id.endsWith("leaves")&&!id.contains("glass")&&!id.equals("ice");
    }
    static boolean shelter(Hero p){
        Realm w=p.world();Point at=p.pos().plus(0,2,0);
        return w.loaded(at)&&!w.sky(at)&&w.covered(at);
    }
    static boolean clear(Realm w,Cue cue,Hero player){
        if(cue.has(Cue.PIERCING))return true;
        if(cue.has(Cue.SKY))return !shelter(player);
        double eye=cue.kind.height*(cue.has(Cue.GAZE)?.83:.59);
        double target=cue.has(Cue.GAZE)?player.eye():player.y()+.94;
        return clear(w,cue.x,(Motion.breach(cue)?cue.floor:cue.y)+eye,cue.z,player.x(),target,player.z(),cue.has(Cue.GAZE));
    }
}
