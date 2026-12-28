package dev.echopantheons;

import static java.lang.Math.*;

/** The scarab builds the orb at its mandibles. The damaging part starts
 * after the windup, with the rotation tied to distance over the ground. */
final class SunBall {
    private static final double R=.94,START=1.98,SPEED=.85;
    final float size,depth,height,turn;
    static void prepare(Realm world,Cue c){
        double end=c.move.reach;
        if(world!=null){
            // Include the shoulders and upper rim. A low stone or a pillar
            // touching the side of the ball is enough to stop it.
            end=probe(world,c,0,R,R,end);
            end=probe(world,c,0,.32,.71,end);
            end=probe(world,c,0,1.56,.71,end);
            end=probe(world,c,.82,R,.46,end);
            end=probe(world,c,-.82,R,.46,end);
        }
        c.limit=(float)end;
        c.duration=max(1,1+(int)ceil((end-R-START)/SPEED));
    }
    private static double probe(Realm world,Cue c,double side,double y,double forward,double end){
        double limit=Sight.reach(world,c.wx(0,side),c.floor+y,c.wz(0,side),c.dx,0,c.dz,end);
        return limit>=end?end:max(0,limit+R-forward);
    }
    static double distance(double limit,double t){
        return min(max(0,limit-R),START+SPEED*max(0,t));
    }
    static SunBall cast(Cue c,Roster.Kind k,float t){
        if(t<=-23||t>=(c==null?17:c.duration))return null;
        return new SunBall(c,k,t);
    }
    private SunBall(Cue c,Roster.Kind k,float t){
        double end=c==null?14:c.limit,unit=31/k.height;
        double pos=distance(end,t);
        double grow=min(1,(t+23)/19);
        size=(float)(min(1,pos/R)*grow*grow*(3-2*grow));
        depth=(float)(-pos*unit);
        height=(float)(-(R*size+(c==null?0:c.floor-c.y))*unit);
        turn=(float)toDegrees((pos-distance(end,0))/R);
    }
}
