package dev.echopantheons;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Server configuration. Defaults are conservative for established saves. */
public final class Rules {
    private final Properties config;
    private final Map<String,Boolean> enabled=new HashMap<>();
    private final Map<String,Double> health=new HashMap<>(),damage=new HashMap<>();
    public final int frequency,dimension;
    public final boolean interworld,recover,pvp,wandering,breakDecor;
    public static final Rules DEFAULT=new Rules(new Properties());

    private Rules(Properties p){
        config=p;
        frequency=(int)value("structures.percent",100,0,100);
        dimension=(int)value("interworld.id",177,2,65535);
        interworld=flag("interworld.enabled",true);
        recover=flag("interworld.recovery",true);
        pvp=flag("abilities.pvp",false);
        wandering=flag("spawns.wandering",false);
        breakDecor=flag("arena.breakDecor",false);
        for(Roster.Kind k:Roster.ALL.values()){
            boolean school=k.group==5?interworld:flag("school."+Content.SCHOOL[k.group],true);
            enabled.put(k.id,flag("mob."+k.id,true)&&school);
            health.put(k.rank,value("health."+k.rank,1,.1,10));
            damage.put(k.rank,value("damage."+k.rank,1,0,10));
        }
    }
    private boolean flag(String name,boolean fallback){
        config.putIfAbsent(name,String.valueOf(fallback));
        return Boolean.parseBoolean(config.getProperty(name));
    }
    private double value(String name,double fallback,double min,double max){
        config.putIfAbsent(name,String.valueOf(fallback));
        try{
            double v=Double.parseDouble(config.getProperty(name));
            if(Double.isFinite(v)&&v>=min&&v<=max)return v;
        }catch(NumberFormatException ignored){}
        throw new IllegalArgumentException("Invalid EchoPantheons setting "+name+" ("+min+" to "+max+")");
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
