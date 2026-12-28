package dev.echopantheons;

import java.util.*;

import static java.lang.Math.*;

/** Each client chooses its own audible scene. Submitted during client ticks and
 * flushed once after entities update. The dedicated server has no audio loop. */
final class Soundscape {
    static final Soundscape CLIENT=new Soundscape();
    enum Bus { AMBIENT,HIT,ITEM,NOTICE,STRIKE,TELL }
    interface Player {
        void play(Note sound,float volume,double x,double y,double z);
    }
    static final class Note {
        final String key;
        final double x,y,z;
        final float level,pitch,radius;
        final int priority;
        final Bus bus;
        final boolean friendly;
        Note(String key,Bus bus,int priority,float level,float pitch,float radius,
             double x,double y,double z,boolean friendly){
            this.key=key;this.bus=bus;this.priority=priority;this.level=level;this.pitch=pitch;this.radius=radius;
            this.x=x;this.y=y;this.z=z;this.friendly=friendly;
        }
        boolean warning(){return bus==Bus.TELL||bus==Bus.STRIKE;}
    }

    private static final int CAP=32,MAX_PLAYS=4;
    private final Note[] queued=new Note[CAP];
    private final double[] weights=new double[CAP];
    private final int[] budget=new int[20];
    private final String[] last=new String[32];
    private final int[] when=new int[32];
    private int size,frame,used,recent,lastAlert=-100;
    private double x,y,z;
    private Object world;
    float effects=1,warnings=1;

    private void reset(Object scene){
        world=scene;frame=recent=used=0;lastAlert=-100;
        Arrays.fill(last,null);Arrays.fill(budget,0);
        clear();
    }
    private void clear(){while(size>0)queued[--size]=null;}
    void submit(Note p){
        if(p.key.isEmpty())return;
        double dx=p.x-x,dy=p.y-y,dz=p.z-z,distance=dx*dx+dy*dy+dz*dz;
        double extent=p.radius*p.radius;
        if(p.radius>0&&distance>=extent)return;
        double w=p.priority+(p.radius==0?1:1-distance/extent);
        // Keep the closest or most important copy even in a dense pack.
        for(int i=0;i<size;i++)if(queued[i].key.equals(p.key)){
            if(weights[i]>=w)return;
            System.arraycopy(queued,i+1,queued,i,size-i-1);
            System.arraycopy(weights,i+1,weights,i,size-i-1);
            queued[--size]=null;
            break;
        }
        int j=size;
        if(size==CAP){
            if(w<=weights[size-1])return;
            j--;
        }else size++;
        while(j>0&&weights[j-1]<w){
            weights[j]=weights[j-1];queued[j]=queued[j-1];j--;
        }
        queued[j]=p;weights[j]=w;
    }
    void confirm(Chime chime){
        submit(new Note(chime.key,Bus.NOTICE,6,.58f,chime.pitch(),0,0,0,0,false));
    }
    void effect(Flourish f){
        String key=SoundKey.relic(f);
        if(key.isEmpty())return;
        boolean hit=f.kind==Flourish.BURST||f.kind==Flourish.STOP;
        submit(new Note(key,Bus.ITEM,hit?2:4,hit?.35f:.59f,1,hit?16:27,f.x,f.y,f.z,false));
    }
    private boolean repeated(Note p){
        for(int i=0;i<last.length;i++)
            if(p.key.equals(last[i])&&frame-when[i]<(p.bus==Bus.AMBIENT?24:4))return true;
        last[recent]=p.key;when[recent]=frame;
        recent=(recent+1)%last.length;
        return false;
    }
    boolean alert(){return frame-lastAlert<9;}
    void flush(Object scene,double x,double y,double z,Player player){
        if(scene!=world||scene==null){
            reset(scene);this.x=x;this.y=y;this.z=z;return;
        }
        this.x=x;this.y=y;this.z=z;
        frame++;
        int i=Math.floorMod(frame,budget.length);
        used-=budget[i];budget[i]=0;
        int plays=0;
        for(int j=0;j<size&&plays<MAX_PLAYS;j++){
            Note p=queued[j];
            float gain=p.warning()?warnings:effects;
            if(gain<=0)continue;
            if(p.bus==Bus.AMBIENT&&(plays>0||frame-lastAlert<36))continue;
            // Six starts per second are reserved for boss attacks even if
            // many players are activating relics or collecting rewards.
            int ceiling=p.priority>=7?22:p.warning()||p.priority>=6?16:11;
            if(used>=ceiling||repeated(p))continue;
            if(p.warning())lastAlert=frame;
            else if(frame-lastAlert<7&&p.priority<5)gain*=.61f;
            // Both native mixers attenuate linearly over sixteen blocks.
            // Expand the radius of warnings while retaining stereo direction.
            double scale=p.radius==0?0:16.0/p.radius;
            player.play(p,p.level*gain,x+(p.x-x)*scale,y+(p.y-y)*scale,z+(p.z-z)*scale);
            used++;budget[i]++;plays++;
        }
        clear();
    }
}
