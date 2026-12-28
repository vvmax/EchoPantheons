package dev.echopantheons;

import dev.echopantheons.Content.Rite;
import java.util.*;

/** One layout drives the building guide, world templates, validation and battle props.
 * X grows east, Z grows south, the controller is (0,0,0), the floor is Y=-1. */
public final class Blueprint {
    public static final int[][] RING={{0,-3},{3,-3},{3,0},{3,3},{0,3},{-3,3},{-3,0},{-3,-3}};
    public static final int[][] CARDINAL={{0,-1},{1,0},{0,1},{-1,0}};
    public static final int[][] FINALE={{0,-8},{8,-2},{5,7},{-5,7},{-8,-2}};
    public static final int[][] POSTS={{-5,0},{5,-3},{0,6}};
    public static final int[][] REFUGE={{-5,-5},{5,-5},{0,5}};
    public static final int[][] BRAZIERS={{-7,5},{0,-8},{7,5}};
    public static final String[] DIR={"С","В","Ю","З"};
    public static final String[] RUNES={"Вода","Перо","Зверь","Человек"};
    public static final String[] OATHS={"Без лука","Без боевых зелий","Без призыва союзников"};
    private static final Map<String,Blueprint> ALL=new LinkedHashMap<>();
    static {for(Rite r:Content.RITES.values())ALL.put(r.kind.id,new Blueprint(r));}
    public static Blueprint get(String id){return ALL.get(id);}

    interface Terrain {
        String at(Point p);
        int mode(Point p);
        boolean solid(Point p);
    }
    static final int CENTER=0,MARKER=1,DEVICE=2,SEAL=3,SUPPORT=4,WATER=5,CLEAR=6;
    static final int[] INKS={0xffffae39,0xffffedb1,0xff79e6cc,0xffcb9bff,0xffac9782,0xff3393d2,0xffed766b};
    public static final class Cell {
        public final Point offset;
        public final String block,role;
        public final int mode,index;
        Cell(int x,int y,int z,String block,int mode,String role,int index){
            offset=new Point(x,y,z);this.block=block;this.mode=mode;this.role=role;this.index=index;
        }
        public Point at(Point origin){return origin.plus(offset.x,offset.y,offset.z);}
        public boolean correct(Terrain w,Point p){
            if(block.equals("solid"))return w.solid(p);
            return matches(w.at(p))&&(mode<0||w.mode(p)==mode);
        }
        boolean matches(String actual){
            return block.equals(actual)||block.equals("anvil")&&
                (actual.equals("chipped_anvil")||actual.equals("damaged_anvil"));
        }
        int symbol(){
            if(role.equals("center"))return CENTER;
            if(block.equals("water"))return WATER;
            if(block.equals("solid")||block.equals("oak_log"))return SUPPORT;
            if(role.equals("seal"))return SEAL;
            return block.endsWith("_marker")||block.equals("runestone")?MARKER:DEVICE;
        }
        String label(Language lang){
            String name=title(lang);
            if(role.equals("rune"))return name+" • "+(index+1)+" • "+lang.rune(index);
            if(role.equals("statue"))return name+" • "+(index+1)+" • "+lang.dir(index);
            if(role.equals("drums"))return name+" • "+(index+1)+"/3";
            if(role.equals("mirror"))return name+" • "+lang.dir(mode);
            if(Ritual.markedBowl(role))return name+" • "+lang.item(offering());
            return name;
        }
        String offering(){
            return role.equals("rice")?"rice_drink":role.equals("scale")?(index==0?"feather":"ritual_scarab"):
                role.equals("obol")?"obol":"red_grain_drink";
        }
        String title(Language lang){
            if(block.equals("solid"))return lang.tr("Твёрдый блок","Solid block");
            if(block.equals("water"))return lang.tr("Вода","Water");
            if(block.equals("anvil"))return lang.tr("Наковальня","Anvil");
            String name=lang.item(block);
            if(block.equals("water_bowl")&&mode==1)return lang.tr("Чаша с водой","Bowl of water");
            if(block.equals("ritual_lamp"))return mode==1?lang.tr("Горящий светильник","Lit lamp"):mode==0?lang.tr("Потушенный светильник","Unlit lamp"):lang.tr("Светильник","Lamp");
            if(block.equals("reflector"))return lang.tr("Зеркало к центру","Mirror facing the centre");
            if(role.equals("drums"))return name+(mode==0?lang.tr(" • низкий"," • low"):lang.tr(" • высокий"," • high"));
            return name;
        }
    }

