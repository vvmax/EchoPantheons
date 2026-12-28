package dev.echopantheons;

import dev.echopantheons.Roster.Kind;
import static dev.echopantheons.SandboxWorld.*;
import static dev.echopantheons.Zones.*;
import java.util.*;

public final class RehearsalChecks {
    private static Rehearsal play(String key,int slot,int phase){
        return new Rehearsal(Roster.ALL.get(key),slot,phase,0);
    }
    private static void dates(){
        Rehearsal a=play("thor",1,1);
        for(int i=0;i<a.frames.size();i++){
            int t=i-a.wind;
            check((a.zone(i,0,6)==HAZARD)==(t>=4&&t<=6||t>=29&&t<=31),"hammer timing "+t);
            check(a.zone(i,.86,6)==VOID,"outside hammer");
            check(a.zone(i,0,5)==VOID||t>=0,"early hammer");
        }
        check(a.zone(a.wind+4,.85,6)==HAZARD,"edge hammer");
        Rehearsal mark=play("thor",3,2);
        check(mark.zone(mark.wind-1,-3,6)==VOID&&mark.zone(mark.wind,-3,6)==HAZARD,"second mark");
        Rehearsal swap=play("loki",3,2);
        check(swap.first.cue.marks==1&&swap.frames.get(swap.wind).x==-4,"missing exchange");
        check(swap.zone(swap.wind+15,0,0)==VOID&&swap.zone(swap.wind+16,0,0)==IMPACT,"late blast");
        Rehearsal hel=play("hel",3,2);
        check(hel.zone(hel.wind,-5,2)==VOID&&hel.zone(hel.wind+40,-5,2)==HAZARD&&
              hel.zone(hel.wind+40,0,7)==SAFE,"boundary switches");
        Rehearsal row=play("ares",3,2);
        check(row.frames.get(row.wind+128).cue.broken==0,"missing phalanx");
        Rehearsal scale=play("anubis",3,2);
        check(scale.wind==60&&scale.duration==120&&scale.first.cue.marks==3,"scales");
        Set<String> courses=new HashSet<>();
        for(int variant=0;variant<6;variant++){
            Rehearsal route=new Rehearsal(Roster.ALL.get("anubis"),3,2,variant);
            courses.add(route.order(Language.EN));
        }
        check(courses.size()==6,"repeated scale order "+courses);
        Rehearsal combo=play("nameless",8,3);
        check(combo.frames.get(combo.wind+60).cue.has(Cue.ECHO)&&!combo.first.cue.has(Cue.ECHO),"clock snapshots");
        for(int n=0;n<8;n++){
            Rehearsal beat=new Rehearsal(Roster.ALL.get("raijin"),2,2,n);
            int mask=0;
            for(int i=0;i<4;i++){
                int k=Japan.sector(beat.first.cue,i);
                mask|=1<<k;
                int[] point=Blueprint.CARDINAL[k];
                int tick=beat.wind+16*i;
                check(beat.zone(tick-1,point[0]*7,point[1]*7)==VOID,"early beat");
                check(beat.zone(tick,point[0]*7,point[1]*7)==HAZARD,"drum "+i);
            }
            check(mask==15,"missing cardinal");
        }
    }

