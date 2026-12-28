package dev.echopantheons;

import static java.lang.Math.*;

/** Extra state used only by the HUD. Both entity trackers suppress unchanged
 * values. Logical HP above the 1.7.10 attribute limit uses the native ratio. */
final class BattleReport {
    static final int LINKED=1<<28, WEAK=1<<29;
    // The highest supported maximum is 1,500 × 10 × 1.15 × 4.5 = 77,625.
    // Use spare bit 30 for HP bit 16. The normal layout and packet size stay intact.
    private static final int LOW_HP=0xffff, HIGH_HP=1<<16;
    private BattleReport(){}
    // Initial spawn packet can precede the first AI tick. Avoid a frame
    // of idle stance before the gathering scene and the actual party count.
    static int gathering(Roster.Kind k){
        return pack(k.hp,1,0,Encounter.WARMUP/20,true,false);
    }
    static int info(Life life,Battle battle){
        Encounter fight=life.fight;
        int warm=fight==null?0:fight.countdown();
        int detail=warm==0&&battle.kind.id.equals("sekhmet")?battle.fury():fight==null?0:fight.people();
        return pack(life.displayMax(),battle.phase(),detail,warm,
                    life.linked(),battle.weakened());
    }
    static int pack(double maxHP,int phase,int detail,int warm,boolean linked,boolean weak){
        int hp=(int)max(0,min(LOW_HP|HIGH_HP,round(maxHP)));
        return (hp&LOW_HP)|((hp&HIGH_HP)<<14)|((phase-1)&3)<<16|
               (detail&127)<<18|(warm&7)<<25|(linked?LINKED:0)|(weak?WEAK:0);
    }
    static int phase(int info){return 1+(info>>>16&3);}
    static int hp(int info){return (info&LOW_HP)|((info>>>14)&HIGH_HP);}
    static int detail(int info){return info>>>18&127;}
    static int warmup(int info){return info>>>25&7;}
    static boolean linked(int info){return (info&LINKED)!=0;}
    static boolean weak(int info){return (info&WEAK)!=0;}
    // An opaque display hint, never a capability or a participation check.
    static int focus(Life life,int foe){return life.linked()?life.token.hashCode():foe;}
}
