package dev.echopantheons;

import dev.echopantheons.mixin.VanillaMusic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;

final class Theme implements Score.Output {
    private static final class Track extends AbstractSoundInstance implements TickableSoundInstance {
        boolean done;
        Track(String key,float gain){
            super(EchoFabric.id(key),SoundSource.MUSIC,SoundInstance.createUnseededRandom());
            relative=true;attenuation=Attenuation.NONE;looping=true;volume=gain;
        }
        public void tick(){}
        public boolean isStopped(){return done;}
        void set(float value){volume=value;}
    }
    private final Score score=new Score();
    private Track track;
    private SoundManager music(){return Minecraft.getInstance().getSoundManager();}
    public void start(String id,float gain){music().play(track=new Track(id,gain));}
    public void level(float gain){if(track!=null)track.set(gain);}
    public void stop(){
        if(track==null)return;
        track.done=true;music().stop(track);track=null;
    }
    public boolean playing(){return track!=null&&music().isActive(track);}
    public void quiet(){
        var system=Minecraft.getInstance().getMusicManager();
        var background=((VanillaMusic)(Object)system).echopantheons$current();
        if(background==null)return;
        var id=background.getIdentifier();
        if(id.getNamespace().equals("minecraft")&&id.getPath().startsWith("music.game"))
            system.stopPlaying();
    }
    void tick(Minecraft client){
        boolean enable=client.player!=null&&client.player.isAlive()&&!client.player.isSpectator()&&
            client.options.getFinalSoundSourceVolume(SoundSource.MUSIC)>0;
        score.tick(client.level,enable?client.player.getId():-1,Meter.encounter(),BossGauge.CLIENT.current(),enable,this);
    }
}
