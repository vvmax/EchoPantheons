package dev.echopantheons;

import dev.echopantheons.Content.Def;
import static dev.echopantheons.CampaignCheck.ALTAR;

/** Server-side inputs use the native player, world and inventory. No client
 * packets are faked. The fixture moves the player between casts and supplies
 * fresh relics and a safe landing, never a cleared cooldown. */
final class RelicCheck {
    private final CampaignCheck run;
    private final Hero p;
    private final Transit level;

    RelicCheck(CampaignCheck campaign){
        run=campaign;p=run.p;level=run.root;
    }

    private void check(boolean ok,String message){run.check(ok,"relic "+message);}
    private void tick(int n){
        for(int i=0;i<n;i++){run.advance();Powers.tick(p);}
    }
    private void use(Def d,Point soil){
        if(d.charm())Journal.click(p,0,Page.CHARM);
        else check(Powers.hand(p,soil),"use "+d.id);
    }
    private int wear(Def d){return d.charm()?p.data().number("wear"):p.wear(p.selected());}
    private void charge(Def d){
        // Replacing a stack with another item of the same type and slot must
        // cancel the old preparation. Replacing with an exact copy is harmless.
        int slot=p.selected();
        p.tag(slot,"ascended");
        use(d,null);tick(5);
        check(p.state().pending!=null&&p.ready(d.id),"charge before swap");
        p.take(slot,1);
        check(p.give(d.id,1,"")==1&&p.hand().equals(d.id),"same slot replacement");
        tick(1);
        check(p.state().pending==null&&p.ready(d.id)&&wear(d)==0,"spent replacement");
    }
    private void copy(Def d,String tag){
        Object copy=p.heldCopy();
        p.take(p.selected(),1);
        check(p.give(d.id,1,tag)==1&&p.stillHolding(copy),"equal copy "+d.id);
    }
    private void prepare(Def d,String tag){
        check(p.give(d.id,1,tag)==1,"inventory full "+d.id);
        run.hold(d.id);
        if(d.charm()){
            p.equip();
            check(p.data().charm().equals(d.id)&&p.hand().isEmpty(),"equip "+d.id);
        }
        run.crouch(d.shield());
        run.footing(!d.id.equals("wind_mantle"));
        if(d.id.equals("lion_blade")){
            p.state().rage=3;
            p.state().rageEnd=p.now()+100;
        }
    }

    private void checkOne(Def d){
        String tag=d.charm()?"keepsake":"";
        Point crop=null;
        if(d.id.equals("abundance_bowl")){
            crop=ALTAR.offset(2,0);
            check(level.place(crop.plus(0,-1,0),"farmland",0)
                    &&level.place(crop.plus(1,-1,0),"water",0)
                    &&level.place(crop,"flax_seed",0),"grow bed");
        }
        run.move(ALTAR);
        prepare(d,tag);
        if(d.id.equals("gungnir"))charge(d);
        boolean area=d.id.equals("thunder_drum");
        EchoMob enemy=null,neutral=null,bird=null;
        try{
            if(area){
                enemy=run.extra("draugr_warrior",ALTAR.offset(2,0));
                neutral=run.extra("dvergr_smith",ALTAR.offset(0,2));
                bird=run.extra("northern_raven",ALTAR.offset(-2,0));
                check(p.targets(p.x(),p.eye(),p.z(),4,false).stream()
                    .filter(t->!t.projectile).count()==1,"unexpected targets");
            }
            use(d,crop);
            use(d,crop);
            if(d.id.equals("gungnir"))copy(d,tag);
            // A full-range Gungnir throw takes 14 ticks to prepare plus
            // 11 in the air. Even the shortest cooldown is still active at 28.
            tick(28);
            long left=p.data().delay(d.id,p.now());
            check(p.state().pending==null&&left>=d.cooldown-28&&left>0&&left<=d.cooldown,"timer "+d.id+" "+left);
            check(wear(d)==d.cost,"cost "+d.id+" "+wear(d));
            if(crop!=null)check(level.mode(crop)==1,"only one growth step");
            if(area){
                check(enemy.healthRatio()<1&&neutral.healthRatio()==1&&bird.healthRatio()==1,
                    "drum friend or bystander");
            }
            // Drop ephemeral state as the actual disconnect hook does. The
            // profile, held stack, charm and timers must survive the boundary.
            p.logout();p.login();
            use(d,crop);
            check(p.data().delay(d.id,p.now())==left&&p.state().pending==null
                    &&wear(d)==d.cost,"cooldown after login "+d.id);
        }finally{
            if(enemy!=null)run.remove(enemy);
            if(neutral!=null)run.remove(neutral);
            if(bird!=null)run.remove(bird);
            if(crop!=null){
                level.place(crop,"air",0);
                level.place(crop.plus(0,-1,0),"stone",0);
                level.place(crop.plus(1,-1,0),"stone",0);
            }
            run.crouch(false);run.move(ALTAR);run.footing(true);
        }
        run.time(p.now()+110);Powers.tick(p);
        if(d.charm()){
            p.remove(false);
            check(p.data().charm().isEmpty()&&p.data().blob("slot").isEmpty(),"unequip "+d.id);
        }
        run.hold(d.id);
        check(p.tag().equals(tag)&&p.wear(p.selected())==d.cost,"round trip "+d.id);
        p.take(p.selected(),1);
        for(int i=0;i<36;i++)check(!p.key(i).equals(d.id),"duplicated "+d.id);
    }
    void run(){
        int done=0;
        for(Def d:Content.ITEMS.values())if(Powers.active(d)){
            checkOne(d);
            done++;
        }
        check(done==29&&p.count("pantheon_codex")==1,"catalog and login reward");
        p.logout();p.login();
        System.out.println("ECHO_CAMPAIGN_RELICS_PASS "+done+" active relics, wear and reconnect");
    }
}
