package dev.echopantheons;

import static java.lang.Math.*;

/** Local playback state. A hit stops being dangerous before a sword arm
 * settles. Keep only the release time and the slot, never a target or cue. */
final class Performance {
    static final int DEFEAT=110,HELLO=111,ACCEPT=112,GUIDE=113,ARRIVE=114;
    static final int ARRIVAL_TICKS=80;
    private Roster.Kind kind;
    private int action,release,duration;
    private Olympus.Return landing;
    static int signal(long time,int slot){return (int)time<<2|slot-DEFEAT;}

    void tick(Roster.Kind k,int start,int now,Cue current){
        if(landing!=null&&now-landing.end>22)landing=null;
        if(current!=null){
            kind=k;action=MotionBook.choose(current,current.action);
            release=start+current.wind-current.resume;
            duration=current.duration;
            if(current.move.shape.equals("eagle")||current.move.shape.equals("fault")){
                int end=release+(current.move.shape.equals("eagle")?duration:0);
                if(landing==null||landing.end!=end)landing=new Olympus.Return(current,end);
            }
        }else if(action!=0){
            if(landing!=null&&now-landing.end<0)landing=null;
            int dt=now-release;
            if(k!=kind||dt<0||dt>200)action=0;
        }
    }

    boolean returning(){return landing!=null;}
    void recall(Mesh.Pose p,double x,double y,double z,float yaw,long clock,float dt){
        if(landing==null||p.fallen>0||p.eagle!=null||p.flight>0)return;
        double time=(int)clock-landing.end+dt;
        if(time<0||time>21)return;
        double angle=toRadians(yaw),dx=landing.x-x,dz=landing.z-z;
        double u=dz*cos(angle)-dx*sin(angle),v=-dx*cos(angle)-dz*sin(angle);
        if(hypot(u,v)>32||abs(landing.y-y)>10)return;
        if(p.id.equals("zeus"))p.eagle=Olympus.Eagle.back(u,v,landing.y-y,time);
        if(p.id.equals("poseidon"))Olympus.trident(p,u,v,landing.y-y,time);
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
            if(p.rift!=null)p.rift.settle(action,duration,time);
            MotionBook.Take clip=MotionBook.take(p.id,action);
            if(clip!=null&&time>=0&&time<=clip.time[clip.time.length-1]){
                p.frame=clip.at(time);
                p.still=max(0,1-(time-(p.id.equals("poseidon")&&action==3?16:0))/9f);
                p.still=min(1,p.still);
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
    // The ritual already has a five-second gathering period. Only its
    // first four seconds are animated. An interrupted or unlinked creature
    // must never start a second entrance while moving or preparing a hit.
    static void enter(Mesh.Pose p,int action,int report,float elapsed){
        if(!p.elite||(p.mode&Battle.SHADE)!=0||action!=0||!BattleReport.linked(report)||BattleReport.warmup(report)==0||
           p.fallen>0||p.hit!=0||!ClientPrefs.LOCAL.entrances())return;
        arrival(p,max(0,elapsed));
    }
    static void arrival(Mesh.Pose p,float time){
        if(time<0||time>ARRIVAL_TICKS)return;
        MotionBook.Frame entry=MotionBook.sample(p.id,ARRIVE,0,time);
        if(entry==null)return;
        p.entry=time;
        p.frame=entry;
        float left=min(1,(ARRIVAL_TICKS-time)/12);
        p.still=left*left*(3-2*left);
        p.idleWeight=1-p.still;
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
