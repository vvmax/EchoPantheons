package dev.echopantheons;

import dev.echopantheons.Roster.Kind;
import java.util.ArrayList;
import java.util.function.IntPredicate;

import static dev.echopantheons.BattleReport.*;
import static java.lang.Math.*;

/** Per-client focus. Actors offer a reusable view during their normal tick.
 * No global entity queries and no history of unloaded bosses. */
final class BossGauge {
    static final BossGauge CLIENT=new BossGauge();
    private static final String[] PHASE={"","I","II","III","IV"};
    private static final int[] GEMS={0x85efff,0xff9457,0xffce84,0x82fdf1,0xbfeaff,0xf6a8ff};
    private static final int[] GLASS={0x1673a8,0xb63332,0xc33637,0x12837b,0x405bd1,0x8c43c6};
    private static final int PAPER=0xffffefc9,GOLD=0xffffd78b,DARK=0xe00e0d1d;
    interface Canvas extends Meter.Canvas {
        int width(String text);
        void texture(String name,int x,int y,int w,int h);
    }
    static final class View {
        Kind kind;
        int id,report,focus,mode,start,tick,impact;
        double x,y,z,health,trail;
        String note="",caption="",hpText="",attack="",timer="",plate="";
        boolean mini,en;
        Cue cast;
        int stage,school,warn,span;
        int nextDrum=-1,standing=-1;
        void offer(BossGauge hud,Object world,Kind kind,int id,int report,int focus,String note,
                   int mode,int start,int tick,Cue c,double x,double y,double z,float hp,float maxHP){
            double ratio=maxHP>0?min(1,max(0,hp/maxHP)):0;
            if(this.kind!=kind||health<ratio)trail=ratio;
            if(this.kind==kind&&ratio<health)impact=tick;
            if(tick-impact>5)trail=max(ratio,trail-.024);
            this.health=ratio;
            this.kind=kind;this.id=id;this.report=report;this.focus=focus;this.note=note;
            this.x=x;this.y=y;this.z=z;this.mode=mode;this.cast=c;this.start=start;this.tick=tick;
            this.mini=kind.rank.equals("mini");
            if(hp>0&&(mode&Battle.SHADE)==0)hud.submit(world,this);
        }
        int time(int now){
            if(cast==null)return 0;
            int local=now-start-cast.wind;
            return local>=0?local+cast.resume:local;
        }
        double score(int player,int picked,int party,double a,double b,double h,boolean last){
            boolean member=linked(report)?focus!=0&&focus==party:focus==player;
            boolean aiming=id==picked;
            double u=x-a,v=y-b,w=z-h;
            double d=u*u+v*v+w*w;
            if(mini&&!member&&!aiming||d>(member?4096:aiming?1600:1024))return -1;
            return (member?300:0)+(aiming?125:0)+(last?25:0)+(cast!=null?12:0)
                   +(mini?0:10)+64-sqrt(d);
        }
        private void clock(int t){
            warn=span=0;timer="";
            if(cast==null||t>=cast.duration)return;
            int deadline=deadline(cast,t);
            warn=deadline&65535;span=deadline>>>16;
            if(warn>0)timer=seconds(warn,en);
        }
        void update(int now,boolean english){
            en=english;
            int t=time(now);
            int total=hp(report);
            if(total<1)total=kind.hp;
            int current=max(1,(int)ceil(total*health-.00005));
            hpText=mini?current+"":current+" / "+total;
            stage=phase(report);
            school=kind.group;
            if(cast!=null&&Convergence.school(cast)){
                int mark=Convergence.sign(cast.action,t);
                if(mark>=0)school=mark;
            }
            plate="battle/"+(mini?"minor":"crest")+school;
            clock(t);
            nextDrum=standing=-1;
            attack=cast==null?"":BattleWords.move(cast,en);
            if(cast!=null&&cast.action!=Cue.PHASE&&cast.has(Cue.ENRAGED))attack+=" +20%";
            int wait=warmup(report);
            if(wait>0){
                caption=(en?"Gathering • ":"Сбор • ")+wait+(en?"s":" с");
            }else if((mode&Finale.ERASED)!=0){
                caption=en?"Ward 80% • restore the signs":"Щит 80% • восстановите знаки";
            }else if(weak(report)&&kind.rank.equals("final")){
                caption=(en?"Core • damage +":"Ядро • урон +")+(stage==4?25:20)+"%";
            }else if(cast!=null&&cast.move.shape.equals("rhythm")){
                nextDrum=Japan.upcoming(cast,t);
                caption="";
            }else if(cast!=null&&cast.move.shape.equals("swap")){
                if(Sequence.contact(cast)<0)caption=BattleWords.caption("Подмена сорвана",en);
                else if(t<0&&cast.resume==0)caption=en?"Hit the marked double":"Ударьте отмеченную копию";
                else if(t<16)caption=en?"Leave the first circle":"Покиньте первый круг";
                else caption="";
            }else if(cast!=null&&t<lock(cast)&&lock(cast)!=0){
                caption=en?"Tracking your position":"Цель движется";
            }else if(cast!=null&&(Solar.flash(cast)||Solar.harvest(cast))){
                caption=Solar.tip(cast,t,en);
            }else{
                caption=BattleWords.caption(note,en);
            }
            if(wait>0&&detail(report)>0)
                caption+=(en?" • players ":" • участников ")+detail(report);
        }
    }

