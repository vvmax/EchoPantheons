package dev.echopantheons;

import dev.echopantheons.RigView.Transform;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static java.lang.Math.*;

/**
 * Bake the *client* pose at each game tick. Only used by tools/preview.py.
 * Each visible joint is a rigid transform with uniform scale. Keeping the
 * quaternion allows the viewer to rotate a blade through a frame without
 * shortening it. The exporter never opens an installed Minecraft instance.
 */
public final class ModelLibrary {
    private static final Transform ORIGIN=new Transform(0,0,0,0,0,0);
    private final Mesh mesh;
    private final Roster.Kind kind;
    private final List<Mesh.Bone> parts=new ArrayList<>();
    private final List<Clip> clips=new ArrayList<>();

    private static class Clip {
        final String title;
        final int slot,frames,mode;
        final Rehearsal record;
        Clip(String title,int slot,int frames,int mode,Rehearsal record){
            this.title=title;this.slot=slot;this.frames=frames;this.mode=mode;this.record=record;
        }
    }

    private ModelLibrary(Mesh mesh,Roster.Kind kind){
        this.mesh=mesh;this.kind=kind;
        for(Mesh.Bone b:mesh.bones)if(b.vertices.length!=0)parts.add(b);
        if(parts.isEmpty())throw new IllegalStateException(mesh.key);
        if(kind==null){
            clips.add(new Clip("Снаряжение",0,1,0,null));
            if(mesh.key.startsWith("held/")){
                int index=0;
                for(Handling h:Handling.of(mesh.key.substring(5)))
                    clips.add(new Clip(h.ru,0,h.frames,++index,null));
            }
            return;
        }
        ambient("Стойка",0);
        clips.add(new Clip("В движении",-1,56,0,null));
        if(kind.flying)ambient("В полёте",Flight.AIR);
        if(kind.aquatic)ambient("В воде",Swim.WATER);
        for(int i=1;i<=kind.moves.length;i++)attacks(i);
        for(int slot:new int[]{Cue.MELEE,Cue.KNIFE})
            if(Rehearsal.available(kind,slot,1))attacks(slot);
        switch(kind.id){
            case "ra":ambient("На земле",Egypt.LANDED);break;
            case "kappa_elder":ambient("Поклон",Battle.BOW|Battle.DAZED);break;
            case "mountain_troll":ambient("Окаменение",Battle.PETRIFIED);break;
            case "bronze_automaton":ambient("Открытое ядро",Greek.EXPOSED);break;
            case "nameless":ambient("Открытое ядро",Finale.OPEN);break;
        }
        String[] gestures={"Поражение","Приветствие","Обмен","Направление","Выход к алтарю"};
        for(int slot:new int[]{Performance.HELLO,Performance.ACCEPT,Performance.GUIDE,Performance.ARRIVE,Performance.DEFEAT}){
            MotionBook.Take clip=MotionBook.take(mesh.key,slot);
            if(clip!=null)clips.add(new Clip(gestures[slot-Performance.DEFEAT],slot,1+last(clip),0,null));
        }
    }

    private void ambient(String name,int flags){
        clips.add(new Clip(name,0,flags==Battle.PETRIFIED?1:61,flags,null));
    }
    private static int last(MotionBook.Take clip){return (int)ceil(clip.time[clip.time.length-1]);}

    private void attacks(int slot){
        for(int phase=1;phase<=kind.phase(0);phase++){
            if(!Rehearsal.available(kind,slot,phase))continue;
            int n=Rehearsal.directions(kind,slot,phase);
            for(int direction=0;direction<n;direction++){
                Rehearsal a=new Rehearsal(kind,slot,phase,direction);
                Cue c=a.first.cue;
                MotionBook.Take motion=MotionBook.take(mesh.key,MotionBook.choose(c,slot));
                if(motion==null)throw new IllegalStateException(mesh.key+" / "+slot);
                String title=(slot==Cue.MELEE?"Вблизи · ":slot==Cue.KNIFE?"Двойник · ":"")+BattleWords.move(c,false);
                if(kind.elite)title+=" · "+new String[]{"","I","II","III","IV"}[phase];
                String label=a.label(Language.RU);
                if(!label.isEmpty())title+=" · "+label;
                int tail=max(last(motion),a.duration+(c.move.shape.equals("eagle")?22:5));
                clips.add(new Clip(title,slot,1+a.wind+tail,0,a));
            }
        }
    }

    private Mesh.Pose sample(Clip clip,Performance play,int t){
        if(kind==null)return null;
        if(clip.record!=null)return clip.record.pose(t,play);
        float speed=clip.slot<0||clip.mode==Flight.AIR||clip.mode==Swim.WATER?.23f:0;
        Mesh.Pose p=new Mesh.Pose(kind,42+t,speed,0,t).with(clip.mode);
        if(clip.slot==Performance.ARRIVE){
            Performance.arrival(p,t);
            return p;
        }
        int gesture=clip.slot>Performance.DEFEAT?Performance.signal(0,clip.slot):0;
        play.apply(p,0,t,0,gesture,0,clip.slot==Performance.DEFEAT?t:0);
        return p;
    }