    private static void chain(){
        int tested=0;
        for(String row:new String[]{"valkyrie_trial 1 2","leshy 2 1","embalmed_guardian 1 2","fujin 2 1",
                "amaterasu 2 1","zeus 2 3","poseidon 1 3"}){
            String[] parts=row.split(" ");
            int action=Integer.parseInt(parts[2]);
            Kind k=Roster.ALL.get(parts[0]);
            for(int phase=2;phase<=k.phase(0);phase++)if(Sequence.secondary(k,action,phase)){
                Duel f=new Duel(k.id);
                Rehearsal r=new Rehearsal(k,action,phase,Rehearsal.layouts(k,action,phase,false));
                f.at(0,(int)r.target);
                f.start(Integer.parseInt(parts[1]),phase);
                f.finish();f.next();
                Cue chained=f.b.cue();
                check(chained!=null&&chained.action==action&&chained.wind==r.wind&&chained.wind<chained.move.wind,"follow "+row);
                check(chained.flags==r.first.cue.flags&&chained.marks==r.first.cue.marks&&chained.duration==r.duration,"geometry "+row);
                tested++;
            }
        }
        check(tested==8,"continuation coverage");
    }
    private static void book(){
        for(Language lang:Language.values()){
            SandboxWorld w=new SandboxWorld();
            Guest p=w.guest();p.language=lang;
            Journal.open(p,"creature:thor",null);
            check(p.page.rows.stream().noneMatch(r->r.kind==Page.REPLAY),"spoiled hidden moves");
            p.data().observe("thor",1);
            Journal.open(p,"creature:thor",null);
            Page page=Page.decode(p.page.encode());
            check(page.rows.stream().filter(r->r.kind==Page.REPLAY).count()==1,"unexpected previews");
            Page.Row replay=page.rows.stream().filter(r->r.kind==Page.REPLAY).findFirst().get();
            check(replay.button==-1&&replay.icon.equals("thor"),"wrong index");
            for(int[] size:new int[][]{{320,240},{427,240},{550,350},{854,480}}){
                int width=size[0],height=size[1],x=(width-316)/2,y=(height-222)/2;
                BookView b=new BookView(page);
                JournalChecks.Layout g=new JournalChecks.Layout();
                b.draw(g,width,height,0,0);
                do{
                    for(int i=37;i<187&&!b.viewing();i++){
                        int result=b.click(x+192,y+i);
                        if(b.viewing())check(result<0&&result!=Page.BACK&&result!=Page.CLOSE,"remote click");
                    }
                    if(b.viewing()||b.scroll()==b.range())break;
                    b.turn(1);
                }while(true);
                check(b.viewing(),"not reachable");
                int saved=b.scroll();
                for(int[] xy:new int[][]{{22,90},{43,109},{68,110},{30,129},{40,148},
                    {130,108},{245,135},{262,148},{215,198}}){
                    int a=x+xy[0],v=y+xy[1];
                    b.draw(g,width,height,a,v);
                    int n=b.click(a,v);
                    check(n<0&&n!=Page.BACK&&n!=Page.CLOSE&&b.viewing(),"replay left book");
                    if(b.slider())b.drag(a+500,v-500);
                    b.tick();b.scroll(1);b.adjust(-1);b.first();b.last();
                }
                check(b.click(x+25,y+202)<0&&!b.viewing()&&b.scroll()==saved&&b.nonce()==page.nonce,"local back");
                check(!b.leavePanel(),"back twice");
            }
            check(BattlePage.open(new Page.Row(Page.REPLAY,"thor","",-4),false)==null,"invalid slot");
            check(BattlePage.open(new Page.Row(Page.REPLAY,"thor","",-Cue.KNIFE),false)==null,"no Thor decoy");
            check(BattlePage.open(new Page.Row(Page.REPLAY,"tyr","",-Cue.PHASE),false)==null,"phase as slot");
            BattlePage ui=BattlePage.open(replay,page.english);
            ui.click(256,150);check(ui.index()==34,"next contact");
            ui.click(256,150);check(ui.index()==59,"return contact");
            ui.click(256,150);check(ui.index()==34,"loop contact");
            ui.click(125,115);
            ui.click(256,150);check(ui.index()==34,"false danger");
            ui.click(254,129);ui.click(256,150);check(ui.index()==59,"reset target");
            ui.click(43,111);check(ui.index()==30,"seek");
            ui.adjust(0);ui.advance();check(ui.index()==30,"half speed");
            ui.advance();check(ui.index()==31,"advance");
            ui.adjust(0);ui.advance();ui.advance();check(ui.index()==31,"pause");
        }
    }