    static int lock(Cue c){return c.lock();}
    // Remaining ticks in the low word, total interval in the high word.
    // All cues are at most 1200 ticks. A zero result means no upcoming beat.
    static int deadline(Cue c,int t){
        if(c.move.shape.equals("rhythm"))return Japan.deadline(c,t);
        if(Sequence.contact(c)<0)return 0;
        if(t<0)return c.wind<<16|-t;
        if(t>=c.duration)return 0;
        int prev=0;
        for(int i=max(1,c.resume);i<c.duration&&i<=t+140;i++){
            if(!secondary(c,i))continue;
            if(i<=t)prev=i;
            else return (i-prev)<<16|(i-t);
        }
        return 0;
    }
    private static boolean secondary(Cue c,int tick){
        if(Convergence.school(c)){
            if(c.action==Convergence.ROOT_SPEAR)return tick==Convergence.SECOND;
            if(c.action==Convergence.GLASS_SUN)return tick==Convergence.NOON;
        }
        if(Solar.beat(c,tick))return true;
        return Sequence.signal(c,tick);
    }
    static String seconds(int ticks,boolean en){
        int n=(max(1,ticks)+1)/2;
        return (n/10)+(en?".":",")+(n%10)+(en?"s":"с");
    }
    private final ArrayList<View> ready=new ArrayList<>(4);
    private View chosen;
    private Object world;
    private void reset(Object scene){
        world=scene;
        ready.clear();chosen=null;
    }
    private void submit(Object scene,View v){
        if(scene!=world)reset(scene);
        ready.add(v);
    }
    View current(){return chosen;}
    void select(Object scene,int now,int player,int picked,int party,
                double x,double y,double z,boolean en,IntPredicate alive){
        if(scene==null||scene!=world){reset(scene);return;}
        View pick=null;
        double best=-1;
        for(int i=0;i<ready.size();i++){
            View v=ready.get(i);
            double score=v.score(player,picked,party,x,y,z,v==chosen);
            if(score<0||score<best||score==best&&pick!=null&&pick.id<v.id)continue;
            best=score;pick=v;
        }
        // A paused or tick-frozen scene can still be rendered.
        if(ready.isEmpty()&&chosen!=null&&
            chosen.score(player,picked,party,x,y,z,true)>=0)pick=chosen;
        ready.clear();
        chosen=pick!=null&&alive.test(pick.id)?pick:null;
        if(chosen!=null){
            // Both clients advance the level after ticking its entities.
            // Use the time that the floor and pose renderers will sample.
            chosen.tick=now;
            chosen.update(now,en);
            if(chosen.nextDrum>=0)chosen.standing=Japan.position(chosen.cast,x,z);
        }
    }

