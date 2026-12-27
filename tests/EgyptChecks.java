package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;
import static dev.echopantheons.SandboxWorld.*;

public final class EgyptChecks {
    static Duel ritual(String id){
        Duel f=new Duel(id);f.p.position=CENTER;
        Archive.Site site=RitualChecks.prepare(f.world,f.p,id);
        String response=Ritual.begin(f.p,site);check(site.active(),response);
        f.fight=Encounter.resume(f.world,site.get("active"));check(f.fight.join(f.p),"join");
        for(int i=0;i<Encounter.WARMUP;i++)f.fight.step(f.world,f.x,f.y,f.z);
        return f;
    }
    static void scales(){
        for(int phase=1;phase<=2;phase++){
            Duel f=ritual("anubis");
            f.start(2,phase);f.finish();check(f.summons.size()==2,"guards");
            f.at(4,0);Cue c=f.start(3,phase);
            check(c.wind==(phase==1?50:60)&&c.duration==c.wind*2,"puzzle time");
            check(f.summons.get(0).wait>=150,"guard halt");
            f.at(0,0);f.skip(c.wind);
            int wrong=(Egypt.plate(c,0)+1)%3;
            f.at((int)c.u[wrong],(int)c.v[wrong]);f.skip(8);
            check(f.hits==1&&f.last==4&&c.special==0,"one error");
            for(int j=0;j<Egypt.total(c);j++){
                int k=Egypt.plate(c,j);
                f.at((int)c.u[k],(int)c.v[k]);f.next();
                check(f.fight.record.number("m0.object")==j+1,"step "+j);
                if(j==1){
                    f.b.load(f.b.save(),0,0);c=f.b.cue();
                    check(c.special==2&&c.nicked(0),"puzzle reload");f.at(0,0);f.skip(20);
                }
            }
            check(f.b.staggered()&&!f.b.busy(),"balanced");f.skip(59);
            check(f.b.staggered(),"short daze");f.next();check(!f.b.staggered(),"long daze");
        }
    }
    static void waters(){
        Duel f=new Duel("sobek");Cue c=f.start(1,2);
        f.at(0,9);f.skip(16);check(abs(c.turn-PI*.5)<.01,"tracking");
        f.at(9,0);f.skip(13);check(abs(c.turn-PI*.5)<.01,"lock");
        f.finish();check(f.hits==0&&abs(f.z-CENTER.z-.5+Motion.jaws(c)-12)<.01&&abs(f.x-CENTER.x-.5)<.01,"fixed rush including the jaw");
        f=new Duel("sobek");f.at(3,0);f.start(2,1);f.finish();
        check(f.hits==1&&f.last==8&&f.p.state().root-f.world.now<=20,"grab");
        f=ritual("sobek");f.at(0,-8);c=f.start(3,2);f.skip(53);
        check(f.p.vz<-.09&&f.p.vz>=-.10001&&f.hits==0,"flow cap");
        f.at(0,-10);f.finish();check(f.hits==1&&f.last==5,"grate");
        f.at(-10,0);c=f.start(3,2);
        int calm=(c.special+3)%4;
        f.at(Blueprint.CARDINAL[calm][0]*10,Blueprint.CARDINAL[calm][1]*10);
        f.finish();check(f.hits==1&&(f.mode&Egypt.LANDED)!=0,"quiet channel and landing");
    }
    static void offerings(){
        Duel f=ritual("sekhmet");f.at(7,7);
        for(int i=0;i<4;i++){f.start(2,1);f.finish();}
        check(f.fight.record.number("fury")==100&&(f.mode&Egypt.ENRAGED)!=0,"heat");
        Guest p=f.p,q=f.world.guest();q.position=p.position;
        check(f.fight.join(q),"second player");
        Point cup=CENTER.offset(0,-5);
        check(f.world.mode(cup)==2,"cup full");
        Ritual.touch(p,cup);check(f.world.mode(cup)==2,"too far");
        q.position=p.position=cup.offset(0,-1);
        for(int i=0;i<3;i++){Ritual.touch(p,cup);f.world.now+=4;}
        f.world.now+=10;
        for(int i=0;i<4;i++){
            Ritual.touch(p,cup);Ritual.touch(q,cup);
            check(f.world.mode(cup)==2,"cancel or premature");
            f.world.now+=4;
        }
        check(f.start(3,2).has(Cue.ENRAGED),"damage boost");
        Ritual.touch(p,cup);Ritual.touch(q,cup);f.next();
        check(f.fight.record.number("fury")==50&&f.world.mode(cup)==0&&f.b.staggered(),"one use");
        check(f.fight.record.number("m0.object")==1&&!f.fight.record.has("m1.object"),"one credit");
        p.position=CENTER.offset(5,1);
        for(int i=0;i<7;i++){Ritual.touch(p,CENTER.offset(5,0));f.world.now+=4;}
        check(f.world.mode(CENTER.offset(5,0))==2,"cooldown");
    }
    static void dunes(){
        Duel f=new Duel("set");f.at(5,5);Cue c=f.start(1,2);
        Map<Point,String> before=new HashMap<>(f.world.blocks);
        f.skip(29);check(c.broken==0,"early collapse");
        f.next();check(Integer.bitCount(c.broken)==1&&c.gone(c.special),"one collapse");
        f.at(7,7);f.finish();check(f.hits==0&&before.equals(f.world.blocks),"refuge and no edits");
        f=new Duel("set");f.at(5,0);f.start(3,2);f.finish();
        check(f.hits==0&&f.p.state().veil>0,"haze without damage");
        f=new Duel("set");f.at(7,0);c=f.start(2,2);
        for(int i=0;i<3;i++){
            f.at((int)c.u[i],(int)c.v[i]);f.skip(i==0?34:14);
            check(f.hits==i+1,"ridge timing");
        }
    }
    static void daylight(){
        Duel f=ritual("ra");f.start(1,1);f.finish();
        f.start(2,1);f.finish();check((f.mode&Egypt.LANDED)!=0,"leave the barge");
        f.b.load(f.b.save(),0,0);check((f.b.state()&Egypt.LANDED)!=0,"landing saved");
        f.skip(60);check((f.mode&Egypt.LANDED)==0,"reboard");
        f.at(7,8);int n=f.hits;f.start(3,2);f.finish();check(f.hits==n,"four shades");
        f.at(1,1);f.start(3,2);f.finish();check(f.last==9&&f.hits==n+1,"sun");
        Cue c=f.start(4,3);f.skip(40);check(f.summons.size()==2,"wraiths");
        Point lamp=f.fight.altar.scheme().find("fire",c.special).at(CENTER);
        f.p.position=lamp.offset(1,0);
        check(f.world.mode(lamp)==0&&!Egypt.sheltered(f.p),"dark");
        for(int i=0;i<5;i++){Ritual.touch(f.p,lamp);f.skip(4);}
        check(f.world.mode(lamp)==0,"hold for one second");
        Ritual.touch(f.p,lamp);f.next();check(Egypt.sheltered(f.p)&&c.gone(c.special),"lit");
        f=new Duel("sand_wraith");f.at(5,0);f.world.place(CENTER.offset(5,1),"ritual_lamp",1);
        f.start(1,1);f.finish();check(f.hits==0,"ordinary lamp");
    }
    static void weaknesses(){
        Duel f=new Duel("solar_scarab");f.start(1,2);f.finish();f.at(8,0);
        check(f.b.egypt.wound(f,f.p,8)==10,"open back");
        f.at(17,0);check(f.b.egypt.wound(f,f.p,8)==8,"front");
        f.skip(36);f.at(7,0);check(f.b.egypt.wound(f,f.p,8)==8,"closed");
        f=new Duel("sphinx_guardian");f.at(4,0);f.start(1,2);f.finish();check(f.hits==2,"two paws");
        f.start(3,2);f.finish();f.at(0,3);check(f.b.egypt.wound(f,f.p,8)==10,"side");
        f=new Duel("embalmed_guardian");f.at(3,0);f.start(1,2);f.finish();f.next();
        check(f.hits==2&&f.b.cue().wind==20&&f.b.cue().action==2,"bandage");
    }
    public static void main(String[] args){
        scales();waters();offerings();dunes();daylight();weaknesses();
        System.out.println("Egypt PASS shared balance, channels, limited cups, sand, lamps, plates and landings");
    }
}
