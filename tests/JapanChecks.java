package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;
import static dev.echopantheons.SandboxWorld.*;
import static dev.echopantheons.Zones.*;

/** Attack windows and puzzle inputs are replayed on the same clock as the server. */
public final class JapanChecks {
    static void wind(){
        Duel f=new Duel("fujin");
        f.at(8,0);Cue c=f.start(1,1);
        for(int i=0;i<4;i++){
            double a=(i-1.5)*.319;
            check(f.sample(c,0,10*cos(a),10*sin(a))==HAZARD,"missing jet");
        }
        check(f.sample(c,0,9,0)==VOID,"gap between jets");
        f.clear=false;f.at(5,1);f.finish();check(f.hits==0,"stone");
        f=new Duel("fujin");f.start(2,2);
        f.skip(29);check(f.p.vx==0,"premature pull");
        f.next();check(f.p.vx<-.09,"pull");
        f.skip(33);check(f.p.vx>=-.10001&&f.hits==0,"bounded speed");
        f.at(2,0);f.skip(6);check(f.hits==0,"early blast");
        f.next();check(f.hits==1&&f.last==7,"blast");
        f.skip(2);check(f.b.cue().wind==20&&f.b.cue().action==1,"full secondary warning");
        f=new Duel("fujin");f.at(6,0);c=f.start(3,2);
        int i=c.special;
        f.at((int)round(c.u[i]),(int)round(c.v[i]));f.skip(c.wind);
        check(f.p.vy==.57&&f.p.state().buoy>f.p.now()&&f.hits==0,"safe spring");
        f.p.position=CENTER.plus(6,2,1);f.p.midair=true;f.finish();
        check(f.hits==0,"cleared low blast");
    }
    static void drums(){
        for(int phase=1;phase<=2;phase++){
            Duel f=new Duel("raijin");Cue c=f.start(2,phase);
            Set<Integer> order=new HashSet<>();
            for(int i=0;i<(phase==1?3:4);i++){
                int k=Japan.sector(c,i);check(order.add(k),"duplicate beat");
                int[] d=Blueprint.CARDINAL[k];f.at(7*d[0],7*d[1]);
                f.skip(i==0?39:15);check(f.hits==i,"early beat");
                f.next();check(f.hits==i+1&&f.last==5,"beat");
                check(Japan.upcoming(c,f.b.clock())==i+1,"next drum");
                check(f.captions.isEmpty(),"duplicate beat packets");
            }
            f.next();check(!f.b.busy(),"extra beat");
        }
        Duel f=new Duel("raijin");Cue c=f.start(3,2);f.skip(c.wind);
        check(f.summons.size()==2&&f.limit==2&&f.summons.get(0).mode==Battle.SPIRIT,"summoned fires");
        Duel fire=f.summons.get(0);check(fire.charged()==0,"bound to first drum");
        f.at((int)round(c.u[0]),(int)round(c.v[0]));
        f.skip(29);fire.b.wounded(fire,f.p);check(fire.charged()<0&&fire.mode==0,"snuff");
        fire.b.load(fire.b.save(),0,0);
        f.skip(21);check(f.hits==0&&c.gone(0)&&!c.gone(1),"saved discharge");
        f.at((int)round(c.u[1]),(int)round(c.v[1]));f.skip(64);check(f.hits==1,"second pulse");
        check(new Duel("hitodama").charged()<0,"wild fire");
    }
    static void moon(){
        Duel f=new Duel("tsukuyomi");f.at(9,0);f.start(1,2);f.finish();
        check(f.hits==1&&f.last==6,"crescent");
        f.skip(33);Cue c=f.b.cue();
        check(c!=null&&c.marks==3&&c.action==2,"three echoes");
        Mesh.Pose pose=new Mesh.Pose(c.kind,4,0,2,23,c);
        check(pose.reflections()==3&&pose.reflection(0).mode==Battle.SHADE,"reflected costume");
        f.at(8,-3);f.skip(32+19);check(f.hits==2,"first echo");
        f.at(8,3);f.skip(20);check(f.hits==3,"second echo");
        f.at(8,0);f.finish();check(f.hits==4&&f.summons.isEmpty(),"third echo gives no loot");
        f=new Duel("tsukuyomi");f.start(3,2);f.at(4,4);f.finish();check(f.hits==4,"dark lane");
        f=new Duel("tsukuyomi");f.start(3,2);f.at(4,1);f.finish();check(f.hits==0,"wide crossing");
    }
    static Duel ritual(){
        Duel f=new Duel("amaterasu");f.p.position=CENTER;
        Archive.Site site=RitualChecks.prepare(f.world,f.p,"amaterasu");
        String response=Ritual.begin(f.p,site);check(site.active(),response);
        f.fight=Encounter.resume(f.world,site.get("active"));check(f.fight.join(f.p),"join");
        return f;
    }
    static void solar(){
        Duel f=ritual();Cue c=f.start(3,2);
        check(c.u[c.special]>0&&abs(c.v[c.special])<.001,"shield faces the chosen fixture");
        f.skip(39);check(f.b.incoming(200,720,20)==20,"premature shield");
        f.next();check(f.b.incoming(200,720,20)==4,"shield");
        Blueprint layout=f.fight.altar.scheme();
        Blueprint.Cell target=layout.find("mirror",c.special);
        Point q=target.at(CENTER);
        check(!target.correct(f.world,q),"must turn");
        f.p.position=q;
        Guest other=f.world.guest();other.position=q;
        Ritual.touch(other,q);check(!target.correct(f.world,q),"outsider");
        check(f.fight.join(other),"second player");
        f.b.load(f.b.save(),0,0);
        f.fight=Encounter.resume(f.world,f.fight.token);f.skip(20);
        Ritual.touch(f.p,q);Ritual.touch(other,q);f.next();
        check(target.correct(f.world,q)&&f.fight.record.number("m0.object")==1&&
            !f.fight.record.has("m1.object"),"single contributor");
        check(!f.b.busy()&&f.b.incoming(200,720,20)==25,"reflected");
        f.skip(99);check(f.b.staggered(),"exposure too short");
        f.next();check(!f.b.staggered()&&f.b.incoming(200,720,20)==20,"exposure ends");
        f=ritual();c=f.start(3,1);f.finish();
        check(!f.b.weakened()&&!f.fight.record.has("reflector")&&
            layout.find("mirror",c.special).correct(f.world,target.at(CENTER)),"shield timeout");
        f=new Duel("amaterasu");c=f.start(2,2);
        for(int t=0;t<60;t+=3){
            double a=c.turn+1.44*t/c.duration;
            check(f.sample(c,t,4*cos(a),4*sin(a))==SAFE&&f.sample(c,t,-10*cos(a),-10*sin(a))==HAZARD,"ring gap");
        }
        f.finish();f.next();check(f.b.cue().wind==20&&f.b.cue().action==1,"beam warning");
        check(f.b.cue().marks==4,"two beams");
        f=new Duel("amaterasu");f.start(4,3);f.at(6,6);f.finish();
        check(f.hits==2,"eclipse exchanges paths after 2 seconds");
        f.skip(67);check(f.b.cue()!=null&&f.b.cue().action<=2,"one extra move");
        f.finish();f.skip(67);check(f.b.cue()!=null&&f.b.cue().action==3,"mirror follows");
    }
    static void folklore(){
        for(int d:new int[]{2,3,6,7}){
            Duel f=new Duel("kappa_elder");f.at(d,0);
            f.b.restore(0,0);f.p.lx=-1;f.p.lz=0;f.p.crouch=true;
            f.skip(19);check(!f.b.staggered(),"early bow");
            f.next();check(f.b.staggered()==(d>=3&&d<=6),"bow range "+d);
            if(f.b.staggered()){
                check(f.b.incoming(60,100,20)==25&&(f.mode&Battle.BOW)!=0,"emptied bowl");
                f.b.load(f.b.save(),0,0);
                f.skip(50);check(!f.b.staggered(),"upright");
                for(int i=0;i<40;i++){f.b.pause(f);f.b.idle();}
                check(!f.b.staggered(),"bow cooldown");
            }
        }
        Duel f=new Duel("oni_chieftain");f.start(3,2);f.finish();f.next();
        check(f.b.cue().action==2&&f.b.cue().wind==30,"club follow");
        f=new Duel("daitengu");f.start(2,2);f.finish();f.next();
        check(f.b.cue().action==2&&f.b.cue().wind==26,"second dash");f.finish();f.next();
        check(!f.b.busy(),"two passes only");
        f=new Duel("karakasa_obake");check(f.b.arrow(f)&&!f.b.arrow(f)&&(f.mode&Battle.FOLDED)!=0,"arrow catch");
        for(int i=0;i<30;i++)f.b.pause(f);
        check(f.b.arrow(f),"reopen");
        f.start(1,1);check(!f.b.arrow(f),"closed canopy");
    }
    public static void main(String[] args){
        wind();drums();moon();solar();folklore();
        System.out.println("Japan PASS wind, rhythm, spirits, moon echoes, mirror, eclipse, bow, charge and canopy");
    }
}
