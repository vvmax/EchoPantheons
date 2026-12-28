package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;
import static dev.echopantheons.Flourish.*;

/** Short-lived, world-scoped effects. No native particle entity is created.
 * Rendering operates on an immutable snapshot, including deferred draw calls. */
final class Trails {
    private static final Flourish[] EMPTY={};
    private static volatile Flourish[] frames=EMPTY;
    private static Object scene;
    static Flourish[] view(){return frames;}
    static final class Anchor {
        double x,y,z,eye,dx,dz;
        boolean left;
        void at(double x,double y,double z,double eye,float yaw){
            this.x=x;this.y=y;this.z=z;this.eye=eye;left=false;
            double a=toRadians(yaw);
            dx=-sin(a);dz=cos(a);
        }
    }
    interface Owners {boolean read(int id,Anchor a);}
    /** Freeze owner-relative positions when extracting the frame. Render
     * submission can then run later without reaching into the client world. */
    static Flourish[] follow(Owners source){
        Flourish[] all=frames,result=all;
        Anchor a=null;
        for(int i=0;i<all.length;i++){
            Flourish f=all[i];
            if(f.kind!=BACK&&f.kind!=WARD&&f.kind!=WIND&&f.kind!=FLY)continue;
            if(a==null)a=new Anchor();
            if(!source.read(f.owner,a))continue;
            if(f.kind==FLY){
                if(a.left){
                    if(result==all)result=all.clone();
                    result[i]=f.at(f.x,f.y,f.z,f.a,f.b,f.c);
                    result[i].fromLeft=true;
                }
                continue;
            }
            boolean back=f.kind==BACK;
            double gap=abs(a.x-(back?f.a:f.x))+abs(a.y-(back?f.b:f.y))+abs(a.z-(back?f.c:f.z));
            if(gap>16)continue;
            if(result==all)result=all.clone();
            if(back){
                // Stop beside the throwing hand. The held model owns the
                // last frame rather than sweeping through the player's eye.
                double hand=a.left?-.36:.36;
                double hx=a.x-a.dz*hand+a.dx*.45,hz=a.z+a.dx*hand+a.dz*.45;
                if(abs(hx-f.x)+abs(a.eye-f.y)+abs(hz-f.z)<98)
                    result[i]=f.at(f.x,f.y,f.z,hx,a.eye-.43,hz);
            }else{
                double y=f.kind==WIND?a.eye:a.y+.05;
                result[i]=f.at(a.x,y,a.z,a.x+a.dx,a.eye,a.z+a.dz);
            }
        }
        return result;
    }
    static void add(Flourish f){
        Flourish[] old=frames;
        ArrayList<Flourish> next=new ArrayList<>(old.length+1);
        for(int i=max(0,old.length-63);i<old.length;i++){
            Flourish p=old[i];
            if(p.owner==f.owner&&p.key.equals(f.key)){
                if((p.kind==FLY||p.kind==BACK)&&(f.kind==CANCEL||f.kind==FLY||f.kind==BACK||f.kind==STOP))continue;
                if(p.kind==WARD&&f.kind==REBOUND)continue;
                if(p.kind==WIND&&f.kind!=BURST&&f.kind!=STOP)continue;
            }
            next.add(p);
        }
        if(f.kind!=CANCEL)next.add(f);
        frames=next.toArray(EMPTY);
    }
    // A snapshot can arrive during the first tick of a new level, before
    // the end-of-tick callback. Install the level before consuming it.
    static void enter(Object world){
        if(world!=scene){scene=world;frames=EMPTY;Meter.reset();}
    }
    static void tick(Object world,long age){
        enter(world);
        Flourish[] old=frames;
        for(Flourish f:old)if(!active(f,age)){
            ArrayList<Flourish> next=new ArrayList<>();
            for(Flourish g:old)if(active(g,age))next.add(g);
            frames=next.toArray(EMPTY);
            break;
        }
    }
    private static boolean active(Flourish f,long age){
        // A flight ends on the server's BACK / STOP, which can arrive
        // after the predicted last tick. Keep the throwing hand empty
        // through a short gap, even if a time sync just advanced the level.
        // Lost tracking or disconnect must not leave the hand empty forever.
        return f.start<=age+40&&age<f.start+f.duration+(f.kind==FLY?10:0);
    }
    interface Items {
        void show(String id,double x,double y,double z,float yaw,float pitch,float roll,float size,Grip pose);
    }
    static void models(Flourish[] list,Items items,double age){
        for(Flourish f:list){
            if(age<f.start)continue;
            if(f.kind==WARD&&f.key.equals("moon_mirror")){
                // A charm leaves the inventory when equipped. Show it by
                // the shoulder, clear of the line through the crosshair.
                double t=age-f.start;
                if(t>=f.duration)continue;
                double yaw=atan2(f.a-f.x,f.c-f.z),dx=sin(yaw),dz=cos(yaw);
                Grip g=Grip.action(f.key,WARD,t,f.duration);
                float size=.47f*g.power;
                if(size>.01f)items.show(f.key,f.x+1.06*dx+.66*dz,f.y+1.18-.632*size,f.z+1.06*dz-.66*dx,
                    (float)toDegrees(yaw)+199,0,0,size,g);
                continue;
            }
            if(f.kind!=FLY&&f.kind!=BACK)continue;
            if(f.kind==FLY&&age-f.start>=f.duration+2)continue;
            double dx=f.a-f.x,dy=f.b-f.y,dz=f.c-f.z;
            double length=sqrt(dx*dx+dy*dy+dz*dz);
            if(length<.04)continue;
            double n=f.progress(age,length);
            boolean maul=f.key.equals("mjolnir");
            float pitch=(float)(90-toDegrees(atan2(dy,hypot(dx,dz))));
            if(maul)pitch+=n*720;
            float yaw=(float)toDegrees(atan2(dx,dz));
            float roll=maul?0:(float)(n*250);
            // The server ray measures the leading edge, not the grip. The
            // spearhead must not pass through cover while the shaft catches up.
            double tip=f.key.equals("gungnir")?1.14:f.key.equals("poseidon_trident")?.97:maul?.36:.89;
            double size=min(1,(f.kind==FLY?n:1-n)*length/1.82);
            if(size<=.01)continue;
            double q=f.kind==FLY?n-tip*size/length:n;
            double drop=f.kind==FLY?.34*(1-size):0;
            double side=f.fromLeft?-drop:drop;
            double a=toRadians(yaw);
            items.show(f.key,f.x+dx*q-side*cos(a),f.y+dy*q-drop,f.z+dz*q+side*sin(a),
                yaw,pitch,roll,(float)((maul?.91:.8)*size),Grip.REST);
        }
    }
    private static final int[] TINT={0x75d9ff,0xa0e37b,0x68efe8,0xffbc57,0xffe6a1,0xda9aff};
    static int tint(int rgb,double opacity){return rgb|((int)(min(1,max(0,opacity))*255)<<24);}
    static void ray(Glyphs.Sink out,double x,double y,double z,double X,double Y,double Z,double r,int c){
        double u=X-x,v=Y-y,w=Z-z;
        double h=sqrt(u*u+w*w),scale=r/max(1e-8,h);
        u*=scale;w*=scale;
        if(h<1e-8)w=r;
        out.put(x-w,y,z+u,c);out.put(x+w,y,z-u,c);out.put(X+w,Y,Z-u,c);out.put(X-w,Y,Z+u,c);
        // Keep both crossed strips perpendicular to the beam, even when
        // a player aims straight up or down.
        double length=max(1e-8,sqrt(h*h+v*v)),a=-u*v/length,b=h*r/length,d=-w*v/length;
        out.put(x-a,y-b,z-d,c);out.put(x+a,y+b,z+d,c);out.put(X+a,Y+b,Z+d,c);out.put(X-a,Y-b,Z-d,c);
    }
    static void ring(Glyphs.Sink out,double x,double y,double z,double r,double start,double span,double width,int c){
        int count=min(48,max(12,(int)(r*span*2.7)));
        if(ClientPrefs.LOCAL.simple())count=max(6,count*5/8);
        double a=x+r*cos(start),b=z+r*sin(start);
        for(int j=1;j<=count;j++){
            double angle=start+span*j/count,u=x+r*cos(angle),v=z+r*sin(angle);
            Glyphs.band(out,a,y,b,u,v,width,c);
            a=u;b=v;
        }
    }
    static void gleam(Glyphs.Sink out,double x,double y,double z,double r,int c){
        if(ClientPrefs.LOCAL.simple()&&r<.067)return;
        for(int k=0;k<4;k++){
            double u=r*cos(k*PI/2),v=r*sin(k*PI/2);
            out.put(x+u,y,z+v,c);out.put(x,y+r*2,z,c);
            out.put(x-v,y,z+u,c);out.put(x,y-r*2,z,c);
        }
    }
    static int hue(String key){
        switch(key){
            case "ra_staff":case "yata_shield":case "abundance_bowl":return 0xffc442;
            case "perun_axe":case "thunder_drum":return 0x8bc3ff;
            case "olympian_javelin":return 0xffe376;
            case "kusanagi":case "poseidon_trident":case "hel_staff":return 0x50c3ff;
            case "oni_kanabo":case "lion_blade":case "ares_spear":return 0xff7048;
            case "moon_mirror":case "hades_veil":return 0xb394ff;
            case "illusion_brooch":case "gorgon_charm":case "sobek_spear":return 0x56f7b2;
            case "uas_staff":return 0xe9a560;
            default:return TINT[Content.ITEMS.get(key).group];
        }
    }
    // Distance to the nearest point of the path. Long throws can start
    // off-screen but finish directly beside the camera.
    static boolean near(Flourish f,double x,double y,double z){
        double u=f.a-f.x,v=f.b-f.y,w=f.c-f.z;
        double dx=x-f.x,dy=y-f.y,dz=z-f.z;
        double t=min(1,max(0,(dx*u+dy*v+dz*w)/max(1e-8,u*u+v*v+w*w)));
        dx-=u*t;dy-=v*t;dz-=w*t;
        return dx*dx+dy*dy+dz*dz<=4096;
    }
    // A small storm in the sky over the altar. No weather change, damage,
    // fire, extra entities or repeated packets. Blocks still occlude the sign.
    private static void storm(Glyphs.Sink out,Flourish f,double t,boolean steady,boolean simple){
        double strength=min(1,min(t/10.,(f.duration-t)/16.));
        if(strength<=0)return;
        double x=f.x,y=f.b,z=f.z;
        int silver=tint(0xa6c9eb,.74*strength),blue=tint(0x75b6ff,.7*strength);
        for(int k=0;k<6;k++){
            double a=PI*k/3+t*.014,r=(1.34+.23*(k%2))*strength;
            double u=x+r*cos(a),v=z+r*sin(a);
            double h=y+.15*sin(t*.06+k*.9);
            Glyphs.tile(out,u-.86,h,v-.7,1.72,1.4,tint(k%2==0?0x3e5380:0x55658c,.84*strength));
            if(!simple)Glyphs.tile(out,u-.54,h+.25,v-.45,1.08,.9,tint(0x75849f,.65*strength));
            ring(out,x,y-.26,z,r+.8,a,.74,.048,k%2==0?silver:blue);
        }
        // Sparse streaks at the rim leave the approaching boss in plain view.
        int drops=simple?9:24;
        for(int k=0;k<drops;k++){
            double a=k*2.4,r=1.36+.29*sin(k*7.3);
            double u=x+r*cos(a),v=z+r*sin(a),h=y-.2-((k*.91+t*.17)%3.5);
            ray(out,u,h,v,u-.035,h-.32,v+.04,.013,blue);
        }
        double stroke=steady?.44:max(0,1-min(abs(t-19),abs(t-46))/8);
        if(stroke<=0)return;
        int light=tint(steady?0xb7d8fc:0xfff5bc,stroke*strength);
        ray(out,x+.41,y-.11,z-.24,x-.46,y-1.6,z+.21,.068,light);
        ray(out,x-.46,y-1.6,z+.21,x+.26,y-1.53,z-.12,.06,light);
        ray(out,x+.26,y-1.53,z-.12,x,f.y,z,.055,light);
    }
    static void draw(Flourish[] list,Glyphs.Sink out,double age,double eyeX,double eyeY,double eyeZ){
        boolean steady=ClientPrefs.LOCAL.steady(),simple=ClientPrefs.LOCAL.simple();
        for(Flourish f:list){
            double t=age-f.start,n=t/f.duration;
            if(n<0||n>1||!near(f,eyeX,eyeY,eyeZ))continue;
            double x=f.x,y=f.y,z=f.z,u=f.a-x,v=f.b-y,w=f.c-z,fade=min(1,2.4*(1-n));
            double face=atan2(w,u),len=sqrt(u*u+v*v+w*w);
            int hue=hue(f.key);
            if(steady)fade*=.63;
            int core=tint(steady?hue:0xfff8d3,.98*fade),edge=tint(hue,.78*fade),faint=tint(hue,.24*fade);
            switch(f.kind){
                case FLY:case BACK:{
                    if(len<.6)break;
                    n=f.progress(age,len);
                    double tail=max(f.kind==FLY?.63/len:0,n-2.7/len);
                    double head=min(n,f.kind==BACK?1-.6/len:1);
                    if(head<=tail)break;
                    double bx=sin(face),bz=-cos(face);
                    // Two thin twisting sparks, clear of the player's sight line.
                    if(steady){
                        ray(out,x+u*tail,y+v*tail,z+w*tail,x+u*head,y+v*head,z+w*head,.022,edge);
                        break;
                    }
                    for(int j=0;j<(simple?1:2);j++)for(int k=0;k<8;k++){
                        double q=tail+(head-tail)*k/8,h=tail+(head-tail)*(k+1)/8;
                        double angle=q*len*2.7+j*PI-t*.52,angle2=h*len*2.7+j*PI-t*.52;
                        double sx=.092*sin(angle),ex=.092*sin(angle2);
                        ray(out,x+u*q+bx*sx,y+v*q+.094*cos(angle),z+w*q+bz*sx,
                            x+u*h+bx*ex,y+v*h+.094*cos(angle2),z+w*h+bz*ex,
                            .004+.002*k,tint(j==0?hue:0xfff6cf,.11+.105*k));
                        if(k%3==0)gleam(out,x+u*q+2*bx*sx,y+v*q+.17*cos(angle),z+w*q+2*bz*sx,.032,edge);
                    }
                    break;
                }
                case STORM:
                    storm(out,f,t,steady,simple);
                    break;
                case WIND:case WARD:case REBOUND:case DECOY:
                    boolean inside=f.kind==DECOY&&eyeY-y>-.1&&eyeY-y<2.35
                        &&(x-eyeX)*(x-eyeX)+(z-eyeZ)*(z-eyeZ)<.64;
                    new Emblem(out,f,t,face,hue).play(inside);
                    break;
                case WAVE:case ARC:case BEAM:case DASH:case THORN:
                    new Surge(out,f,t,len,face,core,edge,faint).play();
                    break;
                case STOP:case BURST:{
                    for(int k=0;k<9;k+=simple||steady?3:1){
                        double a=k*2.4,h=.7*sin(k*3.2+1);
                        double r=.12+.59*n;
                        gleam(out,x+cos(a)*r,y+n*h,z+sin(a)*r,(simple?.082:.042)*(1.3-n),k%3==0?core:edge);
                    }
                    break;
                }
                default:break;
            }
        }
    }
}