    public final Rite rite;
    public final String controller,tool;
    public final List<Cell> cells=new ArrayList<>();
    public final String[] sockets;
    public final int radius;
    private final Map<Point,Cell> locations=new HashMap<>();
    /** Keep one common scale across all levels, including submerged channels and roofs. */
    int planRadius(){
        int farthest=4;
        for(Cell cell:cells){
            Point p=cell.offset;
            farthest=Math.max(farthest,Math.max(Math.abs(p.x),Math.abs(p.z)));
        }
        return farthest;
    }
    public Cell relative(Point o,Point p){
        return locations.get(new Point(p.x-o.x,p.y-o.y,p.z-o.z));
    }
    public Cell find(String role,int index){
        for(Cell cell:cells)if(cell.index==index&&cell.role.equals(role))return cell;
        return null;
    }
    private void add(int x,int y,int z,String id,int mode,String role,int index){
        Cell c=new Cell(x,y,z,id,mode,role,index);
        if(locations.put(c.offset,c)!=null)throw new IllegalStateException(rite.kind.id+" "+c.offset);
        cells.add(c);
    }
    private void add(int x,int y,int z,String id){add(x,y,z,id,-1,"",0);}
    private void four(int reach,String block,int mode,String role){
        for(int i=0;i<4;i++)add(CARDINAL[i][0]*reach,0,CARDINAL[i][1]*reach,block,
                block.equals("reflector")?(i+2)%4:mode,role,i);
    }
    private void posts(int[][] site,int height,String role){
        for(int i=0;i<site.length;i++)for(int y=0;y<height;y++)
            add(site[i][0],y,site[i][1],"solid",-1,role,i);
    }
    private void roof(int x,int z,int i){
        add(x,0,z,"solid",-1,"shade",i);
        add(x,1,z,"solid",-1,"shade",i);
        for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++)add(x+a,2,z+b,"solid",-1,"shade",i);
    }
    private Blueprint(Rite r){
        rite=r;
        String id=r.kind.id;
        boolean old=id.equals("thor");
        controller=old?"runic_altar":r.mini()?"challenge_focus":"pantheon_altar";
        tool=r.has("hammer")?"ritual_hammer":r.has("axe")?"ritual_axe":r.has("horn")?"ritual_horn":"";
        sockets=r.sockets();
        radius=old?4:r.finale()?9:r.size/2;
        String marker=r.finale()?"":Content.MARKER[r.kind.group];
        add(0,0,0,controller,-1,"center",0);
        if(r.mini())mini(r,marker);
        else if(r.finale()){
            for(int i=0;i<5;i++)add(FINALE[i][0],0,FINALE[i][1],"seal_pedestal",-1,"seal",i);
        }else{
            for(int i=0;i<8;i++){
                String role=i%2==0&&r.has("runes")?"rune":i%2==0&&r.has("statues")?"statue":"ring";
                add(RING[i][0],0,RING[i][1],marker,-1,role,role.equals("ring")?i:i/2);
            }
            if(r.layout=='W'){
                for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)add(x,-1,z,"water");
                for(int i=0;i<4;i++)add(i<2?2:-2,0,(i+1)%4<2?-2:2,"water_bowl",1,"pool",i);
                if(id.equals("susanoo"))for(int i=0;i<8;i++)
                    add(RING[i][0],1,RING[i][1],"water_bowl",-1,"rice",i);
            }
            if(r.layout=='L'||r.has("light"))four(5,"reflector",-1,"mirror");
            if(r.layout=='O')four(r.has("light")?7:5,"seal_pedestal",-1,"seal");
            if(r.has("wind"))four(5,"wind_banner",-1,"wind");
            if(id.equals("veles"))for(int i=0;i<4;i++){
                int x=(i<2?-5:5),z=(i%2==0?-5:5);
                add(x,0,z,"oak_log",-1,"stump",i);
                add(x,1,z,"oak_log",-1,"stump",i);
            }
            if(id.equals("mokosh"))posts(new int[][]{{-7,-7},{7,-7},{-7,7},{7,7}},3,"loom");
            if(id.equals("fujin")||id.equals("raijin"))posts(new int[][]{{-5,-5},{5,-5},{0,6}},2,"shelter");
            if(id.equals("tsukuyomi")||id.equals("amaterasu"))posts(new int[][]{{-6,-6},{6,-6},{-6,6},{6,6}},3,"pillar");
            if(id.equals("stribog"))posts(new int[][]{{-5,-5},{5,-5},{-5,5},{5,5}},2,"shelter");
            if(id.equals("dazhbog"))for(int i=0;i<4;i++)roof(i<2?-6:6,i%2==0?-6:6,i);
            if(id.equals("set"))posts(new int[][]{{-9,-9},{9,-9},{-9,9},{9,9}},4,"obelisk");
            if(id.equals("sekhmet"))for(int i=0;i<3;i++)roof(REFUGE[i][0],i==2?7:-6,i);
            if(id.equals("ra"))for(int i=0;i<4;i++)roof(i<2?-8:8,i%2==0?-7:8,i);
            if(id.equals("anubis"))for(int i=0;i<3;i++)
                add((i-1)*3,-1,i==1?6:5,"solid",-1,"judgement",i);
            if(id.equals("sobek")){
                for(int i=0;i<4;i++){
                    int[] d=CARDINAL[i];
                    for(int t=5;t<=10;t++)for(int k=-1;k<=1;k++)
                        add(t*d[0]+k*d[1],-1,t*d[1]+k*d[0],"water",-1,"channel",i);
                }
            }
            if(id.equals("ares"))posts(new int[][]{{-7,7},{7,-7}},3,"pillar");
            if(id.equals("athena")){
                posts(new int[][]{{-6,-6},{-6,6},{6,-6},{6,6}},3,"pillar");
                posts(new int[][]{{-9,0},{9,0},{0,-9},{0,9}},1,"stand");
            }
            if(id.equals("poseidon")){
                for(int s=-1;s<2;s+=2)for(int t=-1;t<2;t+=2)
                    for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)
                        add(6*s+i,0,6*t+j,"solid",-1,"outcrop",s+2*t+3);
                for(int i=-8;i<=8;i++)for(int s=-1;s<2;s+=2)
                    add(4*s,-1,i,"water",-1,"tide",s<0?0:1);
            }
            if(r.has("dark"))four(5,"ritual_lamp",0,"dark");
            if(r.has("cups"))four(5,"water_bowl",-1,"cup");
            if(r.has("rods"))four(7,marker,-1,"rod");
            if(r.has("drums"))for(int i=0;i<3;i++)add((i-1)*5,0,i==1?-5:-2,"ritual_drum",i%2,"drums",i);
            if(r.has("war"))add(0,0,-2,"war_banner");
            if(r.has("scales")){
                add(-4,0,0,"water_bowl",-1,"scale",0);
                add(4,0,0,"water_bowl",-1,"scale",1);
            }
            if(r.has("lamps")||r.has("flames")){
                for(int i=0;i<3;i++)add(BRAZIERS[i][0],0,BRAZIERS[i][1],"ritual_lamp",1,"fire",i);
                if(r.has("flames"))add(2,0,-2,"water_bowl",-1,"obol",0);
            }
            if(r.has("steps")){
                for(int i=0;i<4;i++){
                    int[] d=CARDINAL[i];
                    for(int across=-1;across<=1;across++)for(int along=7;along<=10;along++)
                        for(int y=0;y<=(along==7?0:1);y++)
                            add(d[0]*along+across*d[1],y,d[1]*along+across*d[0],"solid",-1,"step",i);
                }
                posts(new int[][]{{7,7},{-7,7},{7,-7},{-7,-7}},3,"pillar");
            }
        }
    }
    private void mini(Rite r,String marker){
        int i=0;
        for(int x:new int[]{-5,5})for(int z:new int[]{-5,5}){
            add(x,0,z,marker,-1,"marker",i);
            if(r.has("columns"))for(int y=0;y<3;y++)add(x+x/5,y,z,"solid",-1,"pillar",i);
            if(r.has("grove"))for(int y=0;y<3;y++)add(x+x/5,y,z,"oak_log",-1,"tree",i);
            i++;
        }
        if(r.has("pillars")||r.has("forge"))posts(POSTS,3,"pillar");
        if(r.has("shade"))for(i=0;i<3;i++)roof(REFUGE[i][0],i==2?5:-6,i);
        if(r.kind.id.equals("solar_scarab"))posts(new int[][]{{-4,-3},{4,-3},{0,5}},2,"shelter");
        if(r.has("riddle"))posts(new int[][]{{-5,0},{5,0}},1,"ledge");
        if(r.has("pool")){
            int depth=r.has("basket")?2:1;
            for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
                if(Math.abs(x)+Math.abs(z)>6||Math.abs(x)==4&&z==0)continue;
                for(int y=-depth;y<0;y++)add(x,y,z,"water");
            }
            if(depth==2)posts(new int[][]{{-4,-4},{4,-4},{0,5}},1,"islet");
        }
        String id=r.has("gong")?"ritual_gong":r.has("trial")?"trial_banner":r.has("drum")?"ritual_drum":
            r.has("bell")?"ritual_bell":r.has("basket")?"ritual_basket":r.has("forge")?"anvil":"";
        if(!id.isEmpty())add(0,0,-3,id,-1,"call",0);
    }
}
