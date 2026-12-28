package dev.echopantheons;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.*;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.sound.PlaySoundEvent17;

/** Only the regular in-game score yields to a ritual. Never stop or alter
 * records, streams, menu sound or an event belonging to another mod. */
public final class Theme implements Score.Output {
    private static final class Track extends MovingSound {
        Track(ResourceLocation id,float gain){
            super(id);
            field_147666_i=ISound.AttenuationType.NONE;
            repeat=true;volume=gain;
        }
        public void update(){}
        void set(float value){volume=value;}
        void end(){donePlaying=true;}
    }
    private Track track;
    private ISound background;
    private final Score score=new Score();
    @SubscribeEvent public void onMusic(PlaySoundEvent17 event){
        if(event.category!=SoundCategory.MUSIC||event.result==null||event.sound!=event.result)return;
        ResourceLocation id=event.result.getPositionedSoundLocation();
        if(id.getResourceDomain().equals("minecraft")&&id.getResourcePath().startsWith("music.game")){
            if(score.active()&&playing())event.result=null;
            else background=event.result;
        }
    }
    private SoundHandler music(){return Minecraft.getMinecraft().getSoundHandler();}
    public void start(String id,float gain){music().playSound(track=new Track(RitualStream.event(music(),id),gain));}
    public void level(float gain){if(track!=null)track.set(gain);}
    public void stop(){
        if(track==null)return;
        track.end();music().stopSound(track);track=null;
    }
    public boolean playing(){return track!=null&&music().isSoundPlaying(track);}
    public void quiet(){
        if(background==null)return;
        if(music().isSoundPlaying(background))music().stopSound(background);
        background=null;
    }
    void tick(Minecraft client){
        boolean enable=client.thePlayer!=null&&client.thePlayer.isEntityAlive()&&
              client.gameSettings.getSoundLevel(SoundCategory.MUSIC)>0&&client.gameSettings.getSoundLevel(SoundCategory.MASTER)>0;
        score.tick(client.theWorld,enable?client.thePlayer.getEntityId():-1,Meter.encounter(),
                   BossGauge.CLIENT.current(),enable,this);
    }
}
