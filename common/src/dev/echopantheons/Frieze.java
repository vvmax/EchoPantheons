package dev.echopantheons;

import static java.lang.Math.*;

/** The approach through the southern gate frames a different landmark for
 * each encounter. Depth is measured towards the altar from the north edge.
 * Even the closest carving stops one block short of the playable square. */
final class Frieze {
    private static final int[] BOTH={-1,1};
    private static final String
        GLOW="glowstone", GOLD="yellow_terracotta", SUN="orange_terracotta",
        INK="black_terracotta", BONE="white_terracotta", ICE="light_blue_wool",
        RED="red_terracotta", FIRE="red_wool", BLOOD="nether_bricks", SKY="cyan_wool",
        LAPIS="blue_terracotta", SEA="cyan_terracotta", GRASS="green_terracotta",
        JADE="green_wool", LEAF="oak_leaves", THREAD="white_wool", SOOT="gray_wool",
        MARBLE="quartz_block", IRON="stone_bricks", RUST="brown_terracotta", BARK="oak_log",
        SAND="smooth_sandstone", ASH="light_gray_terracotta", SILVER="light_gray_wool";
    private final Monument plan;
    private final String base,wood,trim,pillar,dye,plain;
    private final int z;

    Frieze(Monument p){
        plan=p;base=p.base;wood=p.wood;trim=p.carved;pillar=p.pillar;dye=p.dye;plain=p.plain;
        z=-p.w-1;
    }
    private void put(int x,int y,int depth,String block){plan.put(x,y,z+depth,block);}
    private void line(int x,int end,int y,int d,String block){plan.bar(x,y,z+d,end,y,z+d,block);}
    private void post(int x,int y,int end,int d,String block){plan.post(x,z+d,y,end,block);}
    private void beam(int x,int y,int d,int far,String block){plan.bar(x,y,z+d,x,y,z+far,block);}
    private void lamp(int x,int y,int d){plan.light(x,y,z+d);}
    private void slab(int x,int y,int d,String material){put(x,y,d,material+"_slab");}
    private void stair(int x,int y,int d,String material,int side,boolean upper){
        plan.put(x,y,z+d,material+"_stairs",(side>0?1:0)+(upper?4:0));
    }
    /** A bevelled cylinder, one facing layer and a recessed stone core. */
    private void disc(int x,int y,int radius,int d,String edge,String face,String hub){
        for(int i=-radius;i<=radius;i++)for(int j=-radius;j<=radius;j++){
            int rr=i*i+j*j;
            if(rr>radius*(radius+1)-1)continue;
            boolean rim=rr>=(radius-1)*radius;
            put(x+i,y+j,d-1,base);
            put(x+i,y+j,d,rr==0?hub:rim?edge:face);
        }
    }
    private void gate(int half,int y,String shaft,String top){
        for(int s:BOTH){
            int x=s*half;
            post(x,0,y,1,shaft);put(x,0,1,base);put(x,y-1,1,trim);
            put(x-s,y-1,1,top);put(x,0,2,trim);
        }
        line(-half-1,half+1,y,1,top);
    }
    private void chain(int x,int y,int top){
        for(int n=y;n<=top;n++)put(x,n,1,(n&1)==0?"iron_bars":IRON);
    }
    void build(){
        switch(plan.id){
            case "thor":hammers();break;
            case "loki":mask();break;
            case "hel":halves();break;
            case "tyr":oath();break;
            case "odin":ravens();break;
            case "draugr_jarl":crypt();break;
            case "mountain_troll":crag();break;
            case "valkyrie_trial":feathers();break;
            case "veles":antlers();break;
            case "mokosh":loom();break;
            case "stribog":horns();break;
            case "dazhbog":wheel();break;
            case "perun":axes();break;
            case "leshy":copse();break;
            case "vodyanoy":weir();break;
            case "poludnitsa":harvest();break;
            case "fujin":wind();break;
            case "raijin":drums();break;
            case "tsukuyomi":crescent();break;
            case "susanoo":breakers();break;
            case "amaterasu":mirror();break;
            case "oni_chieftain":fangs();break;
            case "daitengu":fan();break;
            case "kappa_elder":basin();break;
            case "anubis":balance();break;
            case "sobek":jaws();break;
            case "sekhmet":mane();break;
            case "set":storm();break;
            case "ra":barque();break;
            case "embalmed_guardian":coffin();break;
            case "solar_scarab":scarab();break;
            case "sphinx_guardian":sphinx();break;
            case "ares":helm();break;
            case "athena":owl();break;
            case "poseidon":tridents();break;
            case "hades":hounds();break;
            case "zeus":thunderbolt();break;
            case "medusa":snakes();break;
            case "minotaur":labyrinth();break;
            case "cyclops_smith":kiln();break;
            default:throw new IllegalArgumentException(plan.id);
        }
    }
    private void hammers(){
        gate(4,5,pillar,wood);
        for(int s:BOTH){
            int x=7*s;
            post(x,0,11,0,pillar);post(x,1,6,1,RUST);
            for(int i=1;i<=5;i+=2)put(x,i,1,IRON);
            for(int i=-3;i<=3;i++){
                int edge=abs(i),y=edge==3?1:2;
                for(int h=-y;h<=y;h++){
                    beam(x+i,9+h,-1,0,plain);
                    put(x+i,9+h,1,edge==3?base:edge==2?IRON:abs(h)==2?SEA:INK);
                }
                if(edge==3){
                    stair(x+i,11,1,"stone_brick",i,false);
                    stair(x+i,7,1,"stone_brick",i,true);
                }
            }
            put(x,9,1,GLOW);put(x,10,1,ICE);put(x-s,9,1,ICE);put(x-s,8,1,ICE);
            put(x,8,1,ICE);put(x,12,0,trim);lamp(x,13,0);
            line(x-s,x+s,0,0,base);
        }
        put(0,6,1,trim);put(0,7,1,plan.marker);
    }
    private void mask(){
        gate(4,4,pillar,base);
        for(int y=5;y<=11;y++){
            int r=min(4,1+(y-5));
            line(-r,r,y,0,GRASS);line(-r,r,y,1,y==10?GOLD:JADE);
        }
        for(int s:BOTH){
            for(int i=0;i<4;i++){
                int x=s*(4+i),top=10+i;
                post(x,top-1,top+1,0,GOLD);
                put(x,top,1,SUN);
            }
            post(s*7,13,15,0,GOLD);put(s*6,15,0,BONE);
            put(s*3,9,1,INK);put(s*2,8,1,GLOW);put(s,8,1,INK);
            line(3*s,4*s,11,1,INK);put(2*s,10,1,INK);
            for(int n=0;n<3;n++)post(s*(6+n*2),0,3+n,0,n==1?GRASS:pillar);
            put(8*s,5,0,trim);lamp(8*s,6,0);
        }
        line(-1,1,6,1,INK);put(2,7,1,INK);
        post(0,8,10,2,GOLD);put(0,11,1,RED);
        put(0,12,0,GOLD);put(0,13,0,GLOW);
    }
    private void halves(){
        gate(3,4,INK,plain);
        for(int s:BOTH){
            int x=6*s;
            String top=s<0?BONE:INK,flank=s<0?SEA:BLOOD;
            post(x,0,9,0,flank);
            for(int a=-2;a<=2;a++)for(int y=1;y<=7;y++){
                boolean edge=abs(a)==2;
                put(x+a,y,0,edge?flank:top);
                if(!edge)put(x+a,y,1,y==2||y==6?flank:top);
            }
            line(x-1,x+1,8,0,flank);
            put(x,5,1,s<0?GLOW:ICE);line(x-1,x+1,4,1,s<0?LAPIS:SOOT);
            put(x+s,3,1,s<0?LAPIS:SOOT);
            for(int i=0;i<3;i++){
                int t=s*(9+i);
                post(t,0,3+i,0,base);post(t,4+i,6+i,0,flank);lamp(t,7+i,0);
            }
            for(int i=1;i<=3;i++)post(s*i,5,7,1,s<0?BONE:INK);
            put(s,6,2,s<0?SEA:BLOOD);put(2*s,6,2,s<0?ICE:GLOW);
        }
        post(0,5,7,1,plain);put(0,5,2,INK);
    }
    private void oath(){
        gate(4,4,plain,pillar);
        disc(-7,6,3,1,IRON,BLOOD,GLOW);
        post(-7,0,7,-1,pillar);post(-7,0,3,0,base);
        line(-9,-5,6,2,IRON);post(-7,4,8,2,IRON);put(-7,6,2,GOLD);
        post(6,0,11,0,pillar);post(6,1,10,1,SILVER);
        for(int y=2;y<10;y++)put(7,y,1,IRON);
        line(3,9,10,1,GOLD);
        for(int s:BOTH)put(6+3*s,9,1,SUN);
        post(6,11,13,1,RUST);put(6,14,1,GLOW);
        line(-5,5,10,0,pillar);
        chain(-3,6,10);chain(2,8,10);
        put(-3,5,1,GOLD);put(2,7,1,GOLD);
        post(-5,7,9,0,pillar);
    }
    private void ravens(){
        gate(4,5,pillar,base);
        post(0,6,13,1,pillar);post(0,13,16,1,IRON);
        line(-1,1,14,1,IRON);put(0,14,2,GLOW);
        line(-2,2,10,1,GOLD);
        for(int s:BOTH){
            int x=7*s;
            post(x,0,8,0,pillar);line(x-3,x+3,6,1,wood);
            for(int n=0;n<=6;n++){
                int u=s*(6+n);
                post(u,7+n/2,10+n/2,0,SOOT);
                post(u,7+n/2,9+n/2,1,n%2==0?INK:LAPIS);
                if(n>=3)post(u,11+n/2,12+n/2+(n&1),0,INK);
            }
            line(4*s,7*s,10,1,INK);line(4*s,7*s,11,1,INK);line(5*s,6*s,12,1,SOOT);
            put(s*5,11,1,GLOW);line(2*s,4*s,10,1,GOLD);put(s*4,9,1,RUST);
            for(int i:new int[]{7,9})put(i*s,6,1,GOLD);
            put(4*s,6,1,trim);lamp(4*s,7,1);
        }
    }
    private void crypt(){
        gate(3,4,plain,base);
        for(int s:BOTH)for(int n=3;n<=8;n++){
            int x=n*s,h=8-(n-2)/2;
            post(x,0,h,-1,base);post(x,0,h-1,0,trim);
            put(x,h,0,"grass_block");put(x,h+1,-1,"grass_block");
            if(n%2==0)stair(x,h+1,0,"stone_brick",s,false);
            if(n==5||n==7){post(x,0,3,1,plain);put(x,2,1,INK);lamp(x,4,1);}
        }
        disc(0,6,2,1,IRON,LAPIS,GLOW);post(0,5,7,2,SEA);
        put(0,6,2,ICE);
    }
    private void crag(){
        gate(3,4,base,trim);
        for(int s:BOTH)for(int i=3;i<10;i++){
            int h=(s>0?8:5)+((i*3)%5)-abs(6-i);
            post(s*i,0,h,0,base);post(s*i,0,h-1,-1,plain);
            post(s*i,0,h/2,1,trim);put(s*i,h+1,0,"grass_block");
            if(i%3==0){put(s*i,h+2,0,"oak_leaves");lamp(s*i,h/2+1,1);}
        }
        for(int x=-3;x<=3;x++)post(x,5,7-abs(x)/2,1,trim);
        for(int s:BOTH)put(s,6,1,GLOW);
        put(0,5,2,base);
    }
    private void feathers(){
        gate(3,5,pillar,plain);
        disc(0,7,2,1,GOLD,ICE,GLOW);
        for(int s:BOTH)for(int n=2;n<=9;n++){
            int y=6+(n-2)/2;
            post(s*n,y,y+3,0,plain);
            post(s*n,y,y+2,1,(n&1)==0?SILVER:THREAD);
            put(s*n,y+2,1,GOLD);
            if(n%2==1)post(s*n,y+3,y+5,1,THREAD);
            if(n==7||n==3)post(s*n,0,y-1,0,pillar);
        }
    }

