package dev.echopantheons;

import java.io.*;
import java.util.*;
import static java.lang.Math.*;

/** Bind pose plus interleaved local xyz/uv, one normal per quad. Loaded only on clients. */
public final class Mesh {
    public final List<Bone> roots=new ArrayList<>();
    public final List<Bone> bones=new ArrayList<>();
    public final String key;
    public final float scale;
    public Mesh(Roster.Kind kind) {
        key=kind.id;
        scale=kind.height/(kind.flying&&kind.height<1?23:kind.id.equals("scarab_cluster")?11:kind.id.equals("nile_crocodile")?17:kind.id.equals("runic_wolf")?24:31);
        Map<String,Bone> nodes=new HashMap<>();
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(Roster.resource("models/"+key+".mesh")))){
            if(in.readInt()!=0x45503031)throw new IOException("Mesh header");
            int count=in.readUnsignedShort();
            for(int i=0;i<count;i++){
                String name=in.readUTF(),parent=in.readUTF();
                Bone bone=new Bone(name,in);
                if(parent.isEmpty())roots.add(bone);else nodes.get(parent).children.add(bone);
                nodes.put(name,bone);bones.add(bone);
            }
            if(in.read()!=-1)throw new IOException("Trailing data");
        } catch(IOException e){throw new IllegalStateException(key,e);}
    }
    public static final class Bone {
        public final String name;
        public final float x,y,z,pitch,yaw,roll;
        public final float[] vertices,normals;
        public final List<Bone> children=new ArrayList<>();
        private final int sign;
        private Bone(String name,DataInputStream in)throws IOException{
            this.name=name;sign=name.startsWith("right")?-1:1;
            x=in.readFloat();y=in.readFloat();z=in.readFloat();pitch=in.readFloat();yaw=in.readFloat();roll=in.readFloat();
            int faces=in.readInt();
            vertices=new float[faces*20];normals=new float[faces*3];
            for(int i=0;i<vertices.length;i++)vertices[i]=in.readShort()/(i%5<3?512f:16384f);
            for(int i=0;i<faces;i++){
                int k=i*20;float[] p=vertices;
                float ux=p[k+5]-p[k],uy=p[k+6]-p[k+1],uz=p[k+7]-p[k+2];
                float vx=p[k+10]-p[k],vy=p[k+11]-p[k+1],vz=p[k+12]-p[k+2];
                float a=uy*vz-uz*vy,b=uz*vx-ux*vz,c=ux*vy-uy*vx;
                float len=(float)max(.000001,sqrt(a*a+b*b+c*c));
                normals[3*i]=a/len;normals[3*i+1]=b/len;normals[3*i+2]=c/len;
            }
        }
        public float pitch(Pose p){
            if(name.endsWith("_arm"))return pitch+sign*p.walk*29-p.lift*(sign<0?129:58)+p.recoil*36;
            if(name.endsWith("_elbow"))return pitch-p.lift*32-p.recoil*16;
            if(name.contains("_leg"))return pitch-sign*p.walk*(p.gown?9:31);
            if(name.endsWith("_knee"))return pitch-max(0,sign*p.walk)*(p.gown?5:21);
            if(name.equals("cloak"))return pitch+p.breath*5+abs(p.walk)*11;
            if(name.equals("chest"))return pitch+2*p.breath-p.lift*9+p.recoil*15;
            if(name.equals("head"))return pitch+p.breath*2-p.lift*10;
            return pitch;
        }
        public float yaw(Pose p){
            if(name.startsWith("tail"))return yaw+18*(float)sin(p.age*.18+y*.4+name.hashCode()%10);
            if(name.equals("chest"))return yaw+p.twist;
            return yaw;
        }
        public float roll(Pose p){
            if(name.endsWith("_wing"))return roll+sign*(float)sin(p.age*.33)*24;
            if(name.equals("halo"))return roll+p.age*.68f;
            if(name.equals("head"))return roll+p.breath*2;
            return roll;
        }
    }
    public static final class Pose {
        public final float walk,age,breath,lift,recoil,twist;
        final boolean gown;
        public Pose(Roster.Kind kind,float age,float speed,int action,int elapsed){
            this.age=age;walk=(float)sin(age*.57)*min(1,speed*5);breath=(float)sin(age*.104);gown=kind.id.equals("hel");
            Roster.Move move=action>0&&action<=kind.moves.length?kind.moves[action-1]:null;
            float t=move==null?0:min(1,elapsed/(float)move.wind);
            float strike=elapsed-(move==null?0:move.wind);
            lift=move==null?0:t*t*(3-2*t)*max(0,1-max(0,strike)/5);
            recoil=move==null||strike<0?0:max(0,1-abs(strike-4)/8);
            twist=move==null?0:(move.shape.equals("combo")||move.shape.equals("cone")?36:14)*(lift-recoil);
        }
    }
}
