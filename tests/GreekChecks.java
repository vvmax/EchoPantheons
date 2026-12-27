package dev.echopantheons;

import static java.lang.Math.*;
import static dev.echopantheons.SandboxWorld.*;
import static dev.echopantheons.EgyptChecks.ritual;

public final class GreekChecks {
    static void phalanx(){
        Duel f=new Duel("ares");Cue c=f.start(3,2);
        f.skip(c.wind);
        check(f.summons.size()==3,"all three files");
        Duel left=f.summons.get(0),center=f.summons.get(1),right=f.summons.get(2);
        check(left.mode==Greek.RANK&&left.b.pause(left),"owned warrior cannot walk away");
        center.release();right.path=false;
        f.skip(2);check(c.gone(1)&&c.gone(2)&&!right.alive&&!c.gone(0),"blocked + dead files");
        f.at(-12,-4);check(left.b.greek.wound(left,f.p,4,1)==8,"flank");
        f.at(-6,-4);f.skip(46);
        check(f.hits==1&&f.last==4&&(left.mode&Greek.POINT)!=0,"individual thrust");
        f.at(-3,0);f.skip(24);
        check(f.hits==1,"dead file has no thrust");
        f.at(-2,-4);f.finish();
        check(f.hits==2,"second phase synchronized thrust");
    }
    static void wisdom(){
        Duel f=new Duel("athena");f.start(2,2);
        for(int i:new int[]{1,1,2,2})f.b.wounded(f,f.p,i);
        check(f.mode==0,"reset streak");
        f.b.wounded(f,f.p,2);check(f.mode==Greek.RANGED,"adapt");
        check(f.b.greek.wound(f,f.p,8,2)==4&&f.b.greek.wound(f,f.p,8,1)==8,"limited adaptation");
        f.b.load(f.b.save(),0,0);
        f.at(-4,0);check(f.b.greek.wound(f,f.p,8,2)==8,"flank");
        f.at(4,0);f.skip(59);check(f.b.greek.wound(f,f.p,8,2)==4,"last protected tick");
        f.next();check(f.b.greek.wound(f,f.p,8,2)==8,"defense expires");
        f=new Duel("athena");f.at(4,0);f.start(1,1);f.finish();
        check(f.hits==1&&abs(f.p.vx)>.12,"wall has thickness");
        f=new Duel("medusa");f.p.lx=-1;f.p.lz=0;
        f.start(1,2);f.finish();check(f.p.state().stone>f.world.now&&f.hits==0,"stone without damage");
        f.next();check(!f.b.busy(),"do not aim a follow-up at petrified player");
        f.skip(18);check(f.b.cue()!=null&&f.b.cue().wind==24,"separate warning");
        f=new Duel("medusa");f.p.lx=-1;f.p.lz=0;f.p.ly=.85;
        f.start(1,1);f.finish();check(f.p.state().gaze==0,"downcast gaze");
    }
    static void ocean(){
        Duel f=new Duel("poseidon");Cue c=f.start(2,1);f.at(5,0);
        f.skip(c.wind+59);check(f.p.vx<-.07&&f.p.vx>=-.08001&&f.hits==0,"bounded pull");
        f.next();check(f.last==6&&f.hits==1,"eddy core");
        f=new Duel("poseidon");f.at(4,0);f.start(1,2);
        f.p.position=f.p.position.plus(0,1,0);f.finish();check(f.hits==0,"above the wave");
        f.next();c=f.b.cue();check(c.move.shape.equals("fault")&&c.wind==20&&c.has(Cue.ECHO),"one fissure");
        check(f.sample(c,0,9,4)!=Zones.HAZARD,"no side fissure");
    }
    static void underworld(){
        Duel f=ritual("hades");f.at(4,0);Cue c=f.start(1,2);
        Point lamp=f.fight.altar.scheme().find("fire",c.special).at(CENTER);
        check(f.world.mode(lamp.x,lamp.y,lamp.z)==0&&f.fight.record.has("dark"),"one lamp out");
        f.skip(c.wind);
        check(Greek.hidden(c,0),"invisible");
        f.p.position=lamp.offset(1,0);
        for(int i=0;i<4;i++){Ritual.touch(f.p,lamp);f.skip(4);}
        check(!c.gone(6),"hold to light");
        Ritual.touch(f.p,lamp);f.next();
        check(c.gone(6)&&c.duration<61&&!f.fight.record.has("dark"),"shorter walk");
        f.skip(4);check(!Greek.hidden(c,f.b.clock()),"revealed");
        f=new Duel("hades");f.at(6,0);c=f.start(1,1);f.skip(c.wind+10);
        f.b.wounded(f,f.p);check(f.b.staggered()&&!f.b.busy(),"blind hit");
        f=new Duel("hades");f.at(6,0);f.start(1,1);f.finish();check(f.hits==1&&f.last==8,"end of trail");
        f=new Duel("hades");f.start(2,1);f.at(4,-4);f.skip(36);
        f.at(4,4);f.skip(16);f.at(4,0);f.finish();check(f.hits==3,"three jaws");
    }
    static void thunder(){
        Duel f=new Duel("zeus");f.at(9,0);
        f.world.place(CENTER.plus(4,1,0),"stone",0);
        Cue c=f.start(1,1);f.finish();check(f.hits==0&&c.u[1]<=4,"pillar blocks lightning");
        f=new Duel("zeus");f.at(10,0);f.start(2,2);f.finish();
        check(f.hits==1&&f.last==9,"eagle pass");f.next();
        c=f.b.cue();check(c.marks==1&&c.wind==20&&c.move.shape.equals("links"),"one link");
        f=new Duel("zeus");f.at(7,0);c=f.start(4,3);
        check(c.marks==4&&c.duration==80,"cloud plates");f.finish();check(f.hits==4&&f.last==1,"lower sector");
        f=new Duel("zeus");f.at(7,0);f.start(4,3);f.p.position=f.p.position.plus(0,2,0);
        f.finish();check(f.hits==0,"high ground");
    }
    static void challengers(){
        Duel f=new Duel("minotaur");Cue c=f.start(1,2);
        check(c.limit==14&&c.duration==17,"long rush");f.finish();
        check(f.x==CENTER.x+14.5&&f.hits==1,"long rush end");
        f=ritual("minotaur");
        Point pillar=f.fight.altar.scheme().find("pillar",0).at(CENTER);
        f.p.position=pillar;c=f.start(1,1);
        double d=hypot(pillar.x-CENTER.x,pillar.z-CENTER.z);
        f.skip(c.wind+(int)floor((d-1)/.85)-1);f.path=false;f.next();
        check(f.b.staggered()&&f.world.solid(pillar),"pillar");
        f.skip(59);check(f.b.staggered(),"three second penalty");f.next();check(!f.b.staggered(),"recovers");
        f=new Duel("cyclops_smith");f.start(1,2);f.finish();
        check(f.b.greek.wound(f,f.p,8,1)==10,"exposed smith");
        f.skip(50);check(f.b.greek.wound(f,f.p,8,1)==8,"smith recovered");
        for(int i=0;i<80&&!f.b.busy();i++)f.next();
        check(f.b.cue()!=null&&f.b.cue().wind==28,"shard follow-up");
        f=new Duel("bronze_automaton");f.at(8,0);f.start(1,1);f.finish();
        check((f.mode&Greek.EXPOSED)!=0,"valves open");
    }
    public static void main(String[] args){
        phalanx();wisdom();ocean();underworld();thunder();challengers();
        System.out.println("Olympus PASS moving files, flank, gaze, surf, footprints, lightning, supports and valves");
    }
}
