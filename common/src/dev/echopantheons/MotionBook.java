package dev.echopantheons;

import java.io.*;
import java.util.*;
import static java.lang.Math.*;

/** Local joint rotations, pivot offsets and uniform scales keyed relative
 * to the moment of impact. Every rig uses its own bind order. Decoded once
 * on the client. A sampled frame shares two rows, even for a large boss. */
final class MotionBook {
    static final int COLUMNS=7;
    static final class Take {
        final short[] start;
        final BladeTrail[] trails;
        final float[] time;
        final float[][] data;
        final boolean linear;
        final float lead;
        Take(DataInputStream in,int bones)throws IOException{
            linear=in.readBoolean();lead=in.readUnsignedShort();
            int joints=in.readUnsignedByte(),frames=in.readUnsignedShort();
            if(joints<1||joints>bones||frames<2||frames>512)throw new IOException("Motion dimensions");
            start=new short[bones];Arrays.fill(start,(short)-1);
            for(int i=0;i<joints;i++){
                int k=in.readUnsignedByte();
                if(k>=bones||start[k]!=-1)throw new IOException("Duplicate or unknown motion joint "+k);
                start[k]=(short)(i*COLUMNS);
            }
            time=new float[frames];data=new float[frames][joints*COLUMNS];
            for(int i=0;i<frames;i++){
                time[i]=in.readShort()/16f;
                if(i>0&&time[i]<=time[i-1])throw new IOException("Unordered key");
                for(int j=0;j<data[i].length;j++){
                    int key=j%COLUMNS;
                    data[i][j]=in.readShort()/(key<3?20f:key==6?4096f:256f);
                }
            }
            trails=new BladeTrail[in.readUnsignedByte()];
            for(int i=0;i<trails.length;i++)trails[i]=new BladeTrail(in,bones);
        }
        Frame at(float t){
            if(t<time[0]||t>time[time.length-1])return null;
            int lo=0,hi=time.length-1;
            while(hi-lo>1){
                int mid=(lo+hi)>>>1;
                if(t<time[mid])hi=mid;else lo=mid;
            }
            float a=(t-time[lo])/(time[hi]-time[lo]);
            BladeTrail trail=null;
            for(BladeTrail edge:trails)if(edge.active(t)){trail=edge;break;}
            return new Frame(start,data[lo],data[hi],linear?a:a*a*(3-2*a),t,trail);
        }
    }
    static final class Frame {
        final short[] start;
        final float[] a,b;
        final float amount,tick;
        final BladeTrail trail;
        Frame(short[] index,float[] a,float[] b,float amount,float tick,BladeTrail trail){
            this.tick=tick;this.trail=trail;
            start=index;this.a=a;this.b=b;this.amount=amount;
        }
        boolean animates(int bone){return start[bone]>=0;}
        float read(int bone,int col){
            int i=start[bone]+col;
            return a[i]+(b[i]-a[i])*amount;
        }
    }
    private static final class Rig {
        final String[] names;
        final Take[] actions;
        Rig(DataInputStream in)throws IOException{
            names=new String[in.readUnsignedByte()];
            for(int i=0;i<names.length;i++)names[i]=in.readUTF();
            int count=in.readUnsignedByte();
            actions=new Take[128];
            for(int i=0;i<count;i++){
                int slot=in.readUnsignedByte();
                if(slot>=actions.length||actions[slot]!=null)throw new IOException("Unknown motion slot");
                actions[slot]=new Take(in,names.length);
            }
        }
    }
    private static final Map<String,Rig> CAST=new HashMap<>();
    static {
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(Roster.resource("motion.bin")))){
            if(in.readInt()!=0x45504132)throw new IOException("Motion header");
            int count=in.readUnsignedShort();
            for(int i=0;i<count;i++){
                String key=in.readUTF();
                if(!Roster.ALL.containsKey(key)||CAST.put(key,new Rig(in))!=null)
                    throw new IOException("Bad actor "+key);
            }
            if(in.read()!=-1)throw new IOException("Unexpected motion data");
        }catch(IOException exception){throw new ExceptionInInitializerError(exception);}
    }
    static void validate(Mesh mesh){
        Rig rig=CAST.get(mesh.key);
        if(rig==null)return;
        if(rig.names.length!=mesh.bones.size())throw new IllegalStateException(mesh.key+" joint count");
        for(int i=0;i<rig.names.length;i++)if(!rig.names[i].equals(mesh.bones.get(i).name))
            throw new IllegalStateException(mesh.key+" joint "+rig.names[i]);
    }
    static Take take(String id,int slot){
        Rig rig=CAST.get(id);
        return rig==null||slot<0||slot>=rig.actions.length?null:rig.actions[slot];
    }
    static int choose(Cue c,int action){
        if(c==null)return action;
        if(action==2&&c.kind.id.equals("raijin")){
            int pattern=2*(c.special&3)+(c.variant&1)+(c.phase>1?8:0);
            return pattern==0?2:60+pattern;
        }
        if(action==3&&c.kind.id.equals("hel")){
            boolean opposite=(((c.variant&1)==0?1:-1)*sin(c.turn))<0;
            if(c.phase>1)return opposite?63:62;
            if(opposite)return 61;
        }
        if(action==2&&c.kind.id.equals("tsukuyomi")&&c.phase>1)return 61;
        if(action==3&&c.kind.id.equals("susanoo")&&c.phase>1)return 61;
        if(c.phase>1&&(action==3&&c.kind.id.equals("anubis")||
                action==1&&(c.kind.id.equals("odin")||c.kind.id.equals("set")||c.kind.id.equals("sphinx_guardian"))))return 61;
        if(action==3&&c.kind.id.equals("ares")&&c.phase>1)return 61;
        if(action==2&&c.kind.id.equals("veles")&&c.phase>1)return 61;
        if(action==2&&c.kind.id.equals("stribog")&&(c.variant&1)!=0)return 61;
        return action;
    }
    // A wall shortens the flight, never the number of frames in a catch.
    static float local(String id,int slot,int duration,float t){
        if(t<0)return t;
        if(slot==1&&id.equals("hades"))return max(0,t+61-duration);
        if(slot==4&&id.equals("odin")&&duration<31){
            // Preserve the dismount even on a shorter pass at the rim.
            float scale=31f/max(1,duration);
            return t>=duration?31+t-duration:t*scale;
        }
        if(slot==1&&id.equals("thor")){
            if(t>=duration)return 36+t-duration;
            if(duration<13)return t*36/duration;
            if(t>=duration-8)return 36+t-duration;
            return min(t,12);
        }
        return t;
    }
    static Frame sample(String id,int slot,int wind,float tick){
        if(slot==0)return null;
        Take t=take(id,slot);
        if(t==null)return null;
        if(slot<110&&tick>t.time[t.time.length-1])tick=t.time[t.time.length-1];
        return t.at(tick<0&&wind>0?tick*t.lead/wind:tick);
    }
}
