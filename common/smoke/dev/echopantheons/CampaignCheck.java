package dev.echopantheons;

import dev.echopantheons.Archive.*;
import dev.echopantheons.Blueprint.Cell;
import dev.echopantheons.Content.*;
import java.util.*;

/**
 * Disposable server world only. Drive the real recipes, inventories, blocks, rituals,
 * entity AI, player-sourced damage and payouts. Supply basic materials and terrain,
 * accelerate combat with scripted hits, and never inject victories or seals.
 */
abstract class CampaignCheck {
    static final Point ALTAR=new Point(8,116,8);
    final Transit root;
    final WorkbenchCheck bench;
    Hero p;
    private Hero medic;
    EchoMob mob;
    private static final String RECEIPT="check.campaign";
    private String current,token="";
    private final Set<Point> placed=new LinkedHashSet<>();
    private int wins,crafted,phases,beats,ticks;

    CampaignCheck(Hero player,WorkbenchCheck bench){
        this.p=player;this.bench=bench;root=(Transit)p.world();
    }
    abstract void load(Transit w,Point center);
    abstract void loadArea(Point center);
    abstract void stock(Point chest,Monument plan);
    abstract void checkFitting(Point at,Monument.Block part);
    abstract void time(long tick);
    abstract void weather(Rite rite);
    abstract void move(Point point);
    abstract void arrange(Point point);
    abstract void crouch(boolean value);
    abstract void footing(boolean grounded);
    abstract EchoMob extra(String id,Point q);
    abstract void remove(EchoMob extra);
    abstract void select(int slot);
    abstract void signedBook(int slot);
    abstract void locate(String token);
    abstract Hero invite(Point point);
    abstract void bandage(Hero from);
    abstract void dismiss(Hero guest);
    abstract void tickMob();
    abstract int gatheringReport();
    abstract int gatheringTime();
    abstract float gatheringAim();
    abstract void exercises();
    abstract void targetTick(boolean reset);
    abstract void transmission(MoveCheck check);
    abstract EchoMob snapshot();
    abstract boolean attach(EchoMob actor);
    abstract void hit(float damage);
    abstract void cleanEntities();
    final boolean belongs(EchoMob actor){
        if(!token.isEmpty())return token.equals(actor.life.owner());
        return mob!=null&&(actor==mob||actor.life.parent.equals(mob.uid()));
    }

