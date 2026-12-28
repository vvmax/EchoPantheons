package dev.echopantheons;

import static java.lang.Math.*;
import dev.echopantheons.Mesh.*;

/** The raven spreads from the wrist backwards, the owl from its sides,
 * the ibis from a long fan along the back. A dive tucks the primaries. */
final class WingPose {
    private WingPose(){}
    static float beat(String id,float age){
        double speed;
        switch(id){
            case "northern_raven":speed=.92;break;
            case "sacred_owl":speed=.62;break;
            case "temple_ibis":speed=.54;break;
            case "harpy":speed=.47;break;
            default:speed=.56;
        }
        double t=age*speed;
        return (float)sin(t+.17*cos(t));
    }
    static float pitch(Bone b,Pose p,int sign){
        float a=p.spread,f=p.flap;
        String n=b.name;
        if(n.endsWith("_primary")){
            if(p.id.equals("sacred_owl"))return 70-85*a+6*a*f;
            return b.pitch+a*f*9;
        }
        if(n.endsWith("_wing")){
            switch(p.id){
                case "northern_raven":return b.pitch-9*a-7*a*f;
                case "sacred_owl":return b.pitch-5*a;
                case "temple_ibis":return b.pitch-11*a-f*3*a;
                default:return b.pitch+(1-a)*13+f*a*4-11*p.dive;
            }
        }
        switch(p.id){
            case "northern_raven":
                if(n.equals("tail"))return -31*a+3*p.breath;
                if(n.equals("bird"))return 7+27*a+2*p.breath;
                if(n.equals("bird_gaze"))return -5-24*a+6*p.breath;
                if(n.endsWith("_leg"))return b.pitch+69*a;
                break;
            case "sacred_owl":
                if(n.equals("root"))return 15*a;
                if(n.equals("head"))return b.pitch-16*a+3*p.breath;
                break;
            case "temple_ibis":
                if(n.endsWith("_leg"))return 58*a+sign*7*p.walk;
                if(n.endsWith("_knee"))return 13*a;
                if(n.equals("chest"))return b.pitch+18*a+2*p.breath;
                if(n.equals("head"))return b.pitch-11*a-3*p.breath;
                break;
            case "hitodama":
                if(n.equals("tail"))return b.pitch-26+13*f+21*p.lift;
                if(n.equals("chest"))return b.pitch+6*p.breath-27*p.lift+23*p.recoil;
                break;
            default:
                if(n.equals("chest"))return b.pitch+2*p.breath+12*a+29*p.dive-11*p.lift;
                if(n.equals("head"))return b.pitch-8*a-22*p.dive-8*p.lift;
                if(n.endsWith("_leg"))return b.pitch+14*a-24*p.dive+sign*(7*f*a-6*p.walk);
                if(n.endsWith("_knee"))return b.pitch-8*a-21*p.dive;
                if(n.endsWith("_arm"))return b.pitch+sign*9*p.lift-71*p.dive;
                if(n.equals("weapon"))return b.pitch-9*p.lift-21*p.dive;
        }
        return b.pitch;
    }
    static float yaw(Bone b,Pose p,int sign){
        float a=p.spread;
        if(b.name.endsWith("_primary"))return sign*a*(p.id.equals("temple_ibis")?-14:-9);
        if(b.name.endsWith("_wing")){
            switch(p.id){
                case "northern_raven":return sign*(9+73*a);
                case "sacred_owl":return b.yaw+sign*9*a;
                case "temple_ibis":return sign*(13+63*a);
                default:return sign*(-65+55*a-46*p.dive);
            }
        }
        if(b.name.equals("bird_gaze")||b.name.equals("head")){
            float glance=p.id.equals("sacred_owl")?47:15;
            return b.yaw+glance*(1-a)*p.breath;
        }
        if(b.name.equals("tail"))return b.yaw+(p.id.equals("hitodama")?21:5)*p.breath;
        return b.yaw;
    }
    static float roll(Bone b,Pose p,int sign){
        float a=p.spread,f=p.flap;
        if(b.name.endsWith("_wing")){
            switch(p.id){
                case "sacred_owl":return b.roll+sign*a*(-88+31*f);
                case "temple_ibis":return b.roll+sign*a*(-16+31*f);
                case "northern_raven":return b.roll+sign*a*(-19+34*f);
                default:
                    float fold=p.id.equals("harpy")?11:15;
                    return sign*((1-a)*fold+a*(-8+f*28)*(1-p.dive)+12*p.dive-14*p.lift);
            }
        }
        if(b.name.equals("head")&&p.id.equals("sacred_owl"))return b.roll+7*(1-a)*p.breath;
        if(b.name.endsWith("_fold"))return sign*a*(p.id.equals("northern_raven")?48:64);
        if(b.name.equals("tail"))return b.roll+(p.id.equals("hitodama")?29:2)*f;
        return b.roll;
    }
}
