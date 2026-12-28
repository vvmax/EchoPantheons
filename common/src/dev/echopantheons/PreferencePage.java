package dev.echopantheons;

import dev.echopantheons.ClientPrefs.Choice;
import static dev.echopantheons.ClientPrefs.*;
import static java.lang.Math.*;

/** Local page inside the chronicle. The underlying server nonce, scroll
 * position and live ritual state are preserved. No server click is issued. */
final class PreferencePage {
    private static final String[][] TITLES={
        {"Предупреждения","Звуки мода","Музыка битв","Подписи атак","Контраст зон","Без вспышек","Детали эффектов","Выход босса"},
        {"Attack warnings","Other sounds","Battle music","Attack captions","Zone contrast","Reduce flashes","Effect detail","Boss entrances"}
    };
    private static final String[][] ABOUT={
        {"Подготовка, фиксация и удар","Голоса, обряды и реликвии","Встречи у алтаря и в Междумирье",
         "Атаки рядом, даже без звука","Усиленные границы и штрихи","Спокойное свечение без мигания",
         "Авто следует настройкам игры","Сцена при сборе группы"},
        {"Tells, locks and strikes","Creatures, rituals and relics","Rituals and the Interworld",
         "Nearby attacks, even on mute","Bolder outlines and hatching","Steady light on floor marks",
         "Auto follows game settings","Scene during party assembly"}
    };
    private static final int PAPER=0xffffe8b4,MAROON=0xff843721,INK=0xff3a2631,
        HOVER=0x44a36339,ACTIVE=0xff214f47,PALE=0x17905232;
    private static final int X=106,W=188,Y=35,STEP=19;
    private int row;
    private final ClientPrefs prefs;
    PreferencePage(ClientPrefs prefs){this.prefs=prefs;}
    void move(int dy){row=floorMod(row+dy,CHOICES.length);}
    void change(int dx){prefs.adjust(CHOICES[row],dx);}
    void click(int x,int y){
        if(y>=193&&y<209&&x>=X&&x<197){prefs.reset();prefs.save();return;}
        if(x<X||x>=X+W||y<Y||y>=Y+STEP*CHOICES.length)return;
        row=(y-Y)/STEP;
        if(x>=207&&x<230)change(-1);else change(1);
    }
    private static String value(Choice c,int val,boolean en){
        if(c.limit==100)return val+"%";
        if(c==Choice.DETAIL){
            if(val==0)return en?"Auto":"Авто";
            if(val==1)return en?"Low":"Мало";
            return en?"Full":"Все";
        }
        return val!=0?en?"Yes":"Да":en?"No":"Нет";
    }
    private static void text(BookView.Canvas g,String text,int a,int b,int max,int color){
        g.text(BookView.fit(g,text,max),a,b,color);
    }
    void draw(BookView.Canvas g,int x,int y,int mx,int my,boolean en){
        int l=en?1:0;
        text(g,en?"Battle settings":"Настройки боя",x+X,y+10,165,INK);
        int hover=mx>=X&&mx<X+W&&my>=Y&&my<Y+STEP*CHOICES.length?(my-Y)/STEP:row;
        String help=ABOUT[l][hover];
        if(CHOICES[hover]==Choice.STEADY&&prefs.inherited())help=en?"Also enabled by Minecraft":"Включено также в Minecraft";
        text(g,help,x+X,y+21,188,MAROON);
        for(int i=0;i<CHOICES.length;i++){
            Choice c=CHOICES[i];
            int b=Y+i*STEP,a=y+b,v=prefs.value(c);
            boolean on=hover==i;
            g.box(x+X,a,W,18,on?HOVER:PALE);
            g.box(x+X,a,2,18,on?MAROON:0x4498633b);
            text(g,TITLES[l][i],x+X+6,a+5,95,INK);
            int color=v==0?MAROON:ACTIVE;
            if(c.limit==100){
                g.box(x+X+6,a+15,95,2,0x444c2f32);
                if(v>0)g.box(x+X+6,a+15,(95*v+50)/100,2,color);
            }
            String label=value(c,v,en);
            g.text(label,x+250-g.width(label)/2,a+5,color);
            for(int j=0;j<2;j++){
                int mark=209+j*66;
                boolean focus=on&&my>=b&&my<b+19&&mx>=mark&&mx<mark+18;
                g.box(x+mark,a+1,18,16,focus?MAROON:0x338a512b);
                String arrow=c.limit==100?(j==0?"-":"+"):(j==0?"<":">");
                g.text(arrow,x+mark+9-g.width(arrow)/2,a+5,focus?PAPER:INK);
            }
        }
        boolean reset=mx>=X&&mx<197&&my>=193&&my<209;
        g.box(x+X,y+193,91,16,reset?MAROON:HOVER);
        text(g,en?"Defaults":"Сбросить",x+X+8,y+197,79,reset?PAPER:INK);
        String msg=prefs.failed?(en?"Save failed":"Не сохранено"):(en?"Saved locally":"На клиенте");
        text(g,msg,x+205,y+197,89,prefs.failed?MAROON:ACTIVE);
    }
}
