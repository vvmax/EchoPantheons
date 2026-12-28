package dev.echopantheons;

import static dev.echopantheons.Flourish.*;
import static java.lang.Math.*;

/** Main-arm and wrist coordination. Both clients use the same local arm:
 * down at zero pitch, forward at -90 degrees, right arm at negative X.
 * Rotations are relative to the game's item stance so walking is preserved. */
final class ArmMotion {
    final float lift,sweep,out,counter;
    private ArmMotion(double lift,double sweep,double out,double wrist){
        this.lift=(float)toRadians(lift);
        this.sweep=(float)toRadians(sweep);
        this.out=(float)toRadians(out);
        counter=(float)wrist;
    }
    private static double ease(double u){
        u=max(0,min(1,u));return u*u*(3-2*u);
    }
    static ArmMotion read(String key,int owner,double time){
        if(key==null||key.equals("moon_mirror")||key.equals("perun_axe"))return null;
        Flourish[] frames=Trails.view();
        for(int i=frames.length-1;i>=0;i--){
            Flourish f=frames[i];
            if(f.owner!=owner||!key.equals(f.key)||f.kind==BURST||f.kind==CANCEL)continue;
            double ticks=time-f.start;
            if(ticks>=f.duration)continue;
            return movement(key,f.kind,ticks,f.duration);
        }
        return null;
    }
    static ArmMotion movement(String key,int kind,double t,int length){
        double u=max(0,min(1,t/length)),up=ease(u),settle=1-up;
        double snap=ease(t/2.5),stroke=snap*settle;
        if(kind==WIND){
            switch(key){
                case "gungnir":return new ArmMotion(-111*up,18*up,19*up,-181*up);
                case "oni_kanabo":return new ArmMotion(-109*up,15*up,31*up,-72*up);
                case "ra_staff":return new ArmMotion(-48*up,4*up,17*up,-36*up);
                case "thunder_drum":return new ArmMotion(-34*up,6*up,12*up,-32*up);
                default:return null;
            }
        }
        if(kind==FLY){
            double thrown=key.equals("gungnir")?1:0;
            double reach=1-ease((u-.35)/.65);
            return new ArmMotion(-reach*(68+(43*thrown-21*(1-thrown))*(1-snap)),(18*thrown-29*snap)*reach,
                (19*thrown+6*snap)*reach,0);
        }
        if(kind==BACK||kind==STOP){
            double catchUp=kind==BACK?sin(PI*u)*.58:0;
            return new ArmMotion(-35*catchUp,-9*catchUp,6*catchUp,0);
        }
        if(kind==WARD||kind==REBOUND){
            double hold=(kind==REBOUND?1:snap)*ease((length-t)/3);
            boolean parry=key.equals("oath_blade");
            return new ArmMotion((parry?-49:-54)*hold,-21*hold,4*hold,-40*hold);
        }
        switch(key){
            case "ra_staff":return new ArmMotion(-48*settle-17*stroke,4*settle-14*stroke,17*settle,-36*settle-42*stroke);
            case "oni_kanabo":return new ArmMotion(-109*settle+61*stroke,15*settle-37*stroke,
                31*settle-19*stroke,-72*settle-52*stroke);
            case "thunder_drum":
                double bounce=sin(u*PI*4)*settle;
                return new ArmMotion(-34*settle-13*stroke,6*settle+17*bounce,12*settle,-32*settle);
            case "tengu_fan":return new ArmMotion(-46*stroke,(45-104*u)*stroke,21*stroke,-42*stroke);
            case "kusanagi":case "lion_blade":
                double cut=key.equals("lion_blade")?-stroke:stroke;
                return new ArmMotion(-64*stroke,(43-142*u)*cut,16*stroke,-84*stroke);
            case "hel_staff":case "uas_staff":case "veles_staff":
                return new ArmMotion(-60*stroke,(14-41*u)*stroke,11*stroke,-79*stroke);
            case "ares_spear":case "sobek_spear":case "poseidon_trident":
                // Hold the point level across several render frames, even if
                // the server cue arrives one or two ticks into the thrust.
                double thrust=ease(t/1.8)*ease((1-u)/.57);
                return new ArmMotion(-72*thrust,-12*thrust,3*thrust,-141*thrust);
            default:return null;
        }
    }
}
