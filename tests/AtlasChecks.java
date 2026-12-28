package dev.echopantheons;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.BitSet;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;

/** Check the packaged textures against the coordinates the renderers actually read. */
public final class AtlasChecks {
    private int models,faces,tiles,pixels;

    private static boolean side(int n){
        return n>=64&&n<=512&&(n&(n-1))==0;
    }

    private static void triangle(float[] v,int i,int j,int k,String id){
        double ax=v[j]-v[i],ay=v[j+1]-v[i+1],az=v[j+2]-v[i+2];
        double bx=v[k]-v[i],by=v[k+1]-v[i+1],bz=v[k+2]-v[i+2];
        double x=ay*bz-az*by,y=az*bx-ax*bz,z=ax*by-ay*bx;
        if(!(x*x+y*y+z*z>=1e-12))throw new AssertionError(id+" collapsed triangle");
    }

    private static double radius(float[] v,int i){
        return Math.sqrt(v[i]*v[i]+v[i+1]*v[i+1]+v[i+2]*v[i+2])*26/31;
    }

    private static boolean same(float[] v,int a,int b){
        return v[a]==v[b]&&v[a+1]==v[b+1]&&v[a+2]==v[b+2];
    }

    // Every rim must share a reversed edge with its stone, then sink
    // through the chord between the underlying plates. A detached top
    // looks correct from above but floats in profile as the orb rolls.
    private static void settings(Mesh.Bone ball){
        float[] v=ball.vertices;
        int stones=0;
        for(int i=0;i<v.length;i+=20){
            double base=radius(v,i)>19?18.92:18.41;
            if(Math.abs(radius(v,i)-base-.46)>.005||Math.abs(radius(v,i+5)-base-.48)>.005||
                Math.abs(radius(v,i+10)-base-.46)>.005||Math.abs(radius(v,i+15)-base-.48)>.005)continue;
            stones++;
            for(int n=0;n<4;n++){
                int a=i+n*5,b=i+((n+1)%4)*5,matches=0;
                for(int j=0;j<v.length;j+=20){
                    if(!same(v,j,b)||!same(v,j+5,a))continue;
                    if(radius(v,j+10)>base-1||radius(v,j+15)>base-1)
                        throw new AssertionError("Shallow sun ball setting");
                    matches++;
                }
                if(matches!=1)throw new AssertionError("Open sun ball setting at "+i/20+" edge "+n);
            }
        }
        if(stones!=40)throw new AssertionError("Sun ball stones "+stones);
    }

    // The scarab rolls a sphere with five raised hoops. The two sides of
    // each hoop face opposite directions, even where they meet at a seam.
    private static void hoops(Mesh.Bone ball){
        int[] edges={-59,-49,-31,-25,-7,7,25,31,49,59};
        int[] sides=new int[edges.length];
        for(int i=0;i<ball.vertices.length;i+=20){
            float[] v=ball.vertices;
            double near=Math.sqrt(v[i]*v[i]+v[i+1]*v[i+1]+v[i+2]*v[i+2]);
            double far=Math.sqrt(v[i+15]*v[i+15]+v[i+16]*v[i+16]+v[i+17]*v[i+17]);
            if(Math.abs(Math.abs(far-near)-.51*31/26)>.005)continue;
            double latitude=Math.toDegrees(Math.asin(v[i]/near));
            for(int j=0;j<edges.length;j++)if(Math.abs(latitude-edges[j])<.05){
                if(ball.normals[i/20*3]*(j%2==0?-1:1)<.45f)
                    throw new AssertionError("Inward face on sun ball at "+edges[j]);
                sides[j]++;
            }
        }
        for(int n:sides)if(n!=16)throw new AssertionError("Sun ball hoop missing a plate");
    }

    private void verify(Mesh m)throws Exception{
        BufferedImage atlas;
        try(InputStream png=Roster.resource("textures/entity/"+m.key+".png")){
            atlas=ImageIO.read(png);
        }
        if(atlas==null||!side(atlas.getWidth())||!side(atlas.getHeight()))
            throw new AssertionError(m.key+" atlas size");
        int width=atlas.getWidth(),height=atlas.getHeight();
        BitSet used=new BitSet(width*height);
        Set<Long> spans=new HashSet<>();
        for(Mesh.Bone b:m.bones){
            if(b.name.equals("sun_ball")){hoops(b);settings(b);}
            float[] v=b.vertices;
            for(int i=0;i<v.length;i+=20){
                String id=m.key+"/"+b.name+"#"+i/20;
                triangle(v,i,i+5,i+10,id);
                triangle(v,i,i+10,i+15,id);
                float left=width*v[i+3],top=height*v[i+4],right=width*v[i+13],bottom=height*v[i+14];
                int x=Math.round(left),y=Math.round(top),endX=Math.round(right),endY=Math.round(bottom);
                // One full texel of guard space plus an exact inset on all four sides.
                if(x<1||y<1||endX>=width||endY>=height||x>=endX||y>=endY||
                    left-x!=.03125f||top-y!=.03125f||endX-right!=.03125f||endY-bottom!=.03125f||
                    left!=width*v[i+8]||top!=height*v[i+19]||right!=width*v[i+18]||bottom!=height*v[i+9])
                    throw new AssertionError(id+" UV");
                faces++;
                long span=((long)x<<30)|((long)y<<20)|(endX<<10)|endY;
                if(!spans.add(span))continue;
                for(int row=y-1;row<=endY;row++){
                    int ry=Math.min(endY-1,Math.max(y,row));
                    for(int col=x-1;col<=endX;col++){
                        int rx=Math.min(endX-1,Math.max(x,col)),at=row*width+col;
                        if(used.get(at))throw new AssertionError(id+" partial overlap");
                        used.set(at);
                        if((col!=rx||row!=ry)&&atlas.getRGB(col,row)!=atlas.getRGB(rx,ry))
                            throw new AssertionError(id+" leaking border");
                    }
                }
            }
        }
        if(spans.isEmpty())throw new AssertionError(m.key+" empty");
        models++;
        tiles+=spans.size();
        pixels+=width*height;
    }

    public static void main(String[] args)throws Exception{
        AtlasChecks a=new AtlasChecks();
        for(Roster.Kind k:Roster.ALL.values())a.verify(new Mesh(k));
        for(String item:Content.HELD.keySet())a.verify(Mesh.held(item));
        for(Content.Def item:Content.ITEMS.values())if(item.armor)a.verify(Mesh.worn(item.id));
        a.verify(Mesh.diadem());
        a.verify(Mesh.stand());
        if(a.models!=124||a.tiles>=a.faces||a.pixels>8*1024*1024)
            throw new AssertionError("Atlas budget "+a.models+"/"+a.tiles+"/"+a.pixels);
        System.out.println(a.models+" atlases, "+a.faces+" faces, "+a.tiles+" islands, "+a.pixels+" pixels");
    }
}
