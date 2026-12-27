package dev.echopantheons;

import static java.lang.Math.*;

/** The wheel keeps turning during a tell. The current emblem leaves its
 * socket and rises in the frame's vertical axis, even at the bottom. */
final class RiftPose {
    final boolean king,sentry;
    final int crest;
    final float rise,upX,upY,thrust,chant;
    float opening,fade;
    RiftPose(Mesh.Pose p,int action,float elapsed){
        king=p.id.equals("nameless");sentry=p.id.equals("echo_sentry");
        int current=king?Convergence.sign(action,p.strike):-1;
        crest=current;
        float age=elapsed;
        if(action==Convergence.ROOT_SPEAR&&p.strike>=0)age=p.strike;
        if(action==Convergence.SAND_SHADOW&&p.strike>=-22)age=p.strike+22;
        if(action==Convergence.GLASS_SUN&&p.strike>=Convergence.LINK)age=p.strike-Convergence.LINK;
        rise=crest<0?0:ease(age/9);
        upX=crest<0?0:-rise*4.8f*(float)sin(toRadians(p.orbit));
        upY=crest<0?0:-rise*4.8f*(float)cos(toRadians(p.orbit));
        float strike=p.strike;
        if(action==Convergence.ROOT_SPEAR&&strike>12)strike-=Convergence.SECOND;
        if(action==Convergence.GLASS_SUN&&strike>Convergence.LINK)strike-=Convergence.NOON;
        thrust=action==0?0:ease((strike+4)/6)*ease((12-strike)/9);
        chant=crest<0?0:ease(age/19)*(1-.68f*thrust);
    }
    void state(int mode){
        opening=(mode&Finale.OPEN)==0?0:1;
        fade=(mode&Finale.FALL)==0?0:((mode>>>Finale.STEP)&31)/24f;
    }
    private static float ease(float t){t=min(1,max(0,t));return t*t*(3-2*t);}
    float pitch(Mesh.Bone bone,Mesh.Pose p,int s){
        String name=bone.name;
        float start=bone.pitch;
        if(king){
            if(name.equals("chest"))return start+2*p.breath-6*chant+11*thrust+18*fade;
            if(name.equals("head"))return start-5*chant+10*thrust-43*fade;
            if(name.endsWith("_arm")){
                float reach=s<0?1:.64f;
                if(crest==1||crest==2||crest==3)reach=s>0?1:.77f;
                return start-(27*chant+65*thrust)*reach+4*p.breath+26*fade;
            }
            if(name.endsWith("_elbow"))return start-(s>0?6:23)*chant+(s<0?24:48)*thrust;
            if(name.endsWith("_grasp"))return start+5*p.breath+28*chant-29*thrust;
            if(name.equals("core"))return start+p.age*1.72f+fade*301;
            if(name.equals("frame"))return start+3*p.breath+20*fade;
        }else if(sentry){
            if(name.equals("chest"))return start+2*p.breath-10*p.lift+22*p.pace+16*thrust;
            if(name.equals("head"))return start-4*p.lift-14*p.pace;
            if(name.equals("right_arm"))return start+28*p.lift-46*thrust-23*p.pace;
            if(name.equals("right_elbow"))return start-31*p.lift+43*thrust+26*p.pace;
            if(name.equals("left_arm"))return start-41*p.lift+53*thrust+47*p.pace;
            if(name.equals("weapon"))return start+77*max(p.lift,max(thrust,p.pace))+8*p.lift-12*thrust-23*p.pace;
        }else{
            if(name.startsWith("segment_"))
                return start+(float)sin(p.age*.39+name.charAt(8))*(1.9f+abs(p.walk)*2)+15*p.lift-5*thrust;
            if(name.equals("head"))return start-16*p.lift+9*thrust+3*p.breath;
        }
        return start;
    }
    float roll(Mesh.Bone bone,Mesh.Pose p,int s){
        String name=bone.name;
        float start=bone.roll;
        if(king){
            if(name.equals("wheel"))return start+p.orbit+fade*145;
            if(name.startsWith("coronet_"))return start-p.orbit-fade*94;
            if(name.endsWith("_rib"))return start-s*(opening*28+chant*8+3*p.breath);
            if(name.endsWith("_arm"))return start-s*(chant*36+opening*12+fade*49)+s*thrust*7;
            if(name.startsWith("shroud_"))return start+(float)sin(p.age*.12+bone.x*.81)*6+bone.x*fade*14;
            if(name.startsWith("tail_"))return start* (1+fade*.87f);
        }else if(sentry){
            if(name.equals("halo"))return start+p.age*.68f+97*p.lift;
            if(name.equals("right_arm"))return start+24*p.lift-32*thrust;
        }
        return start;
    }
    boolean lit(String name){return crest>=0&&name.startsWith("coronet_")&&name.charAt(8)-'0'==crest;}
    float height(Mesh.Bone bone,Mesh.Pose p){
        String name=bone.name;
        if(king){
            if(lit(name))return bone.y*(1+rise*.14f)+upY;
            if(name.equals("root"))return bone.y-.24f-p.breath*.27f-fade*17;
            if(name.equals("core"))return bone.y+opening*4.71f+p.breath*.4f;
            if(name.startsWith("coronet_"))return bone.y*(1+.78f*fade);
        }
        if(sentry&&name.equals("root"))return bone.y-.87f-.63f*p.breath+.62f*p.lift;
        return bone.y;
    }
    float size(String name,Mesh.Pose p){
        if(!king)return 1;
        if(lit(name))return 1+rise*(.42f+.04f*p.breath);
        if(name.equals("core"))return 1+opening*(.42f+.07f*p.breath)+fade*1.6f;
        if(name.equals("root"))return 1-.95f*ease((fade-.34f)/.66f);
        if(name.startsWith("coronet_"))return 1-.7f*fade;
        return 1;
    }
}
