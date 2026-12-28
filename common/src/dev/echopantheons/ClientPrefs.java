package dev.echopantheons;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import static java.lang.Math.*;
import static java.nio.file.StandardCopyOption.*;

/** Local presentation settings. No network traffic or changes to combat. */
final class ClientPrefs {
    enum Choice {
        WARNINGS(90),EFFECTS(85),MUSIC(35),CAPTIONS(true),CONTRAST(false),STEADY(false),DETAIL(0,2),ENTRANCES(true);
        final int initial,limit;
        Choice(int number,int limit){initial=number;this.limit=limit;}
        Choice(int n){this(n,100);}
        Choice(boolean b){this(b?1:0,1);}
        String key(){return name().toLowerCase(Locale.ROOT);}
    }
    static final Choice[] CHOICES=Choice.values();
    static final ClientPrefs LOCAL=new ClientPrefs();
    private final int[] values=new int[CHOICES.length];
    private Path file;
    private boolean fast,flashes;
    private volatile boolean simple,contrast,steady,captions,entrances;
    private volatile float music;
    boolean failed;
    ClientPrefs(){reset();apply();}
    void open(File directory){
        file=directory.toPath().resolve("config").resolve("echopantheons-client.properties");
        reset();failed=false;
        if(Files.isRegularFile(file))try(InputStream input=Files.newInputStream(file)){
            Properties settings=new Properties();
            settings.load(input);
            for(Choice key:CHOICES){
                String v=settings.getProperty(key.key());
                if(v==null)continue;
                try{set(key,Integer.parseInt(v.trim()));}
                catch(NumberFormatException ignored){/* Keep this setting's default. */}
            }
        }catch(IOException|IllegalArgumentException ex){failed=true;}
        apply();
    }
    void reset(){for(Choice c:CHOICES)set(c,c.initial);}
    int value(Choice c){return values[c.ordinal()];}
    void set(Choice c,int level){values[c.ordinal()]=max(0,min(c.limit,level));}
    void refresh(boolean fastGraphics,boolean hideFlash){
        if(fastGraphics==fast&&flashes==hideFlash)return;
        fast=fastGraphics;flashes=hideFlash;apply();
    }
    private void apply(){
        int quality=value(Choice.DETAIL);
        simple=quality==1||quality==0&&fast;
        contrast=value(Choice.CONTRAST)!=0;
        steady=value(Choice.STEADY)!=0||flashes;
        captions=value(Choice.CAPTIONS)!=0;
        entrances=value(Choice.ENTRANCES)!=0;
        music=value(Choice.MUSIC)*.01f;
        if(this==LOCAL){
            Soundscape.CLIENT.warnings=value(Choice.WARNINGS)*.01f;
            Soundscape.CLIENT.effects=value(Choice.EFFECTS)*.01f;
        }
    }
    boolean simple(){return simple;}
    boolean contrast(){return contrast;}
    boolean steady(){return steady;}
    boolean inherited(){return flashes;}
    boolean captions(){return captions;}
    boolean entrances(){return entrances;}
    float music(){return music;}
    void save(){
        apply();
        if(file==null)return;
        failed=false;
        Path next=null;
        try{
            Files.createDirectories(file.getParent());
            next=Files.createTempFile(file.getParent(),"echo-client-",".tmp");
            try(BufferedWriter writer=Files.newBufferedWriter(next)){
                writer.write("# Echo Pantheons | volume 0..100 | flags 0..1 | detail 0 auto, 1 light, 2 full\n");
                for(Choice c:CHOICES)writer.write(c.key()+"="+value(c)+"\n");
            }
            try{Files.move(next,file,REPLACE_EXISTING,ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException fallback){Files.move(next,file,REPLACE_EXISTING);}
        }catch(IOException ex){failed=true;}
        finally{
            try{if(next!=null)Files.deleteIfExists(next);}
            catch(IOException ex){failed=true;}
        }
    }
    void adjust(Choice c,int direction){
        int n=value(c),max=c.limit;
        if(max==100)set(c,n+direction*5);
        else set(c,Math.floorMod(n+direction,max+1));
        save();
        if(this==LOCAL){
            if(c==Choice.EFFECTS)Soundscape.CLIENT.confirm(Chime.ENTRY);
            if(c==Choice.WARNINGS)Soundscape.CLIENT.submit(new Soundscape.Note("combat.lock",
                Soundscape.Bus.TELL,9,.62f,1,0,0,0,0,false));
        }
    }
}
