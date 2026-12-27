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
        check(events.size()==raw.split("\"sounds\"").length-1&&events.size()>700,"missing events");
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
    public static void main(String[] args)throws Exception{
        resources();names();mapping();
    }
}
