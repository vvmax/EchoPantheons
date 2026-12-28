package dev.echopantheons;

import dev.echopantheons.Roster.Kind;
import static dev.echopantheons.CampaignCheck.ALTAR;

/** Spawn each move separately, including the ones a short campaign fight
 * may skip. Only the choice of action and target are scripted. No clients or
 * packet transport here: read native tracked values as a late observer would. */
final class MoveCheck {
    private final CampaignCheck run;
    private String label,previous;
    private int frames,changes,snapshots,longest,wounds,damaging,walls,piercing,helpers;
    MoveCheck(CampaignCheck run){this.run=run;}

    private void check(boolean ok,String message){
        if(!ok)throw new AssertionError(label+" at "+run.mob.battle.clock()+": "+message);
    }

    void watch(int action,int start,String data){
        EchoMob m=run.mob;
        Battle b=m.battle;
        Cue cue=b.cue();
        if(cue==null){
            check(action==0&&data.isEmpty(),"retired cue still visible");
            return;
        }
        check(action==cue.action,"wrong action");
        check(data.equals(cue.encode()),"stale pattern");
        Cue copy=Cue.decode(m.kind,data);
        check(copy!=null&&data.equals(copy.encode()),"invalid pattern");
        check(new Traces.Frame(1,copy,start,data).time((int)run.root.now())==b.clock(),"client clock");
        frames++;
        if(!data.equals(previous)){
            if(Boolean.getBoolean("echopantheons.moveLog"))System.out.println("MOVELOG "+label+" t="+b.clock()+" data="+data);
            previous=data;changes++;
            longest=Math.max(longest,data.length());
        }
    }

    private void snapshot(){
        EchoMob m=run.mob,copy=run.snapshot();
        check(copy.kind==m.kind&&copy.uid().equals(m.uid()),"wrong entity");
        check(Math.abs(copy.healthRatio()-m.healthRatio())<.0001,"health changed on reload");
        check(Math.abs(copy.x()-m.x())+Math.abs(copy.y()-m.y())+Math.abs(copy.z()-m.z())<.001,"position");
        Battle expected=new Battle(m.kind);
        expected.load(m.battle.save(),-1,0);
        check(expected.sequence()==m.battle.sequence()&&expected.phase()==m.battle.phase(),"checkpoint rejected");
        check(expected.save().equals(copy.battle.save()),"native checkpoint lost");
        check(!copy.battle.active()&&!copy.battle.checking(),"strike during load");
        if(copy.battle.busy())check(copy.battle.clock()<=-20,"unsafe restart");
        snapshots++;
    }

    private void screen(boolean glass){
        for(int y=0;y<5;y++)check(run.root.place(ALTAR.plus(0,y,1),glass?"glass":"air",0),"wall");
    }

    private void exercise(Kind k,int action,int phase,int variant){
        String shape=Cue.resolve(k,action,phase).shape;
        boolean direct=shape.equals("line")||shape.equals("cone")||shape.equals("bolt")||shape.equals("hammer");
        trial(k,action,phase,variant,direct,false);
        boolean pierces=shape.equals("pierce")||shape.equals("lance");
        if(direct||pierces)trial(k,action,phase,variant,direct,true);
    }
    private void trial(Kind k,int action,int phase,int variant,boolean direct,boolean wall){
        label=k.id+" #"+action+" phase "+phase+(wall?" behind glass":"");
        run.p.logout();
        run.targetTick(true);
        run.p.hp(20);
        run.move(ALTAR.offset(0,direct&&Cue.resolve(k,action,phase).reach<4?2:4));
        run.footing(true);
        run.mob=run.extra(k.id,ALTAR);
        EchoMob m=run.mob;
        Battle b=m.battle;
        b.restore(variant,phase>=3&&k.rank.equals("final")?31:0);
        b.start(m,action,phase,run.p.x(),run.p.z());
        b.publish(m);
        previous="";
        Cue cue=b.cue();
        int wind=cue.wind,duration=cue.duration;
        int active=0,steps=0,hits=0;
        float damage=0;
        while(b.busy()){
            check(m.standing()&&Double.isFinite(m.x()+m.y()+m.z()),"lost entity");
            check(++steps<=wind+duration,"stuck");
            run.transmission(this);
            if(b.clock()==-1||b.clock()==0||b.clock()==duration/2)snapshot();
            if(b.active())active++;
            if(b.clock()==0)helpers(m,cue);
            if(wall&&b.clock()==-1)screen(true);
            run.advance();
            run.p.hp(20);
            run.targetTick(false);
            run.tickMob();
            float loss=20-run.p.hp();
            if(loss>0){
                check(steps>=wind,"damage before warning expired");
                hits++;wounds++;damage+=loss;
            }
        }
        run.transmission(this);
        check(steps>=wind&&(action==Cue.PHASE||active>0),"missing strike");
        check(run.p.eligible(),"test target lost");
        if(hits>0)damaging++;
        if(wall){
            if(cue.has(Cue.PIERCING)){
                check(hits>0,"magic spear blocked by glass");
                piercing++;
            }else{
                check(hits==0,"hits behind late wall "+hits);
                walls++;
            }
            screen(false);
        }else if(direct)check(hits>0,"clear shot missed at "+run.p.pos());
        if(!wall&&action==Cue.MELEE){
            double amount=cue.move.damage*run.root.rules().damage(k,run.root.difficulty());
            check(hits==1&&Math.abs(damage-amount)<.001,"basic strike "+hits+" for "+damage+", expected "+amount);
        }
        if(!wall&&k.id.equals("thor")&&action==1)check(hits==2,"hammer contacts "+hits);
        if(k.id.equals("upyr"))check(hits==1&&cue.gone(0),"no bite");
        if(action==Cue.PHASE){
            check(hits==0,"phase change damage");
            if(k.id.equals("draugr_jarl"))count(m,"draugr_warrior",1);
        }
        run.cleanEntities();
        run.mob=null;
    }

