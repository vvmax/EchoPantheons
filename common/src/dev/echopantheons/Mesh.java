package dev.echopantheons;

import java.io.*;
import java.util.*;
import static java.lang.Math.*;

/** Bind pose plus interleaved local xyz/uv, one normal per quad. Loaded only on clients. */
public final class Mesh {
    public final List<Bone> roots=new ArrayList<>();
    public final List<Bone> bones=new ArrayList<>();
    public final String key;
    public Bone projectile;
    public final float scale;
    public Mesh(Roster.Kind kind) {
        this(kind.id,kind.height/31);
    }
    public static Mesh held(String item){
        if(!Content.ITEMS.containsKey(item))throw new IllegalArgumentException(item);
        return new Mesh("held/"+item,1/16f);
    }
    public static Mesh worn(String item){
        if(!Content.ITEMS.containsKey(item)||!Content.ITEMS.get(item).armor)throw new IllegalArgumentException(item);
        return new Mesh("worn/"+item,1/16f);
    }
    private Mesh(String key,float scale){
        this.key=key;this.scale=scale;
        Map<String,Bone> nodes=new HashMap<>();
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(Roster.resource("models/"+key+".mesh")))){
            if(in.readInt()!=0x45503031)throw new IOException("Mesh header");
            int count=in.readUnsignedShort();
            for(int i=0;i<count;i++){
                String name=in.readUTF(),parent=in.readUTF();
                Bone bone=new Bone(name,in);
                if(parent.isEmpty())roots.add(bone);else nodes.get(parent).children.add(bone);
                if(name.equals("hammer")||name.equals("weapon"))projectile=bone;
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
        public boolean visible(Pose p){
            if(name.startsWith("cerberus_"))return p!=null&&p.shape.equals("beats");
            if(name.startsWith("orochi_"))return p!=null&&p.shape.equals("eight")&&size(p)>.01f;
            if(name.startsWith("surge_"))return p!=null&&p.shape.equals("eight")&&p.bite(name)>=-19&&p.bite(name)<=0;
            return true;
        }
        public float size(Pose p){
            if(name.startsWith("surge_"))return min(1.3f,.23f+max(0,(p.bite(name)+19)*.089f));
            if(name.startsWith("orochi_")){
                int index=name.charAt(7)-'0';
                float emerge=max(0,min(1,(p.strike+48-index*2)/12));
                return emerge*emerge*(3-2*emerge)*(1+.12f*max(0,1-abs(p.bite(name)+3)/8));
            }
            return 1;
        }
        public float pitch(Pose p){
            if(name.startsWith("jaw_wave_")){
                float t=p.bite(name);
                return pitch+3*p.breath+37*max(0,min(1,(t+13)/6))*max(0,min(1,(1-t)/6));
            }
            if(name.startsWith("maw_")||name.startsWith("cerberus_")){
                int index=name.charAt(name.length()-1)-'0';
                float attack=p.strike-index*16;
                float bite=max(0,1-abs(attack-1)/5);
                return pitch+(name.startsWith("maw_")?-45*bite:22*bite-8*max(0,1-abs(attack+6)/7));
            }
            if(name.startsWith("snake_"))return pitch+8*(float)sin(p.age*.21+x*.31)-17*p.lift+37*p.recoil;
            if(name.startsWith("viper_"))return pitch+7*(float)sin(p.age*.29+x*.27)+11*p.lift;
            if(name.startsWith("segment_"))return pitch+(float)sin(p.age*.28+name.charAt(8))*.87f+p.lift*11-p.recoil*4;
            if(name.endsWith("_grasp"))return pitch+4*p.breath+p.casting*33-p.recoil*57;
            if(name.equals("core"))return pitch+p.age*1.72f;
            if(name.startsWith("orochi_")){
                int index=name.charAt(7)-'0';
                float attack=p.bite(name);
                return pitch+5*(float)sin(index+p.age*.23)-12*max(0,1-abs(attack+6)/7)
                    +36*max(0,1-abs(attack)/5);
            }
            if(name.endsWith("_arm")){
                if(p.quadruped)return pitch-sign*p.walk*28-p.spring*32;
                return pitch-sign*p.walk*22-p.lift*(sign<0?115:55)-p.recoil*49
                    -p.guard*(sign>0?81:48)-p.casting*(sign>0?53:0)+p.spring*32;
            }
            if(name.endsWith("_elbow"))return pitch-p.lift*16-p.recoil*11-p.guard*29;
            if(name.contains("_leg"))return pitch-sign*p.walk*(p.gown?9:31)-sign*p.spring*31;
            if(name.endsWith("_knee"))return pitch-max(0,sign*p.walk)*(p.gown?5:21);
            if(name.equals("cloak"))return pitch+p.breath*5+abs(p.walk)*11+p.spring*26+p.lift*12;
            if(name.equals("chest"))return pitch+2*p.breath-p.lift*9+p.recoil*15+p.spring*17+p.guard*8;
            if(name.equals("head"))return pitch+p.breath*2-p.lift*6+p.recoil*8;
            return pitch;
        }
        public float yaw(Pose p){
            if(name.startsWith("orochi_"))return yaw-(float)toDegrees(Sequence.spread(name.charAt(7)-'0'))*.61f;
            if(name.equals("soar"))return yaw+42*(float)sin(p.age*.064);
            if(name.startsWith("snake_"))return yaw+11*(float)sin(p.age*.17+x*.43);
            if(name.equals("owl_beak"))return yaw+(float)sin(p.age*.063)*31;
            if(name.endsWith("_mandible"))return yaw+sign*(p.breath*5-p.lift*23+p.recoil*11);
            if(name.contains("_claw"))return yaw+sign*p.walk*13*(name.charAt(name.length()-1)%2==1?-1:1);
            if(name.startsWith("tail"))return yaw+18*(float)sin(p.age*.18+y*.4+name.hashCode()%10);
            if(name.equals("chest"))return yaw+p.twist;
            if(name.equals("head"))return yaw-p.twist*.68f;
            if(name.endsWith("_arm"))return yaw-sign*p.guard*26;
            return yaw;
        }
        public float roll(Pose p){
            if(name.endsWith("_arm")&&!p.quadruped)return roll-sign*(p.casting*53+p.spring*24)-p.twist*.55f;
            if(name.endsWith("_wing"))return roll+sign*(float)sin(p.age*.33)*24;
            if(name.equals("wheel"))return roll+p.orbit;
            if(name.startsWith("coronet_"))return roll-p.orbit;
            if(name.startsWith("shroud_"))return roll+(float)sin(p.age*.12+x*.81)*6;
            if(name.endsWith("_rib"))return roll+sign*(p.breath*3+p.casting*14);
            if(name.endsWith("_valve"))return roll+sign*50*p.recoil;
            if(name.equals("halo"))return roll+p.age*.68f;
            if(name.equals("head"))return roll+p.breath*2;
            return roll;
        }
    }
    public static final class Pose {
        public final float walk,age,breath,lift,recoil,twist,guard,casting,spring,flight,spin;
        final boolean gown,quadruped;
        final String id,shape;
        final float strike,orbit;
        final int phase;
        float bite(String name){return strike-Sequence.bite(name.charAt(name.length()-1)-'0',phase);}
        public Pose(Roster.Kind kind,float age,float speed,int action,float elapsed){
            this(kind,age,speed,action,elapsed,null);
        }
        public Pose(Roster.Kind kind,float age,float speed,int action,float elapsed,Cue cue){
            this.age=age;id=kind.id;
            if(cue!=null&&cue.action!=action)cue=null;
            phase=cue==null?1:cue.phase;
            orbit=id.equals("nameless")?(age*1.14f)%360:0;
            walk=(float)sin(age*.57)*min(1,max(0,speed-.004f)*4.3f);
            breath=(float)sin(age*.104);
            gown=kind.id.equals("hel");
            quadruped=kind.id.equals("runic_wolf")||kind.id.equals("nile_crocodile")||kind.id.equals("sphinx_guardian");
            Roster.Move move=action>0&&(action<=kind.moves.length||action>=100&&action<=102)?Cue.resolve(kind,action,phase):null;
            shape=move==null?"":move.shape;
            boolean combo=shape.equals("combo")||shape.equals("beats");
            boolean block=shape.equals("parry")||shape.equals("guard");
            boolean cast=shape.equals("call")||shape.equals("storm")||shape.equals("scales")
                    ||shape.equals("sun")||shape.equals("orbit")||shape.equals("eight")||shape.equals("shift")||shape.equals("vortex")||shape.equals("mark");
            int span=cue!=null?cue.wind:move==null?0:move.wind;
            float t=move==null?0:min(1,max(0,elapsed/span));
            strike=cue!=null&&cue.resume>0?cue.resume+max(0,elapsed-span):elapsed-span;
            float charge=t*t*(3-2*t);
            float beat=combo&&strike>0?strike%Sequence.interval(id,move):strike;
            float swing=combo&&strike>=0?max(0,(beat-5)/9):charge;
            if(combo&&strike>=0&&beat<5)swing=1;
            lift=block?0:max(0,swing-max(0,beat)/5)+(combo&&beat>5?swing:0);
            recoil=move==null||block||beat<0?0:max(0,1-abs(beat-4)/6);
            twist=(combo||shape.equals("cone")?34:14)*(lift-recoil)
                *(combo&&strike>=5&&strike<19?-1:1);
            guard=block?charge:0;
            casting=cast?charge:0;
            spring=shape.equals("leap")&&strike>=0?(float)sin(PI*min(1,strike/12)):0;
            flight=shape.equals("hammer")&&strike>=0&&strike<36?(float)move.hammerDistance(strike):0;
            spin=strike*33;
        }
    }
}