    private void antlers(){
        gate(4,5,BARK,wood);
        line(-4,4,6,1,wood);
        for(int s:BOTH){
            for(int i=1;i<=9;i++){
                int h=6+(i-1)/2;
                post(i*s,h,h+1,0,BARK);put(i*s,h+1,1,BONE);
                if(i%3==0){
                    post(i*s,h+1,h+3+i/4,0,BARK);put((i-1)*s,h+3+i/4,0,BONE);
                }
                if(i>=6)post(s*i,0,9-i/2,0,trim);
            }
            line(2*s,4*s,7,1,BARK);
            line(s,2*s,8,1,BARK);put(s,7,1,GLOW);
            put(6*s,5,0,LEAF);put(8*s,6,0,LEAF);
            post(s*5,0,2,1,BARK);put(s*5,3,1,plan.marker);
        }
        post(0,6,9,1,RUST);put(0,6,2,INK);
    }
    private void loom(){
        gate(5,4,BARK,wood);
        line(-7,7,11,0,wood);line(-7,7,12,0,BARK);
        for(int s:BOTH){
            post(s*6,0,13,0,BARK);put(s*6,14,0,trim);lamp(s*6,15,0);
            post(s*7,1,7,0,wood);put(s*7,0,0,base);
            for(int n=1;n<4;n++){
                int y=9-n;
                line(s*7,s*9,y,0,n==2?FIRE:THREAD);
            }
            post(s*8,0,9,0,pillar);put(s*8,9,0,THREAD);
            line(s*5,s*6,3,1,BARK);
        }
        for(int i=-5;i<=5;i++){
            int u=abs(i);
            for(int y=5;y<=11;y++){
                int r=u+abs(y-8);
                put(i,y,0,r==1||r==3||u==4&&r%2==1?FIRE:r==0||r==5?GOLD:THREAD);
            }
            if(u%2==1)put(i,5,1,RED);
        }
        line(-5,5,11,1,wood);put(0,11,1,GLOW);put(0,8,1,SUN);
    }
    private void horns(){
        gate(3,5,pillar,base);
        for(int s:BOTH){
            int x=5*s;
            post(x,0,6,0,BARK);
            line(x-s,x+s,3,0,dye);
            for(int i=2;i<=10;i++){
                int h=6+(i-2)*(i-2)/18;
                int r=i<6?1:i<9?2:3;
                post(i*s,h-r+1,h+r,0,wood);
                post(i*s,h-r+1,h+r-1,1,i==6||i>=9?GOLD:BONE);
                put(i*s,h+r,1,i==10?SUN:ASH);
            }
            post(10*s,8,12,1,RED);
            put(s*5,7,1,GLOW);
            post(11*s,9,13,0,GOLD);
            put(s*7,0,0,base);put(s*7,1,0,plan.marker);
        }
        line(-2,2,6,1,GOLD);put(0,6,1,RED);
    }
    private void wheel(){
        gate(4,5,pillar,wood);
        disc(0,9,4,1,GOLD,SUN,GLOW);
        for(int s:BOTH){
            for(int i=-4;i<=4;i+=2){
                int j=5-abs(i)/2;
                if(abs(i)==4)j=3;
                put(j*s,9+i,0,SUN);put(j*s,9+i,1,GOLD);
            }
            post(6*s,0,8,0,pillar);put(6*s,8,0,RED);lamp(6*s,9,0);
            for(int x=7;x<11;x++){
                int h=9-(x-6);
                post(s*x,0,h-2,0,x%2==0?BARK:plain);
                put(s*x,h-1,0,RED);stair(s*x,h,0,"spruce",s,false);
            }
            line(s,3*s,9,2,RED);
            post(0,8,10,2,GLOW);
            for(int t:BOTH)put(2*s,9+t*2,2,GLOW);
        }
        post(0,13,15,0,SUN);put(0,15,0,GLOW);
    }
    private void axes(){
        gate(4,6,pillar,wood);
        for(int s:BOTH){
            int x=s*8;
            post(x,0,13,0,BARK);post(x,0,12,1,wood);put(x,13,0,trim);lamp(x,14,0);
            for(int y=1;y<=7;y+=3)put(x,y,1,RED);
            for(int n=1;n<=5;n++){
                int u=x+n*s,r=n==5?2:n==4?3:n<=2?1:2;
                post(u,9-r,9+r,0,base);post(u,9-r,9+r,1,n==5?SILVER:n==4?IRON:LAPIS);
                if(n==3)put(u,9,1,GLOW);
            }
            line(x-2*s,x,9,1,IRON);put(x-s,10,1,trim);put(x-s,8,1,trim);
            post(s*4,7,11,1,BARK);post(s*4,9,10,2,RED);
            put(s*4,12,1,plan.marker);
            for(int i=1;i<=3;i++){
                put(i*s,7,1,i==2?RED:BARK);
                put(i*s,8,1,i==2?THREAD:RED);
            }
        }
        post(0,7,9,1,BARK);put(0,8,1,GOLD);put(0,9,1,GLOW);
    }
    private void copse(){
        gate(4,4,BARK,trim);
        for(int s:BOTH){
            post(s*6,0,10,0,BARK);post(s*7,0,7,0,BARK);
            line(s*5,s*10,5,0,BARK);
            post(s*9,0,6,0,BARK);post(s*3,5,9,0,BARK);
            for(int n=1;n<=9;n++){
                int h=9+((n+n/2)%3);
                post(s*n,8,h,0,LEAF);
                if(n%2==0)post(s*n,7,h-1,1,LEAF);
                if(n%3==0)post(s*n,6,8,1,BARK);
            }
            line(s*3,s*6,6,0,BARK);post(s*4,0,6,1,BARK);
            post(5*s,0,3,0,LEAF);put(s*4,5,1,GLOW);
        }
        post(0,5,11,0,LEAF);
        for(int x=-2;x<=2;x++)post(x,5,8,1,BARK);
        put(0,6,2,GRASS);put(-1,6,1,GLOW);put(1,6,1,GLOW);
        put(0,5,1,GRASS);
    }
    private void weir(){
        gate(4,5,BARK,wood);
        for(int s:BOTH){
            int x=7*s;
            post(x,0,6,-1,base);post(x,0,4,1,wood);
            for(int u=-3;u<=3;u++)for(int v=-3;v<=3;v++){
                int r=u*u+v*v;
                if(r>13)continue;
                if(r>=8||u==0||v==0||abs(u)==abs(v)){
                    put(x+u,5+v,0,r>=8?BARK:plain);
                    if(r==9||r==0)put(x+u,5+v,1,r==0?GLOW:IRON);
                }
            }
            line(4*s,10*s,1,0,trim);
            put(5*s,1,1,base);lamp(s*5,2,1);
            line(s,3*s,6,1,SEA);
        }
        put(0,6,1,GLOW);put(0,7,1,plan.marker);
    }
    private void harvest(){
        gate(4,4,pillar,plain);
        for(int s:BOTH){
            for(int n=5;n<=10;n++){
                int x=n*s,h=n%2==0?6:9;
                post(x,0,h-3,0,"hay_block");put(x,1,1,RUST);put(x,2,1,FIRE);
                post(x,h-2,h,0,GOLD);
                put(x+s,h-1,0,SUN);
                if(n%2==0)put(x,h-2,1,GLOW);
            }
            post(4*s,5,9,1,wood);
            line(2*s,4*s,8,1,GOLD);
        }
        disc(0,7,2,1,GOLD,SUN,GLOW);
        line(-3,3,4,1,RED);
        for(int x=-3;x<=3;x+=2)put(x,5,1,THREAD);
    }