    private void count(EchoMob m,String id,int n){
        int actual=m.children(id).size();
        check(actual==n,"expected "+n+" "+id+", got "+actual);
        helpers+=n;
    }
    private void helpers(EchoMob m,Cue c){
        switch(c.move.shape){
            case "call":
                count(m,c.move.effect,c.kind.id.equals("hel")&&c.phase>1?3:(int)c.move.reach);break;
            case "mirror":count(m,"loki",c.phase==1?3:4);break;
            case "grove":if(c.kind.id.equals("leshy"))count(m,"leshy",3);break;
            case "phalanx":
                check(c.broken==0,"phalanx did not form");
                count(m,"spartoi_warrior",3);
                for(Battle.Fighter child:m.children("spartoi_warrior"))
                    check((((EchoMob)child).battle.state()&Greek.RANK)!=0,"missing file assignment");
                break;
            case "drums":
                count(m,"hitodama",2);
                check(c.broken==0,"missing drum spirit");
                break;
            case "night":count(m,"sand_wraith",2);break;
            default:break;
        }
    }

    /** Load a live throwing boss twice. The second snapshot is in the
     * repeated warning, after the outward hit was already recorded. */
    private void reloadHammer(){
        label="thor / hammer return";
        run.p.logout();
        run.targetTick(true);
        run.move(ALTAR.offset(0,5));
        run.footing(true);
        run.mob=run.extra("thor",ALTAR);
        Battle b=run.mob.battle;
        b.start(run.mob,1,1,run.p.x(),run.p.z());
        b.publish(run.mob);
        int hits=0,reloads=0,warnings=0;
        for(int i=0;i<180&&b.busy();i++){
            run.advance();
            run.p.hp(20);
            run.targetTick(false);
            run.tickMob();
            run.transmission(this);
            if(run.p.hp()<20){
                check(b.active()&&hits<2,"unannounced hammer damage");
                check(b.cue().returning(b.clock())==(hits==1),"repeated leg");
                hits++;
            }
            if(reloads>0&&b.busy()&&b.clock()<0)warnings++;
            if(reloads==0&&hits==1||reloads==1&&warnings==9){
                EchoMob saved=run.snapshot();
                run.remove(run.mob);
                run.mob=saved;
                check(run.attach(saved),"rejoining level");
                b=saved.battle;
                check(b.busy()&&!b.checking()&&b.cue().resume>0,"checkpoint");
                reloads++;
            }
        }
        check(!b.busy()&&hits==2&&warnings==29&&reloads==2,"return after reloading");
        run.cleanEntities();run.mob=null;
    }

    private EchoMob restoreActor(EchoMob m){
        run.mob=m;
        int identity=m.identity();
        int flags=m.battle.state();
        EchoMob copy=run.snapshot();
        run.remove(m);
        check(run.attach(copy),"failed to restore actor");
        run.mob=copy;
        check(copy.identity()==identity&&copy.battle.state()==flags,"identity or disguise lost");
        return copy;
    }

    private void tickActor(EchoMob actor){
        run.mob=actor;
        run.tickMob();
        check(actor.standing(),"unexpected death");
    }

