package dev.echopantheons;

import dev.echopantheons.Roster.Kind;
import dev.echopantheons.Traces.Frame;
import static dev.echopantheons.ClientPrefs.Choice.*;
import static dev.echopantheons.SandboxWorld.check;
import static java.lang.Math.*;

public final class ClarityChecks {
    static final ClientPrefs prefs=ClientPrefs.LOCAL;
    static final Object world=new Object();
    static final class Ink implements Glyphs.Sink {
        int n,hash,lines;
        int widest,glow,pips;double top;
        double u,v;
        @Override public void put(double x,double y,double z,int color){
            if(!Double.isFinite(x+y+z))throw new AssertionError("invalid point");
            int rgb=color&0xffffff;
            top=max(top,y);
            if(rgb==0xff7ac9)glow++;
            if(rgb==0xffedb5)pips++;
            // The twelve strokes at the caster's feet still count down.
            if(rgb==0xd33cd7||rgb==0xff502c)hash=hash*31+color;
            if(rgb==0x0a0715||rgb==0x20182e){
                if(n%4==0){u=x;v=z;lines++;}
                else if(n%4==1){
                    widest=max(widest,(int)round(1000*hypot(x-u,z-v)));
                }
            }
            n++;
        }
    }
    static Ink sample(Cue c,double time,boolean lite,boolean steady,boolean contrast){
        prefs.set(DETAIL,lite?1:2);
        prefs.set(STEADY,steady?1:0);
        prefs.set(CONTRAST,contrast?1:0);
        prefs.save();
        Ink data=new Ink();
        Traces.drawCue(c,time,data);
        check(data.n%4==0,"split quad");
        return data;
    }
    static void marking(){
        Cue c=AudioChecks.move("sobek",1,1);
        Ink follows=sample(c,-15,false,false,false);
        Ink locks=sample(c,-14,false,false,false);
        check(follows.lines>locks.lines+19,"dash aim");
        check(locks.widest<sample(c,-14,false,false,true).widest,"contrast boundary");
        c=AudioChecks.move("perun",2,1);
        check(BossGauge.lock(c)==-26,"rod");
        c=AudioChecks.move("athena",2,1);
        check(sample(c,-15,true,true,false).lines>sample(c,-14,true,true,false).lines+12,"tactic lock");
        c=AudioChecks.move("yuki_onna",1,1);
        check(sample(c,-24,false,true,false).hash==sample(c,-23,false,true,false).hash,"pulse in steady mode");
        check(sample(c,-24,false,false,false).hash!=sample(c,-23,false,false,false).hash,"missing pulse");
        c=AudioChecks.move("loki",3,1);
        c.point(4,-2);
        for(boolean plain:new boolean[]{false,true}){
            Ink before=sample(c,-2,plain,true,false),after=sample(c,1,plain,true,false);
            Ink last=sample(c,15,plain,true,false);
            check(before.top>c.floor+3.6&&after.top<c.floor+1,"lingering decoy marker");
            check(after.pips>last.pips&&last.pips==4,"missing fuse");
            check(last.glow>40&&after.glow>40,"lost blast warning");
        }
        c.broken=1;
        check(sample(c,-2,false,false,false).n==0&&sample(c,13,false,false,true).n==0,"shattered mirror got a warning");
        c=AudioChecks.move("raijin",2,2);
        for(boolean plain:new boolean[]{false,true}){
            int ticks=plain?6:12;
            for(boolean contrast:new boolean[]{false,true}){
                Ink whole=sample(c,.05,plain,true,contrast);
                Ink half=sample(c,8,plain,true,contrast);
                Ink last=sample(c,15.95,plain,true,contrast);
                check(whole.pips==4*ticks&&half.pips==2*ticks&&last.pips==4,"sector countdown");
                check(sample(c,48,plain,true,contrast).pips==0,"extra beat");
            }
        }
        for(int resume:new int[]{1,8,15,16,17,32,33,48}){
            c.resume=resume;
            Ink before=sample(c,-2,false,true,false);
            check(before.pips==0&&before.glow>40,"floor did not repeat the next warning");
            check(sample(c,0,false,true,false).pips==(resume==48?0:4*(int)ceil(12*(16-resume%16)/16.)),"resumed floor countdown");
        }
        int moves=0;long lo=0,hi=0;
        for(Kind kind:Roster.ALL.values())for(int pos=0;pos<kind.moves.length;pos++){
            double hp=CombatChecks.ratio(kind,pos);
            c=new CombatChecks(kind.id,pos,hp).b.cue();
            for(int t:new int[]{-c.wind,-1,0,c.duration/2,c.duration-1}){
                Ink basic=sample(c,t,true,true,false);
                Ink fancy=sample(c,t,false,false,false);
                Ink contrast=sample(c,t,true,true,true);
                hi+=fancy.n;
                lo+=basic.n;
                if(t<0&&fancy.n>0)check(contrast.n>0&&basic.n>0,"lost tell "+kind.id);
                if(fancy.lines>0)check(contrast.lines>0&&basic.lines>0,"lost outline "+kind.id);
                check(contrast.n<=24000&&fancy.n<=24000&&basic.n<=24000,"trace bound "+kind.id);
            }
            moves++;
        }
        check(4*lo<3*hi,"light geometry reduction "+lo+" / "+hi);
        System.out.println("Clarity "+moves+" attacks in 3 modes, 5 instants each. Low "+lo+", full "+hi+" vertices");
    }
    static void captions(){
        prefs.reset();prefs.save();
        for(int i=0;i<8;i++){
            double a=PI*.25*i;
            check(Lookout.bearing(-sin(a),cos(a),0)==i,"arrow "+i);
            check(Lookout.bearing(-sin(a),cos(a),1080+90)==((i+6)&7),"turn "+i);
        }
        Traces queue=new Traces();
        Cue bow=new Cue(Roster.ALL.get("draugr_archer"),1,1,1,0,0,-15,0,1,15);
        Cue spirit=new Cue(Roster.ALL.get("yuki_onna"),1,1,1,0,0,6,0,-1,6);
        Cue other=new Cue(Roster.ALL.get("mummy_spearman"),1,1,1,4,0,5,0,1,4);
        Cue dead=new Cue(Roster.ALL.get("raijin"),1,1,1,2,0,5,0,1,4);
        queue.watch(world,2,bow.kind,5,bow.encode());
        queue.watch(world,3,spirit.kind,5,spirit.encode());
        queue.watch(world,4,other.kind,5,other.encode());
        queue.watch(world,5,dead.kind,5,dead.encode());
        queue.tick(world,7,id->id!=5);
        Frame[] all=queue.view();
        check(all.length==3,"alive");
        Lookout view=new Lookout();
        Cue stopped=AudioChecks.move("loki",3,1);
        stopped.point(4,-2);
        Frame[] swap={new Frame(6,stopped,5,stopped.encode())};
        view.tick(world,swap,7,-1,0,0,0,0,true);
        check(view.primary()==6,"missing incoming blast");
        stopped.broken=1;
        view.tick(world,swap,8,-1,0,0,0,0,true);
        check(view.primary()==-1,"spurious alert after interruption");
        view.tick(world,all,7,-1,0,0,0,0,true);
        check(view.primary()==3&&view.secondary()==2,"threats before bystanders");
        view.tick(world,all,7,3,0,0,0,0,true);
        check(view.primary()==2&&view.secondary()==4,"duplicate boss");
        view.tick(world,all,7,-1,1,0,0,0,false);
        check(view.primary()==3&&view.secondary()==4,"exit lane");
        for(boolean en:new boolean[]{false,true}){
            GaugeChecks.Screen out=new GaugeChecks.Screen();
            out.english=en;
            for(int angle=0;angle<360;angle+=45){
                view.tick(world,all,7,-1,0,0,0,angle,en);
                for(int w:new int[]{245,320,427,550,630,852}){
                    out.w=w;
                    for(int top:new int[]{0,59,80,117,166}){
                        for(int side:new int[]{7,58,86,120,168})view.draw(out,w,out.h,top,side);
                    }
                }
            }
            check(out.textures.size()==8,"compass");
        }
        view.tick(world,all,7,-1,0,10,0,0,false);
        check(view.primary()==-1,"another storey");
        view.tick(world,all,7,-1,0,0,0,0,true);
        prefs.adjust(CAPTIONS,1);
        view.tick(world,all,7,-1,0,0,0,0,true);
        check(view.primary()==-1,"mute");
        prefs.reset();prefs.save();
        view.tick(world,all,7,-1,0,0,0,0,true);
        view.tick(null,null,0,-1,0,0,0,0,true);
        check(view.primary()==-1&&view.secondary()==-1,"caption clear");
        queue.tick(new Object(),0,id->true);
        check(queue.view().length==0,"world change");
    }
    public static void main(String[] args){
        captions();marking();
    }
}