    private void torii(int h){
        int span=4;
        for(int s:BOTH){
            int x=s*span;
            post(x,0,h,1,RED);put(x,0,1,plain);put(x,1,1,BLOOD);
            stair(x+s,h-1,1,"dark_oak",s,true);
            put(x,h-2,2,wood);put(x,h-1,2,plan.marker);
            put(x+2*s,h+1,1,BLOOD);
            slab(x+3*s,h+1,1,"nether_brick");
        }
        line(-6,6,h-2,1,dye);line(-6,6,h,1,wood);line(-5,5,h+1,1,BLOOD);
        put(0,h-1,1,wood);put(0,h-2,2,GOLD);
    }
    private void wind(){
        torii(6);
        for(int s:BOTH){
            int x=s*6;
            post(x,0,7,0,wood);post(x,7,9,0,SEA);
            disc(x,10,3,1,JADE,GRASS,GLOW);
            line(x-s*2,x+s,12,1,THREAD);
            post(x+s*2,9,11,1,THREAD);
            line(x-s,x+s,8,1,THREAD);
            put(x-s,9,1,THREAD);put(x,9,1,THREAD);
            for(int i=1;i<=5;i++){
                put(i*s,9,0,SEA);put(i*s,8,0,JADE);
            }
            put(9*s,0,0,plain);post(9*s,1,3,0,dye);lamp(9*s,4,0);
        }
        post(0,7,10,0,wood);line(-2,2,10,1,THREAD);
        put(0,11,0,base);put(0,12,0,plan.marker);
    }
    private void drums(){
        torii(5);
        for(int i=-2;i<=2;i++){
            int x=i*5,y=13-i*i*3/2;
            if(i!=0){
                post(x,0,y,0,wood);
                post(x,0,3,1,RED);put(x,3,1,GOLD);
            }else post(0,6,y,0,dye);
            disc(x,y,2,1,BLOOD,BONE,FIRE);
            for(int d:BOTH){
                put(x+d,y+d,1,RED);put(x+d,y-d,1,RED);
                put(x,y+2*d,1,GOLD);put(x+2*d,y,1,GOLD);
            }
        }
        for(int s:BOTH){
            line(s,5*s,11,-1,dye);line(5*s,10*s,8,-1,dye);
            put(s*5,7,1,GOLD);put(s*5,6,1,GLOW);
        }
    }
    private void crescent(){
        torii(6);
        for(int x=-5;x<=5;x++)for(int y=-4;y<=5;y++){
            double moon=hypot(x,y),shade=hypot(x-2,y-1);
            if(moon>5.2||shade<=4.2)continue;
            put(x,10+y,0,LAPIS);
            put(x,10+y,1,moon<=4.5?MARBLE:ICE);
        }
        post(0,6,8,0,plain);
        for(int s:BOTH){
            int x=8*s;
            post(x,0,5,0,wood);post(x,5,7,0,RED);put(x,8,0,GLOW);put(x,9,0,BLOOD);
            line(x-1,x+1,9,0,BLOOD);slab(x,10,0,"nether_brick");
            line(x-s*2,x,6,1,RED);
            put(x-s*2,6,0,wood);put(x-s*2,7,1,plan.marker);
        }
        post(3,8,10,1,"oak_fence");put(3,9,1,GLOW);put(3,8,1,BLOOD);
    }
    private void breakers(){
        torii(6);
        for(int s:BOTH)for(int n=5;n<=12;n++){
            int x=n*s,h=n<=9?n-1:16-n;
            post(x,0,h,0,LAPIS);
            post(x,0,h/2,1,SEA);post(x,h/2+1,h-1,1,SKY);put(x,h,1,THREAD);
            if(n==9){line(s*7,x,9,1,ICE);line(s*6,x-s,10,1,THREAD);put(6*s,9,1,THREAD);}
            if(n%3==0)put(x,h/2,1,GLOW);
        }
        post(0,6,9,1,INK);
        post(0,10,14,1,SILVER);post(1,10,13,1,ICE);
        line(-2,2,9,2,GOLD);put(0,9,2,GLOW);
        put(-1,14,1,SILVER);put(-1,15,1,THREAD);
    }
    private void mirror(){
        torii(5);
        disc(0,10,4,1,GOLD,SUN,GLOW);
        disc(0,10,2,2,BONE,MARBLE,GOLD);
        for(int s:BOTH){
            for(int n=5;n<=10;n++){
                int x=s*n,h=13-(n%3)*2;
                post(x,0,h,0,n%2==1?wood:RED);
                post(x,4,h-1,1,n%2==1?GOLD:SUN);
                if(n%2==0)put(x,h,1,GLOW);else put(x,h,1,RED);
                stair(x,h+1,0,"nether_brick",s,false);
            }
            for(int n=11;n<=14;n++){
                int x=s*n;
                post(x,0,18-n,0,RED);put(x,19-n,0,BLOOD);put(x,20-n,0,plan.marker);
            }
        }
        put(0,15,0,GOLD);put(0,16,0,GLOW);
    }
    private void fangs(){
        gate(4,4,wood,BLOOD);
        for(int s:BOTH){
            int x=s*7;
            post(x,0,9,0,wood);post(x,0,9,1,INK);
            for(int y=3;y<=9;y++)for(int n:new int[]{-1,1})put(x+n,y,1,y%2==0?IRON:SOOT);
            line(x-1,x+1,9,1,GOLD);
            line(s,4*s,5,0,RED);
            post(s*4,4,10,0,RED);post(s*4,9,11,1,GOLD);put(s*5,11,1,BONE);put(s*5,12,1,BONE);
        }
        for(int y=5;y<=10;y++){
            int r=y==5||y==10?2:3;
            line(-r,r,y,0,wood);line(-r,r,y,1,FIRE);
        }
        line(-2,2,6,1,INK);
        for(int s:BOTH){
            put(2*s,8,1,GLOW);put(s,8,1,INK);put(2*s,9,1,INK);
            put(2*s,6,1,BONE);put(2*s,5,1,BONE);
        }
        post(0,7,8,2,RED);
    }
    private void fan(){
        gate(4,4,wood,BLOOD);
        for(int x=-8;x<=8;x++){
            int v=abs(x),top=12-v/3;
            post(x,5+v/2,top,0,wood);
            for(int y=5+v/2;y<=top;y++){
                boolean rib=v==0||v==y-5||v==(y-4)*2;
                put(x,y,1,rib?GOLD:y>=top-1?FIRE:RED);
            }
        }
        post(0,4,8,2,GOLD);put(0,6,2,GLOW);
        for(int s:BOTH){
            post(s*7,0,8,0,pillar);put(s*7,7,1,GOLD);
            post(5*s,0,4,0,RED);put(5*s,5,0,BLOOD);lamp(5*s,6,0);
        }
    }
    private void basin(){
        gate(4,4,dye,wood);
        for(int s:BOTH){
            line(2*s,5*s,5,1,JADE);line(3*s,5*s,6,1,GRASS);
            line(2*s,6*s,7,1,GRASS);line(4*s,6*s,8,1,JADE);
            line(5*s,7*s,9,1,GOLD);
            post(7*s,0,5,0,plain);put(7*s,6,0,GLOW);
            line(6*s,8*s,7,0,BLOOD);put(7*s,8,0,BLOOD);
            post(7*s,1,4,1,RED);
            post(5*s,4,8,0,pillar);
        }
        line(-2,2,5,1,GRASS);line(-3,3,6,1,GOLD);
        line(-3,3,7,1,SEA);line(-4,4,8,1,SKY);
        put(0,8,1,GLOW);line(-2,2,8,2,ICE);
    }

