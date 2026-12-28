package dev.echopantheons;

import java.io.*;
import java.util.*;
import static java.lang.Math.*;

/** Bind pose plus interleaved local xyz/uv, one normal per quad. Loaded only on clients. */
public final class Mesh {
    public final List<Bone> roots=new ArrayList<>();
    public final List<Bone> bones=new ArrayList<>();
    public final String key;
    final Map<String,Bone> nodes=new HashMap<>();
    public Bone projectile;
    public final float scale;
    public Mesh(Roster.Kind kind) {
        this(kind.id,kind.height/31);
    }
    // Immutable after loading. Both native renderers and the book reuse this rig.
    private static final Map<Roster.Kind,Mesh> creatures=new java.util.concurrent.ConcurrentHashMap<>();
    static Mesh mob(Roster.Kind kind){return creatures.computeIfAbsent(kind,Mesh::new);}
    public static Mesh held(String item){
        if(!Content.ITEMS.containsKey(item))throw new IllegalArgumentException(item);
        return new Mesh("held/"+item,1/16f);
    }
    static Mesh stand(){return new Mesh("exhibit/stand",1/16f);}
    public static Mesh diadem(){return new Mesh("worn/heavens",1/16f);}
    public static Mesh worn(String item){
        if(!Content.ITEMS.containsKey(item)||!Content.ITEMS.get(item).armor)throw new IllegalArgumentException(item);
        return new Mesh("worn/"+item,1/16f);
    }
    private Mesh(String key,float scale){
        this.key=key;this.scale=scale;
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(Roster.resource("models/"+key+".mesh")))){
            if(in.readInt()!=0x45503032)throw new IOException("Mesh header");
            int count=in.readUnsignedShort();
            for(int i=0;i<count;i++){
                String name=in.readUTF(),parent=in.readUTF();
                Bone bone=new Bone(name,in,i);bone.parent=nodes.get(parent);
                if(parent.isEmpty())roots.add(bone);else nodes.get(parent).children.add(bone);
                if(name.equals("hammer")||name.equals("weapon"))projectile=bone;
                nodes.put(name,bone);bones.add(bone);
            }
            if(in.read()!=-1)throw new IOException("Trailing data");
        } catch(IOException e){throw new IllegalStateException(key,e);}
        MotionBook.validate(this);
    }
    // Block light in both clients occupies the low byte. Preserve daylight,
    // smoothly interpolated lights, and any extra channels provided by mods.
    static int light(int packed,int minimum){
        return (packed&~255)|max(packed&255,minimum<<4);
    }
    public static final class Bone {
        public final String name;
        Bone parent;
        public final float x,y,z,pitch,yaw,roll;
        public final float[] vertices,normals;
        final int glowStart;
        final int falloff;
        final boolean token;
        public final List<Bone> children=new ArrayList<>();
        private final int sign,joint,index,scout,wyrm,hound,chip,pit;
        private Bone(String name,DataInputStream in,int index)throws IOException{
            this.index=index;
            this.name=name;joint=Hoplite.index(name);
            token=name.equals("true_pin")||name.equals("true_back")||name.equals("true_star");
            sign=name.startsWith("right")||name.contains("_right_")?-1:1;
            chip=name.startsWith("chip_")?name.charAt(5)-'0':-1;
            pit=name.startsWith("pit_")?name.charAt(4)-'0':-1;
            hound=name.startsWith("cerberus_")||name.startsWith("maw_")?name.charAt(name.length()-1)-'0':-1;
            wyrm=name.startsWith("wyrm_")?name.charAt(5)-'0':-1;
            scout=name.length()==7&&name.startsWith("scout_")?name.charAt(6)-'0':-1;
            x=in.readFloat();y=in.readFloat();z=in.readFloat();pitch=in.readFloat();yaw=in.readFloat();roll=in.readFloat();
            int faces=in.readInt(),lit=in.readUnsignedShort();
            if(faces<lit||faces>65535)throw new IOException("Invalid light span on "+name);
            glowStart=(faces-lit)*20;
            switch(name){
                case "weapon":case "shield":case "club":case "knife":case "hammer":case "ankh":case "loosed":
                case "sun_ball":case "sun":case "sun_orb":case "halo":case "core":falloff=0;break;
                case "right_elbow":case "left_elbow":case "right_hand":case "left_hand":falloff=1;break;
                case "face_awake":case "face_intent":case "face_rest":
                case "right_arm":case "left_arm":case "jaw":case "head":case "muzzle":falloff=2;break;
                case "chest":case "cloak":case "rider":falloff=3;break;
                default:falloff=15;
            }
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
        private boolean keyed(Pose p){
            if(p==null||p.frame==null||!p.frame.animates(index))return false;
            // A charged projectile changes coordinate space at the instant
            // of release. After that the same geometry follows the combat ray.
            return !name.equals("loosed")||p.strike<0&&p.shape.equals("bolt");
        }
        public boolean visible(Pose p){
            if(name.startsWith("face_")){
                int expression=p==null?0:p.expression();
                return expression==0?name.equals("face_awake"):expression==1?name.equals("face_intent"):name.equals("face_rest");
            }
            if(name.startsWith("omen_")){
                if(!keyed(p)||p.frame.read(index,6)<=.01f)return false;
                return !name.startsWith("omen_briar_")||p.cue==null||!p.cue.gone(name.endsWith("left")?0:1);
            }
            if(chip>=0)return p!=null&&p.shards!=null&&p.shards[chip]!=null;
            if(name.equals("sun_ball"))return p!=null&&p.ball!=null&&p.ball.size>.01f;
            if(wyrm>=0)return p!=null&&p.serpent!=null&&p.serpent.size[wyrm]>.01f;
            if(name.equals("thorn"))return p!=null&&p.dart&&p.strike>=-10&&p.strike<0;
            if(scout>=0)return p!=null&&p.ravens!=null&&p.ravens[scout].spread>.005f;
            if(name.equals("hugin")||name.equals("munin"))return p==null||p.ravens==null||p.ravens[0].spread<.99f;
            if(name.equals("boulder"))return p!=null&&p.stone&&p.strike> -27&&p.strike<0;
            if(name.equals("nocked"))return p!=null&&p.arrow&&p.strike>=-16&&p.strike<0;
            if(name.equals("loosed"))return p!=null&&(p.projected>0||keyed(p)&&p.frame.read(index,6)>.01f);
            if(name.equals("knife"))return p==null||!p.dart||p.strike<0;
            if(name.equals("glare"))return p!=null&&p.shape.equals("gaze")&&p.draw>.6f;
            if(name.equals("balance"))return p!=null&&(p.shape.equals("scales")||p.entry>=0&&keyed(p)&&size(p)>.01f);
            if(name.equals("wanderer"))return p==null||!p.hound&&!p.bird;
            if(name.equals("sapling"))return p==null||(p.mode&Battle.BEAST)==0;
            if(name.equals("herd"))return p!=null&&(p.mode&Battle.BEAST)!=0;
            if(name.equals("thunder_sign"))return p!=null&&(p.mode&Battle.SPIRIT)!=0;
            if(name.equals("bowl_water"))return p==null||(p.mode&Battle.BOW)==0;
            if(name.startsWith("chime_"))return p!=null&&p.drum==name.charAt(6)-'0';
            if(token)return p==null||(p.mode&Battle.SHADE)==0;
            if(name.equals("hound"))return p!=null&&p.hound;
            if(name.equals("kite"))return p!=null&&p.bird;
            if(name.equals("sleipnir"))return p!=null&&p.mounted;
            if(pit>=0)return p!=null&&p.heads!=null&&p.heads[pit].poolSize>.01f;
            if(hound>=0)return p!=null&&p.heads!=null&&p.heads[hound].size>.01f;
            if(name.startsWith("orochi_"))return p!=null&&(p.shape.equals("eight")||p.entry>=0&&keyed(p))&&size(p)>.01f;
            if(name.startsWith("surge_"))return p!=null&&p.shape.equals("eight")&&p.bite(name)>=-19&&p.bite(name)<=0;
            return true;
        }
        public float lateral(Pose p){
            if(chip>=0&&p!=null&&p.shards!=null&&p.shards[chip]!=null)return p.shards[chip].x;
            if(pit>=0&&p!=null&&p.heads!=null)return p.heads[pit].x;
            if(hound>=0&&p!=null&&p.heads!=null&&name.startsWith("cerberus_"))return p.heads[hound].x;
            if(keyed(p))return x+p.frame.read(index,3);
            if(wyrm>=0&&p!=null&&p.serpent!=null)return p.serpent.x[wyrm];
            if(scout>=0&&p!=null&&p.ravens!=null)return p.ravens[scout].x;
            if(name.equals("loosed")&&p!=null)return (p.stone?p.id.equals("cyclops_smith")?0:3.9f:p.dart?p.id.equals("loki")?-2.583f:2.385f:p.arrow?-2.46f:0)*max(0,1-p.strike*.5f);
            if(p!=null&&p.rift!=null){
                if(name.startsWith("coronet_"))return p.rift.lateral(this);
            }
            if(p!=null&&p.eagle!=null&&name.equals("eagle"))return p.eagle.x;
            if(name.endsWith("_valve")&&p!=null&&(p.mode&Greek.EXPOSED)!=0)return x+sign*2.7f;
            return x;
        }
        public float depth(Pose p){
            if(chip>=0&&p!=null&&p.shards!=null&&p.shards[chip]!=null)return p.shards[chip].z;
            if(pit>=0&&p!=null&&p.heads!=null)return p.heads[pit].poolZ;
            if(hound>=0&&p!=null&&p.heads!=null&&name.startsWith("cerberus_"))return p.heads[hound].z;
            if(keyed(p))return z+p.frame.read(index,5);
            if(p!=null&&p.ball!=null&&name.equals("sun_ball"))return p.ball.depth;
            if(wyrm>=0&&p!=null&&p.serpent!=null)return p.serpent.z[wyrm];
            if(scout>=0&&p!=null&&p.ravens!=null)return p.ravens[scout].z;
            if(name.equals("loosed")&&p!=null)return -p.projected;
            if(p!=null&&p.hit!=0&&name.equals("root"))return z+.85f*p.hit;
            if(p!=null&&p.rift!=null){
                if(name.startsWith("coronet_"))return p.rift.depth(this);
                if(name.equals("core"))return z-p.rift.opening*2.6f;
            }
            if(p!=null&&p.eagle!=null&&name.equals("eagle"))return p.eagle.z;
            if(name.equals("barge")&&p!=null&&(p.mode&Egypt.LANDED)!=0)return z+14.4f;
            return z;
        }
        public float size(Pose p){
            if(pit>=0&&p!=null&&p.heads!=null)return p.heads[pit].poolSize;
            if(hound>=0&&p!=null&&p.heads!=null&&name.startsWith("cerberus_"))return p.heads[hound].size;
            if(p.ball!=null&&name.equals("sun_ball"))return p.ball.size;
            if(wyrm>=0&&p.serpent!=null)return p.serpent.size[wyrm];
            if(name.equals("thorn"))return min(1,max(.01f,(p.strike+10)/4));
            if(scout>=0&&p.ravens!=null)return p.ravens[scout].spread;
            if(name.equals("boulder"))return max(.01f,min(1,(p.strike+27)/7));
            if(p.ravens!=null&&(name.equals("hugin")||name.equals("munin")))return 1-p.ravens[0].spread;
            if(name.equals("sleipnir")&&p.mounted)return max(.01f,p.saddle);
            if(keyed(p))return p.frame.read(index,6);
            if(p.rift!=null)return p.rift.size(name,p);
            if(p.winged){
                if(name.endsWith("_primary"))return .52f+p.spread*.48f;
                if(name.endsWith("_wing")&&(p.id.equals("harpy")||p.id.equals("karasu_tengu")))
                    return .73f+.27f*p.spread-.11f*p.dive;
            }
            if(p.eagle!=null&&name.equals("eagle"))return 1+.17f*p.eagle.spread;
            if(name.equals("balance"))return max(.01f,min(1,(p.strike+50)/12));
            if(name.equals("sun")){
                if(p.shape.equals("noon"))return 1+max(0,min(1,(p.strike+48)/48))*.85f;
                if(p.id.equals("sekhmet")&&(p.mode&Egypt.ENRAGED)!=0)
                    return 1.17f+.139f*(float)sin(p.age*.548);
            }
            if(name.length()==6&&name.startsWith("drum_")&&p.drum==name.charAt(5)-'0')return 1.18f;
            if(name.startsWith("surge_"))return min(1.3f,.23f+max(0,(p.bite(name)+19)*.089f));
            if(name.startsWith("orochi_")){
                int index=name.charAt(7)-'0';
                float emerge=max(0,min(1,(p.strike+48-index*2)/12));
                return emerge*emerge*(3-2*emerge)*(1+.12f*max(0,1-abs(p.bite(name)+3)/8));
            }
            return 1;
        }
        public float height(Pose p){
            if(chip>=0&&p!=null&&p.shards!=null&&p.shards[chip]!=null)return p.shards[chip].y;
            if(pit>=0&&p!=null&&p.heads!=null)return p.heads[pit].poolY;
            if(hound>=0&&p!=null&&p.heads!=null&&name.startsWith("cerberus_"))return p.heads[hound].y;
            if(keyed(p)){
                float h=y+p.frame.read(index,4);
                return p.idleWeight==0?h:h+p.idleWeight*(heightBase(p)-y);
            }
            return heightBase(p);
        }
        private float heightBase(Pose p){
            if(p!=null&&p.ball!=null&&name.equals("sun_ball"))return p.ball.height;
            if(wyrm>=0&&p!=null&&p.serpent!=null)return p.serpent.y[wyrm];
            if(scout>=0&&p!=null&&p.ravens!=null)return p.ravens[scout].y;
            if(name.equals("munin")&&p!=null)return y+.78f*(float)sin(p.age*.57);
            if(p!=null&&name.contains("_coxa_")){
                int leg=name.charAt(name.length()-1)-'0';
                float step=stride(p,leg);
                return y-1.94f*max(0,(1-leg)*step)-.52f*step*step;
            }
            if(name.equals("kite")&&p!=null&&p.bird)return y-3.92f;
            if(name.equals("loosed")&&p!=null)return -p.elevation;
            if(p==null)return y;
            if(p.swim!=null&&name.equals("root"))return y-p.immersion*(.58f*p.breath+.21f);
            if(p.winged&&name.equals("root"))return y-.48f*p.flap*p.spread;
            if(p.rift!=null)return p.rift.height(this,p);
            if(p.eagle!=null&&name.equals("eagle"))return p.eagle.y;
            if(name.equals("root")&&p.shape.equals("height"))return y-p.casting*(4.15f+.61f*p.breath);
            if(p.id.equals("ra")&&(name.equals("barge")||name.equals("rider"))){
                if((p.mode&Egypt.LANDED)!=0)return y+(name.equals("rider")?4.45f:0);
                return y-.67f-.54f*p.breath;
            }
            if(p.shape.equals("emerge")&&name.equals("root"))return y+max(0,min(18,18*(1+p.strike/34)));
            if(name.equals("rider")&&p.mounted)return y-10.52f*p.saddle+p.bob;
            if(name.equals("sleipnir"))return (y+p.bob)*p.saddle;
            if(name.equals("hound"))return y+p.bob;
            return y;
        }
        private float stride(Pose p,int leg){
            return min(1,abs(p.walk)+p.pace)*(float)sin(p.age*.75+leg*2+sign*PI*.5);
        }
        public float pitch(Pose p){
            if(chip>=0)return 13+chip*55+p.strike*34;
            if(p.ball!=null&&name.equals("sun_ball"))return p.ball.turn;
            if(scout>=0&&p.ravens!=null)return p.ravens[scout].pitch;
            if(name.equals("loosed")&&keyed(p))return p.frame.read(index,0);
            if(name.equals("loosed"))return p.stone?53+p.strike*27:p.dart?-90+(p.id.equals("loki")?40*p.strike:p.aim*min(1,p.strike*.5f)):p.aim;
            if(name.equals("sight_line"))return p.aim*max(0,min(1,min((p.strike+19)/13,(14-p.strike)/10)));
            float angle=keyed(p)?p.frame.read(index,0):pitchBase(p);
            // The ending key is the bind pose. Restore breathing, head
            // tracking and secondary motion over the last twelve ticks.
            if(p.idleWeight!=0&&keyed(p))angle+=p.idleWeight*(pitchBase(p)-pitch);
            if(p.hit!=0)angle+=Performance.flinch(name,p);
            return p.swim==null||p.immersion==0||p.fallen>0?angle:p.swim.pitch(this,p,sign,angle);
        }
        private float pitchBase(Pose p){
            if(p.winged)return WingPose.pitch(this,p,sign);
            if(p.rift!=null)return p.rift.pitch(this,p,sign);
            if(joint>=0&&p.hoplite)return Hoplite.angle(p,joint,pitch);
            if(p.eagle!=null&&name.equals("eagle"))return p.eagle.pitch;
            if(p.shape.equals("eagle")&&name.endsWith("_arm"))return pitch-(sign>0?52:11)*p.casting;
            if(p.id.equals("minotaur")&&p.shape.equals("charge")){
                if(name.equals("head"))return pitch+(p.strike<0?9*p.lift:5);
                if(name.equals("chest"))return pitch+p.draw*9;
                if(name.endsWith("_arm"))return pitch+21*p.draw;
            }
            if(p.id.equals("cyclops_smith")&&(p.mode&Greek.EXPOSED)!=0){
                if(name.equals("head"))return pitch+24;
                if(name.equals("chest"))return pitch+21;
                if(name.equals("right_arm"))return pitch-41;
                if(name.equals("weapon"))return pitch+144;
            }
            if(p.id.equals("medusa")&&p.shape.equals("gaze")){
                if(name.startsWith("snake_"))return pitch+p.draw*(-11+5*(float)sin(p.age*.18+x));
                if(name.startsWith("viper_"))return pitch+17*p.draw;
                if(name.equals("head"))return pitch-p.draw*8;
                if(name.endsWith("_arm"))return pitch-p.draw*24;
            }
            if(name.equals("balance_arm"))return pitch;
            if(name.equals("jaw")&&p.id.equals("sekhmet")&&(p.mode&Egypt.ENRAGED)!=0)return pitch+14;
            if(name.contains("_coxa_")||name.contains("_tibia_")){
                int index=name.charAt(name.length()-1)-'0';
                float beat=stride(p,index);
                return pitch+beat*(name.contains("_coxa_")?16:-19);
            }
            if(name.endsWith("_elytron"))return pitch+((p.mode&Egypt.OPEN)!=0?27:p.recoil*9);
            if(name.endsWith("_plate")&&p.id.equals("sphinx_guardian"))return pitch+((p.mode&Egypt.OPEN)!=0?-38:0);
            if(name.startsWith("paper_")){
                float fold=(p.mode&Battle.FOLDED)!=0?1:p.shape.equals("leap")?min(1,max(0,(p.strike+20)/8))*min(1,max(0,(12-p.strike)/6)):0;
                return pitch+fold*27+p.breath*2;
            }
            if(name.equals("tongue"))return pitch+p.spring*36+12*p.breath;
            if((p.mode&Battle.BOW)!=0){
                if(name.equals("chest"))return pitch+29+3*p.breath;
                if(name.equals("head"))return pitch+38;
                if(name.endsWith("_arm"))return pitch-25;
            }
            if(name.equals("bowl_water"))return pitch-1.6f*p.breath;
            if(p.id.equals("fujin")&&(name.equals("bag")||name.endsWith("_arm")||name.endsWith("_elbow")))return pitch;
            if(name.endsWith("_cloven"))return pitch-sign*p.walk*(z>0?24:-22);
            if(name.equals("herd"))return pitch-4*p.lift+14*p.recoil;
            if(name.contains("_stride")||name.contains("_fetlock")){
                int index=name.charAt(name.length()-1)-'0';
                float beat=(float)sin(p.age*.92+(index<2?3:0)+index*.84+sign*.91);
                return pitch+(name.contains("_stride")?beat*27:max(0,-beat)*(index<2?22:-46))*p.pace;
            }
            if(name.endsWith("_hind")||name.endsWith("_pounce"))
                return pitch+(float)sin(p.age*.92+sign*.69)*(name.endsWith("_hind")?38:-43)*p.pace;
            if(name.endsWith("_paw")||name.endsWith("_hock"))
                return pitch-19*p.pace*max(0,(float)cos(p.age*.92+sign*.69));
            if(name.equals("kite"))return pitch+(float)sin(.157*(p.strike-15))*12-6;
            if(name.equals("snarl"))return pitch-19+9*(float)sin(p.age*.53);
            if(name.equals("mane"))return pitch+p.pace*6*(float)cos(p.age*.92);
            if(name.equals("bridle"))return pitch+4*p.breath+p.pace*9*(float)sin(p.age*.92);
            if(p.mounted){
                if(name.endsWith("_leg"))return pitch+(-37-pitch)*p.saddle;
                if(name.endsWith("_knee"))return pitch+(49-pitch)*p.saddle;
                if(name.equals("right_arm"))return pitch-34;
                if(name.equals("left_arm"))return pitch-38;
                if(name.equals("weapon"))return pitch+98;
                if(name.equals("chest"))return pitch+5+p.bob*3;
                if(name.equals("cloak"))return pitch+29;
            }
            if(p.mode!=0&&(p.mode&Battle.DAZED)!=0&&name.equals("chest"))return pitch+17+3*p.breath;
            if(name.startsWith("jaw_wave_")){
                float t=p.bite(name);
                return pitch+3*p.breath+37*max(0,min(1,(t+13)/6))*max(0,min(1,(1-t)/6));
            }
            if(hound>=0&&p.heads!=null)return name.startsWith("maw_")?p.heads[hound].bite:p.heads[hound].pitch;
            if(name.startsWith("snake_"))return pitch+8*(float)sin(p.age*.21+x*.31)-17*p.lift+37*p.recoil;
            if(name.startsWith("viper_"))return pitch+7*(float)sin(p.age*.29+x*.27)+11*p.lift;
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
            if(chip>=0)return (chip-1)*(39-p.strike*13);
            if(hound>=0&&p!=null&&p.heads!=null&&name.startsWith("cerberus_"))return 0;
            if(wyrm>=0&&p.serpent!=null)return p.serpent.yaw[wyrm];
            if(scout>=0&&p.ravens!=null)return p.ravens[scout].yaw;
            if(name.equals("loosed")&&p.stone)return -18-p.strike*13;
            if(name.equals("coin"))return (keyed(p)?p.frame.read(index,1):yaw)+p.age*8;
            float angle=keyed(p)?p.frame.read(index,1):yawBase(p);
            if(p.idleWeight!=0&&keyed(p))angle+=p.idleWeight*(yawBase(p)-yaw);
            return p.swim==null||p.immersion==0||p.fallen>0?angle:p.swim.yaw(this,p,sign,angle);
        }
        private float yawBase(Pose p){
            if(p.winged)return WingPose.yaw(this,p,sign);
            if(joint>=0&&p.hoplite)return Hoplite.angle(p,joint+1,yaw);
            if(p.eagle!=null&&name.equals("eagle"))return p.eagle.yaw;
            if(name.equals("barge"))return yaw+3*p.breath;
            if(name.equals("rider")&&p.id.equals("ra"))return yaw-6*p.breath;
            if(name.endsWith("_elytron"))return yaw+sign*((p.mode&Egypt.OPEN)!=0?57:6*p.lift);
            if(name.endsWith("_jaw")&&p.id.equals("solar_scarab"))return yaw-sign*(25*p.lift-7*p.recoil);
            if(name.equals("head")&&p.id.equals("sphinx_guardian"))return yaw+12*p.breath-p.twist*.5f;
            if(name.startsWith("orochi_"))return yaw-(float)toDegrees(Sequence.spread(name.charAt(7)-'0'))*.61f;
            if(p.mounted&&name.equals("weapon"))return yaw-18;
            if(name.equals("kite"))return yaw+180;
            if(name.equals("soar"))return (yaw+42*(float)sin(p.age*.064))*(p.eagle==null?1:1-p.eagle.spread);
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
            if(hound>=0&&p!=null&&p.heads!=null&&name.startsWith("cerberus_"))return p.heads[hound].roll;
            if(name.equals("loosed")&&keyed(p))return p.frame.read(index,2);
            if(name.equals("loosed")&&p.stone)return -21+p.strike*17;
            if(name.equals("loosed")&&!p.arrow)return p.strike*(p.dart?18:32);
            if(scout>=0&&p.ravens!=null)return p.ravens[scout].roll;
            if(p.ravens!=null&&name.startsWith("scout_")&&name.endsWith("_wing"))
                return sign*p.ravens[name.charAt(6)-'0'].wing;
            if(name.equals("munin_left_wing")||name.equals("munin_right_wing"))
                return roll+sign*(float)sin(p.age*.57)*46;
            float angle=keyed(p)?p.frame.read(index,2):rollBase(p);
            // The five emblems move inward while the wheel turns. Preserve
            // their counter-rotation up to the handoff to ambient motion.
            if(p.entry>=0&&p.rift!=null&&keyed(p)&&name.startsWith("coronet_"))angle-=p.orbit;
            else if(p.idleWeight!=0&&keyed(p))angle+=p.idleWeight*(rollBase(p)-roll);
            if(p.hit!=0&&name.equals("head"))angle+=7*p.hit;
            return p.swim==null||p.immersion==0||p.fallen>0?angle:p.swim.roll(this,p,sign,angle);
        }
        private float rollBase(Pose p){
            if(p.winged)return WingPose.roll(this,p,sign);
            if(p.rift!=null)return p.rift.roll(this,p,sign);
            if(joint>=0&&p.hoplite)return Hoplite.angle(p,joint+2,roll);
            if(p.eagle!=null&&name.equals("eagle"))return p.eagle.roll;
            if(p.eagle!=null&&name.endsWith("_wing")){
                float t=p.eagle.spread;
                return roll+sign*(float)(sin(p.age*.63)*36*t+sin(p.age*.33)*24*(1-t));
            }
            if(p.shape.equals("eagle")&&name.endsWith("_arm"))return roll-sign*p.casting*7;
            if(p.id.equals("medusa")&&p.shape.equals("gaze")&&name.endsWith("_arm"))return roll-sign*34*p.draw;
            if(name.equals("balance_arm")||p.id.equals("anubis")&&name.endsWith("_scale")){
                float step=p.cue==null?0:(float)p.cue.special/Egypt.total(p.cue);
                float tilt=(1-step)*(12+6*(float)sin(p.age*.137));
                return roll+(name.equals("balance_arm")?tilt:-tilt);
            }
            if(name.equals("sun"))return roll+p.breath*5;
            if(name.endsWith("_plate")&&p.id.equals("sphinx_guardian"))
                return roll-sign*((p.mode&Egypt.OPEN)!=0?37:0);
            if(name.equals("thunder_sign"))return roll+p.breath*12;
            if(name.equals("magatama"))return roll+p.breath*2+p.twist*.21f;
            if(p.id.equals("fujin")&&name.endsWith("_arm"))return roll;
            if(name.endsWith("_aero"))return roll+sign*(float)sin(p.age*.62)*34;
            if(name.equals("kite"))return roll+17*(float)cos(.157*(p.strike-15));
            if(p.mounted){
                if(name.endsWith("_leg"))return roll+(-sign*38-roll)*p.saddle;
                if(name.endsWith("_knee"))return roll+(sign*31-roll)*p.saddle;
                if(name.equals("weapon"))return roll-11;
                if(name.equals("right_arm"))return roll+7;
            }
            if(name.endsWith("_arm")&&!p.quadruped)return roll-sign*(p.casting*53+p.spring*24)-p.twist*.55f;
            if(name.endsWith("_wing"))return roll+sign*(float)sin(p.age*.33)*24;
            if(name.endsWith("_valve"))return roll+sign*((p.mode&Greek.EXPOSED)!=0?28:50*p.recoil);
            if(name.equals("halo"))return roll+p.age*.68f;
            if(name.equals("head"))return roll+p.breath*2;
            return roll;
        }
    }
    public static final class Pose {
        public final float walk,age,breath,lift,recoil,twist,guard,casting,spring;
        float flight,spin,flightY,flightX;
        final boolean gown,quadruped,hound,bird,mounted,elite;
        final float pace,bob;
        final boolean hoplite,shaft,arrow,stone,dart;
        final float saddle;
        final RavenPose[] ravens;
        final Serpent serpent;
        final SunBall ball;
        final Hounds[] heads;
        final Smith[] shards;
        final float projected,elevation,aim;
        MotionBook.Frame frame;
        float hit,fallen,still,idleWeight,entry=-1;
        /** Inlays gather light during the tell. A little of that light
         * reaches the grip, forearms, face, then shoulders of the caster. */
        int runeLight(){
            if((mode&Battle.PETRIFIED)!=0)return 0;
            if(fallen>0)return max(0,round(10*(1-fallen/20)));
            if(ClientPrefs.LOCAL.steady())return cue!=null?10:id.equals("hitodama")?13:7;
            if(entry>=0)return round(8+7*max(0,1-abs(entry-41)/31));
            if(frame!=null&&frame.trail!=null)return 15;
            if(cue!=null)return round(10+5*min(1,max(0,1+strike/20)));
            if(rift!=null)return 12;
            return id.equals("hitodama")?13:7;
        }
        int weaponLight(){
            if(fallen>0||(mode&Battle.PETRIFIED)!=0)return 0;
            if(ClientPrefs.LOCAL.steady())return cue!=null||rift!=null?4:0;
            if(entry>=0)return round(11*max(0,1-abs(entry-41)/28));
            if(frame!=null&&frame.trail!=null)return 10;
            if(cue!=null)return round(4+5*min(1,max(0,1+strike/16)));
            if(rift!=null)return 7;
            return 0;
        }
        // A shadow can disappear in a dark ritual or with fast graphics.
        // Keep the real clasp, eyes or star readable from the first frame.
        // The rim and the rest of the costume stay below the inlay.
        int inlay(Bone b){
            if(b.token&&fallen<=0&&(mode&Battle.PETRIFIED)==0)return max(14,runeLight());
            return runeLight();
        }
        int reflection(Bone b){
            if(fallen>0||(mode&Battle.PETRIFIED)!=0)return 0;
            int local=b.falloff==15?0:max(0,weaponLight()-b.falloff);
            if(b.token)return max(10,local);
            // Preserve local shading. The face and shoulders separate first,
            // then the lower silhouette, even with no sky light.
            int ambient=elite?(b.falloff<3?6:b.falloff==3?5:4):3;
            return max(ambient,local);
        }
        float facing(float current,float aim){
            if(still<=0)return current;
            float diff=(aim-current)%360;
            return current+still*(diff>180?diff-360:diff< -180?diff+360:diff);
        }
        final float draw,send;
        Olympus.Eagle eagle;
        boolean hidden(){return Greek.hidden(cue,strike);}
        static boolean distant(Cue cue){
            if(cue==null)return false;
            if(cue.projectile()||cue.kind.id.equals("odin")&&cue.action==2)return true;
            switch(cue.move.shape){
                case "sweep":case "snake":case "beats":case "uraeus":case "boulder":case "shards":case "hammer":case "fault":case "eagle":case "eight":case "echo":return true;
                default:return false;
            }
        }
        int mode;
        boolean winged;
        final SwimPose swim;
        float immersion;
        float spread,flap,dive;
        Pose motionBlend(float progress){
            float amount=progress*progress*(3-2*progress);
            if(winged)spread=amount;
            if(swim!=null)immersion=amount;
            return this;
        }
        final Cue cue;
        final int drum;
        int reflections(){return cue!=null&&shape.equals("echo")&&id.equals("tsukuyomi")?cue.marks:0;}
        Pose reflection(int i){
            float time=strike-i*20;
            if(time>=20)return null;
            return new Pose(cue.kind,age-i*7-4,0,1,max(0,time+26)).with(Battle.SHADE);
        }
        private final boolean moving;
        boolean project(Motion path,double x,double y,double z){
            return moving&&path.project(cue,strike,y)&&hypot(x-path.x,z-path.z)<8&&abs(path.y-y)<5;
        }
        final RiftPose rift;
        public Pose with(int flags){
            mode=flags;
            if(rift!=null)rift.state(flags);
            if(winged)spread=(flags&Flight.AIR)!=0?1:0;
            if(swim!=null)immersion=(flags&Swim.WATER)!=0?1:0;
            return this;
        }
        // Keep the eye on the target through the release. Blinks happen
        // locally, out of combat, at slightly different times per actor.
        int blinkOffset;
        int expression(){
            if(fallen>=6||hit>.48f||entry>=0&&entry<16)return 2;
            if(entry>=32&&entry<56)return 1;
            if(!shape.isEmpty())return strike>=-12?1:0;
            int at=((int)age+blinkOffset)%193;
            return at>=71&&at<=73||at>=168&&at<=169?2:0;
        }
        final String id,shape;
        final float strike,orbit;
        final int phase;
        float bite(String name){return strike-Sequence.bite(name.charAt(name.length()-1)-'0',phase);}
        public Pose(Roster.Kind kind,float age,float speed,int action,float elapsed){
            this(kind,age,speed,action,elapsed,null);
        }
        public Pose(Roster.Kind kind,float age,float speed,int action,float elapsed,Cue cue){
            this.age=age;id=kind.id;elite=kind.elite;
            if(cue!=null&&cue.action!=action)cue=null;
            this.cue=cue;
            moving=cue!=null&&elapsed>=cue.wind-(kind.aquatic?6:0);
            phase=cue==null?1:cue.phase;
            orbit=id.equals("nameless")?(age*1.14f)%360:0;
            walk=(float)sin(age*.57)*min(1,max(0,speed-.004f)*4.3f);
            breath=(float)sin(age*.104);
            gown=kind.id.equals("hel");
            quadruped=kind.id.equals("runic_wolf")||kind.id.equals("nile_crocodile")||kind.id.equals("sphinx_guardian");
            Roster.Move move=action>0&&(action<=kind.moves.length||action>=100&&action<=102)?Cue.resolve(kind,action,phase):null;
            shape=move==null?"":move.shape;
            boolean combo=shape.equals("combo")||shape.equals("beats")||shape.equals("paw");
            boolean block=shape.equals("parry")||shape.equals("guard");
            boolean cast=shape.equals("height")||shape.equals("links")||shape.equals("eagle")||shape.equals("eddies")||shape.equals("crossing")||shape.equals("noon")||shape.equals("night")||shape.equals("haze")||shape.equals("ridge")||shape.equals("river")||shape.equals("reflect")||shape.equals("drums")||shape.equals("dusk")||shape.equals("beams")||shape.equals("call")||shape.equals("storm")||shape.equals("scales")
                    ||shape.equals("sun")||shape.equals("orbit")||shape.equals("eight")||shape.equals("shift")||shape.equals("vortex")||shape.equals("mark");
            int span=cue!=null?cue.wind:move==null?0:move.wind;
            if(cue==null&&action>=1&&action<=5&&id.equals("nameless"))span+=Convergence.PROMPT;
            float t=move==null?0:min(1,max(0,elapsed/span));
            strike=cue!=null&&cue.resume>0?cue.resume+max(0,elapsed-span):elapsed-span;
            int duration=cue!=null?cue.duration:move==null?0:Sequence.length(id,move,phase);
            int slot=MotionBook.choose(cue,action);
            frame=MotionBook.sample(id,slot,span,MotionBook.local(id,slot,duration,strike));
            boolean slag=id.equals("cyclops_smith")&&shape.equals("boulder");
            stone=slag||id.equals("mountain_troll")&&shape.equals("bolt");
            shards=shape.equals("shards")?Smith.scatter(cue,strike,kind.height):null;
            ravens=shape.equals("twins")&&id.equals("odin")&&strike>=-30?
                new RavenPose[]{new RavenPose(cue,strike,age,0),new RavenPose(cue,strike,age,1)}:null;
            heads=shape.equals("beats")&&id.equals("hades")?Hounds.rise(cue,strike,kind.height):null;
            arrow=shape.equals("bolt")&&id.endsWith("_archer");
            dart=action==Cue.KNIFE;
            serpent=shape.equals("snake")?Serpent.cast(strike,phase,kind.height):
                shape.equals("uraeus")?Serpent.solar(strike,kind.height):null;
            ball=shape.equals("boulder")&&id.equals("solar_scarab")?SunBall.cast(cue,kind,strike):null;
            boolean projectile=slag||shape.equals("bolt");
            float distance=projectile&&strike>=0?(float)(cue==null?min(move.reach,(strike+1)*.85+(stone?.95:0)):
                strike>=cue.duration?0:min(cue.limit,Motion.distance(cue,strike))):0;
            if(slag&&strike>=0)distance=strike>=duration?0:(float)Smith.rock(cue==null?16:cue.limit,strike);
            projected=distance*31/kind.height;
            float angle=arrow?1:max(0,min(1,strike*.5f));
            aim=projectile&&cue!=null?-(float)toDegrees(atan(cue.pitch))*(dart?1:angle):0;
            elevation=slag?(float)Smith.arc(strike/max(1,duration-1))*31/kind.height:
                projectile?(float)((Cue.origin(kind)+(cue==null?0:distance*cue.pitch*angle))*31/kind.height):0;
            winged=kind.flying;
            if(winged){
                flap=WingPose.beat(id,age);
                if(shape.equals("dash")){
                    float end=cue==null?12:cue.duration+1;
                    dive=max(0,min(1,min((strike+4)/4,(end-strike)/min(4,end))));
                }
            }
            hoplite=Hoplite.armed(id);
            shaft=shape.equals("combo")||shape.equals("line")||shape.equals("tactic")||shape.equals("cone")||shape.equals("phalanx");
            draw=move==null?0:Hoplite.ready(elapsed);
            swim=kind.aquatic?new SwimPose(this,speed):null;
            float timing=strike;
            if(combo&&strike>0){
                timing=strike%Sequence.interval(id,move);
                if(timing>=8)timing-=Sequence.interval(id,move);
            }
            send=shape.equals("phalanx")?0:Hoplite.send(timing);
            if(shape.equals("eagle"))eagle=Olympus.Eagle.pass(strike,cue==null?18:cue.limit);
            drum=id.equals("raijin")?Japan.drum(shape,phase,cue,elapsed<span?elapsed-span:strike):-1;
            boolean change=id.equals("loki")&&shape.equals("dash")&&strike>=-9;
            float turn=change&&cue!=null?cue.wolfTicks():15;
            hound=change&&strike<turn;
            bird=change&&strike>=turn;
            mounted=id.equals("odin")&&shape.equals("dash")&&strike>=-24;
            float mount=mounted?min(1,max(0,min((strike+24)/11,(duration-strike)/7))):0;
            saddle=mount*mount*(3-2*mount);
            pace=(shape.equals("charge")||shape.equals("dash")||shape.equals("lunge"))?max(0,min(1,(strike+7)/7)):0;
            bob=-pace*(.47f+.44f*(float)cos(age*.92));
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
            rift=kind.group==5?new RiftPose(this,action,elapsed):null;
            if(shape.equals("hammer")&&strike>=0&&strike<duration){
                float out=min(strike,duration-strike);
                float bind=max(0,min(1,1-out));
                float line=cue==null?(float)move.hammerDistance(strike):(float)cue.hammer(strike);
                // The center of the held hammer sits 13 units below the
                // grip. Blend the first and last metre into the wrist pose.
                flight=max(.001f,line+(1.54f-line)*bind);
                flightX=-.18125f*bind;
                flightY=(float)(kind.height*.55+line*(cue==null?0:cue.pitch)*(1-bind));
                spin=-90+360*max(1,round(duration/11f))*strike/duration;
                return;
            }
            if(shape.equals("fault"))
                Olympus.trident(this,Olympus.distance(cue),0,cue==null?0:cue.floor-cue.y,strike<0?strike*28/span:strike);
        }
    }
}
