package dev.echopantheons;

import dev.echopantheons.Archive.*;
import java.util.UUID;
import static dev.echopantheons.CampaignCheck.ALTAR;

/** Four independent JVM launches. No serialized snapshot or inventory is
 * handed to the next launch. Minecraft must save and load the same world. */
final class RestartCheck {
    static final UUID PLAYER=new UUID(716243,71);
    private static final Point THROWER=ALTAR.offset(-6,-6),TARGET=ALTAR.offset(-6,0);
    private final CampaignCheck run;
    private final Hero player;
    private final Transit world;
    private final int attempt;
    private final Row receipt;
    private final MoveCheck monitor;
    static boolean requested(){return System.getProperty("echopantheons.restart")!=null;}
    RestartCheck(CampaignCheck campaign){
        run=campaign;player=run.p;world=run.root;
        attempt=Integer.getInteger("echopantheons.restart",0);
        receipt=world.archive().global("check.restart");
        monitor=new MoveCheck(run);
    }

    private void check(boolean ok,String message){
        if(!ok)throw new AssertionError("Restart "+attempt+" • "+message);
    }
    private void step(){
        run.targetTick(false);
        run.move(TARGET);run.footing(true);
        player.hp(20);run.advance();run.tickMob();
        check(player.alive()&&run.mob.standing(),"unexpected death");
    }
    private void stageOne(){
        check(!world.archive().profile(PLAYER).defeated("thor"),"old player");
        Site site=run.openThor();
        for(int i=0;i<Encounter.WARMUP;i++)step();
        EchoMob thor=run.mob;
        Encounter party=thor.life.fight;
        check(party!=null&&party.accepts(PLAYER)&&!party.preparing(),"gathering");
        // Clear of the altar and all runes. Native AI selects, locks and
        // launches the hammer as it would in the campaign.
        run.arrange(THROWER);
        run.hit(16);
        check(party.qualified(PLAYER)&&thor.healthRatio()<1,"missing pre-restart contribution");
        int warnings=0;
        for(int i=0;i<160;i++){
            step();
            Battle b=thor.battle;
            if(!b.busy())continue;
            Cue cue=b.cue();
            check(cue.action==1,"expected hammer, got "+cue.action);
            run.transmission(monitor);
            if(!b.active())warnings++;
            if(player.hp()>=20)continue;
            check(!cue.returning(b.clock())&&b.active()&&warnings>=20,"unexpected outward hit");
            receipt.set("boss",thor.uid());
            receipt.set("encounter",site.get("active"));
            receipt.set("hp",Float.floatToIntBits(thor.getHealth()));
            receipt.set("resume",b.clock()+1);
            receipt.set("sequence",b.sequence());
            receipt.set("damage",party.record.time("m0.hit"));
            receipt.set("warning",warnings);
            receipt.set("status","away");
            return;
        }
        throw new AssertionError("The outward hammer never hit");
    }
    private void resume(Site site){
        check(site.active()&&site.get("active").equals(receipt.get("encounter")),"ritual reservation");
        run.locate(site.get("active"));
        EchoMob thor=run.mob;
        check(thor!=null&&thor.uid().equals(receipt.get("boss")),"persistent actor");
        check(Float.floatToIntBits(thor.getHealth())==receipt.number("hp"),"health changed");
        Encounter party=Encounter.forPlayer(player);
        check(party!=null&&party.altar==site&&party.accepts(PLAYER)&&party.qualified(PLAYER)
              &&party.record.time("m0.hit")==receipt.time("damage"),"contribution");
        Battle b=thor.battle;
        int next=receipt.number("resume");
        check(next>0&&b.busy()&&b.sequence()==receipt.number("sequence")&&b.cue().action==1&&
            b.cue().resume==next&&!b.active()&&!b.checking(),"missing hammer checkpoint");
        int warnings=0,hits=0;
        boolean active=false;
        for(int tick=0;tick<160&&b.busy();tick++){
            step();
            run.transmission(monitor);
            check(party==thor.life.fight&&party.people()==1&&party.living(),"changed encounter");
            if(b.busy()&&!b.active()){
                check(!active&&!b.checking()&&player.hp()==20,"damage during replay");
                if(++warnings==9&&attempt==2){
                    receipt.set("status","warning");
                    return;
                }
            }
            if(b.active()&&!active){
                check(warnings==20&&b.clock()==next,"wrong resumption tick "+b.clock());
                active=true;
            }
            if(player.hp()<20){
                check(b.active()&&b.cue().returning(b.clock())&&hits==0,"repeated damage");
                hits++;
            }
        }
        check(attempt==3&&!b.busy()&&active&&hits==1,"no catch after reload");
        run.completeThor(site);
        receipt.set("status","victory");
    }
    private void settled(Site site){
        check(!site.active()&&site.number("clears")==1&&site.time("ready")>world.now(),"cooldown");
        check(Encounter.forPlayer(player)==null&&world.archive().existing("fight."+receipt.get("encounter"))==null,"stale party");
        run.locate(receipt.get("encounter"));
        check(run.mob==null,"dead boss reloaded");
        Profile data=player.data();
        check(data.number("victory.thor")==1,"victory count");
        for(String item:site.rite().rewards.keySet())
            check(data.pending(item)==0&&data.claim(player,item)==0&&player.count(item)==0,"replayed reward "+item);
        receipt.set("status","settled");
    }
    void verify(){
        String[] statuses={"","away","warning","victory"};
        check(attempt>0&&attempt<=statuses.length&&receipt.get("status").equals(statuses[attempt-1]),"wrong save");
        check(player.eligible()&&PLAYER.equals(player.id())&&world.dimension()==0,"fixture");
        run.load(world,ALTAR);
        run.move(TARGET);
        run.targetTick(true);
        if(attempt==1)stageOne();
        else{
            player.login();
            Site s=world.archive().site(ALTAR);
            check(s!=null&&s.id().equals("thor")&&world.at(ALTAR).equals("runic_altar"),"saved altar");
            if(attempt==4)settled(s);else resume(s);
        }
        player.logout();
        System.out.println("ECHO_RESTART_PASS "+attempt+" "+receipt.get("status")+" resume="+receipt.number("resume")+
            " hp="+Float.intBitsToFloat(receipt.number("hp"))+" damage="+receipt.time("damage")/1000.);
    }
}
