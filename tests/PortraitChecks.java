package dev.echopantheons;

import dev.echopantheons.Roster.Kind;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import static java.lang.Math.*;
import static dev.echopantheons.SandboxWorld.check;

/** Sample the actual pixels shown in both editions, including the edge of
 * the portrait where hands, blades and heads are most easily lost. */
public final class PortraitChecks {
    private static Portrait.Skin skin(Kind kind)throws IOException{return skin(kind.id);}
    static Portrait.Skin skin(String key)throws IOException{
        try(InputStream in=Roster.resource("textures/entity/"+key+".png")){
            BufferedImage image=ImageIO.read(in);
            int w=image.getWidth(),h=image.getHeight();
            return new Portrait.Skin(w,h,image.getRGB(0,0,w,h,null,0,w));
        }
    }
    private static int[] background;
    private static int pixels(BookView.Picture tile,String label,boolean visible){
        int count=0,rim=0;
        for(int i=0;i<tile.pixels.length;i++){
            int color=tile.pixels[i];
            if(color==background[i])continue;
            if((color>>>24)!=255)throw new AssertionError(label+" transparent output");
            count++;int x=i%tile.size,y=i/tile.size;
            if(x==0||x==tile.size-1||y==0||y==tile.size-1)rim++;
        }
        check(visible?count>0:count==0,label+" pixels="+count);
        return rim;
    }
    static void write(File root,String name,BookView.Picture frame)throws IOException{
        if(root==null)return;
        int n=frame.size;
        BufferedImage image=new BufferedImage(n,n,BufferedImage.TYPE_INT_RGB);
        image.setRGB(0,0,n,n,frame.pixels,0,n);
        ImageIO.write(image,"png",new File(root,name+".png"));
    }
    public static void main(String[] args)throws Exception{
        File root=args.length>0?new File(args[0]):null;
        if(root!=null)root.mkdirs();
        int n=0,hidden=0,stills=0;
        List<Long> elapsed=new ArrayList<>();
        Kind hades=Roster.ALL.get("hades");
        Rehearsal shadow=new Rehearsal(hades,1,1,0);
        Portrait blank=new Portrait(Mesh.mob(hades),skin(hades),true);
        check(!blank.render(shadow,shadow.wind,29,8,false),"veil leaked");
        background=blank.picture.pixels.clone();
        check(blank.render(shadow,shadow.frames.size()-1,29,8,false),"veil never ended");
        for(Kind k:Roster.ALL.values()){
            if(k.moves.length==0)continue;
            Portrait p=new Portrait(Mesh.mob(k),skin(k),true);
            check(p.mesh==Mesh.mob(k),"duplicate rig");
            for(int i=1;i<=k.moves.length;i++)for(int phase=1;phase<=k.phase(0);phase++)if(k.inPhase(i,phase)){
                Rehearsal a=new Rehearsal(k,i,phase,0);
                String key=String.format(Locale.ROOT,"%02d-%s-%d-%d",k.number,k.id,i,phase);
                for(int t:new int[]{0,a.wind-4,a.wind,a.wind+a.duration/2,a.frames.size()-1}){
                    boolean far=t>a.wind;
                    long start=System.nanoTime();
                    boolean visible=p.render(a,t,29,8,far);
                    if(t>0&&n>8)elapsed.add(System.nanoTime()-start);
                    int revision=p.picture.revision;
                    check(visible==p.render(a,t,29,8,far)&&revision==p.picture.revision,key+" redrawn");
                    int rim=pixels(p.picture,key,visible);
                    check(rim==0,key+" default view clipped at "+t+" (edge "+rim+")");
                    if(t==a.wind&&phase==1)write(root,key+"-"+t,p.picture);
                    if(!visible){hidden++;check(k==hades,"unexpected veil");}
                    stills++;
                }
                int t=a.wind-1;
                p.render(a,t,-62,21,false);
                int[] last=p.picture.pixels.clone();
                p.render(a,t,36,21,false);
                check(!Arrays.equals(last,p.picture.pixels),key+" frozen angle");
                p.render(a,t,-62,21,false);
                check(Arrays.equals(last,p.picture.pixels),key+" unstable");
                n++;
            }
        }
        check(n==308&&hidden>0,"missing portraits");
        System.out.println("PORTRAIT_PASS "+n+" attacks by phase, "+stills+" checks, "+hidden+" hidden");
        if(root!=null){
            Collections.sort(elapsed);
            int samples=elapsed.size();
            for(int pct:new int[]{50,95,99})System.out.println("p"+pct+" ns "+elapsed.get(pct*samples/100));
        }
    }
}
