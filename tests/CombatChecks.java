package dev.echopantheons;

import dev.echopantheons.Roster.*;
import java.util.UUID;

public final class CombatChecks implements Battle.Fighter {
    double x,y,z,height,ratio=.9;
    boolean clear=true,sky=true,path=true;
    int action,hits,power,markers,children,turned;
    public void petrified(Object p){turned++;}
    static final UUID PLAYER=new UUID(1,2);
    Battle b;
    Duel doubleAt;
    @Override public java.util.List<Battle.Fighter> children(String type){
        if(doubleAt!=null&&type.equals("loki"))return java.util.Collections.singletonList(doubleAt);
        return java.util.Collections.emptyList();
    }
    public double x(){return x;}
    public double y(){return y;}
    public double z(){return z;}
    public double healthRatio(){return ratio;}
    public boolean visible(Object p){return clear;}
    public boolean sky(Object p){return sky;}
    public void face(double a,double c){check(Math.abs(Math.hypot(a,c)-1)<1e-6,"aim");}
    public boolean move(double a,double h,double c){
        if(!path)return false;
        x=a;y=h;z=c;height=Math.max(height,y);return true;
    }
    public void signal(int n,int wind){if(n>0)action=n;}
    int announcements,vertices;
    public void sync(Cue cue){
        if(cue==null)return;
        String packed=cue.encode();
        check(packed.length()<256,"packet "+packed.length());
        Cue replica=Cue.decode(cue.kind,packed);
        check(replica!=null&&replica.encode().equals(packed),"cue mismatch");
        announcements++;
        Traces.drawCue(replica,-1,(a,h,c,color)->{
            check(Double.isFinite(a+h+c),"vertex");vertices++;
        });
    }
    public void marker(double a,double h,double c,boolean active){
        check(Double.isFinite(a+h+c),"marker");markers++;
    }
    public void summon(String type,double a,double c,int cap){
        check(Roster.ALL.containsKey(type)&&cap>0,"summon "+type);children++;
    }
    public void strike(Object p,Move m,double dx,double dz,int value){
        check(Double.isFinite(dx+dz)&&b.active()&&value>0,"invalid damage");hits++;power=value;
    }
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static double ratio(Kind k,int index){
        for(int p=k.phase(0);p>0;p--)if(k.inPhase(index+1,p))return p==1?.96:k.threshold(p)/100.0-.02;
        throw new AssertionError(k.id+" unreachable #"+(index+1));
    }
    CombatChecks(String id,int index,double health){
        ratio=health;b=new Battle(Roster.ALL.get(id));
        boolean end=id.equals("nameless");
        int start=end&&index>=5?5:0;
        b.restore(index-start,end&&health<=.45?31:0);
        if(id.equals("loki")&&b.kind.moves[index].shape.equals("swap")){
            doubleAt=new Duel("loki");
            doubleAt.x=6;doubleAt.y=0;doubleAt.z=-2;
        }
        b.start(this,index+1,b.kind.phase(ratio),2,0);
        b.publish(this);
        check(action==index+1&&vertices>=4&&vertices%4==0,id+" missing warning "+index);
    }
    void affect(double px,double py,double pz,double look){
        b.affect(this,this,PLAYER,px,py,pz,look,0,py==0);
    }
    void step(double px,double py,double pz,double look){
        b.tick(this,true,10,9);
        affect(px,py,pz,look);
    }
    void run(double px,double py,double pz,double look){
        for(int i=0;i<300&&b.busy();i++)step(px,py,pz,look);
        check(!b.busy(),"stuck");
    }
    static void roster()throws Exception{
        int moves=0,faces=0;
        for(Kind k:Roster.ALL.values()){
            Mesh mesh=new Mesh(k);
            check(mesh.roots.size()==1&&mesh.scale>0,k.id);
            for(Mesh.Bone bone:mesh.bones){
                float[] v=bone.vertices;faces+=v.length/20;
                for(int i=0;i<v.length;i++)check(Float.isFinite(v[i])&&(i%5<3||v[i]>=0&&v[i]<=1),k.id);
            }
            for(int i=0;i<k.moves.length;i++){
                double health=ratio(k,i);
                CombatChecks f=new CombatChecks(k.id,i,health);
                Move move=k.moves[i];moves++;
                int ticks=f.b.cue().length(),wind=f.b.cue().wind;
                for(int t=0;t<wind+ticks;t++){
                    check(f.b.active()==(t>=wind),k.id+" timing "+move.name);
                    if(t==wind||t==wind+ticks/2)
                        Traces.drawCue(f.b.cue(),t-wind,(a,h,c,color)->check(Double.isFinite(a+h+c),"active trace"));
                    Mesh.Pose pose=new Mesh.Pose(k,t,.1f,i+1,t);
                    for(Mesh.Bone bone:mesh.bones)check(Float.isFinite(bone.yaw(pose)+bone.pitch(pose)+bone.roll(pose)),k.id);
                    f.affect(2,0,0,-1);
                    int n=f.hits;f.affect(2,0,0,-1);
                    check(n==f.hits&&(t>=wind||n==0),k.id+" early or duplicate strike");
                    f.b.tick(f,true,9,3);
                }
                check(!f.b.busy(),k.id+" duration");
                check(f.announcements==1,"repeated announcements");
                if(move.shape.equals("call")||move.shape.equals("mirror"))check(f.children>0,k.id);
            }
        }
        System.out.println(Roster.ALL.size()+" meshes, "+faces+" quads/triangles, "+moves+" move timelines");
    }
    private static void barrage(){
        for(int stage=1;stage<=2;stage++){
            CombatChecks f=new CombatChecks("susanoo",2,stage==1?1:.4);
            Cue c=f.b.cue();
            check(c.duration==(stage==1?103:123),"eighth head missing");
            Zones.Test test=new Zones.Test();
            int strikes=0;
            for(int t=0;t<c.duration;t++){
                int hot=0;
                for(int i=0;i<8;i++){
                    double a=Sequence.spread(i),x=11*Math.cos(a),z=Sequence.side(i)+11*Math.sin(a);
                    int status=test.sample(c,t,x,z);
                    boolean active=status==Zones.IMPACT||status==Zones.HAZARD;
                    check(active==(t==Sequence.bite(i,stage)),"wrong head at "+t+" "+i);
                    if(active){hot++;strikes++;}
                }
                check(hot<=1,"all jaws bit together");
            }
            check(strikes==8,"incomplete sequence");
        }
    }
    private static void persistence(){
        CombatChecks f=new CombatChecks("thor",0,1);
        for(int t=0;t<34;t++)f.step(4,0,0,-1);
        check(f.hits==1,"outward hammer");
        String state=f.b.save();
        f.b=new Battle(f.b.kind);
        f.b.load(state,0,0);
        for(int t=0;t<20;t++){
            f.step(4,0,0,-1);
            check(!f.b.active()&&f.hits==1,"reloading replayed hit");
        }
        f.run(4,0,0,-1);
        check(f.hits==2,"return after reload");
        f=new CombatChecks("thor",2,1);
        f.b.extraMark(11,0);
        for(int t=0;t<50;t++)f.step(11,0,0,-1);
        f.b.load(f.b.save(),0,0);
        for(int t=0;t<20;t++)f.step(11,0,0,-1);
        check(f.hits==0,"reload warning too short");
        f.step(11,0,0,-1);check(f.hits==1,"lost mark after reload");
        f.b.load(f.b.save(),0,0);check(!f.b.busy(),"replayed final tick");
        f=new CombatChecks("thor",2,1);
        f.ratio=.42;
        f.run(2,0,0,-1);
        check(f.power==9,"changed a locked warning");
        for(int i=0;i<30;i++){
            f.step(2,0,0,-1);
            check(f.b.transitioning()&&f.hits==1,"missing harmless transition");
        }
        f.step(2,0,0,-1);check(!f.b.transitioning()&&f.b.phase()==2,"phase stalled");
        f.b.load("!?invalid",4,0);check(!f.b.busy(),"malformed record");
    }
    public static void main(String[] args)throws Exception{
        roster();
        persistence();barrage();
        CombatChecks f=new CombatChecks("thor",0,1);f.run(7,0,0,-1);check(f.hits==2,"return");
        f=new CombatChecks("thor",0,1);f.clear=false;f.run(7,0,0,-1);check(f.hits==0,"wall");
        f=new CombatChecks("thor",1,1);f.run(5,1,0,-1);check(f.hits==0,"jump");
        f=new CombatChecks("thor",2,.2);f.sky=false;f.run(2,0,0,-1);check(f.hits==0,"roof");
        f=new CombatChecks("thor",2,.2);f.b.extraMark(8,7);f.run(8,0,10,-1);check(f.power==12,"extra mark");
        f=new CombatChecks("thor",2,.2);f.run(10,0,9,-1);check(f.hits==0,"mark followed target");
        f=new CombatChecks("tyr",0,1);f.run(2,0,0,-1);check(f.hits==3,"combo");
        f=new CombatChecks("tyr",2,1);while(!f.b.active())f.step(2,0,0,-1);
        check(f.b.front(3,0)&&!f.b.front(-3,0)&&f.b.parry()&&!f.b.parry(),"parry");
        f=new CombatChecks("medusa",0,1);f.run(3,0,0,1);check(f.turned==0&&f.hits==0,"avert gaze");
        f=new CombatChecks("medusa",0,1);f.run(3,0,0,-1);check(f.turned==1&&f.hits==0,"gaze immobilizes once without an extra hit");
        f=new CombatChecks("runic_wolf",0,1);f.run(2,0,0,-1);
        check(f.height>1.8&&f.y==0&&f.hits==1,"leap");
        f=new CombatChecks("minotaur",0,1);f.path=false;f.run(2,0,0,-1);check(f.hits==0,"blocked charge");
        f=new CombatChecks("nameless",0,.7);
        f.step(0,0,9,1);
        check(f.b.incoming(1000,1000,1200)==440,"resistance across phase change");
        check(f.b.incoming(1000,1000,3000)==550,"skip barrier");
        check(f.b.incoming(450,1000,900)==0,"gate");
        for(int i=0;i<5;i++)for(int j=0;j<40;j++)f.step(12,0,0,1);
        check(f.b.seals==0,"no proximity activation");
        f.b.restore(10,31);check(!f.b.busy()&&f.b.seals==31,"restore");
        System.out.println("Combat checks passed");
    }
}
