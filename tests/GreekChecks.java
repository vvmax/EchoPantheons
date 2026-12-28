package dev.echopantheons;

import static java.lang.Math.*;
import static dev.echopantheons.SandboxWorld.*;
import static dev.echopantheons.EgyptChecks.ritual;

public final class GreekChecks {
    static void phalanx(){
        Duel f=new Duel("ares");Cue c=f.start(3,2);
        f.skip(c.wind);
        check(f.summons.size()==3,"all three files");
        Duel left=f.summons.get(0),center=f.summons.get(1),right=f.summons.get(2);
        check(left.mode==Greek.RANK&&left.b.pause(left),"owned warrior cannot walk away");
        center.release();right.path=false;
        f.skip(2);check(c.gone(1)&&c.gone(2)&&!right.alive&&!c.gone(0),"blocked + dead files");
        f.at(-12,-4);check(left.b.greek.wound(left,f.p,4,1)==8,"flank");
        f.at(-6,-4);f.skip(46);
        check(f.hits==1&&f.last==4&&(left.mode&Greek.POINT)!=0,"individual thrust");
        f.at(-3,0);f.skip(24);
        check(f.hits==1,"dead file has no thrust");
        f.at(-2,-4);f.finish();
        check(f.hits==2,"second phase synchronized thrust");
    }
    static void wisdom(){
        Duel f=new Duel("athena");f.start(2,2);
        for(int i:new int[]{1,1,2,2})f.b.wounded(f,f.p,i);
        check(f.mode==0,"reset streak");
        f.b.wounded(f,f.p,2);check(f.mode==Greek.RANGED,"adapt");
        check(f.b.greek.wound(f,f.p,8,2)==4&&f.b.greek.wound(f,f.p,8,1)==8,"limited adaptation");
        f.b.load(f.b.save(),0,0);
        f.at(-4,0);check(f.b.greek.wound(f,f.p,8,2)==8,"flank");
        f.at(4,0);f.skip(59);check(f.b.greek.wound(f,f.p,8,2)==4,"last protected tick");
        f.next();check(f.b.greek.wound(f,f.p,8,2)==8,"defense expires");
        for(int category:new int[]{1,2}){
            f=new Duel("athena");Cue attack=f.start(2,2);
            f.skip(attack.wind);
            for(int i=0;i<3;i++)f.b.wounded(f,f.p,category);
            for(int t=0;t<60;t++){
                if(t%13==0)f.b.load(f.b.save(),0,0);
                check(f.b.greek.wound(f,f.p,8,category)==4&&f.b.greek.wound(f,f.p,8,3-category)==8,"wrong protection on reload");
                f.next();
            }
            check(f.b.greek.wound(f,f.p,8,category)==8&&f.mode==0,"repeat warnings extended armor");
        }
        f=new Duel("athena");f.at(4,0);f.start(1,1);f.finish();
        check(f.hits==1&&abs(f.p.vx)>.12,"wall has thickness");
        f=new Duel("medusa");f.p.lx=-1;f.p.lz=0;
        f.start(1,2);f.finish();check(f.p.state().stone>f.world.now&&f.hits==0,"stone without damage");
        f.next();check(!f.b.busy(),"do not aim a follow-up at petrified player");
        f.skip(18);check(f.b.cue()!=null&&f.b.cue().wind==24,"separate warning");
        f=new Duel("medusa");f.p.lx=-1;f.p.lz=0;f.p.ly=.85;
        f.start(1,1);f.finish();check(f.p.state().gaze==0,"downcast gaze");
    }
    static void ocean(){
        Duel f=new Duel("poseidon");Cue c=f.start(2,1);f.at(5,0);
        f.skip(c.wind+59);check(f.p.vx<-.07&&f.p.vx>=-.08001&&f.hits==0,"bounded pull");
        f.next();check(f.last==6&&f.hits==1,"eddy core");
        f=new Duel("poseidon");f.at(4,0);f.start(1,2);
        f.p.position=f.p.position.plus(0,1,0);f.finish();check(f.hits==0,"above the wave");
        f.next();c=f.b.cue();check(c.move.shape.equals("fault")&&c.wind==20&&c.has(Cue.ECHO),"one fissure");
        check(f.sample(c,0,9,4)!=Zones.HAZARD,"no side fissure");
    }
    static void underworld(){
        Duel f=ritual("hades");f.at(4,0);Cue c=f.start(1,2);
        Point lamp=f.fight.altar.scheme().find("fire",c.special).at(CENTER);
        check(f.world.mode(lamp.x,lamp.y,lamp.z)==0&&f.fight.record.has("dark"),"one lamp out");
        f.skip(c.wind);
        check(Greek.hidden(c,0),"invisible");
        f.p.position=lamp.offset(1,0);
        for(int i=0;i<4;i++){Ritual.touch(f.p,lamp);f.skip(4);}
        check(!c.gone(6),"hold to light");
        Ritual.touch(f.p,lamp);f.next();
        check(c.gone(6)&&c.duration<61&&!f.fight.record.has("dark"),"shorter walk");
        f.skip(4);check(!Greek.hidden(c,f.b.clock()),"revealed");
        f=new Duel("hades");f.at(6,0);c=f.start(1,1);f.skip(c.wind+10);
        f.b.wounded(f,f.p);check(f.b.staggered()&&!f.b.busy(),"blind hit");
        f=new Duel("hades");f.at(6,0);c=f.start(1,1);
        String cue=c.encode();
        f.skip(c.wind+33);
        check(cue.equals(c.encode()),"footsteps need no network updates");
        f.at(2,5);
        double k=Greek.progress(c,34);
        double x=c.wx(c.u[1]*k,c.v[1]*k)-f.p.x(),z=c.wz(c.u[1]*k,c.v[1]*k)-f.p.z();
        double h=c.floor+.16-f.p.eye(),d=sqrt(x*x+h*h+z*z);
        f.p.lx=x/d;f.p.ly=h/d;f.p.lz=z/d;f.p.state().swung=f.world.now;
        f.next();
        check(f.b.staggered()&&!f.b.busy(),"hit the moving trail away from the caster's starting point");
        f=new Duel("hades");f.at(6,0);f.start(1,1);f.finish();check(f.hits==1&&f.last==8,"end of trail");
        f=new Duel("hades");f.start(2,1);f.at(4,-4);f.skip(36);
        f.at(4,4);f.skip(16);f.at(4,0);f.finish();check(f.hits==3,"three jaws");
    }
    static void thunder(){
        Duel f=new Duel("zeus");f.at(9,0);
        f.world.place(CENTER.plus(4,1,0),"stone",0);
        Cue c=f.start(1,1);f.finish();check(f.hits==0&&c.u[1]<=4,"pillar blocks lightning");
        f=new Duel("zeus");f.at(10,0);f.start(2,2);f.finish();
        check(f.hits==1&&f.last==9,"eagle pass");f.next();
        c=f.b.cue();check(c.marks==1&&c.wind==20&&c.move.shape.equals("links"),"one link");
        f=new Duel("zeus");f.at(7,0);c=f.start(4,3);
        check(c.marks==4&&c.duration==80,"cloud plates");f.finish();check(f.hits==4&&f.last==1,"lower sector");
        f=new Duel("zeus");f.at(7,0);f.start(4,3);f.p.position=f.p.position.plus(0,2,0);
        f.finish();check(f.hits==0,"high ground");
    }
    static void hounds(){
        Duel f=new Duel("hades");f.at(9,0);
        Cue c=f.start(2,1);Mesh m=new Mesh(f.b.kind);
        for(int i=0;i<3;i++){
            int t=i*16;
            Mesh.Pose p=new Mesh.Pose(c.kind,20,0,2,c.wind+t,c);
            Mesh.Bone head=m.nodes.get("cerberus_"+i),jaw=m.nodes.get("maw_"+i);
            check(head.visible(p)&&jaw.visible(p)&&jaw.pitch(p)<6,"maw did not close");
            double[] v=ChoreographyChecks.point(head,p,0,2*31./51,-6.85*31./51);
            double distance=hypot(-v[2]*m.scale-c.u[i],-v[0]*m.scale-c.v[i]);
            check(distance<.03&&abs((24-v[1])*m.scale-.74)<.082,"bite far from mark "+i);
            check(f.sample(c,t,-v[2]*m.scale,-v[0]*m.scale)==Zones.HAZARD,"bite not timed");
            for(int j=-13;j<=-4;j++){
                Mesh.Pose warn=new Mesh.Pose(c.kind,20,0,2,c.wind+t+j,c);
                for(Mesh.Bone node:new Mesh.Bone[]{head,jaw}){
                    for(int n=0;n<node.vertices.length;n+=5){
                        double[] w=ChoreographyChecks.point(node,warn,node.vertices[n],node.vertices[n+1],node.vertices[n+2]);
                        check(c.u[i]+w[2]*m.scale>.97,"hides view before bite");
                    }
                }
            }
        }
    }
    static void trident(){
        Roster.Kind k=Roster.ALL.get("poseidon");Mesh m=new Mesh(k);
        Mesh.Bone hand=m.nodes.get("weapon");
        float lowest=0;
        for(int i=1;i<hand.vertices.length;i+=5)lowest=min(lowest,hand.vertices[i]);
        for(int wind:new int[]{20,28})for(int d:new int[]{2,7,13}){
            Cue c=new Cue(k,3,2,1,-17,70,21,0,1,d);c.wind=wind;
            Performance artist=new Performance();
            artist.tick(k,0,0,c);
            Mesh.Pose a=new Mesh.Pose(k,20,0,3,wind*.5f,c);
            Mesh.Pose b=new Mesh.Pose(k,20,0,3,wind,c);
            check(abs(b.flightY+lowest*m.scale)<.005&&abs(b.flight-d)<.005,"trident tip");
            artist.tick(k,0,wind+1,null);
            Mesh.Pose g=new Mesh.Pose(k,20,0,0,0);
            artist.apply(g,0,wind+16,0,0,0,0);
            artist.recall(g,c.x,c.y,c.z,0,wind+16,0);
            for(Mesh.Pose p:new Mesh.Pose[]{a,g}){
                check(p.flight>0,"trident hidden at hand");
                double[] q=ChoreographyChecks.center(m,"weapon",p);
                check(abs(q[0]*m.scale-p.flightX)<.005&&abs((24-q[1])*m.scale-p.flightY)<.005&&
                    abs(-q[2]*m.scale-p.flight)<.005,"trident release or catch");
            }
        }
    }
    static void eagle(){
        Duel f=new Duel("zeus");Cue c=f.start(2,2);
        Mesh m=new Mesh(c.kind);Mesh.Bone bird=m.nodes.get("eagle");
        Performance artist=new Performance();
        artist.tick(c.kind,0,0,c);
        Motion pos=new Motion();
        for(float t=0;t<c.duration;t+=.25){
            Mesh.Pose pose=new Mesh.Pose(c.kind,14,0,2,c.wind+t,c);
            Corona.anchor(pos,bird,pose,m.scale,-90);
            check(abs(min(c.limit,(t+1)*.85)-pos.x)<.001&&abs(pos.z)<.001&&abs(pos.y-1.31)<.001,
                "diving eagle off course "+t);
        }
        int end=c.wind+c.duration;
        f.finish();f.next();Cue next=f.b.cue();
        artist.tick(c.kind,end,end,next);
        // Keep the last flight endpoint even if Zeus starts the next attack facing backwards.
        for(int yaw:new int[]{-90,0,51,90,137}){
            Mesh.Pose pose=new Mesh.Pose(c.kind,39,0,next.action,0,next);
            artist.recall(pose,c.x,c.y,c.z,yaw,end,0);
            Corona.anchor(pos,bird,pose,m.scale,yaw);
            check(abs(pos.x-c.limit)<.001&&abs(pos.z)<.001&&abs(pos.y-1.31)<.001,"eagle turned with owner");
            pose=new Mesh.Pose(c.kind,60,0,next.action,21,next);
            artist.recall(pose,c.x,c.y,c.z,yaw,end+21,0);
            double[] before=ChoreographyChecks.center(m,"eagle",pose);
            double[] after=ChoreographyChecks.center(m,"eagle",new Mesh.Pose(c.kind,60,0,next.action,21,next));
            check(ChoreographyChecks.gap(before,after)*m.scale<.001,"eagle did not rejoin");
        }
    }
    static void slag(){
        Duel f=new Duel("cyclops_smith");Cue c=f.start(3,1);
        Mesh m=new Mesh(c.kind);
        Mesh.Pose hand=new Mesh.Pose(c.kind,50,0,3,c.wind-.001f,c);
        Mesh.Pose flight=new Mesh.Pose(c.kind,50,0,3,c.wind,c);
        Mesh.Bone a=m.nodes.get("boulder"),b=m.nodes.get("loosed");
        check(a.visible(hand)&&!b.visible(hand)&&!a.visible(flight)&&b.visible(flight),"slag release");
        check(a.vertices.length==b.vertices.length,"slag geometry");
        for(int i=0;i<a.vertices.length;i+=5){
            double[] v=ChoreographyChecks.point(a,hand,a.vertices[i],a.vertices[i+1],a.vertices[i+2]);
            double[] w=ChoreographyChecks.point(b,flight,b.vertices[i],b.vertices[i+1],b.vertices[i+2]);
            double gap=ChoreographyChecks.gap(v,w)*m.scale;
            check(gap<.012,"slag jumped "+gap);
        }
        for(int t=0;t<c.duration;t++){
            Mesh.Pose pose=new Mesh.Pose(c.kind,50,0,3,c.wind+t,c);
            double[] v=ChoreographyChecks.center(m,"loosed",pose);
            check(f.sample(c,t,-v[2]*m.scale,-v[0]*m.scale)==Zones.HAZARD,"slag trajectory "+t);
        }
        f=new Duel("cyclops_smith");
        f.world.blocks.put(CENTER.plus(5,1,0),"stone");
        c=f.start(2,1);
        check(c.u[0]==14&&c.u[1]<4.5&&c.u[2]==14,"shard cover");
        for(int t=0;t<c.duration;t++){
            Mesh.Pose pose=new Mesh.Pose(c.kind,46,0,2,c.wind+t,c);
            for(int i=0;i<3;i++){
                String key="chip_"+i;
                boolean visible=t*.85<c.u[i];
                check(m.nodes.get(key).visible(pose)==visible,"shard hidden behind pillar");
                if(!visible)continue;
                double[] v=ChoreographyChecks.center(m,key,pose);
                check(f.sample(c,t,-v[2]*m.scale*.998,-v[0]*m.scale*.998)==Zones.HAZARD,"shard trajectory "+i+" t"+t);
            }
            check(f.sample(c,t,4.52,0)!=Zones.HAZARD,"shard pierced cover");
        }
        c=new Duel("cyclops_smith").start(1,1);
        Mesh.Bone hammer=m.nodes.get("weapon");
        for(float t=0;t<=40;t+=.5){
            Mesh.Pose pose=new Mesh.Pose(c.kind,46,0,1,c.wind+t,c);
            double ground=100;
            for(int i=0;i<hammer.vertices.length;i+=5){
                double[] v=ChoreographyChecks.point(hammer,pose,hammer.vertices[i],hammer.vertices[i+1],hammer.vertices[i+2]);
                ground=min(ground,(24-v[1])*m.scale);
            }
            check(abs(ground)<.024,"hammer contact "+ground);
        }
    }
    static void challengers(){
        Duel f=new Duel("minotaur");Cue c=f.start(1,2);
        check(c.limit==14&&c.duration==17,"long rush");f.finish();
        check(f.x==CENTER.x+14.5&&f.hits==1,"long rush end");
        f=ritual("minotaur");
        Point pillar=f.fight.altar.scheme().find("pillar",0).at(CENTER);
        f.p.position=pillar;c=f.start(1,1);
        double d=hypot(pillar.x-CENTER.x,pillar.z-CENTER.z);
        f.skip(c.wind+(int)floor((d-1)/.85)-1);f.path=false;f.next();
        check(f.b.staggered()&&f.world.solid(pillar),"pillar");
        f.skip(59);check(f.b.staggered(),"three second penalty");f.next();check(!f.b.staggered(),"recovers");
        f=new Duel("cyclops_smith");f.start(1,2);f.finish();
        check(f.b.greek.wound(f,f.p,8,1)==10,"exposed smith");
        f.skip(50);check(f.b.greek.wound(f,f.p,8,1)==8,"smith recovered");
        for(int i=0;i<80&&!f.b.busy();i++)f.next();
        check(f.b.cue()!=null&&f.b.cue().wind==28,"shard follow-up");
        f=new Duel("bronze_automaton");f.at(8,0);f.start(1,1);f.finish();
        check((f.mode&Greek.EXPOSED)!=0,"valves open");
    }
    public static void main(String[] args){
        phalanx();wisdom();ocean();underworld();thunder();challengers();hounds();trident();eagle();slag();
        System.out.println("Olympus PASS moving files, flank, gaze, surf, footprints, lightning, supports and valves");
    }
}