    private void swap(int phase,int mode){
        label="loki / phase "+phase+" scenario "+mode;
        // First bring up real assistants. Each uses its own native save
        // fields for its summoner, appearance, current order and TTL.
        run.p.logout();
        run.targetTick(true);
        run.p.hp(20);
        run.move(ALTAR.offset(0,4));
        run.footing(true);
        EchoMob boss=run.mob=run.extra("loki",ALTAR);
        Battle b=boss.battle;
        b.start(boss,1,phase,run.p.x(),run.p.z());
        b.publish(boss);
        for(int i=0;b.busy();i++){
            check(i<80,"mirrors failed to settle");
            run.advance();
            tickActor(boss);
        }
        int total=phase==1?3:4;
        check(boss.children("loki").size()==total,"mirror count");
        double x=boss.x(),z=boss.z();
        run.move(ALTAR.offset(1,0));
        b.start(boss,3,phase,run.p.x(),run.p.z());
        b.publish(boss);
        Cue c=b.cue();
        EchoMob chosen=null;
        for(Battle.Fighter f:boss.children("loki"))if(c.special==f.identity())chosen=(EchoMob)f;
        check(c.marks==1&&chosen!=null,"missing target");
        double a=chosen.x(),d=chosen.z();
        check(Math.hypot(a-x,d-z)>3,"copy too close");
        // A rune standing between the actors must still stop walking
        // and dashing, without cancelling the magical exchange.
        Point pillar=new Point((int)Math.floor((x+a)*.5),ALTAR.y,(int)Math.floor((z+d)*.5));
        if(mode==3){
            for(int i=0;i<3;i++)check(run.root.place(pillar.plus(0,i,0),"stone",0),"pillar");
            check(!boss.move(a,chosen.y(),d)&&boss.canBlink(a,chosen.y(),d),"not a real obstruction");
        }
        int hits=0,steps=0,reloads=0,warnings=0;
        while(b.busy()){
            check(++steps<135,"stalled exchange");
            if(mode==1&&(reloads==0&&b.clock()==-3||reloads==1&&b.clock()==4)){
                chosen=restoreActor(chosen);
                boss=restoreActor(boss);
                b=boss.battle;c=b.cue();
                check(b.busy()&&b.clock()<=-20&&c.marks==1&&c.special==chosen.identity(),"lost marker");
                check(boss.children("loki").size()==total,"lost ownership");
                reloads++;
            }
            if(mode==2&&b.clock()==-6||mode==4&&b.clock()==6){
                run.mob=chosen;
                run.hit(1);
                run.mob=boss;
                check(!chosen.standing()&&boss.children("loki").size()==total-1,"did not shatter");
                check((c.broken!=0)==(mode==2),"wrong cancellation time");
                run.transmission(this);
            }
            run.advance();
            run.p.hp(20);run.targetTick(false);
            if(phase==2&&chosen.standing())tickActor(chosen);
            tickActor(boss);
            run.transmission(this);
            int t=b.clock();
            if(b.busy()&&t<0&&reloads>0)warnings++;
            if(run.p.hp()<20){
                check(t==16&&hits==0&&mode!=2,"early, repeated or cancelled blast");
                hits++;
            }
            if(phase==1&&chosen.standing())tickActor(chosen);
            run.mob=boss;
            if(!b.busy())break;
            if(t<0&&reloads<2||mode==2){
                check(Math.hypot(boss.x()-x,boss.z()-z)<.1,"boss moved before release");
                if(chosen.standing())check(Math.hypot(chosen.x()-a,chosen.z()-d)<.1,"copy moved before swap");
            }else{
                check(c.broken==0&&Math.hypot(boss.x()-a,boss.z()-d)<.1,"swap failed");
                if(t==0)check(Math.hypot(chosen.x()-x,chosen.z()-z)<.1,"missing exchange");
            }
        }
        check(mode==2?c.broken!=0&&hits==0:hits==1,"blast count "+hits);
        if(mode==1)check(reloads==2&&warnings==40,"wrong warning duration "+warnings);
        if(mode==3)for(int i=0;i<3;i++)check(run.root.place(pillar.plus(0,i,0),"air",0),"remove pillar");
        run.hit(1);
        check(b.staggered()&&boss.children("loki").isEmpty(),"revealed Loki kept assistants");
        run.cleanEntities();run.mob=null;
    }

    void run(){
        int moves=0,melee=0,changesOfPhase=0,copies=0,variants=0;
        for(Kind k:Roster.ALL.values()){
            for(int i=0;i<k.moves.length;i++){
                int tested=0;
                for(int phase=1;phase<=k.phase(0);phase++)if(k.inPhase(i+1,phase)){
                    exercise(k,i+1,phase,k.rank.equals("final")&&i>=5?i-5:i);
                    tested++;
                }
                run.check(tested>0,"unreachable "+k.id+" / "+(i+1));
                variants+=tested;
                moves++;
            }
            if(k.elite){
                exercise(k,Cue.MELEE,1,0);
                if(k.touch(1)!=k.touch(2))exercise(k,Cue.MELEE,2,0);
                melee++;
                for(int phase=2;phase<=k.phase(0);phase++){
                    exercise(k,Cue.PHASE,phase,0);
                    changesOfPhase++;
                }
            }
            if(k.id.equals("loki")||k.id.equals("leshy")){
                exercise(k,Cue.KNIFE,2,0);
                copies++;
            }
        }
        run.check(moves==165&&variants==308&&melee==41&&changesOfPhase==48&&copies==2,"move coverage");
        run.check(walls==101&&piercing==6,"cover cases");
        reloadHammer();
        for(int phase=1;phase<=2;phase++)for(int scenario=0;scenario<5;scenario++)swap(phase,scenario);
        run.p.hp(20);
        run.p.logout();
        System.out.println("ECHO_CAMPAIGN_MOVES_PASS "+moves+" moves in "+variants+" phase variants, "+melee+" melee, "+changesOfPhase+
            " transitions, "+copies+" extra attacks, "+frames+" tracked frames, "+changes+" patterns, "+
            longest+" max chars, "+snapshots+" native snapshots, "+wounds+" hits from "+damaging+" actions, "+
            walls+" blocked, "+piercing+" piercing, "+helpers+" helpers, double reload in flight, 10 native swaps");
    }
}
