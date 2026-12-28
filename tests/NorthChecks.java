package dev.echopantheons;

import static dev.echopantheons.SandboxWorld.*;
import static dev.echopantheons.Zones.*;
import static java.lang.Math.*;
import java.util.*;

public final class NorthChecks {
    static void thor(){
        Duel f=new Duel("thor");
        Point wall=CENTER.plus(8,1,0);
        f.world.place(wall,"glass",0);
        f.world.place(wall.plus(0,-1,0),"glass",0);
        Cue c=f.start(1,1);
        check(c.limit<8&&c.duration==16,"glass stops hammer");
        // At four blocks Thor's hammer first overlaps at t=2. At t=13
        // it touches for the last time, only eleven ticks later.
        f.skip(c.wind+1);check(f.hits==0,"early hammer");
        f.next();check(f.hits==1,"missed outward arm");
        f.skip(11);check(f.hits==1&&f.sample(c,13,4,0)==HAZARD,"short return ignored spacing");
        f.finish();check(f.hits==1,"unearned second hit behind hammer");
        // Moving the glass one block farther makes a gap of precisely
        // twelve ticks possible. Check both directions after a reload too.
        for(int cut:new int[]{-1,2,9,13}){
            f=new Duel("thor");
            f.world.place(wall.offset(1,0),"glass",0);
            f.world.place(wall.plus(1,-1,0),"glass",0);
            c=f.start(1,1);
            check(c.limit<9&&c.duration==18,"second glass");
            f.skip(c.wind+2);check(f.hits==1,"outward arm");
            if(cut>=0){
                f.skip(cut-2);
                f.b.load(f.b.save(),0,0);f.skip(20);
                check(f.hits==1,"second strike while reloading");
            }
            f.skip(13-(cut<0?2:cut));
            check(f.b.clock()==(cut==13?-1:13)&&f.hits==1,"eleven tick return");
            f.next();check(f.b.clock()==14&&f.hits==2&&f.pushedX<0,"return arm");
            f.finish();check(f.hits==2,"repeated arm");
        }
        f=new Duel("thor");
        for(int i=1;i<=7;i++){Guest next=f.world.guest();next.position=CENTER.offset(7,i);}
        Set<Double> marked=new HashSet<>();
        for(int i=0;i<2;i++){
            c=f.start(3,2);
            check(c.marks==4,"cap");
            for(int j=0;j<c.marks;j++){
                check(marked.add(c.v[j]),"same player twice");
                check(f.sample(c,0,c.u[j],c.v[j]+3)==HAZARD,"paired mark");
            }
            f.finish();
        }
        check(marked.size()==8,"fairness");
    }
    static void hammerLane(){
        Duel d=new Duel("thor");
        Cue c=d.start(1,1);
        class Guide extends Zones {
            int arrows;
            Guide(){super(true);}
            void arc(double a,double b,double r,double s,double angle,double half,int kind){}
            void strip(double a,double b,double x,double z,double r,int kind){}
            void arrow(double a,double b,double length,double angle,int kind){
                double end=a+length*cos(angle);
                check(length>0&&a>=0&&a<=c.limit&&end>=-1.e-6&&end<=c.limit+.000001,"arrow behind caster");
                check(abs(b)<c.move.width&&b*cos(angle)<0,"arrows crossing");
                arrows++;
            }
        }
        Guide guide=new Guide();
        for(int i=0;i<=180;i++){
            c.limit=i/10f;c.duration=max(1,2*(int)ceil(c.limit));
            for(int t=-1;t<c.duration;t++){
                guide.arrows=0;
                Pattern.emit(c,t,guide);
                check(guide.arrows==(i<4?0:c.returning(t)?1:2),"return warnings");
            }
        }
        for(int time:new int[]{0,2,3,4,5}){
            d=new Duel("thor");
            d.at(8,0);
            Cue shot=d.start(1,1);
            d.skip(shot.wind+time);
            check(shot.limit==18,"initial range");
            FootworkChecks.wall(d,"stone");
            d.next();
            if(time<3)check(shot.limit==18,"long rescan");
            d.skip(max(0,4-time-1));
            check(shot.limit<6&&shot.duration==12&&d.hits==0,"wall during flight "+time);
            d.b.load(d.b.save(),0,0);
            check(d.b.busy()&&d.b.cue().duration==12,"lost shortened arm on reload");
            FootworkChecks.wall(d,"air");
            d.finish();
            check(d.hits==0,"extended lane after removing wall");
        }
    }
    static void loki(){
        Duel f=new Duel("loki");
        f.start(1,2);f.finish();
        check(f.summons.size()==4,"set");
        for(Duel npc:f.summons){
            npc.skip(160);
            check(npc.b.sequence()==3&&npc.hits<=3&&npc.summons.isEmpty(),"clone recursively cloned");
        }
        f.start(2,2);
        double startX=f.x,startZ=f.z;
        f.finish();
        check(abs(f.x-startX)<.01&&abs(f.z-startZ)<.01&&f.maxY>f.y+2&&f.hits==1,"bird return deals damage");
        Cue c=f.start(3,2);
        f.at(0,0);
        f.skip(26);
        check(hypot(f.x-startX,f.z-startZ)>5&&f.hits==1,"exchange");
        check(abs(f.x-c.wx(c.u[0],c.v[0]))<.01,"chosen clone");
        f.skip(15);check(f.hits==1,"early detonation");
        f.next();check(f.hits==2&&f.last==6,"late detonation "+f.hits+"/"+f.last+" broken "+c.broken+" t"+f.b.clock()+" result "+f.sample(c,16,0,0));
        f.b.wounded(f,f.p);
        check(f.b.staggered()&&f.children("loki").isEmpty(),"revealed");
        f.skip(40);check(!f.b.staggered(),"Loki stuck");
        f=new Duel("loki");f.start(1,1);f.finish();c=f.start(3,1);
        for(Duel clone:f.summons)if(clone.identity()==c.special)clone.release();
        f.at(0,0);f.finish();
        check(f.hits==0&&f.x==startX&&c.broken!=0,"killed copy still worked");

        f=new Duel("loki");f.start(1,1);f.finish();c=f.start(3,1);
        f.at(0,0);
        f.b.lostCopy(f,c.special^1);
        check(c.broken==0,"wrong copy interrupted the swap");
        f.b.lostCopy(f,c.special);
        check(c.broken!=0&&BossGauge.deadline(c,-5)==0,"late cancellation");
        f.b.load(f.b.save(),0,0);
        f.finish();
        check(f.hits==0&&f.x==startX,"interrupted swap restored");

        f=new Duel("loki");f.start(1,1);f.finish();c=f.start(3,1);
        f.at(0,0);
        for(Duel clone:f.summons)if(clone.identity()==c.special)clone.path=false;
        f.finish();
        check(f.hits==0&&f.x==startX&&c.broken!=0,"return endpoint obstructed");
    }
    static void swapReload(){
        for(boolean interrupt:new boolean[]{false,true}){
            Duel f=new Duel("loki");f.start(1,1);f.finish();
            Cue c=f.start(3,1);f.at(0,0);
            Duel chosen=null;
            for(Duel clone:f.summons)if(clone.identity()==c.special)chosen=clone;
            check(chosen!=null&&chosen.wait==c.wind+1,"missing swap target");
            double x=f.x,z=f.z,tx=chosen.x,tz=chosen.z;
            f.skip(c.wind-3);chosen.wait-=c.wind-3;
            for(int count=0;count<2;count++){
                f.b.load(f.b.save(),0,0);c=f.b.cue();
                check(c!=null&&c.wind==20&&c.resume==0,"swap warning");
                for(int i=0;i<(count==0?8:c.wind);i++){
                    f.next();
                    for(Duel clone:f.summons)if(clone!=chosen)check(clone.wait==0,"froze an unmarked copy");
                    check(f.x==x&&f.z==z&&f.hits==0,"swap during new warning");
                    if(chosen.wait>0)chosen.wait--;else chosen.x+=.3;
                }
                check(chosen.x==tx&&chosen.z==tz&&chosen.wait>0,"copy left the marked spot");
                if(count==0&&interrupt)chosen.release();
                if(interrupt){
                    f.b.load(f.b.save(),0,0);c=f.b.cue();f.finish();
                    check(c.broken!=0&&f.x==x&&f.z==z&&f.hits==0&&f.children("loki").size()==2,"revived a lost copy");
                    break;
                }
            }
            if(interrupt)continue;
            f.next();
            check(f.x==tx&&f.z==tz&&chosen.x==x&&chosen.z==z,"exchange interrupted by reload");
            chosen.wait=0;f.b.load(f.b.save(),0,0);
            f.skip(20);check(chosen.wait==0&&f.hits==0,"second hold after swap");
            f.finish();
            check(f.x==tx&&f.z==tz&&chosen.x==x&&chosen.z==z&&f.hits==1,"repeated swap or missing blast");
        }
    }
    static void hel(){
        Duel f=new Duel("hel");
        f.at(1,3);
        Cue c=f.start(3,2);
        double angle=c.heading();
        for(int t=0;t<80;t++){
            check(f.sample(c,t,0,0)==SAFE,"central path");
            int plus=f.sample(c,t,cos(angle)*5,-sin(angle)*5);
            int minus=f.sample(c,t,-cos(angle)*5,sin(angle)*5);
            check((plus==HAZARD)==(t<40)&&(minus==HAZARD)==(t>=40),"crypt halves "+t);
        }
        f.finish();
        check(f.hits==0&&f.captions.size()==1,"crossing");
        f.at(7,0);f.start(3,1);f.at(-4,0);f.finish();
        check(f.hits==4,"crypt duration");
        f.start(2,2);f.finish();check(f.summons.size()==3,"Hel spirits");
    }
    static void tyr(){
        Duel f=new Duel("tyr");f.at(2,0);
        f.start(1,2);f.finish();
        check(f.hits==2&&abs(f.z-CENTER.z-.5-1.65)<.01,"third blow follows step");
        f=new Duel("tyr");f.at(4,0);
        Cue c=f.start(2,1);check(!c.magic(),"chain is physical");
        f.skip(30);check(f.hits==1&&f.p.state().root==f.p.now()+16,"chain root");
        f.at(-4,0);f.skip(11);check(f.hits==1,"chain grace");
        f.next();check(f.hits==2,"other line");
        f.at(4,0);f.finish();check(f.hits==2,"one hit per side");
        f=new Duel("tyr");f.start(3,1);f.skip(16);
        f.at(-3,0);check(!f.b.defend(f,f.p,f.p),"parry behind");
        f.at(3,0);check(f.b.defend(f,f.p,f.p)&&!f.b.defend(f,f.p,f.p)&&f.last==7,"counter once");
        EncounterChecks e=new EncounterChecks("tyr");
        check(!Encounter.breach(e.p,2),"warmup");
        for(int i=0;i<103;i++)e.step();
        check(!Encounter.breach(e.p,1)&&Encounter.breach(e.p,2),"oath enforced");
        long due=e.world.now+120;
        e.world.now+=60;
        check(!Encounter.breach(e.p,2)&&e.life.fight.furious(due-1)&&!e.life.fight.furious(due),"oath reset");
    }
    static void odin(){
        Duel f=new Duel("odin");
        check(f.b.kind.phase(.6)==2&&f.b.kind.phase(.3)==3,"Odin thresholds");
        Cue c=f.start(1,2);f.clear=false;
        f.skip(30);check(f.hits==1&&f.last==11,"piercing spear");
        f.at(0,5);f.skip(15);check(f.hits==1,"early follow-up");
        f.next();check(f.hits==2&&f.last==8,"single sector");
        f.finish();f.at(7,0);
        c=f.start(2,2);
        check(c.marks==2&&hypot(c.u[1]-c.u[0],c.v[1]-c.v[0])>4,"two ravens");
        f.finish();c=f.start(3,2);
        int safe=0,bad=0;
        for(int i=0;i<4;i++){
            double a=c.turn+i*PI*.5;
            int n=f.sample(c,0,cos(a)*9,sin(a)*9);
            if(n==SAFE)safe++;
            if(n==HAZARD)bad++;
        }
        check(safe==1&&bad==3,"rune count");
        f.finish();f.start(4,3);f.finish();check(f.b.quiet(),"dismount");
        f.skip(59);check(!f.b.busy(),"recovery");
    }
    static void trial(){
        Duel f=new Duel("mountain_troll");f.day=true;f.skip(99);check(!f.b.staggered(),"early sun");
        f.next();check(f.mode==Battle.PETRIFIED&&f.b.incoming(10,10,8)==10,"sun vulnerability");
        f.skip(60);check(!f.b.staggered()&&f.b.incoming(10,10,8)==8,"stone expired");
        f.skip(200);check(!f.b.staggered(),"immunity");
        f.day=false;f.path=false;f.start(3,1);f.finish();
        check(f.b.staggered()&&f.b.incoming(10,10,8)==8,"collision");
        f=new Duel("draugr_jarl");f.health=.38;f.skip(31);
        check(f.limit==2&&f.summons.size()==1,"extra warrior");
        f=new Duel("valkyrie_trial");f.start(1,2);f.finish();
        f.next();check(f.b.busy()&&f.b.cue().action==2&&f.b.clock()==-16,"warned follow-up");
        f=new Duel("frost_wight");f.at(2,0);f.start(1,1);f.skip(20);
        check(f.p.state().ice-f.p.now()==40,"small frost");
        f=new Duel("draugr_warrior");f.at(2,0);f.start(2,1);f.skip(16);
        f.at(-2,0);f.b.wounded(f,f.p);
        check(!f.b.guarding(),"shield break");
    }
    public static void main(String[] args){
        thor();hammerLane();loki();swapReload();hel();tyr();odin();trial();
        System.out.println("North PASS ricochet, fair marks, transformations, oaths, crypt, charge and guards");
    }
}