    private static int quantize(double x,double step){
        if(!Double.isFinite(x)||abs(x*step)>Integer.MAX_VALUE)throw new IllegalStateException("Transform overflow");
        return (int)round(x*step);
    }

    private static void writePose(DataOutputStream out,Transform transform)throws IOException{
        if(transform==null){out.writeShort(0);return;}
        double[] a=transform.m;
        double scale=sqrt(a[0]*a[0]+a[1]*a[1]+a[2]*a[2]);
        int size=quantize(scale,4096);
        if(size>65535)throw new IllegalStateException("Excessive scale "+scale);
        out.writeShort(size);
        if(size==0)return;
        for(int i=3;i<12;i+=4)out.writeInt(quantize(a[i],1024));
        // Pick the largest diagonal to keep half turns stable.
        double x,y,z,w,trace=a[0]+a[5]+a[10];
        if(trace>0){
            w=sqrt((scale+trace)/scale)/2;
            x=(a[9]-a[6])/(4*w*scale);
            y=(a[2]-a[8])/(4*w*scale);
            z=(a[4]-a[1])/(4*w*scale);
        }else if(a[0]>a[5]&&a[0]>a[10]){
            x=sqrt((scale+a[0]-a[5]-a[10])/scale)/2;
            w=(a[9]-a[6])/(4*x*scale);
            y=(a[1]+a[4])/(4*x*scale);
            z=(a[2]+a[8])/(4*x*scale);
        }else if(a[5]>a[10]){
            y=sqrt((scale+a[5]-a[0]-a[10])/scale)/2;
            w=(a[2]-a[8])/(4*y*scale);
            x=(a[1]+a[4])/(4*y*scale);
            z=(a[6]+a[9])/(4*y*scale);
        }else{
            z=sqrt((scale+a[10]-a[0]-a[5])/scale)/2;
            w=(a[4]-a[1])/(4*z*scale);
            x=(a[2]+a[8])/(4*z*scale);
            y=(a[6]+a[9])/(4*z*scale);
        }
        if(abs(x*x+y*y+z*z+w*w-1)>1e-5)throw new IllegalStateException("Non-rigid joint");
        out.writeShort(quantize(x,32767));out.writeShort(quantize(y,32767));
        out.writeShort(quantize(z,32767));out.writeShort(quantize(w,32767));
    }

    // Close framing follows the same attached parts as the Chronicle.
    // Include the end of the animation too, e.g. a weapon returning to hand.
    private void measure(double[] box,Mesh.Pose pose,Mesh.Bone part,Transform tr){
        if(tr==null||Portrait.remote(mesh,pose,part))return;
        float[] p=part.vertices;
        for(int i=0;i<p.length;i+=5){
            double x=p[i],y=p[i+1],z=p[i+2];
            double a=tr.x(x,y,z),b=tr.y(x,y,z),c=tr.z(x,y,z);
            box[0]=min(a,box[0]);box[3]=max(a,box[3]);
            box[1]=min(b,box[1]);box[4]=max(b,box[4]);
            box[2]=min(c,box[2]);box[5]=max(c,box[5]);
        }
    }

