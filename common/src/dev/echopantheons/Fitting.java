package dev.echopantheons;

import dev.echopantheons.RigView.Transform;
import java.util.*;
import static java.lang.Math.*;

/** Bind the real equipment meshes to a display figure. All offsets are
 * expressed in sixteenths of a block, including the grip within the fist. */
final class Fitting {
    private static final String[] SLOTS={"helmet","chestplate","leggings","boots"};
    private final Transform head=new Transform(),arm=new Transform(),body=new Transform(),
        offArm=new Transform(),leg=new Transform(),offLeg=new Transform();
    private final Transform local=new Transform(),turn=new Transform(),pivot=new Transform(),offset=new Transform();
    private final Map<String,Transform> joints=new HashMap<>();
    private final List<Layer> layers=new ArrayList<>();
    private final String hand,helmet;
    private final boolean shield,longHaft,drum,bolt,broad,crown;

    static final class Layer {
        final Mesh model;
        final Portrait.Skin skin;
        Layer(Mesh model,BookView.Canvas g){
            this.model=model;
            skin=g.loadSkin(model.key);
        }
    }

    Fitting(BookView.Canvas g,int school,String held,boolean diadem,List<Layer> keep){
        hand=held;crown=diadem;
        joints.put("head",head);
        joints.put("body",body);
        joints.put("right_arm",arm);
        joints.put("left_arm",offArm);
        joints.put("right_leg",leg);
        joints.put("left_leg",offLeg);
        String grip=Content.HELD.get(hand);
        shield="shield".equals(grip);
        longHaft="polearm".equals(grip)||"staff".equals(grip);
        bolt=hand.equals("olympian_javelin");
        drum=hand.equals("thunder_drum");
        broad=drum||hand.equals("tengu_fan")||hand.equals("moon_mirror")||
            hand.equals("mjolnir")||hand.equals("ritual_hammer");
        String prefix=Content.SCHOOL[school]+"_";
        helmet=prefix+"helmet";
        add(g,keep,"exhibit/stand",Mesh::stand);
        for(String suffix:SLOTS){
            String key=prefix+suffix;
            add(g,keep,"worn/"+key,()->Mesh.worn(key));
        }
        if(diadem)add(g,keep,"worn/heavens",Mesh::diadem);
        else for(Layer l:keep)if(l.model.key.equals("worn/heavens"))layers.add(l);
        if(!hand.isEmpty())add(g,keep,"held/"+hand,()->Mesh.held(hand));
    }
    // When browsing many weapons, keep just the current outfit. Reuse
    // unchanged layers without decoding the texture pack again.
    private void add(BookView.Canvas g,List<Layer> keep,String key,java.util.function.Supplier<Mesh> source){
        for(Layer l:keep)if(l.model.key.equals(key)){layers.add(l);return;}
        layers.add(new Layer(source.get(),g));
    }
    List<Layer> layers(){return layers;}
    boolean ready(){
        for(Layer l:layers)if(l.skin==null&&(crown||!l.model.key.equals("worn/heavens")))return false;
        return true;
    }
    void render(Portrait stage,int motion,int tick){
        double t=2*PI*tick/(motion==1?28:76);
        double stride=motion==1?sin(t)*25:0;
        double inspect=motion==2?.5-.5*cos(t):0;
        double base=motion==1?-.56*abs(sin(t)):.11*sin(t);
        boolean armed=!hand.isEmpty();
        double swing=armed?stride*.24:stride;
        double pitch=(shield?-54:drum?-62:armed?-41:-7)-inspect*17+swing;
        arm.set(-5,2+base,0,pitch,drum?32:armed?20:0,armed?(bolt?32:broad?31:23):8);
        head.set(0,base,0,1+inspect*12,6+inspect*21+sin(t)*2,0);
        body.set(0,base,0,0,0,0);
        offArm.set(5,2+base,0,-7-stride,0,-8);
        leg.set(-1.9,12+base,0,-4-stride,0,3);
        offLeg.set(1.9,12+base,0,4+stride,0,-3);
        for(Layer l:layers){
            Mesh model=l.model;
            Mesh.Bone root=model.roots.get(0);
            if(model.key.startsWith("held/")){
                stage.held(root,l.skin,grip(inspect,swing),Grip.REST);
            }else if(model.key.equals("worn/heavens")){
                if(!crown)continue;
                double rise=Honors.lift(helmet,(float)(t/.075));
                stage.mounted(root.children.get(0),l.skin,head.apply(local.set(0,-rise,0,0,0,0),offset));
            }else{
                for(int i=0;i<root.children.size();i++){
                    Mesh.Bone b=root.children.get(i);
                    stage.mounted(b,l.skin,joints.get(b.name));
                }
            }
        }
    }
    private Transform grip(double inspect,double swing){
        double x=arm.x(-1,8.13,-.32),y=arm.y(-1,8.13,-.32),z=arm.z(-1,8.13,-.32);
        double pitch=(shield?1:longHaft?36:drum?33:broad?19:31)+swing*.4-inspect*12;
        double yaw=(shield?14:-9)+inspect*(shield?-21:54);
        double roll=shield?5:bolt?1:longHaft?-7:drum?-42:broad?-26:-14;
        // Twist around the haft, not around the player's vertical axis.
        local.set(x,y,z,pitch,0,roll).apply(turn.set(0,0,0,0,yaw,0),pivot);
        return shield?pivot.apply(local.set(0,0,-3.22,0,0,0),offset):pivot;
    }
}
