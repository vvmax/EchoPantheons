package dev.echopantheons;

import dev.echopantheons.Roster.Move;
import static java.lang.Math.*;

/** Local frame zero is the first execution frame, after the windup.
 * Windup, live geometry and recovery use the same timeline on both runtimes. */
final class Sequence {
    private Sequence(){}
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
        return ((c.variant&1)==0?1.65:-1.65)*max(0,min(1,(time-16)/8));
    }
    static int run(Move move){return (int)ceil(move.reach/.85);}
    static boolean trigger(Cue c,int tick){
        switch(c.move.shape){
            case "eight":
                for(int i=0;i<8;i++)if(tick==bite(i,c.phase))return true;
                return false;
            case "combo":case "beats":return tick%interval(c.kind.id,c.move)==0;
            case "hammer":return tick==0||tick==c.duration/2;
            case "pierce":return tick==0||tick==16&&c.phase>1;
            default:return tick==0;
        }
    }
    static int interval(String id,Move move){
        switch(id){
            case "susanoo":case "valkyrie_trial":case "hades":return 16;
            default:return 14;
        }
    }
    static int length(String id,Move move,int phase){
        String s=move.shape;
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
