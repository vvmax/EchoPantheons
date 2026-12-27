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
    static boolean thrown(String key,int owner){
        for(Flourish f:frames)if(f.owner==owner&&f.key.equals(key)&&(f.kind==FLY||f.kind==BACK))return true;
        return false;
    }
    static void add(Flourish f){
        Flourish[] old=frames;
        ArrayList<Flourish> next=new ArrayList<>(old.length+1);
        for(int i=max(0,old.length-63);i<old.length;i++){
            Flourish p=old[i];
            if(p.owner==f.owner&&p.key.equals(f.key)&&p.kind==FLY&&(f.kind==BACK||f.kind==BURST&&
                    !f.key.equals("gungnir")))continue;
            next.add(p);
        }
        next.add(f);frames=next.toArray(EMPTY);
    }
    static void tick(Object world,long age){
        if(world!=scene){
            scene=world;frames=EMPTY;Meter.reset();return;
        }
        Flourish[] old=frames;
        for(Flourish f:old)if(f.start+f.duration+1<age||f.start>age+40){
            ArrayList<Flourish> next=new ArrayList<>();
            for(Flourish g:old)if(g.start+g.duration+1>=age&&g.start<=age+40)next.add(g);
            frames=next.toArray(EMPTY);
            break;
        }
    }
    interface Items {
        void show(String id,double x,double y,double z,float yaw,float pitch,float roll,float size);
    }
    static void models(Flourish[] list,Items items,double age){
        for(Flourish f:list){
            if(f.kind!=FLY&&f.kind!=BACK)continue;
            double n=min(1,max(0,(age-f.start)/f.duration));
            double dx=f.a-f.x,dy=f.b-f.y,dz=f.c-f.z;
            boolean maul=f.key.equals("mjolnir");
            float pitch=(float)(90-toDegrees(atan2(dy,hypot(dx,dz))));
            if(maul)pitch+=n*720;
            float yaw=(float)toDegrees(atan2(dx,dz));
            float roll=maul?0:(float)(n*250);
            items.show(f.key,f.x+dx*n,f.y+dy*n,f.z+dz*n,yaw,pitch,roll,maul?.91f:.8f);
        }
    }
    private static final int[] TINT={0x75d9ff,0xa0e37b,0x68efe8,0xffbc57,0xffe6a1,0xda9aff};
    private static int tint(int rgb,double opacity){return rgb|((int)(min(1,max(0,opacity))*255)<<24);}
    private static void ray(Glyphs.Sink out,double x,double y,double z,double X,double Y,double Z,double r,int c){
        double u=X-x,w=Z-z;
        double scale=r/max(.001,hypot(u,w));
        u*=scale;w*=scale;
        if(abs(u)+abs(w)<.001)w=r;
        out.put(x-w,y,z+u,c);out.put(x+w,y,z-u,c);out.put(X+w,Y,Z-u,c);out.put(X-w,Y,Z+u,c);
        out.put(x,y-r,z,c);out.put(x,y+r,z,c);out.put(X,Y+r,Z,c);out.put(X,Y-r,Z,c);
    }
    private static void ring(Glyphs.Sink out,double x,double y,double z,double r,double start,double span,double width,int c){
        int count=min(48,max(12,(int)(r*span*2.7)));
        double a=x+r*cos(start),b=z+r*sin(start);
        for(int j=1;j<=count;j++){
            double angle=start+span*j/count,u=x+r*cos(angle),v=z+r*sin(angle);
            Glyphs.band(out,a,y,b,u,v,width,c);
            a=u;b=v;
        }
    }
    private static void gleam(Glyphs.Sink out,double x,double y,double z,double r,int c){
        for(int k=0;k<4;k++){
            double u=r*cos(k*PI/2),v=r*sin(k*PI/2);
            out.put(x+u,y,z+v,c);out.put(x,y+r*2,z,c);
            out.put(x-v,y,z+u,c);out.put(x,y-r*2,z,c);
        }
    }
    static void draw(Flourish[] list,Glyphs.Sink out,double age){
        for(Flourish f:list){
            double t=age-f.start,n=t/f.duration;
            if(n<0||n>1)continue;
            double x=f.x,y=f.y,z=f.z,u=f.a-x,v=f.b-y,w=f.c-z,fade=min(1,2.4*(1-n));
            double face=atan2(w,u),len=sqrt(u*u+v*v+w*w);
            int hue=TINT[Content.ITEMS.get(f.key).group];
            int core=tint(0xfff8d3,.98*fade),edge=tint(hue,.78*fade),faint=tint(hue,.24*fade);
            switch(f.kind){
                case FLY:case BACK:{
                    if(len<.6)break;
                    double tail=max(f.kind==FLY?.63/len:0,n-2.7/len);
                    double head=min(n,f.kind==BACK?1-.6/len:1);
                    if(head<=tail)break;
                    double bx=sin(face),bz=-cos(face);
                    // Two thin twisting sparks, clear of the player's sight line.
                    for(int j=0;j<2;j++)for(int k=0;k<8;k++){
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
                case WIND:case WARD:{
                    double r=f.kind==WIND?.9-.63*n:.79+.1*sin(t*.4);
                    for(int i=0;i<5;i++){
                        double a=t*.2+i*PI*.4,h=y+.16+.16*sin(a*2);
                        ring(out,x,h,z,r,a,.72,.043,edge);
                        gleam(out,x+r*cos(a),h,z+r*sin(a),.048,core);
                    }
                    break;
                }
                case WAVE:case ARC:{
                    double width=f.key.equals("oni_kanabo")?100:f.key.equals("uas_staff")?70:60;
                    double arc=f.kind==WAVE?PI*2:toRadians(width);
                    double r=len*(1-(1-n)*(1-n));
                    for(int k=0;k<3;k++){
                        double radius=r*(1-k*.082);
                        ring(out,x,y-.85+k*.21,z,radius,face-arc*.5,arc,k==0?.09:.042,k==0?edge:faint);
                    }
                    break;
                }
                case BEAM:case DASH:{
                    double ox=x,oy=y,oz=z;
                    int splits=f.key.equals("olympian_javelin")||f.key.equals("perun_axe")?8:1;
                    for(int i=1;i<=splits;i++){
                        double q=i/(double)splits,s=i==splits?0:.19;
                        double ax=x+u*q+sin(i*71+t*.53)*s,ay=y+v*q+cos(i*13+t*.81)*s,az=z+w*q+sin(i*97-t*.77)*s;
                        ray(out,ox,oy,oz,ax,ay,az,.11,faint);
                        ray(out,ox,oy,oz,ax,ay,az,.026,core);
                        ox=ax;oy=ay;oz=az;
                    }
                    for(int j=0;j<7;j++){
                        double q=(n+j*.14)%1;
                        gleam(out,x+q*u,y+q*v+.23*sin(j*6+n*9),z+w*q,.056,edge);
                    }
                    break;
                }
                case BURST:{
                    for(int k=0;k<9;k++){
                        double a=k*2.4,h=.7*sin(k*3.2+1);
                        double r=.12+.59*n;
                        gleam(out,x+cos(a)*r,y+n*h,z+sin(a)*r,.042*(1.3-n),k%3==0?core:edge);
                    }
                    break;
                }
                case THORN:{
                    int count=max(1,(int)(len*1.6));
                    for(int i=0;i<count;i++){
                        double q=i/(double)count,r=sin(PI*min(1,max(0,(n-q*.25)/.75)));
                        double a=x+q*u,b=z+q*w,h=y+(count==1?0:-1.35)+q*v;
                        ray(out,a,h,b,a+.17*cos(i*4),h+r*1.4,b+.17*sin(i*4),.09,edge);
                        gleam(out,a,h+r*1.4,b,.062,core);
                    }
                    break;
                }
                case DECOY:{
                    double lift=.04*sin(t*.3);
                    ring(out,x,y+.04,z,.6,t*.2,PI*2,.05,edge);
                    for(int j=0;j<13;j++){
                        double r=j<5?.19:j<10?.31:.21;
                        ring(out,x,y+.16+j*.127+lift,z,r,t*.12+j*.67,PI*1.55,.059,faint);
                    }
                    gleam(out,x+.21*u,y+1.55+lift,z+.21*w,.09,core);
                    break;
                }
                default:break;
            }
        }
    }
}
