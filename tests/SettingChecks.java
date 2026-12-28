package dev.echopantheons;

import java.nio.file.*;
import java.util.*;
import static dev.echopantheons.ClientPrefs.Choice.*;
import static dev.echopantheons.SandboxWorld.check;

public final class SettingChecks {
    static final class Feed implements Score.Output {
        int count,stopped,quiet;
        String theme;
        boolean playing=true;
        float gain;
        public void start(String id,float volume){
            check(theme==null,"overlap");
            theme=id;count++;level(volume);
        }
        public void level(float g){check(g>0&&g<=1,"gain");gain=g;}
        public void stop(){theme=null;stopped++;}
        public void quiet(){quiet++;}
        public boolean playing(){return playing;}
    }
    static void music(){
        Feed out=new Feed();Object world=new Object();
        Score stream=new Score();
        for(int i=0;i<2000;i++)stream.run(world,3,.6f,false,out);
        check(out.count==1&&out.theme.equals("music.prow")&&out.gain==.6f,"stable track");
        for(int i=0;i<5;i++)stream.run(world,3,.6f,true,out);
        check(out.gain<.31f,"duck");
        for(int i=0;i<10;i++)stream.run(world,3,.6f,false,out);
        check(out.gain>.31f&&out.gain<.59f,"slow recovery");
        for(int i=0;i<6;i++)stream.run(world,-1,.6f,false,out);
        stream.run(world,3,.6f,false,out);
        check(out.count==1,"brief target loss");
        for(int i=0;i<60;i++)stream.run(world,2,.6f,false,out);
        check(out.count==2&&out.theme.equals("music.tide"),"switch");
        stream.run(world,2,0,false,out);
        check(out.theme==null&&!stream.active(),"music slider");
        out.playing=false;
        for(int i=0;i<200;i++)stream.run(world,1,.6f,false,out);
        check(out.count<=5,"broken resource throttled");
        out.playing=true;
        for(int i=0;i<90;i++)stream.run(world,5,.6f,false,out);
        check(out.theme.equals("music.eclipse"),"resource reload");
        stream.run(null,-1,1,false,out);
        check(out.theme==null,"disconnect");
    }
    static void local()throws Exception{
        Path root=Files.createTempDirectory("echo-options");
        Path config=root.resolve("config/echopantheons-client.properties");
        try{
            ClientPrefs prefs=new ClientPrefs();prefs.open(root.toFile());
            check(prefs.entrances(),"missing gathering default");
            new PreferencePage(prefs).click(275,174);
            prefs.adjust(MUSIC,-1);prefs.adjust(CONTRAST,1);
            prefs=new ClientPrefs();prefs.open(root.toFile());
            check(prefs.contrast()&&prefs.value(MUSIC)==30&&prefs.captions()&&!prefs.entrances(),"save on client");
            prefs.refresh(true,true);check(prefs.steady()&&prefs.simple(),"fast graphics");
            prefs.adjust(DETAIL,-1);check(!prefs.simple(),"full graphics");
            Files.write(config,Arrays.asList("warnings=-9","music=a","effects=101","steady=0"));
            prefs.open(root.toFile());
            check(prefs.value(MUSIC)==35&&prefs.value(WARNINGS)==0&&prefs.value(EFFECTS)==100,"clamp");
            check(prefs.steady()&&!prefs.contrast()&&prefs.entrances(),"inherited hint");
        }finally{
            Files.deleteIfExists(config);Files.deleteIfExists(root.resolve("config"));Files.deleteIfExists(root);
        }
        Page page=new Page();
        for(int i=0;i<30;i++)page.text("Journal "+i);
        BookView book=new BookView(page);
        JournalChecks.Layout g=new JournalChecks.Layout();
        for(boolean en:new boolean[]{false,true}){
            book.language(en);book.draw(g,320,240,1,1);
            book.scroll(45);int was=book.scroll();
            check(book.click(20,208)<0&&book.settings(),"enter");
            book.draw(g,320,240,2,2);
            book.scroll(12);book.adjust(-1);
            check(book.click(27,208)<0&&!book.settings()&&book.scroll()==was,"preserve");
            page.back=true;
            check(book.click(70,208)<0&&book.settings(),"gear");
            check(book.click(20,210)<0&&!book.settings()&&book.click(20,210)==Page.BACK,"back");
            page.back=false;
        }
    }
    private static void server()throws Exception{
        Path root=Files.createTempDirectory("echo-server-options");
        Path path=root.resolve("echopantheons.properties");
        try{
            Rules defaults=Rules.load(root);
            check(Files.isRegularFile(path)&&!defaults.breakDecor&&defaults.school(5),"server defaults");
            List<String> old=Arrays.asList("structures.percent=100.0","interworld.id=177.0");
            Files.write(path,old);
            Rules prior=Rules.load(root);
            check(prior.frequency==100&&prior.dimension==177&&Files.readAllLines(path).equals(old),"legacy defaults");
            for(String line:new String[]{"structures.percent=100.000000000000000001","interworld.id=NaN",
                    "structures.percent=1e2","interworld.id=177.8","interworld.id=1","structures.percent=-0.1",
                    "structures.percent=10.2","abilities.pvp=maybe","mob.odin=tru","school.norse= ",
                    "damage.god=NaN","health.god=0","health.god=Infinity","spawns.wandering=yes"}){
                Files.write(path,Collections.singletonList(line));
                try{
                    Rules.load(root);
                    throw new AssertionError("Invalid option accepted "+line);
                }catch(IllegalArgumentException ex){
                    check(ex.getMessage().contains(line.split("=")[0]),"diagnostic omits option");
                }
            }
            Files.write(path,Arrays.asList("school.norse= FaLse  ","mob.thor=TRUE","mob.veles=false",
                "interworld.enabled=false","interworld.id=184","arena.breakDecor=true","structures.percent=0",
                "health.god=2.5","damage.god=0"));
            Rules configured=Rules.load(root);
            check(configured.dimension==184&&configured.frequency==0&&configured.breakDecor,"rules binding");
            check(!configured.enabled("thor")&&!configured.enabled("nameless")&&!configured.school(5),"hierarchy");
            Roster.Kind k=Roster.ALL.get("mokosh");
            check(configured.enabled(k.id)&&configured.health(k,2)==2.5&&configured.damage(k,3)==0,"multipliers");
            guidance(configured);
            decor(configured);
        }finally{
            Files.deleteIfExists(path);Files.deleteIfExists(root);
        }
    }