    private void balance(){
        gate(3,4,INK,plain);
        line(-10,10,6,2,GOLD);
        line(-10,10,7,1,LAPIS);
        post(0,4,7,1,INK);put(0,6,2,GLOW);put(0,5,2,SUN);
        for(int s:BOTH){
            int x=7*s;
            post(x,0,9,0,pillar);put(x,9,0,LAPIS);put(x,10,0,GOLD);
            post(x,0,6,1,INK);line(x-1,x+1,1,1,plain);
            for(int t:BOTH){
                int a=x+t*2;
                post(a,3,5,2,"iron_bars");put(a,3,2,GOLD);
            }
            line(x-2,x+2,2,2,GOLD);line(x-1,x+1,1,2,SUN);
            put(x,1,2,GLOW);
            post(10*s,0,5,0,plain);put(10*s,4,0,dye);
            put(10*s,6,0,trim);put(10*s,7,0,plan.marker);
        }
        // Feather on the left pan, heart on the right.
        put(-8,3,2,BONE);put(-7,3,2,BONE);put(-7,4,2,THREAD);put(-6,4,2,THREAD);put(-6,5,2,BONE);
        put(7,3,2,FIRE);line(6,8,4,2,RED);put(6,5,2,FIRE);put(8,5,2,FIRE);
    }
    private void jaws(){
        gate(5,7,pillar,base);
        for(int s:BOTH){
            for(int n=5;n<=11;n++){
                int x=s*n,h=n==6||n==9?10:9;
                post(x,0,h,0,GRASS);post(x,1,h-1,1,n%3==0?SEA:JADE);
                put(x,0,1,trim);put(x,5,1,GRASS);put(x,7,1,GRASS);
                if(n%2==0){
                    put(x,4,1,BONE);put(x,6,1,BONE);
                }
            }
            put(6*s,9,1,GOLD);put(6*s,8,1,GLOW);put(6*s,7,1,INK);
            line(s,4*s,8,1,JADE);line(2*s,5*s,9,0,GRASS);
            for(int n=1;n<5;n++){
                put(n*s,7,2,BONE);put(n*s,6,1,INK);
                if(n%2==0)put(n*s,6,2,MARBLE);
            }
            put(s*3,8,1,INK);
            post(s*4,0,2,1,BONE);put(4*s,3,1,MARBLE);
        }
        post(0,7,8,1,GRASS);put(0,7,2,GOLD);
    }
    private void mane(){
        gate(4,5,pillar,plain);
        disc(0,10,4,1,SUN,GOLD,RED);
        for(int s:BOTH){
            int x=s*5;
            post(x,0,10,0,trim);post(x,9,11,1,SUN);
            line(s*3,s*5,12,1,RED);
            put(2*s,10,1,INK);put(s,10,1,GLOW);put(2*s,9,1,RED);
            line(s,s*2,8,2,BONE);put(s,7,2,BONE);
            for(int n=6;n<=10;n++){
                int u=n*s,h=12-n/2;
                post(u,0,h,0,base);
                put(u,3,1,LAPIS);put(u,4,1,plain);
                if(n%2==0){post(u,5,h,1,RED);put(u,h+1,0,GLOW);}
                else put(u,h,1,SUN);
            }
        }
        post(0,8,10,2,SUN);put(0,8,2,INK);
        line(-3,3,6,1,RED);put(0,6,1,GOLD);
    }
    private void storm(){
        gate(4,5,base,LAPIS);
        for(int s:BOTH){
            int x=s*3;
            post(x,6,12,0,INK);post(x,9,13,1,RED);line(x,x+s,13,1,INK);
            post(x+s,11,12,1,RED);put(x,14,1,GOLD);
            line(s,3*s,7,1,RED);line(s,3*s,8,1,INK);line(s,2*s,9,1,RED);put(2*s,8,1,GLOW);
            for(int n=5;n<=11;n++){
                int u=n*s,h=6+(n-2)%4;
                post(u,0,h,0,n%2==0?RED:SAND);put(u,h,0,GOLD);
                for(int y=1;y<h;y++)if((y+n)%4==0)put(u,y,1,INK);
            }
            post(10*s,0,12,0,trim);put(10*s,13,0,INK);lamp(10*s,14,0);
        }
        post(0,6,10,1,RED);post(0,6,8,2,INK);
        line(-2,2,10,1,INK);put(0,10,1,GOLD);
    }
    private void barque(){
        gate(5,5,base,LAPIS);
        disc(0,11,4,1,SUN,GOLD,GLOW);
        for(int s:BOTH){
            for(int n=1;n<=13;n++){
                int x=n*s,h=5+max(0,n-7)*max(0,n-7)/6;
                post(x,h,h+2,0,wood);put(x,h,1,LAPIS);put(x,h+1,1,n%2==0?GOLD:SUN);
                if(n==5||n==10)post(x,0,h-1,0,pillar);
                if(n>=8){put(x,h+2,1,GOLD);put(x,h-1,1,LAPIS);}
            }
            post(s*13,10,14,0,LAPIS);
            line(12*s,14*s,14,1,GOLD);put(s*13,14,1,GLOW);put(s*12,13,1,RED);
            post(s*8,0,7,0,pillar);
            for(int u=5;u<=9;u++){
                int y=12-(u-4)/2;
                post(u*s,y-1,y,0,SUN);
                put(u*s,y,1,GOLD);put(u*s,y-1,1,LAPIS);
            }
            line(4*s,6*s,10,0,GOLD);
        }
        put(0,6,1,GOLD);put(0,7,1,GOLD);
        post(0,8,12,2,LAPIS);line(-1,1,12,2,RED);put(0,13,2,GOLD);
        put(0,12,2,GLOW);put(0,15,0,GOLD);put(0,16,0,RED);
    }
    private void coffin(){
        gate(3,5,base,plain);
        for(int s:BOTH){
            int x=s*6;
            for(int i=-2;i<=2;i++){
                int edge=Math.abs(i);
                post(x+i,0,10-edge,0,trim);
                for(int y=1;y<=9-edge;y++){
                    boolean in=edge<2||y>3;
                    if(in)put(x+i,y,1,y%2==0?SAND:BONE);
                }
                put(x+i,10-edge,1,GOLD);
                if(edge==2)post(x+i,4,8,1,LAPIS);
            }
            line(x-1,x+1,6,1,LAPIS);
            put(x-1,8,1,INK);put(x+1,8,1,INK);put(x,8,2,GOLD);
            post(x,4,5,2,RED);
            line(x-2,x+2,0,1,base);put(x,10,1,GLOW);
            put(s*3,6,1,trim);lamp(s*3,7,1);
        }
        line(-3,3,5,2,LAPIS);
        put(0,6,1,trim);put(0,7,1,plan.marker);
    }
    private void scarab(){
        gate(4,5,pillar,dye);
        disc(0,7,2,1,GOLD,SEA,GLOW);
        disc(0,11,2,1,SUN,GOLD,GLOW);
        post(0,5,9,2,INK);
        for(int s:BOTH){
            for(int n=3;n<=9;n++){
                int u=n*s,h=6+n/2;
                post(u,h-1,h+1,0,LAPIS);
                put(u,h+1,1,GOLD);put(u,h,1,n%2==0?SKY:SEA);
                put(u,h-1,1,n%2==0?SEA:LAPIS);
                if(n==7||n==4)post(u,0,h-1,-1,plain);
            }
            for(int i=1;i<4;i++){put(s*i,9,0,INK);put(s*i,9,1,SUN);}
            post(s*7,0,3,1,trim);put(7*s,3,1,dye);lamp(7*s,4,1);
        }
    }
    private void sphinx(){
        gate(4,4,trim,plain);
        for(int y=5;y<=12;y++){
            int r=min(5,min(2+y-5,14-y));
            line(-r,r,y,0,plain);
            for(int i=-r;i<=r;i++)put(i,y,1,abs(i)>2?y%2==0?LAPIS:GOLD:abs(i)==2?GOLD:wood);
        }
        line(-3,3,10,1,LAPIS);put(0,10,2,GOLD);put(0,11,2,GLOW);
        post(0,7,9,2,plain);put(0,6,2,GOLD);
        for(int s:BOTH){
            put(2*s,9,1,INK);put(s,9,1,INK);
            post(5*s,0,7,0,base);line(5*s,9*s,0,1,trim);
            for(int i=6;i<=9;i++){
                post(i*s,1,4,0,base);post(i*s,1,2,1,plain);
                put(i*s,1,2,i%2==0?trim:plain);
                stair(i*s,3,1,"sandstone",s,false);
            }
            put(s*7,5,0,plan.marker);put(s*7,6,0,GLOW);
        }
    }

