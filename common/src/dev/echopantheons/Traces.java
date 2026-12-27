package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;

/** Client-only instances. Ticks publish a stable array of immutable frames so
 * modern render submission can consume it after the world tick has finished. */
public final class Traces {
    public static final Traces CLIENT=new Traces();
    public static final class Frame {
        public final Cue cue;
        public final int start;
        private final String raw;
        Frame(Cue cue,int start,String raw){this.cue=cue;this.start=start;this.raw=raw;}
    }
    private static final Frame[] EMPTY=new Frame[0];
    private final Map<Integer,Frame> live=new HashMap<>();
    private volatile Frame[] visible=EMPTY;
    private Object last;
    private boolean changed;
    public void watch(Object level,int entity,Roster.Kind k,int start,String raw){
        if(level!=last)reset(level);
        Frame old=live.get(entity);
        if(raw.isEmpty()){if(old!=null){live.remove(entity);changed=true;}return;}
        if(old!=null&&old.start==start&&old.cue.kind==k&&old.raw.equals(raw))return;
        Cue c=Cue.decode(k,raw);
        if(c==null)return;
        live.put(entity,new Frame(c,start,raw));changed=true;
    }
    private void reset(Object level){
        last=level;live.clear();changed=false;visible=EMPTY;
    }
    public void tick(Object level,long now,java.util.function.IntPredicate tracked){
        if(level!=last){reset(level);return;}
        if(!live.isEmpty()){
            Iterator<Map.Entry<Integer,Frame>> it=live.entrySet().iterator();
            while(it.hasNext()){
                Map.Entry<Integer,Frame> entry=it.next();
                Frame f=entry.getValue();
                if((int)now-f.start>f.cue.wind+f.cue.duration+8||!tracked.test(entry.getKey())){
                    it.remove();changed=true;
                }
            }
        }
        if(changed){
            visible=live.isEmpty()?EMPTY:live.values().toArray(new Frame[0]);
            changed=false;
        }
    }
    Cue local(int id){
        Frame frame=live.get(id);
        return frame==null?null:frame.cue;
    }
    public Frame[] view(){return visible;}
    public static void draw(Frame[] seen,Glyphs.Sink out,double x,double y,double z,double tick){
        for(Frame f:seen){
            Cue c=f.cue;
            if(abs(y-c.y)>28||abs(x-c.x)>68||abs(z-c.z)>68)continue;
            double time=(int)(long)tick-f.start-c.wind+(tick-floor(tick));
            if(time< -c.wind-10||time>=c.duration-c.resume+5)continue;
            drawCue(c,Math.max(-c.wind,time),out);
        }
    }
    static void drawCue(Cue cue,double time,Glyphs.Sink out){
        Brush brush=new Brush(cue,time,out);
        double local=cue.resume==0?time:cue.resume+max(0,time);
        Pattern.emit(cue,min(local,cue.duration-.001),brush);
        brush.durationMark();
    }