    public static void main(String[] args){
        int pairs=0,clips=0,frames=0;
        Set<String> missing=new TreeSet<>();
        BattleMap map=new BattleMap();
        for(Kind k:Roster.ALL.values()){
            for(int i=1;i<=k.moves.length;i++)for(int p=1;p<=k.phase(0);p++)if(k.inPhase(i,p)){
                pairs++;
                Set<Integer> previews=new HashSet<>();
                for(int v=0;v<Rehearsal.directions(k,i,p);v++){
                    Rehearsal a=new Rehearsal(k,i,p,v);
                    String label=k.id+" "+i+" "+p+" "+v;
                    check(a.frames.size()==a.wind+a.duration,label);
                    check(a.wind==Sequence.wind(k,i,p,a.follow),label+" wind");
                    if(a.follow){
                        check(a.wind<(k.moves[i-1].wind),label+" slow chain");
                        if(k.id.equals("zeus")||k.id.equals("poseidon")||k.id.equals("leshy"))
                            check(a.first.cue.has(Cue.ECHO),label+" missing follow-up");
                    }
                    check(a.bounds.side()<=40&&a.bounds.side()>=7,label+" scale "+a.bounds.side());
                    int ordinal=0,stamp=1;
                    map.fit(a.bounds);
                    boolean marked=false;
                    Set<Cue> snapshots=Collections.newSetFromMap(new IdentityHashMap<>());
                    for(Rehearsal.Frame f:a.frames){
                        check(f.cue!=null&&f.cue.phase==p&&f.cue.action==i,label);
                        check(f.time==ordinal-a.wind,label);
                        check(map.x(f.x)>=4&&map.x(f.x)<124&&map.z(f.z)>=4&&map.z(f.z)<124,"body clipped "+label);
                        check(f.time<0||f.time<f.cue.duration,label);
                        if(snapshots.add(f.cue))check(Cue.decode(k,f.cue.encode())!=null,label);
                        map.render(f,false);
                        if(Rehearsal.directions(k,i,p)>1)
                            stamp=31*stamp+Arrays.hashCode(map.pixels);
                        int n=map.picture.revision;
                        map.render(f,false);check(map.picture.revision==n,"paused texture");
                        for(int pixel:map.pixels){
                            check(pixel>>>24==255,"alpha");
                            if(pixel==BattleMap.FIRE||pixel==BattleMap.EMBER||pixel==BattleMap.SKY||pixel==BattleMap.MINT||
                               pixel==0xff89a8bf||pixel==0xffe6c696||pixel==0xffa4c0db||pixel==0xff845439)marked=true;
                        }
                        if(f.time==0){
                            map.render(f,true);check(map.picture.revision==n+1,"contrast");
                        }
                        ordinal++;frames++;
                    }
                    if(!marked)missing.add(label+" / "+a.first.cue.move.shape);
                    if(!previews.add(stamp))missing.add("repeat "+label+" / "+a.first.cue.move.shape);
                    clips++;
                }
            }
        }
        check(missing.isEmpty(),"missing or repeated diagrams "+missing);
        check(pairs==308&&clips==481,"attack / phase coverage "+clips);
        int extra=0;
        for(Kind k:Roster.ALL.values())for(int action:new int[]{Cue.MELEE,Cue.KNIFE})
            for(int p=1;p<=k.phase(0);p++)if(Rehearsal.available(k,action,p)){
                Rehearsal x=new Rehearsal(k,action,p,0);
                check(x.wind==x.first.cue.move.wind&&x.duration>0,"extra "+k.id);
                check((x.first.flags&Battle.SHADE)!=0==(action==Cue.KNIFE),"decoy "+k.id);
                extra++;
                frames+=x.frames.size();
            }
        check(extra==44,"extra moves "+extra);
        dates();chain();book();
        System.out.println("REHEARSAL_PASS "+pairs+" attacks by phase, "+clips+" recordings, "+extra+" extra, "+frames+" frames");
    }
}
