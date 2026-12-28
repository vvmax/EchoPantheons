package dev.echopantheons;

import java.net.URL;
import net.minecraft.client.audio.*;
import net.minecraft.util.ResourceLocation;
import paulscode.sound.SoundBuffer;
import paulscode.sound.SoundSystemConfig;
import paulscode.sound.SoundSystemException;
import paulscode.sound.codecs.CodecJOrbis;

/** Forge 1.7 normally drains all the OpenAL buffers before reopening an Ogg.
 * Rewind as the sound thread requests the next buffer, without changing its
 * queue settings, other codecs, or holding a decompressed track in memory. */
public final class RitualStream extends CodecJOrbis {
    private static final String FORMAT="echopantheonsloop";
    private static final String BANK="echopantheons_score";
    private URL source;
    private static boolean registered;

    @Override public boolean initialize(URL url){
        source=url;
        return super.initialize(url);
    }
    @Override public SoundBuffer read(){
        SoundBuffer data=super.read();
        if(data!=null||source==null||!super.endOfStream())return data;
        // Only one retry. A broken or empty pack entry must not stall audio.
        return super.initialize(source)?super.read():null;
    }
    @Override public void cleanup(){
        source=null;
        super.cleanup();
    }
    private static synchronized boolean register(){
        if(registered)return true;
        try{
            if(SoundSystemConfig.getCodec(FORMAT)!=null)return false;
            SoundSystemConfig.setCodec(FORMAT,RitualStream.class);
            registered=true;
            return true;
        }catch(SoundSystemException ex){return false;}
    }

    /** SoundManager uses the domain and path for resource lookup but the
     * string representation as a codec selector. Keep the pack's Ogg URL. */
    private static final class StreamPath extends ResourceLocation {
        StreamPath(ResourceLocation id){super(id.getResourceDomain(),id.getResourcePath());}
        @Override public String toString(){return super.toString()+"."+FORMAT;}
    }
    static ResourceLocation event(SoundHandler manager,String key){
        ResourceLocation normal=new ResourceLocation(Roster.DOMAIN,key);
        ResourceLocation loop=new ResourceLocation(BANK,key);
        SoundEventAccessorComposite event=manager.getSound(loop);
        final SoundEventAccessorComposite files=manager.getSound(normal);
        if(event==null||files==null||files.func_148721_a()==0||!register())return normal;
        if(event.func_148721_a()==0)event.addSoundToEventPool(new ISoundEventAccessor(){
            public int func_148721_a(){return 1;}
            public SoundPoolEntry func_148720_g(){
                SoundPoolEntry file=files.func_148720_g();
                if(file==SoundHandler.missing_sound||!file.func_148648_d())return file;
                return new SoundPoolEntry(new StreamPath(file.getSoundPoolEntryLocation()),
                    file.getPitch(),file.getVolume(),true);
            }
        });
        return loop;
    }
}
