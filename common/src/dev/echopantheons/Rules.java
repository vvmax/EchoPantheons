package dev.echopantheons;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Server configuration. Defaults are conservative for established saves. */
public final class Rules {
    private final Properties config;
    private final boolean[] schools=new boolean[Content.SCHOOL.length];
    private final Map<String,Boolean> enabled=new HashMap<>();
    private final Map<String,Double> health=new HashMap<>(),damage=new HashMap<>();
    public final int frequency,dimension;
    public final boolean interworld,recover,pvp,wandering,breakDecor;
    public static final Rules DEFAULT=new Rules(new Properties());

    private Rules(Properties p){
        config=p;
        frequency=whole("structures.percent",100,0,100);
        dimension=whole("interworld.id",177,2,65535);
        interworld=flag("interworld.enabled",true);
        recover=flag("interworld.recovery",true);
        pvp=flag("abilities.pvp",false);
        wandering=flag("spawns.wandering",false);
        breakDecor=flag("arena.breakDecor",false);
        for(int i=0;i<schools.length;i++)schools[i]=flag("school."+Content.SCHOOL[i],true);
        for(Roster.Kind k:Roster.ALL.values()){
            boolean school=school(k.group);
            enabled.put(k.id,flag("mob."+k.id,true)&&school);
            health.put(k.rank,value("health."+k.rank,1,.1,10));
            damage.put(k.rank,value("damage."+k.rank,1,0,10));
        }
    }
    private boolean flag(String name,boolean fallback){
        config.putIfAbsent(name,String.valueOf(fallback));
        String raw=config.getProperty(name).trim();
        if("true".equalsIgnoreCase(raw))return true;
        if("false".equalsIgnoreCase(raw))return false;
        throw new IllegalArgumentException("Invalid EchoPantheons setting "+name+" (true or false)");
    }
    private int whole(String name,int fallback,int min,int max){
        config.putIfAbsent(name,String.valueOf(fallback));
        try{
            // Earlier builds wrote the two whole-number defaults using
            // Double.toString. Accept their exact integral form without
            // rounding fractions, or rewriting the administrator's file.
            String raw=config.getProperty(name).trim();
            int v=Integer.parseInt(raw.replaceFirst("\\.0+$",""));
            if(v>=min&&v<=max)return v;
        }catch(NumberFormatException ignored){}
        throw new IllegalArgumentException("Invalid EchoPantheons setting "+name+" (integer "+min+" to "+max+")");
    }
    private double value(String name,double fallback,double min,double max){
        config.putIfAbsent(name,String.valueOf(fallback));
        try{
            double v=Double.parseDouble(config.getProperty(name));
            if(Double.isFinite(v)&&v>=min&&v<=max)return v;
        }catch(NumberFormatException ignored){}
        throw new IllegalArgumentException("Invalid EchoPantheons setting "+name+" ("+min+" to "+max+")");
    }
    public boolean school(int index){
        return index==schools.length?interworld:index>=0&&index<schools.length&&schools[index];
    }
    public boolean enabled(String id){return Boolean.TRUE.equals(enabled.get(id));}
    public double health(Roster.Kind k,int difficulty){
        return health.get(k.rank)*(difficulty==1?.85:difficulty==3?1.15:1);
    }
    public double damage(Roster.Kind k,int difficulty){
        return damage.get(k.rank)*(difficulty==1?.75:difficulty==3?1.2:1);
    }
    public static Rules load(Path folder){
        Path path=folder.resolve("echopantheons.properties");
        Properties p=new Properties();
        try{
            Files.createDirectories(folder);
            boolean create=!Files.isRegularFile(path);
            if(!create)try(Reader r=Files.newBufferedReader(path,StandardCharsets.UTF_8)){p.load(r);}
            Rules result=new Rules(p);
            if(create)try(Writer w=Files.newBufferedWriter(path,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW)){
                p.store(w,"Echo Pantheons. Restart after changes. Keep the saved dimension id.");
            }
            return result;
        }catch(IOException ex){throw new IllegalStateException("Cannot read EchoPantheons configuration "+path,ex);}
    }
}
