package dev.echopantheons;

import dev.echopantheons.BossGauge.Canvas;
import dev.echopantheons.Traces.Frame;
import static java.lang.Math.*;

/** The off-centre combat captions only consider cues already being drawn.
 * A warning describes an attack and its origin, never a promise of damage.
 * The server can still divert a projectile or put an ally in its way. */
final class Lookout {
    static final Lookout CLIENT=new Lookout();
    private static final String[] COMPASS={"ahead","forward_right","right","back_right",
        "behind","back_left","left","forward_left"};
    private static final int PAPER=0xffffefcf,DIM=0xffb5c8e3,DARK=0xe2101020;
    private static final class Row {
        Frame f;
        String attacker,move,timer;
        int direction,remaining,span;
        boolean magic,tracking;
        void read(Frame next,int now,boolean en,double x,double z,double yaw){
            Cue c=next.cue;
            f=next;
            int local=next.time(now);
            int clock=BossGauge.deadline(c,local);
            remaining=clock&65535;
            span=clock>>>16;
            int lock=BossGauge.lock(c);
            tracking=lock<0&&local<lock;
            magic=c.magic()||c.action==Cue.PHASE;
            int impact=local<0&&c.resume>0?c.resume:local;
            direction=c.returning(impact)?bearing(c.dx,c.dz,yaw):bearing(c.x-x,c.z-z,yaw);
            attacker=BattleWords.name(c.kind,en);
            move=BattleWords.move(c,en);
            timer=remaining>0?BossGauge.seconds(remaining,en):en?"Now":"Сейчас";
        }
    }
    private final Row first=new Row(),second=new Row();
    private final Zones.Test test=new Zones.Test();
    private Object last;
    int primary(){return first.f==null?-1:first.f.entity;}
    int secondary(){return second.f==null?-1:second.f.entity;}
    static int bearing(double x,double z,double yaw){
        // Yaw 0 looks south, right is west. Snap to eight readable steps.
        return (int)floor((atan2(-x,z)-toRadians(yaw%360))*4/PI+.5)&7;
    }
    private boolean pointsAt(Cue c,double x,double z,int t){
        String shape=c.move.shape;
        if(c.projectile()||shape.equals("dash")||shape.equals("hammer")){
            double u=c.along(x,z);
            return u>=0&&u<=c.limit+.1&&abs(c.across(x,z))<=c.move.width+.08;
        }
        int sample=test.sample(c,max(0,t),x,z);
        return sample==Zones.HAZARD||sample==Zones.IMPACT;
    }
    void tick(Object world,Frame[] cues,int now,int boss,double x,double y,double z,double yaw,boolean en){
        if(world!=last||world==null||!ClientPrefs.LOCAL.captions()){
            last=world;
            first.f=second.f=null;
            if(world==null||!ClientPrefs.LOCAL.captions())return;
        }
        Frame a=null,b=null;
        double high=-1,low=-1;
        for(Frame f:cues){
            if(f.entity==boss)continue;
            Cue c=f.cue;
            int t=f.time(now);
            if(t< -c.wind-3||t>=c.duration||abs(c.floor-y)>8||Sequence.contact(c)<0)continue;
            double dx=c.x-x,dz=c.z-z,d2=dx*dx+dz*dz;
            if(d2>(c.kind.elite?32*32:23*23))continue;
            boolean harm=c.move.damage>0;
            int impact=t<0&&c.resume>0?c.resume:t;
            boolean under=harm&&!c.above(y,impact)&&pointsAt(c,x,z,impact);
            if(!under&&!c.kind.elite&&d2>144)continue;
            if(!harm&&t>=5)continue;
            double score=(under?108:0)+(harm?38:4)+(t<0&&t>=-10?15:0)+
                (c.kind.elite?15:0)+30-sqrt(d2)+(primary()==f.entity?5:secondary()==f.entity?2:0);
            if(score>high||score==high&&a!=null&&f.entity<a.entity){
                b=a;low=high;
                a=f;high=score;
            }else if(score>low||score==low&&b!=null&&f.entity<b.entity){
                b=f;low=score;
            }
        }
        if(a==null)first.f=null;else first.read(a,now,en,x,z,yaw);
        if(b==null)second.f=null;else second.read(b,now,en,x,z,yaw);
    }
    void draw(Canvas g,int w,int h,int top,int side){
        if(first.f==null||w<245||!ClientPrefs.LOCAL.captions())return;
        // Above the vanilla subtitle/chat region. Keep the centre clear when
        // a player uses a high UI scale. Stack below vanilla status icons.
        int width=min(143,w/2-26);
        int y=max(side,w<width*2+276?top+3:7);
        int x=w-width-6;
        int limit=h-52;
        if(y+25<=limit)row(g,first,x,y,width);
        if(second.f!=null&&y+53<=limit)row(g,second,x,y+28,width);
    }
    private static void row(Canvas g,Row r,int x,int y,int width){
        int tint=r.magic?0xfff0a3ff:0xffffbe60;
        int urgent=r.remaining<=9?0xffffa46b:PAPER;
        g.box(x+2,y,width-2,25,DARK);
        g.box(x,y+2,2,21,DARK);
        g.box(x+width-1,y+1,1,23,tint);
        g.box(x+16,y+3,1,18,0xff44425c);
        g.texture("battle/"+COMPASS[r.direction],x+3,y+6,12,12);
        int clock=g.width(r.timer);
        String who=BossGauge.fit(g,r.attacker,width-28-clock);
        g.text(x+20,y+3,who,DIM);
        g.text(x+width-5-clock,y+3,r.timer,urgent);
        BossGauge.sigil(g,x+20,y+13,r.magic,tint);
        g.text(x+31,y+13,BossGauge.fit(g,r.move,width-35),PAPER);
        int len=r.remaining<=0?0:(int)ceil(min(1,r.remaining/(double)r.span)*(width-22));
        g.box(x+18,y+23,width-22,1,0xff524359);
        if(!r.tracking){
            if(len>0)g.box(x+18,y+23,len,1,tint);
        }else for(int i=0;i<len;i+=6)g.box(x+18+i,y+23,min(4,len-i),1,tint);
    }
}