    private void write(File root)throws IOException{
        File file=new File(root,mesh.key+".epv");
        if(!file.getParentFile().isDirectory()&&!file.getParentFile().mkdirs())throw new IOException(file.toString());
        try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)))){
            out.writeInt(0x45505632); // EPV2
            out.writeShort(parts.size());
            for(Mesh.Bone b:parts){
                out.writeShort(b.vertices.length/20);
                out.writeShort(b.glowStart/20);
                for(int j=0;j<b.vertices.length;j++)out.writeShort(quantize(b.vertices[j],j%5<3?512:16384));
            }
            out.writeShort(clips.size());
            RigView rig=new RigView();
            Map<Mesh.Bone,Transform> world=new IdentityHashMap<>();
            boolean held=mesh.key.startsWith("held/");
            Transform grip=new Transform();
            for(Clip clip:clips){
                Handling study=held&&clip.mode!=0?Handling.of(mesh.key.substring(5)).get(clip.mode-1):null;
                out.writeUTF(clip.title);
                out.writeShort(clip.slot);
                out.writeShort(clip.record==null?0:clip.record.wind);
                out.writeShort(clip.frames);
                Performance play=new Performance();
                double inf=Double.POSITIVE_INFINITY;
                double[] body={inf,inf,inf,-inf,-inf,-inf};
                for(int i=0;i<clip.frames;i++){
                    world.clear();
                    Mesh.Pose p=sample(clip,play,i);
                    if(held){
                        if(study==null)grip.set(0,24,0,0,0,0);
                        else study.track(i,grip);
                        rig.held(mesh.roots.get(0),study==null?Grip.REST:study.sample(i),grip,world::put);
                    }else if(p==null||!p.hidden())rig.walk(mesh,p,ORIGIN,world::put);
                    for(Mesh.Bone b:parts){
                        Transform joint=world.get(b);
                        writePose(out,joint);
                        if(clip.record!=null)measure(body,p,b,joint);
                    }
                }
                if(clip.record!=null)for(double limit:body)out.writeInt(quantize(limit,1024));
                ArenaLibrary.write(out,clip.record);
            }
        }
    }

    /** Export the same cells, ordered costs and preparation text used by the
     * server. No parallel list of arena coordinates lives in the album. */
    private static void cell(Writer writer,Point p,String key,int mode,String label)throws IOException{
        writer.write("block\t"+p.x+"\t"+p.y+"\t"+p.z+"\t"+key+"\t"+mode+"\t"+label+"\n");
    }
    private static void cost(Writer writer,String key,Map<String,Integer> costs)throws IOException{
        for(Map.Entry<String,Integer> line:costs.entrySet()){
            writer.write("item\t"+key+"\t"+line.getKey()+"\t"+line.getValue()+"\n");
        }
    }
    private static void construction(File root)throws IOException{
        for(Content.Def d:Content.ITEMS.values())if(d.block&&!d.seed){
            FrameStudy icon=new FrameStudy(d.id,0);
            javax.imageio.ImageIO.write(icon.out,"png",new File(root,d.id+".png"));
        }
        Language lang=Language.RU;
        try(Writer out=new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(root,"plans.tsv")),StandardCharsets.UTF_8))){
            for(Content.Rite r:Content.RITES.values()){
                Blueprint b=Blueprint.get(r.kind.id);
                out.write("site\t"+r.kind.id+"\t"+b.radius+"\t"+Ritual.window(lang,r)+"\n");
                List<String> notes=new ArrayList<>();
                Journal.preparation(lang,b,notes::add,unused->{});
                for(String note:notes)out.write("note\t"+note+"\n");
                if(Ritual.weatherRite(r))out.write("note\tЕсли нужной погоды нет, добавьте к дару знак грозы у алтаря. Он расходуется на одну попытку.\n");
                for(Blueprint.Cell c:b.cells){
                    String name=c.label(lang);
                    int mode=max(0,c.mode);
                    if(c.role.equals("center"))mode=r.kind.group;
                    if(c.role.equals("seal")){
                        Roster.Kind from=Roster.ALL.get(b.sockets[c.index]);
                        mode=from.group+1;
                        name+=" • "+lang.mob(from);
                    }
                    if(Ritual.markedBowl(c.role))mode=2;
                    if(c.role.equals("rune")||c.role.equals("statue"))mode=c.index+1;
                    cell(out,c.offset,c.block,mode,name);
                }
                for(int i=0;i<r.prices.size();i++){
                    Supplies s=new Supplies(b,i);
                    out.write("choice\t"+s.solids+"\t"+s.water+"\t"+s.anvils+"\n");
                    cost(out,"materials",s.materials);
                    for(Map.Entry<Content.Recipe,Integer> job:s.crafts.entrySet()){
                        Content.Recipe recipe=job.getKey();
                        int choice=Content.ITEMS.get(recipe.output).recipes.indexOf(recipe);
                        out.write("craft\t"+recipe.output+"\t"+choice+"\t"+job.getValue()+"\n");
                    }
                    cost(out,"spare",s.spare);
                    cost(out,"build",s.build);
                    cost(out,"terrain",s.terrain);
                    cost(out,"attune",s.attune);
                    cost(out,"equipment",s.equipment);
                    cost(out,"offering",s.offering);
                }
            }
            out.write("site\tinterworld\t21\tМеждумирье\n");
            for(Observatory.Cell c:Observatory.plan()){
                String name=Content.name(c.id);
                if(c.id.equals(Observatory.PYLON))name+=" • "+Content.REGION[c.mode%8-1];
                cell(out,c.offset,c.id,c.mode,name);
            }
        }
    }

    public static void main(String[] args)throws Exception{
        File root=new File(args[0]);
        for(Roster.Kind k:Roster.ALL.values())new ModelLibrary(new Mesh(k),k).write(root);
        for(String key:Content.HELD.keySet())new ModelLibrary(Mesh.held(key),null).write(root);
        // Keep the mannequin's joint order, crown clearance and bonuses in sync
        // with both game clients. The album never infers a joint from its position.
        try(Writer meta=new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(new File(root,"equipment.tsv")),StandardCharsets.UTF_8))){
            for(Content.Def item:Content.ITEMS.values())if(item.armor){
                ModelLibrary model=new ModelLibrary(Mesh.worn(item.id),null);
                model.write(root);
                List<String> bones=new ArrayList<>();
                for(Mesh.Bone b:model.parts)bones.add(b.name);
                meta.write(String.join("\t",item.id,String.join(",",bones),Float.toString(Honors.lift(item.id,0)),
                    Language.RU.setBonus(item.group,2),Language.RU.setBonus(item.group,4))+"\n");
            }
        }
        new ModelLibrary(Mesh.diadem(),null).write(root);
        construction(root);
    }
}