    final void check(boolean ok,String message){
        if(!ok)throw new AssertionError(current+" • "+message);
    }
    final void advance(){time(root.now()+1);}
    private void terrain(){
        load(root,ALTAR);
        for(int x=-17;x<=17;x++)for(int z=-17;z<=17;z++){
            for(int y=-3;y<=7;y++){
                Point q=ALTAR.plus(x,y,z);
                String block=y<0?"stone":"air";
                if(!root.at(q).equals(block))root.place(q,block,0);
            }
        }
        check(root.solid(ALTAR.plus(0,-1,0))&&root.sky(ALTAR),"test floor");
    }
    private void buildings(){
        // All 50 plans share a small palette. Exercise each distinct block
        // and mode through the same native writer as a real construction job.
        Set<String> plans=new LinkedHashSet<>(),palette=new LinkedHashSet<>();
        for(Rite r:Content.RITES.values())if(!r.finale())plans.add(r.kind.id);
        for(int i=0;i<5;i++)for(int j=0;j<2;j++)plans.add(Monument.camp(i,j));
        check(plans.size()==50,"structure count");
        Point at=ALTAR.offset(2,0);
        for(String id:plans){
            Monument plan=new Monument(id,135);
            Monument.Block entry=plan.step();
            if(palette.add(entry.id+" "+entry.mode)){
                check(root.decorate(at,entry.id,entry.mode),"stairs "+id);
                check(root.decorate(at,entry.id,entry.mode),"identical stairs "+id);
                checkFitting(at,entry);
                check(root.place(at,"air",0),"clear entrance "+id);
            }
            for(int x=-plan.radius;x<=plan.radius;x++)for(int z=-plan.radius;z<=plan.radius;z++)
                for(int y=Monument.LOW;y<=Monument.HIGH;y++){
                    Monument.Block part=plan.at(x,y,z);
                    if(part==null||part.id.equals("chest")||part.id.equals("air"))continue;
                    String key=part.id+" "+part.mode;
                    if(!palette.add(key))continue;
                    check(root.decorate(at,part.id,part.mode),id+" decoration "+key);
                    // Both vanilla setters return false when the desired native
                    // state is already present, including legacy aliases.
                    check(root.decorate(at,part.id,part.mode),id+" identical decoration "+key);
                    String block=root.at(at);
                    check(!block.equals("air")&&!block.equals("unloaded"),id+" empty "+key);
                    if(part.id.endsWith("_stairs")||part.id.endsWith("_slab"))checkFitting(at,part);
                    if(Content.ITEMS.containsKey(part.id))
                        check(block.equals(part.id)&&root.mode(at)==part.mode,id+" fixture "+key);
                    if(part.id.equals("oak_leaves")||part.id.equals("grass_block")||part.id.endsWith("_log"))
                        check(block.equals(part.id),id+" foliage "+key);
                    check(root.place(at,"air",0),"clear "+key);
                }
        }
        check(palette.contains("oak_leaves 0")&&palette.contains("grass_block 0"),"missing vegetation");
        move(ALTAR);
        Point low=ALTAR.plus(0,3,0),high=ALTAR.plus(0,20,0),head=ALTAR.plus(0,2,0);
        check(root.decorate(high,"oak_leaves",0),"canopy");
        place(low,"glass");
        check(!root.covered(head),"leaves and glass counted as shade");
        check(!Sight.clear(root,8.5,118.5,8.5,8.5,121.5,8.5,false)
            &&Sight.clear(root,8.5,118.5,8.5,8.5,121.5,8.5,true),"glass and gaze");
        place(low,"stone");
        check(root.covered(head),"roof beneath canopy");
        place(low,"air");
        check(!root.covered(head),"stale cover");
        place(high,"air");
        check(root.sky(head),"stale sky under removed canopy");
        place(low,"stone");
        check(!root.sky(head)&&root.sky(low.plus(0,1,0)),"late sky after roof placement");
        place(low,"air");
        check(root.sky(head),"late sky after roof removal");
        clearSite();
        System.out.println("ECHO_CAMPAIGN_PALETTE_PASS "+plans.size()+" plans, "+palette.size()+" block states");
    }
    private void place(Point q,String block){
        placed.add(q);
        if(!root.at(q).equals(block))root.place(q,block,0);
        check(root.at(q).equals(block),q+" expected "+block+", got "+root.at(q));
    }
    private void clearSite(){
        root.archive().forget(ALTAR);
        for(Point q:placed)root.place(q,q.y<ALTAR.y?"stone":"air",0);
        placed.clear();
    }
    final void hold(String id){
        for(int i=0;i<36;i++)if(p.key(i).equals(id)){
            select(i);check(p.hand().equals(id),"select "+id);return;
        }
        throw new AssertionError(current+" missing "+id);
    }
    private void give(String item,int count){
        check(p.give(item,count,"")==count,"inventory space for "+item);
    }
    private void supply(Supplies list){
        // Keep real seal stacks between encounters. Other loot goes into storage.
        for(int i=0;i<36;i++)if(!p.key(i).endsWith("_seal")&&p.amount(i)>0)p.take(i,p.amount(i));
        for(Map.Entry<String,Integer> raw:list.materials.entrySet()){
            String key=raw.getKey();
            if(key.endsWith("_seal")){
                check(p.count(key)==raw.getValue(),"missing seal earned from "+key);
            }else{
                give(key,raw.getValue());
                if(key.equals("written_book")){
                    hold(key);signedBook(p.selected());
                    check(p.count(key)==1,"signed book for Odin");
                }
            }
        }
        for(Map.Entry<Recipe,Integer> step:list.crafts.entrySet()){
            Recipe r=step.getKey();
            String[] slots=new String[9];
            Arrays.fill(slots,".");
            System.arraycopy(r.slots,0,slots,0,r.slots.length);
            for(int n=0;n<step.getValue();n++){
                String result=bench.craft(slots,WorkbenchCheck.Case.STANDARD);
                check(result.equals(r.output+" "+r.count),"recipe "+r.output+" returned "+result);
                check(p.pay(r.ingredients),"stock for "+r.output);
                give(r.output,r.count);crafted++;
            }
        }
    }
    private Site prepare(Blueprint b){
        Rite r=b.rite;
        move(ALTAR.offset(-1,2));
        weather(r);
        for(Cell cell:b.cells){
            if(!cell.block.equals("solid")&&!cell.block.equals("water")&&!cell.block.equals("anvil"))
                check(p.pay(cell.block),"missing crafted block "+cell.block);
            place(cell.at(ALTAR),cell.block.equals("solid")?"stone":cell.block);
        }
        if(r.has("roof")||r.has("scales"))place(ALTAR.plus(0,6,0),"stone");
        if(r.has("oak")){
            check(p.pay("oak_log"),"oak within six blocks");
            place(ALTAR.offset(5,2),"oak_log");
        }
        if(r.has("sand")){
            check(p.pay("sand:16"),"sand floor");
            for(int i=0;i<16;i++)place(ALTAR.plus(i/4,-1,i%4),"sand");
        }
        if(r.has("water"))place(ALTAR.plus(5,-1,2),"water");
        if(b.controller.equals("pantheon_altar"))hold("dedication_tablet");
        if(!b.controller.equals("runic_altar"))Ritual.dedicate(p,ALTAR,current);
        Site s=Ritual.visit(p,ALTAR);
        check(s!=null&&s.id().equals(current),"dedication at "+ALTAR);
        if(r.has("oath"))Ritual.swear(p,s,1);
        if(!Ritual.confirmation(r).isEmpty())Ritual.confirm(p,s);
        if(b.sockets.length>0){
            String message=Ritual.attune(p,s);
            check(s.attuned(),"attunement "+message);
            for(String key:Ritual.sealPrice(s).keySet())check(p.count(key)==0,"free seal "+key);
        }
        for(Cell cell:b.cells){
            Point q=cell.at(ALTAR);
            move(q.offset(1,1));
            switch(cell.role){
                case "mirror":
                    for(int i=0;i<4&&!cell.correct(root,q);i++){
                        Ritual.touch(p,q);time(root.now()+7);
                    }
                    break;
                case "fire":case "dark":
                    if(!cell.correct(root,q))Ritual.touch(p,q);
                    break;
                case "drums":
                    if(!cell.correct(root,q)){crouch(true);Ritual.touch(p,q);crouch(false);}
                    Ritual.touch(p,q);
                    break;
                case "pool":
                    // Refill the same bucket at the test water source.
                    check(p.pay("bucket"),"refill bucket");
                    give("water_bucket",1);hold("water_bucket");Ritual.touch(p,q);
                    check(p.count("bucket")==1,"water bucket remainder");
                    break;
                case "rice":hold("rice_drink");Ritual.touch(p,q);break;
                case "cup":hold("red_grain_drink");Ritual.touch(p,q);break;
                case "scale":hold(cell.index==0?"feather":"ritual_scarab");Ritual.touch(p,q);break;
                case "obol":hold("obol");Ritual.touch(p,q);break;
                case "rune":case "statue":Ritual.touch(p,q);break;
                case "call":
                    if(r.has("gong"))hold("ritual_hammer");
                    for(int i=0;i<(r.has("gong")?3:1);i++)Ritual.touch(p,q);
                    break;
            }
        }
        move(ALTAR.offset(-1,2));
        if(!b.tool.isEmpty())hold(b.tool);
        return s;
    }

