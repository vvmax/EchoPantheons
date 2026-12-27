package dev.echopantheons;

import dev.echopantheons.Content.Rite;
import java.util.*;
import static java.lang.Math.*;

/** Local Y=0 is the air immediately above the playing surface. The entrance
 * faces south. Decorations frame the playable area without shrinking it. */
public final class Monument {
    static final int LOW=-3, HIGH=16;
    static final class Block {
        final String id;
        final int mode;
        Block(String key,int state){id=key;mode=state;}
    }
    private static final String[][] STONES={
        {"stone_bricks","cobblestone","mossy_stone_bricks","spruce_planks","cyan_terracotta","spruce_log"},
        {"oak_planks","stone_bricks","mossy_cobblestone","spruce_planks","red_terracotta","oak_log"},
        {"stone_bricks","polished_andesite","nether_bricks","dark_oak_planks","red_terracotta","dark_oak_log"},
        {"smooth_sandstone","sandstone","chiseled_sandstone","white_terracotta","blue_terracotta","cut_sandstone"},
        {"quartz_block","stone_bricks","chiseled_quartz_block","smooth_sandstone","cyan_terracotta","quartz_pillar"}
    };
    public final String id;
    public final boolean camp;
    final Blueprint layout;
    final int side,radius,w,school,inside;
    final Point slab,chest;
    private final Block[] blocks;
    final String plain,base,carved,wood,dye,pillar,marker;
    final String civilian;
    final Point home;
    final int type;
    private final Random random;
    // Fixed-width signed offsets, one short ASCII record per ornamental lamp
    // or school marker. No position scanning or template generation on break.
    private final Set<Point> ornaments=new LinkedHashSet<>();
    final Map<String,Integer> supplies=new LinkedHashMap<>();

    public Monument(String key,long seed){
        id=key;random=new Random(seed);
        layout=Blueprint.get(key);
        camp=key.startsWith("camp_");
        if(camp){
            String[] tags=key.split("_");
            school=Integer.parseInt(tags[1]);type=Integer.parseInt(tags[2]);inside=4;
            if(type<0||type>1||school<0||school>4)throw new IllegalArgumentException(key);
        }else{
            if(layout==null||layout.rite.finale())throw new IllegalArgumentException(key);
            school=layout.rite.kind.group;
            type=layout.rite.mini()?2:3;
            inside=layout.rite.size/2;
        }
        radius=inside+4;w=inside+2;side=radius*2+1;
        String[] palette=STONES[school];
        plain=palette[0];base=palette[1];carved=palette[2];wood=palette[3];dye=palette[4];pillar=palette[5];
        marker=Content.MARKER[school];
        blocks=new Block[side*side*(HIGH-LOW+1)];
        slab=new Point(-2,0,w+1);chest=new Point(2,0,w+1);
        home=camp?new Point(0,0,-2):new Point(w-1,0,3);
        String[][] guides={{"dvergr_smith","northern_raven"},{"domovoy","polevik"},
            {"kodama","kappa_scout"},{"temple_ibis","temple_ibis"},{"satyr","sacred_owl"}};
        civilian=guides[school][camp?type:1];
        floor();
        if(camp)camp();
        else{
            entrance();outer();dedication();functional();
        }
        put(slab.x,0,slab.z,"inscription",school);
        put(chest.x,0,chest.z,"chest");
        supplies.put(Content.SCHOOL[school]+"_sign",1);
        if(school==1)supplies.put("flax_seed",2);
        if(school==2){supplies.put("cucumber_seed",2);supplies.put("rice_seed",2);}
        if(school==4)supplies.put("olive_sapling",2);
        supplies.put("bread",1+random.nextInt(3));
        if(!camp)supplies.put("paper",2);
    }
    public static String camp(int school,int type){return "camp_"+school+"_"+type;}
    int index(int x,int y,int z){return ((z+radius)*side+(x+radius))*(HIGH-LOW+1)+(y-LOW);}
    Block at(int x,int y,int z){return blocks[index(x,y,z)];}
    private void put(int x,int y,int z,String id){put(x,y,z,id,0);}
    private void put(int x,int y,int z,String id,int mode){
        if(abs(x)>radius||abs(z)>radius||y<LOW||y>HIGH)
            throw new IllegalStateException(this.id+" "+id+" exceeds bounds at "+x+","+y+","+z);
        Block old=at(x,y,z);
        if(!camp){
            if(id.equals("ritual_lamp")||id.equals(marker))ornaments.add(new Point(x,y,z));
            else if(old!=null&&(old.id.equals("ritual_lamp")||old.id.equals(marker)))
                ornaments.remove(new Point(x,y,z));
        }
        blocks[index(x,y,z)]=new Block(id,mode);
    }
    private static String decoration(int x,int y,int z,boolean lamp){
        return new String(new char[]{lamp?'!':'#',(char)(64+x),(char)(64+y),(char)(64+z)});
    }
    String decorations(){
        if(camp)return "";
        StringBuilder text=new StringBuilder(4*ornaments.size());
        for(Point q:ornaments){
            if(layout.relative(ORIGIN,q)!=null||at(q.x,-1,q.z)==null)continue;
            text.append(decoration(q.x,q.y,q.z,at(q.x,q.y,q.z).id.equals("ritual_lamp")));
        }
        return text.toString();
    }
    private static final Point ORIGIN=new Point(0,0,0);
    static boolean decoration(Archive.Site s,Point p,String id){
        boolean lamp=id.equals("ritual_lamp");
        if(!s.named()||!s.has("decor")||s.rite().finale()||
                !lamp&&!id.equals(Content.MARKER[s.rite().kind.group]))return false;
        int x=p.x-s.pos.x,y=p.y-s.pos.y,z=p.z-s.pos.z;
        return abs(x)<=20&&abs(z)<=20&&y>=LOW&&y<=HIGH&&s.scheme().relative(s.pos,p)==null
            &&s.get("decor").contains(decoration(x,y,z,lamp));
    }
    private void bar(int x,int y,int z,int X,int Y,int Z,String id){
        for(int i=min(x,X);i<=max(x,X);i++)for(int j=min(y,Y);j<=max(y,Y);j++)
            for(int k=min(z,Z);k<=max(z,Z);k++)put(i,j,k,id);
    }
    private void post(int x,int z,int a,int b,String key){bar(x,a,z,x,b,z,key);}
    private void light(int x,int y,int z){put(x,y,z,"ritual_lamp",1);}
    private void top(int x,int z,int h){
        post(x,z,0,h-1,pillar);put(x,h,z,carved);light(x,h+1,z);
    }

