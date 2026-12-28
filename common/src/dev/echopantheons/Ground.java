package dev.echopantheons;

import java.util.Arrays;
import static java.lang.Math.*;

/** Local projection for floor paint. Read the world only on the client tick.
 * A single rolling window serves every caster, including late arrivals.
 * No voxel shapes, client worlds or mutable block positions reach drawing. */
final class Ground {
    interface Source {
        /** Surface height of the four quadrants of a block, 0 if empty.
         * Order is west north, east north, west south, east south. */
        int tops(int x,int y,int z);
    }
    static final int UNKNOWN=-1;
    private static int height(double h){return max(0,min(64,(int)round(h*32)));}
    static int solid(double h){return height(h)*0x01010101;}
    static int steps(double a,double b,double c,double d){
        return height(a)|(height(b)<<8)|(height(c)<<16)|(height(d)<<24);
    }
    static final int FULL=0x20202020;
    static int turn(int rise,int other,boolean outer){
        // A straight stair uses 0x10 and 0x20 per quadrant. Only
        // combine the high bits, then restore 0x10 wherever empty.
        int high=(outer?rise&other:rise|other)&FULL;
        return high|((FULL^high)>>>1);
    }
    static final int R=12,WIDTH=R*2+1,BUDGET=192;
    private static final int MASK=31;
    private static int index(int x,int z){return ((z&MASK)<<5)|(x&MASK);}
    private static final int[] DX=new int[WIDTH*WIDTH],DZ=new int[WIDTH*WIDTH];
    static {
        int n=0;
        for(int r=0;r<=R;r++)for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++)
            if(max(abs(x),abs(z))==r){DX[n]=x;DZ[n]=z;n++;}
    }

    /** Packed signed offsets in 1/32 block steps. A wall stays opaque to
     * the depth test, and a suspended ceiling is never treated as a floor. */
    private static int column(Source b,int x,int y,int z){
        int at=b.tops(x,y,z);
        if(at==UNKNOWN)return 0;
        if(at!=0){
            int above=b.tops(x,y+1,z);
            if(above==0||above==UNKNOWN)return at;
            if(b.tops(x,y+2,z)!=0)return 0;
            if(above==FULL&&at==FULL)return solid(2);
            return combine(at,above,32);
        }
        int lower=b.tops(x,y-1,z);
        if(lower==FULL||lower==UNKNOWN)return 0;
        if(lower!=0)return combine(0,lower,-32);
        int next=b.tops(x,y-2,z);
        if(next==FULL)return 0xe0e0e0e0; // signed -32 in each quadrant
        if(next!=0&&next!=UNKNOWN)return combine(0,next,-64);
        int deep=b.tops(x,y-3,z);
        return deep==UNKNOWN?0:combine(0,deep,-96);
    }
    private static int combine(int low,int high,int shift){
        int value=0;
        for(int s=0;s<32;s+=8){
            int top=(high>>>s)&255;
            value|=((top>0?min(64,top+shift):low>>>s)&255)<<s;
        }
        return value;
    }

    static final class Survey {
        private final int[] offsets=new int[1024],due=new int[1024];
        private int x,y,z,tick;
        private Ground published;
        void clear(){
            if(tick>0){Arrays.fill(due,0);tick=0;published=null;}
        }
        Ground read(Source b,int cx,int cy,int cz){
            boolean reset=tick==0||cy!=y||abs(cx-x)>=WIDTH||abs(cz-z)>=WIDTH;
            boolean changed=reset||cx!=x||cz!=z;
            if(reset)Arrays.fill(due,0);
            if(++tick==Integer.MAX_VALUE){Arrays.fill(due,0);tick=1;}
            int count=0;
            for(int i=0;i<DX.length;i++){
                int u=cx+DX[i],v=cz+DZ[i],p=index(u,v);
                if(reset||abs(u-x)>R||abs(v-z)>R){due[p]=0;offsets[p]=0;}
                if(due[p]>tick||count>=BUDGET)continue;
                int top=column(b,u,cy,v);
                if(top!=offsets[p]){offsets[p]=top;changed=true;}
                due[p]=tick+8;
                count++;
            }
            x=cx;y=cy;z=cz;
            if(changed){
                boolean flat=true;
                for(int i=0;i<DX.length&&flat;i++)flat=offsets[index(x+DX[i],z+DZ[i])]==0;
                published=new Ground(cx,cy,cz,flat?null:offsets.clone());
            }
            return published;
        }
    }

    final int x,y,z;
    private final int[] offsets;
    private Ground(int x,int y,int z,int[] offsets){
        this.x=x;this.y=y;this.z=z;this.offsets=offsets;
    }
    boolean needed(Cue c){return abs(c.floor-y)<=2.01&&(offsets!=null||abs(c.floor-y)>.001);}

    // Rendering works in half-block cells, so a staircase can be split
    // without tilting or expanding a strip even in a diagonal approach.
    double surface(int i,int j,double floor){
        int u=i>>1,v=j>>1;
        if(abs(u-x)>R||abs(v-z)>R)return floor;
        if(offsets==null)return y;
        int word=offsets[index(u,v)];
        int shift=((i&1)<<3)|((j&1)<<4);
        double h=y+(byte)(word>>>shift)/32.;
        return abs(h-floor)>2.01?floor:h;
    }

    /** One scratch buffer per drawing thread. Clip convex quads only at
     * actual height changes. Adjacent polygons share their cut and
     * a translucent strip across the vertical part of the step. */
    static final class Paint {
        private static final int SIDE=2*WIDTH;
        private static final ThreadLocal<Paint> LOCAL=ThreadLocal.withInitial(Paint::new);
        private final double[][] coords=new double[22][48];
        private Ground land;
        private Glyphs.Sink out;
        private Cue cue;
        private double time,base;
        private int splits,tint,risers;
        static Paint start(Ground land,Glyphs.Sink out){
            if(land==null)return null;
            Paint p=LOCAL.get();
            p.land=land;p.out=out;p.splits=0;p.risers=0;
            return p;
        }
        Paint forMove(Cue c,double at){
            cue=c;time=at;
            return land.needed(c)?this:null;
        }
        void finish(){land=null;out=null;cue=null;}
        void line(double x,double y,double z,double u,double v,double width,int color){
            double dx=u-x,dz=v-z,scale=width*.5/max(.0001,sqrt(dx*dx+dz*dz));
            dx*=scale;dz*=scale;
            quad(x+dz,z-dx,x-dz,z+dx,u-dz,v+dx,u+dz,v-dx,y,color);
        }
        void quad(double x,double z,double a,double b,double u,double v,double m,double n,double h,int color){
            double[] p=coords[0];
            p[0]=x;p[1]=z;p[2]=a;p[3]=b;p[4]=u;p[5]=v;p[6]=m;p[7]=n;
            base=h;tint=color;
            slice(0,8);
        }
        private void draw(double[] p,int n,double h){
            double y=base;
            if(!cue.above(h,time))y+=h-cue.floor;
            // Triangles use a repeated last vertex in the quad buffer.
            for(int i=2;i<n-2;i+=4){
                int j=min(n-2,i+4);
                out.put(p[0],y,p[1],tint);
                out.put(p[i],y,p[i+1],tint);
                out.put(p[i+2],y,p[i+3],tint);
                out.put(p[j],y,p[j+1],tint);
            }
        }
        private void slice(int depth,int n){
            if(n<6)return;
            double[] p=coords[depth];
            if(splits>=3072){draw(p,n,cue.floor);return;}
            double left=p[0],right=left,near=p[1],far=near;
            for(int i=2;i<n;i+=2){
                left=min(left,p[i]);right=max(right,p[i]);
                near=min(near,p[i+1]);far=max(far,p[i+1]);
            }
            if(right-left<1e-8||far-near<1e-8)return;
            int x0=2*(land.x-R),z0=2*(land.z-R);
            int i0=max(x0-1,(int)floor(left*2)),i1=min(x0+SIDE,(int)ceil(right*2)-1);
            int j0=max(z0-1,(int)floor(near*2)),j1=min(z0+SIDE,(int)ceil(far*2)-1);
            if(i1<i0||j1<j0){draw(p,n,cue.floor);return;}
            // Prefer a real boundary through the middle of the rectangle.
            // A long straight stair then costs one strip per tread.
            double h=land.surface(i0,j0,cue.floor);
            int axis=-1,split=0,best=0;
            int mid=(j0+j1)>>1;
            for(int j=j0;j<=j1;j++){
                double prev=land.surface(i0,j,cue.floor);
                if(j>j0&&prev!=land.surface(i0,j-1,cue.floor)){
                    int score=min(j-j0,j1-j+1);
                    if(score>best){axis=1;split=j;best=score;}
                }
                for(int i=i0+1;i<=i1;i++){
                    double value=land.surface(i,j,cue.floor);
                    if(value==prev)continue;
                    int score=min(i-i0,i1-i+1);
                    if(score>best){axis=0;split=i;best=score;}
                    prev=value;
                }
                if(best>0&&j>=mid&&best>=max(i1-i0,j1-j0)*.33)break;
            }
            if(axis<0){draw(p,n,h);return;}
            // Keep paint work bounded even on a checkerboard of
            // alternating stairs. Never discard an unsplit warning.
            if(depth>=coords.length-1){draw(p,n,cue.floor);return;}
            splits++;
            cut(p,n,depth+1,axis,split*.5,-1);
            cut(p,n,depth+1,axis,split*.5,1);
        }
        private void join(int axis,double cut,double from,double to){
            int k=(int)(cut*2);
            int start=2*((axis==0?land.x:land.z)-R);
            if(k<=start||k>=start+SIDE)return;
            int edge=2*((axis==0?land.z:land.x)-R);
            double end=min(to,(edge+SIDE)*.5);
            for(double u=max(from,edge*.5);u<end-1e-8&&risers<1152;){
                int j=(int)floor(u*2);
                double l=axis==0?land.surface(k-1,j,cue.floor):land.surface(j,k-1,cue.floor);
                double r=axis==0?land.surface(k,j,cue.floor):land.surface(j,k,cue.floor);
                double v=min(end,(j+1)*.5);
                while(v<end-1e-8){
                    j++;
                    if(l!=(axis==0?land.surface(k-1,j,cue.floor):land.surface(j,k-1,cue.floor))
                            ||r!=(axis==0?land.surface(k,j,cue.floor):land.surface(j,k,cue.floor)))break;
                    v=min(end,(j+1)*.5);
                }
                if(abs(l-r)<=1.01&&abs(l-r)>.055&&!cue.above(max(l,r),time)){
                    double off=base-cue.floor,bottom=min(l,r)+off,top=max(l,r)+off;
                    double d=cut+copySign(off*.26,l-r);
                    double a=axis==0?d:u,b=axis==0?u:d,c=axis==0?d:v,e=axis==0?v:d;
                    out.put(a,bottom,b,tint);out.put(c,bottom,e,tint);
                    out.put(c,top,e,tint);out.put(a,top,b,tint);
                    risers++;
                }
                u=v;
            }
        }
        private void cut(double[] in,int n,int level,int axis,double cut,int sign){
            double[] dest=coords[level];
            int len=0;
            int last=n-2;
            double before=(in[last+axis]-cut)*sign;
            for(int i=0;i<n;i+=2){
                double after=(in[i+axis]-cut)*sign;
                if(after*before<0){
                    double amount=before/(before-after);
                    dest[len+axis]=cut;
                    dest[len+1-axis]=in[last+1-axis]+amount*(in[i+1-axis]-in[last+1-axis]);
                    len+=2;
                }
                if(after>=0){dest[len++]=in[i];dest[len++]=in[i+1];}
                before=after;last=i;
            }
            if(sign<0&&len>=6&&risers<1152){
                double from=Double.POSITIVE_INFINITY,to=Double.NEGATIVE_INFINITY;
                for(int i=0;i<len;i+=2)if(dest[i+axis]==cut){
                    from=min(from,dest[i+1-axis]);to=max(to,dest[i+1-axis]);
                }
                if(to>from)join(axis,cut,from,to);
            }
            slice(level,len);
        }
    }
}
