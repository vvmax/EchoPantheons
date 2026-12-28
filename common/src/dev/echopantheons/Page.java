package dev.echopantheons;

import java.util.*;
import java.io.*;

/** Small server-authored pages. Buttons carry an ordinal, never an item,
 * position, command, price or player id from the client. */
public final class Page {
    public static final int MAX_MARKS=64;
    public static final int LIMIT=24576, OPEN=-1, CHARM=-2, BACK=-3, CLOSE=-4, STRIKE=-5, TAB=1000;
    public static final int TEXT=0, HEAD=1, LINK=2, GOOD=3, BAD=4, BUTTON=5, WARN=6,
        PORTRAIT=7, PLAN=8, RECIPE=9, CARD=10, PICTURE=11, CATEGORY=12, REPLAY=13;
    public static final String[] TABS={"Главная","Пантеоны","Бестиарий","Ритуалы","Рецепты","Находки","Оберег","Награды"};
    public static final String[] ICONS={"pantheon_codex","odin_seal","gorgon_eye","honey_offering",
        "ritual_hammer","convergence_lens","wind_knot_amulet","heart_of_legends"};
    public static final class Row {
        public final int kind,button;
        public final String icon,text;
        Row(int kind,String icon,String text,int button){
            this.kind=kind;this.icon=icon;this.text=text;this.button=button;
        }
    }
    public final List<Row> rows=new ArrayList<>();
    public final List<Point> marks=new ArrayList<>();
    public int nonce,tab;
    /** Ordinal of the link to bring back into view when returning to a list. */
    public int focus=-1;
    /** Ordinal of the next interaction in marks. -1 means placement only. */
    int step=-1;
    public Point origin;
    public String pattern="";
    public String title="",subtitle="";
    public boolean back,hide,clear,english;
    public void add(int type,String icon,String label,int link){rows.add(new Row(type,icon,label,link));}
    public void text(String label){if(!label.isEmpty())add(TEXT,"",label,-1);}
    public void head(String label){add(HEAD,"",label,-1);}
    public void status(boolean yes,String label){add(yes?GOOD:BAD,"",label,-1);}
    public byte[] encode(){
        try{
            ByteArrayOutputStream data=new ByteArrayOutputStream(1024);
            DataOutputStream out=new DataOutputStream(data);
            out.writeInt(nonce);out.writeByte(tab);out.writeShort(focus);
            out.writeBoolean(back);out.writeBoolean(hide);out.writeBoolean(clear);out.writeBoolean(english);
            out.writeUTF(title);out.writeUTF(subtitle);
            if(rows.size()>330||marks.size()>MAX_MARKS||step< -1||step>=marks.size())throw new IllegalStateException("Oversized journal");
            out.writeShort(rows.size());
            for(Row r:rows){
                out.writeByte(r.kind);out.writeShort(r.button);out.writeUTF(r.icon);out.writeUTF(r.text);
            }
            out.writeByte(marks.size());
            if(!marks.isEmpty()){
                out.writeUTF(pattern);out.writeInt(origin.x);out.writeInt(origin.y);out.writeInt(origin.z);out.writeByte(step);
            }
            for(Point p:marks){out.writeInt(p.x);out.writeInt(p.y);out.writeInt(p.z);}
            if(data.size()>LIMIT)throw new IllegalStateException("Journal page exceeds wire limit: "+title);
            return data.toByteArray();
        }catch(IOException ex){throw new IllegalStateException(ex);}
    }
    public static Page decode(byte[] payload){
        if(payload.length>LIMIT)throw new IllegalArgumentException("Invalid length");
        try{
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(payload));
            Page page=new Page();
            page.nonce=in.readInt();page.tab=in.readByte();page.focus=in.readShort();
            page.back=in.readBoolean();page.hide=in.readBoolean();page.clear=in.readBoolean();page.english=in.readBoolean();
            page.title=in.readUTF();page.subtitle=in.readUTF();
            int rows=in.readUnsignedShort();
            if(rows>330)throw new IOException("Row limit");
            for(int i=0;i<rows;i++){
                int kind=in.readUnsignedByte(),button=in.readShort();
                page.add(kind,in.readUTF(),in.readUTF(),button);
            }
            int markers=in.readUnsignedByte();
            if(markers>MAX_MARKS)throw new IOException("Marker limit");
            if(markers>0){
                page.pattern=in.readUTF();page.origin=new Point(in.readInt(),in.readInt(),in.readInt());
                page.step=in.readByte();
                if(page.step< -1||page.step>=markers||Blueprint.get(page.pattern)==null)
                    throw new IOException("Unknown plan or step");
            }
            for(int i=0;i<markers;i++)page.marks.add(new Point(in.readInt(),in.readInt(),in.readInt()));
            if(in.available()!=0)throw new IOException("Trailing journal bytes");
            return page;
        }catch(IOException ex){throw new IllegalArgumentException(ex);}
    }
}
