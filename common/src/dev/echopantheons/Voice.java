package dev.echopantheons;

import dev.echopantheons.Roster.Kind;
import dev.echopantheons.Soundscape.Bus;
import dev.echopantheons.Soundscape.Note;
import static java.lang.Math.*;

/** One client-side cursor for an actor. A changed target, re-sent packet
 * or corrected clock must not play the start of the same move twice. */
final class Voice {
    private final Soundscape out;
    private Kind kind;
    private Cue active;
    private int start,through,gesture,lastMode,wound,seed,idle;
    private boolean ended,elite,announced,tracking;
    private double x,y,z;
    Voice(Soundscape out,int entity){
        this.out=out;
        seed=entity*0x41c64e6d+12345;
        idle=44+((seed>>>9)&127);
    }
    private void emit(String key,Bus bus,int weight,float level,float radius){
        emit(key,bus,weight,level,radius,x,y,z);
    }
    private void emit(String key,Bus bus,int weight,float level,float radius,double a,double h,double b){
        seed=seed*1664525+1013904223;
        float pitch=1+(((seed>>>13)&31)-15)*.0034f;
        out.submit(new Note(key,bus,weight,level,pitch,radius,a,h,b,!kind.temper.equals("hostile")&&!kind.elite));
    }
    private void tell(Cue c){
        emit(SoundKey.cast(c,true),Bus.TELL,elite?9:4,elite?.82f:.47f,elite?44:19);
    }
    private void strike(Cue c,boolean secondary){
        float gain=elite?.8f:.44f;
        boolean swap=c.move.shape.equals("swap"),spindle=c.move.shape.equals("spindle")&&c.marks>0;
        // A swap moves the actor, but the blast stays at the old location.
        double a=swap?c.x:spindle?c.wx(c.u[0],c.v[0]):x;
        double b=swap?c.z:spindle?c.wz(c.u[0],c.v[0]):z;
        emit(SoundKey.cast(c,false),Bus.STRIKE,elite?7:3,secondary?gain*.86f:gain,elite?39:19,
            a,swap||spindle?c.floor+.6:y,b);
    }
    private void action(Cue c,int tick){
        if(tick<0){
            if(tick==-21&&c.move.shape.equals("twins")&&kind.id.equals("odin"))
                emit("combat.raven",Bus.TELL,7,.47f,32);
            if(tick==BossGauge.lock(c))
                emit("combat.lock",Bus.TELL,9,.78f,40);
            return;
        }
        if(Convergence.school(c)){
            if(c.action==Convergence.ROOT_SPEAR&&tick==Convergence.SECOND)
                emit("entity.nameless.strike.lance",Bus.STRIKE,8,.82f,46);
            if(c.action==Convergence.GLASS_SUN){
                if(tick==Convergence.LINK)emit("entity.nameless.tell.sundial",Bus.TELL,9,.8f,46);
                if(tick==Convergence.NOON)emit("entity.nameless.strike.sundial",Bus.STRIKE,8,.82f,46);
            }
        }
        String shape=c.move.shape;
        if(tick==0&&shape.equals("leap")&&elite)emit("combat.sink",Bus.HIT,2,.48f,21);
        if(tick==0&&Sequence.contact(c)>0){
            if(shape.equals("swap"))emit("combat.escape",Bus.TELL,8,.53f,32,c.x,c.y+1,c.z);
            else if(!shape.equals("leap"))emit("combat.lock",Bus.TELL,7,.54f,37);
        }
        if(tick==c.duration/2&&shape.equals("eagle"))emit("combat.beak",Bus.STRIKE,7,.53f,37);
        if(tick>0&&Solar.beat(c,tick))emit("combat.sun",Bus.STRIKE,7,.63f,37);
        if(Sequence.signal(c,tick))strike(c,tick!=Sequence.contact(c));
        else if(c.move.shape.equals("half")&&c.phase>1&&tick==20)
            emit("combat.lock",Bus.TELL,9,.73f,38);
    }
    private void cast(int now,int first,Cue c){
        if(active!=null&&(c==null||c.action!=active.action||start!=first)){
            int clock=now-start-active.wind+active.resume;
            int last=active.duration-1;
            // In both games the watcher may be cleared just before the
            // client sees the last live frame, including a combo finisher.
            if(active.action==Cue.PHASE&&clock>=-2&&through<0)strike(active,false);
            else if(through<last&&through>=last-4&&clock>=last-2&&clock<=last+3
                    &&Sequence.signal(active,last))strike(active,last!=Sequence.contact(active));
            else if(through>=0&&active.duration>=35)
                emit("combat.faint",Bus.HIT,1,.29f,22);
            active=null;
        }
        if(c==null)return;
        int time=now-first-c.wind;
        int local=c.resume>0&&time>=0?time+c.resume:time;
        if(active==null){
            start=first;
            through=-c.wind-1;
            // A spectator can enter range in the middle of the warning.
            // Suppress stale onsets, especially during a resumed hazard.
            announced=false;
            if(c.resume>0&&time>=0)through=local-1;
        }
        active=c;
        if(!announced&&time>=-c.wind-3){
            announced=true;
            if(time< -2&&Sequence.contact(c)>=0)tell(c);
        }
        if(local<=through)return;
        // Never replay a backlog after a stall. Only consider the last
        // three ticks and use the exact repeat schedule used for damage.
        int from=max(through+1,local-2);
        if(c.resume>0&&local>=c.resume)from=max(from,c.resume);
        for(int t=from;t<=local&&t<c.duration;t++)action(c,t);
        through=local;
    }
    void tick(Kind k,int now,int first,Cue c,int hurt,int death,int motion,int mode,
              double x,double y,double z){
        kind=k;this.x=x;this.y=y+k.height*.65;this.z=z;
        boolean copy=(mode&Battle.SHADE)!=0;
        elite=k.elite&&!copy;
        if(death>0){
            if(!ended)emit(copy?"combat.faint":SoundKey.actor(k,"end"),Bus.HIT,elite?6:3,elite?.82f:.49f,elite?40:19);
            ended=true;active=null;return;
        }
        // A newly tracked actor can already be wearing five lit crowns
        // or standing stunned. Those are states, not fresh sound events.
        int changed=tracking?mode&~lastMode:0;
        tracking=true;
        if((changed&(Battle.PETRIFIED|Battle.DAZED))!=0)
            emit(Chime.BREAK.key,Bus.HIT,5,.62f,27);
        if((changed&Battle.FOLDED)!=0)
            emit(Chime.DEFLECT.key,Bus.HIT,4,.44f,19);
        if(k.rank.equals("final")){
            if((changed&Finale.FALL)!=0)emit(Chime.DISPERSE.key,Bus.STRIKE,8,.91f,50);
            if((mode&Finale.FALL)==0&&(changed&(Finale.ALL<<Finale.LIT))!=0)
                emit(Chime.PYLON.key,Bus.STRIKE,7,.77f,50);
            if((mode&Finale.FALL)!=0&&(lastMode&Finale.FALL)!=0&&
                    (mode>>Finale.STEP&31)>=22&&(lastMode>>Finale.STEP&31)<22)
                emit(Chime.COLLAPSE.key,Bus.STRIKE,7,.87f,51);
            if((changed&Finale.ERASED)!=0)emit("combat.night",Bus.TELL,9,.81f,48);
        }
        lastMode=mode;
        if(hurt>wound&&!copy)emit(SoundKey.actor(k,"hurt"),Bus.HIT,2,elite?.44f:.36f,elite?21:15);
        wound=hurt;
        if(motion!=gesture){
            gesture=motion;
            int age=(now-(motion>>>2))<<2>>2;
            if(motion!=0&&age>=-4&&age<=6&&!k.temper.equals("hostile")&&k.rank.equals("mob"))
                emit(SoundKey.actor(k,"reply"),Bus.HIT,3,.43f,17);
        }
        if(--idle<=0){
            if(!copy&&c==null&&hurt==0&&(mode&(Battle.PETRIFIED|Finale.FALL))==0)
                emit(SoundKey.actor(k,"idle"),Bus.AMBIENT,0,elite?.23f:.26f,17);
            seed=seed*1664525+1013904223;
            idle=136+((seed>>>13)&127);
        }
        cast(now,first,c);
    }
}
