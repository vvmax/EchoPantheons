package dev.echopantheons;

import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

/** CPU review of the production UVs, rig, animation keys and silhouette. */
public final class FrameStudy {
    static final class Transform {
        final double[] m;
        Transform(double x,double y,double z,double pitch,double yaw,double roll){
            double a=cos(toRadians(pitch)),b=sin(toRadians(pitch)),c=cos(toRadians(yaw)),d=sin(toRadians(yaw));
            double e=cos(toRadians(roll)),f=sin(toRadians(roll));
            m=new double[]{c*e,b*d*e-a*f,a*d*e+b*f,x,c*f,b*d*f+a*e,a*d*f-b*e,y,-d,b*c,a*c,z};
        }
        Transform(double[] v){m=v;}
        Transform apply(Transform child){
            double[] v=new double[12];
            for(int i=0;i<12;i+=4)for(int j=0;j<4;j++)
                v[i+j]=m[i]*child.m[j]+m[i+1]*child.m[j+4]+m[i+2]*child.m[j+8]+(j==3?m[i+3]:0);
            return new Transform(v);
        }
        double x(double x,double y,double z){return m[0]*x+m[1]*y+m[2]*z+m[3];}
        double y(double x,double y,double z){return m[4]*x+m[5]*y+m[6]*z+m[7];}
        double z(double x,double y,double z){return m[8]*x+m[9]*y+m[10]*z+m[11];}
    }
    final BufferedImage skin,out;
    final int w,h;
    final double[] depth;
    final ArrayList<double[]> triangles=new ArrayList<>();
    final Mesh.Pose pose;
    double focusX=Double.NaN,focusY;
    double width,height;
    double left=1e6,right=-1e6,top=1e6,bottom=-1e6;
    FrameStudy(String key,int w,int h,double yaw,double pitch,int action,float frame,float age,float speed) throws Exception {
        this.w=w;this.h=h;
        Roster.Kind kind=Roster.ALL.get(key);
        Mesh mesh=new Mesh(kind);
        try(InputStream asset=Roster.resource("textures/entity/"+key+".png")){skin=ImageIO.read(asset);}
        out=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        depth=new double[w*h];
        Arrays.fill(depth,Double.POSITIVE_INFINITY);
        pose=age<0?null:new Mesh.Pose(kind,age,speed,action,frame).with(Integer.getInteger("echo.mode",0));
        if(pose!=null&&action>=Performance.DEFEAT){
            pose.frame=MotionBook.sample(key,action,0,frame);
            if(action==Performance.DEFEAT)pose.fallen=frame;
            if(pose.frame==null)throw new IllegalArgumentException(key+" missing clip "+action+" at "+frame);
        }
        Transform view=new Transform(0,0,0,pitch,0,0).apply(new Transform(0,0,0,0,yaw,0));
        walk(mesh,pose,view,this::surface);
        paint(key,mesh.scale);
    }
    private void paint(String key,double size){
        double scale=min((w-6)/(right-left),(h-6)/(bottom-top));
        double x=w*.5-(right+left)*.5*scale,y=h*.5-(bottom+top)*.5*scale;
        if(!Double.isFinite(scale)||scale<=0||triangles.isEmpty())throw new IllegalStateException(key);
        width=(right-left)*size;height=(bottom-top)*size;
        if(!Double.isFinite(focusX)){focusX=(left+right)*.5;focusY=(top+bottom)*.5;}
        focusX=x+focusX*scale;focusY=y+focusY*scale;
        for(double[] t:triangles)raster(t,x,y,scale);
    }
    // The same cuboids and UV winding as ShrineRenderer. Icons are drawn
    // locally from the game assets, without a second set of illustrations.
    private static final int[][] CORNERS={{6,4,5,7},{3,1,0,2},{7,5,1,3},{2,0,4,6},{2,6,7,3},{4,0,1,5}};
    private static final int[][] NORMAL={{0,0,-1},{0,0,1},{1,0,0},{-1,0,0},{0,-1,0},{0,1,0}};
    FrameStudy(String key,int state)throws IOException{
        w=h=96;
        out=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        depth=new double[w*h];
        Arrays.fill(depth,Double.POSITIVE_INFINITY);
        pose=null;
        List<Furnishing> parts=Furnishing.parts(key,state);
        skin=new BufferedImage(32,32*parts.size(),BufferedImage.TYPE_INT_ARGB);
        Transform view=new Transform(0,0,0,24,0,0).apply(new Transform(0,0,0,0,152,0));
        java.awt.Graphics2D draw=skin.createGraphics();
        int y=0;
        try{
            for(Furnishing p:parts){
                BufferedImage tile;
                try(InputStream asset=Roster.resource("textures/block/"+p.texture+".png")){tile=ImageIO.read(asset);}
                if(tile.getWidth()>32||tile.getHeight()>32)throw new IOException(p.texture);
                draw.drawImage(tile,0,y,null);
                for(int face=0;face<6;face++)if((p.faces&(1<<face))!=0){
                    int[] n=NORMAL[face];
                    double nx=view.x(n[0],n[1],n[2]),ny=view.y(n[0],n[1],n[2]),nz=view.z(n[0],n[1],n[2]);
                    if(nz>0)continue;
                    double[] a=new double[21];
                    a[20]=light(nx,ny,nz);
                    for(int i=0;i<4;i++){
                        int c=CORNERS[face][i],at=5*i;
                        double x=(c&1)==0?p.x:p.u, h=(c&2)==0?-p.y:-p.v, z=(c&4)==0?-p.z:-p.w;
                        a[at]=view.x(x,h,z);
                        a[at+1]=view.y(x,h,z);
                        a[at+2]=view.z(x,h,z);
                        a[at+3]=i<2?.015625:tile.getWidth()-.015625;
                        a[at+4]=y+(i==0||i==3?.015625:tile.getHeight()-.015625);
                        left=min(left,a[at]);right=max(right,a[at]);
                        top=min(top,a[at+1]);bottom=max(bottom,a[at+1]);
                    }
                    triangles.add(a);
                }
                y+=32;
            }
        }finally{draw.dispose();}
        paint(key,1);
    }
    private static double light(double nx,double ny,double nz){
        return .68+.41*max(0,-nx*.47-ny*.73-nz*.49)+.11*max(0,nx*.9-ny*.35+nz*.3);
    }
    /** One traversal for contact sheets and the offline turntable, including
     * symbols with animated scale and the hammer/trident during flight. */
    interface Visitor { void visit(Mesh.Bone part,Transform world); }
    static void walk(Mesh mesh,Mesh.Pose pose,Transform view,Visitor visitor){
        for(Mesh.Bone root:mesh.roots)gather(root,view,mesh,pose,visitor);
        if(pose!=null&&pose.flight>0&&mesh.projectile!=null){
            Transform spin=new Transform(pose.flightX/mesh.scale,24-pose.flightY/mesh.scale,-pose.flight/mesh.scale,
                pose.spin,0,0);
            Transform center=new Transform(0,mesh.key.equals("thor")?-8.34:0,0,0,0,0);
            visitor.visit(mesh.projectile,view.apply(spin).apply(center));
        }
    }
    private static void gather(Mesh.Bone b,Transform parent,Mesh mesh,Mesh.Pose pose,Visitor visitor){
        if(!b.visible(pose))return;
        if(pose!=null&&pose.flight>0&&b==mesh.projectile)return;
        Transform shift=new Transform(b.lateral(pose),b.height(pose),b.depth(pose),pose==null?b.pitch:b.pitch(pose),
            pose==null?b.yaw:b.yaw(pose),pose==null?b.roll:b.roll(pose));
        if(pose!=null)for(int i=0;i<12;i++)if(i%4!=3)shift.m[i]*=b.size(pose);
        Transform world=parent.apply(shift);
        for(Mesh.Bone child:b.children)gather(child,world,mesh,pose,visitor);
        visitor.visit(b,world);
    }
    void surface(Mesh.Bone b,Transform world){
        if(b.name.equals("head")||b.name.equals("bird_gaze")){
            focusX=world.m[3];focusY=world.m[7]-3.2;
        }
        float[] p=b.vertices,n=b.normals;
        for(int i=0;i<p.length;i+=20){
            int k=i/20*3;
            double nx=world.x(n[k],n[k+1],n[k+2])-world.m[3];
            double ny=world.y(n[k],n[k+1],n[k+2])-world.m[7];
            double nz=world.z(n[k],n[k+1],n[k+2])-world.m[11];
            if(nz>.0001)continue;
            double light=light(nx,ny,nz);
            double[] a=new double[21];a[20]=light;
            for(int j=0;j<20;j+=5){
                int f=i+j;
                a[j]=world.x(p[f],p[f+1],p[f+2]);
                a[j+1]=world.y(p[f],p[f+1],p[f+2]);
                a[j+2]=world.z(p[f],p[f+1],p[f+2]);
                a[j+3]=p[f+3]*skin.getWidth();a[j+4]=p[f+4]*skin.getHeight();
                left=min(left,a[j]);right=max(right,a[j]);
                top=min(top,a[j+1]);bottom=max(bottom,a[j+1]);
            }
            triangles.add(a);
        }
    }
    void raster(double[] t,double dx,double dy,double scale){
        for(int i=0;i<20;i+=5){t[i]=t[i]*scale+dx;t[i+1]=t[i+1]*scale+dy;}
        for(int j=5;j<=10;j+=5){
            int k=j+5;
            double a=t[j]-t[0],b=t[j+1]-t[1],c=t[k]-t[0],d=t[k+1]-t[1];
            double det=a*d-b*c;
            if(abs(det)<1e-8)continue;
            int x0=max(0,(int)min(t[0],min(t[j],t[k]))),x1=min(w-1,(int)max(t[0],max(t[j],t[k])));
            int y0=max(0,(int)min(t[1],min(t[j+1],t[k+1]))),y1=min(h-1,(int)max(t[1],max(t[j+1],t[k+1])));
            for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){
                double px=x+.5-t[0],py=y+.5-t[1];
                double u=(px*d-py*c)/det,v=(py*a-px*b)/det,s=1-u-v;
                if(min(min(u,v),s)<-.000001)continue;
                double z=s*t[2]+u*t[j+2]+v*t[k+2];
                if(z>=depth[y*w+x])continue;
                int col=skin.getRGB((int)(s*t[3]+u*t[j+3]+v*t[k+3]),(int)(s*t[4]+u*t[j+4]+v*t[k+4]));
                if((col>>>24)<100)continue;
                depth[y*w+x]=z;
                int rgb=0xff000000;
                for(int bit=0;bit<=16;bit+=8)rgb|=min(255,(int)(((col>>bit)&255)*t[20]))<<bit;
                out.setRGB(x,y,rgb);
            }
        }
    }
    public static void main(String[] args)throws Exception{
        if(args.length>0&&args[0].equals("--gestures")){
            for(Roster.Kind k:Roster.ALL.values()){
                for(int slot:new int[]{Cue.MELEE,Cue.KNIFE,Performance.HELLO,Performance.ACCEPT,Performance.GUIDE,Performance.DEFEAT}){
                    MotionBook.Take clip=MotionBook.take(k.id,slot);
                    if(clip==null)continue;
                    Roster.Move hit=slot<Performance.DEFEAT?Cue.resolve(k,slot,1):null;
                    System.out.printf(Locale.ROOT,"%s\t%d\t%d\t%s%n",
                        k.id,slot,hit==null?0:hit.wind,hit==null?"-":hit.name);
                }
            }
            return;
        }
        BufferedReader reader=new BufferedReader(new InputStreamReader(System.in,"UTF-8"));
        for(String row;(row=reader.readLine())!=null;){
            String[] p=row.trim().split(" ",10);
            if(p.length<10)continue;
            FrameStudy s=new FrameStudy(p[0],Integer.parseInt(p[1]),Integer.parseInt(p[2]),Double.parseDouble(p[3]),
                Double.parseDouble(p[4]),Integer.parseInt(p[5]),Float.parseFloat(p[6]),Float.parseFloat(p[7]),Float.parseFloat(p[8]));
            ImageIO.write(s.out,"png",new File(p[9]));
            if(args.length>0&&args[0].equals("--measure"))
                System.out.printf(Locale.ROOT,"%.4f %.4f %.1f %.1f%n",s.width,s.height,s.focusX,s.focusY);
        }
    }
}
