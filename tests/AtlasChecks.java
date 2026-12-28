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
        if(a.models!=123||a.tiles>=a.faces||a.pixels>8*1024*1024)
            throw new AssertionError("Atlas budget "+a.models+"/"+a.tiles+"/"+a.pixels);
        System.out.println(a.models+" atlases, "+a.faces+" faces, "+a.tiles+" islands, "+a.pixels+" pixels");
    }
}
