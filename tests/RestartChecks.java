package dev.echopantheons;

import dev.echopantheons.Roster.Kind;
import java.nio.ByteBuffer;
import java.util.Base64;
import java.util.LinkedHashSet;
import static dev.echopantheons.CombatChecks.check;

/** Compare the same server timeline with and without a save. Saving again
 * inside the additional warning must not overwrite the actual checkpoint. */
public final class RestartChecks {
    private static int cases, warnings;
    private static final double EPS=1.e-5;

    private static void reload(CombatChecks f){
        String tag=f.b.save();
        f.b=new Battle(f.b.kind);
        f.b.load(tag,333,0);
        check(f.b.sequence()!=333,"rejected a valid save of "+f.b.kind.id);
    }

    private static void same(CombatChecks a,CombatChecks b,String label){
        check(a.hits==b.hits&&a.power==b.power&&a.turned==b.turned,label+" damage");
        check(a.children==b.children,label+" summons");
        check(Math.abs(a.x-b.x)+Math.abs(a.y-b.y)+Math.abs(a.z-b.z)<EPS,label+" position");
        check(a.b.phase()==b.b.phase()&&a.b.seals==b.b.seals&&a.b.state()==b.b.state(),label+" phase");
    }

    private static void test(Kind k,int index,double health,int cut,boolean twice){
        CombatChecks a=new CombatChecks(k.id,index,health),b=new CombatChecks(k.id,index,health);
        double x=index%2==0?2:4;
        String id=k.id+" #"+(index+1)+" at "+cut+(twice?" twice":"");
        if(k.aquatic){a.b.cue().floor=.61;b.b.cue().floor=.61;}
        int last=a.b.cue().duration-1;
        while(a.b.clock()<cut){
            a.step(x,0,0,-1);b.step(x,0,0,-1);
            check(a.b.busy()&&b.b.busy(),id+" premature end");
        }
        reload(b);
        if(cut==last){
            check(!b.b.busy()&&b.b.cue()==null&&!b.b.checking(),id+" final frame replay");
            if(twice)reload(b);
        }else{
            int resume=cut<0?0:cut+1;
            check(b.b.busy()&&b.b.cue().resume==resume,id+" lost checkpoint");
            int extra=cut<0?Math.max(20,-cut)+cut+1:20;
            if(twice)extra=Math.min(extra,8);
            for(int i=0;i<extra;i++){
                b.step(x,0,0,-1);
                check(!b.b.active()&&!b.b.checking(),id+" unsafe warning");
                same(a,b,id);warnings++;
            }
            if(twice){
                reload(b);
                check(b.b.cue().resume==resume,id+" second checkpoint");
                int ticks=cut<0?Math.max(20,-cut)+cut+1:20;
                for(int i=0;i<ticks;i++){
                    b.step(x,0,0,-1);
                    check(!b.b.active()&&!b.b.checking(),id+" unsafe second warning");
                    same(a,b,id);warnings++;
                }
            }
        }
        for(int i=cut;i<=last;i++){
            a.step(x,0,0,-1);b.step(x,0,0,-1);
            same(a,b,id+" +"+(i-cut));
            check(a.b.busy()==b.b.busy()&&(!a.b.busy()||a.b.clock()==b.b.clock()),id+" clock");
        }
        check(!a.b.busy()&&!b.b.busy(),id+" stuck");
        check(a.b.save().equals(b.b.save()),id+" different recovery or follow-up");
        cases++;
    }

    private static void roster(){
        int moves=0;
        for(Kind k:Roster.ALL.values())for(int i=0;i<k.moves.length;i++){
            double hp=k.rank.equals("final")?(i<5?.98:i<7?.6:i<9?.36:.1):.2;
            Cue c=new CombatChecks(k.id,i,hp).b.cue();
            LinkedHashSet<Integer> cuts=new LinkedHashSet<>();
            cuts.add(-c.wind);cuts.add(-1);cuts.add(0);cuts.add(c.duration/2);cuts.add(c.duration-1);
            for(int cut:cuts){
                test(k,i,hp,cut,false);
                test(k,i,hp,cut,true);
            }
            moves++;
        }
        check(moves>=165,"missing moves");
        System.out.println("Restarts across "+moves+" attacks: "+cases+" scenarios, "+warnings+" warning ticks");
    }

