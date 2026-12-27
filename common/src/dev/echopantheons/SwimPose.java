package dev.echopantheons;

import dev.echopantheons.Mesh.Bone;
import dev.echopantheons.Mesh.Pose;
import static java.lang.Math.*;

/** The tail drives a crocodile, the kappa row with both arms. Spear
 * bearers pull with the free hand and keep the weapon clear of the face. */
final class SwimPose {
    private final float effort,kick,pull,rest,bend,stroke;
    private final boolean croc,shell,fin,sobek;
    SwimPose(Pose p,float speed){
        croc=p.id.equals("nile_crocodile");shell=p.id.startsWith("kappa_");
        fin=p.id.equals("vodyanoy");sobek=p.id.equals("sobek");
        effort=min(1,max(0,speed*4.1f));
        double t=p.age*(croc?.332:shell?.405:fin?.35:.293);
        kick=(float)sin(t-.85);pull=(float)sin(t);stroke=(float)cos(t);
        bend=fin?24:shell?19:sobek?25:14;
        rest=p.shape.isEmpty()?1:1-min(1,p.draw);
    }
    private static float mix(float a,float b,float t){return a+(b-a)*t;}
    float pitch(Bone b,Pose p,int sign,float base){
        String n=b.name;
        float a=p.immersion;
        if(croc){
            if(n.equals("chest"))return mix(base,-2+p.breath*1.6f,a);
            if(n.equals("head"))return mix(base,-2+pull*1.6f,a);
            if(n.endsWith("_arm")||n.endsWith("_leg"))return mix(base,14+effort*11+kick*sign*8,a);
            if(n.endsWith("_elbow")||n.endsWith("_knee"))return mix(base,37+effort*16,a);
            return base;
        }
        if(n.endsWith("_leg")){
            float power=shell?max(0,kick):kick*sign;
            return mix(base,13+effort*(24+19*power)+5*pull,a);
        }
        if(n.endsWith("_knee"))return mix(base,16+18*(shell?1-stroke:1+sign*pull),a);
        float lean=9+bend*effort+3*pull;
        a*=rest;
        if(a<=0)return base;
        if(n.equals("chest"))return base+lean*a;
        if(n.equals("head"))return base-lean*a*.94f;
        if(n.endsWith("_arm")){
            if(shell)return mix(base,-37-lean-(30+26*effort)*pull,a);
            if(fin)return mix(base,-43-lean-sign*26*pull,a);
            if(sign<0)return base-lean*a;
            return mix(base,-48-lean-47*pull,a);
        }
        if(n.endsWith("_elbow")){
            if(shell)return mix(base,-24+18*pull,a);
            if(sign>0)return mix(base,-27+19*stroke,a);
        }
        if(n.equals("weapon"))return base+(sobek?21:34)*a;
        if(n.equals("tail"))return base+a*(4+9*stroke);
        if(n.equals("millstone"))return base-11*a*stroke;
        return base;
    }
    float yaw(Bone b,Pose p,int sign,float base){
        String n=b.name;
        float a=p.immersion;
        if(n.startsWith("tail_")){
            int i=n.charAt(5)-'0';
            float wave=(float)sin(p.age*.332-i*.84);
            return mix(base,b.yaw*.4f+(7+effort*(croc?18:11))*wave,a);
        }
        if(croc){
            if(n.equals("chest"))return mix(base,4*stroke,a);
            if(n.equals("head"))return mix(base,-5*stroke,a);
            if(n.endsWith("_arm")||n.endsWith("_leg"))return base-a*sign*(23+12*effort);
            return base;
        }
        if(n.equals("tail"))return mix(base,23*kick,a);
        if(n.endsWith("_arm")&&!shell&&!fin&&sign<0)return base+9*a*rest;
        if(n.endsWith("_arm"))return base-a*sign*(shell?16+17*stroke:20+12*stroke)*rest;
        if(n.equals("chest"))return base+a*(shell?4:9)*stroke*rest;
        if(n.equals("head"))return base-a*7*stroke*rest;
        return base;
    }
    float roll(Bone b,Pose p,int sign,float base){
        String n=b.name;
        if(croc)return base;
        if(n.endsWith("_arm")&&(shell||sign>0)){
            float open=(shell?12:9)*(1+stroke);
            return base-sign*open*p.immersion*rest;
        }
        if(n.equals("head")&&shell)return base+p.immersion*(p.id.equals("kappa_scout")?10:-7)*rest;
        if(n.equals("chest"))return base+stroke*p.immersion*(shell?4:7)*rest;
        if(n.endsWith("_leg")&&shell)return base-sign*15*(1+pull)*p.immersion;
        return base;
    }
}
