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
        double a=X-x,b=Y-y,c=Z-z;
        if(!Double.isFinite(a+b+c)||a*a+b*b+c*c>128*128)return false;
        int i=(int)floor(x),j=(int)floor(y),k=(int)floor(z);
        int ei=(int)floor(X),ej=(int)floor(Y),ek=(int)floor(Z);
        double tx=first(x,a),ty=first(y,b),tz=first(z,c);
        double ix=abs(1/a),iy=abs(1/b),iz=abs(1/c);
        for(int steps=0;steps<228;steps++){
            if(i==ei&&j==ej&&k==ek)return true;
            double near=min(tx,min(ty,tz));
            if(near>1)return true;
            if(tx<=near+1e-9){i+=a>0?1:-1;tx+=ix;}
            if(ty<=near+1e-9){j+=b>0?1:-1;ty+=iy;}
            if(tz<=near+1e-9){k+=c>0?1:-1;tz+=iz;}
            Point p=new Point(i,j,k);
            if(!w.loaded(p)||w.barrier(p,gaze))return false;
        }
        return false;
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
        return clear(w,cue.x,cue.y+eye,cue.z,player.x(),target,player.z(),cue.has(Cue.GAZE));
    }
}
