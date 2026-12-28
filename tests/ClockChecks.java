package dev.echopantheons;

import java.nio.ByteBuffer;
import static dev.echopantheons.SandboxWorld.check;

public final class ClockChecks {
    static final long MS=1_000_000L;
    static final class Reader extends SandboxWorld.Guest {
        byte[] response;
        int n;
        Reader(){super(new SandboxWorld());}
        @Override void meter(byte[] bytes){response=bytes;n++;}
    }
    static byte[] reply(int id,int server){
        return ByteBuffer.allocate(9).put(CombatClock.PACKET).putInt(id).putInt(server).array();
    }
    static void coldStart(){
        check(Traces.CLIENT.view().length==0,"effects list before joining");
        Traces.CLIENT.tick(null,0,x->false);
        check(Traces.CLIENT.view().length==0,"menu");
        CombatClock c=new CombatClock();
        check(c.poll(null,0,0,false)==0,"request without a world");
        Reader hero=new Reader();
        CombatClock.answer(hero,0,700);
        check(hero.n==0,"empty request");
        CombatClock.answer(hero,81,701);
        check(java.util.Arrays.equals(hero.response,reply(81,701)),"serial and server time");
        for(int i=1;i<=9;i++){
            hero.world.now++;
            CombatClock.answer(hero,81+i,701+i);
        }
        check(hero.n==1,"reply limit");
        hero.world.now++;
        CombatClock.answer(hero,110,711);
        check(hero.n==2,"reply quota");
    }
    static void replies(){
        CombatClock c=new CombatClock();
        Object w=new Object();
        check(c.poll(w,0,0,false)==0,"warm-up");
        int id=c.poll(w,5,250*MS,false);
        check(id!=0,"request");
        c.receive(w,6,290*MS,reply(id+1,7));
        check(c.advance(w)==0,"foreign sequence");
        c.receive(w,10,500*MS,reply(id,10));
        check(c.advance(w)==3,"symmetric delay");
        c.receive(w,10,520*MS,reply(id,17));
        check(c.advance(w)==3,"duplicate");
        int second=c.poll(w,25,1250*MS,false);
        c.receive(w,30,1500*MS,reply(second,30));
        int third=c.poll(w,45,2250*MS,false);
        c.receive(w,55,2750*MS,reply(third,62));
        check(c.advance(w)==3,"isolated delay spike");
        check(c.poll(w,56,2800*MS,false)==0,"idle cadence");
        int fourth=c.poll(w,65,3250*MS,false);
        c.receive(w,70,3500*MS,reply(fourth,70));
        check(c.poll(w,100,5000*MS,false)==0,"idle cadence");
        check(c.poll(w,145,7250*MS,false)==0,"idle cadence");
        int missed=c.poll(w,165,8250*MS,true);
        check(missed!=0,"next request");
        int replacement=c.poll(w,205,10250*MS,true);
        check(replacement!=0&&replacement!=missed,"retry");
        c.receive(w,206,10300*MS,reply(missed,205));
        c.receive(w,207,10350*MS,reply(replacement,Integer.MIN_VALUE+207));
        check(c.advance(w)==3,"old or implausible reply");
        Object next=new Object();
        c.poll(next,0,9400*MS,true);
        check(c.advance(w)==0&&c.advance(next)==0,"new world");
        c.receive(next,6,9700*MS,reply(replacement,7));
        check(c.advance(next)==0,"reply after travel");
    }
    static void frozenCast(){
        CombatClock c=CombatClock.CLIENT;
        Object level=new Object();
        c.poll(level,Integer.MAX_VALUE-8,0,true);
        int request=c.poll(level,Integer.MAX_VALUE-3,250*MS,true);
        c.receive(level,Integer.MIN_VALUE,450*MS,reply(request,Integer.MIN_VALUE+2));
        check(c.advance(level)==4,"wrap");
        Traces t=Traces.CLIENT;
        Cue cast=AudioChecks.move("thor",3,1);
        int stamp=Integer.MIN_VALUE+1;
        Traces.Frame f=t.watch(level,5,cast.kind,stamp,cast.encode());
        check(f.start==stamp-4&&f.time(stamp)==4-cast.wind,"offset sign");
        // New samples must not play another warning or duplicate contact.
        request=c.poll(level,Integer.MIN_VALUE+16,1250*MS,true);
        c.receive(level,Integer.MIN_VALUE+17,1270*MS,reply(request,Integer.MIN_VALUE+17));
        check(c.advance(level)==2,"new offset");
        cast.add(cast.x+3,cast.z-1);
        Traces.Frame g=t.watch(level,5,cast.kind,stamp,cast.encode());
        check(g!=f&&g.start==f.start&&g.time(stamp)==f.time(stamp),"retarget rewound clock");
        check(g==t.watch(level,5,cast.kind,stamp,cast.encode()),"changed stable cue");
        check(t.watch(level,5,cast.kind,stamp,"")==null,"strike ended");
        check(t.watch(level,5,cast.kind,stamp+100,cast.encode()).start==stamp+98,"second strike");
        t.tick(null,0,x->false);
        c.poll(null,0,0,false);
    }
    public static void main(String[] args){
        coldStart();replies();frozenCast();
        System.out.println("Combat clock PASS empty menu, pacing, delayed replies, world time rollover and stable retargets");
    }
}