    static String fit(Canvas g,String text,int max){
        if(g.width(text)<=max)return text;
        int n=text.length();
        while(n>0&&g.width(text.substring(0,n))+g.width("..")>max)n--;
        return text.substring(0,n)+"..";
    }
    private static int tint(int rgb){return 0xff000000|rgb;}
    private static void strip(Canvas g,View v,int x,int y,int size,int h){
        int width=max(1,(int)round(size*v.health)),shadow=min(size,(int)round(size*v.trail));
        int low=GLASS[v.school],hi=GEMS[v.school];
        if(shadow>width)g.box(x+width,y,shadow-width,h,0xffffcea5);
        g.box(x,y,width,h,tint(low));g.box(x,y,width,1,tint(hi));
        g.box(x,y+h-1,width,1,tint((low&0xfefefe)>>>1));
        g.box(x+width-1,y,1,h,PAPER);
        for(int i=2;i<=4;i++){
            int split=v.kind.threshold(i);
            if(split<=0)continue;
            int px=x+(size*split+50)/100;
            g.box(px,y,1,h,0xff261739);
            g.box(px-1,y-1,3,1,GOLD);
            g.box(px,y,1,1,PAPER);
        }
    }
    private static void frame(Canvas g,View v,int center,int y){
        int w=v.mini?164:214,h=v.mini?24:28;
        int x=center-w/2;
        g.texture(v.plate,x,y,w,h);
        int right=x+w-16,top=y+6;
        int text=x+(v.mini?25:30);
        String phase=PHASE[v.stage];
        int hpX=right-g.width(v.hpText),phaseX=hpX-g.width(phase)-8;
        g.text(text,top,fit(g,BattleWords.name(v.kind,v.en),phaseX-text-4),PAPER);
        g.text(phaseX,top,phase,tint(GEMS[v.school]));
        g.text(hpX,top,v.hpText,GOLD);
        strip(g,v,x+(v.mini?22:26),y+(v.mini?15:16),v.mini?130:175,v.mini?3:6);
    }
    /** The warning is also a shape. A crystal means magic, a sword means
     * physical contact. The clock stays useful with sound turned off. */
    static void sigil(Canvas g,int x,int y,boolean star,int c){
        if(star){
            g.box(x+3,y,1,8,c);g.box(x,y+3,7,1,c);
            for(int i=0;i<2;i++){
                g.box(x+1+i*4,y+1,1,1,c);
                g.box(x+1+i*4,y+5,1,1,c);
            }
            g.box(x+2,y+2,3,3,c);g.box(x+3,y+3,1,1,PAPER);
        }else{
            for(int i=0;i<5;i++)g.box(x+5-i,y+i,2,2,c);
            for(int i=0;i<4;i++)g.box(x+i,y+3+i,1,1,PAPER);
            g.box(x,y+6,1,1,GOLD);
        }
    }
    private static int notice(Canvas g,View v,int center,int y,int bound){
        if(v.cast!=null){
            boolean magic=v.cast.magic()||v.cast.action==Cue.PHASE;
            int hue=magic?0xffef9aff:0xffffb75f;
            int right=v.timer.isEmpty()?0:g.width(v.timer)+11;
            String name=fit(g,v.attack,bound-29-right);
            int w=28+right+g.width(name),x=center-w/2;
            g.box(x+2,y,w-4,14,DARK);g.box(x,y+2,2,10,DARK);g.box(x+w-2,y+2,2,10,DARK);
            sigil(g,x+5,y+3,magic,hue);
            g.text(x+17,y+3,name,magic?0xffffdcff:0xffffe4b7);
            if(v.warn>0){
                g.text(x+w-6-g.width(v.timer),y+3,v.timer,v.warn<=10?0xffff9766:PAPER);
                int len=(int)ceil((w-8)*min(1,v.warn/(double)v.span));
                g.box(x+4,y+13,w-8,1,0xff50394c);
                g.box(center-len/2,y+13,len,1,hue);
            }
            y+=15;
        }
        if(v.nextDrum>=0)return drums(g,v,center,y);
        if(!v.caption.isEmpty()){
            String text=fit(g,v.caption,bound-12);
            int w=g.width(text),x=center-w/2;
            g.box(x-5,y,w+10,12,0xcf100f1c);
            g.text(x,y+2,text,GOLD);
            y+=13;
        }
        return y;
    }
    private static final String[] DRUMS={"battle/taiko_n","battle/taiko_e","battle/taiko_s","battle/taiko_w"};
    // North is always up as on the rehearsal map. The gold marker is
    // the viewer's sector, even after its impact. Textures carry shape
    // information for the default and reduced-flash palettes alike.
    private static int drums(Canvas g,View v,int center,int y){
        int n=Japan.beats(v.cast.phase),first=center-17*n;
        Language lang=v.en?Language.EN:Language.RU;
        g.box(first-2,y,n*34+3,18,DARK);
        for(int i=0;i<n;i++){
            int x=first+i*34;
            int k=Japan.sector(v.cast,i);
            boolean due=i==v.nextDrum,spent=i<v.nextDrum;
            if(due){
                g.box(x,y,32,18,0xffffda8b);
                g.box(x+1,y+1,30,16,0xff842d44);
            }
            if(spent)g.texture("battle/taiko_done",x+2,y+1,16,16);
            else g.texture(DRUMS[k],x+2,y+1,16,16);
            String dir=lang.dir(k);
            g.text(x+24-g.width(dir)/2,y+5,dir,spent?0xff94a3bd:due?0xffffffff:GOLD);
            if(k==v.standing){
                g.box(x+9,y+18,14,1,0xff170e21);
                for(int j=0;j<4;j++)g.box(x+12-j,y+18+j,8+j*2,1,0xff170e21);
                for(int j=0;j<3;j++)g.box(x+15-j*2,y+18+j,2+j*4,1,GOLD);
            }
        }
        return y+23;
    }
    private static void side(Canvas g,int x,int y,String icon,String label,int value,int color){
        g.box(x+2,y,73,18,DARK);
        g.box(x,y+2,2,14,DARK);
        g.box(x+74,y+1,1,16,color);
        g.texture(icon,x+3,y+3,12,12);
        g.text(x+18,y+3,fit(g,label+" "+value,53),PAPER);
        g.box(x+18,y+13,52,2,0xff46374d);
        if(value>0)g.box(x+18,y+13,(52*value+99)/100,2,color);
    }
    private static void pylons(Canvas g,View v,int x,int y){
        int lit=(v.mode>>>Finale.LIT)&Finale.ALL;
        int locked=(v.mode>>>Finale.STEP)&Finale.ALL;
        g.box(x+1,y,74,26,DARK);
        g.box(x,y+1,1,24,DARK);
        g.text(x+6,y+3,(v.en?"Signs ":"Знаки ")+Integer.bitCount(lit)+"/5",PAPER);
        for(int i=0;i<5;i++){
            int u=x+10+i*13,b=y+18;
            boolean charged=(lit&1<<i)!=0,blocked=(locked&1<<i)!=0;
            int color=charged?tint(GEMS[i]):blocked?0xffff8c56:0xffcbbac5;
            for(int j=-4;j<=4;j++){
                int length=4-abs(j);
                if(charged)g.box(u-length,b+j,2*length+1,1,color);
                else if(blocked){
                    g.box(u+j,b+j,1,1,color);
                    g.box(u-j,b+j,1,1,color);
                }else{
                    g.box(u-length,b+j,1,1,color);
                    g.box(u+length,b+j,1,1,color);
                }
            }
            if(charged)g.box(u-1,b-1,2,2,0xffffffff);
        }
    }
    int indicators(Canvas g,int width,int y,int gaze,boolean en){
        if(width<224)return y;
        int x=width-81;
        if(gaze>0){
            side(g,x,y,"battle/gaze",en?"Gaze":"Взгляд",min(100,gaze),gaze<75?0xff94e7ff:0xffff925e);
            y+=20;
        }
        View v=chosen;
        if(v==null)return y;
        if(v.kind.id.equals("sekhmet")&&warmup(v.report)==0){
            side(g,x,y,"battle/fury",en?"Fury":"Ярость",min(100,detail(v.report)),0xffff9a5c);
            y+=20;
        }
        if(v.kind.rank.equals("final")&&(v.mode&Finale.FALL)==0&&
                ((v.mode&Finale.ERASED)!=0||(v.mode>>Finale.LIT&Finale.ALL)!=0)){
            pylons(g,v,x,y);
            y+=28;
        }
        return y;
    }
    int draw(Canvas g,int w,int height,int occupied){
        View v=chosen;
        if(v==null||w<224)return 0;
        int top=3+occupied;
        frame(g,v,w/2,top);
        return notice(g,v,w/2,top+(v.mini?24:28),min(255,w-16));
    }
}
