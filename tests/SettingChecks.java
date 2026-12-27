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
            prefs.adjust(MUSIC,-1);prefs.adjust(CONTRAST,1);
            prefs=new ClientPrefs();prefs.open(root.toFile());
            check(prefs.contrast()&&prefs.value(MUSIC)==30&&prefs.captions(),"save on client");
            prefs.refresh(true,true);check(prefs.steady()&&prefs.simple(),"fast graphics");
            prefs.adjust(DETAIL,-1);check(!prefs.simple(),"full graphics");
            Files.write(config,Arrays.asList("warnings=-9","music=a","effects=101","steady=0"));
            prefs.open(root.toFile());
            check(prefs.value(MUSIC)==35&&prefs.value(WARNINGS)==0&&prefs.value(EFFECTS)==100,"clamp");
            check(prefs.steady()&&!prefs.contrast(),"inherited hint");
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
    public static void main(String[] args)throws Exception{
        music();local();
        System.out.println("Local options, safe defaults, enter and return, fades, device loss and score handoff OK");
    }
}
