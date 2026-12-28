package dev.echopantheons;

import java.nio.ByteBuffer;

/**
 * Small, bounded estimate of the difference between the level clock a client
 * sees and the server tick currently executing. A sample is requested on the
 * client tick thread. The response echoes only an opaque sequence number and
 * the server's own tick. A client never supplies action or collision times.
 */
final class CombatClock {
    static final CombatClock CLIENT=new CombatClock();
    static final byte PACKET=5;
    private static final long TICK=50_000_000L;
    private final int[] window=new int[3];
    private int count,index,lead,last,serial,pending,due;
    private long sent;
    private Object scene;

    // One outstanding request. Keep sampling infrequently while exploring so
    // the first warning on entering a fight already has a clock estimate.
    int poll(Object world,int tick,long nanos,boolean fighting){
        if(world==null||scene!=world||tick-last< -5||tick-last>80){
            scene=world;count=index=pending=lead=0;due=tick+5;
        }
        last=tick;
        if(world==null||tick-due<0)return 0;
        if(pending!=0&&nanos-sent<1_000_000_000L)return 0;
        if(++serial==0)serial++;
        sent=nanos;pending=serial;due=tick+(count<3?20:fighting?40:100);
        return serial;
    }
    int advance(Object world){return world==scene?lead:0;}
    void receive(Object world,int tick,long nanos,byte[] wire){
        if(wire.length!=9||wire[0]!=PACKET)throw new IllegalArgumentException("Invalid combat clock");
        ByteBuffer data=ByteBuffer.wrap(wire);
        int sequence=data.getInt(1);
        if(scene!=world||world==null||pending==0||sequence!=pending)return;
        long elapsed=nanos-sent;
        pending=0;
        if(elapsed<0||elapsed>800_000_000L)return;
        // The server timestamps replies on its tick thread. Attribute half
        // of a round trip to the return path. Use the same signed subtraction
        // as a cue, including at the low 32-bit world time rollover.
        int difference=data.getInt(5)-tick;
        if(Math.abs((long)difference)>12)return;
        int offset=difference+(int)((elapsed+TICK)/(2*TICK));
        window[index]=Math.min(6,Math.max(0,offset));
        index=(index+1)%3;
        if(count<3)count++;
        if(count==1)lead=window[0];
        else if(count==2)lead=(window[0]+window[1]+1)/2;
        else lead=window[0]+window[1]+window[2]-Math.max(window[0],Math.max(window[1],window[2]))
            -Math.min(window[0],Math.min(window[1],window[2]));
    }
    static void answer(Hero viewer,int serial,int tick){
        if(serial==0)return;
        Condition c=viewer.state();
        long now=viewer.now();
        if(now<c.nextClock)return;
        c.nextClock=now+10;
        viewer.meter(ByteBuffer.allocate(9).put(PACKET).putInt(serial).putInt(tick).array());
    }
}
