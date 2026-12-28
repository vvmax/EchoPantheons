package dev.echopantheons;

import static java.lang.Math.*;

/** Short-lived state belongs to this login. The persistent profile owns the
 * expiration times for cooldowns, control immunity and earned rewards. */
public final class Condition {
    final Directions directions=new Directions();
    final Channel channel=new Channel();
    Waystones.Route route;
    Hints.Guide guide;
    Meter lastMeter;
    long nextMeter,nextClock;
    final long[] times=new long[15];
    Powers.Action pending;
    long nextUse,swung=-1,connected=-100;
    boolean swinging;
    void input(Hero p,boolean swing){
        if(swing&&!swinging){
            swung=p.now();
            if(root>p.now())cut(p);
        }
        swinging=swing;
        if(swung>=0&&p.now()-swung>=3){
            if(connected<swung-1)Powers.missed(p);
            swung=-1;
        }
    }
    int held=-1;
    String guard="";
    long lastCut=-20,buoy,swamped;
    long ice,slow,veil,root,stone,heat,tailwind,bent,glide,cloak,lure,reflect,parry,riposte,storm,rageEnd;
    String mirror="";
    boolean hostile,braced,negated;
    private double speed=Double.NaN;
    static final int AIR_REST=60;
    double gaze,decoyX,decoyY,decoyZ;
    int rage,smash,cover,knots;
    long looked=-1,escape=-1,lastHeat=-1,lastFrame=-1,lastCharge=-1;
    double shove=1;
    float counter=3;

    /** A relog can outlast the cooldown without a landing. The profile keeps
     * the jump until the server actually sees a landing or the player dies. */
    void flight(Hero p){
        Archive.Profile d=p.data();
        if(!d.has("flight"))return;
        if(!p.grounded()){
            if(!d.has("aloft"))d.flag("aloft",true);
            return;
        }
        // A dash starts with the old onGround value for a couple of ticks.
        if(d.delay("airborne",p.now())>AIR_REST-3)return;
        boolean heal=d.has("aloft")&&p.armor(2)==4&&p.ready("landing");
        d.endFlight();
        if(heal){
            p.delay("landing",400);
            p.heal(1);
        }
    }
    public void release(Hero p){
        if(held>=0){
            held=-1;guard="";
            p.delay("shield",40);
        }
    }
    public void clean(Hero p){
        ice=heat=0;cover=0;
        p.medicine("poison",0,0);
    }
    private static int duration(int ticks,double reduce){
        return max(1,(int)round(ticks*(1-min(.75,reduce))));
    }
    public void frost(Hero p,int ticks){
        double resistance=(p.armor(0)>=2?.25:0)+.5*p.passive("burial_ward")+.4*p.passive("burial_wrap");
        if(ice<=p.now())Chime.ICE.send(p);
        ice=max(ice,p.now()+duration(min(ticks,80),resistance));
    }
    public void sand(Hero p,int ticks){
        double resist=(p.armor(3)==4?.35:0)+.5*p.passive("scarab_ward")+.4*p.passive("burial_wrap");
        veil=max(veil,p.now()+duration(ticks,resist));
    }
    public boolean root(Hero p,int ticks){return root(p,ticks,p.tr("Корни • два удара освобождают","Roots • strike twice to break free"));}
    public boolean root(Hero p,int ticks,String tip){
        if(!p.ready("control")||stone>p.now()||root>p.now())return false;
        double resist=(p.armor(1)>=2?.25:0)+.5*p.passive("forest_ward");
        int length=duration(min(24,ticks),resist);
        Chime.ROOT.send(p);
        root=p.now()+length;knots=2;p.delay("control",length+120);
        p.overlay("§6"+tip);
        return true;
    }
    public boolean cut(Hero p){
        if(knots<1||root<=p.now())return false;
        if(escape+4>p.now()&&escape!=-1)return true;
        escape=p.now();
        p.overlay(--knots==0?p.tr("§aКорни разрезаны","§aRoots severed"):p.tr("§6Корни • ещё удар","§6Roots • strike once more"));
        if(knots==0){root=p.now();p.delay("control",120);Chime.KNOT.send(p);}
        return true;
    }
    /** Called only while a gaze has an unobstructed path to this player's eyes. */
    public boolean gaze(Hero p){
        long now=p.now();
        if(now==looked||!p.ready("control")||stone>now)return false;
        looked=now;
        double buildup=3;
        if(p.armor(4)>=2)buildup*=.85;
        if(p.guarding()&&p.hand().equals("aegis_shield"))buildup*=.5;
        gaze=min(100,gaze+buildup);
        if(now%4==0)p.overlay(p.tr("§7Камень • ","§7Stone • ")+(int)gaze+" / 100");
        if(gaze<100)return false;
        stone=now+40;gaze=0;p.delay("control",160);
        p.overlay(p.tr("§7Окаменение • 2 с","§7Petrified • 2s"));
        return true;
    }
    public void tick(Hero p){
        channel.check(p);
        long now=p.now();
        if(now==lastFrame)return;
        if(lastFrame<0||now%20==0)Passages.reconcile(p);
        lastFrame=now;
        if(guide!=null&&now%10==0&&!guide.tick(p))guide=null;
        if(route!=null)route.tick(p);
        if(held>=0){
            if(!p.holdingGuard()||!guard.equals(p.hand())||!p.ready("shield"))release(p);
            else if(++held>=60){release(p);p.lower();p.overlay(p.tr("§7Щит • передышка 2 с","§7Shield • 2s rest"));}
        }
        if(gaze>0&&looked<now-1)gaze=max(0,gaze-2);
        if(heat>now&&!p.creative()){
            if(Sight.shelter(p)){
                if(++cover>=20){heat=0;cover=0;p.overlay(p.tr("§bВ тени жар отступил","§bThe shade cooled you down"));}
            }else cover=0;
            if(heat>now&&now>=lastHeat+20){
                lastHeat=now;
                float n=(float)(1-min(.5,(p.armor(3)>=2?.15:0)+.5*p.passive("noon_ward")));
                p.damageBy(null,n,true);
            }
        }
        if(root>0&&root<=now){
            root=0;knots=0;
            if(p.armor(1)>=4&&p.ready("linen")){tailwind=now+40;p.delay("linen",240);}
        }
        if(rageEnd<=now)rage=0;
        Powers.tick(p);
        if(glide>now){
            if(p.grounded())glide=0;
            else if(p.vy()<-.12)p.motion(p.vx(),-.12,p.vz(),true);
        }
        if(p.data().has("night")&&p.passive("moon_mirror")>0&&now%80==0)p.medicine("vision",300,0);
        double value=(swamped>now?-.3:ice>now||slow>now?-.2:0)+(tailwind>now?.1:0);
        if(p.hand().equals("uas_staff")||p.passive("scarab_ward")>0){
            String ground=p.world().at(p.pos().plus(0,-1,0));
            if(ground.equals("sand")||ground.equals("red_sand"))value+=p.hand().equals("uas_staff")?.1:.1*p.passive("scarab_ward");
        }
        if(root>now||stone>now)value=-1;
        if(value!=speed){p.speed(value);speed=value;}
        directions.tick(p,this,now);
        Meter.send(p);
    }
}
