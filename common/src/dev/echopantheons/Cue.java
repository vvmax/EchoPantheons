package dev.echopantheons;

import dev.echopantheons.Roster.*;
import java.util.*;
import java.io.*;
import static java.lang.Math.*;

/**
 * Coordinates frozen by the server before an attack. Synced entity data also
 * supplies the exact same cue to players who start tracking during a windup.
 * No per-tick particles are required for an essential telegraph.
 */
public final class Cue {
    public final Kind kind;
    public final Move move;
    public final int action,phase,variant;
    public final double x,y,z,dx,dz,range;
    public final double[] u=new double[8],v=new double[8];
    public int marks;
    int wind,duration,flags,broken,resume;
    double pitch,floor;
    float centerU,centerV,turn,limit;
    int special;
    static final int PHASE=100,KNIFE=101,MELEE=102;
    static final int MAGIC=1,SKY=2,PIERCING=4,GAZE=8,LEAP=16,VEILED=32,FIELD=64;
    static final int ECHO=128,ENRAGED=256,LOCKED=512,ARC=1024;
    /** Convert an arena offset to the local u,v basis without re-aiming. */
    double east(double x,double z){return centerU+x*dx+z*dz;}
    double south(double x,double z){return centerV+z*dx-x*dz;}
    void fixed(double x,double z){point(east(x,z),south(x,z));}
    void pointAt(int index,double x,double z){u[index]=(float)along(x,z);v[index]=(float)across(x,z);}
    double gap(int i,double x,double z){return hypot(along(x,z)-u[i],across(x,z)-v[i]);}
    boolean gone(int i){return (broken&(1<<i))!=0;}
    void breakAt(int i){broken|=1<<i;}
    boolean nicked(int i){return gone(8+i);}
    public Cue(Kind k,int action,int phase,int variant,double x,double y,double z,double dx,double dz,double range){
        this.kind=k;this.action=action;this.phase=phase;this.variant=variant;
        move=resolve(k,action,phase);
        this.x=x;this.floor=y;this.y=y;this.z=z;this.dx=dx;this.dz=dz;this.range=range;
        this.wind=move.wind;duration=Sequence.length(k.id,move,phase);
        flags=move.flags;limit=(float)move.reach;
    }
    static Move resolve(Kind k,int action,int phase){
        if(action==KNIFE)return k.id.equals("leshy")?THORN:Battle.KNIFE;
        if(action==MELEE)return k.touch(phase);
        if(action==PHASE)return SHIFT;
        if(action<1||action>k.moves.length)throw new IllegalArgumentException("Invalid action index");
        return k.moves[action-1];
    }
    private static final Move THORN=new Move("12 10 bolt 4 14 .56 cut Шип");
    private static final Move SHIFT=new Move("30 0 shift 0 3 0 change Переход");
    /** Standing on a ledge can clear these ground attacks. Keep the
     * damage rule and the top surfaces eligible for paint in agreement. */
    boolean above(double height,double time){
        double rise=height-floor;
        switch(move.shape){
            case "height":return kind.group==4&&rise>=1.55;
            case "wave":return kind.group==4&&rise>=.91;
            case "four":return kind.group==2&&rise>.82;
            case "springs":return kind.group==2&&time>=10&&rise>.82;
            case "fan":return kind.group==1&&phase>1&&rise>.7;
            default:return false;
        }
    }
    public boolean magic(){return (flags&MAGIC)!=0;}
    public boolean has(int bit){return (flags&bit)!=0;}
    int lock(){
        if(resume>0||has(LOCKED))return 0;
        switch(move.shape){
            case "tactic":case "lunge":return -14;
            case "rod":return -26;
            default:return 0;
        }
    }
    public int wind(){return wind;}
    public int length(){return duration;}
    public double wx(double u,double v){return x+dx*u-dz*v;}
    public double wz(double u,double v){return z+dz*u+dx*v;}
    public double along(double x,double z){return (x-this.x)*dx+(z-this.z)*dz;}
    public double across(double x,double z){return (z-this.z)*dx-(x-this.x)*dz;}
    public double heading(){return atan2(dz,dx);}
    boolean archery(){return move.shape.equals("bolt")&&kind.id.endsWith("_archer");}
    boolean projectile(){return move.shape.equals("bolt");}
    static double origin(Kind k){
        switch(k.id){
            case "kikimora":return k.height*23.4/41.;
            case "medusa":return k.height*33.2/51.;
            case "sand_wraith":return k.height*27/44.;
            case "mountain_troll":return k.height*25.1/43.;
            case "draugr_archer":return k.height*31/39.;
            case "spartoi_archer":return k.height*27/39.;
            default:return k.height*.55;
        }
    }
    double origin(){return origin(kind);}
    boolean interceptable(){
        switch(move.shape){
            case "bolt":case "hammer":case "boulder":case "shards":return true;
            default:return false;
        }
    }
    boolean returning(double t){return move.shape.equals("hammer")&&duration>1&&t>=duration/2;}
    boolean flyingShard(int i,double t){return i>=0&&i<marks&&t*.85<u[i];}
    /** Zone numbers count only the live beams. Resolve the original index
     * so stopping a short or deflected shard cannot redirect another one. */
    int shardIndex(int part,int t){
        for(int i=0;i<marks;i++)if(flyingShard(i,t)&&part--==0)return i;
        return -1;
    }
    int wolfTicks(){return duration-(phase>1?20:0);}
    double arc(){return has(ARC)?turn:1;}
    // Unclipped jumps and older saves have no waypoint.
    static final double APEX=1.9;
    double landing(){return marks==0?range:u[0];}
    double lift(){return marks==0?APEX:v[0];}
    double hammer(double t){return min(limit,min(1+t,duration-t));}
    void point(double a,double b){
        if(marks>=u.length)return;
        u[marks]=(float)a;v[marks++]=(float)b;
    }
    public void add(double px,double pz){
        if(marks>=4)return;
        double a=along(px,pz),b=across(px,pz);
        for(int i=0;i<marks;i++)if(hypot(a-u[i],b-v[i])<.5)return;
        point(a,b);
    }
    public String encode(){
        try{
            ByteArrayOutputStream data=new ByteArrayOutputStream(128);
            DataOutputStream out=new DataOutputStream(data);
            // The upyr's one-heal latch belongs only to its save. Its leap
            // has no destructible marks and does not change on the client.
            write(out,move.effect.equals("drain")?0:broken);
            return Base64.getEncoder().encodeToString(data.toByteArray());
        }catch(IOException ex){throw new AssertionError(ex);}
    }
    static Cue decode(Kind kind,String text){
        if(text==null||text.isEmpty()||text.length()>512)return null;
        try{
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(text)));
            Cue cue=read(kind,in);
            return in.available()==0?cue:null;
        }catch(IllegalArgumentException|IOException e){return null;}
    }
    void write(DataOutputStream out)throws IOException{write(out,broken);}
    private void write(DataOutputStream out,int breaks)throws IOException{
        out.writeByte(2);out.writeByte(kind.number);
        out.writeByte(action);out.writeByte(phase);out.writeInt(variant);
        out.writeDouble(x);out.writeDouble(y);out.writeDouble(z);
        out.writeDouble(dx);out.writeDouble(dz);out.writeDouble(range);out.writeFloat((float)pitch);out.writeDouble(floor);
        out.writeShort(wind);out.writeShort(duration);out.writeShort(flags);out.writeInt(breaks);out.writeShort(resume);
        out.writeFloat(centerU);out.writeFloat(centerV);out.writeFloat(turn);out.writeFloat(limit);
        out.writeInt(special);out.writeByte(marks);
        for(int i=0;i<marks;i++){out.writeFloat((float)u[i]);out.writeFloat((float)v[i]);}
    }
    static Cue read(Kind k,DataInputStream in)throws IOException{
        if(in.readUnsignedByte()!=2||in.readUnsignedByte()!=k.number)throw new IOException("Wrong cue");
        int action=in.readUnsignedByte(),phase=in.readUnsignedByte(),variant=in.readInt();
        if(phase<1||phase>4||variant<0)throw new IOException("Invalid phase or variant");
        Cue c=new Cue(k,action,phase,variant,in.readDouble(),in.readDouble(),in.readDouble(),
            in.readDouble(),in.readDouble(),in.readDouble());
        c.pitch=in.readFloat();c.floor=in.readDouble();c.wind=in.readUnsignedShort();c.duration=in.readUnsignedShort();
        c.flags=in.readUnsignedShort();c.broken=in.readInt();c.resume=in.readUnsignedShort();
        c.centerU=in.readFloat();c.centerV=in.readFloat();c.turn=in.readFloat();c.limit=in.readFloat();
        c.special=in.readInt();c.marks=in.readUnsignedByte();
        // Loki's swap carries an entity id. All other specials select
        // physical fixtures or track progress in a short sequence.
        if(!c.move.shape.equals("swap")){
            int bound=k.rank.equals("final")?5:4;
            if(c.move.shape.equals("night")||c.move.shape.equals("springs")||c.move.shape.equals("veil"))bound=3;
            if(c.special<0||c.special>=bound)throw new IOException("Invalid fixture");
        }
        if(c.has(ARC)&&(!k.id.equals("loki")||!c.move.shape.equals("dash")||c.phase<2||
                abs(c.turn)>1||c.wolfTicks()<1||c.wolfTicks()>Sequence.run(c.move)))throw new IOException("Invalid arc");
        if(c.marks>c.u.length||!Float.isFinite(c.centerU+c.centerV+c.turn+c.limit)||c.limit<0||c.limit>128||c.resume>=c.duration||c.wind<1||c.wind>1200||c.duration<1||c.duration>1200||c.range<0||c.range>128
            ||abs(hypot(c.dx,c.dz)-1)>.0001||!Double.isFinite(c.x+c.y+c.z+c.dx+c.dz+c.range+c.pitch+c.floor))
            throw new IOException("Invalid cue");
        for(int i=0;i<c.marks;i++){
            c.u[i]=in.readFloat();c.v[i]=in.readFloat();
            if(!(hypot(c.u[i],c.v[i])<128))throw new IOException("Bad mark");
        }
        return c;
    }
}