    private void helm(){
        gate(4,4,pillar,plain);
        for(int y=5;y<=11;y++){
            int u=y>=10?13-y:4;
            line(-u,u,y,0,plain);
            for(int x=-u;x<=u;x++){
                int a=abs(x);
                put(x,y,1,y==8&&a<=3||y<8&&a<2?INK:y<=6&&a<=2?INK:GOLD);
            }
        }
        post(0,7,9,2,SUN);
        post(0,10,14,1,FIRE);
        line(-2,2,13,1,RED);line(-1,1,12,1,FIRE);line(-1,1,14,1,FIRE);
        for(int s:BOTH){
            post(s*7,0,12,0,wood);post(s*7,12,14,0,IRON);
            line(s*6,s*8,12,0,SILVER);
            disc(s*7,5,2,1,GOLD,BLOOD,GLOW);
            put(s*3,8,1,GLOW);post(s*3,5,7,2,SUN);
            post(s*4,5,8,0,base);
        }
    }
    private void owl(){
        gate(4,4,pillar,plain);
        line(-4,4,5,1,wood);line(-4,4,6,1,GOLD);
        post(0,7,11,0,wood);
        for(int s:BOTH){
            disc(s*3,9,2,1,INK,BONE,GLOW);
            put(s*3,10,1,GOLD);put(s*3,8,1,GOLD);
            for(int i=1;i<=5;i++){
                int h=11+(i-1)/2;
                post(i*s,h,h+1,0,plain);put(i*s,h,1,GOLD);
            }
            line(s,4*s,7,0,pillar);
            for(int i=6;i<=9;i++){
                int h=16-i;
                post(i*s,h-4,h,0,plain);post(i*s,h-4,h,1,i%2==0?LAPIS:SEA);
                put(i*s,h,1,trim);put(i*s,h-4,1,GOLD);
            }
            post(s*7,0,8,0,base);
            line(s,3*s,5,2,trim);put(s*2,5,2,GOLD);
        }
        post(0,7,10,1,GOLD);put(0,8,2,SUN);put(0,7,2,SUN);
    }
    private void tridents(){
        gate(5,5,pillar,plain);
        for(int s:BOTH){
            int x=8*s;
            post(x,0,13,0,SEA);post(x,0,14,1,SEA);
            post(x,9,13,1,SKY);put(x,14,1,ICE);
            line(x-3,x+3,7,1,GOLD);
            line(x-2,x+2,6,1,SEA);put(x,7,1,GLOW);
            for(int t:BOTH){
                post(x+3*t,7,11,0,pillar);post(x+3*t,8,12,1,SKY);
                put(x+3*t,12,1,ICE);put(x+2*t,11,1,ICE);
            }
            for(int i=0;i<5;i++){
                int h=4-i/2;
                post(s*(9+i),0,h,0,LAPIS);
                put(s*(9+i),h,1,ICE);put(s*(9+i),h-1,1,SKY);
            }
        }
        disc(0,7,2,1,SEA,ICE,GLOW);
    }
    private void hounds(){
        gate(4,4,INK,base);
        for(int i=-1;i<=1;i++){
            int x=i*7,y=5-abs(i);
            if(i!=0){
                post(x,0,6,0,BLOOD);line(x-2,x+2,0,1,INK);
                for(int s:BOTH)post(x+s,0,3,1,BLOOD);
            }
            for(int v=0;v<=2;v++){
                int w=v==0?1:2;
                line(x-w,x+w,y+v,1,INK);line(x-w,x+w,y+v,0,BLOOD);
            }
            put(x,y,2,SOOT);put(x,y+1,2,INK);
            for(int s:BOTH){
                put(x+s,y+1,1,GLOW);
                put(x+2*s,y+3,1,INK);put(x+s,y,2,BONE);
            }
        }
        line(-9,9,7,0,BLOOD);
        for(int s:BOTH){post(4*s,4,7,1,base);put(4*s,4,2,RED);put(4*s,5,2,GLOW);}
    }
    private void thunderbolt(){
        gate(4,5,pillar,plain);
        for(int s:BOTH){
            for(int i=2;i<=12;i++){
                int y=7+(i-2)/2;
                post(s*i,y-2,y+2,0,LAPIS);
                post(s*i,y-1,y+1,1,i%2==0?plain:trim);
                put(s*i,y+2,1,GOLD);put(s*i,y-2,1,SEA);
                if(i%2==0){
                    put(s*i,y+3,0,plain);
                    put(s*i,y-3,0,base);
                }
                if(i==5||i==11)post(s*i,0,y,0,pillar);
            }
            post(s*13,0,9,0,pillar);put(s*13,9,0,trim);lamp(s*13,10,0);
            line(s,4*s,8,1,LAPIS);
        }
        for(int y=4;y<=15;y++){
            int x=y>=10?(y-10)-2:y-7;
            line(x,x+1,y,1,GOLD);put(x,y,2,y%3==0?GLOW:"yellow_wool");
        }
        line(-2,3,9,1,GOLD);line(-2,3,10,1,SUN);
        line(-2,3,9,2,"yellow_wool");put(0,9,2,GLOW);
    }
    private void snakes(){
        gate(3,5,pillar,plain);
        for(int s:BOTH)for(int n=0;n<3;n++){
            int h=n==1?11:8,center=s*(4+n*3),prev=center;
            for(int y=0;y<=h;y++){
                int x=center+s*(int)Math.round(sin(y*.94+n)*.92);
                line(prev,x,y,0,GRASS);
                put(x,y,1,y%3==1?JADE:SEA);
                prev=x;
            }
            line(prev-s,prev+s,h,1,JADE);line(prev-s,prev+s,h+1,1,GRASS);
            put(prev-s,h,1,GLOW);put(prev,h-1,1,SEA);put(prev,h-1,2,RED);put(prev-s,h-1,2,FIRE);
        }
        post(0,6,10,1,GRASS);disc(0,8,2,1,INK,GOLD,GRASS);
        put(0,8,2,INK);
    }
    private void labyrinth(){
        gate(4,4,pillar,plain);
        for(int s:BOTH){
            int x=s*8;
            for(int i=-3;i<=3;i++)post(x+i,0,8,0,base);
            String[] maze={"#######","#.....#","#.###.#","#.#...#","#.#####","#......","#######"};
            for(int i=0;i<7;i++)for(int j=0;j<7;j++)
                put(x+(i-3)*s,7-j,1,maze[j].charAt(i)=='#'?wood:RUST);
            put(x,4,1,GLOW);
            for(int i=1;i<=5;i++){
                int y=8+max(0,i-3);
                post(i*s,y,y+1,0,wood);
                put(i*s,y,1,BONE);put(i*s,y+1,1,GOLD);
            }
            post(5*s,10,13,0,BONE);post(s,7,8,1,INK);put(s,7,1,GLOW);
        }
        for(int y=5;y<=9;y++)line(-2,2,y,0,RUST);
        post(0,5,9,1,INK);line(-1,1,5,1,GOLD);
    }
    private void kiln(){
        gate(4,4,IRON,BLOOD);
        for(int s:BOTH){
            int x=7*s;
            for(int i=-2;i<=2;i++){
                int height=11-2*abs(i);
                post(x+i,0,height,0,base);post(x+i,0,height-2,1,BLOOD);
                if(abs(i)<2){
                    post(x+i,1,4,1,RED);post(x+i,1,3,2,"iron_bars");
                    put(x+i,2,1,GLOW);put(x+i,3,1,SUN);
                }
                put(x+i,height,0,IRON);
            }
            line(x-2,x+2,5,2,IRON);
            line(3*s,5*s,7,0,INK);put(s*4,7,1,GOLD);
            post(x,7,10,1,IRON);
        }
        disc(0,7,3,1,BLOOD,SUN,GLOW);
        line(-2,2,7,2,BONE);put(0,7,2,GLOW);
        put(0,8,2,GOLD);put(0,6,2,GOLD);
    }
}