    /** Light centre over a dark keyline remains visible on both pale quartz
     * and dark terrain. Channels use repeated notches, physical attacks use
     * chevrons. Pale open ticks count down to the actual strike. */
    private static final class Brush extends Zones {
        final Cue cue;
        final double time,y,fade;
        final Glyphs.Sink out;
        boolean magic;
        @Override void magic(){magic=true;}
        // Engraved shapes in local forward/side coordinates, in eighths.
        private static final int[][] EMBLEMS={
            {-7,-3,7,-3, 7,-3,3,3, 3,3,0,-3, 0,-3,-7,4},
            {0,-6,6,0, 6,0,0,6, 0,6,-6,0, -6,0,0,-6, 0,-2,0,2, -2,0,2,0},
            {5,-7,4,-4, 4,-4,4,4, 4,4,5,7, 1,-6,1,6, 4,-3,-5,-4, 4,3,-5,4},
            {-6,0,3,0, 2,-5,2,5, 2,0,5,-3, 5,-3,8,0, 8,0,5,3, 5,3,2,0},
            {-6,-6,6,-6, 6,-6,6,5, 6,5,-5,5, -5,5,-5,-2, -5,-2,2,-2, 2,-2,2,1},
            {-7,0,0,-5, 0,-5,7,0, 7,0,0,5, 0,5,-7,0, -2,0,2,0},
            {-7,-3,1,3, 1,3,0,-3, 0,-3,7,3}
        };
        int symbol(){
            if(Convergence.school(cue))return Convergence.sign(cue.action,cue.resume>0?cue.resume+max(0,time):time);
            return cue.move.effect.equals("sky")?6:cue.kind.group;
        }
        void stamp(double a,double b,double size,double rotation,int style){
            int[] segments=EMBLEMS[symbol()];
            double u=cos(rotation)*size*.125,v=sin(rotation)*size*.125;
            for(int i=0;i<segments.length;i+=4){
                double x=a+segments[i]*u-segments[i+1]*v,z=b+segments[i]*v+segments[i+1]*u;
                double x2=a+segments[i+2]*u-segments[i+3]*v,z2=b+segments[i+2]*v+segments[i+3]*u;
                band(x,z,x2,z2,size*.21,.034,col(0x291733,226));
                band(x,z,x2,z2,size*.11,.041,ink(style));
            }
        }
        Brush(Cue c,double t,Glyphs.Sink sink){
            super(true);out=sink;cue=c;time=t;
            y=plane(c)+.042;magic=c.magic();
            fade=min(1,max(.02,1-(time-c.duration)/5));
        }
        double plane(Cue c){return c.floor;}
        private int tone(int style){
            switch(style){
                case SAFE:return 0x5fffe1;
                case HEAL:return 0xc3ff96;
                case GUIDE:return 0x97eaff;
                case SHIELD:return 0xffd766;
                case OBJECT:return 0x80eaff;
                case NEXT:return 0x93dfff;
                default:return time>=0&&style==IMPACT?0xffffe7:magic?0xff7ac9:0xffad43;
            }
        }
        int col(int rgb,double alpha){return (min(255,max(0,(int)(alpha*fade)))<<24)|(rgb&0xffffff);}
        int ink(int style){return col(tone(style),style==PATH?150:style==NEXT?137:244);}
        int fill(int style){
            int rgb=style==HAZARD||style==IMPACT?magic?0xd33cd7:0xff502c:tone(style);
            return col(rgb,style==PATH?19:style==NEXT?11:style==SAFE?61:time<0?38+10*sin(time*.45):66);
        }
        void vertex(double a,double h,double b,int color){out.put(cue.wx(a,b),h,cue.wz(a,b),color);}
        void face(double a,double b,double c,double d,double e,double f,double g,double h,int color){
            vertex(a,y,b,color);vertex(c,y,d,color);vertex(e,y,f,color);vertex(g,y,h,color);
        }
        void band(double a,double b,double c,double d,double width,double off,int color){
            Glyphs.band(out,cue.wx(a,b),y+off,cue.wz(a,b),cue.wx(c,d),cue.wz(c,d),width,color);
        }
        void edge(double a,double b,double c,double d,int style){
            band(a,b,c,d,style==PATH||style==NEXT?.133:.184,.012,col(0x20182e,style==PATH||style==NEXT?120:212));
            band(a,b,c,d,style==PATH?.054:.082,.023,ink(style));
        }
        void cross(double a,double b,double s,int style){
            if(style==HEAL||style==SAFE){
                band(a-s,b,a+s,b,.099,.026,ink(style));band(a,b-s,a,b+s,.099,.026,ink(style));return;
            }
            if(magic){
                for(int i=0;i<4;i++){
                    double p=i*PI/2;
                    band(a+s*cos(p),b+s*sin(p),a-s*sin(p),b+s*cos(p),.082,.027,ink(style));
                }
            }else{
                band(a-s,b-s,a+s,b+s,.078,.026,ink(style));band(a-s,b+s,a+s,b-s,.078,.026,ink(style));
            }
        }
        // Adjacent spans share the same two rail vertices. Closing the
        // inside edges of each span individually obscures the direction.
        @Override void serpent(double length,double radius,int dir,int style){
            double x=0,z=0,m=0,n=0;
            for(int i=0;i<=48;i++){
                double u=i*length/48,v=Slavic.width(u,dir);
                double slope=Slavic.slope(u,dir),w=radius/sqrt(1+slope*slope);
                double a=u-slope*w,b=v+w,c=u+slope*w,d=v-w;
                if(i==0)cap(u,v,atan(slope)+PI,radius,style);
                if(i>0){
                    face(x,z,m,n,c,d,a,b,fill(style));
                    edge(x,z,a,b,style);edge(m,n,c,d,style);
                }
                if(i%8==4){
                    double j=.46*w,k=j*slope;
                    band(u-j+k,v-k-j,u,v,.09,.024,ink(style));
                    band(u-j-k,v-k+j,u,v,.09,.024,ink(style));
                }
                if(i==48)cap(u,v,atan(slope),radius,style);
                x=a;z=b;m=c;n=d;
            }
        }
        private void cap(double a,double b,double theta,double r,int style){
            double x=a+r*sin(theta),z=b-r*cos(theta);
            for(int i=1;i<=12;i++){
                double q=theta+(i/12.-.5)*PI,u=a+r*cos(q),v=b+r*sin(q);
                edge(x,z,u,v,style);
                face(a,b,x,z,u,v,a,b,fill(style));
                x=u;z=v;
            }
        }
        @Override void strip(double a,double b,double x,double z,double r,int style){
            double dx=x-a,dz=z-b,d=sqrt(dx*dx+dz*dz);
            if(d<.001)return;
            dx/=d;dz/=d;
            double u=-dz*r,v=dx*r;
            face(a-u,b-v,a+u,b+v,x+u,z+v,x-u,z-v,fill(style));
            edge(a-u,b-v,a+u,b+v,style);edge(x+u,z+v,x-u,z-v,style);
            edge(a+u,b+v,x+u,z+v,style);edge(a-u,b-v,x-u,z-v,style);
            if(d<1.6||style==PATH||style==NEXT)return;
            if(style==HEAL||style==SAFE)cross((a+x)*.5,(b+z)*.5,.4,style);
            else for(double s=1.1;s<d-.12;s+=2.6){
                double m=a+s*dx,n=b+s*dz,q=min(.42,r*.7);
                if(cue.kind.elite&&r>=.48&&s>2&&s<6){stamp(m,n,min(r*.83,.63),atan2(dz,dx),style);continue;}
                double l=m-dx*q,o=n-dz*q;
                band(l+dz*q,o-dx*q,m,n,.15,.024,col(0x241733,151));
                band(l-dz*q,o+dx*q,m,n,.15,.024,col(0x241733,151));
                band(l+dz*q,o-dx*q,m,n,.07,.029,ink(style));
                band(l-dz*q,o+dx*q,m,n,.07,.029,ink(style));
            }
        }
        @Override void arc(double a,double b,double inner,double outer,double angle,double half,int style){
            if(outer<=0||half<.001)return;
            int n=(int)min(80,max(8,ceil(half*(6+min(18,outer*2)))));
            int ink=ink(style),tint=fill(style);
            double dh=half*2/n,start=angle-half;
            double dx=cos(start),dz=sin(start),co=cos(dh),si=sin(dh);
            double da=a+inner*dx,db=b+inner*dz,ox=a+outer*dx,oz=b+outer*dz;
            if(half<PI-.001)edge(da,db,ox,oz,style);
            for(int i=0;i<n;i++){
                double tx=dx*co-dz*si,tz=dz*co+dx*si;
                double nx=a+outer*tx,nz=b+outer*tz,p=a+inner*tx,q=b+inner*tz;
                face(da,db,p,q,nx,nz,ox,oz,tint);
                edge(ox,oz,nx,nz,style);
                if(inner>.01)edge(da,db,p,q,style);
                if(style!=PATH&&style!=NEXT&&outer>1.18&&i%max(2,n/12)==0){
                    double amount=i%2==0?.32:.18;
                    band(nx,nz,nx-amount*tx,nz-amount*tz,.095,.028,ink);
                }
                da=p;db=q;ox=nx;oz=nz;dx=tx;dz=tz;
            }
            if(half<PI-.001)edge(da,db,ox,oz,style);
            if(inner<.001&&half>=PI-.001&&style!=PATH&&style!=NEXT){
                if(outer>1.3&&outer<5&&cue.kind.elite&&style==HAZARD){
                    double interval=PI/6;
                    for(int i=0;i<12;i++){
                        double m=interval*i+time*.018,r=outer-.36;
                        band(a+r*cos(m),b+r*sin(m),a+r*cos(m+.36),b+r*sin(m+.36),.065,.024,ink);
                    }
                    double scale=min(.89,outer*.46);
                    stamp(a,b,scale,0,style);
                }else cross(a,b,min(.4,outer*.31),style);
            }
            if(inner<.01&&outer>=5&&cue.kind.elite&&half>.35){
                int num=max(1,(int)round(half*6/PI));
                double rad=outer*.77;
                for(int i=0;i<num;i++){
                    double a0=angle-half+half*(2*i+1)/num;
                    if(style==SAFE)cross(a+cos(a0)*rad,b+sin(a0)*rad,.54,style);
                    else if(style!=PATH)stamp(a+cos(a0)*rad,b+sin(a0)*rad,min(1.22,rad*.17),a0,style);
                }
            }
        }
        @Override void arrow(double a,double b,double length,double angle,int style){
            double dx=cos(angle),dz=sin(angle),x=a+dx*length,z=b+dz*length;
            double s=min(.48,length*.25),u=x-dx*s,v=z-dz*s;
            band(a,b,x,z,.07,.025,ink(style));
            band(x,z,u-dz*s*.75,v+dx*s*.75,.11,.029,ink(style));
            band(x,z,u+dz*s*.75,v-dx*s*.75,.11,.029,ink(style));
        }
        @Override void vertical(double a,double b,double r,double bottom,double top,int style){
            int n=r>.25?8:4;
            int base=col(tone(style),time<0?112:191),dim=col(tone(style),5);
            for(int i=0;i<n;i++){
                double theta=TAU*i/n,du=cos(theta)*r,dv=sin(theta)*r;
                double x=a+du,z=b+dv,w=r>.25?.09:.046;
                double u=x-w*sin(theta),v=z+w*cos(theta);
                vertex(x,y+bottom,z,base);vertex(u,y+bottom,v,base);
                vertex(u,y+top,v,dim);vertex(x,y+top,z,dim);
            }
        }
        @Override void orb(double a,double b,double h,double r,int style){
            int main=ink(style),light=col(0xfffaf0,255);
            for(int i=0;i<4;i++){
                double t=time*.18+PI*i*.5,x=r*cos(t),z=r*sin(t);
                vertex(a,y+h+r,b,light);vertex(a+x,y+h,b+z,main);
                vertex(a,y+h-r,b,main);vertex(a-z,y+h,b+x,light);
            }
        }
        private void bronze(double u,double v,double a,double r,double h,double side,double d,int tint){
            vertex(u+d*cos(a)-side*r*sin(a),y+1.12+h*r,v+d*sin(a)+side*r*cos(a),tint);
        }
        @Override void hoplon(double u,double v,double a,double scale){
            int gold=col(0xffcb63,212*scale),low=col(0x9e5431,238*scale),high=col(0xffebb2,254*scale);
            int blue=col(0x153366,205*scale),pale=col(0x86edf2,246*scale);
            for(int i=0;i<16;i++){
                double p=Zones.TAU*i/16,q=p+Zones.TAU/16;
                double x=cos(p),z=sin(p),s=cos(q),r=sin(q);
                bronze(u,v,a,1.08,x,z,-.11,low);bronze(u,v,a,1.08,s,r,-.11,low);
                bronze(u,v,a,1.08,s,r,.11,gold);bronze(u,v,a,1.08,x,z,.11,gold);
                bronze(u,v,a,1.08,x,z,.11,gold);bronze(u,v,a,1.08,s,r,.11,gold);
                bronze(u,v,a,.89,s,r,.16,i%2==0?high:low);bronze(u,v,a,.89,x,z,.16,i%2==0?high:low);
                double l=i%2==0?.73:.38,k=i%2==0?.38:.73;
                bronze(u,v,a,.89,x,z,.16,blue);bronze(u,v,a,.89,s,r,.16,blue);
                bronze(u,v,a,k,s,r,.21,blue);bronze(u,v,a,l,x,z,.21,blue);
                bronze(u,v,a,l,x,z,.21,high);bronze(u,v,a,k,s,r,.21,high);
                bronze(u,v,a,.28,s,r,.23,gold);bronze(u,v,a,.28,x,z,.23,gold);
                bronze(u,v,a,.28,x,z,.23,pale);bronze(u,v,a,.28,s,r,.23,pale);
                bronze(u,v,a,.05,s,r,.39,high);bronze(u,v,a,.05,x,z,.39,high);
            }
        }
        @Override void cloud(double u,double v,double height){
            for(int j=-2;j<=2;j++){
                double x=u+j*.61,z=v+.33*sin(j*2.35);
                double rise=height+.12*sin(time*.12+j),top=rise+.76-abs(j)*.12;
                int snow=col(0xe4fdff,186),base=col(0x546599,118);
                double w=.56-.07*abs(j);
                for(int s=-1;s<=1;s+=2){
                    vertex(x+s*w,y+rise,z-w,base);vertex(x+s*w,y+rise,z+w,base);
                    vertex(x+s*w,y+top,z+w,snow);vertex(x+s*w,y+top,z-w,snow);
                    vertex(x-w,y+rise,z+s*w,base);vertex(x+w,y+rise,z+s*w,base);
                    vertex(x+w,y+top,z+s*w,snow);vertex(x-w,y+top,z+s*w,snow);
                }
                vertex(x-w,y+top,z+w,snow);vertex(x+w,y+top,z+w,snow);
                vertex(x+w,y+top,z-w,snow);vertex(x-w,y+top,z-w,snow);
            }
        }
        @Override void screen(double u,double v,double radius){
            for(int i=0;i<9;i++){
                double a=Zones.TAU*i/9,b=a+Zones.TAU/9;
                double ax=cos(a),az=sin(a),bx=cos(b),bz=sin(b);
                for(int j=0;j<4;j++){
                    double bottom=j*.45,top=bottom+.41;
                    double r=radius*(1-j*.128);
                    int fill=col(j%2==0?0xf69932:0xffdc77,121);
                    int light=col(0xffedb5,j==3?105:158);
                    vertex(u+ax*r,y+bottom,v+az*r,fill);vertex(u+bx*r,y+bottom,v+bz*r,fill);
                    vertex(u+bx*(r-.11),y+top,v+bz*(r-.11),light);vertex(u+ax*(r-.11),y+top,v+az*(r-.11),light);
                }
            }
        }
        /** Raised silver edge and a tapered indigo fuller. Unfired blades
         * stay close to the floor, clear of the reflections' hands. */
        @Override void crescent(double u,double v,double angle,int tone){
            boolean live=tone==IMPACT;
            int edge=col(live?0xffefcf:0x9de7ff,live?255:168);
            int sky=col(live?0xff659b:0x5479e8,live?246:117);
            int dark=col(live?0x68194d:0x1b2b59,live?254:132);
            int shine=col(0xfffffa,live?248:146);
            double a=u,b=v,c=u,d=v,h=0;
            for(int i=0;i<=18;i++){
                double t=(i-9)/9.,alpha=angle+t*1.05,ds=.49*(1-t*t);
                double l=live?1.09+t*.47:.36+t*.22;
                double x=u+(2.6+ds)*cos(alpha),z=v+(2.6+ds)*sin(alpha);
                double p=u+(2.6-ds)*cos(alpha),q=v+(2.6-ds)*sin(alpha);
                if(i>0){
                    double s=(a+c)*.5,r=(b+d)*.5,k=(x+p)*.5,m=(z+q)*.5;
                    vertex(a,y+h,b,shine);vertex(x,y+l,z,edge);
                    vertex(k,y+l+.132,m,edge);vertex(s,y+h+.132,r,shine);
                    vertex(c,y+h,d,dark);vertex(p,y+l,q,dark);
                    vertex(k,y+l+.132,m,sky);vertex(s,y+h+.132,r,sky);
                    vertex(a,y+h,b,edge);vertex(x,y+l,z,edge);
                    vertex(k,y+l-.117,m,sky);vertex(s,y+h-.117,r,sky);
                    vertex(c,y+h,d,dark);vertex(p,y+l,q,dark);
                    vertex(k,y+l-.117,m,sky);vertex(s,y+h-.117,r,sky);
                    if(i%3==0)orb(k,m,l+.132,i==9?.144:.064,live?SHIELD:GUIDE);
                }
                a=x;b=z;c=p;d=q;h=l;
            }
        }
        /** The bird stays within the 2.5 × 2 active slice. Pointed primary
         * feathers trail the leading edge, leaving the hot border visible. */
        @Override void shadow(double u,double v,double angle,double progress){
            double c=cos(angle),s=sin(angle),h=.23+sin(progress*PI)*.5;
            double beat=sin(progress*PI*3+.4);
            int wing=col(0x392753,242),dark=col(0x170e28,244),gold=col(0xffdb83,250);
            for(int i=-1;i<=1;i+=2){
                double a=.02*i,b=.19*i;
                plume(u,v,c,s,.86,h,a,-.87,h*.87,a,-.5,h+.13,b,.55,h+.14,b,dark);
                plume(u,v,c,s,.99,h-.14,a,.75,h+.05,a,.61,h+.06,.104*i,.85,h-.14,.085*i,gold);
                plume(u,v,c,s,.51,h+.1,b,-.31,h+.07,b,-.21,h+.37,.64*i,.39,h+.42,.71*i,wing);
                for(int j=0;j<5;j++){
                    double front=.52-j*.2,k=(1.19-.069*j)*i,l=h+.41+.26*beat-.045*j;
                    plume(u,v,c,s,front,h+.4,.59*i,front-.22,h+.39,.58*i,
                        front-.42,l,k-.05*i,front-.21,l,k,j%2==0?dark:wing);
                    plume(u,v,c,s,front-.01,h+.42,.64*i,front-.08,h+.42,.64*i,
                        front-.34,l+.02,k-.1*i,front-.28,l+.02,k-.1*i,j==0?gold:col(0x9675cd,200));
                }
            }
        }
        void plume(double u,double v,double c,double s,double a,double h1,double b,double d,double h2,double e,
                double f,double h3,double g,double j,double h4,double k,int tint){
            vertex(u+c*a-s*b,y+h1,v+s*a+c*b,tint);vertex(u+c*d-s*e,y+h2,v+s*d+c*e,tint);
            vertex(u+c*f-s*g,y+h3,v+s*f+c*g,tint);vertex(u+c*j-s*k,y+h4,v+s*j+c*k,tint);
        }
        @Override void spindle(double a,double b,double h,double size,boolean cut){
            Threads.draw(out,cue,time,a,b,y+h,size,cut);
        }
        @Override void silk(double u,double v,double x,double z,double height,boolean cut){
            Threads.cord(out,cue,time,u,v,x,z,y+height,cut);
        }
        void durationMark(){
            if(cue.action==Cue.PHASE)return;
            double ratio=1+time/cue.wind;
            if(time>0){
                if(!Convergence.school(cue))return;
                double clock=cue.resume+time;
                if(cue.action==Convergence.ROOT_SPEAR&&clock<=Convergence.SECOND)ratio=clock/Convergence.SECOND;
                else if(cue.action==Convergence.GLASS_SUN&&clock>=Convergence.LINK&&clock<=Convergence.NOON)
                    ratio=(clock-Convergence.LINK)/(Convergence.NOON-Convergence.LINK);
                else return;
            }
            double r=max(.56,cue.kind.width*.6);
            int color=col(0xfff8d7,242);
            for(int i=0;i<12;i++){
                double angle=TAU*i/12;
                double length=i<ratio*12?.32:.099;
                band(r*cos(angle),r*sin(angle),(r+length)*cos(angle),(r+length)*sin(angle),
                    .095,.042,i<ratio*12?color:col(0x372539,194));
            }
        }
    }
}