    private void start(Site site,Supplies list){
        Ritual.Check preview=Ritual.preview(p,site);
        check(preview.valid(),"ritual "+preview.issues+" "+preview.highlight);
        check(preview.cost.equals(list.offering),"offering changed");
        Map<String,Integer> after=new HashMap<>();
        list.offering.forEach((key,amount)->after.put(key,p.count(key)-amount));
        EchoMob bystander=null;
        if(site.id().equals("draugr_jarl")){
            bystander=extra("draugr_warrior",preview.spawn);
            Ritual.Check shifted=Ritual.preview(p,site);
            check(shifted.valid()&&!preview.spawn.equals(shifted.spawn),"occupied arrival");
            preview=shifted;
        }
        String message=Ritual.begin(p,site);
        if(bystander!=null){
            remove(bystander);
            check(site.active(),"failed to choose a free landing");
            System.out.println("ECHO_CAMPAIGN_ARRIVAL_PASS");
        }
        token=site.get("active");
        check(site.active(),"spawn at "+preview.spawn+" failed: "+message);
        check(Ritual.begin(p,site).equals(Ritual.locked(p)),"second summon accepted");
        after.forEach((key,n)->check(n>=0&&p.count(key)==n,"charge for "+key));
        if(!site.scheme().tool.isEmpty())check(p.wear(p.selected())==1,"tool wear");
    }