    private void floor(){
        for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
            int u=abs(x),v=abs(z),edge=max(u,v);
            String tile=plain;
            if(camp){
                tile=school==3?"sandstone":school==4?"stone_bricks":"grass_block";
                if(random.nextInt(6)==0)tile=base;
                if(u<2||v<2)tile=school==3?plain:"gravel";
                if(edge==radius&&u>2&&v>2)tile=null;
            }else{
                boolean aisle=u<=1||v<=1;
                if(random.nextInt(16)==0)tile=base;
                if(edge>w)tile=base;
                if(edge==w||edge==inside)tile=wood;
                if(edge==inside+1||(edge==inside-1&&!aisle))tile=(u+v)%2==0?carved:base;
                if(edge==w+1&&(u+v)%4==0)tile=dye;
                if(aisle)tile=u==1||v==1?wood:plain;
                int distance=(int)round(hypot(u,v));
                if(!aisle&&edge<inside-2){
                    if(distance==inside-3||u==v&&u%3==0)tile=carved;
                    if(distance==inside-4||u==v&&u%3==1)tile=dye;
                }
                // Floors tell the five shrines apart even from above.
                switch(school){
                    case 0:
                        if((u==2||v==2)&&edge>4&&edge<inside)tile=edge%3==0?dye:base;
                        if(u+v==5)tile=carved;
                        if(id.equals("hel")&&edge<inside){
                            if(u<=1)tile=u==0?wood:carved;
                            else if(tile.equals(plain)||tile.equals(base))tile=x<0?"cyan_terracotta":"stone_bricks";
                        }
                        break;
                    case 1:
                        if((u+v==inside-1||abs(u-v)==3)&&!aisle)tile=dye;
                        if(!aisle&&edge<5)tile=(u+v)%2==0?base:plain;
                        break;
                    case 2:
                        if(edge>5&&(u==3||v==3))tile=base;
                        if(edge==4&&min(u,v)<=1)tile=dye;
                        if(edge>inside&&u<3)tile=wood;
                        break;
                    case 3:
                        if(u==v&&edge>1||u+v==6)tile=dye;
                        if(edge==3&&u!=v)tile=carved;
                        if(layout.rite.has("sand")&&edge==6)tile="sand";
                        break;
                    case 4:
                        if(edge==inside-2&&(u+v)%4!=0||edge==inside-3&&(u+v)%4==0)tile=dye;
                        if(edge==4)tile=carved;
                        if(edge==3&&u!=v)tile=wood;
                        break;
                }
                if(u==0&&v==0)tile=carved;
            }
            if(tile!=null)put(x,-1,z,tile);
        }
    }
    private void entrance(){
        int h=layout.rite.kind.chief?2:0;
        switch(school){
            case 0:
                // Bifurcated ridge and the forked horns of a timber longhouse.
                for(int s:new int[]{-1,1}){
                    top(s*4,w,5+h);
                    post(s*5,w,0,4+h,base);
                    put(s*5,5+h,w,marker);
                    post(s*4,w+1,0,3,wood);put(s*4,4,w+1,marker);
                    for(int i=0;i<6;i++){
                        bar(s*i,9+h-i,w-1,s*i,9+h-i,w+1,"spruce_log");
                        bar(s*i,10+h-i,w-1,s*i,10+h-i,w+1,base);
                    }
                    put(s,11+h,w,pillar);put(2*s,12+h,w,pillar);put(2*s,13+h,w,carved);
                    put(s*3,5+h,w+1,dye);put(s*3,4+h,w+1,marker);
                }
                bar(-4,5+h,w,4,5+h,w,pillar);put(0,6+h,w,carved);light(0,7+h,w);
                break;
            case 1:
                // Painted log gateway with a red-and-cream stepped pediment.
                for(int s:new int[]{-1,1}){
                    post(s*4,w,0,5+h,pillar);
                    post(s*5,w,0,3,wood);
                    put(s*5,4,w,marker);light(s*5,5,w);
                    for(int i=0;i<=6;i++){
                        int y=9+h-i*2/3;
                        bar(s*i,y,w-1,s*i,y,w+1,wood);
                        if(i<5)bar(s*i,5+h,w,s*i,y-1,w,plain);
                        put(s*i,y-1,w+1,i%2==0?dye:"white_terracotta");
                    }
                    put(3*s,4+h,w,"red_wool");
                    put(3*s,3+h,w,"white_wool");
                }
                bar(-4,5+h,w,4,5+h,w,dye);put(0,6+h,w+1,marker);
                break;
            case 2:torii(w,4,h+1);break;
            case 3:
                for(int s:new int[]{-1,1}){
                    for(int a=3;a<=8;a++){
                        int height=9+h-(a==8?1:0);
                        bar(s*a,0,w-1,s*a,height,w,base);
                        bar(s*a,0,w+1,s*a,4,w+1,plain);
                        put(s*a,5,w,dye);put(s*a,height-2,w,a%2==0?carved:wood);
                        put(s*a,height-1,w,dye);bar(s*a,height,w-1,s*a,height,w+1,carved);
                        if(a%3==0){put(s*a,3,w+1,carved);light(s*a,4,w+1);}
                    }
                    post(s*3,w+1,0,5+h,carved);
                }
                bar(-3,5+h,w,3,6+h,w,plain);bar(-4,6+h,w+1,4,6+h,w+1,dye);
                sun(0,8+h,w+1);
                break;
            default:
                for(int s:new int[]{-1,1})for(int a:new int[]{3,6}){
                    column(s*a,w,6+h);column(s*a,w-1,6+h);
                }
                for(int x=-8;x<=8;x++){
                    int y=11+h-abs(x)/2;
                    bar(x,7+h,w-3,x,7+h,w+1,wood);
                    if(abs(x)<7)bar(x,8+h,w,x,y,w,abs(x)%3==0?dye:plain);
                    bar(x,y,w-3,x,y,w+1,plain);
                }
                put(0,9+h,w+1,carved);put(0,10+h,w+1,marker);
                break;
        }
    }
    private void torii(int z,int span,int h){
        int top=6+h;
        for(int i:new int[]{-span,span}){
            post(i,z,0,top,dye);put(i,0,z,base);put(i,1,z,carved);
            put(i,top-1,z+1,marker);
            int end=i+2*Integer.signum(i);
            put(end,top+1,z,carved);put(end,top+2,z,carved);
            put(end+Integer.signum(i),top+2,z,carved);
            bar(i,top-2,z+1,i,top-3,z+1,"white_wool");
        }
        bar(-span-2,top-2,z,span+2,top-2,z,dye);
        bar(-span-2,top,z,span+2,top,z,dye);
        bar(-span-1,top+1,z,span+1,top+1,z,carved);
        put(0,top-1,z,wood);put(0,top-1,z+1,marker);
    }
    private void sun(int x,int y,int z){
        for(int u=-2;u<=2;u++)for(int v=-2;v<=2;v++)if(abs(u)+abs(v)<=3)
            put(x+u,y+v,z,abs(u)+abs(v)<=1?"orange_terracotta":"yellow_terracotta");
        put(x,y,z+1,"glowstone");
    }
    private void column(int x,int z,int h){
        put(x,0,z,base);put(x,1,z,carved);
        post(x,z,2,h-1,pillar);put(x,h,z,carved);
    }

    private void outer(){
        boolean grand=layout.rite.kind.chief;
        boolean covered=layout.rite.has("roof")||layout.rite.has("scales");
        int a=inside+1;
        for(int d:new int[]{-1,1}){
            for(int t=-w+1;t<w;t++){
                if(abs(t)<=2)continue;
                if(abs(t)<w-2){
                    if(school==1||school==0){
                        put(d*w,0,t,wood);
                        if(t%2==0)put(d*w,1,t,school==1?"oak_fence":base);
                    }
                    if(school==3){
                        post(d*w,t,0,abs(t)%4==0?3:1,base);
                        put(d*w,1,t,abs(t)%4==0?carved:plain);
                    }
                    if(t%4==0){
                        if(school==4){
                            int height=grand||covered||random.nextInt(4)!=0?6:2+random.nextInt(2);
                            column(d*w,t,height);
                            if(height==6){
                                if(grand)put(d*w,7,t,pillar);
                                else light(d*w,7,t);
                            }
                        }else if(school==2){
                            put(d*w,0,t,base);put(d*w,1,t,carved);light(d*w,2,t);
                            put(d*w,3,t,carved);
                        }else top(d*w,t,3+school%2);
                    }
                }
                if(school==4&&grand&&abs(t)<=w)put(d*w,8,t,plain);
                if(abs(t)>6){
                    put(t,0,d*w,base);
                    if(t%3==0){put(t,1,d*w,carved);light(t,2,d*w);}
                }
            }
            for(int e:new int[]{1,-1}){
                int x=w*d,z=w*e,h=grand?10:layout.rite.mini()?5:7;
                if(school==3){
                    obelisk(x,z,h+2);
                }else if(school==4){
                    column(x,z,h);put(x,h+1,z,marker);light(x,h+2,z);
                    if(grand){
                        for(int t:new int[]{1,-1}){
                            put(x,8,z+t,plain);put(x+t,8,z,plain);
                            put(x,9,z+t,carved);put(x+t,9,z,carved);
                        }
                    }
                    put(x+d,0,z,plain);put(x,0,z+e,plain);
                }else if(school==2){
                    // Two staggered eaves, black ridge, outward curling corners.
                    post(x,z,0,h,pillar);
                    for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
                        if(i==0||j==0)post(x+i,z+j,0,h-2,dye);
                        put(x+i,h-2,z+j,carved);put(x+i,h+1,z+j,carved);
                    }
                    for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++)if(max(abs(i),abs(j))==2)
                        put(x+i,h-3+(min(abs(i),abs(j))==2?1:0),z+j,carved);
                    for(int i:new int[]{-1,1}){
                        light(x+i,h,z);light(x,h,z+i);
                        put(x+i,h-1,z,dye);put(x,h-1,z+i,dye);
                    }
                    put(x,h+2,z,carved);put(x,h+3,z,marker);
                }else{
                    post(x,z,0,h,pillar);put(x,h+1,z,carved);light(x,h+2,z);
                    for(int i:new int[]{-1,1}){
                        post(x+i,z,0,h-3,base);post(x,z+i,0,h-3,base);
                        put(x+i,h-2,z,carved);put(x,h-2,z+i,carved);
                    }
                    put(x,h,z-e,marker);put(x,h-1,z-e,dye);put(x,h-1,z+e,dye);
                    if(school==1){
                        bar(x-2,h,z,x+2,h,z,wood);put(x,h+1,z,dye);
                    }else{
                        put(x+d,h+1,z,wood);put(x+2*d,h+2,z,carved);
                    }
                }
            }
            if(school==3)obelisk(d*w,0,grand?13:7);
            else if(school==4)column(d*w,0,7);
            else{
                top(d*w,0,grand?7:4);
                if(school==0)put(d*w,2,1,marker);
            }
        }
        if(covered){
            // The dark halls have a real roof. Edges remain open for exits and ranged play.
            int eave=school==3?7:8;
            for(int x=-w;x<=w;x++)for(int z=-w;z<=w;z++){
                int edge=max(abs(x),abs(z)),y=eave+(w-edge)/4;
                put(x,y,z,edge==w||x%5==0||z%5==0?base:wood);
                if((w-edge)%4==0)put(x,y-1,z,carved);
                if(edge==4&&(x==0||z==0))put(x,y-2,z,"glowstone");
            }
            for(int s:new int[]{-1,1})for(int t=-w;t<=w;t+=4){
                if(t>=-3&&t<=3)continue;
                post(s*w,t,0,eave-1,pillar);post(t,-w,0,eave-1,pillar);
            }
            for(int s:new int[]{-1,1}){
                post(s*4,w,0,eave-1,pillar);post(s*4,-w,0,eave-1,pillar);
            }
        }
        if(school==2)torii(-w,3,0);
        else if(school==3){
            for(int d:new int[]{-1,1})post(d*3,-w,0,5,carved);
            bar(-4,5,-w,4,5,-w,plain);sun(0,7,-w);
        }else{
            for(int d:new int[]{-1,1}){
                if(school==4)column(d*4,-w,5);
                else top(d*4,-w,6);
                put(d*2,0,-w,base);put(d*2,1,-w,marker);
            }
            bar(-4,5,-w,4,5,-w,wood);
            put(0,6,-w,carved);light(0,7,-w);
        }
        for(int s:new int[]{-1,1}){
            put(a*s,0,5,carved);light(a*s,1,5);
            put(a*s,0,-5,carved);light(a*s,1,-5);
        }
    }

    private void obelisk(int x,int z,int height){
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
            post(x+i,z+j,0,1,base);
            if(i==0||j==0)post(x+i,z+j,2,height-3,plain);
        }
        post(x,z,0,height,pillar);
        for(int k=3;k<height-2;k+=3){
            put(x,k,z-1,carved);put(x,k,z+1,carved);put(x-1,k,z,dye);put(x+1,k,z,dye);
        }
        put(x,height-1,z,"yellow_terracotta");put(x,height,z,"glowstone");
    }

    /** Silhouette behind the altar varies by deity and does not obstruct the combat floor. */
    private void dedication(){
        int z=-w-1;
        switch(id){
            case "thor":
                for(int s:new int[]{-1,1}){
                    int x=s*7;
                    post(x,z,0,6,wood);bar(x-2,6,z,x+2,8,z+1,base);
                    put(x,7,z+1,marker);put(x,9,z,carved);
                }break;
            case "odin":
                for(int s:new int[]{-1,1}){
                    for(int n=0;n<6;n++)bar(s*(n+2),6+n/2,z,s*(n+2),9+n,z,wood);
                    put(3*s,9,z+1,marker);light(3*s,10,z+1);
                }
                break;
            case "loki":case "veles":case "medusa":
                for(int s:new int[]{-1,1})for(int n=0;n<9;n++){
                    int x=(int)round(1.6*sin(n*.88))*s+6*s;
                    put(x,n,z,pillar);put(x+s,n,z,pillar);
                    if(n==8){put(x,9,z,carved);light(x,n,z+1);}
                }
                break;
            case "perun":case "stribog":case "fujin":case "raijin":
                for(int s:new int[]{-1,1}){
                    post(s*7,z,0,10,pillar);
                    for(int d=1;d<=4;d++)post(s*(7-d),z,6+(d&1),10,d%3==1?dye:"white_wool");
                    put(s*7,11,z,marker);
                }
                break;
            case "amaterasu":case "dazhbog":case "solar_scarab":case "ra":
                for(int x=-5;x<=5;x++)for(int y=-5;y<=5;y++){
                    double r=hypot(x,y);
                    if(r<=4.2||r<=5.2&&(x==0||y==0||abs(x)==abs(y)))
                        put(x,9+y,z,r<2.35?"orange_terracotta":r<3?"glowstone":"yellow_terracotta");
                }
                break;
            case "tsukuyomi":
                for(int x=-4;x<=4;x++)for(int y=-4;y<=4;y++)
                    if(hypot(x,y)<=4.5&&hypot(x-2,y-1)>3.8)put(x,9+y,z,"quartz_block");
                break;
            case "ares":case "tyr":case "valkyrie_trial":case "athena":
                for(int s:new int[]{-1,1}){
                    int x=7*s;
                    post(x,z,0,9,pillar);
                    for(int a=-2;a<=2;a++)for(int b=-2;b<=2;b++)if(a*a+b*b<=5)
                        put(x+a,6+b,z+1,a==0&&b==0?"glowstone":abs(a)+abs(b)>2?carved:dye);
                }
                break;
            case "zeus":case "poseidon":case "susanoo":
                for(int s:new int[]{-1,1}){
                    int x=8*s;post(x,z,0,12,pillar);
                    for(int d:new int[]{-1,1})post(x+2*d,z,6,10,plain);
                    bar(x-2,6,z,x+2,6,z,dye);
                }
                break;
            case "draugr_jarl":case "embalmed_guardian":case "anubis":case "hel":
            case "mountain_troll":case "minotaur":case "cyclops_smith":case "hades":
                for(int s:new int[]{-1,1})for(int n=3;n<=w;n++){
                    int h=max(3,8-n/2+random.nextInt(3));
                    post(n*s,z,0,h,base);post(n*s,z-1,0,h-1,carved);
                    if(n%4==0)light(n*s,h+1,z);
                }
                break;
            default:
                for(int s:new int[]{-1,1})for(int i=0;i<3;i++){
                    int x=(5+2*i)*s;int h=3+random.nextInt(3);
                    post(x,z,0,h,pillar);put(x,h+1,z,marker);light(x,h+2,z);
                }
        }
        if(layout.rite.has("oak")){
            post(5,2,0,4,"oak_log");
            for(int x=3;x<=7;x++)for(int k=0;k<=4;k++)if(abs(x-5)+abs(k-2)<4)
                put(x,5,k,"oak_leaves");
            put(5,6,2,"oak_leaves");
        }
        if(layout.rite.has("water")){
            for(int x:new int[]{-5,5})for(int k=1;k<=4;k++)put(x,-1,k,"water");
        }
    }
    private void functional(){
        for(Blueprint.Cell c:layout.cells){
            int x=c.offset.x,y=c.offset.y,z=c.offset.z;
            String name=c.block.equals("solid")?(c.role.equals("shade")?"oak_planks":carved):c.block;
            int mode=c.role.equals("center")?school:max(0,c.mode);
            if(c.role.equals("mirror"))mode=(mode+1)%4;
            if(c.role.equals("wind"))mode=c.index;
            if(c.role.equals("pool"))mode=0;
            if(c.role.equals("dark")||c.role.equals("fire")||c.role.equals("cup"))mode=1;
            if(c.role.equals("drums"))mode=1-mode;
            put(x,y,z,name,mode);
        }
        if(layout.rite.has("grove"))for(int s:new int[]{-1,1})for(int t:new int[]{-1,1})
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)put(6*s+x,3,5*t+z,"oak_leaves");
    }
    private void camp(){
        // A camp has a free centre and two separate exits. Its lean-to shelters a guide.
        String cloth=school==3?"orange_wool":school==4?"cyan_wool":"red_wool";
        bar(-3,-1,-5,3,-1,-1,wood);
        for(int s:new int[]{1,-1}){
            post(s*3,-5,0,4,pillar);
            post(s*3,-1,0,3,pillar);
            for(int n=1;n<5;n++)put(5*s,0,n-2,base);
            put(s*3,0,3,wood);put(s*3,1,3,marker);
            if(school==2)put(s*3,2,3,carved);
            else light(s*3,2,3);
        }
        for(int i=-4;i<=4;i++)for(int z=-6;z<=0;z++){
            int y=school==0||school==1?6-abs(i)/2:4+(z<=-4?1:0);
            put(i,y,z,school==3||school==4?(i%2==0?cloth:"white_wool"):school==2?carved:wood);
            if(i==-4||i==4)put(i,y-1,z,cloth);
        }
        bar(-3,0,-5,3,2,-5,type==0?base:wood);
        for(int i=-2;i<=2;i++)put(i,2,-5,i%2==0?dye:"glass");
        if(type==0){
            put(2,0,-4,school==0?"anvil":"crafting_table");
            put(-2,0,-4,base);put(-2,1,-4,"water_bowl",1);
        }else{
            put(-2,0,-4,"hay_block");put(2,0,-4,wood);light(2,1,-4);
            for(int x=-2;x<=2;x++)put(x,-1,3,"water");
        }
        if(school==2)torii(w-1,3,-1);
        for(int s:new int[]{1,-1}){
            post(s*3,-5,3,school==0||school==1?5:4,pillar);
            post(s*3,-1,3,school==0||school==1?4:3,pillar);
        }
        if(school==3)obelisk(-5,-4,7);
        if(school==4)column(-5,-4,5);
        if(school==0||school==1)top(-5,-4,4);
        put(0,0,1,base);light(0,1,1);
    }
}
