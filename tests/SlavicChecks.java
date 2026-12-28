package dev.echopantheons;

import static java.lang.Math.*;
import static dev.echopantheons.SandboxWorld.*;
import static dev.echopantheons.Zones.*;

/** Counterplay must act on the SAME layout sent to the renderer. */
public final class SlavicChecks {
    static void cut(Duel f,int i){
        Cue c=f.b.cue();
        double a=c.wx(c.u[i],c.v[i])-f.p.x(),b=c.wz(c.u[i],c.v[i])-f.p.z();
        double h=c.floor+1.35-f.p.eye(),d=sqrt(a*a+b*b+h*h);
        f.p.lx=a/d;f.p.ly=h/d;f.p.lz=b/d;
        f.p.state().swung=f.world.now;f.next();
    }
    static void weave(){
        Duel f=new Duel("mokosh");Cue c=f.start(1,2);
        f.at(3,0);cut(f,0);
        check(!c.nicked(0),"long reach");
        f.at(0,-2);Point wall=CENTER.plus(0,1,-3);
        f.world.place(wall,"glass",0);
        cut(f,0);check(!c.nicked(0),"strike through wall");
        f.world.place(wall,"air",0);
        cut(f,0);check(c.nicked(0)&&!c.gone(0),"first blow");
        cut(f,0);check(!c.gone(0),"spam");
        f.skip(4);cut(f,0);
        check(c.gone(0)&&!c.gone(1),"other knot");
        check(f.sample(c,10,0,-3.5)!=HAZARD&&f.sample(c,10,0,3.5)==HAZARD,"broken path");
        f.b.load(f.b.save(),0,0);check(f.b.cue().gone(0),"saved knot");
        f.finish();
        f=new Duel("mokosh");f.at(5,0);
        f.start(2,1);f.skip(49);check(f.hits==0,"early spindle");
        f.next();check(f.hits==1&&f.p.state().root==f.p.now()+24,"spindle");
        f=new Duel("mokosh");f.at(4,0);f.start(2,1);f.at(2,0);
        cut(f,0);f.at(4,0);f.finish();check(f.hits==0,"cancel spindle");
        f=new Duel("mokosh");f.at(-4,-4);f.start(3,1);f.p.life=10;
        f.finish();check(f.p.life==14,"garden healing");
        f=new Duel("mokosh");f.at(4,4);f.start(3,1);f.finish();
        check(f.hits==0&&f.p.state().slow>f.p.now(),"slow, no damage");
    }
    static void wood(){
        Duel f=new Duel("veles");Cue c=f.start(1,2);
        check(f.sample(c,0,0,0)!=HAZARD&&f.sample(c,0,0,4)==HAZARD,"path");
        check(f.sample(c,0,5,4)==SAFE,"stump");
        f.finish();f.at(6,0);c=f.start(2,2);
        check(c.duration==68,"second pass");
        for(int i=24;i<44;i++)check(f.sample(c,i,0,0)!=HAZARD,"second warning");
        f.finish();check(!f.captions.isEmpty(),"snake signal");
        f=new Duel("leshy");c=f.start(2,2);f.finish();
        check(f.summons.size()==3&&abs(f.x-CENTER.x-.5)==4,"three decoys");
        f.next();
        check(f.b.cue().has(Cue.ECHO)&&f.b.clock()==-20,"follow-up");
        f.finish();f.start(2,2);f.finish();f.next();check(!f.b.busy(),"one extra");
    }
    static void wind(){
        Duel f=new Duel("stribog");Cue c=f.start(1,2);f.at(3,0);
        f.skip(14);check(f.p.vy==.57&&f.p.state().buoy>f.p.now(),"updraft");
        f.b.tick(f,true,2,0);
        while(!f.b.active())f.b.tick(f,true,2,0);
        f.b.affect(f,f.p,f.p.id(),f.p.x(),f.p.y()+1,f.p.z(),1,0,false);
        check(f.hits==0,"blades during jump");
        f=new Duel("stribog");f.start(2,1);f.skip(40);
        check(abs(f.p.vz-.12)<1e-5&&f.hits==0,"drift cap");
        f.clear=false;f.p.vz=0;f.finish();check(f.p.vz==0,"wind behind cover");
        f=new Duel("stribog");c=f.start(3,2);
        check(c.marks==3&&f.sample(c,0,c.u[1],c.v[1])==HAZARD,"third tornado");
        check(f.sample(c,80,c.u[1],c.v[1])!=HAZARD,"tornado moves");
        f.finish();check(f.hits==1&&f.last==6,"one tornado impact");
    }
    static void noon(){
        Duel f=new Duel("dazhbog");Cue c=f.start(3,2);
        check(c.gone(0)&&c.marks==4,"dry roof");
        f.at(6,-6);f.finish();check(f.hits==0&&f.p.state().heat==0,"shade");
        f=new Duel("dazhbog");f.start(3,2);f.at(-6,-6);
        f.finish();check(f.last==8&&f.p.state().heat>f.p.now(),"hot roof");
        f=new Duel("poludnitsa");f.start(3,2);f.finish();
        check(f.last==1&&f.hits==4,"four noon pulses");
        f=new Duel("dazhbog");f.start(2,1);f.finish();
        check(f.last==5&&f.hits==1,"one disc at centre");
    }
    static void storm(){
        Duel f=new Duel("perun");
        Cue c=f.start(2,2);
        f.at(6,0);f.skip(29);check(!c.gone(5),"premature lock");
        f.next();check(c.gone(4)&&c.gone(5)&&c.duration==60&&c.special==1,"redirect");
        f.at(9,0);f.finish();check(f.hits==0,"protected sector");
        f=new Duel("perun");c=f.start(2,2);f.at(0,4);f.skip(30);f.at(0,0);f.finish();
        check(f.hits==0&&c.gap(4,CENTER.x+.5,CENTER.z+4.5)<.1,"stationary after lock");
        f=new Duel("perun");f.start(1,3);
        f.skip(28);check(f.last==10&&!f.b.cue().magic(),"physical axe");
        f.skip(20);check(f.last==5&&f.hits==2&&f.b.cue().magic(),"aftershock");
        f.skip(18);check(f.b.busy()&&f.b.cue().action==2,"delayed mark");
        f=new Duel("perun");f.start(3,2);f.skip(20);
        f.at(0,-3);f.b.wounded(f,f.p);
        check(!f.b.guarding()&&f.b.incoming(10,10,5)==6,"oak guard");
        f.skip(40);check(f.b.incoming(10,10,5)==5,"temporary weakness");
    }
    static void water(){
        Duel f=new Duel("vodyanoy");f.start(2,1);f.finish();
        check(f.hits==0&&f.p.state().swamped>f.p.now(),"bubbles");
        f=new Duel("vodyanoy");Cue c=f.start(3,2);
        int safe=0;
        for(int i=0;i<3;i++)if(f.sample(c,4,c.u[i],c.v[i])==SAFE)safe++;
        check(safe==2,"two resting places");
        f=new Duel("kikimora");f.start(1,1);f.finish();
        check(f.hits==1&&f.p.state().slow>f.p.now(),"mud shot");
    }
    public static void main(String[] args){
        wood();weave();wind();noon();storm();water();
        System.out.println("Slavic PASS split shadows, knots, weave, safe lift, wind, shelter, grounding rods and whirlpools");
    }
}