    private void step(){
        advance();
        p.hp(20);
        tickMob();
        ticks++;
    }
    private void awaitPhase(int phase){
        for(int i=0;i<450&&mob.getHealth()>0;i++){
            step();
            if(mob.battle.phase()==phase&&!mob.battle.transitioning()){phases++;return;}
        }
        throw new AssertionError(current+" did not enter phase "+phase+" at "+mob.healthRatio());
    }
    private void oneAttack(){
        for(int i=0;i<450;i++){
            step();
            Cue c=mob.battle.cue();
            if(c!=null&&c.action<Cue.PHASE&&mob.battle.clock()>=0){beats++;return;}
        }
        throw new AssertionError(current+" no attack in phase "+mob.battle.phase());
    }
    /** Apply controlled native melee wounds. Respect defences, invulnerability frames and the
     * damage floor, which would otherwise mask an impossible phase or an unearned victory. */
    private void lowerTo(double ratio){
        for(int i=0;i<500;i++){
            if(!mob.battle.guarding()&&i%12==0){
                double left=(mob.healthRatio()-ratio)*mob.life.fight.health();
                float amount=ratio<=0?10000f:(float)Math.max(.5,Math.min(left,mob.life.fight.health()*.055));
                hit(amount);
            }
            if(mob.healthRatio()<=ratio+.00001||mob.life.fight.record.has("fading"))return;
            step();
        }
        throw new AssertionError(current+" HP stuck at "+mob.healthRatio()+" expected "+ratio);
    }

