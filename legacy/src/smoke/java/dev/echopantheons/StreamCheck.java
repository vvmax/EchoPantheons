package dev.echopantheons;

import java.net.URL;
import paulscode.sound.SoundBuffer;

/** Exercises the 1.7 decoder without a display or an OpenAL device. */
public final class StreamCheck {
    public static void main(String[] args){
        for(String title:Score.TITLES){
            URL url=StreamCheck.class.getResource("/assets/echopantheons/sounds/music/"+title+".ogg");
            RitualStream stream=new RitualStream();
            if(url==null||!stream.initialize(url))throw new AssertionError(title);
            try{
                long samples=0;
                // All loops are between 67 and 80 seconds. Decode across the
                // first seam to verify that the mixer never sees an empty read.
                for(int n=0;samples<82*32000&&n<180;n++){
                    SoundBuffer pcm=stream.read();
                    if(pcm==null||pcm.audioData==null||pcm.audioData.length==0)
                        throw new AssertionError(title+" stopped after "+samples+" frames");
                    samples+=pcm.audioData.length/4;
                    pcm.cleanup();
                }
                if(samples<82*32000)throw new AssertionError("short loop "+title);
            }finally{stream.cleanup();}
        }
        System.out.println("ECHO_FORGE_STREAM_PASS");
    }
}