    private static void lock(){
        Duel f=new Duel("sobek");
        Cue c=f.start(1,2);
        check(c.move.shape.equals("lunge"),"Sobek's lunge");
        f.skip(c.wind-8);float angle=c.turn;
        f.at(0,5);
        f.b.load(f.b.save(),0,0);
        check(f.b.cue().lock()==0,"saved telegraph started tracking again");
        f.skip(21);
        check(f.b.active()&&Math.abs(f.b.cue().turn-angle)<1.e-6,"lunge re-aimed after reload");
    }

    private static void corrupted(){
        CombatChecks f=new CombatChecks("thor",0,1);
        for(int t=0;t<34;t++)f.step(4,0,0,-1);
        String good=f.b.save();
        byte[] raw=Base64.getDecoder().decode(good);
        // One victim, one last-contact record and no gaze records.
        int start=raw.length-4-(4+24)-(4+16)-2-4;
        check(ByteBuffer.wrap(raw).getInt(start)==f.b.clock(),"test offset");
        for(int n:new int[]{Integer.MIN_VALUE,Integer.MAX_VALUE,-1201,1201}){
            byte[] copy=raw.clone();
            ByteBuffer.wrap(copy).putInt(start,n);
            f.b.load(Base64.getEncoder().encodeToString(copy),7,3);
            check(!f.b.busy()&&f.b.sequence()==7&&f.b.seals==3,"invalid clock");
        }
        for(int n:new int[]{-1,Integer.MAX_VALUE}){
            byte[] copy=raw.clone();
            ByteBuffer.wrap(copy).putInt(start+6,n);
            f.b.load(Base64.getEncoder().encodeToString(copy),8,5);
            check(!f.b.busy()&&f.b.sequence()==8&&f.b.seals==5,"invalid victim count");
        }
        f.b.load(good,0,0);
        check(f.b.busy()&&f.b.cue().resume>0,"good tag after invalid ones");
    }

    private static void alpha(){
        for(Kind kind:Roster.ALL.values()){
            Battle a=new Battle(kind);
            a.load("",12,9);
            check(!a.busy()&&a.sequence()==12&&a.seals==9,kind.id+" alpha entity");
            Battle b=new Battle(kind);
            b.load(a.save(),37,0);
            check(!b.busy()&&b.sequence()==12&&b.seals==9,kind.id+" saved twice");
        }
        EncounterChecks nearby=new EncounterChecks("loki");
        nearby.warm();
        Life copy=new Life();
        check(copy.restoredLifetime(136,true)==136&&copy.helper(),"orphaned Loki clone");
        check(copy.shatter(nearby.world,nearby.kind,nearby,nearby.p,1),"alpha clone invulnerable");
        check(!copy.prizes(nearby.kind)&&!nearby.life.fight.qualified(nearby.p.id()),"alpha clone credit");
        Life summon=new Life();
        Kind warrior=Roster.ALL.get("draugr_warrior");
        check(summon.restoredLifetime(200,false)==200&&summon.helper(),"old helper");
        summon.tick(nearby.world,warrior,nearby);
        summon.finish(nearby.world,nearby,nearby.p);
        check(!summon.prizes(warrior)&&!nearby.p.data().defeated(warrior.id),"free loot from old helper");
        Life solo=new Life();
        check(solo.restoredLifetime(0,false)==0&&!solo.helper()&&solo.prizes(warrior),"old resident");
        check(solo.restoredLifetime(0,true)==1&&solo.helper(),"clone missing expiry");
        Life guard=new Life();guard.master=nearby.life.token;
        check(guard.restoredLifetime(-1,false)==-1&&guard.helper(),"modern permanent servant");
        check(nearby.life.restoredLifetime(0,true)==0&&!nearby.life.helper(),"trial owner misidentified");
    }

    public static void main(String[] args){roster();lock();corrupted();alpha();}
}
