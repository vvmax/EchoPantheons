package dev.echopantheons;

import java.util.*;

/** World-facing shape data. Collision stays small enough to walk past ritual furniture. */
public final class Furnishing {
    public final String texture;
    // Outward faces baked by tools/art/occlusion.py, in ShrineRenderer order.
    public final int faces;
    public final double x,y,z,u,v,w;
    private static final Map<String,List<List<Furnishing>>> MODELS=new LinkedHashMap<>();
    static {
        Content.rows("forms", row->{
            List<List<Furnishing>> modes=MODELS.computeIfAbsent(row[0], k->new ArrayList<>());
            int mode=Integer.parseInt(row[1]);
            if(modes.size()==mode)modes.add(new ArrayList<>());
            modes.get(mode).add(new Furnishing(row));
        });
    }
    private Furnishing(String[] a){
        texture=a[2];faces=Integer.parseInt(a[9]);
        if(faces<1||faces>63)throw new IllegalArgumentException("Invalid block faces for "+a[0]);
        x=Double.parseDouble(a[3])/16; y=Double.parseDouble(a[4])/16; z=Double.parseDouble(a[5])/16;
        u=Double.parseDouble(a[6])/16; v=Double.parseDouble(a[7])/16; w=Double.parseDouble(a[8])/16;
    }
    public static List<Furnishing> parts(String id,int state){
        List<List<Furnishing>> modes=MODELS.get(id);
        return modes.get((state&15)%modes.size());
    }
    /** Number of distinct model variants. Metadata can select one more than once. */
    static int variants(String id){return MODELS.get(id).size();}
    public static boolean tile(String id){return id.equals("rift_wall")||id.equals("rift_floor");}
    public static int light(String id,int meta){
        if(id.equals("pantheon_altar")&&meta==6)return 14;
        if(id.equals("ritual_lamp"))return meta==1?14:0;
        if(id.equals("rift_gate")||id.equals("rift_heart")||id.equals("rift_pylon"))return 12;
        if(id.equals("rift_wall"))return meta>=4?12:6;
        if(id.equals("rift_floor"))return meta>=7?12:meta==6?8:4;
        if(id.equals("waystone"))return 12;
        if(id.equals("seal_pedestal")&&meta>0)return 9;
        return 0;
    }
    public static double half(String id){
        switch(id){
            case "rift_gate":case "rift_floor":case "rift_wall":case "olive_log":case "olive_leaves":return .5;
            case "runic_altar":case "challenge_focus":case "pantheon_altar":return .44;
            case "trial_banner":case "war_banner":case "wind_banner":return .18;
            default:return .34375;
        }
    }
    public static double height(String id,int mode){
        switch(id){
            case "rice_seed":case "flax_seed":case "cucumber_seed":return Math.min(.95,.25+.225*mode);
            case "water_bowl":case "greek_marker":case "ritual_basket":return .75;
            case "trial_banner":case "wind_banner":case "war_banner":return 1.8;
            default:return 1;
        }
    }
}
