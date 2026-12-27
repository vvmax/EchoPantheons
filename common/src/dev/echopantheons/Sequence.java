package dev.echopantheons;

import dev.echopantheons.Roster.Move;

/** Frame numbers are shared by combat, the telegraph, and the animated rig.
 * A local frame of zero is the first execution frame, after the windup. */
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
    static boolean trigger(Cue c,int tick){
        switch(c.move.shape){
            case "eight":
                for(int i=0;i<8;i++)if(tick==bite(i,c.phase))return true;
                return false;
            case "combo":case "beats":return tick%interval(c.kind.id,c.move)==0;
            case "hammer":return tick==0||tick==18;
            default:return tick==0;
        }
    }
    static int interval(String id,Move move){
        switch(id){
            case "susanoo":return 16;
            case "hades":return 16;
            default:return 14;
        }
    }
    static int length(String id,Move move,int phase){
        if(move.shape.equals("eight"))return 103+(phase>1?20:0);
        if(move.shape.equals("combo")&&id.equals("susanoo"))return 17;
        return move.duration();
    }
}
