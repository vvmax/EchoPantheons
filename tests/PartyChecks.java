package dev.echopantheons;

import dev.echopantheons.Archive.Site;
import dev.echopantheons.Encounter.State;
import java.util.*;
import static dev.echopantheons.SandboxWorld.*;

public final class PartyChecks {
    static Guest member(EncounterChecks t){
        Guest p=t.world.guest();
        if(t.s.rite().has("oath"))Ritual.swear(p,t.s,t.s.number("oath")-1);
        return p;
    }
    static void book(Guest p,boolean earned){
        for(Language language:Language.values()){
            p.language=language;
            Journal.open(p);
            JournalChecks.render(p.page);
            JournalChecks.find(p.page,language.tr("мой вклад","my contribution"));
            Journal.open(p,"combat",null);
            JournalChecks.render(p.page);
            LanguageChecks.validate(p.page,language);
            String label=earned?language.tr("Вклад засчитан","Contribution met"):language.tr("Лечение ","Healing ");
            boolean present=false;
            for(Page.Row r:p.page.rows)present|=r.text.contains(label);
            check(present,"missing contribution "+label);
        }
    }
    static void battle(Content.Rite rite){
        String id=rite.kind.id;
        EncounterChecks t=new EncounterChecks(id);
        SandboxWorld w=t.world;
        Guest p=t.p,early=member(t);
        early.position=CENTER.offset(2,1);
        early.language=Language.EN;
        p.language=Language.RU;
        Guest observer=member(t),builder=member(t);
        observer.observer=true;builder.creative=true;
        for(int i=0;i<37;i++)check(t.step()==State.PREPARING,id+" opening");
        Encounter e=t.life.fight;
        double scale=rite.mini()?.35:.5;
        check(e.people()==2&&e.health()==rite.kind.hp*(1+scale),id+" second member");
        check(!e.accepts(observer.id())&&!e.accepts(builder.id()),id+" observer");
        for(Guest member:new Guest[]{early,p}){
            String expected=e.summary(member.lang());
            String totals=expected.substring(expected.indexOf(" • "));
            check(member.inbox.stream().filter(line->line.contains(totals)).count()==1,id+" stale party size "+member.inbox);
        }
        t.hit(p,1000);check(t.hp==t.max,id+" damage during warning");
        t.life.saved();
        w.archive.read(w.archive.snapshot());
        t.s=w.archive.site(CENTER);
        check(!e.living(),id+" stale receipt");
        for(int i=37;i<100;i++)check(t.step()==State.PREPARING,id+" restored countdown");
        check(t.step()==State.READY,id+" ready");
        e=t.life.fight;
        t.hit(p,(float)(e.health()*.25));
        check(Math.abs(t.hp/t.max-.75)<1.e-5,id+" first strike");
        Guest late=member(t);
        t.hit(late,0);
        check(e.people()==3&&Math.abs(t.hp/t.max-.75)<1.e-5,id+" late entry");
        Guest fourth=member(t);
        Encounter book=Encounter.resume(w,t.life.token);
        check(book.join(fourth)&&e.accepts(fourth.id()),id+" split roster");
        check(book.join(fourth)&&book.people()==4,id+" duplicate player");
        t.step();
        check(Math.abs(t.hp/t.max-.75)<1.e-5&&Math.abs(t.life.displayMax()-rite.kind.hp*(1+3*scale))<.001,id+" lost fraction");
        if(id.equals("tyr")){
            Guest outsider=w.guest();
            t.hit(outsider,500);
            check(!e.accepts(outsider.id())&&t.hp>0,"oath bypass");
        }
        check(e.step(w,t.x()+e.radius()+1,t.y(),t.z())==State.RETURN,id+" leash");
        late.position=CENTER.offset(e.radius()+1,0);
        check(!t.life.target(late.id(),late.x(),late.y(),late.z()),id+" reached outside");
        float hp=t.hp;t.hit(late,8000);
        check(t.hp==hp,id+" hit from outside");
        late.position=CENTER.offset(1,2);
        t.hit(late,rite.kind.hp*.02f);
        e.objective(early.id());
        early.dead=true;Encounter.onDeath(early);
        w.players.remove(early);
        e.block(fourth.id(),10);
        w.players.remove(fourth);  // Left alive, no death grace.
        for(int i=0;i<16;i++)t.step();
        check(e.group()==4,id+" lost scaling");
        for(int i=0;i<36;i++){late.items[i]="stone";late.counts[i]=64;}
        t.life.saved();w.archive.read(w.archive.snapshot());
        t.s=w.archive.site(CENTER);t.step();
        check(!e.finish(w,true),id+" stale instance paid");
        t.hit(p,100000);
        check(!t.s.active()&&t.s.number("clears")==1,id+" closed");
        check(!t.life.fight.finish(w,true),id+" repeated win");
        check(!fourth.data().defeated(id)&&!observer.data().defeated(id)&&!builder.data().defeated(id),id+" ineligible");
        for(Guest winner:new Guest[]{early,late}){
            check(winner.data().number("victory."+id)==1,id+" earned");
            winner.dead=false;
            if(winner==early)w.players.add(winner);
            else for(int i=0;i<36;i++)winner.take(i,64);
            for(Map.Entry<String,Integer> reward:rite.rewards.entrySet()){
                String item=reward.getKey();
                check(winner.data().pending(item)==reward.getValue(),id+" reserved "+item);
                check(winner.data().claim(winner,item)==reward.getValue()&&winner.data().claim(winner,item)==0,id+" once "+item);
            }
        }
        check(w.archive.existing("fight."+t.life.token)==null&&!p.data().has("encounter"),id+" lingering receipt");
    }
    static void rematch(String id){
        EncounterChecks t=new EncounterChecks(id);
        SandboxWorld w=t.world;
        t.warm();t.hit(t.p,100000);
        check(t.s.number("clears")==1&&t.p.data().defeated(id),id+" first kill");
        check(t.s.time("ready")==w.now+t.s.rite().cooldown(),id+" next call");
        String old=t.life.token;
        t.s=RitualChecks.repeat(w,t.p,t.s,old);
        String current=t.s.get("active");
        check(t.step()==State.CLOSED&&t.s.active()&&Encounter.resume(w,old)==null,id+" stale actor reopened trial");
        Encounter second=Encounter.resume(w,current);
        for(int i=0;i<Encounter.WARMUP;i++)check(second.step(w,t.x(),t.y(),t.z())==State.PREPARING,id+" fresh circle");
        check(second.accepts(t.p.id())&&!second.qualified(t.p.id()),id+" old credit");
        second.block(t.p.id(),6);
        Guest player=t.p;
        player.logout();w.players.remove(player);
        for(int i=0;i<30;i++){
            w.now++;
            check(second.step(w,t.x(),t.y(),t.z())==State.READY,id+" absent");
        }
        second.persist();w.archive.read(w.archive.snapshot());
        // A new connection has a different native object and the same UUID.
        Guest returned=new Guest(w){public UUID id(){return player.id();}};
        w.players.add(returned);returned.login();
        Encounter saved=Encounter.forPlayer(returned);
        check(saved!=null&&saved!=second&&saved.token.equals(current),id+" lost active battle");
        check(saved.join(returned)&&saved.people()==1&&!saved.qualified(player.id()),id+" duplicated participant");
        saved.block(returned.id(),4);
        check(saved.qualified(returned.id())&&saved.finish(w,true),id+" lost partial contribution");
        check(returned.data().number("victory."+id)==2&&w.archive.site(CENTER).number("clears")==2,id+" second win");
        for(Map.Entry<String,Integer> reward:t.s.rite().rewards.entrySet())
            check(returned.count(reward.getKey())==reward.getValue()&&returned.data().pending(reward.getKey())==0,id+" second loot");
        check(!second.finish(w,true)&&!saved.finish(w,true),id+" paid twice");
    }
    static void cancellations(String id){
        EncounterChecks t=new EncounterChecks(id);t.warm();t.hit(t.p,6);
        t.world.level=0;
        check(t.step()==State.CLOSED&&!t.s.active()&&!t.p.data().defeated(id),id+" peaceful");
        t=new EncounterChecks(id);
        t.warm();t.hit(t.p,8);t.world.players.clear();
        for(int i=0;i<580;i++)t.step();
        t.life.saved();t.world.archive.read(t.world.archive.snapshot());
        t.s=t.world.archive.site(CENTER);
        t.world.now+=48000;
        for(int i=0;i<560;i++)t.step();
        check(t.s.active(),id+" simulated unloaded battle");
        for(int i=0;i<100;i++)t.step();
        check(!t.s.active()&&!t.p.data().defeated(id)&&!t.life.prizes(t.kind),id+" abandoned");
    }
    static void support(){
        EncounterChecks t=new EncounterChecks("thor");
        SandboxWorld w=t.world;
        Guest ally=t.p,medic=member(t),other=member(t);
        Guest modded=new Guest(w){
            @Override public void heal(float n){/* Simulate a cancelled heal. */}
        };
        w.players.add(modded);
        ally.position=modded.position=CENTER.offset(2,1);
        medic.position=other.position=CENTER.offset(2,-1);
        ally.life=modded.life=8;
        medic.give(Aid.ITEM,4,"");medic.hold(Aid.ITEM);medic.crouch=true;
        check(!Aid.apply(medic,ally)&&medic.count(Aid.ITEM)==4,"no bandage before start");
        t.warm();Encounter e=t.life.fight;
        book(medic,false);
        check(!Aid.apply(medic,medic)&&!Aid.apply(medic,modded)&&medic.count(Aid.ITEM)==4,"cancelled heal");
        w.now+=5;
        Point wall=CENTER.plus(2,1,0);
        w.place(wall,"stone",0);
        check(!Aid.apply(medic,ally)&&ally.life==8,"through wall");
        w.place(wall,"air",0);
        w.now+=5;medic.named[medic.selected()]=true;
        check(!Aid.apply(medic,ally),"named strip spent");
        medic.named[medic.selected()]=false;w.now+=5;
        Guest stranger=w.guest();stranger.life=2;stranger.position=ally.position;
        check(!Aid.apply(medic,stranger)&&stranger.life==2,"stranger");
        w.now+=5;ally.life=20;
        check(!Aid.apply(medic,ally)&&medic.count(Aid.ITEM)==4,"full health");
        w.now+=5;ally.life=19;
        check(Aid.apply(medic,ally)&&ally.life==20&&medic.count(Aid.ITEM)==3,"partial recovery");
        check(!e.qualified(medic.id()),"overheal qualified");
        check(!Aid.apply(medic,other),"duplicate interaction");
        other.hold(Aid.ITEM);other.crouch=true;ally.life=7;
        check(!Aid.apply(other,ally)&&other.count(Aid.ITEM)==1,"patient limit");
        w.archive.read(w.archive.snapshot());
        e=Encounter.forPlayer(medic);
        check(e!=null&&e.progress(medic.id(),Language.EN).contains("Healing 1/8 HP"),"overheal counted");
        w.now+=Aid.REST-1;
        check(!Aid.apply(medic,ally),"reconnected too soon");
        w.now+=5;
        check(Aid.apply(medic,ally)&&ally.life==11&&!e.qualified(medic.id()),"5 HP contributed");
        w.now+=Aid.REST;ally.life=17;
        check(Aid.apply(medic,ally)&&ally.life==20&&e.qualified(medic.id()),"8 HP contributed");
        book(medic,true);
        t.step();t.hit(ally,5000);
        check(medic.count("thor_seal")==1&&other.count("thor_seal")==0,"support prize");
    }

