package dev.echopantheons;

import dev.echopantheons.RigView.Transform;
import java.util.Arrays;
import static java.lang.Math.*;

/**
 * An orthographic turntable for the book. This uses the real rig, the
 * selected texture pack and the current tick of the rehearsal. It needs no
 * entity, world, GL state changes or copy of the world's render targets.
 * The CPU cost and number of submitted texture updates are independent of FPS.
 */
final class Portrait {
    static final class Skin {
        final int width,height;
        final int[] argb;
        Skin(int w,int h,int[] pixels){
            if(w<=0||h<=0||pixels.length!=(long)w*h)throw new IllegalArgumentException("Invalid skin");
            width=w;height=h;argb=pixels;
        }
    }

    private final int size;
    final BookView.Picture picture;
    final Mesh mesh;
    private Skin skin;
    private final int[] background;
    private final float[] depth;
    private final float[] quad=new float[20];
    private final Box body=new Box(),all=new Box();
    private final RigView.Visitor painter=this::surface;
    private final RigView rig=new RigView();
    private final Transform jointView=new Transform();
    private final Transform origin=new Transform(0,0,0,0,0,0);
    private final RigView.Visitor framing=this::include;
    private Rehearsal record;
    private Rehearsal.Frame shown;
    private Mesh.Pose pose;
    private Transform view;
    private double angle,pitch;
    private boolean wide;
    private double cx,cy,scale;
    private Mesh.Pose measured;
    private int red,green,blue;

    Portrait(){this(null,null,true);}
    Portrait(Mesh mesh,Skin skin,boolean large){
        this.mesh=mesh;this.skin=skin;
        size=large?256:96;
        picture=new BookView.Picture(size);
        background=new int[size*size];
        depth=new float[size*size];
        for(int y=0;y<size;y++)for(int x=0;x<size;x++){
            double a=1-x*2./size,b=.91-y*2./size;
            int k=(int)(max(0,1-a*a-b*b)*27);
            background[x+y*size]=0xff122035+(k/2<<16)+(k<<8)+k;
        }
    }
    private static final class Box {
        double left,right,top,bottom,near,far;
        void reset(){
            left=top=near=Double.POSITIVE_INFINITY;
            right=bottom=far=Double.NEGATIVE_INFINITY;
        }
        void add(double x,double y,double z){
            left=min(left,x);right=max(right,x);
            top=min(top,y);bottom=max(bottom,y);
            near=min(near,z);far=max(far,z);
        }
    }
    // Exclude only pieces that actually leave the body. Masking vertices
    // by distance cuts through the sun, the scales and the tips of weapons.
    static boolean remote(Mesh mesh,Mesh.Pose measured,Mesh.Bone bone){
        if(measured==null)return false;
        for(Mesh.Bone b=bone;b!=null;b=b.parent){
            if(b==mesh.projectile&&measured.flight>0&&mesh.key.equals("thor"))return true;
            String name=b.name;
            if(name.equals("loosed")&&measured.strike>=0||name.equals("eagle")&&measured.eagle!=null||
                    name.equals("sun_ball")||name.startsWith("chip_")||
                    name.startsWith("wyrm_"))return true;
        }
        return false;
    }
    private void include(Mesh.Bone bone,Transform transform){
        boolean local=!remote(mesh,measured,bone);
        float[] p=bone.vertices;
        for(int k=0;k<p.length;k+=5){
            double x=p[k],y=p[k+1],z=p[k+2];
            double a=transform.x(x,y,z),b=transform.y(x,y,z),c=transform.z(x,y,z);
            all.add(a,b,c);
            if(local)body.add(a,b,c);
        }
    }
    private void measure(Rehearsal a){
        all.reset();body.reset();
        measured=null;
        rig.walk(mesh,new Mesh.Pose(a.kind,0,0,0,0),origin,framing);
        int n=a.frames.size();
        // Fixed framing across the take. Include both sides of the release
        // and endpoints even when the attack lasts only a single tick.
        Performance play=new Performance();
        for(int tick=0;tick<n;tick++){
            if(tick%(1+n/20)==0||tick>=a.wind-1&&tick<=a.wind+1||tick==n-1){
                measured=a.pose(tick,play);
                rig.walk(mesh,measured,origin,framing);
            }
        }
        record=a;measured=null;
    }
    private void camera(double yaw,double tilt,boolean full){
        angle=yaw;pitch=tilt;wide=full;
        view=new Transform(0,0,0,pitch,0,0).apply(new Transform(0,0,0,0,angle,0));
        Box b=wide?all:body;
        double x=(b.left+b.right)/2,y=(b.top+b.bottom)/2,z=(b.near+b.far)/2;
        double w=b.right-b.left,h=b.bottom-b.top,d=b.far-b.near;
        double[] m=view.m;
        double horizontal=w*abs(m[0])+h*abs(m[1])+d*abs(m[2]);
        double vertical=w*abs(m[4])+h*abs(m[5])+d*abs(m[6]);
        scale=.968*size/max(1,max(horizontal,vertical));
        cx=size*.5-view.x(x,y,z)*scale;cy=size*.5-view.y(x,y,z)*scale;
    }
    boolean render(Rehearsal a,int tick,double yaw,double tilt,boolean full){
        Rehearsal.Frame f=a.frames.get(tick);
        boolean fresh=record!=a;
        if(fresh)measure(a);
        boolean turn=fresh||angle!=yaw||pitch!=tilt||wide!=full;
        if(!turn&&shown==f)return !pose.hidden();
        if(turn)camera(yaw,tilt,full);
        if(shown!=f){
            shown=f;
            pose=a.pose(tick,new Performance());
        }
        clear();
        if(!pose.hidden())rig.walk(mesh,pose,view,painter);
        return !pose.hidden();
    }
    private void clear(){
        System.arraycopy(background,0,picture.pixels,0,background.length);
        Arrays.fill(depth,Float.POSITIVE_INFINITY);
        picture.revision++;
    }

