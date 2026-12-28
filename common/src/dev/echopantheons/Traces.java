package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;

/** Client-only instances. Ticks publish a stable array of immutable frames so
 * modern render submission can consume it after the world tick has finished. */
public final class Traces {
    public static final class Frame {
        public final Cue cue;
        public final int entity,start;
        final int serverStart;
        private final String raw;
        Frame(int entity,Cue cue,int start,String raw){this(entity,cue,start,raw,start);}
        Frame(int entity,Cue cue,int start,String raw,int serverStart){
            this.entity=entity;this.cue=cue;this.start=start;this.serverStart=serverStart;this.raw=raw;
        }
        int time(int now){
            int t=now-start-cue.wind;
            return t<0?t:t+cue.resume;
        }
    }
    private static final Frame[] EMPTY=new Frame[0];
    public static final Traces CLIENT=new Traces();
    private final Map<Integer,Frame> live=new HashMap<>();
    private volatile Frame[] visible=EMPTY;
    private final Ground.Survey ground=new Ground.Survey();
    private Object last;
    private boolean changed;
    public Frame watch(Object level,int entity,Roster.Kind k,int start,String raw){
        if(level!=last)reset(level);
        Frame old=live.get(entity);
        if(raw==null||raw.isEmpty()){if(old!=null){live.remove(entity);changed=true;}return null;}
        boolean same=old!=null&&old.serverStart==start&&old.cue.kind==k;
        if(same&&old.raw.equals(raw))return old;
        Cue c=Cue.decode(k,raw);
        if(c==null){if(old!=null){live.remove(entity);changed=true;}return null;}
        // Freeze the estimate for the entire attack. A changed target mark
        // must never rewind a combo, its pose, or the sound of the first hit.
        int origin=same?old.start:start-CombatClock.CLIENT.advance(level);
        Frame frame=new Frame(entity,c,origin,raw,start);
        live.put(entity,frame);changed=true;
        return frame;
    }
    private void reset(Object level){
        last=level;live.clear();changed=false;visible=EMPTY;ground.clear();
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
    /** Prefer the nearest battlefield under the camera, including if
     * the camera is high above a fight. A single immutable snapshot is
     * captured with the frame array for deferred submission. */
    Ground project(Ground.Source terrain,double px,double py,double pz){
        double best=Double.POSITIVE_INFINITY;
        Cue closest=null;
        for(Frame f:visible){
            Cue c=f.cue;
            double a=px-c.x,b=pz-c.z,y=py-c.floor,d=a*a+b*b+y*y*4;
            if(d<best&&abs(y)<=29&&a*a+b*b<=48*48){closest=c;best=d;}
        }
        if(closest==null){ground.clear();return null;}
        return ground.read(terrain,(int)floor(px),(int)round(closest.floor),(int)floor(pz));
    }
    Frame current(int id){return live.get(id);}
    Cue local(int id){
        Frame frame=current(id);
        return frame==null?null:frame.cue;
    }
    public Frame[] view(){return visible;}
    static void draw(Frame[] seen,Ground ground,Glyphs.Sink out,double x,double y,double z,double tick){
        Ground.Paint paint=Ground.Paint.start(ground,out);
        try{
            for(Frame f:seen){
                Cue c=f.cue;
                double dx=x-c.x,dz=z-c.z,d=dx*dx+dz*dz;
                if(abs(y-c.y)>28||d>68*68)continue;
                double time=(int)(long)tick-f.start-c.wind+(tick-floor(tick));
                if(time< -c.wind-10||time>=c.duration-c.resume+5)continue;
                boolean simple=d>30*30||seen.length>6&&(!c.kind.elite||d>14*14);
                drawCue(c,Math.max(-c.wind,time),out,paint,simple);
            }
        }finally{if(paint!=null)paint.finish();}
    }
    static void drawCue(Cue cue,double time,Glyphs.Sink out){drawCue(cue,time,out,null,false);}
    private static void drawCue(Cue cue,double time,Glyphs.Sink out,Ground.Paint paint,boolean simple){
        // The resumed pattern has its own wind-up. Keep the struck
        // sectors dark and point to the first beat still to come.
        double local=cue.resume==0||time<0&&cue.move.shape.equals("rhythm")?time:cue.resume+max(0,time);
        Brush brush=new Brush(cue,time,out,paint==null?null:paint.forMove(cue,local),simple);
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
        final Ground.Paint paint;
        private final boolean steady,plain,contrast,tracking,field;
        private final Zones.Test safeTest;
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
            if(plain){cross(a,b,min(size*.6,.43),style);return;}
            int[] segments=EMBLEMS[symbol()];
            double u=cos(rotation)*size*.125,v=sin(rotation)*size*.125;
            for(int i=0;i<segments.length;i+=4){
                double x=a+segments[i]*u-segments[i+1]*v,z=b+segments[i]*v+segments[i+1]*u;
                double x2=a+segments[i+2]*u-segments[i+3]*v,z2=b+segments[i+2]*v+segments[i+3]*u;
                band(x,z,x2,z2,size*.21,.034,col(0x291733,226));
                band(x,z,x2,z2,size*.11,.041,ink(style));
            }
        }
        Brush(Cue c,double t,Glyphs.Sink sink,Ground.Paint paint,boolean simple){
            super(true);out=sink;cue=c;time=t;this.paint=paint;
            y=c.floor+.042;magic=c.magic();
            ClientPrefs prefs=ClientPrefs.LOCAL;
            plain=simple||prefs.simple();
            steady=prefs.steady();
            contrast=prefs.contrast();
            tracking=BossGauge.lock(c)<0&&t<BossGauge.lock(c);
            field=persistent(c);
            safeTest=field?new Zones.Test():null;
            fade=min(1,max(.02,1-(time-c.duration)/5));
        }
        private static boolean persistent(Cue c){
            if(c.duration<20||Solar.flash(c))return false;
            switch(c.move.shape){
                case "dusk":case "eclipse":case "half":case "haze":case "sun":
                case "rails":case "garden":case "noon":case "height":case "vortex":
                case "gaze":case "eddies":case "storm":case "wall":return true;
                default:return false;
            }
        }
        private int tone(int style){
            if(contrast){
                switch(style){
                    case SAFE:case HEAL:return 0x6ffff1;
                    case HAZARD:case IMPACT:case PATH:return magic?0xffdcff:0xfff46b;
                    case NEXT:return 0xa2e0ff;
                    default:break;
                }
            }
            switch(style){
                case SAFE:return 0x5fffe1;
                case HEAL:return 0xc3ff96;
                case GUIDE:return 0x97eaff;
                case SHIELD:return 0xffd766;
                case OBJECT:return 0x80eaff;
                case NEXT:return 0x93dfff;
                default:return !steady&&time>=0&&style==IMPACT?0xffffe7:magic?0xff7ac9:0xffad43;
            }
        }
        int col(int rgb,double alpha){return (min(255,max(0,(int)(alpha*fade)))<<24)|(rgb&0xffffff);}
        int ink(int style){
            int fade=style==PATH?150:style==NEXT?137:244;
            return col(tone(style),contrast?(fade>200?255:206):fade);
        }
        int fill(int style){
            int rgb=style==HAZARD||style==IMPACT?magic?0xd33cd7:0xff502c:tone(style);
            double pulse=steady?0:10*sin(time*.45);
            double alpha=style==PATH?19:style==NEXT?11:style==SAFE?61:time<0?38+pulse:steady?47:66;
            if(contrast)alpha+=style==PATH||style==NEXT?13:24;
            return col(rgb,alpha);
        }
        void vertex(double a,double h,double b,int color){out.put(cue.wx(a,b),h,cue.wz(a,b),color);}
        void face(double a,double b,double c,double d,double e,double f,double g,double h,int color){
            if(paint!=null){
                paint.quad(cue.wx(a,b),cue.wz(a,b),cue.wx(c,d),cue.wz(c,d),
                    cue.wx(e,f),cue.wz(e,f),cue.wx(g,h),cue.wz(g,h),y,color);
            }else{
                vertex(a,y,b,color);vertex(c,y,d,color);vertex(e,y,f,color);vertex(g,y,h,color);
            }
        }
        void band(double a,double b,double c,double d,double width,double off,int color){
            if(paint==null)Glyphs.band(out,cue.wx(a,b),y+off,cue.wz(a,b),cue.wx(c,d),cue.wz(c,d),width,color);
            else paint.line(cue.wx(a,b),y+off,cue.wz(a,b),cue.wx(c,d),cue.wz(c,d),width,color);
        }
        void edge(double a,double b,double c,double d,int style){
            boolean slim=style==PATH||style==NEXT;
            double key=contrast?(slim?.207:.295):slim?.133:.184;
            double line=(slim?.054:.082)*(contrast?1.54:1);
            int dark=col(contrast?0x0a0715:0x20182e,contrast?246:slim?120:212);
            if(tracking&&style==HAZARD){
                // Even a single long side of a lunge has alternating gaps.
                // For short chords the arc loop supplies the gaps itself.
                int count=max(1,(int)round(hypot(c-a,d-b)/.89));
                for(int i=0;i<count;i++){
                    double t=i/(double)count,u=(i+.64)/count;
                    double x=a+(c-a)*t,z=b+(d-b)*t,v=a+(c-a)*u,w=b+(d-b)*u;
                    band(x,z,v,w,key,.012,dark);
                    band(x,z,v,w,line,.023,ink(style));
                }
                return;
            }
            band(a,b,c,d,key,.012,dark);
            band(a,b,c,d,line,.023,ink(style));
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
            int steps=plain?24:48;
            for(int i=0;i<=steps;i++){
                double u=i*length/steps,v=Slavic.width(u,dir);
                double slope=Slavic.slope(u,dir),w=radius/sqrt(1+slope*slope);
                double a=u-slope*w,b=v+w,c=u+slope*w,d=v-w;
                if(i==0)cap(u,v,atan(slope)+PI,radius,style);
                if(i>0){
                    face(x,z,m,n,c,d,a,b,fill(style));
                    edge(x,z,a,b,style);edge(m,n,c,d,style);
                }
                if(i%(steps/6)==steps/12){
                    double j=.46*w,k=j*slope;
                    band(u-j+k,v-k-j,u,v,.09,.024,ink(style));
                    band(u-j-k,v-k+j,u,v,.09,.024,ink(style));
                }
                if(i==steps)cap(u,v,atan(slope),radius,style);
                x=a;z=b;m=c;n=d;
            }
        }
        private void cap(double a,double b,double theta,double r,int style){
            double x=a+r*sin(theta),z=b-r*cos(theta);
            int steps=plain?6:12;
            for(int i=1;i<=steps;i++){
                double q=theta+(i/(double)steps-.5)*PI,u=a+r*cos(q),v=b+r*sin(q);
                edge(x,z,u,v,style);
                face(a,b,x,z,u,v,a,b,fill(style));
                x=u;z=v;
            }
        }
        /** Short diagonal lattice marks, clipped to the actual zone and
         * omitted in the safe corridors and shelters. A repeat hazard has
         * crossed lines, a single attack only receives slashes on request. */
        private void hatch(double a,double b,boolean grid){
            if(grid){
                int inside=safeTest.sample(cue,max(0,time),cue.wx(a,b),cue.wz(a,b));
                if(inside!=HAZARD&&inside!=IMPACT)return;
            }
            double d=grid?.27:.21;
            int color=col(magic?0xffdaff:0xfff1a7,contrast?201:126);
            for(int i=1;i>=(grid?-1:1);i-=2){
                if(contrast)band(a-d,b-i*d,a+d,b+i*d,.122,.009,col(0x180e2f,193));
                band(a-d,b-i*d,a+d,b+i*d,contrast?.06:.052,.018,color);
            }
        }
        private void grid(double a,double b,double dx,double dz,double length,double r){
            double step=plain?2.45:1.75;
            int n=(int)max(1,floor(length/step)),m=(int)max(1,floor(r*2/step));
            for(int i=0;i<n;i++)for(int j=0;j<m;j++){
                double u=(i+.5)*length/n,v=(j+.5)*r*2/m-r;
                hatch(a+u*dx-v*dz,b+u*dz+v*dx,field);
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
            if((field||contrast)&&style==HAZARD&&r>=.51&&d>=1.5)
                grid(a,b,dx,dz,d,r);
            if(d<1.6||style==PATH||style==NEXT)return;
            if(style==HEAL||style==SAFE)cross((a+x)*.5,(b+z)*.5,.4,style);
            else if(!(field&&style==HAZARD))for(double s=1.1;s<d-.12;s+=plain?4.7:2.6){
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
            if(plain)n=max(6,(n*3+4)/5);
            if(tracking&&style==HAZARD)n=max(8,(int)ceil(half*2*outer/.88));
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
            if((field||contrast)&&style==HAZARD&&outer-inner>=.93&&outer>=1.1){
                double cell=plain?2.5:1.85;
                int rows=max(1,(int)floor((outer-inner)/cell));
                for(int i=0;i<rows;i++){
                    double r=inner+(outer-inner)*(i+.5)/rows;
                    int cols=max(1,(int)floor(2*half*r/cell));
                    for(int j=0;j<cols;j++){
                        double t=angle+half*((j+.5)*2/cols-1);
                        hatch(a+r*cos(t),b+r*sin(t),field);
                    }
                }
            }
            if(inner<.001&&half>=PI-.001&&style!=PATH&&style!=NEXT){
                if(outer>1.3&&outer<5&&cue.kind.elite&&style==HAZARD){
                    double interval=PI/6;
                    if(!plain&&!tracking)for(int i=0;i<12;i++){
                        double m=interval*i+(steady?0:time*.018),r=outer-.36;
                        band(a+r*cos(m),b+r*sin(m),a+r*cos(m+.36),b+r*sin(m+.36),.065,.024,ink);
                    }
                    double scale=min(.89,outer*.46);
                    stamp(a,b,scale,0,style);
                }else cross(a,b,min(.4,outer*.31),style);
            }
            if(inner<.01&&outer>=5&&cue.kind.elite&&half>.35&&(!plain||style==SAFE)){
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
        // The rune rises above the marked double's cap. The four slopes of
        // each facet meet in a point, visible even at a glancing angle.
        private void facet(double u,double v,double height,double radius,int tint,int shade){
            for(int i=0;i<4;i++){
                double a=(i==0?1:i==2?-1:0)*radius,b=(i==1?1:i==3?-1:0)*radius;
                vertex(u+a,y+height,v+b,tint);
                vertex(u,y+height+radius*.42,v,shade);
                vertex(u-b,y+height,v+a,tint);
                vertex(u,y+height-radius*1.14,v,shade);
            }
        }
        @Override void countIn(double angle,double half,double remaining){
            int n=plain?6:12;
            int live=(int)ceil(n*remaining/Japan.INTERVAL);
            int outline=col(0x160e25,255);
            // The rails and shortening ticks point to the following sector
            // while the previous hit is still visible for its one live tick.
            for(int j=-1;j<=1;j+=2){
                double a=angle+half*j,u=cos(a),v=sin(a);
                band(.12*u,.12*v,11*u,11*v,.23,.038,outline);
                band(.12*u,.12*v,11*u,11*v,.11,.053,ink(HAZARD));
            }
            for(int i=0;i<n;i++){
                double step=2*half/n;
                double from=angle-half+step*(i+.1),to=from+step*.8;
                double r=9.95,x=r*cos(from),z=r*sin(from),u=r*cos(to),v=r*sin(to);
                band(x,z,u,v,.24,.036,outline);
                band(x,z,u,v,.14,.054,i<live?col(0xffedb5,255):col(0x604464,216));
            }
        }
        @Override void exchange(double u,double v,double r,double local){
            if(local<0){
                double h=3.38+(steady?0:.092*sin(local*.27));
                facet(u,v,h+.25,.45,col(0x16273d,254),col(0x132331,255));
                facet(u,v,h+.28,.385,col(0x4abde8,255),col(0xc3ffff,255));
                facet(u,v,h-.13,.31,col(0xdcffff,255),col(0x4bdfee,255));
                return;
            }
            // Only the old circle can hurt. Draw a fuse inside its true
            // boundary and keep the warning magenta until the last frame.
            if(local>=16)return;
            arc(0,0,r-.09,r,0,PI,HAZARD);
            double fuse=r-.23;
            int n=plain?8:16;
            int count=(int)ceil(n*(16-local)/16);
            for(int i=0;i<n;i++){
                double start=i*TAU/n-.5*PI,stop=start+.74*TAU/n;
                int color=i<count?col(0xffedb5,255):col(0x27142c,188);
                band(fuse*cos(start),fuse*sin(start),fuse*cos(stop),fuse*sin(stop),.122,.048,color);
            }
            if(!plain&&!steady){
                for(int i=0;i<6;i++){
                    double a=i*PI/3+local*.087,d=(1-local/16)*fuse;
                    orb(d*cos(a),d*sin(a),.21+.42*local/16,.09,HAZARD);
                }
            }
        }
        @Override void vertical(double a,double b,double r,double bottom,double top,int style){
            int n=plain?3:r>.25?8:4;
            int base=col(tone(style),steady?123:time<0?112:191),dim=col(tone(style),5);
            for(int i=0;i<n;i++){
                double theta=TAU*i/n,du=cos(theta)*r,dv=sin(theta)*r;
                double x=a+du,z=b+dv,w=r>.25?.09:.046;
                double u=x-w*sin(theta),v=z+w*cos(theta);
                vertex(x,y+bottom,z,base);vertex(u,y+bottom,v,base);
                vertex(u,y+top,v,dim);vertex(x,y+top,z,dim);
            }
        }
        @Override void orb(double a,double b,double h,double r,int style){
            int main=ink(style),light=steady?main:col(0xfffaf0,255);
            if(plain&&r<.2){
                vertex(a-r,y+h,b,main);vertex(a,y+h+1.4*r,b,light);
                vertex(a+r,y+h,b,main);vertex(a,y+h-1.4*r,b,light);
                vertex(a,y+h,b-r,main);vertex(a,y+h+1.4*r,b,light);
                vertex(a,y+h,b+r,main);vertex(a,y+h-1.4*r,b,light);
                return;
            }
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
            int steps=plain?8:18;
            for(int i=0;i<=steps;i++){
                double t=i*2./steps-1,alpha=angle+t*1.05,ds=.49*(1-t*t);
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
                    if(i%3==0&&!plain||i==steps/2)orb(k,m,l+.132,i==steps/2?.144:.064,live?SHIELD:GUIDE);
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
            if(cue.action==Cue.PHASE||Sequence.contact(cue)<0)return;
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
