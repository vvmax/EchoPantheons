package dev.echopantheons;

import dev.echopantheons.Roster.Kind;
import static dev.echopantheons.SandboxWorld.*;
import static dev.echopantheons.JournalChecks.*;

public final class LanguageChecks {
    private static int reads,moves;
    private static void english(String s){
        for(int i=0;i<s.length();i++)if(Character.UnicodeBlock.of(s.charAt(i))==Character.UnicodeBlock.CYRILLIC)
            throw new AssertionError("Russian on an English page: "+s);
    }
    static void validate(Page message,Language lang){
        Page page=Page.decode(message.encode());
        check(page.english==(lang==Language.EN),"wrong language "+page.title);
        if(page.english){
            english(page.title);english(page.subtitle);
            for(Page.Row r:page.rows)english(r.text);
        }
        reads++;
    }
    static boolean has(Guest p,String text){
        for(Page.Row row:p.page.rows)if(row.text.equals(text))return true;
        return false;
    }
    private static void unlocks(Language lang){
        SandboxWorld w=new SandboxWorld();
        for(Kind k:Roster.ALL.values()){
            Guest p=w.guest();p.language=lang;
            Chronicle lore=Chronicle.page(k,lang);
            String key="creature:"+k.id;
            Journal.open(p,key,null);validate(p.page,lang);
            check(has(p,lore.advice)&&!has(p,lore.story),"before meeting "+k.id);
            for(int i=0;i<k.moves.length;i++)check(!has(p,lore.tactic(i)),"early tactic "+k.id);
            if(k.rank.equals("mini")){
                p.data().flag("hint."+k.id,true);
                Journal.open(p,key,null);
                check(has(p,lore.tactic(0))&&!p.data().observed(k.id,1),"lair hint "+k.id);
                for(int i=1;i<k.moves.length;i++)check(!has(p,lore.tactic(i)),"lair spoiler "+k.id);
                p.data().flag("hint."+k.id,false);
            }
            p.data().meet(k.id);
            if(k.moves.length>0)p.data().observe(k.id,k.moves.length);
            Journal.open(p,key,null);
            check(has(p,lore.story)!=k.elite,"after meeting "+k.id);
            check(p.page.rows.stream().noneMatch(r->r.kind==Page.REPLAY&&r.button<=-Cue.PHASE),"early extra "+k.id);
            for(int i=0;i<k.moves.length;i++)check(has(p,lore.tactic(i))==(i==k.moves.length-1),"observed "+k.id);
            p.data().win(k.id);
            Journal.open(p,key,null);validate(p.page,lang);render(p.page);
            check(has(p,lore.story),"after victory "+k.id);
            check(p.page.rows.stream().filter(r->r.kind==Page.REPLAY).count()==
                k.moves.length+(k.elite?1:0)+(k.decoys()?1:0),"victory replays "+k.id);
            for(int action:new int[]{Cue.MELEE,Cue.KNIFE})if(Rehearsal.available(k,action,1)){
                check(has(p,lang.extra(k,action))&&has(p,lang.timing(k,action)),"extra attack "+k.id);
                check(p.page.rows.stream().anyMatch(r->r.kind==Page.REPLAY&&r.button==-action),"extra button "+k.id);
            }
            for(int i=0;i<k.moves.length;i++){
                check(has(p,lore.tactic(i))&&has(p,lang.move(k,i)),"victory tactic "+k.id);
                String phases=lang.phases(k,i+1);
                if(!phases.isEmpty())check(has(p,phases),"phase label "+k.id);
                if(k.id.equals("anubis")&&i==2)
                    check(has(p,lang.tr("Замах 2,5 с, во второй фазе 3 с • базовый урон 4 • магия",
                        "Wind-up 2.5s, phase 2 3s • base damage 4 • magic")),"Anubis phase timing");
                if(k.id.equals("set")&&i==0)
                    check(has(p,lang.tr("Замах 1,3 с, во второй фазе 2,8 с • базовый урон 7",
                        "Wind-up 1.3s, phase 2 2.8s • base damage 7")),"Set phase timing");
                if(k.id.equals("zeus")&&i==2)
                    check(has(p,lang.tr("Замах 1,8 с, в связке 1 с (фазы 2, 3) • базовый урон 8 • магия",
                        "Wind-up 1.8s, as a follow-up 1s (phases 2, 3) • base damage 8 • magic")),"Zeus link");
                if(k.id.equals("hel")&&i==1)
                    check(has(p,lang.tr("Замах 1,8 с • призыв до 2, во второй фазе до 3",
                        "Wind-up 1.8s • summons up to 2, in phase 2 up to 3")),"Hel followers");
                if(k.id.equals("loki")&&i==0)
                    check(has(p,lang.tr("Замах 1,2 с • призыв до 3, во второй фазе до 4",
                        "Wind-up 1.2s • summons up to 3, in phase 2 up to 4")),"Loki copies");
                if(k.id.equals("ra")&&i==2)check(phases.equals(lang.tr("Фаза 2","Phase 2")),"noon");
                if(k.id.equals("nameless")){
                    check(phases.equals(i<5?lang.tr("Фазы 1, 2, 4","Phases 1, 2, 4"):lang.tr("Фаза 3","Phase 3")),"finale");
                    check(has(p,lang.tr("Замах 1,8 с, второй удар через 1,2 с • урон 6 + 9, всего до 12","Wind-up 1.8s, next hit after 1.2s • damage 6 + 9, up to 12")),"combo cap");
                    check(has(p,lang.tr("Знак 0,5 с + Замах 1,8 с • базовый урон 9 • магия","Sign 0.5s + Wind-up 1.8s • base damage 9 • magic")),"five signs");
                }
                moves++;
            }
        }
    }
    static void altars(Language lang){
        for(String id:Content.RITES.keySet()){
            SandboxWorld w=new SandboxWorld();
            Guest p=w.guest();p.language=lang;
            Archive.Site site=RitualChecks.prepare(w,p,id);
            p.position=site.pos.offset(1,1);
            Journal.open(p,"altar",site.pos);validate(p.page,lang);
            w.roof=!w.roof;w.rain=!w.rain;w.storm=!w.storm;
            java.util.Arrays.fill(p.counts,0);w.clock+=12000;
            Journal.open(p,"altar",site.pos);validate(p.page,lang);
        }
    }
    static void switchLocale(){
        SandboxWorld w=new SandboxWorld();Guest p=w.guest(),q=w.guest();
        Journal.open(p);validate(p.page,Language.RU);
        q.language=Language.EN;Journal.open(q);validate(q.page,q.language);
        p.language=Language.EN;click(p,"Первый призыв");validate(p.page,p.language);
        q.language=Language.RU;w.now++;Journal.click(q,q.page.nonce,Page.TAB+2);validate(q.page,q.language);
        check(!q.page.english&&q.page.title.equals("Бестиарий")&&p.page.title.equals("Thor"),"reader isolation");
    }
    public static void main(String[] args){
        for(Language lang:Language.values()){
            pages(lang);unlocks(lang);altars(lang);
            for(Content.Def d:Content.ITEMS.values()){
                check(!lang.item(d.id).equals(d.id),"untranslated "+d.id);
                if(lang==Language.EN)for(String line:lang.details(d,""))english(line);
            }
        }
        check(moves==330,"expected 165 hints per language, got "+moves);
        switchLocale();
        System.out.println("LANGUAGE_PASS pages="+reads+" tactics="+moves+" bytes="+largest);
    }
}