    // One depth buffer and camera for the stand, all four pieces of
    // armour, the crown and the weapon. Use identical joints to fit and
    // paint the whole scene so hidden parts are occluded across layers.
    void layout(){
        record=null;measured=null;
        all.reset();body.reset();view=origin;
    }
    void begin(double yaw,double tilt,double zoom,double panX,double panY){
        camera(yaw,tilt,true);
        scale*=zoom;
        cx=(cx-size*.5)*zoom+size*(.5+panX);
        cy=(cy-size*.5)*zoom+size*(.5+panY);
        clear();
    }
    void model(Mesh model,Skin atlas,Mesh.Pose p){
        pose=p;skin=atlas;
        rig.walk(model,p,view,view==origin?framing:painter);
    }
    private final Transform handView=new Transform();
    void held(Mesh.Bone root,Skin atlas,Transform hand,Grip g){
        pose=null;skin=atlas;
        if(view==origin)rig.held(root,g,hand,framing);
        else rig.held(root,g,view.apply(hand,handView),painter);
    }
    void mounted(Mesh.Bone part,Skin atlas,Transform joint){
        if(view==origin)include(part,joint);
        else{pose=null;skin=atlas;surface(part,view.apply(joint,jointView));}
    }
    private void surface(Mesh.Bone bone,Transform t){
        float[] p=bone.vertices,normal=bone.normals;
        if(p.length==0)return;
        double[] m=t.m;
        double length=sqrt(m[0]*m[0]+m[1]*m[1]+m[2]*m[2]);
        if(length<.0001)return;
        int glow=bone.glowStart>=p.length?0:pose==null?14:pose.inlay(bone);
        for(int i=0,k=0;i<p.length;i+=20,k+=3){
            double a=normal[k],b=normal[k+1],c=normal[k+2];
            double nz=m[8]*a+m[9]*b+m[10]*c;
            if(nz>=-.00001)continue;
            double nx=(m[0]*a+m[1]*b+m[2]*c)/length;
            double ny=(m[4]*a+m[5]*b+m[6]*c)/length;
            nz/=length;
            double key=max(0,-nx*.47-ny*.73-nz*.49),fill=max(0,nx*.87-ny*.34+nz*.34);
            double rim=(1+nz)*(1+nz);rim=rim*rim*fill;
            double light=i<bone.glowStart?0:glow*.079;
            red=(int)(256*max(light,.64+key*.49+fill*.115+rim*.03));
            green=(int)(256*max(light,.66+key*.46+fill*.145+rim*.07));
            blue=(int)(256*max(light,.72+key*.39+fill*.16+rim*.11));
            for(int j=0;j<20;j+=5){
                int f=i+j;
                double x=p[f],y=p[f+1],z=p[f+2];
                quad[j]=(float)(cx+t.x(x,y,z)*scale);
                quad[j+1]=(float)(cy+t.y(x,y,z)*scale);
                quad[j+2]=(float)t.z(x,y,z);
                quad[j+3]=p[f+3]*skin.width;quad[j+4]=p[f+4]*skin.height;
            }
            triangle(5,10);triangle(10,15);
        }
    }

    private void triangle(int j,int k){
        float[] q=quad;
        float a=q[j]-q[0],b=q[j+1]-q[1],c=q[k]-q[0],d=q[k+1]-q[1];
        float det=a*d-b*c;
        if(abs(det)<.00001f)return;
        int left=max(0,(int)min(q[0],min(q[j],q[k])));
        int right=min(size-1,(int)max(q[0],max(q[j],q[k])));
        int top=max(0,(int)min(q[1],min(q[j+1],q[k+1])));
        int bottom=min(size-1,(int)max(q[1],max(q[j+1],q[k+1])));
        float du=d/det,dv=-b/det,eu=-c/det,ev=a/det;
        int[] pixels=picture.pixels;
        for(int y=top;y<=bottom;y++){
            float s=(y+.5f-q[1])*eu,v=(y+.5f-q[1])*ev;
            for(int x=left;x<=right;x++){
                float dx=x+.5f-q[0],u=s+du*dx,w=v+dv*dx,f=1-u-w;
                if(min(min(u,w),f)<-.00001f)continue;
                int at=y*size+x;
                float z=f*q[2]+u*q[j+2]+w*q[k+2];
                if(z>=depth[at])continue;
                int i=min(skin.width-1,max(0,(int)(f*q[3]+u*q[j+3]+w*q[k+3])));
                int h=min(skin.height-1,max(0,(int)(f*q[4]+u*q[j+4]+w*q[k+4])));
                int color=skin.argb[i+h*skin.width];
                if((color>>>24)<100)continue;
                depth[at]=z;
                pixels[at]=0xff000000|min(255,(color>>16&255)*red>>8)<<16|
                    min(255,(color>>8&255)*green>>8)<<8|min(255,(color&255)*blue>>8);
            }
        }
    }
}