    /** A late join must rescale the existing fight and keep the wound.
     * Exercise both game event buses, including the denied click after logout. */
    private void joinMedic(){
        Encounter e=mob.life.fight;
        lowerTo(.85);
        double wounded=mob.healthRatio(),solo=e.health();
        check(wounded>.8&&wounded<.9&&e.people()==1,"solo damage");
        move(ALTAR.offset(-1,2));
        medic=invite(ALTAR.offset(1,2));
        check(medic.eligible()&&!medic.id().equals(p.id()),"second player");
        check(medic.give(Aid.ITEM,3,"")==3&&medic.hand().equals(Aid.ITEM),"bandages");
        for(int i=0;i<12;i++)step();
        check(e.accepts(medic.id())&&Encounter.forPlayer(medic)==e&&e.people()==2,"late join");
        check(Math.abs(mob.healthRatio()-wounded)<.00001&&Math.abs(mob.life.displayMax()-solo*1.5)<.001,
            "rescaled HP "+mob.healthRatio()+" of "+mob.life.displayMax());
        move(ALTAR.offset(-1,2));
        p.hp(12);
        bandage(medic);
        check(p.hp()==16&&medic.count(Aid.ITEM)==2&&!e.qualified(medic.id()),"first bandage");
        long ready=root.now()+Aid.REST;
        medic.logout();
        for(int i=0;i<5;i++)step();
        move(ALTAR.offset(-1,2));
        p.hp(12);
        bandage(medic);
        check(p.hp()==12&&medic.count(Aid.ITEM)==2&&!e.qualified(medic.id()),"cooldown after logout");
        for(int i=5;i<Aid.REST;i++)step();
        check(root.now()==ready,"bandage timer");
        move(ALTAR.offset(-1,2));
        p.hp(12);
        bandage(medic);
        check(p.hp()==16&&medic.count(Aid.ITEM)==1&&e.qualified(medic.id()),"support credit");
        medic.take(medic.selected(),1);
        check(medic.give("iron_ingot",36*64,"")==36*64,"fill second inventory");
    }
    private void verifyMedic(Site s){
        Profile d=medic.data();
        check(!d.has("encounter")&&d.number("victory.thor")==1,"medic victory");
        for(Map.Entry<String,Integer> item:s.rite().rewards.entrySet()){
            String key=item.getKey();
            check(medic.count(key)==0&&d.pending(key)==item.getValue(),"queued reward "+key);
            check(d.claim(p,key)==0&&d.claim(medic,key)==0,"wrong owner or no room "+key);
        }
        // Free one slot. Leave the seal queued to check the disk round-trip.
        String first="mjolnir_shard";
        medic.take(0,64);
        check(d.claim(medic,first)==1&&medic.count(first)==1&&d.claim(medic,first)==0,"partial claim");
        check(d.claim(medic,"thor_seal")==0&&d.pending("thor_seal")==1,"pending seal");
        root.archive().global(RECEIPT).set("medic",medic.id().toString());
        System.out.println("ECHO_CAMPAIGN_PARTY_PASS late join, bandages and full inventory");
        releaseMedic();
    }
    private void releaseMedic(){
        if(medic!=null){
            medic.logout();
            dismiss(medic);
            medic=null;
        }
    }

    private void gather(){
        float aim=gatheringAim();
        double direct=Math.toDegrees(Math.atan2(mob.x()-p.x(),p.z()-mob.z()));
        check(Float.isFinite(aim)&&Math.abs(Math.IEEEremainder(aim-direct,360))<.1,"summoner bearing");
        for(int i=0;i<=Encounter.WARMUP;i++){
            if(i>0)step();
            int report=gatheringReport();
            check(BattleReport.linked(report)&&BattleReport.warmup(report)==(Encounter.WARMUP-i+19)/20,
                  "gathering report at "+i);
            check(gatheringTime()==i&&gatheringAim()==aim,"entrance clock or bearing at "+i);
            check(!mob.battle.busy(),"attack during gathering");
            if(i==1){
                check(mob.life.fight!=null&&mob.life.fight.accepts(p.id()),"player not admitted");
                hit(10000);
                check(mob.healthRatio()>.9999,"damage during gathering");
            }
        }
    }

    private void fight(Site site){
        locate(site.get("active"));
        check(mob!=null&&mob.kind==site.rite().kind,"server entity");
        int last=mob.kind.phase(0);
        gather();
        awaitPhase(1);
        for(int phase=1;phase<=last;phase++){
            oneAttack();
            if(phase==1&&current.equals("thor"))joinMedic();
            if(phase==last)break;
            double target=mob.kind.threshold(phase+1)/100.0-.005;
            lowerTo(target);
            awaitPhase(phase+1);
        }
        lowerTo(0);
        check(!site.active(),"trial has not finished");
        if(medic!=null)verifyMedic(site);
    }

