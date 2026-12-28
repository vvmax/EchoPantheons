package dev.echopantheons;

import static java.lang.Math.*;
import static dev.echopantheons.Flourish.*;

/** Immutable local pose extracted from an owner's combat cues. The root
 * turns about the fist. Accessory joints use the same local axes as Mesh. */
final class Grip {
    static final Grip REST=new Grip(0,0,0,0,0,0,0,0);
    static final Grip HIDDEN=new Grip(0,0,0,0,0,0,0,0);
    final float x,y,z,pitch,yaw,roll,power,travel;
    private Grip(double x,double y,double z,double pitch,double yaw,double roll,double power,double travel){
        this.x=(float)x;this.y=(float)y;this.z=(float)z;
        this.pitch=(float)pitch;this.yaw=(float)yaw;this.roll=(float)roll;
        this.power=(float)power;this.travel=(float)travel;
    }
    private static double ease(double t){
        t=max(0,min(1,t));
        return t*t*(3-2*t);
    }

    static Grip pose(String key,int owner,double time,boolean local){
        if(key.equals("moon_mirror"))return REST; // Equipped in the charm slot. Trails draws its projection.
        Flourish[] frames=Trails.view();
        for(int i=frames.length-1;i>=0;i--){
            Flourish f=frames[i];
            if(f.owner!=owner||!f.key.equals(key))continue;
            if(f.kind==FLY||f.kind==BACK)return HIDDEN;
            if(f.kind==BURST||f.kind==STOP||f.kind==CANCEL)continue;
            double ticks=time-f.start;
            if(ticks>=f.duration)continue;
            return action(key,f.kind,ticks,f.duration);
        }
        float power=local?Meter.charge(key,time):0;
        return power==0?REST:new Grip(0,0,0,0,0,0,power,0);
    }

    // t is measured on the server clock. A late observer enters the same
    // part of the movement rather than replaying a swing from the beginning.
    static Grip action(String key,int kind,double t,int length){
        double u=max(0,min(1,t/length)),up=ease(u),settle=1-up;
        double snap=ease(t/2.5),stroke=snap*settle;
        double light=1-ease((u-.39)/.61);
        if(kind==WIND){
            switch(key){
                case "gungnir":return new Grip(-.07*up,.17*up,.082*up,11*up,8*up,-51*up,up,0);
                case "ra_staff":return new Grip(-.06*up,.096*up,.085*up,14*up,12*up,-6*up,up,up);
                case "oni_kanabo":return new Grip(.03*up,.16*up,.06*up,-4*up,12*up,-42*up,up,0);
                case "thunder_drum":
                    double beat=sin(u*PI*2);
                    return new Grip(-.059*up,.095*up+.031*beat,.075*up,8*up+6*beat,24*beat,-16*up,up,
                        -.22*sin(PI*u)+ease((u-.53)/.47));
                default:return REST;
            }
        }
        if(kind==WARD||kind==REBOUND){
            boolean rebound=kind==REBOUND;
            double hold=(rebound?1:snap)*ease((length-t)/3);
            double beat=rebound?sin(u*PI*2)*settle:0;
            if(key.equals("oath_blade"))
                return new Grip(-.063*hold,.20*hold,.105*hold,(34+14*beat)*hold,8*hold,
                    (25-34*beat)*hold,hold,0);
            if(key.equals("moon_mirror"))
                return new Grip(.02*hold,.105*hold,.095*hold,12*hold,(37+22*beat)*hold,-7*hold,
                    hold,rebound?1+up:up);
            return new Grip(.011*hold,.22*hold,(.085+.13*beat)*hold,6*hold,-18*hold,7*hold,hold,0);
        }
        switch(key){
            case "ra_staff":return new Grip(-.06*settle,.096*settle,.085*settle,
                14*settle-10*stroke,12*settle,-6*settle+29*stroke,light,1+up);
            case "oni_kanabo":return new Grip(.03*settle-.21*stroke,.16*settle-.17*stroke,
                .06*settle-.07*stroke,-4*settle+28*stroke,12*settle,-42*settle+92*stroke,light,stroke);
            case "thunder_drum":
                double bounce=sin(u*PI*4)*settle;
                return new Grip(-.059*settle,.095*settle-.06*stroke,.075*settle,
                    8*settle,32*bounce,-16*settle+23*stroke,light,cos(u*3.5*PI)*exp(-4*u)*settle);
            case "tengu_fan":
                double spread=ease(t/1.5)*ease((length-t)/5);
                return new Grip(-.06*stroke,.084*stroke,.095*stroke,15*stroke,41*stroke,19*stroke,
                    spread,spread);
            case "kusanagi":case "lion_blade":case "perun_axe":{
                double cut=key.equals("lion_blade")?-stroke:stroke;
                return new Grip(-.16*stroke,.16*stroke,.08*stroke,32*stroke,23*stroke,58*cut,light,stroke);
            }
            case "hel_staff":case "uas_staff":case "veles_staff":{
                double lift=key.equals("veles_staff")?-1:1;
                return new Grip(-.04*stroke,.12*stroke,.09*stroke,18*stroke,24*stroke,25*stroke*lift,light,stroke);
            }
            case "ares_spear":case "sobek_spear":case "poseidon_trident":
                return new Grip(-.135*stroke,.21*stroke,-.038*stroke,17*stroke,-15*stroke,61*stroke,light,stroke);
            default:return REST;
        }
    }

    /** Translations are in mesh units. Hinges are parallel to local Z
     * except the suspended crystal which rises and turns on its own axis. */
    float roll(Mesh.Bone b){
        switch(b.name){
            case "bead_left":return 118.75f*travel;
            case "bead_right":return -118.75f*travel;
            case "crescent":return 360*travel;
            case "sun_disc":return -180*travel;
            default:
                return b.name.startsWith("leaf_")?(b.name.charAt(5)-'4')*(-8.4f+8.4f*travel):0;
        }
    }
    float height(Mesh.Bone b){return b.name.equals("shard")?b.y-1.6f*travel:b.y;}
    float yaw(Mesh.Bone b){return b.name.equals("shard")?103*travel:0;}

    /** First-person rest adjustments in block units, before applying the
     * display's rotation. Held shields keep the game's blocking pivot. */
    static float raise(String id){
        switch(id){
            case "ritual_horn":return .196f;
            case "hel_staff":case "veles_staff":case "uas_staff":case "ra_staff":return .085f;
            case "oath_blade":case "kusanagi":case "lion_blade":return .154f;
            case "iron_spear":case "sobek_spear":case "ares_spear":case "poseidon_trident":
            case "ritual_trident":case "olympian_javelin":case "gungnir":return .074f;
            case "perun_axe":case "ritual_axe":return .054f;
            default:return 0;
        }
    }
}
