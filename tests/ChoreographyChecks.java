package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;

/** Exercise the decoded joints and the exact local matrices used in game. */
public final class ChoreographyChecks {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static Mesh.Bone joint(Mesh m,String name){
        for(Mesh.Bone b:m.bones)if(name.equals(b.name))return b;
        throw new AssertionError(m.key+" missing "+name);
    }
    static double[] point(Mesh.Bone node,Mesh.Pose p,double x,double y,double z){
        for(Mesh.Bone b=node;b!=null;b=b.parent){
            double s=b.size(p);
            x*=s;y*=s;z*=s;
            double u=toRadians(b.pitch(p)),v=toRadians(b.yaw(p)),w=toRadians(b.roll(p));
            double a=cos(u)*y-sin(u)*z,d=sin(u)*y+cos(u)*z;
            double c=cos(v)*x+sin(v)*d,e=-sin(v)*x+cos(v)*d;
            x=b.lateral(p)+cos(w)*c-sin(w)*a;
            y=b.height(p)+sin(w)*c+cos(w)*a;
            z=b.depth(p)+e;
        }
        return new double[]{x,y,z};
    }
    static double gap(double[] a,double[] b){
        return hypot(hypot(a[0]-b[0],a[1]-b[1]),a[2]-b[2]);
    }
    static double[] center(Mesh m,String key,Mesh.Pose p){
        return point(joint(m,key),p,0,0,0);
    }
    static void archery(String name){
        Roster.Kind k=Roster.ALL.get(name);
        Mesh m=new Mesh(k);
        Cue c=new Cue(k,1,1,0,0,80,0,0,1,12);
        c.pitch=-.085;
        Mesh.Bone nocked=joint(m,"nocked"),flying=joint(m,"loosed");
        double s=(name.startsWith("draugr")?.93:1.08)*31/39;
        double maxGap=0,cordError=0,zStart=0;
        for(int i=-24*8;i<=c.duration*8;i++){
            float t=i/8f;
            Mesh.Pose p=new Mesh.Pose(k,12,0,1,c.wind+t,c);
            check(nocked.visible(p)==(t>=-16&&t<0),name+" nock "+t);
            check(flying.visible(p)==(t>=0&&t<c.duration),name+" flight "+t);
            if(t>=-16&&t<0){
                double[] n=center(m,"nocked",p);
                maxGap=max(maxGap,gap(n,center(m,"string_hand",p)));
                if(t==-16)zStart=gap(n,center(m,"bow",p));
                if(t==-2)check(gap(n,center(m,"bow",p))>zStart+5,"bow did not bend");
            }
            if(t>=-16&&t<9){
                double[] a=point(joint(m,"cord_left"),p,0,10.93*s,0);
                double[] b=point(joint(m,"cord_right"),p,0,-14.19*s,0);
                cordError=max(cordError,gap(a,b));
            }
            if(t>=0&&t<c.duration){
                double[] a=center(m,"loosed",p);
                double depth=Motion.distance(c,t);
                check(abs(-a[2]*m.scale-depth)<.001&&abs((24-a[1])*m.scale-c.origin()-depth*c.pitch)<.001,"ballistics "+name);
            }
        }
        System.out.printf(Locale.ROOT,"%s max hand/nock %.4fm, cord seam %.4fm%n",name,maxGap*m.scale,cordError*m.scale);
        check(maxGap*m.scale<.014,"missed nock");
        check(cordError*m.scale<.001,"bowstring disconnected");
    }
    static void thunder(){
        Roster.Kind k=Roster.ALL.get("thor");
        Mesh mesh=new Mesh(k);
        Mesh.Bone hammer=joint(mesh,"hammer");
        for(int duration:new int[]{2,6,16,36}){
            Cue c=new Cue(k,1,1,0,0,70,0,1,0,9);
            c.duration=duration;
            c.limit=duration/2f;
            for(int t:new int[]{0,duration}){
                Mesh.Pose hand=new Mesh.Pose(k,30+t,0,1,30+t,c);
                Mesh.Pose flight=new Mesh.Pose(k,30+t,0,1,30+t+(t==0?.001f:-.001f),c);
                double[] head=point(hammer,hand,0,8.34,0);
                double[] held={head[0]*mesh.scale,(24-head[1])*mesh.scale,-head[2]*mesh.scale};
                double[] sent={flight.flightX,flight.flightY,flight.flight};
                check(gap(held,sent)<.025,"cast or catch jump "+duration+"t "+t);
                check(abs(cos(toRadians(flight.spin)))<.02,"grip alignment");
            }
        }
        Cue c=new Cue(k,2,1,0,0,70,0,1,0,11);
        Mesh.Pose hit=new Mesh.Pose(k,44,0,2,44,c);
        double height=100,offset=0;
        for(int i=0;i<hammer.vertices.length;i+=5){
            double[] v=point(hammer,hit,hammer.vertices[i],hammer.vertices[i+1],hammer.vertices[i+2]);
            double h=(24-v[1])*mesh.scale;
            if(h<height){height=h;offset=-v[2]*mesh.scale;}
        }
        check(abs(height)<.01&&abs(offset-1.48)<.03,"hammer did not touch the crack");
        Zones.Test f=new Zones.Test();
        check(f.sample(c,0,1.48,.26)==Zones.HAZARD&&f.sample(c,0,0,0)==Zones.VOID,"ring at wrong end");
        System.out.println("Mjolnir center continuous at launch and catch, ground contact at shock origin");
    }
    static void north(){
        Roster.Kind k=Roster.ALL.get("mountain_troll");Mesh m=new Mesh(k);
        Cue c=new Cue(k,1,1,0,0,20,0,.8,-.6,9);
        Mesh.Pose hand=new Mesh.Pose(k,23,0,1,c.wind-.001f,c);
        Mesh.Pose shot=new Mesh.Pose(k,23,0,1,c.wind,c);
        Mesh.Bone a=joint(m,"boulder"),b=joint(m,"loosed");
        check(a.visible(hand)&&!b.visible(hand)&&!a.visible(shot)&&b.visible(shot),"stone ownership");
        check(a.vertices.length==b.vertices.length,"stone geometry");
        for(int i=0;i<a.vertices.length;i+=5){
            double[] v=point(a,hand,a.vertices[i],a.vertices[i+1],a.vertices[i+2]);
            double[] w=point(b,shot,b.vertices[i],b.vertices[i+1],b.vertices[i+2]);
            check(gap(v,w)*m.scale<.024,"stone jump");
        }
        Performance act=new Performance();
        for(int tick:new int[]{0,14,47,59}){
            Mesh.Pose frozen=act.apply(new Mesh.Pose(k,tick,.27f,0,0).with(Battle.PETRIFIED),0,tick,0,0,4,0);
            check(frozen.hit==0&&frozen.frame!=null,"missing petrification");
            for(int j=0;j<m.bones.size();j++)check(frozen.frame.animates(j),"stone moves");
        }
        k=Roster.ALL.get("loki");m=new Mesh(k);
        c=new Cue(k,Cue.KNIFE,1,0,0,70,0,1,0,9);
        hand=new Mesh.Pose(k,12,0,c.action,c.wind-.001f,c);
        shot=new Mesh.Pose(k,12,0,c.action,c.wind,c);
        a=joint(m,"knife");b=joint(m,"loosed");
        check(a.visible(hand)&&!b.visible(hand)&&!a.visible(shot)&&b.visible(shot),"knife ownership");
        check(a.vertices.length==b.vertices.length,"knife geometry");
        for(int i=0;i<a.vertices.length;i+=5){
            double[] v=point(a,hand,a.vertices[i],a.vertices[i+1],a.vertices[i+2]);
            double[] w=point(b,shot,b.vertices[i],b.vertices[i+1],b.vertices[i+2]);
            check(gap(v,w)*m.scale<.024,"knife jump "+gap(v,w)*m.scale);
        }
        k=Roster.ALL.get("odin");m=new Mesh(k);
        c=new Cue(k,2,1,0,0,20,0,.6,.8,11);
        c.point(13,-6);c.point(3,7);
        Mesh.Pose mark=new Mesh.Pose(k,11,0,2,c.wind,c);
        for(int i=0;i<2;i++){
            double[] foot=center(m,"scout_"+i,mark);
            check(abs(foot[2]*m.scale+c.u[i])<.01&&abs(foot[0]*m.scale+c.v[i])<.01,"wrong raven mark");
        }
        check(!joint(m,"hugin").visible(mark)&&!joint(m,"munin").visible(mark),"duplicate ravens");
        for(int i:new int[]{1,2})for(int j:new int[]{0,1}){
            Cue half=new Cue(Roster.ALL.get("hel"),3,i,j,0,20,0,-.8,.6,11);
            half.turn=(float)(PI/2);
            int slot=MotionBook.choose(half,3);
            check(slot==(i==2?62+j:j==0?3:61),"wrong shoulder");
            check(MotionBook.take("hel",slot)!=null,"half");
        }
    }
    static void slavic(){
        Roster.Kind k=Roster.ALL.get("veles");
        Mesh m=new Mesh(k);
        Cue c=new Cue(k,2,2,1,-1,70,2,.8,-.6,10);
        Zones.Test field=new Zones.Test();
        for(int i=-1;i<=272;i++){
            double t=i*.25;
            Mesh.Pose p=new Mesh.Pose(k,20,0,2,(float)(c.wind+t),c);
            if(t<0||t>=24&&t<44||t>=68){
                check(p.serpent==null,"serpent between strikes");continue;
            }
            double[] v=center(m,"wyrm_0",p);
            double u=-v[2]*m.scale,w=-v[0]*m.scale;
            check(field.sample(c,t,c.wx(u,w),c.wz(u,w))==Zones.HAZARD,"snake head off cue");
            double slope=Slavic.slope(u,t>=44?-1:1);
            for(double gap:new double[]{.998,1.002}){
                double d=gap/sqrt(1+slope*slope);
                int zone=field.sample(c,t,c.wx(u-slope*d,w+d),c.wz(u-slope*d,w+d));
                check((zone==Zones.HAZARD)==(gap<1),"serpent flank "+t+" "+gap);
            }
            if(t==(int)t){
                int same=t>=44?-1:1;
                check(abs(u-Slavic.advance(t>=44?t-44:t,14))<.001&&abs(w-Slavic.width(u,same))<.001,"reversal");
            }
        }
        k=Roster.ALL.get("leshy");m=new Mesh(k);
        c=new Cue(k,Cue.KNIFE,1,1,0,70,0,.8,-.6,6);
        Mesh.Pose hand=new Mesh.Pose(k,22,0,c.action,c.wind-.001f,c);
        Mesh.Pose shot=new Mesh.Pose(k,22,0,c.action,c.wind,c);
        Mesh.Bone a=joint(m,"thorn"),b=joint(m,"loosed");
        check(a.visible(hand)&&!b.visible(hand)&&!a.visible(shot)&&b.visible(shot),"thorn handoff");
        for(int i=0;i<a.vertices.length;i+=5){
            double[] v=point(a,hand,a.vertices[i],a.vertices[i+1],a.vertices[i+2]);
            double[] w=point(b,shot,b.vertices[i],b.vertices[i+1],b.vertices[i+2]);
            check(gap(v,w)*m.scale<.024,"thorn jump");
        }
        k=Roster.ALL.get("stribog");m=new Mesh(k);
        double error=0;
        for(int j:new int[]{1,3}){
            c=new Cue(k,j,1,0,0,70,0,1,0,9);
            for(float i=j==1?-11:-13;i<=(j==1?4:122);i+=.25f){
                Mesh.Pose p=new Mesh.Pose(k,18,0,j,c.wind+i,c);
                double s=31./49;
                double[] tip=point(joint(m,"weapon"),p,2.35*1.07*s,-5.42*1.07*s,0);
                double[] lips=point(joint(m,"head"),p,0,-1.97*s,-7.23*s);
                error=max(error,gap(tip,lips)*m.scale);
            }
        }
        System.out.printf(Locale.ROOT,"Stribog horn max error %.4f m%n",error);
        check(error<.02,"missed mouthpiece");
        k=Roster.ALL.get("perun");m=new Mesh(k);
        c=new Cue(k,1,1,0,0,70,0,1,0,9);
        for(int t:new int[]{0,20}){
            Mesh.Pose p=new Mesh.Pose(k,t,0,1,c.wind+t,c);
            Motion edge=new Motion();Ribbons.pin(edge,m,p,180,"weapon",-13.16,19.83,0,51);
            check(abs(edge.y)<.02&&abs(edge.x)<.22&&edge.z< -2,"axe edge misses");
        }
        k=Roster.ALL.get("dazhbog");m=new Mesh(k);
        c=new Cue(k,1,1,0,0,70,0,0,-1,9);
        for(float t=0;t<60;t+=.25f){
            Mesh.Pose p=new Mesh.Pose(k,t,0,1,c.wind+t,c);
            Motion n=new Motion(),tip=new Motion();
            Ribbons.pin(n,m,p,180,"shield",0,0,0,51);
            Ribbons.pin(tip,m,p,180,"shield",0,0,1,51);
            double aim=atan2(tip.x-n.x,n.z-tip.z);
            double angle=PI*.5*(Pattern.progress(t,c.duration)-.5);
            check(abs(aim-angle)<.05,"sun shield misaligned "+t+" "+(aim-angle));
        }
    }
    static double percussion(Mesh m,Cue c,int tick,int number,String hand){
        Mesh.Pose p=new Mesh.Pose(c.kind,37,0,c.action,c.wind+tick,c);
        Mesh.Bone drum=joint(m,"drum_"+number),stick=joint(m,hand+"_bachi");
        check(joint(m,"chime_"+number).visible(p),"drum cue out of sync");
        double s=31./52;
        double[] a=point(drum,p,0,0,-s*3.66*5.74/5),o=point(drum,p,0,0,0);
        double length=gap(a,o),mismatch=10,offset=0;
        for(int i=0;i<stick.vertices.length;i+=5){
            float[] data=stick.vertices;
            if(data[i+1]>-9.75*s)continue;
            double[] v=point(stick,p,data[i],data[i+1],data[i+2]);
            double height=0;
            for(int j=0;j<3;j++)height+=(v[j]-a[j])*(a[j]-o[j])/length;
            if(height<mismatch){mismatch=height;offset=gap(a,v);}
        }
        check(offset*m.scale<.41,"off drum: "+number+" "+(offset*m.scale));
        return abs(mismatch)*m.scale;
    }
    static void drums(){
        Roster.Kind k=Roster.ALL.get("raijin");Mesh m=new Mesh(k);
        double maxGap=0;
        Cue c=new Cue(k,1,1,1,0,80,0,0,1,11);
        for(String hand:new String[]{"left","right"})maxGap=max(maxGap,percussion(m,c,0,3,hand));
        for(int phase=1;phase<=2;phase++)for(int variant=0;variant<8;variant++){
            c=new Cue(k,2,phase,variant,0,80,0,0,1,11);c.special=variant/2;
            for(int j=0;j<(phase==1?3:4);j++){
                int dir=Japan.sector(c,j);
                maxGap=max(maxGap,percussion(m,c,16*j,dir*2,dir<2?"right":"left"));
            }
        }
        c=new Cue(k,3,1,1,0,80,0,0,1,11);
        for(int t:new int[]{0,50,114})maxGap=max(maxGap,percussion(m,c,t,t==50?5:1,t==50?"left":"right"));
        System.out.printf(Locale.ROOT,"All 16 sector orders, spirit strikes and double strike. Max pad error %.4f m%n",maxGap);
        check(maxGap<.005,"missed drum skin");
    }
    static void grips(){
        double handle=0,sword=0;
        Roster.Kind k=Roster.ALL.get("fujin");
        Mesh m=new Mesh(k);
        for(int action:new int[]{0,1,2,3,Cue.MELEE,110}){
            Cue c=action==0||action>=110?null:new Cue(k,action,1,0,0,64,0,1,0,8);
            for(float t=0;t<=(action==110?20:action==0?25:100);t+=.125){
                Mesh.Pose p=new Mesh.Pose(k,t,.17f,action,t,c);
                if(action==110)p.fallen=t;
                for(String side:new String[]{"right","left"})
                    handle=max(handle,gap(center(m,side+"_knot",p),center(m,side+"_handle",p))*m.scale);
            }
        }
        k=Roster.ALL.get("susanoo");m=new Mesh(k);
        Cue c=new Cue(k,1,1,1,0,64,0,0,1,7);
        for(float t=-20;t<=19;t+=.125){
            Mesh.Pose p=new Mesh.Pose(k,10,0,1,c.wind+t,c);
            double[] v=point(joint(m,"weapon"),p,0,4.53*31/49,0);
            sword=max(sword,gap(v,center(m,"bracer",p))*m.scale);
        }
        System.out.printf(Locale.ROOT,"Wind sack %.4f m; Kusanagi %.4f m%n",handle,sword);
        check(handle<.017&&sword<.02,"missed double grip");
    }
    static void acting(){
        int fallen=0,talk=0;
        Performance act=new Performance();
        for(Roster.Kind k:Roster.ALL.values()){
            Mesh m=new Mesh(k);
            for(int t=1;t<=20;t++){
                Mesh.Pose p=act.apply(new Mesh.Pose(k,15,0,0,0),0,100,.2f,0,7,t);
                check(p.frame!=null&&p.hit==0&&p.fallen>0,k.id+" defeat");
                for(Mesh.Bone b:m.bones){
                    if(!b.visible(p))continue;
                    check(Float.isFinite(b.height(p)+b.lateral(p)+b.depth(p)+b.pitch(p)+b.yaw(p)+b.roll(p))
                        &&b.size(p)>=0,k.id+" "+b.name);
                }
            }
            fallen++;
            if(!Market.social(k))continue;
            for(int slot=Performance.HELLO;slot<=Performance.GUIDE;slot++){
                if(slot==Performance.GUIDE&&(k.id.equals("satyr")||k.id.equals("dvergr_smith")))continue;
                int signal=Performance.signal(0x7ffffffcL,slot);
                Mesh.Pose p=act.apply(new Mesh.Pose(k,16,0,0,0),0,0x80000002L,0,signal,0,0);
                check(p.frame!=null,k.id+" missing conversation "+slot);
                check(act.apply(new Mesh.Pose(k,24,0,0,0),0,0x80000040L,0,signal,0,0).frame==null,"expired");
                check(act.apply(new Mesh.Pose(k,24,0,0,0),0,0x80000004L,0,signal,7,0).frame==null,"interrupted");
                talk++;
            }
        }
        check(fallen==73&&talk==28,"social or death coverage");
        System.out.println(fallen+" defeat and "+talk+" social clips");
    }
    static void recovery(){
        Roster.Kind k=Roster.ALL.get("draugr_archer");
        Performance actor=new Performance();
        Cue cue=new Cue(k,1,1,0,0,80,0,0,1,5);
        actor.tick(k,0,3,cue);
        actor.tick(k,0,6,null);
        Mesh.Pose miss=new Mesh.Pose(k,35,0,0,0);
        actor.apply(miss,0,29,.7f,0,0,0);
        check(miss.frame==null,"cancelled bow fired");
        actor.tick(k,100,124,cue);
        actor.tick(k,100,127,null);
        Mesh.Pose after=new Mesh.Pose(k,130,0,0,0);
        actor.apply(after,0,127,.1f,0,0,0);
        check(after.frame!=null&&after.cue==null&&!after.arrow,"a recovery is just a pose");
        check(abs(after.facing(179,-179)-180)<1,"yaw across zero");
        check(actor.apply(new Mesh.Pose(k,140,0,0,0),0,140,0,0,0,0).frame==null,"stuck after release");
    }
    /** Euler branches differing by 180 degrees can describe the same
     * orientation. Compare transformed axes at recovery, not raw angles. */
    static double[] axis(float[] row,int j,int n){
        double x=n==0?1:0,y=n==1?1:0,z=n==2?1:0;
        double u=toRadians(row[j]),v=toRadians(row[j+1]),w=toRadians(row[j+2]);
        double a=cos(u)*y-sin(u)*z,d=sin(u)*y+cos(u)*z;
        double c=cos(v)*x+sin(v)*d,e=-sin(v)*x+cos(v)*d;
        return new double[]{cos(w)*c-sin(w)*a,sin(w)*c+cos(w)*a,e};
    }
    static void coverage(){
        int moves=0,close=0,variants=0;
        for(Roster.Kind k:Roster.ALL.values()){
            Mesh m=new Mesh(k);
            for(int a=1;a<=Cue.MELEE;a++){
                MotionBook.Take clip=MotionBook.take(k.id,a);
                if(a<=k.moves.length)moves++;
                else if(a==Cue.MELEE&&k.elite)close++;
                else if(clip==null||a==Cue.PHASE)continue;
                else variants++;
                String key=k.id+" "+a;
                check(clip!=null&&clip.lead>0&&clip.time[0]==-clip.lead&&clip.time[clip.time.length-1]>0,key+" timing");
                check(clip.at(0)!=null,key+" no impact");
                float[] first=clip.data[0],last=clip.data[clip.data.length-1];
                for(int n=0;n<m.bones.size();n++){
                    int i=clip.start[n];
                    if(i<0)continue;
                    String joint=key+" "+m.bones.get(n).name;
                    check(first[i+6]==last[i+6],joint+" scale");
                    if(last[i+6]==0)continue;
                    for(int d=0;d<3;d++){
                        check(Math.abs(first[i+3+d]-last[i+3+d])<.001,joint+" returning translation");
                        check(gap(axis(first,i,d),axis(last,i,d))<.003,joint+" returning orientation");
                    }
                }
            }
        }
        check(moves==165&&close==41,"attack coverage");
        System.out.println(moves+" move clips, "+close+" melee clips and "+variants+" alternates with recovery");
    }
    static void expressions(){
        int n=0;
        for(Roster.Kind k:Roster.ALL.values()){
            Mesh mesh=new Mesh(k);
            Mesh.Bone a=mesh.nodes.get("face_awake");
            if(a==null)continue;
            n++;
            Mesh.Bone b=joint(mesh,"face_intent"),c=joint(mesh,"face_rest");
            check(a.visible(null)&&!c.visible(null)&&!b.visible(null),k.id+" bind face");
            check(a.parent==joint(mesh,"head")&&a.parent==b.parent&&a.parent==c.parent,k.id+" sockets");
            check(a.vertices.length==20&&b.glowStart==20&&b.vertices.length>20&&c.vertices.length==20,k.id+" facial light span");
            for(int t=0;t<=202;t++){
                Mesh.Pose p=new Mesh.Pose(k,t,0,0,t);
                p.blinkOffset=k.number;
                check(!b.visible(p)&&a.visible(p)!=c.visible(p),k.id+" render one face");
                for(int i=0;i<20;i+=5){
                    double[] at=point(a,p,a.vertices[i],a.vertices[i+1],a.vertices[i+2]);
                    check(gap(at,point(b,p,b.vertices[i],b.vertices[i+1],b.vertices[i+2]))<.001,k.id+" focus seam");
                    check(gap(at,point(c,p,c.vertices[i],c.vertices[i+1],c.vertices[i+2]))<.001,k.id+" blink seam");
                }
            }
            Mesh.Pose p=new Mesh.Pose(k,12,0,0,0);
            p.hit=.75f;
            check(!a.visible(p)&&!b.visible(p)&&c.visible(p),k.id+" hurt eyes");
            p.hit=0;p.fallen=11;
            check(c.visible(p),k.id+" fallen");
            for(int move=1;move<=k.moves.length;move++){
                p=new Mesh.Pose(k,72,0,move,k.moves[move-1].wind);
                check(!a.visible(p)&&b.visible(p)&&!c.visible(p),k.id+" focus at strike");
                new Performance().apply(p,move,72,0,0,7,0);
                check(b.visible(p),k.id+" focus at flinch");
            }
        }
        check(n==14,"expression coverage");
        System.out.println(n+" animated faces, one surface in all states");
    }
    static void lighting(){
        for(int b=0;b<=255;b++)for(int target=0;target<=15;target++){
            int light=0x94d20800|b;
            int value=Mesh.light(light,target);
            check((value&~255)==(light&~255)&&(value&255)==max(b,target*16),"overwriting sky/extra light");
        }
        int faces=0,inlay=0;
        for(Roster.Kind k:Roster.ALL.values()){
            Mesh m=new Mesh(k);
            int glow=0,all=0;
            for(Mesh.Bone b:m.bones){
                check(b.glowStart>=0&&b.glowStart<=b.vertices.length&&b.glowStart%20==0,k.id+" split");
                glow+=(b.vertices.length-b.glowStart)/20;
                all+=b.vertices.length/20;
            }
            check(glow*2<all,k.id+" emissive fraction "+glow+"/"+all);
            faces+=all;inlay+=glow;
        }
        Roster.Kind k=Roster.ALL.get("susanoo");
        Mesh.Bone blade=joint(new Mesh(k),"weapon");
        check(blade.glowStart>0&&blade.glowStart<blade.vertices.length,"Kusanagi inlay");
        Cue c=new Cue(k,2,1,1,7,67,3,.6,-.8,5);
        Mesh.Pose still=new Mesh.Pose(k,25,0,0,0);
        Mesh.Pose launch=new Mesh.Pose(k,25,0,2,c.wind,c);
        check(still.weaponLight()==0&&still.runeLight()<launch.runeLight(),"idle glow");
        check(launch.weaponLight()>=8&&launch.runeLight()==15,"strike");
        Mesh body=new Mesh(k);
        check(launch.reflection(blade)>launch.reflection(joint(body,"head"))&&
            launch.reflection(joint(body,"head"))>launch.reflection(joint(body,"right_leg")),"falloff");
        launch.fallen=20;
        check(launch.weaponLight()==0&&launch.runeLight()==0,"defeat");
        for(boolean simple:new boolean[]{false,true}){
            ClientPrefs.LOCAL.refresh(simple,simple);
            int tokens=0;
            for(Roster.Kind actor:Roster.ALL.values()){
                Mesh rig=new Mesh(actor);
                Mesh.Pose idle=new Mesh.Pose(actor,14,0,0,0);
                Mesh.Pose copy=new Mesh.Pose(actor,14,0,0,0).with(Battle.SHADE);
                for(Mesh.Bone b:rig.bones){
                    if(b.vertices.length==0)continue;
                    if(b.token){
                        tokens++;
                        check(b.visible(idle)&&!b.visible(copy),actor.id+" copy reveals "+b.name);
                        check(b.glowStart<b.vertices.length&&idle.inlay(b)>=14,actor.id+" night clue "+b.name);
                    }else{
                        check(idle.reflection(b)>=3&&idle.reflection(b)<=(actor.group==5?7:6),actor.id+" silhouettes");
                    }
                    check(idle.inlay(b)>=idle.reflection(b),actor.id+" dark rune");
                    check(Mesh.light(0xf000f0,idle.reflection(b))==0xf000f0,actor.id+" full brightness");
                }
            }
            check(tokens==4,"missing clasp, back, eyes or star");
        }
        ClientPrefs.LOCAL.refresh(false,false);
        System.out.println(inlay+"/"+faces+" luminous faces, light channels preserved");
    }
    static void trails(){
        int casts=0,sweeps=0;
        for(Roster.Kind k:Roster.ALL.values()){
            Mesh m=new Mesh(k);
            for(int a=1;a<=Cue.MELEE;a++){
                MotionBook.Take clip=MotionBook.take(k.id,a);
                if(clip==null||clip.trails.length==0)continue;
                casts++;
                int action=a==61?1:a;
                Cue c=new Cue(k,action,a==61?2:1,1,7,67,3,.6,-.8,5);
                for(BladeTrail trail:clip.trails){
                    sweeps++;
                    String key=k.id+" "+a+" "+trail.impact;
                    for(int i=-42;i<=42;i++){
                        float local=trail.impact+i/12f;
                        float t=local<0?local*c.wind/clip.lead:local;
                        Mesh.Pose p=new Mesh.Pose(k,19+t,0,action,c.wind+t,c);
                        check(p.frame!=null,key+" no frame");
                        if(abs(i)==42){
                            check(!trail.active(local),key+" timed out");
                            continue;
                        }
                        check(p.frame.trail==trail&&Ribbons.visible(p),key+" missing trail");
                        // The renderer must still follow the edge during knockback.
                        float yaw=i*11+45;
                        if(i%3==0)p.hit=.68f;
                        Motion v=new Motion();
                        trail.tip(v,m,p,yaw);
                        int[] n={0};
                        trail.draw(m,p,yaw,p.frame.tick,(x,y,z,rgba)->{
                            check(Double.isFinite(x+y+z)&&abs(x)+abs(y)+abs(z)<15,key+" invalid point");
                            if(n[0]==1)check(abs(x-v.x)+abs(y-v.y)+abs(z-v.z)<.00001,key+" detached edge");
                            n[0]++;
                        });
                        check(n[0]>0&&n[0]<=80&&n[0]%8==0,key+" budget "+n[0]);
                    }
                }
            }
        }
        check(sweeps==68&&casts==57,"swing coverage");
        System.out.println(casts+" armed moves, "+sweeps+" sweeps attached through full turns and flinches");
    }
    static void charges(){
        for(String id:new String[]{"kikimora","nav_shadow","sand_wraith","rune_leech","medusa","hitodama"}){
            int index=id.equals("medusa")?2:1;
            Roster.Kind k=Roster.ALL.get(id);Mesh m=new Mesh(k);
            Mesh.Bone a=joint(m,"loosed");
            for(double angle:new double[]{-.44,0,.49}){
                Cue c=new Cue(k,index,1,1,0,20,0,.8,-.6,6);c.pitch=angle;
                Mesh.Pose hand=new Mesh.Pose(k,19,0,index,c.wind-.001f,c);
                Mesh.Pose flight=new Mesh.Pose(k,19,0,index,c.wind,c);
                check(a.visible(hand)&&a.visible(flight)&&!a.visible(new Mesh.Pose(k,19,0,0,0)),id+" projectile visibility");
                for(int i=0;i<a.vertices.length;i+=5){
                    double[] v=point(a,hand,a.vertices[i],a.vertices[i+1],a.vertices[i+2]);
                    double[] w=point(a,flight,a.vertices[i],a.vertices[i+1],a.vertices[i+2]);
                    check(gap(v,w)*m.scale<.004,id+" break at release");
                }
                for(int t=0;t<c.duration;t++){
                    Mesh.Pose p=new Mesh.Pose(k,19,0,index,c.wind+t,c);
                    double[] v=center(m,"loosed",p);
                    double u=-v[2]*m.scale,d=-v[0]*m.scale;
                    check(abs(u-Motion.distance(c,t))<.001&&abs(d)<.001,id+" flight");
                    if(t>=2)check(abs((24-v[1])*m.scale-c.origin()-u*c.pitch)<.002,id+" pitch");
                }
            }
        }
    }
    public static void main(String[] args){
        coverage();charges();trails();lighting();expressions();
        acting();recovery();thunder();north();slavic();drums();grips();
        archery("draugr_archer");archery("spartoi_archer");
    }
}
