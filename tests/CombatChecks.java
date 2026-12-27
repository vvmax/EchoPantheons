package dev.echopantheons;

import dev.echopantheons.Roster.*;
import java.util.UUID;
import java.io.InputStream;
import javax.imageio.ImageIO;

public final class CombatChecks implements Battle.Fighter {
    double x,y,z,height,ratio=.9;
    boolean clear=true,sky=true,path=true;
    int action,hits,power,markers,children;
    static final UUID PLAYER=new UUID(1,2);
    Battle b;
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
    CombatChecks(String id,int index,double health){
        ratio=health;b=new Battle(Roster.ALL.get(id));
        boolean end=id.equals("nameless");
        int start=!end||index<5?0:index<7?5:index<9?7:9;
        b.restore(index-start,start>=7?31:0);
        for(int i=0;i<26;i++)b.tick(this,true,2,0);
        check(action==index+1&&markers>0,id+" missing warning "+index);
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
            try(InputStream png=Roster.resource("textures/entity/"+k.id+".png")){
                java.awt.image.BufferedImage atlas=ImageIO.read(png);
                int side=atlas.getWidth();
                check(side==atlas.getHeight()&&(side&(side-1))==0&&side>=128&&side<=1024,k.id+" atlas");
            }
            for(Mesh.Bone bone:mesh.bones){
                float[] v=bone.vertices;faces+=v.length/20;
                for(int i=0;i<v.length;i++)check(Float.isFinite(v[i])&&(i%5<3||v[i]>=0&&v[i]<=1),k.id);
            }
            for(int i=0;i<k.moves.length;i++){
                double health=k.rank.equals("final")?(i<5?.98:i<7?.6:i<9?.36:.1):.2;
                CombatChecks f=new CombatChecks(k.id,i,health);
                Move move=k.moves[i];moves++;
                for(int t=0;t<move.wind+move.duration();t++){
                    check(f.b.active()==(t>=move.wind),k.id+" timing "+move.name);
                    Mesh.Pose pose=new Mesh.Pose(k,t,.1f,i+1,t);
                    for(Mesh.Bone bone:mesh.bones)check(Float.isFinite(bone.yaw(pose)+bone.pitch(pose)+bone.roll(pose)),k.id);
                    f.affect(2,0,0,-1);
                    int n=f.hits;f.affect(2,0,0,-1);
                    check(n==f.hits&&(t>=move.wind||n==0),k.id+" early or duplicate strike");
                    f.b.tick(f,true,9,3);
                }
                check(!f.b.busy(),k.id+" duration");
                if(move.shape.equals("call")||move.shape.equals("mirror"))check(f.children>0,k.id);
            }
        }
        System.out.println(Roster.ALL.size()+" meshes, "+faces+" quads/triangles, "+moves+" move timelines");
    }
    public static void main(String[] args)throws Exception{
        roster();
        CombatChecks f=new CombatChecks("thor",0,1);f.run(7,0,0,-1);check(f.hits==2,"return");
        f=new CombatChecks("thor",0,1);f.clear=false;f.run(7,0,0,-1);check(f.hits==0,"wall");
        f=new CombatChecks("thor",1,1);f.run(5,1,0,-1);check(f.hits==0,"jump");
        f=new CombatChecks("thor",2,.2);f.sky=false;f.run(2,0,0,-1);check(f.hits==0,"roof");
        f=new CombatChecks("thor",2,.2);f.b.extraMark(8,7);f.run(8,0,10,-1);check(f.power==12,"extra mark");
        f=new CombatChecks("thor",2,.2);f.run(10,0,9,-1);check(f.hits==0,"mark followed target");
        f=new CombatChecks("tyr",0,1);f.run(2,0,0,-1);check(f.hits==3,"combo");
        f=new CombatChecks("tyr",2,1);while(!f.b.active())f.step(2,0,0,-1);
        check(f.b.front(3,0)&&!f.b.front(-3,0)&&f.b.parry()&&!f.b.parry(),"parry");
        f=new CombatChecks("medusa",0,1);f.run(3,0,0,1);check(f.hits==0,"avert gaze");
        f=new CombatChecks("medusa",0,1);f.run(3,0,0,-1);check(f.hits==1,"gaze");
        f=new CombatChecks("runic_wolf",0,1);f.run(2,0,0,-1);
        check(f.height>1.8&&f.y==0&&f.hits==1,"leap");
        f=new CombatChecks("minotaur",0,1);f.path=false;f.run(2,0,0,-1);check(f.hits==0,"blocked charge");
        f=new CombatChecks("nameless",5,.7);
        check(f.b.incoming(1000,1000,1200)==550,"skip barrier");
        check(f.b.incoming(450,1000,900)==0,"gate");
        for(int i=0;i<5;i++){
            double t=i*Math.PI*.4-Math.PI*.5;
            for(int j=0;j<20;j++)f.b.channel(PLAYER,12*Math.cos(t),0,12*Math.sin(t));
        }
        check(f.b.seals==31&&f.b.incoming(450,1000,10)==12,"five seals");
        f.b.restore(10,31);check(!f.b.busy()&&f.b.seals==31,"restore");
        System.out.println("Combat checks passed");
    }
}
