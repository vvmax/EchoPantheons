package dev.echopantheons;

import dev.echopantheons.BossGauge.View;
import dev.echopantheons.Roster.Kind;

import java.util.*;
import static dev.echopantheons.BattleReport.*;
import static dev.echopantheons.SandboxWorld.check;

public final class GaugeChecks {
    static final class Screen implements BossGauge.Canvas {
        int w=320,h=240,plates;
        boolean english;
        final Set<String> textures=new HashSet<>();
        public int width(String text){return text.replaceAll("§.","").length()*6;}
        void bounds(int x,int y,int dx,int dy){
            check(x>=0&&y>=1&&dx>=0&&dy>0&&x+dx<=w&&y+dy<=h,"overflow "+x+" "+y+" "+dx+" "+dy);
        }
        public void icon(String key,int x,int y){bounds(x,y,16,16);}
        public void texture(String name,int x,int y,int dx,int dy){
            bounds(x,y,dx,dy);
            if(name.startsWith("battle/minor")||name.startsWith("battle/crest"))plates++;
            if(textures.add(name))check(getClass().getResource("/assets/echopantheons/textures/gui/"+name+".png")!=null,name);
        }
        public void text(int x,int y,String line,int color){
            bounds(x,y,width(line),8);
            if(english)check(!line.matches(".*[А-яЁё].*"),"untranslated "+line);
        }
        public void box(int x,int y,int dx,int dy,int color){bounds(x,y,dx,dy);}
    }
    static final Object level=new Object();
    static final BossGauge gauge=new BossGauge();
    static void offer(View v,String id,int n,int target,int mode,int dist,boolean linked){
        v.offer(gauge,level,Roster.ALL.get(id),n,pack(130,2,0,0,linked,false),target,"",
                mode,0,5,null,dist,0,0,60,130);
    }
    static View pick(int hover){
        gauge.select(level,5,20,hover,51,0,0,0,false,u->true);return gauge.current();
    }
    static void focus(){
        View a=new View(),b=new View(),c=new View();
        offer(a,"minotaur",1,-1,0,2,false);
        check(pick(-1)==null,"passive minotaur bar");
        offer(a,"minotaur",1,-1,0,2,false);
        check(pick(1)==a,"hover");
        offer(a,"minotaur",1,20,0,2,false);
        check(pick(-1)==a,"fighting");
        offer(b,"loki",2,51,Battle.SHADE,1,true);
        offer(a,"minotaur",1,20,0,2,false);
        check(pick(2)==a,"decoy focus");
        offer(c,"ra",3,51,0,28,true);
        offer(b,"loki",2,71,0,2,true);
        check(pick(2)==c,"participating before hover");
        offer(b,"loki",2,71,0,2,true);
        check(pick(-1)==b,"closest");
        offer(b,"loki",2,71,0,3,true);
        offer(c,"ra",3,65,0,2,true);
        check(pick(-1)==b,"focus thrashing");
        gauge.select(level,7,20,-1,51,0,0,0,false,u->true);
        check(gauge.current()==b,"tick freeze");
        gauge.select(level,5,20,-1,51,0,0,0,false,id->false);
        check(gauge.current()==null,"unloaded");
        offer(b,"loki",2,71,0,3,true);
        gauge.select(new Object(),5,20,2,51,0,0,0,false,id->true);
        check(gauge.current()==null,"dimension change");
    }
    static void readings(){
        int data=pack(6132,4,91,5,true,true);
        check(hp(data)==6132&&phase(data)==4&&detail(data)==91&&warmup(data)==5&&weak(data)&&linked(data),"wire");
        View a=new View();Kind k=Roster.ALL.get("raijin");
        Cue c=AudioChecks.move("raijin",2,2);
        for(int tick=-c.wind;tick<c.duration;tick++){
            a.offer(gauge,level,k,3,pack(4312,2,6,0,true,false),51,"",0,-c.wind,tick,c,1,1,1,250,1000);
            gauge.select(level,tick,20,3,51,0,0,0,true,id->true);
            check(a.hpText.equals("1078 / 4312"),"normalized HP");
            int next=tick<0?-tick:tick==48?0:16-tick%16;
            check(a.warn==next,"thunder beat "+tick);
        }
        c=AudioChecks.move("loki",3,1);
        c.point(4,-3);
        a.cast=c;a.start=-c.wind;a.kind=c.kind;
        a.update(-1,true);check(a.warn==1&&a.caption.contains("double"),"missing double");
        a.update(0,false);check(a.warn==16&&a.caption.contains("круг"),"no escape window");
        a.update(16,false);check(a.warn==0&&a.caption.isEmpty(),"late escape");
        c.resume=6;
        a.update(-10,true);check(a.caption.contains("circle"),"wrong resume counterplay");
        a.update(0,true);check(a.warn==10,"lost resume time");
        c.resume=0;c.broken=1;
        a.update(-4,true);
        check(a.warn==0&&a.caption.equals("Swap interrupted"),"lost interruption");
        c=AudioChecks.move("nameless",8,3);
        a.cast=c;a.start=-c.wind;a.kind=c.kind;
        a.update(59,true);check(a.school==2&&a.warn==45,"Japanese mirror");
        a.update(60,true);check(a.school==3&&a.warn==44,"Egyptian sun");
        check(BattleWords.caption("Барабаны  [ С ]   Ю   З",true).equals("Drums  [ N ]   S   W"),"directions");
    }
    static void largeParty(){
        for(int maximum:new int[]{0,1,1000,65535,65536,77625,131071,131072}){
            for(int stage=1;stage<=4;stage++)for(int n=0;n<128;n++){
                int wait=n%6;
                int packed=pack(maximum,stage,n,wait,(n&1)!=0,(n&2)!=0);
                check(packed>=0&&hp(packed)==Math.min(maximum,131071)&&phase(packed)==stage&&
                    warmup(packed)==wait&&detail(packed)==n&&linked(packed)==((n&1)!=0)&&
                    weak(packed)==((n&2)!=0),"large party report overlaps flags");
            }
        }
        View v=new View();Screen canvas=new Screen();
        v.offer(gauge,level,Roster.ALL.get("nameless"),8,pack(77625,4,8,0,true,true),51,
                "",0,0,9,null,0,0,0,1000,1000);
        gauge.select(level,9,20,8,51,0,0,0,false,u->true);
        check(gauge.current()==v&&v.hpText.equals("77625 / 77625"),"configured maximum");
        gauge.draw(canvas,320,240,0);
    }
    static void gathering(){
        EncounterChecks t=new EncounterChecks("sekhmet");
        t.world.guest();t.step();
        int n=info(t.life,t.battle);
        check(warmup(n)>0&&detail(n)==2,"gathering used fury");
        View v=new View();Screen g=new Screen();
        v.offer(gauge,level,t.kind,3,n,51,"",0,0,5,null,1,1,1,100,100);
        gauge.select(level,5,20,3,51,0,0,0,true,id->true);
        check(gauge.current()==v&&v.caption.contains("players 2"),"party counter");
        check(gauge.indicators(g,320,36,0,true)==36,"premature fury bar");
        for(int i=0;i<100;i++)t.step();
        n=info(t.life,t.battle);
        check(warmup(n)==0&&detail(n)==t.battle.fury(),"combat used party size");
        v.offer(gauge,level,t.kind,3,n,51,"",0,0,105,null,1,1,1,100,100);
        gauge.select(level,105,20,3,51,0,0,0,true,id->true);
        check(gauge.indicators(g,320,36,0,true)==56,"no fury bar");
    }
    static void layout(){
        Screen g=new Screen();int views=0;
        for(Kind k:Roster.ALL.values())if(k.elite)for(int slot=1;slot<=k.moves.length;slot++){
            View v=new View();int phase=k.phase(.1);
            Cue c=AudioChecks.move(k.id,slot,phase);
            int state=k.rank.equals("final")?Finale.ERASED|3<<Finale.LIT|8<<Finale.STEP:0;
            for(boolean en:new boolean[]{true,false})for(int tick:new int[]{-c.wind,-10,0,c.duration-2}){
                String note="Удерживайте ПКМ на погасшем светильнике";
                v.offer(gauge,level,k,3,pack(5200,phase,100,0,true,true),51,note,state,-c.wind,tick,c,
                        0,0,0,870,1000);
                gauge.select(level,tick,20,3,51,0,0,0,en,id->true);
                for(int width:new int[]{320,427,550,854}){
                    g.w=width;g.plates=0;g.english=en;
                    int y=gauge.draw(g,width,g.h,21);
                    check(g.plates==1,"missing crest "+k.id);
                    gauge.indicators(g,width,y+2,91,en);
                    views++;
                }
            }
        }
        View idle=new View();
        offer(idle,"nameless",4,51,0,20,true);
        check(pick(-1)==idle,"final");
        gauge.draw(g,g.w,g.h,0);
        check(g.textures.size()==13,"textures "+g.textures);
        System.out.println("Boss focus, cast deadlines, phase emblems, fury, pylon locks and "+views+" HUD layouts");
    }
    public static void main(String[] args){focus();readings();gathering();largeParty();layout();}
}
