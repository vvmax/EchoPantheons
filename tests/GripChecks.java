package dev.echopantheons;

import dev.echopantheons.SandboxWorld.Guest;
import dev.echopantheons.RigView.Transform;
import java.util.*;
import static java.lang.Math.*;
import static dev.echopantheons.Flourish.*;
import static dev.echopantheons.SandboxWorld.check;

/** Match the gallery against real server-side use, including conditional
 * skills. Motion and hinge transforms are sampled between ticks too. */
public final class GripChecks {
    private static int frames;
    private static void same(Grip a,Grip b,String where){
        double error=abs(a.x-b.x)+abs(a.y-b.y)+abs(a.z-b.z)+abs(a.pitch-b.pitch)
            +abs(a.yaw-b.yaw)+abs(a.roll-b.roll)+abs(a.power-b.power)+abs(a.travel-b.travel);
        check(error<1e-5,where+" error "+error);
    }

    private static void run(Handling h,Mesh mesh){
        String key=h.key;
        Guest p=PowerChecks.setup(key);
        long now=p.now();
        if(key.equals("lion_blade")){p.state().rage=3;p.state().rageEnd=now+100;}
        if(key.equals("poseidon_trident")&&h.kind==DASH){p.crouch=true;p.wet=true;}
        if(key.equals("perun_axe")){
            PowerChecks.Dummy t=PowerChecks.target(p,1);PowerChecks.target(p,2);
            p.state().storm=now+160;Powers.melee(p,t,8);
        }else PowerChecks.use(p);
        p.tick(60);
        int prep=0,length=0;
        for(Flourish f:p.fx){
            if(f.kind==WIND)prep=f.duration;
            if(f.kind==h.kind||f.kind==BACK)length+=f.duration;
        }
        check(h.lead==prep&&length==h.duration,key+" cue expected "+h.lead+"+"+h.duration+" got "+prep+"+"+length);
        Object scene=new Object();
        Trails.tick(scene,now);
        RigView rig=new RigView();
        Transform hand=new Transform();
        Mesh.Bone root=mesh.roots.get(0);
        Set<Mesh.Bone> seen=new HashSet<>();
        boolean moving=false;
        for(int tick=0;tick<h.frames;tick++){
            long time=now+tick-Handling.PAD;
            Trails.tick(scene,time);
            for(Flourish f:p.fx)if(f.start==time)Trails.add(Flourish.decode(f.encode(68)));
            check(Grip.pose(key,69,time,false)==Grip.REST,"leaked gesture "+key);
            Grip frame=Grip.pose(key,68,time,false);
            if(key.equals("moon_mirror")){
                check(frame==Grip.REST,"second mirror in hand");
                Grip[] seenWard={Grip.REST};
                Trails.models(Trails.view(),(id,x,y,z,yaw,pitch,roll,size,pose)->{
                    check(size>0&&size<=.54f&&id.equals(key),"wall position");
                    seenWard[0]=pose;
                },time);
                if(h.sample(tick).power>0)same(seenWard[0],h.sample(tick),"charm projection");
                else check(seenWard[0]==Grip.REST,"stray mirror");
            }else if(h.kind==FLY&&time>=now+prep&&time<now+prep+length)
                check(frame==Grip.HIDDEN,"duplicate missile "+key+" @ "+tick);
            else same(frame,h.sample(tick),key+" pose @ "+tick);
            h.track(tick,hand);
            rig.held(root,h.sample(tick),hand,(b,x)->{
                seen.add(b);
                for(double m:x.m)check(Double.isFinite(m)&&abs(m)<65,"bad pivot "+b.name);
            });
            for(int i=0;i<4;i++){
                Grip sub=Grip.pose(key,68,time+.25*i,false);
                check(sub.power>=0&&sub.power<=1&&Float.isFinite(sub.roll+sub.yaw+sub.pitch+sub.travel),key);
                ArmMotion arm=ArmMotion.read(key,68,time+.25*i);
                check(ArmMotion.read(key,69,time+.25*i)==null,"leaked gesture "+key);
                if(arm!=null){
                    check(abs(arm.lift)<PI&&abs(arm.sweep)<PI/2&&abs(arm.out)<PI/2&&abs(arm.counter)<200,"joint limit "+key);
                    if(abs(arm.lift)>.2)moving=true;
                    if(h.kind==FLY&&sub==Grip.HIDDEN&&time==now+prep)
                        check(arm.lift<-.35,"throw lost shoulder "+key);
                }
                frames++;
            }
        }
        // The mirror is worn separately. Perun uses the game's melee swing.
        check(moving==!(key.equals("moon_mirror")||key.equals("perun_axe")),key+" arm response");
        check(ArmMotion.read(key,68,now+h.frames)==null,key+" arm stayed up");
        check(seen.size()==mesh.bones.size(),key+" missing hinge");
        check(Grip.pose(key,68,now+h.frames,false)==Grip.REST,key+" did not relax");
    }
    private static void joints(){
        for(String key:new String[]{"gungnir","ra_staff","oni_kanabo","thunder_drum"}){
            Handling h=Handling.of(key).get(0);
            ArmMotion end=ArmMotion.movement(key,WIND,h.lead,h.lead);
            ArmMotion start=ArmMotion.movement(key,h.kind,0,h.duration);
            check(abs(start.lift-end.lift)+abs(start.sweep-end.sweep)+abs(start.out-end.out)<1e-5,
                key+" shoulder jumps at release");
            if(h.kind!=FLY)check(start.counter==end.counter,key+" wrist jumps at release");
        }
        for(int t=2;t<=4;t++){
            ArmMotion a=ArmMotion.movement("ares_spear",BEAM,t,11);
            check(abs(a.lift+toRadians(72))<.001&&a.counter==-141,"lunge "+t);
        }
        Mesh fan=Mesh.held("tengu_fan");
        Grip open=Grip.action("tengu_fan",DASH,3,10);
        check(fan.bones.size()==10,"fan spokes");
        for(int i=0;i<9;i++){
            Mesh.Bone b=fan.nodes.get("leaf_"+i);
            check(abs(Grip.REST.roll(b)+8.4*(i-4))<.001&&open.roll(b)==0,"spoke "+i);
        }
        Mesh drum=Mesh.held("thunder_drum");
        Grip hit=Grip.action("thunder_drum",WAVE,0,12);
        same(Grip.action("thunder_drum",WIND,10,10),hit,"beat discontinuity");
        Mesh.Bone a=drum.nodes.get("bead_left"),b=drum.nodes.get("bead_right");
        check(hit.roll(a)==-hit.roll(b)&&a.z==-b.z,"twin drum");
        // Weight centres end inside the playing surface, away from the rim.
        for(Mesh.Bone bead:new Mesh.Bone[]{a,b}){
            double angle=toRadians(hit.roll(bead)),s=signum(bead.x),r=abs(bead.x)/6;
            double x=bead.x+r*(2.92*s*cos(angle)-3.36*sin(angle));
            double y=r*(2.92*s*sin(angle)+3.36*cos(angle));
            check(hypot(x,y)<3.1*r,"cord missed "+bead.name);
        }
        check(Grip.action("ra_staff",WIND,16,16).travel==Grip.action("ra_staff",BEAM,0,11).travel,"sun jumped");
    }
    public static void main(String[] args){
        joints();
        int objects=0,studies=0;
        for(String key:Content.HELD.keySet()){
            List<Handling> list=Handling.of(key);
            if(list.isEmpty()){check(Content.ITEMS.get(key).cooldown==0,key+" missing");continue;}
            Mesh mesh=Mesh.held(key);
            objects++;
            for(Handling h:list){run(h,mesh);studies++;}
        }
        check(objects==21&&studies==22,"coverage "+objects+" / "+studies);
        System.out.println("Grip PASS "+objects+" weapons, "+studies+" studies, "+frames+" samples");
    }
}