    private static void guidance(Rules configured){
        BuildingChecks.TestLand w=new BuildingChecks.TestLand(){
            @Override public Rules rules(){return configured;}
        };
        SandboxWorld.Guest p=w.guest();
        Regions.Slot slot=new Regions.Slot(w.seed(),0,0,0,100);
        w.archive.global(slot.area).set("school",1);
        check(Regions.chooseSchool(w,slot,"taiga")==-1,"disabled district");
        check(Regions.choose(w,slot,0,true).isEmpty(),"disabled school builds");
        w.command("preview","camp_0_0");
        check(w.messages.size()==1&&!w.messages.get(0).contains("epstructure build"),"operator camp bypass");
        check(Regions.locate(p,0,true)==null,"disabled district hint");
        Archive.Row paused=w.archive.global(slot.key);
        paused.set("plan","thor");paused.set("origin",slot.pos(70).toString());paused.set("cursor",10);
        w.archive.builds.queue(slot);w.run();
        check(!paused.has("done")&&paused.number("cursor")==10&&w.blocks.isEmpty(),"resumed disabled structure");
        w.archive.remove(slot.key);
        w.archive.global(slot.area).set("school",2);
        Point q=slot.pos(70);
        w.archive.global(slot.key).flag("done",true);
        w.archive.global(slot.key).set("pos",q.toString());
        Archive.Site site=w.archive.register(q);
        site.set("school",2);site.set("type","mokosh");site.flag("natural",true);
        Regions.Bearing result=Regions.locate(p,1,true);
        check(result!=null&&result.certain&&result.pos.equals(q),"existing landmark lost at frequency 0");
        site.set("type","veles");
        check(Regions.locate(p,1,true)==null,"disabled site advertised");
        p.data().set("goal","thor");
        for(Language language:Language.values()){
            p.language=language;Journal.open(p);
            JournalChecks.render(p.page);LanguageChecks.validate(p.page,language);
            JournalChecks.find(p.page,language.tr("Дальше • ","Next • ")+language.mob(Roster.ALL.get("mokosh")));
            Journal.open(p,"rite:thor",null);
            check(LanguageChecks.has(p,language.tr("Отключено на сервере","Disabled by the server")),"missing server notice");
            for(Page.Row row:p.page.rows)check(!row.text.contains(language.tr("Закрепить","Pin to")),"pin disabled target");
            Journal.open(p,"intro",null);
            JournalChecks.find(p.page,language.tr("Тренировка • ","Practice • ")+language.mob(Roster.ALL.get("leshy")));
        }
        check(!p.data().defeated("thor")&&!p.data().known("veles"),"disabled entry granted a victory");
    }

    private static void decor(Rules configured){
        class SiteWorld extends BuildingChecks.TestLand {
            Rules settings=Rules.DEFAULT;
            @Override public Rules rules(){return settings;}
        }
        SiteWorld w=new SiteWorld();
        Point origin=SandboxWorld.CENTER;
        w.command("preview","mokosh");w.command("build","mokosh");
        Archive.Site s=w.archive.site(origin);
        check(s!=null&&s.has("decor"),"missing generated decorations");
        Point lamp=null;
        for(Map.Entry<Point,String> pair:w.blocks.entrySet())
            if(pair.getValue().equals("ritual_lamp")&&Monument.decoration(s,pair.getKey(),pair.getValue())){
                lamp=pair.getKey();break;
            }
        check(lamp!=null&&!Ritual.fixed(w,lamp),"allow removal outside fights");
        s.set("active",UUID.randomUUID().toString());
        w.archive.read(w.archive.snapshot());
        check(Ritual.fixed(w,lamp),"ornament not protected after reload");
        Point spare=origin.offset(-1,1);
        w.place(spare,"ritual_lamp",1);
        check(!Ritual.fixed(w,spare),"protected an ordinary lamp");
        w.settings=configured;
        check(!Ritual.fixed(w,lamp),"breakDecor ignored");
        check(Ritual.fixed(w,origin.offset(0,-3)),"breakDecor allowed ritual damage");
    }
    public static void main(String[] args)throws Exception{
        music();local();server();
        System.out.println("Local options, safe defaults, enter and return, fades, device loss and score handoff OK");
    }
}
