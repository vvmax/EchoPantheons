package dev.echopantheons;

import static java.lang.Math.*;

/** Ten workshops, gardens and way stations. Local +Z points towards the
 * traveller. Keep the centre line from the map to the host level and dry. */
final class Settlement {
    private static final int[] BOTH={-1,1};
    private final Monument plan;
    private final String base,wood,trim,pillar,dye,marker,plain;

    Settlement(Monument p){
        plan=p;base=p.base;wood=p.wood;trim=p.carved;pillar=p.pillar;
        dye=p.dye;marker=p.marker;plain=p.plain;
    }
    void build(){
        entry();
        switch(plan.school){
            case 0:if(plan.type==0)smithy();else rookery();break;
            case 1:if(plan.type==0)hearth();else mill();break;
            case 2:if(plan.type==0)cherry();else pool();break;
            case 3:if(plan.type==0)scribe();else skiff();break;
            case 4:if(plan.type==0)vineyard();else library();break;
            default:throw new IllegalArgumentException(plan.id);
        }
    }
    private void put(int x,int y,int z,String id){plan.put(x,y,z,id);}
    private void bar(int x,int y,int z,int u,int v,int w,String id){plan.bar(x,y,z,u,v,w,id);}
    private void post(int x,int z,int y,int top,String id){plan.post(x,z,y,top,id);}
    private void lamp(int x,int y,int z){plan.light(x,y,z);}
    private void bowl(int x,int y,int z){plan.put(x,y,z,"water_bowl",1);}
    private void stair(int x,int y,int z,String id,int facing){plan.put(x,y,z,id+"_stairs",facing);}
    private void slab(int x,int y,int z,String id){plan.put(x,y,z,id+"_slab");}
    private void cap(int x,int y,int z,String id){plan.put(x,y,z,id+"_slab",8);}
    // Stair metadata encodes the direction of the high end. Bit 2 inverts it.
    private static final int E=0,W=1,N=3,UP=4;
    private int in(int side){return side>0?W:E;}
    private void entry(){
        for(int x=-2;x<=2;x++)for(int z=3;z<=7;z++)
            if(abs(x)<2||z>=6)put(x,-1,z,abs(x)==2?trim:x==0?plan.school<3?wood:plain:base);
        for(int s:BOTH){
            int x=s*3;
            put(x,-1,7,base);put(x,0,7,pillar);
            if(s<0)put(x,1,7,marker);else lamp(x,1,7);
            put(x,-1,6,base);
            put(2*s,-1,6,dye);
        }
    }
    /** Timber hammer trusses, a firebox with an iron grille and an offset flue. */
    private void smithy(){
        bar(-4,-1,-6,4,-1,0,plain);
        bar(-4,0,-6,4,3,-6,wood);
        bar(-3,4,-6,3,4,-6,base);
        for(int s:BOTH){
            for(int z=-6;z<=0;z+=3){
                int x=s*4;
                post(x,z,0,4,pillar);
                put(x,0,z,trim);put(x,3,z,base);
                stair(x-s,3,z,"spruce",UP+in(-s));
                stair(x+s,3,z,"spruce",UP+in(s));
            }
            bar(s*4,0,-5,s*4,1,-1,base);
            bar(s*4,2,-5,s*4,3,-1,"iron_bars");
            post(s*4,-3,1,4,pillar);
            for(int i=1;i<=5;i++)for(int z=-7;z<=1;z++){
                int y=9-i;
                stair(s*i,y,z,abs(z+3)==4||i==5?"stone_brick":"spruce",in(s));
                if(abs(z+3)==4)stair(s*i,y-1,z,"spruce",UP+in(s));
                if(z==-6||z==0)bar(s*i,4,z,s*i,max(4,y-1),z,i==1?dye:wood);
            }
            for(int z:new int[]{-6,0})bar(0,4,z,s*4,4,z,pillar);
            post(s*3,1,0,2,pillar);put(s*3,0,1,base);lamp(s*3,3,1);
            stair(s*4,0,1,"stone_brick",N);
            put(s*3,0,2,trim);stair(s*4,0,2,"stone_brick",in(s));
            if(s<0)put(s*3,1,2,"anvil");else bowl(s*3,1,2);
            put(s*2,0,-5,s<0?"crafting_table":"hay_block");
            post(s,-6,1,2,"iron_bars");
        }
        bar(0,5,-6,0,8,-6,pillar);bar(0,5,0,0,8,0,pillar);
        bar(0,9,-7,0,9,1,plain);
        bar(-1,5,1,1,6,1,base);put(0,6,1,dye);post(0,1,4,5,pillar);
        put(0,7,1,marker);post(0,1,9,10,pillar);
        for(int s:BOTH)stair(s,10,1,"stone_brick",in(-s));
        bar(-4,0,-5,-2,4,-3,plain);
        put(-3,1,-4,"glowstone");put(-3,1,-3,"iron_bars");
        put(-3,2,-3,"iron_bars");put(-3,2,-4,"orange_wool");
        bar(-4,3,-3,-2,3,-3,trim);
        post(-3,-4,4,10,base);
        post(-3,-4,10,11,plain);put(-3,12,-4,"stone_brick_slab");
        for(int s:BOTH)stair(-3+s,10,-4,"stone_brick",in(s));
        put(3,0,-4,"crafting_table");put(3,0,-3,wood);lamp(3,1,-3);
        bar(3,0,-2,3,0,-1,"spruce_log");
        for(int s:BOTH)for(int z=3;z<=5;z++){
            put(5*s,0,z,z==4?trim:base);
            if(z==4)put(5*s,1,z,"oak_leaves");
        }
    }

