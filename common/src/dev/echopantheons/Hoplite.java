package dev.echopantheons;

import static java.lang.Math.*;

/** The leading hand locks the shield towards the opponent. The other
 * hand draws the butt of the shaft back before sending the point ahead.
 * Euler angles are local to the upper arm, forearm and wrist respectively. */
final class Hoplite {
    private static final float[] BLOCK={
        7,-12,-1, -21,8,21, -65,-3,-7, 86,22,8,
        -48,14,18, -37,6,5, 78,15,-11
    };
    private static final float[] READY={-39,8,21, -35,-3,-7, 137,19,-12};
    private static final float[] POINT={-89,8,21, -16,-3,-7, 198,28,8};

    static int index(String name){
        switch(name){
            case "chest":return 0;
            case "right_arm":return 3;
            case "right_elbow":return 6;
            case "weapon":return 9;
            case "left_arm":return 12;
            case "left_elbow":return 15;
            case "shield":return 18;
            default:return -1;
        }
    }
    static boolean armed(String id){
        return id.equals("athena")||id.equals("ares")||id.equals("spartoi_warrior");
    }
    private static float smooth(float v){
        v=min(1,max(0,v));return v*v*(3-2*v);
    }
    static float angle(Mesh.Pose p,int i,float rest){
        int mode=p.mode;
        boolean file=(mode&Greek.RANK)!=0;
        float weight=p.draw,brace=0,send=0;
        if(file){
            brace=weight=1;
            if((mode&Greek.POINT)!=0)send=1;
        }else if(p.shaft){
            brace=1;send=p.send;
        }else if((mode&(Greek.MELEE|Greek.RANGED))!=0)weight=max(weight,.8f);
        float target=BLOCK[i];
        if(i>=3&&i<12){
            float extended=READY[i-3]+send*(POINT[i-3]-READY[i-3]);
            target+=brace*(extended-target);
        }else if(i==12&&(mode&Greek.RANGED)!=0)target-=12;
        else if(i==18&&(mode&Greek.RANGED)!=0)target+=12;
        return rest+weight*(target-rest);
    }
    static float ready(float elapsed){return smooth(elapsed/12);}
    static float send(float strike){return smooth((strike+6)/6)*(1-smooth((strike-2)/6));}
}
