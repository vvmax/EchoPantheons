package dev.echopantheons;

import dev.echopantheons.Instinct.Local;
import static java.lang.Math.*;

/** Local path decisions go through the native navigator. Avoid requesting a
 * path at all when an earlier route still serves the same moving target. */
final class Footwork {
    enum Step { HOLD, APPROACH, RETREAT }
    private int retry,earliest,blocked,evade,again;
    private double lastX,lastZ,lastY;
    private boolean active;
    private static boolean ranged(String id){
        switch(id){
            case "draugr_archer":case "spartoi_archer":case "kikimora":
            case "nav_shadow":case "yuki_onna":case "sand_wraith":return true;
            default:return false;
        }
    }
    void reset(){active=false;evade=blocked=retry=0;}
    void route(boolean success,int tick){
        if(success){blocked=0;return;}
        blocked=min(4,blocked+1);
        retry=tick+(5<<blocked);
    }
    Step approach(Realm w,Local m,double x,double y,double z,boolean sees,int tick){
        double d=hypot(x-m.x(),z-m.z());
        String id=m.species().id;
        if(ranged(id)){
            if(tick<evade){
                if(d<5.15)return Step.RETREAT;
                evade=0;
            }
            if(d<4.2&&sees&&tick>=again){
                boolean swift=id.equals("kikimora");
                again=tick+(swift?50:72);
                if(flee(w,m,x,z,swift?5:4)){
                    reset();evade=tick+(swift?19:14);return Step.RETREAT;
                }
            }
            if(sees&&d<min(12,m.species().moves[0].reach*.8)){
                m.halt();reset();return Step.HOLD;
            }
        }
        // A two-block melee reach must not leave the creature waiting at
        // sqrt(6) while its attacks miss. A hidden target needs a path.
        if(sees&&d<1.78&&abs(y-m.y())<1.4){
            m.halt();reset();return Step.HOLD;
        }
        boolean moved=!active||abs(lastY-y)>1.45||hypot(lastX-x,lastZ-z)>1.6;
        if(active&&tick<(moved?earliest:retry))return Step.HOLD;
        lastX=x;lastY=y;lastZ=z;active=true;
        earliest=tick+10;retry=tick+16+floorMod(m.identity(),5);
        return Step.APPROACH;
    }
    /** Try a few walkable points in the rear arc. Never issue a blind run
     * command into a cliff, liquid, a crop bed or an unloaded chunk. */
    static boolean flee(Realm w,Local m,double x,double z,int reach){
        double a=atan2(m.z()-z,m.x()-x);
        Point best=null;
        boolean forest=m.species().id.equals("forest_lesser");
        for(int i=0;i<5;i++){
            int side=(i%2==0?1:-1)*((i+1)/2);
            double angle=a+side*.61;
            int k=(int)floor(m.y()+.12);
            int dx=(int)floor(m.x()+reach*cos(angle)),dz=(int)floor(m.z()+reach*sin(angle));
            Point to=new Point(dx,k,dz);
            if(!w.loaded(to))continue;
            if(w.barrier(to,false))to=to.plus(0,1,0);
            else if(!w.solid(to.plus(0,-1,0)))to=to.plus(0,-1,0);
            Point below=to.plus(0,-1,0);
            if(!w.solid(below)||"farmland".equals(w.at(below))||!w.at(to).equals("air")||!w.at(to.plus(0,1,0)).equals("air"))continue;
            if(best==null)best=to;
            if(!forest)break;
            // Seek the far side of a stump or trunk. The pathfinder chooses
            // the way around it, the spirit never passes through the block.
            int tx=(int)round(cos(angle)),tz=(int)round(sin(angle));
            if(w.at(to.offset(-tx,-tz)).endsWith("_log")){best=to;break;}
        }
        if(best==null)return false;
        m.walk(best.x+.5,best.y,best.z+.5,1.22);
        return true;
    }
}