    /** Perches on a staggered pair of lookouts. A red pennant points inland. */
    private void rookery(){
        bar(-5,-1,-6,5,-1,0,wood);
        for(int s:BOTH){
            int x=s*4,h=s<0?7:4;
            for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++){
                put(x+a,0,-3+b,trim);
                if(a!=0&&b!=0){
                    post(x+a,-3+b,1,h+3,pillar);
                    put(x+a,h-1,-3+b,dye);
                }
            }
            bar(x-2,h,-5,x+2,h,-1,wood);
            for(int a=-2;a<=2;a++)for(int b=-2;b<=2;b++){
                int r=max(abs(a),abs(b));
                if(r==2){
                    if(b!=-2||a!=0)put(x+a,h+1,-3+b,"oak_fence");
                    if(abs(a)==2&&abs(b)==2){put(x+a,h+1,-3+b,pillar);lamp(x+a,h+2,-3+b);}
                }
                put(x+a,h+5-r,-3+b,r==2?plain:wood);
                if(r==2&&a!=0&&b!=0&&abs(a)!=abs(b))cap(x+a,h+2,-3+b,"spruce");
            }
            post(x,-3,h+4,h+5,wood);
            post(x,-3,h+6,h+7,"oak_fence");
            bar(x+1,h+7,-3,x+2,h+7,-3,"red_wool");
            put(x+1,h+6,-3,"white_wool");
            bar(x-1,h+2,-4,x+1,h+2,-4,pillar);
            post(x,-4,1,h-1,"oak_fence");
            bar(x-1,2,-2,x+1,2,-2,pillar);
            put(x,0,1,pillar);put(x,1,1,marker);
            for(int z=1;z<=5;z++)for(int i=2;i<=5;i++)
                if(!(z==1&&i==4)&&i+z<10)put(s*i,-1,z,"water");
            for(int z=1;z<=5;z++){
                put(2*s,-1,z,wood);
                if(z%2==1){put(2*s,0,z,pillar);if(z==5)lamp(2*s,1,z);}
                else put(2*s,0,z,"oak_fence");
            }
            post(s*5,3,-1,1,pillar);bar(s*5,2,3,s*4,2,3,pillar);
            put(3*s,0,-6,s<0?"hay_block":"crafting_table");
        }
        bar(-3,3,-5,3,3,-5,pillar);
        for(int i=-2;i<=2;i++)for(int z=-6;z<=-3;z++)
            put(i,4,z,i%2==0?"cyan_wool":"white_wool");
        post(0,-5,0,2,wood);put(0,1,-5,"bookshelf");
        post(-1,-5,0,1,"oak_fence");
        bar(1,0,-5,1,1,-5,"oak_fence");
        put(2,0,-4,wood);bowl(2,1,-4);
    }

    /** Painted log cottage with a white stove, carved verge boards and shutters. */
    private void hearth(){
        bar(-4,-1,-6,4,-1,1,plain);
        bar(-4,0,-6,4,4,-6,plain);
        for(int s:BOTH){
            bar(s*4,0,-6,s*4,3,0,plain);
            bar(s*2,0,0,s*4,3,0,plain);
            for(int z=-6;z<=0;z+=3)post(s*4,z,0,4,pillar);
            for(int z:new int[]{-5,-2}){
                post(s*4,z,1,2,"glass");
                stair(s*5,0,z,"spruce",UP+in(s));
                stair(s*5,3,z,"spruce",in(s));
            }
            post(s*2,0,0,3,pillar);
            post(s*3,0,1,2,"glass");
            stair(s*3,0,1,"spruce",UP+N);
            stair(s*3,3,1,"spruce",N);
            put(s*3,3,0,dye);
            post(s*2,1,0,2,"oak_fence");put(s*2,3,1,dye);
            post(s*4,1,0,3,pillar);
            put(s*4,4,1,"white_wool");
            for(int i=1;i<=5;i++){
                int y=9-i;
                if(i<=4){
                    bar(i*s,4,-6,i*s,y-1,-6,plain);
                    bar(i*s,4,0,i*s,y-1,0,i%2==0?wood:plain);
                }
                for(int z=-7;z<=1;z++){
                    boolean edge=abs(z+3)==4;
                    stair(i*s,y,z,edge?"oak":"spruce",in(s));
                    if(edge)put(i*s,y-1,z,i%2==0?"white_wool":dye);
                }
                stair(i*s,y-1,2,"spruce",in(s));
            }
            put(2*s,0,2,pillar);lamp(2*s,1,2);
            for(int z=2;z<=5;z++){
                put(5*s,0,z,z==2||z==5?pillar:"oak_fence");
                if(z==5)slab(5*s,1,z,"spruce");
                put(4*s,0,z,"oak_leaves");
            }
            put(4*s,1,3,"oak_leaves");
            for(int z=-5;z<=-1;z+=2)stair(s*3,0,z,"oak",in(-s));
        }
        post(0,-6,4,8,pillar);
        bar(-2,3,0,2,3,0,wood);
        bar(-2,3,1,2,3,1,wood);
        post(0,0,4,8,plain);
        bar(0,9,-7,0,9,1,wood);
        post(0,1,4,8,dye);put(0,5,1,marker);put(0,4,1,"white_wool");
        for(int s:BOTH){
            put(s,5,1,"white_wool");put(s,4,1,dye);
            post(s,1,9,10,wood);stair(2*s,10,1,"oak",in(s));
        }
        put(0,8,2,dye);
        bar(-3,0,-5,-1,3,-4,"white_terracotta");
        put(-2,1,-4,"iron_bars");put(-2,1,-5,"glowstone");
        bar(-3,2,-4,-1,2,-4,dye);
        post(-2,-5,4,9,"bricks");put(-2,9,-5,base);slab(-2,10,-5,"stone_brick");
        put(-1,0,-3,plain);bowl(-1,1,-3);put(2,0,-5,"crafting_table");
        bar(1,0,-5,1,1,-5,"bookshelf");lamp(1,2,-5);
        put(3,0,2,"hay_block");put(-3,0,2,plain);put(-3,1,2,"ritual_basket");
    }

    /** The windmill's four cloth sails share a real axle above the doorway. */
    private void mill(){
        bar(-3,-1,-6,3,-1,-1,plain);
        for(int s:BOTH){
            bar(s*3,0,-6,s*3,5,-1,wood);
            bar(s*2,0,-1,s*3,5,-1,"white_terracotta");
            for(int z:new int[]{-6,-1})post(s*3,z,0,6,pillar);
            post(s*2,-1,1,2,"glass");
            post(s*2,0,0,3,pillar);stair(s*2,4,0,"spruce",N);
            for(int y=1;y<=4;y++)put(s*3,y,-4,y==3?dye:"glass");
            for(int z=1;z<=5;z++)for(int x=3;x<=6;x++){
                if((z==1||z==5)&&x>4)continue;
                put(x*s,-1,z,x==5?"water":"dirt");
                if(x!=5)put(x*s,0,z,x==6?"oak_fence":((x+z)%3==0?"oak_leaves":"hay_block"));
            }
            bar(s*3,0,-5,s*3,0,-2,base);
            for(int z:new int[]{-6,1})for(int x=4;x<=5;x++)put(s*x,0,z,"hay_block");
            put(s*2,0,3,pillar);lamp(s*2,1,3);
        }
        bar(-3,0,-6,3,5,-6,wood);bar(-2,4,-1,2,5,-1,wood);
        bar(-2,0,-5,2,0,-5,plain);
        put(0,1,-5,"ritual_basket");put(2,1,-5,"hay_block");
        put(-2,1,-5,"crafting_table");
        bar(-2,3,-1,2,3,-1,pillar);
        bar(-3,5,-6,3,5,-1,pillar);
        for(int y=6;y<10;y++){
            int r=y==9?1:2;
            bar(-r,y,-4-r,r,y,-4+r,y==9?dye:"white_terracotta");
            for(int s:BOTH)for(int t:BOTH)put(s*r,y,-4+t*r,pillar);
        }
        for(int x=-3;x<=3;x++)for(int z=-7;z<=-1;z++){
            int r=max(abs(x),abs(z+4));
            put(x,13-r,z,r>=3?wood:r==2?dye:base);
            if(r<3)put(x,12-r,z,wood);
        }
        bar(-1,10,-5,1,10,-3,wood);
        bar(0,8,-2,0,8,1,pillar);
        for(int i=0;i<4;i++){
            int x=Blueprint.CARDINAL[i][0],y=Blueprint.CARDINAL[i][1];
            for(int n=1;n<=5;n++){
                put(x*n,8+y*n,1,pillar);
                if(n>1)put(x*n-y,8+y*n+x,1,n==5?dye:"white_wool");
                if(n>2)put(x*n-y*2,8+y*n+x*2,1,n==5?dye:"white_wool");
            }
        }
        put(0,8,1,base);put(0,8,2,trim);put(0,9,2,marker);
        put(-3,0,0,"hay_block");put(3,0,0,"hay_block");
    }

    private void cloud(int x,int y,int z,int r,boolean pink){
        for(int i=-r;i<=r;i++)for(int j=-r;j<=r;j++){
            int d=i*i+j*j;
            if(d>r*r+1)continue;
            int k=Math.floorMod(7*i+11*j+13*x+17*z,13);
            String leaf=pink?k<2?"white_wool":k<6?"pink_wool":"pink_terracotta":"oak_leaves";
            put(x+i,y,z+j,leaf);
            if(d<r*r-1)put(x+i,y+1,z+j,pink?k<3?"white_wool":"pink_wool":leaf);
            if(d>=r*r-2&&k<4)put(x+i,y-1,z+j,leaf);
        }
    }
    private void lantern(int x,int z){
        put(x,0,z,plain);put(x,1,z,base);lamp(x,2,z);slab(x,3,z,"nether_brick");
    }
    /** The path winds under one spreading cherry tree. Knotted roots meet a small shrine. */
    private void cherry(){
        for(int i=-3;i<=3;i++)for(int j=-3;j<=3;j++)if(i*i+j*j<=10)
            put(i,-1,j-2,abs(i)==3||abs(j)==3?base:wood);
        bar(-4,0,-5,-3,5,-4,pillar);
        post(-3,-4,6,9,pillar);
        for(int i=-6;i<=-1;i++){
            int y=6+(i<-4?1:0);
            put(i,y,-4,pillar);put(i,y-1,-4,pillar);
            put(i,0,-4,pillar);put(i,1,-4,pillar);
            if(i%2!=0)put(i,1,-3,pillar);
        }
        bar(-5,0,-4,-4,1,-1,pillar);
        bar(-4,0,-1,-3,0,0,pillar);bar(-4,1,-3,-4,2,-2,pillar);
        bar(-3,6,-5,-3,7,0,pillar);bar(-3,7,0,-2,7,2,pillar);
        bar(-3,7,-4,2,7,-4,pillar);post(2,-4,7,8,pillar);
        bar(2,8,-4,3,8,-2,pillar);
        cloud(-5,8,-4,2,true);cloud(-3,10,-4,3,true);cloud(0,9,-4,2,true);
        cloud(3,9,-3,3,true);cloud(-3,8,1,3,true);cloud(-1,7,3,2,true);
        cloud(-5,5,-1,2,true);cloud(5,6,-5,2,true);
        post(4,-5,3,6,pillar);
        bar(3,-1,-6,5,-1,-4,base);bar(3,0,-6,5,0,-4,plain);
        bar(3,1,-6,5,3,-6,dye);
        for(int s:BOTH){
            post(4+s,-4,1,3,dye);
            lamp(4+s,1,-5);
        }
        bar(2,4,-7,6,4,-3,trim);bar(3,5,-6,5,5,-4,trim);
        for(int s:BOTH)for(int t:BOTH)slab(4+2*s,5,-5+2*t,"nether_brick");
        put(4,1,-5,marker);stair(4,0,-3,"stone_brick",N);
        bar(-3,4,-4,3,4,-4,"oak_fence");
        for(int x:new int[]{-1,1,2})put(x,3,-4,"white_wool");
        bar(2,0,-1,3,0,-1,plain);bowl(2,1,-1);put(3,1,-1,"ritual_basket");
        for(int s:BOTH){
            lantern(s*3,3);
            bar(s*5,0,1,s*5,0,4,"oak_leaves");
            put(s*5,1,3,"oak_leaves");put(s*6,0,4,"oak_leaves");
            put(s*4,0,3,base);
        }
        for(int z=1;z<=5;z++)for(int x=1;x<=3;x++)
            if((3*z+x)%4==0&&x>1)put(x,-1,z,"pink_terracotta");
    }

    /** Covered footbridge with two still pools. Keep the deck at the road's elevation. */
    private void pool(){
        for(int x=-6;x<=6;x++)for(int z=-6;z<=5;z++){
            int a=abs(x);
            if(a<=1)put(x,-1,z,wood);
            else if(a+abs(z)<11)put(x,-1,z,"water");
        }
        for(int s:BOTH){
            int x=2*s;
            for(int z=-5;z<=4;z++){
                put(x,-1,z,pillar);
                if(z==-5||z==1){
                    post(x,z,0,4,dye);
                    put(x,0,z,trim);put(x,4,z,pillar);
                    stair(x+s,3,z,"dark_oak",UP+in(s));
                }else if(z==-4||z==0||z==4){
                    put(x,0,z,dye);lamp(x,1,z);
                }else put(x,0,z,"oak_fence");
            }
            for(int z=-6;z<=2;z++){
                int edge=abs(z+2);
                for(int i=1;i<=4;i++){
                    int y=i==1?6:i==2?5:4;
                    if(edge>=3&&i>=3&&i+edge>=7)y++;
                    put(i*s,y,z,trim);
                    if(i==4)slab(i*s,y+1,z,"nether_brick");
                    else put(i*s,y-1,z,i==3?pillar:dye);
                }
            }
            post(5*s,-2,-1,0,plain);put(s*5,1,-2,marker);
            post(s*4,-3,-1,0,"oak_leaves");
            post(s*5,2,-1,0,trim);slab(s*5,1,2,"stone_brick");
            for(int z=-5;z<=4;z++){
                if(z>=-2&&z<=2)continue;
                put(s*7,0,z,z%3==0?base:"oak_leaves");
                if(z%3==1)put(s*7,1,z,"oak_leaves");
            }
            for(int z=-5;z<=3;z++)put(6*s,-1,z,base);
            put(3*s,-1,4,plain);put(3*s,0,4,base);bowl(3*s,1,4);
        }
        bar(0,6,-6,0,6,2,pillar);bar(0,7,-6,0,7,2,trim);
        for(int z:new int[]{-5,1}){
            bar(-3,4,z,3,4,z,dye);
            bar(-1,5,z,1,5,z,pillar);
            put(0,5,z+1,dye);put(0,6,z+1,marker);
        }
        bar(-4,-1,-6,4,-1,-6,wood);
    }

    private void lotus(int x,int z,int h){
        post(x,z,0,h,pillar);
        put(x,0,z,trim);put(x,1,z,dye);
        put(x,h-2,z,"cyan_terracotta");put(x,h-1,z,"yellow_terracotta");
        put(x,h,z,trim);
    }
    private void papyrus(int x,int z){
        for(int i=-1;i<=1;i++){
            int h=i==0?3:i<0?2:1;
            post(x+i,z,0,h-1,"green_terracotta");
            put(x+i,h,z,i==1?"yellow_terracotta":"oak_leaves");
        }
    }
    /** The House of Life. An open sun court beside a shaded writing bench. */
    private void scribe(){
        bar(-5,-1,-6,5,-1,0,plain);
        bar(-5,0,-6,5,4,-6,base);
        bar(-5,0,-6,-5,4,0,base);
        for(int x=-5;x<=5;x++){
            put(x,4,-6,x%2==0?trim:dye);put(x,1,-6,x%3==0?dye:trim);
            if(x%2==0)put(x,2,-6,pillar);
            stair(x,5,-6,"sandstone",UP+N);
        }
        for(int z=-5;z<=-1;z++){
            put(-5,1,z,dye);put(-5,3,z,trim);
            if(z%2==0)put(-5,2,z,"bookshelf");
        }
        for(int x:new int[]{-5,-1,4})for(int z:new int[]{-5,0})lotus(x,z,5);
        for(int x=-6;x<=0;x++)for(int z=-6;z<=1;z++)
            put(x,6,z,(x&1)==0?"white_wool":"orange_wool");
        bar(-6,5,1,0,5,1,trim);bar(-6,5,-6,0,5,-6,trim);
        for(int z=-6;z<=1;z++)put(-6,5,z,dye);
        bar(-2,6,-6,5,6,-5,plain);
        bar(3,6,-6,5,6,1,plain);
        for(int z=-6;z<=1;z++)slab(5,7,z,"sandstone");
        for(int x=-1;x<=4;x++){
            put(x,5,0,x%2==0?dye:"yellow_terracotta");
            put(x,6,0,plain);stair(x,6,1,"sandstone",UP+N);
        }
        bar(-4,0,-4,-4,0,-1,pillar);
        put(-4,1,-1,"ritual_basket");put(-4,1,-2,marker);
        put(-4,1,-4,"bookshelf");lamp(-4,2,-4);
        stair(-3,0,-3,"oak",E);put(-3,0,-5,"crafting_table");
        for(int x=0;x<=3;x++)for(int z=-5;z<=-4;z++)
            put(x,-1,z,abs(x-1)+abs(z+5)<2?dye:trim);
        put(2,0,-5,plain);bowl(2,1,-5);put(3,0,-5,"bookshelf");
        for(int s:BOTH){
            int x=4*s;
            bar(x-1,-1,2,x+1,-1,4,"water");
            put(x,0,5,trim);lamp(x,1,5);
            papyrus(x,1);
        }
        post(-6,3,0,6,pillar);put(-6,1,3,dye);put(-6,4,3,trim);put(-6,7,3,"glowstone");
        post(6,-2,0,2,trim);put(6,3,-2,marker);
    }
    /** A shallow ceremonial barge, one triangular linen sail, raised bow and stern. */
    private void skiff(){
        bar(-6,-1,-6,6,-1,4,"water");
        for(int x=-6;x<=6;x++){
            int r=abs(x),beam=r<4?2:r<6?1:0;
            for(int z=-2-beam;z<=-2+beam;z++){
                put(x,-1,z,"oak_planks");
                if(abs(z+2)==beam&&(z<0||r>=2)){
                    put(x,0,z,"dark_oak_planks");
                    if(r<5&&r%2==1)slab(x,1,z,"oak");
                }
            }
        }
        for(int s:BOTH){
            int x=6*s;
            post(x,-2,0,2,"dark_oak_log");put(x,1,-2,dye);
            stair(x-s,1,-2,"dark_oak",in(-s));
            stair(x+s,2,-2,"dark_oak",UP+in(s));
            put(x+s,3,-2,"yellow_terracotta");lamp(x+s,4,-2);
            put(s*3,0,-1,"spruce_planks");put(s*3,1,-1,s<0?marker:"ritual_basket");
            for(int z=1;z<=4;z++){
                put(s*2,-1,z,"oak_planks");
                if(z==1||z==4){
                    post(s*2,z,-1,0,"oak_log");lamp(s*2,1,z);
                }else put(s*2,0,z,"oak_fence");
            }
            papyrus(s*5,6);
        }
        bar(-1,-1,0,1,-1,5,"oak_planks");
        bar(-5,3,-3,5,3,-3,"dark_oak_log");
        for(int y=4;y<=10;y++){
            int leading=-5+(y-4)/2,trailing=5-(y-4);
            for(int x=leading;x<=trailing;x++){
                int z=y>=6&&y<=8?-4:-3;
                String fabric=x==leading||x==trailing||y==4||y==10?dye:"white_wool";
                if((x+1)*(x+1)+(y-6)*(y-6)<=2)fabric="orange_wool";
                put(x,y,z,fabric);
                if(y==6||y==8)put(x,y,-3,"white_wool");
            }
        }
        post(-1,-3,0,11,"spruce_log");
        bar(-3,10,-3,0,10,-3,"dark_oak_planks");
        bar(0,11,-3,2,11,-3,"red_wool");
        put(-2,0,-2,"crafting_table");put(2,0,-3,"hay_block");put(2,1,-3,"hay_block");
    }

    private void grape(int x,int y,int z){
        put(x,y,z,"oak_leaves");put(x,y-1,z,"purple_terracotta");
        put(x,y,z+1,"oak_leaves");put(x,y-1,z+1,"oak_leaves");
    }
    /** Stone terrace with an open vine trellis, grapes and two places at the table. */
    private void vineyard(){
        bar(-5,-1,-6,5,-1,1,wood);
        bar(-5,0,-6,5,0,-6,plain);
        for(int s:BOTH){
            for(int z=-6;z<=0;z+=3){
                int x=s*5;
                post(x,z,0,4,pillar);
                put(x,0,z,trim);put(x,4,z,trim);
                stair(x+s,4,z,"quartz",UP+in(s));
                stair(x-s,4,z,"quartz",UP+in(-s));
                bar(-6,5,z,6,5,z,"oak_log");
            }
            bar(s*5,5,-7,s*5,5,1,"oak_log");
            bar(s*4,0,-5,s*4,0,-1,"spruce_planks");
            put(s*4,1,-2,marker);
            if(s==1)bowl(4,1,-4);else put(-4,1,-4,"ritual_basket");
            for(int z:new int[]{-4,-2})stair(s*3,0,z,"oak",in(s));
            for(int z=2;z<=4;z++){
                put(4*s,0,z,"oak_leaves");put(5*s,0,z,trim);
                if(z==3)put(4*s,1,z,"oak_leaves");
            }
            put(5*s,1,2,"oak_leaves");lamp(5*s,1,4);
            post(s*2,-6,1,2,"dark_oak_log");lamp(s*2,3,-6);
        }
        for(int x=-5;x<=5;x+=2){
            bar(x,6,-7,x,6,1,"oak_fence");
            bar(x,7,-6,x,7,0,"oak_leaves");
            if(x<5)for(int z=-6;z<=0;z++)if((x+z)%4!=0)put(x+1,7,z,"oak_leaves");
        }
        for(int x:new int[]{-4,2,4})grape(x,6,0);
        for(int x:new int[]{-4,0,4})grape(x,6,-5);
        for(int x:new int[]{-6,6})for(int z=-6;z<=0;z++){
            put(x,6,z,"oak_leaves");
            if(z%3==0)grape(x,5,z);
        }
        bar(-1,0,-5,1,0,-5,"oak_planks");put(-1,1,-5,"ritual_basket");put(1,1,-5,marker);
        put(0,0,-4,"crafting_table");
        post(-6,3,0,3,"oak_log");cloud(-5,4,3,2,false);
    }

    /** The owl's open reading room. An octagonal lantern roof around a central oculus. */
    private void library(){
        for(int x=-6;x<=6;x++)for(int j=-5;j<=6;j++){
            int z=j-2,u=abs(x),v=abs(j),r=max(u,v);
            if(r>5||u+v>7)continue;
            put(x,-1,z,u+v==4?dye:r==2?trim:plain);
            if(j<0&&u!=0&&(u+v==7||r==5))bar(x,0,z,x,2,z,"bookshelf");
            boolean rim=r==5||u+v==7;
            if(rim){
                put(x,5,z,trim);put(x,6,z,wood);slab(x,7,z,"quartz");
                if(u==2&&v==5||u==5&&v==2){
                    post(x,z,0,5,pillar);put(x,0,z,base);put(x,4,z,dye);put(x,5,z,trim);
                }
            }else{
                int h=r==4||u+v==6?7:r==3||u+v==5?8:9;
                if(r==0)continue;
                put(x,h-1,z,r==1?"glowstone":plain);
                put(x,h,z,r==1?trim:dye);
                if(r==1)slab(x,h+1,z,"quartz");
            }
        }
        for(int s:BOTH){
            int x=s*4;
            post(x,-2,0,1,"bookshelf");put(x,2,-2,marker);
            bar(s*3,0,-5,s*3,0,-3,wood);
            put(s*3,1,-5,marker);stair(s*2,0,-4,"oak",in(s));
            put(x,0,2,trim);lamp(x,1,2);put(x,0,3,"oak_leaves");
            slab(s*5,0,1,"quartz");put(s*5,0,2,"oak_leaves");put(s*5,0,3,"oak_leaves");
            put(s*2,5,4,plain);put(s*2,6,4,dye);
            stair(s*3,5,3,"quartz",UP+in(s));
        }
        for(int s:BOTH)put(s,0,-6,trim);
        bar(-1,5,4,1,5,4,dye);put(0,6,4,trim);put(0,7,4,marker);
        for(int x:new int[]{-1,1})lamp(x,1,-6);
    }
}
