package dev.echopantheons;

import static java.lang.Math.*;

/** The score follows the local participant. Leaving, changing school and
 * losing the sound device are distinct transitions. Never start overlapping
 * streams, including during a phase shift or a return from Interworld. */
final class Score {
    static final String[] TITLES={"bough","sickle","tide","prow","marble","eclipse"};
    interface Output {
        void start(String id,float volume);
        void level(float gain);
        void stop();
        boolean playing();
        void quiet();
    }
    private int current=-1,hold,missing,cooldown;
    private float gain;
    private Object world;
    boolean active(){return current>=0;}
    void stop(Output out){
        if(active())out.stop();
        current=-1;gain=0;hold=missing=cooldown=0;
    }
    void tick(Object scene,int actor,int party,BossGauge.View v,boolean enabled,Output out){
        int role=-1;
        ClientPrefs prefs=ClientPrefs.LOCAL;
        if(scene!=null&&v!=null&&(v.mode&Finale.FALL)==0){
            if(BattleReport.linked(v.report)?v.focus!=0&&v.focus==party:v.focus==actor)
                role=v.kind.group;
        }
        run(scene,role,enabled?prefs.music():0,Soundscape.CLIENT.alert(),out);
    }
    void run(Object scene,int role,float volume,boolean alert,Output out){
        if(scene!=world||scene==null||volume<=0){
            stop(out);world=scene;
            if(scene==null||volume<=0)return;
        }
        if(cooldown>0)cooldown--;
        if(active()&&current==role)hold=0;
        if(active()&&current!=role){
            if(role<0&&hold++<8)return;
            gain=max(0,gain-.035f);
            if(gain>0){out.level(gain);return;}
            stop(out);
        }
        if(role<0||cooldown>0)return;
        if(!active()){
            current=role;
            gain=min(volume,.018f);
            out.start("music."+TITLES[role],gain);
        }
        if(out.playing()){
            missing=0;out.quiet();
        }else if(++missing>22){
            stop(out);cooldown=60;return;
        }
        // Keep a warning clear even at maximum Music. Rise slowly afterwards.
        float goal=volume*(alert?.49f:1);
        gain=goal<gain?max(goal,gain-.12f):min(goal,gain+.0125f);
        out.level(gain);
    }
}