    private void verify(Site site){
        check(root.archive().existing("fight."+token)==null,"battle still reserved");
        check(site.number("clears")==1&&site.time("ready")>p.now(),"victory and cooldown");
        check(p.data().number("victory."+current)==1,"single player credit");
        for(Map.Entry<String,Integer> item:site.rite().rewards.entrySet()){
            String key=item.getKey();
            check(p.count(key)==item.getValue()&&p.data().pending(key)==0,"personal reward "+key);
            check(p.data().claim(p,key)==0,"repeated payment "+key);
        }
        wins++;
    }

    final Site openThor(){
        current="thor";
        terrain();
        p.login();
        Blueprint b=Blueprint.get(current);
        Supplies list=new Supplies(b,0);
        supply(list);
        Site s=prepare(b);
        start(s,list);
        locate(token);
        check(mob!=null&&mob.kind==s.rite().kind,"no ritual actor");
        return s;
    }

    final void completeThor(Site s){
        current="thor";
        token=s.get("active");
        lowerTo(0);
        verify(s);
        cleanEntities();
    }

    final void run(){
        current="setup";
        check(p.eligible()&&root.dimension()==0,"survival overworld");
        check(root.player(p.id())!=null,"missing test player");
        terrain();
        p.login();
        try{
            buildings();
            new DistrictCheck(this).flat();
            new RelicCheck(this).run();
            exercises();
            for(Rite rite:Content.RITES.values()){
                current=rite.kind.id;
                Blueprint b=Blueprint.get(current);
                Supplies list=new Supplies(b,0);
                supply(list);
                Site site=prepare(b);
                start(site,list);
                if(rite.finale())finalBoss(site);
                else fight(site);
                verify(site);
                cleanEntities();
                clearSite();
            }
            check(wins==41&&p.data().has("heavens")&&phases==89&&beats==89,"full journey");
            root.archive().global(RECEIPT).set("player",p.id().toString());
            System.out.println("ECHO_CAMPAIGN_PASS "+wins+" encounters, "+crafted+" crafts, "+phases+
                " phases, "+beats+" attacks, "+ticks+" simulated ticks");
        }finally{
            releaseMedic();
            cleanEntities();
            clearSite();
        }
    }

    /** Read this from a fresh disk-backed ledger, never the running campaign's archive. */
    static void restored(Archive archive){
        Row receipt=archive.existing(RECEIPT);
        if(receipt==null)throw new AssertionError("Campaign receipt missing");
        Profile saved=archive.profile(UUID.fromString(receipt.get("player")));
        Profile healer=archive.profile(UUID.fromString(receipt.get("medic")));
        if(healer==saved||healer.number("victory.thor")!=1||healer.pending("mjolnir_shard")!=0||
           healer.pending("thor_seal")!=1||healer.has("encounter")||healer.has("heavens"))
            throw new AssertionError("Medic record or partially claimed loot changed after save");
        int wins=0;
        for(Rite rite:Content.RITES.values()){
            String id=rite.kind.id;
            if(!saved.known(id)||!saved.seen(id)||saved.number("victory."+id)!=1)
                throw new AssertionError("Campaign victory missing or counted twice: "+id);
            for(String reward:rite.rewards.keySet())if(saved.pending(reward)!=0)
                throw new AssertionError("Campaign reward paid twice: "+reward);
            wins++;
        }
        if(wins!=41||!saved.has("heavens")||!saved.has("rift")||saved.has("encounter")||
                saved.has("passage")||saved.has("hall")||saved.has("return")||saved.has("leaving"))
            throw new AssertionError("Incomplete campaign or stale travel data");
        for(int i=0;i<Observatory.COUNT;i++)if(Passages.hall(archive,i)!=null)
            throw new AssertionError("Hall "+i+" not released");
        if(archive.site(ALTAR)!=null)throw new AssertionError("Obsolete altar still active");
        System.out.println("ECHO_CAMPAIGN_RELOAD_PASS "+wins+" victories, crown, payouts and travel state");
    }

