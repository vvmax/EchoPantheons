package dev.echopantheons;

import java.io.*;
import java.util.*;
import static java.lang.Math.*;

/** Send a snapshot on a change, not a countdown packet each frame. Cooldown
 * deadlines are absolute world ticks. The client interpolates the bars. */
public final class Meter {
    private static final String[] NAMES={"Иней","Корни","Камень","Жар","Пелена","Блок","Отражение",
        "Стойка","Ответ","Гром","Попутный ветер","Планирование","Тень","Приманка","Ярость"};
    private static final String[] EN={"Frost","Roots","Stone","Heat","Dust","Block","Mirror",
        "Parry","Riposte","Storm","Tailwind","Gliding","Shadow","Decoy","Rage"};
    private static final int[] COLOR={0x8feaff,0xaccf70,0xd1cdda,0xff945d,0xecc087,0xffda73,
        0xaaffff,0xd3c2ff,0xffc660,0x77ddff,0x97ffda,0xaecfff,0xc890ff,0xfc94cb,0xfa7558};
    final String key,weapon;
    final int wear,gaze,rage,encounter;
    final long rest,charge,guard;
    final long[] ends;
    final boolean spent;
    private static final Meter NONE=new Meter("","",0,0,0,0,0,0,new long[NAMES.length],false,0);
    private static volatile Meter current=NONE;
    Meter(String key,String weapon,int wear,int gaze,int rage,long rest,long charge,long guard,long[] ends,boolean spent,int encounter){
        this.encounter=encounter;this.key=key;this.weapon=weapon;this.wear=wear;this.gaze=gaze;this.rage=rage;
        this.rest=rest;this.charge=charge;this.guard=guard;this.ends=ends;this.spent=spent;
    }
    static void send(Hero p){
        Condition c=p.state();long now=p.now();
        if(now<c.nextMeter)return;
        c.nextMeter=now+4;
        String key=p.data().charm(),weapon=p.hand();
        Content.Def d=Content.ITEMS.get(weapon);
        long guard=d!=null&&d.shield()?p.data().time("cd.shield"):0;
        long charge=d==null||d.cooldown<=0||d.charm()?0:p.data().time("cd."+weapon);
        long rest=key.isEmpty()?0:p.data().time("cd."+key);
        if(guard<=now)guard=0;
        if(charge<=now)charge=0;
        if(rest<=now)rest=0;
        if(charge==0&&guard==0)weapon="";
        Meter prev=c.lastMeter;
        int encounter=p.data().get("encounter").hashCode();
        if(prev==null&&Honors.worn(p.data()))p.honor(true);
        int wear=p.data().number("wear"),gaze=(int)ceil(c.gaze);
        boolean spent=p.data().get("mark").equals("spent");
        long[] end=c.times;
        end[0]=c.ice;end[1]=c.root;end[2]=c.stone;end[3]=c.heat;
        end[4]=c.veil;end[5]=p.guarding()?now+60-c.held:0;end[6]=c.reflect;
        end[7]=c.parry;end[8]=c.riposte;end[9]=c.storm;end[10]=c.tailwind;
        end[11]=c.glide;end[12]=c.cloak;end[13]=c.lure;end[14]=c.rageEnd;
        for(int i=0;i<end.length;i++)if(end[i]<=now)end[i]=0;
        if(prev!=null&&key.equals(prev.key)&&weapon.equals(prev.weapon)&&prev.rest==rest&&prev.charge==charge
            &&prev.guard==guard&&prev.wear==wear&&prev.gaze==gaze&&prev.rage==c.rage&&prev.spent==spent&&prev.encounter==encounter
            &&Arrays.equals(prev.ends,end))return;
        Meter next=new Meter(key,weapon,wear,gaze,c.rage,rest,charge,guard,end.clone(),spent,encounter);
        p.meter(next.encode(now));
        c.lastMeter=next;
    }
    byte[] encode(long now){
        try{
            ByteArrayOutputStream data=new ByteArrayOutputStream();
            DataOutputStream out=new DataOutputStream(data);
            out.writeByte(1);out.writeLong(now);out.writeUTF(key);out.writeUTF(weapon);
            out.writeShort(wear);out.writeByte(gaze);out.writeByte(rage);out.writeBoolean(spent);out.writeInt(encounter);
            out.writeLong(rest);out.writeLong(charge);out.writeLong(guard);
            for(long t:ends)out.writeShort((int)max(0,min(65535,t-now)));
            return data.toByteArray();
        }catch(IOException e){throw new AssertionError(e);}
    }
    static Meter decode(byte[] wire){
        try{
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(wire));
            if(wire.length>192||in.readUnsignedByte()!=1)throw new IOException();
            long now=in.readLong();
            String key=in.readUTF(),weapon=in.readUTF();
            int wear=in.readUnsignedShort(),gaze=in.readUnsignedByte(),rage=in.readUnsignedByte();boolean spent=in.readBoolean();int encounter=in.readInt();
            long rest=in.readLong(),charge=in.readLong(),guard=in.readLong();
            long[] times=new long[NAMES.length];
            for(int i=0;i<times.length;i++){int n=in.readUnsignedShort();times[i]=n==0?0:now+n;}
            if(in.available()!=0||gaze>100||rage>3||!key.isEmpty()&&!Content.ITEMS.containsKey(key)||
                    !weapon.isEmpty()&&!Content.ITEMS.containsKey(weapon))throw new IOException();
            return new Meter(key,weapon,wear,gaze,rage,rest,charge,guard,times,spent,encounter);
        }catch(IOException e){throw new IllegalArgumentException("Invalid HUD state",e);}
    }
    static void receive(byte[] data){
        if(data.length==0)return;
        if(data[0]==1)current=decode(data);
        else if(data[0]==Directions.PACKET)Compass.CLIENT.set(Directions.decode(data));
        else if(data[0]==Hints.PACKET)Hints.advance(data);
        else if(data[0]==Honors.PACKET)Honors.receive(data);
        else if(data[0]==Chime.PACKET)Soundscape.CLIENT.confirm(Chime.decode(data));
        else{
            Flourish effect=Flourish.decode(data);
            Soundscape.CLIENT.effect(effect);
            Trails.add(effect);
        }
    }
    static void reset(){current=NONE;Compass.CLIENT.set(null);}
    static float charge(String key,double now){
        Meter s=current;
        if(key.equals("perun_axe")&&s.ends[9]>now)return 1;
        if(key.equals("lion_blade")&&s.ends[14]>now)return Math.min(1,s.rage/3f);
        if(key.equals("oath_blade")&&s.ends[8]>now)return .72f;
        return 0;
    }
    static int encounter(){return current.encounter;}
    static int gaze(){return current.gaze;}
    public static boolean dust(long now){return current.ends[4]>now;}
    public static boolean rooted(long now){return current.ends[1]>now;}
    public static boolean rest(long now){return current.guard>now;}
    interface Canvas {
        void icon(String key,int x,int y);
        void box(int x,int y,int w,int h,int color);
        void text(int x,int y,String line,int color);
    }
    private static String seconds(long n,boolean en){
        if(n<20)return BossGauge.seconds((int)n,en);
        return (n+19)/20+(en?"s":"с");
    }
    static void draw(Canvas out,long now,int width,int height,int top,boolean en){
        Meter s=current;
        int x=7,y=width<324&&top>0?top+2:7;
        if(!s.key.isEmpty()){
            Content.Def d=Content.ITEMS.get(s.key);
            int tint=s.spent?0xffb69779:s.rest>now?0xff79b2d8:0xffffd78e;
            out.box(x-1,y-1,20,22,0xc91b1425);
            out.box(x,y,18,18,tint);out.box(x+1,y+1,16,16,0xff292135);
            out.icon(s.key,x+1,y+1);
            out.box(x,y+19,max(0,18-18*s.wear/max(1,d.durability)),1,0xff7ee8c2);
            out.text(x+23,y+5,s.spent?"x":s.rest>now?seconds(s.rest-now,en):Powers.active(d)?"V":"-",tint);
            y+=24;
        }
        if(!s.weapon.isEmpty()&&max(s.charge,s.guard)>now){
            out.box(x,y,18,18,0xc91b1425);
            out.icon(s.weapon,x+1,y+1);
            if(s.charge>now)out.text(x+22,y+4,seconds(s.charge-now,en),0xffffd68c);
            if(s.guard>now)out.box(x,y+17,(int)min(18,(s.guard-now)*18/40),1,0xff94d3ff);
            y+=21;
        }
        if(width<435)y=max(y,top+2);
        for(int i=0;i<NAMES.length;i++)if(s.ends[i]>now){
            if(y+10>height-36){x+=95;y=max(7,top+2);}
            out.box(x,y,2,8,0xff000000|COLOR[i]);
            String line=(en?EN:NAMES)[i]+" "+(i==14?s.rage+"/3":seconds(s.ends[i]-now,en));
            out.text(x+5,y,line,0xff000000|COLOR[i]);y+=11;
        }
    }
}
