package dev.echopantheons;

import dev.echopantheons.Roster.Move;
import static java.lang.Math.*;

/** Local frame zero is the first execution frame, after the windup.
 * Windup, live geometry and recovery use the same timeline on both runtimes. */
final class Sequence {
    private Sequence(){}
    /** Standard lead and the shorter, separately signalled continuation.
     * The same values appear in the Chronicle and in the two replays. */
    static int wind(Roster.Kind kind,int action,int phase,boolean follow){
        Move move=kind.moves[action-1];
        if(kind.rank.equals("final")&&action<=Convergence.SHADOW)return move.wind+Convergence.PROMPT;
        if(phase<=1)return move.wind;
        switch(kind.id){
            case "anubis":if(action==3)return 60;break;
            case "set":if(action==1)return move.wind+30;break;
            case "valkyrie_trial":if(follow&&action==2)return 16;break;
            case "embalmed_guardian":if(follow&&action==2)return 20;break;
            case "zeus":case "poseidon":if(follow&&action==3)return 20;break;
            case "leshy":case "fujin":if(follow&&action==1)return 20;break;
            case "amaterasu":if(follow&&action==1&&phase==2)return 20;break;
            default:break;
        }
        return move.wind;
    }
    static boolean secondary(Roster.Kind kind,int action,int phase){
        return action>0&&action<=kind.moves.length&&wind(kind,action,phase,true)!=wind(kind,action,phase,false);
    }
    /** Number of planned arrivals before existing followers and terrain are checked. */
    static int summons(Roster.Kind kind,Move m,int phase){
        if(m.shape.equals("mirror"))return phase>1?4:3;
        if(!m.shape.equals("call"))return 0;
        return phase>1&&kind.id.equals("hel")?3:(int)m.reach;
    }
    static int bite(int index,int phase){
        if(phase==1||index<4)return index*14;
        return 20+(11-index)*14;
    }
    static int head(int beat,int phase){return phase==1||beat<4?beat:11-beat;}
    static int activeHead(float t,int phase){
        for(int i=0;i<8;i++){
            int index=head(i,phase);
            if(t<=bite(index,phase)+2)return index;
        }
        return -1;
    }
    static double side(int index){return (3.5-index)*.69;}
    static double spread(int index){return (3.5-index)*.096;}
    static double sidestep(Cue c,double time){
        if(!c.kind.id.equals("tyr")||c.phase<2||!c.move.shape.equals("combo"))return 0;
        double lateral=c.marks==0?((c.variant&1)==0?1.65:-1.65):c.v[0];
        return lateral*max(0,min(1,(time-16)/8));
    }
    static int run(Move move){return (int)ceil(move.reach/.85);}
    // A warning may lead to movement or an object first and contact
    // later. These beats drive the HUD and sound only, never reset hits.
    static int contact(Cue c){
        switch(c.move.shape){
            case "swap":return c.marks>0&&c.broken==0?16:-1;
            case "leap":return 12;
            case "spindle":return c.gone(0)?-1:20;
            case "rod":return c.gone(4)?c.phase>1?36:-1:0;
            case "inhale":return 40;
            case "river":return 80;
            default:return 0;
        }
    }
    static boolean signal(Cue c,int tick){
        if(tick==0)return contact(c)==0;
        if(tick==contact(c))return true;
        switch(c.move.shape){
            case "springs":return tick==10;
            case "half":return c.phase>1&&tick==40;
            case "eclipse":return tick==40;
            case "drums":return (!c.gone(0)||!c.gone(1))&&trigger(c,tick);
            case "ledge":if(c.gone(0))return false;
        }
        return trigger(c,tick);
    }
    static boolean trigger(Cue c,int tick){
        switch(c.move.shape){
            case "phalanx":return Greek.thrust(c,tick)>=0;
            case "veil":return tick==c.duration-1;
            case "paw":return tick==0||tick==18;
            case "ridge":return tick%14==0;
            case "rhythm":return tick%Japan.INTERVAL==0;
            case "echo":return c.kind.id.equals("tsukuyomi")&&tick%20==0;
            case "drums":return tick==50||tick==114;
            case "ledge":return tick==20;
            case "eight":
                for(int i=0;i<8;i++)if(tick==bite(i,c.phase))return true;
                return false;
            case "combo":case "beats":return tick%interval(c.kind.id,c.move)==0;
            case "axe":return tick==0||tick==20;
            case "snake":return tick==0||c.kind.id.equals("veles")&&c.phase>1&&tick==44;
            case "discs":return tick==0||tick==16||tick==32;
            case "hammer":return tick==0||tick==c.duration/2;
            case "pierce":return tick==0||tick==16&&c.phase>1;
            default:return tick==0;
        }
    }
    static int interval(String id,Move move){
        switch(id){
            case "sphinx_guardian":return 18;
            case "susanoo":case "valkyrie_trial":case "embalmed_guardian":case "hades":case "minotaur":return 16;
            default:return 14;
        }
    }
    static int length(String id,Move move,int phase){
        String s=move.shape;
        if(id.equals("nameless")&&!s.equals("cone")&&!s.equals("shift"))return Convergence.length(s);
        if(id.equals("dazhbog")&&s.equals("sun"))return 37;
        if(id.equals("ra")&&s.equals("noon"))return 25;
        if(s.equals("phalanx"))return phase>1?148:122;
        if(s.equals("wall"))return 80;
        if(s.equals("eddies")||s.equals("veil"))return 61;
        if(s.equals("crossing")||s.equals("links"))return 60;
        if(id.equals("hades")&&s.equals("beats"))return 39;
        if(s.equals("eagle")||s.equals("shards"))return run(move);
        if(s.equals("height"))return 80;
        if(s.equals("charge"))return (int)ceil((move.reach+(phase>1?2:0))/.85);
        if(id.equals("minotaur")&&s.equals("combo"))return 17;
        if(id.equals("anubis")&&s.equals("scales"))return phase==2?120:100;
        if(s.equals("lunge"))return run(move);
        if(s.equals("river"))return 81;
        if(id.equals("set")){
            if(s.equals("ridge"))return 29;
            if(s.equals("blade"))return phase>1?74:20;
            if(s.equals("haze"))return 80;
        }
        if(id.equals("ra")){
            if(s.equals("uraeus"))return 24;
            if(s.equals("night"))return 60;
        }
        if(s.equals("boulder"))return run(move);
        if(s.equals("paw"))return phase>1?19:1;
        if(id.equals("embalmed_guardian")&&s.equals("combo"))return 17;
        if(id.equals("fujin")){
            if(s.equals("inhale"))return 41;
            if(s.equals("springs"))return 11;
        }
        if(id.equals("raijin")){
            if(s.equals("rhythm"))return (Japan.beats(phase)-1)*Japan.INTERVAL+1;
            if(s.equals("drums"))return 120;
        }
        if(id.equals("tsukuyomi")){
            if(s.equals("crescent"))return 20;
            if(s.equals("echo"))return phase>1?60:40;
            if(s.equals("dusk"))return 80;
        }
        if(id.equals("amaterasu")){
            if(s.equals("reflect"))return 160;
            if(s.equals("beams"))return 60;
            if(s.equals("eclipse"))return 80;
        }
        if(id.equals("daitengu")&&s.equals("ledge"))return 21;
        if(id.equals("veles")&&s.equals("snake"))return phase>1?68:24;
        if(id.equals("mokosh")){
            if(s.equals("weave"))return 80;
            if(s.equals("spindle"))return 21;
        }
        if(id.equals("stribog")&&s.equals("vortex"))return 120;
        if(id.equals("dazhbog")){
            if(s.equals("sweep"))return 60;
            if(s.equals("discs"))return 33;
        }
        if(id.equals("perun")){
            if(s.equals("axe"))return 21;
            if(s.equals("guard"))return 40;
        }
        if(id.equals("leshy")&&s.equals("grove"))return 100;
        if(id.equals("poludnitsa")&&s.equals("sun"))return 80;
        if(s.equals("eight"))return 103+(phase>1?20:0);
        if(s.equals("combo")){
            if(id.equals("susanoo")||id.equals("valkyrie_trial"))return 17;
        }
        if(id.equals("loki")){
            if(s.equals("swap"))return 17;
            if(s.equals("dash")&&phase>1)return run(move)+20;
        }
        if(id.equals("odin")&&s.equals("pierce")&&phase>=2)return 17;
        if(id.equals("valkyrie_trial")&&s.equals("guard"))return 40;
        if(id.equals("draugr_warrior")&&s.equals("guard"))return 24;
        return move.duration();
    }
}