    abstract void switchLevel(Transit destination,Point pad);

    private void finalBoss(Site s){
        int index=s.number("arena")-1;
        Point c=Observatory.origin(index);
        Transit rift=root.other(1,true);
        load(rift,c);
        Row hall=Passages.hall(root.archive(),index);
        check(hall!=null,"missing Interworld reservation");
        for(int i=0;i<800&&!hall.has("open")&&!hall.has("closed");i++){
            advance();Passages.end(root);
        }
        check(hall.has("open")&&Passages.safe(rift,Observatory.pad(c)),"gate failed to open");

        // A Forge FakePlayer has no real network endpoint and cannot change dimension.
        // Simulate arrival with the same player identity and travel receipt, then use
        // the actual entrance, encounter, pylon, reward and departure handlers.
        Profile d=p.data();
        d.set("passage",hall.get("key"));d.set("hall",index+1);d.set("return",s.pos.toString());
        switchLevel(rift,Observatory.pad(c));
        check(p.data()==d&&p.world().dimension()==1,"travel data");
        move(c.offset(0,3));
        String message=Passages.start(p,hall);
        check(hall.has("battle"),"heart: "+message);
        locate(s.get("active"));
        check(mob!=null&&mob.kind==s.rite().kind,"final spawn");
        gather();
        awaitPhase(1);
        oneAttack();
        lowerTo(.74);
        awaitPhase(2);
        oneAttack();
        for(String type:new String[]{Retinue.GUARD,Retinue.LEECH}){
            int n=mob.children(type).size();
            check(n>0&&n<=2,"missing or excess "+type+" in the Interworld");
        }
        // The entire overkill hit must stop at 45% until all five pylons are lit.
        for(int i=0;i<240&&mob.healthRatio()>.45001;i++){
            if(!mob.battle.guarding()&&i%12==0)hit(10000);
            step();
        }
        check(Math.abs(mob.healthRatio()-.45)<.00001,"ward failed at "+mob.healthRatio());
        for(int slot=0;slot<5;slot++){
            Point post=Observatory.pillar(c,slot);
            Point stand=post.offset(0,post.z<c.z?1:-1);
            for(int i=0;i<=32;i++){
                move(stand);
                if(i%4==0)check(Journal.block(p,post),"pylon interaction "+slot);
                step();
            }
            check(rift.mode(post)==slot+1,"unlit pylon "+slot);
        }
        move(c.offset(0,3));
        awaitPhase(3);
        oneAttack();
        lowerTo(.145);
        awaitPhase(4);
        oneAttack();
        check(mob.children(Retinue.GUARD).isEmpty()&&mob.children(Retinue.LEECH).isEmpty(),"late reinforcements");
        lowerTo(0);
        check(mob.life.fight.record.has("fading")&&s.active(),"missing dissolution");
        for(int i=0;i<Finale.DISSOLVE&&s.active();i++)step();
        check(!s.active()&&hall.has("closed"),"final victory");
        for(Map.Entry<String,Integer> item:s.rite().rewards.entrySet())
            check(p.count(item.getKey())==item.getValue(),"Interworld reward "+item.getKey());
        move(Observatory.pad(c));
        check(Journal.block(p,Observatory.gate(c))&&d.has("leaving"),"return gate");
        Point home=Passages.beside(root,ALTAR);
        check(home!=null&&Passages.safe(root,home),"unsafe return");
        cleanEntities();
        switchLevel(root,home);
        Passages.clear(d);
        for(int i=0;i<11;i++){advance();Passages.end(root);}
        check(Passages.hall(root.archive(),index)==null,"no arena release");
    }
}
