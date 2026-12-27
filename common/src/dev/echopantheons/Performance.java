package dev.echopantheons;

import static java.lang.Math.*;

/** Local playback state. A hit stops being dangerous before a sword arm
 * settles. Keep only the release time and the slot, never a target or cue. */
final class Performance {
    static final int DEFEAT=110,HELLO=111,ACCEPT=112,GUIDE=113;
    private Roster.Kind kind;
    private int action,release,duration;
    static int signal(long time,int slot){return (int)time<<2|slot-DEFEAT;}

    void tick(Roster.Kind k,int start,int now,Cue current){
        if(current!=null){
            kind=k;action=MotionBook.choose(current,current.action);
            release=start+current.wind-current.resume;
            duration=current.duration;
        }else if(action!=0){
            int dt=now-release;
            if(k!=kind||dt<0||dt>200)action=0;
        }
    }

    Mesh.Pose apply(Mesh.Pose p,int active,long clock,float dt,int gesture,int hurt,int death){
        float fall=death==0?0:death+dt;
        p.hit=hit(hurt,dt)*(active>0?.23f:1);
        if(fall>0){
            p.hit=0;
            p.frame=MotionBook.sample(p.id,DEFEAT,0,min(20,fall));
            p.fallen=fall;
            return p;
        }
        if((p.mode&Battle.PETRIFIED)!=0){
            p.frame=MotionBook.sample(p.id,104,0,0);
            p.hit=0;
            return p;
        }
        if(active>0)return p;
        if(action!=0&&kind.id.equals(p.id)){
            float time=MotionBook.local(p.id,action,duration,(int)clock-release+dt);
            MotionBook.Take clip=MotionBook.take(p.id,action);
            if(clip!=null&&time>=0&&time<=clip.time[clip.time.length-1]){
                p.frame=clip.at(time);
                p.still=max(0,1-time/9f);
                return p;
            }
        }
        int occasion=gesture&3;
        if(occasion!=0&&hurt==0){
            // Low 30 bits of the originating game tick, not wall-clock time.
            float time=(((int)clock-(gesture>>>2))<<2>>2)+dt;
            if(time>=0&&time<=40)p.frame=MotionBook.sample(p.id,DEFEAT+occasion,0,time);
        }
        return p;
    }
    static float hit(int hurt,float dt){
        if(hurt<=0)return 0;
        float age=max(0,10-hurt+dt);
        return (float)(sin(PI*min(1,(age+.5f)/7.5f))-.19*sin(PI*max(0,(age-6)/4)));
    }
    static float flinch(String name,Mesh.Pose p){
        if(name.equals("head")||name.equals("bird_gaze"))return -14*p.hit;
        if(name.equals("chest")||name.equals("bird"))return -10*p.hit;
        if(name.equals("jaw"))return 14*p.hit;
        if(name.endsWith("_wing"))return 13*p.hit;
        if(name.startsWith("bug_")||name.startsWith("segment_"))return 9*p.hit;
        return 0;
    }
}
