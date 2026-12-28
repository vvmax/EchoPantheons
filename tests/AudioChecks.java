package dev.echopantheons;

import java.io.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.nio.*;
import java.nio.file.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class AudioChecks {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static String read(String path)throws IOException{return new String(Files.readAllBytes(Paths.get(path)),UTF_8);}
    static final String ASSETS="common/resources/assets/echopantheons/";
    static final Map<String,String> events=new HashMap<>();
    static void resources()throws IOException{
        String raw=read(ASSETS+"sounds.json");
        Pattern p=Pattern.compile("\"([a-z0-9._]+)\":\\{\"category\":\"[a-z]+\",\"subtitle\":\"subtitles\\.echopantheons\\.\\1\",\"sounds\":\\[\\{\"name\":\"echopantheons:([a-z0-9_]+)\"");
        Matcher matcher=p.matcher(raw);
        while(matcher.find())check(events.put(matcher.group(1),matcher.group(2))==null,matcher.group(1));
        check(events.size()+Score.TITLES.length==raw.split("\"sounds\"").length-1&&events.size()>700,"missing events");
        for(String key:Score.TITLES){
            check(raw.contains("\"music."+key+"\":{\"category\":\"music\",\"sounds\":[{\"name\":\"echopantheons:music/"+key+"\",\"stream\":true}]"),key+" needs streaming");
            Path path=Paths.get(ASSETS+"sounds/music/"+key+".ogg");
            byte[] binary=Files.readAllBytes(path);
            ByteBuffer file=ByteBuffer.wrap(binary).order(ByteOrder.LITTLE_ENDIAN);
            int i=27+(binary[26]&255);
            check(file.getInt(0)==0x5367674f&&binary.length>250000&&file.get(i+11)==2&&file.getInt(i+12)==32000,
                  "expected 32 kHz stereo "+key);
        }
        for(String sub:new String[]{"en","ru"}){
            String path="resources/assets/echopantheons/lang/"+sub+"_"+(sub.equals("en")?"us":"ru");
            String modern=read("modern/"+path+".json");
            String legacy=read("legacy/src/main/"+path.substring(0,path.length()-2)+path.substring(path.length()-2).toUpperCase(Locale.ROOT)+".lang");
            for(String key:events.keySet()){
                String label="subtitles.echopantheons."+key;
                check(modern.contains("\""+label+"\"")&&legacy.contains("\n"+label+"="),label);
            }
        }
        Set<String> sources=new TreeSet<>(events.values());
        for(String source:sources){
            byte[] binary=Files.readAllBytes(Paths.get(ASSETS+"sounds/"+source+".ogg"));
            ByteBuffer file=ByteBuffer.wrap(binary).order(ByteOrder.LITTLE_ENDIAN);
            check(file.getInt(0)==0x5367674f&&binary.length>2500,"bad page "+source);
            int i=27+(binary[26]&255);
            check(file.get(i)==1&&new String(binary,i+1,6,UTF_8).equals("vorbis")&&file.get(i+11)==1&&
                    file.getInt(i+12)==24000,"expected positional mono Vorbis "+source);
        }
        check(sources.size()==Objects.requireNonNull(new File(ASSETS+"sounds").list((d,n)->n.endsWith(".ogg"))).length,
              "unreachable sound");
        System.out.println(events.size()+" localized sound events, "+sources.size()+" mono Ogg files");
    }
    static void names()throws IOException{
        Set<String> ids=new HashSet<>();
        for(String line:read(ASSETS+"names.tsv").split("\n")){
            String[] row=line.split("\t",-1);
            Roster.Kind k=Roster.ALL.get(row[0]);
            check(k!=null&&k.moves.length==row.length-2&&ids.add(row[0]),row[0]);
            for(String s:row)check(!s.trim().isEmpty(),"empty translation "+k.id);
        }
        check(ids.size()==Roster.ALL.size(),"untranslated actors");
    }
    static void mapping(){
        for(Roster.Kind k:Roster.ALL.values()){
            for(String s:new String[]{"idle","hurt","end"})require(SoundKey.actor(k,s));
            if(!k.temper.equals("hostile")&&k.rank.equals("mob"))require(SoundKey.actor(k,"reply"));
            Set<String> preparations=new HashSet<>();
            for(int i=1;i<=k.moves.length;i++){
                Cue c=new Cue(k,i,1,0,10,60,8,1,0,3);
                String a=require(SoundKey.cast(c,true)),b=require(SoundKey.cast(c,false));
                check(preparations.add(a)&&!a.equals(b),k.id+" "+i);
            }
            if(k.elite)for(int i:new int[]{Cue.MELEE,Cue.PHASE,Cue.KNIFE}){
                if(i==Cue.KNIFE&&!k.id.equals("loki")&&!k.id.equals("leshy"))continue;
                Cue c=new Cue(k,i,2,0,10,60,8,1,0,3);
                require(SoundKey.cast(c,true));require(SoundKey.cast(c,false));
            }
        }
        for(Content.Def d:Content.ITEMS.values())if(d.cooldown>0)require("relic."+d.id);
        for(Chime c:Chime.values()){
            require(c.key);check(Chime.decode(c.encode())==c,"chime wire");
        }
        for(byte[] b:new byte[][]{{3,99},{1,0},{3},{3,0,0}}){
            try{Chime.decode(b);throw new AssertionError("invalid chime accepted");}
            catch(IllegalArgumentException correct){}
        }
    }
    static String require(String key){
        String file=events.get(key);check(file!=null,key);return file;
    }
    static final class Listener implements Soundscape.Player {
        final Object level=new Object();
        final Soundscape mix=new Soundscape();
        final Voice voice=new Voice(mix,709);
        final ArrayList<String> heard=new ArrayList<>();
        int count;
        double near;
        Listener(){flush();}
        public void play(Soundscape.Note n,float volume,double x,double y,double z){
            require(n.key);
            check(volume>0&&volume<=1&&Double.isFinite(x+y+z),"mix");
            heard.add(n.key);
            near=x;count++;
        }
        void flush(){
            count=0;mix.flush(level,0,0,0,this);
            check(count<=4,"too many starts");
        }
        int count(String key){return Collections.frequency(heard,key);}
        void on(Cue c,int tick){
            int start=Integer.MAX_VALUE-12;
            voice.tick(c.kind,start+tick+c.wind,start,c,0,0,0,0,5,0,0);flush();
        }
        void end(Cue c,int tick){
            int start=Integer.MAX_VALUE-12;
            voice.tick(c.kind,start+tick+c.wind,start,null,0,0,0,0,5,0,0);flush();
        }
    }
    static Cue move(String id,int index,int phase){
        return new Cue(Roster.ALL.get(id),index,phase,0,5,0,0,1,0,9);
    }
    static void timings(){
        for(Roster.Kind k:Roster.ALL.values())for(int i=1;i<=k.moves.length;i++){
            Cue c=move(k.id,i,1);
            if(c.move.shape.equals("swap"))c.point(4,-2);
            Listener l=new Listener();
            for(int t=-c.wind;t<c.duration;t++){
                l.on(t%3==0?Cue.decode(k,c.encode()):c,t);
                if(t<0)check(l.count(SoundKey.cast(c,false))==0,"premature contact "+k.id);
            }
            l.end(c,c.duration);
            check(l.count(SoundKey.cast(c,true))==1,k.id+" repeated onset");
            check(l.count(SoundKey.cast(c,false))>0,"silent strike "+k.id);
        }
        Listener l=new Listener();
        for(String id:new String[]{"dazhbog","ra","poludnitsa"}){
            Cue solar=move(id,3,2);
            Listener light=new Listener();
            for(int t=-solar.wind;t<solar.duration;t++)light.on(solar,t);
            check(light.count("combat.sun")==Solar.waves(solar)-1,"untimed solar pulse");
        }
        Cue c=move("athena",2,1);
        for(int t=-c.wind;t<2;t++)l.on(c,t);
        check(l.count("combat.lock")==1,"one lock");
        c=move("susanoo",3,2);l=new Listener();
        for(int t=-c.wind;t<c.duration;t++){
            l.on(c,t);if(t==14){l.on(c,9);l.on(c,14);}
        }
        check(l.count(SoundKey.cast(c,false))==8,"eight jaws");
        l=new Listener();l.on(c,79);
        check(l.heard.isEmpty(),"late spectator");
        l.on(c,104);
        check(l.heard.size()<=1,"caught up a backlog");
        c=move("raijin",2,2);
        c.resume=15;c.wind=5;l=new Listener();
        for(int t=-5;t<=18;t++)l.on(c,t);
        check(l.count(SoundKey.cast(c,false))==2,"resume suppresses missed beats");
        c=move("thor",Cue.PHASE,2);l=new Listener();
        l.on(c,-20);l.on(c,-1);l.end(c,0);
        check(l.count(SoundKey.cast(c,false))==1,"transition release");
        c=move("nameless",8,3);l=new Listener();
        for(int t=-c.wind;t<c.duration;t++)l.on(c,t);
        check(l.count("entity.nameless.strike.sundial")==1&&l.count("entity.nameless.tell.sundial")==1,"borrowed sun");
    }
    static void delayed(){
        for(Object[] test:new Object[][]{{"loki",3,16},{"mokosh",2,20},{"perun",2,36},{"runic_wolf",1,12},
                {"oni_chieftain",2,12},{"fujin",2,40},{"sobek",3,80}}){
            String id=(String)test[0];
            int at=(int)test[2];
            for(int gap=0;gap<=2;gap++){
                Cue c=move(id,(int)test[1],2);
                if(id.equals("loki")||id.equals("mokosh"))c.point(-6,3);
                if(id.equals("perun")){
                    for(int i=0;i<5;i++)c.point(i,0);
                    c.breakAt(4);c.duration=60;
                }
                Listener l=new Listener();
                String key=SoundKey.cast(c,false);
                for(int t=-c.wind;t<at;t++){
                    check((BossGauge.deadline(c,t)&65535)==(t<0?-t:at-t),id+" second clock "+t);
                    if(t<at-gap)l.on(c,t);
                    check(l.count(key)==0,id+" early impact "+t);
                }
                if(gap==0||at+1<c.duration)l.on(c,at);
                else l.end(c,at+1-gap);
                l.end(c,c.duration);
                check(l.count(key)==1,id+" missing or repeated contact "+gap+" "+l.heard);
                if(id.equals("loki"))check(l.count("combat.escape")==1,"missing swap");
                if(id.equals("mokosh"))check(l.near<0,"knot sound follows actor");
            }
        }
        for(String id:new String[]{"loki","mokosh"}){
            Cue c=move(id,id.equals("loki")?3:2,2);
            c.point(-8,0);
            Listener l=new Listener();
            l.on(c,-9);
            c.breakAt(0);
            for(int t=0;t<c.duration;t++){
                check(BossGauge.deadline(c,t)==0,"cancelled countdown "+id);
                l.on(c,t);
            }
            l.end(c,c.duration);
            check(l.count(SoundKey.cast(c,false))==0,"cancelled strike "+id);
        }
        Cue c=move("loki",3,1);
        c.point(4,4);c.resume=9;c.wind=20;
        Listener l=new Listener();
        for(int t=-20;t<=7;t++)l.voice.tick(c.kind,t,-20,c,0,0,0,0,-12,0,8);
        l.flush();
        check(l.near>0&&l.count("combat.escape")==0&&l.count(SoundKey.cast(c,false))==1,"resumed blast position");
    }
    static void missingFrame(){
        for(int lag=0;lag<=2;lag++)for(int phase=1;phase<=2;phase++){
            Cue c=move("raijin",2,phase);
            Listener l=new Listener();
            for(int t=-c.wind;t<c.duration-1-lag;t++)l.on(c,t);
            l.end(c,c.duration-1-lag);l.end(c,c.duration);
            check(l.count(SoundKey.cast(c,false))==phase+2,"last drum was lost");
        }
        Cue c=move("raijin",2,1);Listener l=new Listener();
        l.on(c,-12);l.end(c,-8);
        check(l.count(SoundKey.cast(c,false))==0,"interrupted cast");
        l=new Listener();
        Roster.Kind k=Roster.ALL.get("satyr");
        for(int t=0;t<270;t++){
            int motion=t==0?0:t<118?Performance.signal(1,Performance.HELLO):Performance.signal(94,Performance.ACCEPT);
            l.voice.tick(k,t,0,null,t>=180&&t<190?190-t:0,Math.max(0,t-227),motion,0,1,1,1);l.flush();
        }
        check(l.count(SoundKey.actor(k,"reply"))==1&&l.count(SoundKey.actor(k,"idle"))==1&&
              l.count(SoundKey.actor(k,"hurt"))==1&&l.count(SoundKey.actor(k,"end"))==1,"social and idle cues");
    }
    static void budget(){
        Listener l=new Listener();
        for(int i=0;i<20;i++){
            for(Roster.Kind k:Roster.ALL.values())
                l.mix.submit(new Soundscape.Note(SoundKey.actor(k,"idle"),Soundscape.Bus.AMBIENT,0,.4f,1,17,5,0,0,false));
            if(i%4==0)l.mix.submit(new Soundscape.Note("combat.lock",Soundscape.Bus.TELL,9,.8f,1,32,28,0,0,false));
            for(Chime chime:Chime.values())l.mix.confirm(chime);
            l.flush();
        }
        check(l.heard.size()<=22&&l.count("combat.lock")==5,"sliding limit");
        l=new Listener();
        for(double x:new double[]{50,8,2,7})
            l.mix.submit(new Soundscape.Note("combat.lock",Soundscape.Bus.TELL,9,.81f,1,32,x,0,0,false));
        l.flush();check(l.count==1&&l.near==1,"nearest");
        l.mix.warnings=0;l.mix.effects=0;
        l.on(move("thor",2,1),-44);
        l.mix.confirm(Chime.WIN);l.flush();check(l.heard.size()==1,"volume");
        l.mix.confirm(Chime.WIN);l.mix.effects=1;l.mix.flush(new Object(),0,0,0,l);
        check(l.heard.size()==1,"wrong dimension");
        System.out.println("Onsets, releases, locks, resumed casts and overload limits OK");
    }
    public static void main(String[] args)throws Exception{
        resources();names();mapping();timings();delayed();missingFrame();budget();
    }
}
