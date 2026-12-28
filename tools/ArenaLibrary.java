package dev.echopantheons;

import java.io.*;

/** Serialized recording for a single move in the offline album. Client
 * shapes include telegraphs and prop symbols. The collision stream only
 * contains active, physical shapes, in native coordinates and precision.
 * The two must not be conflated, e.g. for Thor's returning hammer. */
final class ArenaLibrary {
    private static final class Shapes {
        final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        final DataOutputStream data=new DataOutputStream(bytes);
        int n;
        void add(int form,int ink,double... values){
            if(form==0&&values.length!=5||form==1&&values.length!=6||form==2&&values.length!=4)
                throw new IllegalArgumentException("Invalid shape");
            try{
                // The rotating beads alone account for hundreds of
                // thousands of points. Compact only their cosmetic circles.
                // All real contact shapes always use double precision.
                if(form==1&&(ink==Zones.OBJECT||ink==Zones.SHIELD)&&values[2]==0&&values[3]<=.25&&
                   values[5]==Math.PI&&Math.abs(values[0])<127&&Math.abs(values[1])<127){
                    data.writeByte(0x30|ink);
                    data.writeShort((int)Math.round(values[0]*256));
                    data.writeShort((int)Math.round(values[1]*256));
                    data.writeByte((int)Math.max(1,Math.round(values[3]*512)));
                    n++;
                    return;
                }
                data.writeByte(form<<4|ink);
                for(double value:values){
                    if(!Double.isFinite(value))throw new IllegalStateException("Non-finite floor geometry");
                    data.writeDouble(value);
                }
            }catch(IOException e){throw new UncheckedIOException(e);}
            n++;
        }
        void write(DataOutputStream out)throws IOException{
            if(n>65535)throw new IOException("Too many shapes");
            out.writeShort(n);
            bytes.writeTo(out);
            bytes.reset();n=0;
        }
    }

    private static final class Floor extends Rehearsal.Stencil {
        final Shapes shapes=new Shapes();
        void line(double x,double z,double endX,double endZ,double radius,int ink){
            shapes.add(0,ink,x,z,endX,endZ,radius);
        }
        void sector(double x,double z,double inner,double outer,double angle,double half,int ink){
            shapes.add(1,ink,x,z,inner,outer,angle,half);
        }
        void pointer(double x,double z,double length,double angle,int ink){
            shapes.add(2,ink,x,z,length,angle);
        }
    }

    private static final class Collision extends Zones {
        final Shapes shapes=new Shapes();
        Collision(){super(false);}
        static boolean physical(int ink){return ink==HAZARD||ink==SAFE||ink==HEAL||ink==IMPACT;}
        void strip(double a,double b,double u,double v,double radius,int ink){
            if(physical(ink))shapes.add(0,ink,a,b,u,v,radius);
        }
        void arc(double a,double b,double inner,double outer,double angle,double half,int ink){
            if(physical(ink))shapes.add(1,ink,a,b,inner,outer,angle,half);
        }
    }

    /** Test oracle used by check_album.mjs. The viewer evaluates strips and
     * sectors independently at arbitrary pointer coordinates. */
    private static void reference(DataOutputStream oracle,Rehearsal a,int index)throws IOException{
        oracle.writeByte(a.zone(index,0,a.target));
        oracle.writeByte(a.zone(index,0,0));
        for(int i=1;i<=16;i++){
            // Deterministic sub-block samples spanning the arena.
            double x=((index*89+i*53)%401-200)/13.;
            double z=((index*179+i*67)%401-200)/13.;
            oracle.writeByte(a.zone(index,x,z));
        }
    }

    static void write(DataOutputStream out,Rehearsal a)throws IOException{
        out.writeByte(a==null?0:a.phase);
        if(a==null)return;
        out.writeByte(a.variant);
        out.writeBoolean(a.follow);
        out.writeUTF(a.order(Language.RU));
        out.writeUTF(a.label(Language.RU));
        out.writeDouble(a.bounds.x());out.writeDouble(a.bounds.z());out.writeDouble(a.bounds.side());
        out.writeDouble(a.target);
        out.writeShort(a.frames.size());
        Floor floor=new Floor();
        Collision hit=new Collision();
        for(int i=0;i<a.frames.size();i++){
            Rehearsal.Frame f=a.frames.get(i);
            Cue c=f.cue;
            if(f.time!=i-a.wind)throw new IOException("Inconsistent cue clock "+a.kind.id);
            out.writeDouble(f.x);out.writeDouble(f.y);out.writeDouble(f.z);out.writeDouble(f.yaw);
            out.writeDouble(c.x);out.writeDouble(c.z);out.writeDouble(c.dx);out.writeDouble(c.dz);
            f.draw(floor);
            floor.shapes.write(out);
            if(f.time>=0)Pattern.emit(c,f.time,hit);
            hit.shapes.write(out);
            reference(out,a,i);
        }
    }
}
