package dev.echopantheons;

import java.util.*;
import java.io.*;

/** A single cosmetic event with two world-space endpoints. The server decides
 * every hit and collision. Clients interpolate the mesh and draw the trail. */
final class Flourish {
    static final int WIND=0,FLY=1,BACK=2,BURST=3,ARC=4,BEAM=5,WAVE=6,DASH=7,DECOY=8,WARD=9,THORN=10,STOP=11,CANCEL=12,REBOUND=13,STORM=14;
    final String key;
    final int kind,duration;
    final double x,y,z,a,b,c;
    final long start;
    int owner;
    boolean fromLeft; // Render snapshot only. Never transmitted or trusted for gameplay.
    Flourish(String id,int kind,long time,int duration,double x,double y,double z,double a,double b,double c){
        if(!Content.ITEMS.containsKey(id)||kind<0||kind>STORM||kind==STORM&&!id.equals(Ritual.STORM)||duration<1||duration>200||
            ((kind==FLY||kind==BACK||kind==STOP)&&!missile(id))||
            !Double.isFinite(x+y+z+a+b+c)||Math.abs(a-x)+Math.abs(b-y)+Math.abs(c-z)>100)
            throw new IllegalArgumentException("Invalid ability cue");
        this.key=id;this.kind=kind;this.start=time;this.duration=duration;
        this.x=x;this.y=y;this.z=z;this.a=a;this.b=b;this.c=c;
    }
    private static boolean missile(String key){
        return key.equals("mjolnir")||key.equals("gungnir")||key.equals("poseidon_trident")||key.equals("olympian_javelin");
    }
    static double speed(String key){
        switch(key){
            case "gungnir":return 2.35;
            case "mjolnir":return 1.56;
            case "olympian_javelin":return 2.1;
            case "poseidon_trident":return 1.85;
            default:throw new IllegalArgumentException(key);
        }
    }
    // Flight time has to agree with the server even when the last step
    // covers only a fraction of a block. Returns move back to a live hand.
    double progress(double age,double len){
        double ticks=age-start;
        if(kind==FLY)return Math.min(1,Math.max(0,ticks*speed(key)/Math.max(len,.001)));
        return Math.min(1,Math.max(0,ticks/duration));
    }
    Flourish at(double sx,double sy,double sz,double endX,double endY,double endZ){
        Flourish f=new Flourish(key,kind,start,duration,sx,sy,sz,endX,endY,endZ);
        f.owner=owner;return f;
    }
    byte[] encode(int entity){owner=entity;return encode();}
    byte[] encode(){
        try{
            ByteArrayOutputStream data=new ByteArrayOutputStream(96);
            DataOutputStream out=new DataOutputStream(data);
            out.writeUTF(key);out.writeInt(owner);out.writeByte(kind);out.writeLong(start);out.writeByte(duration);
            out.writeDouble(x);out.writeDouble(y);out.writeDouble(z);
            out.writeFloat((float)(a-x));out.writeFloat((float)(b-y));out.writeFloat((float)(c-z));
            return data.toByteArray();
        }catch(IOException e){throw new AssertionError(e);}
    }
    static Flourish decode(byte[] message){
        if(message.length>128)throw new IllegalArgumentException("Oversized cue");
        try{
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(message));
            String key=in.readUTF();int owner=in.readInt();int kind=in.readUnsignedByte();long t=in.readLong();int n=in.readUnsignedByte();
            double x=in.readDouble(),y=in.readDouble(),z=in.readDouble();
            Flourish f=new Flourish(key,kind,t,n,x,y,z,x+in.readFloat(),y+in.readFloat(),z+in.readFloat());
            f.owner=owner;
            if(in.available()!=0)throw new IOException();
            return f;
        }catch(IOException e){throw new IllegalArgumentException("Invalid cue",e);}
    }
}