    static void helpers(){
        EncounterChecks t=new EncounterChecks("hel");t.warm();
        Life add=new Life();add.master=t.life.token;
        Roster.Kind kind=Roster.ALL.get("draugr_warrior");
        Guest other=member(t);
        check(add.tick(t.world,kind,t)==State.READY&&add.accepts(t.p.id())&&!add.accepts(other.id()),"summon admits bystander");
        t.life.fight.join(other);
        check(add.accepts(other.id()),"summon missed new party member");
        other.position=CENTER.offset(64,0);
        check(!add.target(other.id(),other.x(),other.y(),other.z()),"summon targeting a retreat");
        add.finish(t.world,t,other);
        check(!t.life.fight.record.has("m1.adds"),"credit at distance");
        t.life.cancel(t.world);
        check(add.tick(t.world,kind,t)==State.CLOSED,"orphan helper");
    }
    static void copies(String id){
        EncounterChecks t=new EncounterChecks(id);
        t.step();
        check(!t.life.targetable(t.p),"during countdown");
        for(int i=1;i<=100;i++)t.step();
        Guest outsider=member(t);
        Life copy=new Life();copy.master=t.life.token;copy.parent=t.uid();
        check(!copy.shatter(t.world,t.kind,t,null,5),"environment removed copy");
        check(!copy.shatter(t.world,t.kind,t,outsider,9),"outsider removed copy");
        check(!t.life.targetable(outsider)&&!copy.targetable(outsider),"outsider could bind");
        check(!t.life.shatter(t.world,t.kind,t,t.p,5),"copy flag on original");
        check(!copy.shatter(t.world,t.kind,t,t.p,0),"zero hit");
        t.p.position=CENTER.offset(t.life.fight.radius()+1,0);
        check(!t.life.targetable(t.p)&&!copy.shatter(t.world,t.kind,t,t.p,7),"from outside");
        t.p.position=CENTER.offset(2,0);
        check(t.life.targetable(t.p)&&copy.shatter(t.world,t.kind,t,t.p,7),"eligible strike");
        check(!copy.shatter(t.world,t.kind,t,t.p,7)&&!copy.prizes(t.kind),"copy paid twice");
        check(!t.life.fight.qualified(t.p.id()),"one copy enough");
        Life other=new Life();other.master=t.life.token;other.parent=t.uid();
        check(other.shatter(t.world,t.kind,t,t.p,2),"second strike");
        check(t.life.fight.qualified(t.p.id())&&t.s.active()&&!t.p.data().defeated(id),"helper credit");
        t.life.fight.record.flag("dismissed",true);
        check(t.life.targetable(t.p),"dismissed helpers also disabled owner");
        t.life.cancel(t.world);
        check(!t.life.targetable(t.p)&&!t.p.data().defeated(id),"after encounter");
    }
    static void finalParty(){
        FinaleChecks.Trial t=FinaleChecks.create();
        Guest late=t.root.guest();
        Site site=t.fight.altar;
        Passages.enter(late,site);
        check(late.world==t.world,"late passage");
        late.position=t.center.offset(3,2);
        for(int i=0;i<11;i++)t.tick();
        check(t.fight.health()==2250&&t.fight.accepts(late.id()),"final newcomer");
        t.fight.objective(late.id());
        t.hit(160,0);float ratio=t.hp/t.max;
        t.reload();t.tick();
        check(t.fight.accepts(late.id())&&t.fight.qualified(late.id())&&Math.abs(t.hp/t.max-ratio)<1.e-5,"final contribution after load");
        late.dead=true;Encounter.onDeath(late);t.world.players.remove(late);
        t.world.now+=Encounter.DEATH_GRACE+1;
        check(t.fight.finish(t.world,true)&&t.p.data().has("heavens")&&!late.data().has("heavens"),"expired death credit");
    }
    static void neighbourhood(){
        EncounterChecks t=new EncounterChecks("thor");
        Guest rim=t.world.guest(),out=t.world.guest(),corner=t.world.guest();
        rim.position=CENTER.offset(28,0);
        out.position=CENTER.offset(29,0);
        corner.position=CENTER.offset(28,28);
        for(int i=0;i<256;i++)t.world.guest().position=CENTER.offset(200+i,0);
        t.step();
        Encounter fight=t.life.fight;
        check(fight.radius()==28&&fight.accepts(rim.id())&&!fight.accepts(out.id())&&!fight.accepts(corner.id()),"round arena rim");
        check(t.world.nearby(t.x(),t.z(),28).size()==3,"horizontal candidate count");
        out.position=CENTER.offset(0,-28);
        for(int i=0;i<10;i++)t.step();
        check(fight.people()==3&&fight.accepts(out.id()),"stale roster after entry");
        check(t.world.player(out.id())==out,"present player");
        t.world.players.remove(out);
        check(t.world.player(out.id())==null,"departed player");
        Duel f=new Duel("mokosh");
        Cue c=new Cue(f.b.kind,1,1,0,f.x,f.y,f.z,1,0,20);
        c.fixed(-15,0);c.fixed(18,0);c.breakAt(0);
        f.at(21,0);f.p.lx=-1;f.p.lz=0;f.p.state().swung=f.world.now;
        check(Objectives.strike(f,c,0,2,1,1.62)&&c.gone(1),"far node within reach");
        check(!Objectives.strike(f,c,0,2,1,1.62),"removed node");
        check(Objectives.closest(f,c,f.p.x()-1.5,f.p.z())==f.p,"edge of interaction");
        check(Objectives.closest(f,c,f.p.x()-1.51,f.p.z())==null,"outside interaction");
    }
    public static void main(String[] args){
        neighbourhood();
        int count=0;
        for(Content.Rite r:Content.RITES.values())if(!r.finale()){
            battle(r);cancellations(r.kind.id);rematch(r.kind.id);count++;
        }
        check(count==40,"outdoor total");support();helpers();copies("loki");copies("leshy");finalParty();
        System.out.println("Party entry, scaling, saves, cancellation and personal rewards across 41 trials");
    }
}
