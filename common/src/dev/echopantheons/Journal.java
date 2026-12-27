package dev.echopantheons;

import dev.echopantheons.Archive.*;
import dev.echopantheons.Content.*;
import dev.echopantheons.Roster.*;
import static dev.echopantheons.Page.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Short-lived server navigation. The only client input is a page nonce and a button number. */
public final class Journal {
    private static final String[] PATHS={"home","regions","bestiary","rituals","recipes","map","charm","claims"};
    private static final String[] GROUPS={"Строительство","Инструменты","Подношения","Еда и ростки","Материалы",
        "Оружие","Щиты","Броня","Обереги","Печати","Трофеи","Междумирье"};
    private static final String[] SYMBOLS={"runestone","ritual_axe","honey_offering","rice_ball","woven_cloth","kusanagi",
        "aegis_shield","greek_helmet","wind_mantle","loki_seal","gorgon_eye","star_shard"};
    private static final Map<String,String[]> LORE=new LinkedHashMap<>();
    static{Content.rows("lore",v->LORE.put(v[0],v));}

    private final List<String> buttons=new ArrayList<>();
    private final Deque<String> history=new ArrayDeque<>();
    private final int dimension;
    private final Point anchor;
    private long expires;
    private String path,feedback="";
    private Page page;
    private Pilgrim player;
    private java.lang.ref.WeakReference<Market.Contact> contact;
    private Market.Contact vendor(){return contact==null?null:contact.get();}
    public static void speak(Pilgrim p,Market.Contact npc){
        if(!Market.available(npc,p))return;
        p.data().meet(npc.species().id);
        npc.present(p);
        Journal j=new Journal(p,"trade",null);
        j.contact=new java.lang.ref.WeakReference<>(npc);
        p.data().session=j;
        j.dispatch(p,null);
    }
    private void trade(){
        Market.Contact npc=vendor();
        if(!Market.available(npc,player)){close("Подойдите к собеседнику.");return;}
        Kind k=npc.species();
        title(2,k.name,Content.REGION[k.group]+" • Обмен");
        Market.Counter shop=new Market.Counter(npc,player);
        page.add(PORTRAIT,k.id,shop.greeting,-1);
        for(int i=0;i<shop.goods.size();i++){
            Market.Offer o=shop.goods.get(i);
            String icon=o.item.isEmpty()?o.price.keySet().iterator().next():o.item;
            int left=shop.left(i);
            if(left>0)link(LINK,icon,o.text(left),"!buy:"+i+":"+o.tag);
            else page.add(CARD,icon,o.label+" • завтра",-1);
        }
        if(!shop.goods.isEmpty())page.text("Запас восстанавливается через игровые сутки.");
        link("Запись в бестиарии","creature:"+k.id);
    }

    private Journal(Pilgrim p,String page,Point pos){
        anchor=pos;path=page;dimension=p.world().dimension();
    }
    public static void open(Pilgrim p){open(p,"home",null);}
    public static void open(Pilgrim p,String path,Point pos){
        if(!p.alive())return;
        Journal j=new Journal(p,path,pos);
        p.data().session=j;
        j.dispatch(p,null);
    }
    public static void click(Pilgrim p,int nonce,int index){
        if(!p.alive()||p.observer())return;
        Profile d=p.data();
        if(p.now()==d.lastClick)return;
        d.lastClick=p.now();
        if(index==OPEN){open(p);return;}
        if(index==CHARM&&p instanceof Hero){Powers.charm((Hero)p);return;}
        if(index==STRIKE&&p instanceof Hero){
            Hero hero=(Hero)p;hero.state().cut(hero);return;
        }
        Journal j=d.session;
        if(j==null||j.page==null||j.page.nonce!=nonce||p.now()>j.expires||p.world().dimension()!=j.dimension)return;
        String link=null;
        if(index==BACK&&!j.history.isEmpty())link="!back";
        else if(index>=TAB&&index<TAB+PATHS.length)link=PATHS[index-TAB];
        else if(index>=0&&index<j.buttons.size())link=j.buttons.get(index);
        if(link!=null)j.dispatch(p,link);
    }
    private void dispatch(Pilgrim p,String action){
        player=p;
        try{
            expires=p.now()+12000;
            page=new Page();
            page.nonce=ThreadLocalRandom.current().nextInt();
            buttons.clear();feedback="";
            if(action!=null){
                if(action.startsWith("!"))perform(action.substring(1));
                else go(action);
            }
            if(!page.hide){
                page.back=!history.isEmpty();
                page.english=p.data().has("english");
                if(!feedback.isEmpty())page.text(feedback);
                render();
            }else p.data().session=null;
            p.display(page);
        }finally{player=null;}
    }
    private void go(String to){
        if(!path.equals(to)){
            if(history.size()>=24)history.removeFirst();
            history.addLast(path);path=to;
        }
    }
    private void close(String result){
        if(!result.isEmpty())player.notice("§6Эхо §7• §f"+result);
        page.hide=true;
    }
    private void title(int menu,String title,String sub){page.tab=menu;page.title=title;page.subtitle=sub;}
    private void link(int style,String icon,String label,String target){
        page.add(style,icon,label,buttons.size());
        buttons.add(target);
    }
    private void link(String label,String target){link(LINK,"",label,target);}
    private void item(String id){item(id,Content.name(id));}
    private void item(String id,String label){
        if(Content.ITEMS.containsKey(id))link(LINK,id,label,"item:"+id);
        else page.add(CARD,id,label,-1);
    }
    private void price(Map<String,Integer> list){
        list.forEach((key,n)->{
            int count=player.count(key);
            String label=Content.name(key)+"   "+(player.creative()?"x"+n:count+"/"+n);
            if(!player.creative()&&count<n)label="! "+label;
            item(key,label);
        });
    }
    private Site site(){
        return anchor==null||player.world().dimension()!=0?null:player.world().archive().site(anchor);
    }
    private Site localSite(){
        Site s=site();
        return Ritual.usable(player,s)?s:null;
    }
    private Site hintSite(String name){
        if(player.world().dimension()!=0)return null;
        Site source=site();
        if(source!=null&&source.id().equals(name)&&Ritual.visible(player,source))return source;
        double distance=257;
        Site nearest=null;
        for(Site s:player.world().archive().near(player.pos(),17)){
            if(!s.id().equals(name)||!Ritual.visible(player,s))continue;
            double d=player.distance(s.pos);
            if(d<distance){nearest=s;distance=d;}
        }
        return nearest;
    }
    private void perform(String code){
        Profile d=player.data();
        String[] parts=code.split(":",2);
        String val=parts.length<2?"":parts[1];
        Site s=localSite();
        switch(parts[0]){
            case "back":path=history.removeLast();return;
            case "diadem":feedback=Honors.toggle(player);return;
            case "forgetRoad":
                Waystones.forget(d,Integer.parseInt(val));feedback="Метка удалена из вашей Летописи.";return;
            case "saveRoad":
                feedback=Waystones.visit(player,anchor)<0?"Освободите место в списке.":"Знак записан.";return;
            case "fuel":
                feedback=Waystones.charge(player,anchor);return;
            case "travel":{
                String reason=Waystones.depart(player,anchor,Integer.parseInt(val));
                if(reason!=null){feedback=reason;return;}
                close("Стойте на месте, пока откроется путь.");return;
            }
            case "buy":{
                Market.Contact npc=vendor();
                if(!Market.available(npc,player)){close("Подойдите к собеседнику.");return;}
                Market.Counter shop=new Market.Counter(npc,player);
                String[] choice=val.split(":",2);
                int n=Integer.parseInt(choice[0]);
                if(n>=shop.goods.size()||!shop.goods.get(n).tag.equals(choice[1])){
                    feedback="Запасы обновились. Выберите предложение ещё раз.";return;
                }
                feedback=shop.trade(n);return;
            }
            case "locate":{
                if(player.world().dimension()!=0){feedback="Поиск доступен в обычном мире.";return;}
                if(d.delay("search",player.now())>0){feedback="Подождите немного перед новым поиском.";return;}
                int group=Integer.parseInt(val);
                d.cooldown("search",player.now(),40);
                Regions.Bearing result=Regions.locate(player,group,true);
                if(result==null)feedback="В проверенных районах пока нет следов. Повторите поиск дальше или постройте место вручную.";
                else{
                    d.set("track",result.pos.toString());d.set("trackName",result.title);d.flag("estimated",!result.certain);
                    feedback=result.describe(player.pos());
                }
                return;
            }
            case "track":{
                Point target=Point.parse(val);
                if(!player.data().keys().stream().anyMatch(k->k.startsWith("last.")&&d.get(k).equals(val)))return;
                d.set("track",target.toString());d.set("trackName","Место на карте");d.flag("estimated",false);
                feedback=direction();return;
            }
            case "clearMap":d.set("track","");d.set("trackName","");d.flag("estimated",false);return;
            case "recover":feedback=Recovery.retrieve(player,Long.parseLong(val));return;
            case "experience":
                feedback=player instanceof Hero&&Protection.claim((Hero)player)?"Опыт возвращён.":"Нет доступного опыта.";
                return;
            case "recharge":
                if(s==null||s.active()){feedback=Ritual.INVALID;return;}
                feedback=Protection.recharge(player);return;
            case "vision":
                if(d.charm().equals("moon_mirror")){
                    d.flag("night",!d.has("night"));
                    feedback=d.has("night")?"Ночное зрение включено.":"Зрение вернётся в норму после окончания эффекта.";
                }
                return;
            case "equip":feedback=player.equip();return;
            case "remove":feedback=player.remove(false);return;
            case "hide":page.clear=true;feedback="Подсветка выключена.";return;
            case "parcel":feedback=d.collect(player,val)?"Алтарь возвращён.":"Нужно свободное место.";return;
            case "claim":
                if(d.claim(player,val)>0){
                    Chime.AWARD.send(player);
                    feedback="Получено • "+Content.name(val);
                }else feedback="Освободите место в инвентаре.";
                return;
            case "all":{
                int n=0;
                for(String id:Content.ITEMS.keySet())n+=d.claim(player,id);
                for(String id:Content.VANILLA.keySet())n+=d.claim(player,id);
                if(n>0)Chime.AWARD.send(player);
                feedback=n>0?"Получено предметов • "+n:"Нужны свободные места.";return;
            }
            case "copy":{
                if(!d.known(val)||!Content.RITES.containsKey(val))return;
                if(!player.creative()&&player.count("paper")<1){feedback="Нужен один лист бумаги.";return;}
                if(player.give("copied_page",1,"page."+val)!=1){feedback="Нужно одно свободное место.";return;}
                player.pay("paper");
                feedback="Передайте копию другу. Ваши знания остались в Летописи.";return;
            }
            case "study":{
                if(!Content.RITES.containsKey(val))return;
                if(!player.hand().equals("dedication_tablet")&&!player.creative()){
                    feedback="Держите табличку посвящения в руке.";return;
                }
                if(player.hand().equals("dedication_tablet"))player.tag(player.selected(),"dedicate."+val);
                if(!d.known(val))Chime.ENTRY.send(player);
                d.discover(val);go("rite:"+val);return;
            }
            case "dedicate":{
                if(anchor==null||s!=null){feedback=Ritual.INVALID;return;}
                feedback=Ritual.dedicate(player,anchor,val);
                if(localSite()!=null){path="altar";history.clear();}
                return;
            }
            case "hint":{
                s=hintSite(val);
                if(s==null){feedback="Подойдите на 16 блоков к посвящённому алтарю.";return;}
                Ritual.Check c=Ritual.preview(player,s,true);
                page.pattern=s.id();page.origin=s.pos;
                for(Point pos:c.highlight)if(player.distance(pos)<=256)page.marks.add(pos);
                if(page.marks.isEmpty()){feedback="В радиусе 16 недостающих блоков нет.";return;}
                close("Подсветка на минуту. Выключить можно в Летописи.");return;
            }
        }
        if(s==null){close(Ritual.INVALID);return;}
        switch(parts[0]){
            case "fix":case "ascend":case "weave":{
                if(s.active()||!(player instanceof Hero)){feedback=Ritual.LOCKED;break;}
                Hero owner=(Hero)player;
                feedback=parts[0].equals("fix")?Workshop.fix(owner,val):
                    parts[0].equals("ascend")?Workshop.ascend(owner,val):Workshop.weave(owner,val);
                break;
            }
            case "attune":feedback=Ritual.attune(player,s);path="altar";break;
            case "confirm":feedback=Ritual.confirm(player,s);break;
            case "swear":feedback=Ritual.swear(player,s,Integer.parseInt(val));break;
            case "check":path="altar";break;
            case "start":{
                if(!s.scheme().tool.isEmpty())return;
                feedback=Ritual.begin(player,s);
                if(s.active()){page.clear=true;close(feedback);}
                break;
            }
            case "pack":{
                String msg=Ritual.pack(player,s);
                if(localSite()==null){page.clear=true;close(msg);}
                else feedback=msg;
                break;
            }
        }
    }

    private void render(){
        String[] parts=path.split(":",2);
        String val=parts.length<2?"":parts[1];
        switch(parts[0]){
            case "trade":trade();break;
            case "home":home();break;
            case "regions":schools("region");break;
            case "bestiary":schools("bestiary");break;
            case "rituals":schools("rituals");break;
            case "school":school(val);break;
            case "creature":creature(val);break;
            case "rite":rite(val);break;
            case "plan":plan(val);break;
            case "recipes":categories();break;
            case "group":catalogue(Integer.parseInt(val));break;
            case "item":object(val);break;
            case "map":findings();break;
            case "roads":roads(val.equals("edit"));break;
            case "charm":charm();break;
            case "claims":claims();break;
            case "gallery":gallery(val);break;
            case "recovery":recovery(Integer.parseInt(val));break;
            case "altar":altar();break;
            case "workshop":workshop(val);break;
            case "attune":attune();break;
            case "choose":choices();break;
            case "pick":pick(Integer.parseInt(val));break;
            case "select":select(val);break;
            default:home();
        }
    }
    private void home(){
        Profile d=player.data();
        int seals=0,known=0,won=0;
        for(Kind k:Roster.ALL.values()){
            if(k.group<5&&k.chief&&d.defeated(k.id))seals++;
            if(k.elite&&d.known(k.id))known++;
            if(d.defeated(k.id))won++;
        }
        title(0,d.has("heavens")?"Летопись победителя":"Первые следы","Глав "+seals+"/5  •  Ритуалов "+known+"/41");
        if(Recovery.count(d)>0)link(BUTTON,"return_cache","Вернуть вещи • "+Recovery.count(d),"recovery:0");
        if(d.has("track"))link(LINK,"waystone",direction(),"map");
        if(d.has("heavens")){
            link(BUTTON,"@heavens","Галерея побед","gallery");
            link(LINK,"star_shard","Путевые знаки","roads");
            link(LINK,"blank_crown","Объединить свойства","item:blank_crown");
        }else page.add(PORTRAIT,"thor","Начните с любого пантеона. На Севере найдите наковальню грома или постройте её сами.",-1);
        if(!d.has("heavens"))link(BUTTON,"runic_altar","Первый призыв • Тор","rite:thor");
        link(LINK,"dedication_tablet","Построить своё святилище","item:dedication_tablet");
        link(LINK,"trial_banner","Испытания мини-боссов","school:challenges");
        link(LINK,"waystone","Найти место в мире","map");
        page.head("Путь к затмению");
        page.text("Осмотрите плиту при входе в святилище. Четыре печати открывают бой с главой. Победите пять глав, чтобы встретить Безымянного.");
        for(String id:Content.CHIEFS){
            Kind chief=Roster.ALL.get(id);
            link(LINK,id+"_seal",chief.name+(d.defeated(id)?" • победа":""),"rite:"+id);
        }
        link(LINK,"convergence_lens","Обсерватория затмения","rite:nameless");
        page.text("Записи хранятся у персонажа. После смерти и потери книги откройте Летопись клавишей J. Для активации оберега нажмите V.");
        page.text("Побед среди всех известных существ • "+won);
        link("Выключить подсветку","!hide");
    }
    private void schools(String mode){
        int tab=mode.equals("region")?1:mode.equals("bestiary")?2:3;
        title(tab,TABS[tab],tab==3?"41 встреча и ручные схемы":"Пять школ и Междумирье");
        for(int i=0;i<6;i++){
            int won=0,total=0;
            for(Kind k:Roster.ALL.values())if(k.group==i&&(tab==2||k.elite)){
                total++;if(tab==2?player.data().seen(k.id):player.data().defeated(k.id))won++;
            }
            link(LINK,i==5?"convergence_lens":Content.SCHOOL[i]+"_sign",Content.REGION[i]+"   "+won+"/"+total,"school:"+mode+i);
        }
        if(tab==3)link("Все испытания","school:challenges");
    }
    private static String role(Kind k){
        switch(k.rank){
            case "god":return "Божество";
            case "mini":return "Испытание";
            case "chief":return "Глава пантеона";
            case "final":return "Пожиратель преданий";
            case "servant":return "Прислужник";
            default:return k.temper.equals("hostile")?"Враг":k.temper.equals("passive")?"Мирное существо":"Хранитель";
        }
    }
    private void school(String mode){
        boolean trials=mode.equals("challenges"),mobs=mode.startsWith("bestiary");
        int index=trials?5:mode.charAt(mode.length()-1)-'0';
        title(mobs?2:mode.startsWith("region")?1:3,trials?"Испытания":Content.REGION[index],
            trials?"Необязательные поединки":mobs?"Встречи и поведение":"Выберите посвящение");
        Profile d=player.data();
        String last="";
        for(Kind k:Roster.ALL.values())if(trials?k.rank.equals("mini"):k.group==index&&(mobs||k.elite)){
            String section=trials?Content.REGION[k.group]:role(k);
            if(!section.equals(last))page.head(last=section);
            String tag=d.defeated(k.id)?"  +":d.seen(k.id)?"  ◇":"";
            link(LINK,"@"+k.id,k.name+tag,(mobs?"creature:":"rite:")+k.id);
        }
    }
    private void creature(String id){
        Kind k=Roster.ALL.get(id);String[] lore=LORE.get(id);
        Profile d=player.data();
        title(2,k.name,Content.REGION[k.group]+" • "+role(k)+" • "+k.hp+" HP");
        page.add(PORTRAIT,id,lore[1],-1);
        page.status(d.seen(id),"Встречено");
        if(!k.temper.equals("passive"))page.status(d.defeated(id),"Победа");
        if(k.elite){
            page.status(d.known(id),"Рецепт известен");link(BUTTON,"pantheon_codex","Ритуал и схема","rite:"+id);
        }
        page.head("Приметы");page.text(lore[2]);
        if(k.elite&&k.group<5)link(LINK,"waystone","Поиск следов • "+Content.REGION[k.group],"!locate:"+k.group);
        page.head(k.temper.equals("passive")?"Взаимодействие":"Совет");page.text(lore[3]);
        if(k.moves.length>0){
            page.head("Приёмы");
            int seen=0;
            for(int i=0;i<k.moves.length;i++){
                Move m=k.moves[i];
                if(!d.defeated(id)&&!d.observed(id,i+1)&&!player.creative())continue;
                page.text(m.name+" • подготовка "+(m.wind/20f)+" с"+(m.damage>0?", урон "+m.damage:""));seen++;
            }
            if(seen<k.moves.length)page.text("Замечено "+seen+" из "+k.moves.length+". Наблюдайте за боем. Победа откроет все приёмы.");
        }
        Loot loot=Content.LOOT.get(id);
        if(loot!=null&&loot.drops.length>0){
            page.head("Добыча");
            for(String spec:loot.drops){
                String[] pair=spec.split(":");
                item(pair[0],Content.name(pair[0])+" x"+(pair.length==2?pair[1]:"1"));
            }
        }
    }
    private void rite(String id){
        Rite r=Content.RITES.get(id);Blueprint b=Blueprint.get(id);Profile d=player.data();
        title(3,r.kind.name,Content.REGION[r.kind.group]+" • "+role(r.kind));
        String place=r.finale()?"Основание 19 x 19 из камня. Бой пройдёт в Междумирье, 41 x 41.":
            "Арена "+r.size+" x "+r.size+". "+Ritual.window(r)+".";
        page.add(PORTRAIT,id,place,-1);
        link(BUTTON,b.controller,"Схема постройки","plan:"+id);
        Site s=hintSite(id);
        if(s!=null)link(LINK,"reflector","Показать недостающие блоки","!hint:"+id);
        link(LINK,"@"+id,"Поведение и тактика","creature:"+id);
        page.status(d.known(id),"Рецепт известен");
        page.status(d.seen(id),"Встречено");
        page.status(d.defeated(id),"Победа");
        if(!d.known(id))page.text("Чтобы открыть запись для копирования, прочитайте надпись или выберите имя в табличке. Знание не требуется для самого вызова.");
        else link(LINK,"paper","Скопировать за лист бумаги","!copy:"+id);
        if(!b.tool.isEmpty()){page.head("Инструмент • тратит 1 прочности");item(b.tool);}
        if(b.sockets.length>0){
            page.head("Постоянные печати");
            page.text("Разовый расход на общую настройку. Порядок от севера по часовой стрелке.");
            for(String key:b.sockets)item(key+"_seal");
            if(r.finale())item("convergence_lens");
        }
        page.head("Подношение");
        if(r.mini()&&(r.has("tomb")||r.has("trial")||r.has("gong")||r.has("sarcophagus")||r.has("sunjar")||r.has("veil")))
            page.text("В нетронутом природном логове первый вызов без дара. Для повторного и ручного вызова нужны предметы ниже.");
        int n=0;
        for(Map<String,Integer> cost:r.prices){if(n++>0)page.head("Или");price(cost);}
        page.text("Повтор после победы • "+Ritual.waitTime(r.cooldown())+". После поражения • 60 с.");
        page.head("Личные награды");
        r.rewards.forEach((k,v)->item(k,Content.name(k)+" x"+v));
        for(Def def:Content.ITEMS.values())if(def.source.equals(id))item(def.id);
    }

    private void plan(String id){
        Blueprint b=Blueprint.get(id);Rite r=b.rite;
        title(3,"Схема • "+r.kind.name,"Центр 0, 0, 0    Пол Y = -1");
        page.add(PLAN,id,"0",-1);
        Site s=hintSite(id);
        if(s!=null)link(BUTTON,"reflector","Показать недостающие блоки","!hint:"+id);
        else page.text("Осмотрите посвящённый алтарь, чтобы подсветить недостающие блоки на месте.");
        page.head("Подготовка");
        page.text("Север сверху. Наведите на клетку для координат X, Y, Z. Включая центр, нужен сплошной пол "+
            (2*b.radius+1)+" x "+(2*b.radius+1)+". Над ним оставьте минимум 3 блока для прохода.");
        if(id.equals("thor"))page.text("Старая площадка 9 x 9 работает. Для боя лучше 25 x 25 и 6 блоков высоты.");
        if(r.finale())page.text("Основание сделайте из камня или каменных кирпичей. Через врата войдите в Междумирье и коснитесь знака в центре.");
        if(b.controller.equals("pantheon_altar")){
            page.text("Выберите имя в табличке посвящения. Примените её к пустому алтарю пантеона.");
            item("dedication_tablet");
        }
        page.text(Ritual.window(r)+".");
        if(r.has("sand"))page.text("Вне пустыни замените 16 блоков основания на песок в радиусе 7.");
        if(r.has("water")||r.has("oak"))page.text("В радиусе 6 нужен "+(r.has("oak")?"ствол дуба.":"источник воды."));
        if(r.layout=='W')page.text("Заполните четыре чаши вёдрами воды один раз. Под алтарём устройте бассейн 3 x 3 на глубине одного блока.");
        if(r.has("pool"))page.text("Бассейн глубиной "+(r.has("basket")?2:1)+" бл. Внизу нужен непрерывный твёрдый пол. Сделайте ступени с востока и запада.");
        if(r.has("sarcophagus")||r.has("veil")||r.has("sunjar")||r.has("tomb")||r.has("riddle")||r.has("vessel"))
            page.text("На контроллере подтвердите действие «"+Ritual.confirmation(r)+"».");
        if(r.has("runes"))page.text("Откройте четыре руны по часовой стрелке. Вода на севере, перо на востоке, зверь на юге, человек на западе.");
        if(r.has("statues"))page.text("Поверните четыре чаши по часовой стрелке, начиная с севера.");
        if(r.has("drums"))page.text("Западный барабан, северный, восточный. Порядок тонов • низкий, высокий, низкий. Присядьте и нажмите ПКМ для настройки тона.");
        if(r.has("scales"))page.text("Покажите перо левой чаше на западе, скарабея правой на востоке.");
        if(r.has("cups"))page.text("Покажите четырём чашам багряный напиток. Чаши дадут по одному заряду.");
        if(id.equals("susanoo"))page.text("Поставьте на восемь знаков чаши и покажите каждой рисовый напиток. Спишутся восемь напитков и меч при вызове.");
        if(r.has("flames"))page.text("Покажите чаше обол и зажгите три светильника правой кнопкой мыши.");
        if(r.has("dark"))page.text("Погасите каждый из четырёх светильников правой кнопкой мыши.");
        if(r.has("oath"))page.text("Выберите общее условие. Каждый участник должен принять клятву у алтаря.");
        if(b.find("mirror",0)!=null)page.text("Поверните все зеркала к центру правой кнопкой. Направление показывает стрелка у основания.");
        if(b.find("call",0)!=null)page.text(r.has("gong")?"Три удара ритуальным молотом по гонгу.":"Перед вызовом используйте предмет рядом с ядром • "+b.find("call",0).title());
        if(r.has("gong"))item("ritual_hammer");
        page.head("Нужно построить");
        Map<String,Integer> costs=new LinkedHashMap<>();
        Set<Integer> levels=new TreeSet<>();
        for(Blueprint.Cell c:b.cells){costs.merge(c.block,1,Integer::sum);levels.add(c.offset.y);}
        costs.forEach((key,n)->{
            if(Content.ITEMS.containsKey(key))item(key,Content.name(key)+" x"+n);
            else page.text((key.equals("solid")?"Твёрдый блок":key.equals("water")?"Вода":key.equals("anvil")?"Наковальня":Content.name(key))+" x"+n);
        });
        for(int level:levels){
            if(level!=0)page.add(PLAN,id,String.valueOf(level),-1);
            page.head("Координаты • Y = "+level);
            Map<String,StringJoiner> lines=new LinkedHashMap<>();
            for(Blueprint.Cell c:b.cells)if(c.offset.y==level)
                lines.computeIfAbsent(c.title(),k->new StringJoiner("   ")).add("("+c.offset.x+", "+c.offset.z+")");
            lines.forEach((name,positions)->page.text(name+" • "+positions));
        }
    }

    private static int category(Def item){
        switch(item.cat){
            case "block":case "altar":case "tree":case "sign":case "tablet":return 0;
            case "tool":case "book":return 1;
            case "offering":return 2;
            case "seed":case "food":return 3;
            case "material":return 4;
            case "weapon":case "staff":case "relic":return 5;
            case "shield":return 6;
            case "helmet":case "chestplate":case "leggings":case "boots":return 7;
            case "charm":return 8;
            case "seal":return 9;
            case "trophy":return 10;
            default:return 11;
        }
    }
    private void categories(){
        title(4,"Предметы и рецепты","Верстак, материалы и добыча");
        for(int i=0;i<GROUPS.length;i++)link(LINK,SYMBOLS[i],GROUPS[i],"group:"+i);
    }
    private void catalogue(int group){
        title(4,GROUPS[group],"Нажмите на предмет для рецепта");
        for(Def item:Content.ITEMS.values())if(category(item)==group&&!item.fixture)item(item.id);
    }
    private void object(String id){
        Def d=Content.ITEMS.get(id);
        if(d==null){categories();return;}
        title(4,d.name,GROUPS[category(d)]);
        if(!d.block||d.seed)page.add(PICTURE,id,d.name+(d.durability>0?"\nПрочность "+d.durability:"")+
            (d.attack>1&&!d.cat.equals("food")?"\nУрон "+d.attack:"")+(d.armor?"\nЗащита "+d.defence():""),-1);
        else page.add(CARD,id,d.name,-1);
        if(!d.tip.isEmpty())page.text(d.tip);
        if(id.equals("horn_ward")){
            String pos=player.data().get("last.minotaur");
            if(!pos.isEmpty())link(BUTTON,"horn_ward","Отметить вход • "+Point.parse(pos).label(),"!track:"+pos);
        }
        if(id.equals("blank_crown")||id.equals("woven_crown"))
            page.text("Раздел «Мастерская» на свободном алтаре. Для плетения нужны пустой венец и два разных оберега из списка.");
        if(id.equals("waystone")){
            page.text("Установите два знака в обычном мире. ПКМ записывает место в Летопись и открывает список ранее посещённых знаков. Одна жемчужина Края даёт четыре перехода. Во время боя путь закрыт.");
            link(LINK,"waystone","Мои путевые знаки","roads");
        }
        if(id.equals("heart_of_legends"))
            page.text("Откройте мастерскую на свободном алтаре с оружием в руке. Одно улучшение на предмет.");
        if(d.id.equals("dedication_tablet"))page.text("ПКМ в воздухе открывает выбор имени. После выбора используйте табличку на пустом алтаре.");
        if(id.equals("copied_page"))page.text("Скопируйте открытую статью за один лист бумаги. Дайте копию другу, чтобы он прочитал её правой кнопкой.");
        if(d.seed){
            page.text("У кузнеца и сатира • 2 за изумруд. В храме этого пантеона найдётся сундук с запасом.");
            if(id.equals("olive_sapling"))page.text("Также примените 4 дубовых саженца и самородок золота на отдельной мраморной чаше.");
            else page.text("Пшеницу или семена с соответствующим знаком принимает и чаша источника вне алтаря.");
        }
        String source=Content.SOURCE.get(id);
        if(source!=null)link(LINK,"@"+source,"Источник • "+Roster.ALL.get(source).name,"creature:"+source);
        if(d.armor)page.text("Набор • "+Content.REGION[d.group]+". Бонусы при двух и четырёх надетых частях.");
        if(d.recipes.isEmpty()){
            if(id.equals("rice")||id.equals("cucumber")||id.equals("flax")){
                page.text("Вырастите на пашне рядом с водой. Соберите зрелое растение.");item(id+"_seed");
            }else if(id.equals("olive_branch")||id.equals("olive")||d.cat.equals("tree")){
                page.text("Оливы дают плоды и ветви в листьях. Нижнее бревно возвращает саженец.");item("olive_sapling");
            }else if(id.equals("home_token"))page.text("Домовой отдаст жетон за два хлеба в славянском лагере. Примените жетон на отдельном дубовом идоле.");
            else if(id.equals("woven_crown"))page.text("Доступно после победы в Междумирье.");
        }
        int i=0;
        for(Recipe r:d.recipes){
            page.head((++i>1?"Или • ":"")+(r.shaped?"По схеме":"Любой порядок"));
            page.add(RECIPE,Integer.toString(Content.RECIPES.indexOf(r)),"",-1);
            if(r.ingredients.containsKey("iron_sword")||r.ingredients.containsKey("iron_axe")||r.ingredients.containsKey("blank_shield"))
                page.text("Заготовка должна быть без чар и собственного имени.");
            price(r.ingredients);
        }
        boolean first=true;
        for(Recipe r:Content.RECIPES)if(r.ingredients.containsKey(id)){
            if(first){first=false;page.head("Из этого делают");}
            item(r.output);
        }
    }
    private String direction(){
        Profile d=player.data();
        if(!d.has("track"))return "";
        if(player.world().dimension()!=0)return "Указатель ведёт в обычный мир.";
        return new Regions.Bearing(Point.parse(d.get("track")),"",d.get("trackName"),!d.has("estimated")).describe(player.pos());
    }
    private void roads(boolean edit){
        Profile d=player.data();
        boolean here=Waystones.nearby(player,anchor);
        int current=here?Waystones.index(d,anchor):-1,n=Waystones.fuel(d);
        boolean connected=here&&Waystones.known(player,current);
        title(5,edit?"Удалить метку":"Путевые знаки","Личный запас • "+n+"/"+Waystones.USES);
        if(here&&!edit){
            if(connected){
                page.text("Вы у знака "+(current+1)+" • "+anchor.label());
                if(n==0)link(BUTTON,"ender_pearl","4 перехода за жемчуг Края","!fuel");
            }else{
                page.text("В Летописи восемь мест. Удалите старую метку, если список заполнен.");
                link(BUTTON,"waystone","Запомнить этот знак","!saveRoad");
            }
        }
        if(edit)page.text("Нажатие удаляет запись только у вас. Блок и заряд сохранятся.");
        else if(!connected)page.text("ПКМ по знаку в обычном мире добавляет его в список. Для перехода подойдите к знакомому знаку.");
        int count=0;
        boolean missing=false;
        for(int i=0;i<Waystones.CAPACITY;i++){
            Point q=Waystones.point(d,i);if(q==null)continue;
            count++;
            String label="№"+(i+1)+"  •  "+q.label();
            if(edit){link(WARN,"waystone",label,"!forgetRoad:"+i);continue;}
            if(i==current)continue;
            if(!Waystones.known(player,i)){
                missing=true;
                page.add(CARD,"waystone","×  "+label,-1);
            }
            else if(connected&&n>0)link(BUTTON,"waystone","К знаку "+label,"!travel:"+i);
            else link(LINK,"waystone",label,"!track:"+q);
        }
        if(!edit){
            if(missing)page.text("× Знак убрали или заменили. Посетите новый знак, чтобы снова открыть путь.");
            if(count<=1)page.text("Для первого маршрута посетите два разных знака.");
            if(connected)page.text("Один переход расходует один заряд. После выбора стойте на месте. Во время боя путь закрыт.");
            if(count>0)link("Изменить список • "+count+"/"+Waystones.CAPACITY,"roads:edit");
            item("waystone","Рецепт путевых знаков");
        }else link("Готово","roads");
    }
    private void findings(){
        title(5,"Карта находок","Последние места • X, Y, Z");
        if(player.data().has("track")){
            page.text(direction());link("Снять указатель","!clearMap");
        }
        link(LINK,"waystone","Путевые знаки • "+Waystones.fuel(player.data())+" из "+Waystones.USES,"roads");
        page.head("Поиск следов • до 4096 м");
        for(int i=0;i<5;i++)link(LINK,Content.SCHOOL[i]+"_sign",Content.REGION[i],"!locate:"+i);
        page.text("Если место ещё не найдено, указатель ведёт к возможной площадке. Там может оказаться другой биом. Вернитесь к карте, чтобы обновить направление.");
        page.head("Осмотренные места");
        int found=0;
        for(int i=0;i<5;i++){
            String pos=player.data().get("last.camp"+i);
            if(!pos.isEmpty()){link(LINK,Content.SCHOOL[i]+"_sign","Лагерь • "+Content.REGION[i]+" "+pos,"!track:"+pos);found++;}
        }
        for(Kind k:Roster.ALL.values()){
            String pos=player.data().get("last."+k.id);
            if(pos.isEmpty())continue;
            link(LINK,"@"+k.id,k.name+" • "+pos,"!track:"+pos);
            found++;
        }
        if(found==0)page.text("Пока нет записей. Осмотрите алтарь или плиту у входа. Биом можно обойти, построив место вручную.");
        link("Ручные схемы","rituals");
    }
    private void charm(){
        title(6,"Оберег","Надеть из руки • применить V");
        Profile d=player.data();
        Def c=Content.ITEMS.get(d.charm());
        if(c==null){
            page.text("Ячейка свободна. Возьмите оберег в основную руку. Сменить его можно через 5 секунд после боя.");
            link(BUTTON,"woven_crown","Надеть из руки","!equip");
        }else{
            page.add(PICTURE,c.id,c.name+"\nПрочность "+(c.durability-d.number("wear"))+"/"+c.durability,-1);
            page.text(c.tip);
            if(c.id.equals("woven_crown"))page.text(Workshop.describe(d.get("mark"))+" • по 50% пассивных свойств");
            if(d.get("mark").equals("spent"))page.status(false,"Узел развязан. Зарядите у алтаря.");
            if(c.cooldown>0)page.text("Восстановление • "+Ritual.waitTime(d.delay(c.id,player.now())));
            if(c.id.equals("moon_mirror"))
                link(BUTTON,c.id,d.has("night")?"Выключить ночное зрение":"Включить ночное зрение","!vision");
            link(BUTTON,c.id,"Снять оберег","!remove");
        }
        link("Все обереги","group:8");
    }
    private void recovery(int part){
        Profile d=player.data();
        List<Long> ids=Recovery.items(d);
        int pageCount=Math.max(1,(ids.size()+Recovery.PAGE-1)/Recovery.PAGE);
        part=Math.min(pageCount-1,Math.max(0,part));
        title(7,"Сундук возврата","Личные вещи • "+ids.size()+(pageCount>1?"  ·  Набор "+(part+1)+"/"+pageCount:""));
        if(ids.isEmpty())page.text("Сундук пуст. Вещи, потерянные в Междумирье, доступны здесь и в разделе «Награды».");
        else{
            link(BUTTON,"return_cache","Забрать всё, что влезет","!recover:0");
            if(part>0)link("Предыдущие стопки","recovery:"+(part-1));
            for(int i=part*Recovery.PAGE;i<Math.min(ids.size(),(part+1)*Recovery.PAGE);i++){
                long id=ids.get(i);
                link(LINK,Recovery.icon(d,id),Recovery.label(d,id),"!recover:"+id);
            }
            if(part+1<pageCount)link("Следующие стопки","recovery:"+(part+1));
            page.text("Нажмите на предмет, чтобы забрать его отдельно. Каждой стопке нужен свободный слот.");
        }
        link("Все награды","claims");
    }
    private void gallery(String group){
        Profile d=player.data();
        if(group.isEmpty()){
            int won=0;
            for(String id:Content.RITES.keySet())if(d.defeated(id))won++;
            title(7,"Галерея побед","Испытания • "+won+"/"+Content.RITES.size());
            boolean open=d.has("heavens");
            page.add(PORTRAIT,"heavens",Honors.NAME+(open?
                ". Украшение над шлемом. Не занимает слот и не меняет силу.":". Впервые победите Безымянного и получите право на награду."),-1);
            if(open)link(BUTTON,"@heavens",Honors.worn(d)?"Скрыть венец":"Надеть венец","!diadem");
            else link(LINK,"convergence_lens","Путь к Безымянному","rite:nameless");
            page.head("Личные победы");
            for(int i=0;i<6;i++){
                int n=0,total=0;
                for(Kind k:Roster.ALL.values())if(k.elite&&k.group==i){
                    total++;
                    if(d.defeated(k.id))n++;
                }
                link(LINK,i==5?"convergence_lens":Content.SCHOOL[i]+"_sign",Content.REGION[i]+"  •  "+n+"/"+total,"gallery:"+i);
            }
            return;
        }
        int index=Integer.parseInt(group);
        title(7,Content.REGION[index],"Число побед • нажмите для записи");
        for(Kind k:Roster.ALL.values())if(k.elite&&k.group==index){
            int wins=d.number("victory."+k.id);
            link(wins>0?BUTTON:LINK,"@"+k.id,k.name+(wins>0?"  ×"+wins:""),"creature:"+k.id);
        }
        link("Галерея побед","gallery");
    }
    private void claims(){
        title(7,"Награды","Получение и возврат");
        Profile d=player.data();
        link(d.has("heavens")?BUTTON:LINK,"@heavens","Галерея побед","gallery");
        int entries=0;
        if(Recovery.count(d)>0){
            entries++;
            link(BUTTON,"return_cache","Сундук возврата • "+Recovery.count(d),"recovery:0");
        }
        if(d.number("saved.xp")>0){
            entries++;
            link(BUTTON,"funerary_amulet","Забрать опыт • "+d.number("saved.xp"),"!experience");
        }
        for(String tag:d.parcels()){
            if(entries++==10)break;
            link(BUTTON,"pantheon_altar","Вернуть алтарь • "+Ritual.label(tag),"!parcel:"+tag);
        }
        List<String> due=new ArrayList<>();
        for(String key:Content.ITEMS.keySet())if(d.pending(key)>0)due.add(key);
        for(String key:Content.VANILLA.keySet())if(d.pending(key)>0)due.add(key);
        if(due.isEmpty()&&entries==0)page.text("Все награды получены. Если багаж полон, ваши предметы останутся здесь до следующего визита.");
        else if(!due.isEmpty()){
            link(BUTTON,"heart_of_legends","Забрать доступное","!all");
            for(String key:due)link(LINK,key,Content.name(key)+" x"+d.pending(key),"!claim:"+key);
        }
        page.head("Как получить награду");
        page.text("Нанесите 1% базового здоровья, выполните задачу, одолейте двух помощников, исцелите союзников на 8 HP или примите щитом 10 урона.");
        page.text("При победе оставайтесь в пределах 64 блоков. Гибель в этой зоне сохраняет право на награду на две минуты.");
    }

    private void choices(){
        String block=anchor==null?"":player.world().at(anchor);
        title(3,block.equals("challenge_focus")?"Место испытания":"Табличка посвящения","Сначала выберите пантеон");
        for(int i=0;i<(block.equals("challenge_focus")?5:6);i++)
            link(LINK,i==5?"convergence_lens":Content.SCHOOL[i]+"_sign",Content.REGION[i],"pick:"+i);
        if(anchor!=null&&block.equals("pantheon_altar"))
            page.text("Посвящение расходует одну табличку. Бой начинается отдельно.");
    }
    private void pick(int group){
        String block=anchor==null?"":player.world().at(anchor);
        title(3,Content.REGION[group],"Знание рецепта не требуется");
        for(Rite r:Content.RITES.values())if(r.kind.group==group&&(anchor==null||Blueprint.get(r.kind.id).controller.equals(block)))
            link(LINK,"@"+r.kind.id,r.kind.name,"select:"+r.kind.id);
    }
    private void select(String id){
        Blueprint b=Blueprint.get(id);
        title(3,b.rite.kind.name,"Посвящение • "+Content.REGION[b.rite.kind.group]);
        page.add(PORTRAIT,id,ritualDescription(b),-1);
        String key=anchor==null?"study":"dedicate";
        if(anchor==null){
            link(BUTTON,"dedication_tablet","Выбрать имя","!"+key+":"+id);
            page.text("Табличка остаётся у вас до установки на алтарь.");
        }else{
            if(b.controller.equals("pantheon_altar"))page.text("Расход • одна табличка посвящения. Вызов выполняется отдельно.");
            link(BUTTON,b.controller,"Подтвердить посвящение","!"+key+":"+id);
        }
        link("Как построить","plan:"+id);
    }
    private String ritualDescription(Blueprint b){
        return Content.name(b.controller)+"\n"+Ritual.window(b.rite)+".";
    }
    private void altar(){
        Site s=localSite();
        if(s==null){close(Ritual.INVALID);return;}
        Rite r=s.rite();Blueprint b=s.scheme();
        title(3,r.kind.name+" • "+Content.name(b.controller),s.pos.label());
        if(s.active()){
            page.head("Идёт испытание");
            Encounter fight=Encounter.resume(player.world(),s.get("active"));
            if(fight!=null)page.text(fight.summary());
            if(r.has("oath")&&!Ritual.sworn(player,s))link(BUTTON,"oath_link",
                "Принять • "+Blueprint.OATHS[s.number("oath")-1],"!swear:"+(s.number("oath")-1));
            link("Тактика","creature:"+s.id());
            return;
        }
        Ritual.refresh(player.world(),s);
        Ritual.Check c=Ritual.preview(player,s);
        page.status(c.valid(),c.status());
        page.text("Дар • "+(c.cost.isEmpty()?"первое испытание без платы":Content.describe(c.cost)));
        if(b.sockets.length>0){
            if(!s.attuned())link(BUTTON,"seal_pedestal","Установить печати","attune");
            else page.status(true,"Печати уже установлены");
        }
        if(r.has("oath")&&!Ritual.sworn(player,s)){
            page.head("Общая клятва");
            for(int i=0;i<3;i++)if(!s.has("oath")||s.number("oath")==i+1)
                link(LINK,"oath_link",Blueprint.OATHS[i],"!swear:"+i);
        }
        if(!Ritual.confirmation(r).isEmpty()&&!s.has("confirm"))
            link(WARN,"",Ritual.confirmation(r),"!confirm");
        if(c.valid()){
            if(b.tool.isEmpty()){
                if(r.finale())page.text("Плата за открытие врат. Выход до начала боя не возвращает дар.");
                link(BUTTON,b.controller,r.finale()?"Открыть врата":"Начать испытание","!start");
            }else{
                player.data().toolSite=s.pos+"."+s.id();
                player.data().toolPrepared=player.now()+600;
                page.add(CARD,b.tool,"Закройте окно и примените инструмент к алтарю в течение 30 с.",-1);
            }
        }
        link(LINK,"inscription","Схема постройки","plan:"+s.id());
        link(LINK,"pantheon_codex","Рецепты и условия","rite:"+s.id());
        if(!c.highlight.isEmpty())link(LINK,"reflector","Показать недостающие блоки","!hint:"+s.id());
        else link("Выключить подсветку","!hide");
        link("Проверить заново","!check");
        if(c.issues.size()>1){
            page.head("Что осталось");
            for(int i=1;i<c.issues.size();i++)page.status(false,c.issues.get(i));
        }
        link(BUTTON,"forge_ward","Мастерская • ремонт и улучшения","workshop");
        page.head("Инвентарь");
        price(c.cost);
        if(!b.tool.isEmpty())item(b.tool);
        if(player.data().charm().equals("fate_amulet")&&player.data().get("mark").equals("spent"))
            link(BUTTON,"fate_amulet","Завязать узел • 4 нити и самородок","!recharge");
        page.head("Перенос");
        page.text("Алтарь вернётся в инвентарь вместе с посвящением и оттисками. Печати не извлекаются.");
        link(WARN,b.controller,"Снять алтарь","!pack");
    }
    private void workshop(String first){
        Site site=localSite();
        if(site==null||site.active()||!(player instanceof Hero)){close(Ritual.INVALID);return;}
        Hero p=(Hero)player;
        title(3,"Мастерская",site.pos.label()+" • вне боя");
        if(first.isEmpty()){
            Def d=Content.ITEMS.get(p.hand());
            if(d!=null&&d.durability>0){
                page.add(PICTURE,d.id,d.name+"\nПрочность • "+(d.durability-p.wear(p.selected()))+"/"+d.durability,-1);
                int n=Workshop.gain(p,d);
                if(n>0){
                    page.text("Цена ремонта • "+Content.describe(Content.cost(Workshop.price(d))));
                    if(Workshop.bonus(p))page.text("Кузнечный оберег • +20% к ремонту за 1 прочность. Заряд вернётся через минуту.");
                    link(BUTTON,"forge_ward","Починить • +"+n,"!fix:"+d.id);
                }
                if(Workshop.canUpgrade(d)){
                    if(p.tag().isEmpty()){
                        page.head("Сердце преданий");
                        page.text("Урон способности +10%. Восстановление быстрее на 10%. Имя, чары и прочность сохраняются.");
                        link(WARN,"heart_of_legends","Потратить 1 сердце","!ascend:"+d.id);
                    }else page.status(true,"Оружие отмечено");
                }
            }else page.text("Для ремонта возьмите предмет пантеона в основную руку. Божественное оружие можно улучшить сердцем.");
            link(BUTTON,"woven_crown","Сплести венец","workshop:pair");
            link("Вернуться к испытанию","altar");
            return;
        }
        page.head("Венец пяти небес");
        String[] selected=first.split(":");
        if(selected.length==2){
            String a=selected[0],b=selected[1];
            if(Workshop.pair(a,b).isEmpty())return;
            page.text("Три предмета будут израсходованы. Венец получит по половине пассивных свойств каждого оберега.");
            price(Content.cost("blank_crown "+a+" "+b));
            link(WARN,"woven_crown","Подтвердить плетение","!weave:"+first);
            link("Выбрать заново","workshop:pair");
        }else{
            boolean second=Workshop.PASSIVE.contains(first);
            page.text(second?"Первое свойство • "+Content.name(first)+". Выберите второе.":"Выберите два разных оберега. Работают только пассивные свойства по 50%. Цена • оба оберега и пустой венец.");
            for(String id:Workshop.PASSIVE)if(!id.equals(first))
                link(LINK,id,Content.name(id)+" • "+p.count(id),"workshop:"+(second?first+":":"")+id);
        }
    }
    private void attune(){
        Site s=localSite();
        if(s==null||s.active()){close(Ritual.INVALID);return;}
        title(3,"Настройка • "+s.rite().kind.name,"Постоянные оттиски");
        page.text("Предметы ниже будут потрачены один раз. После поражения, перезапуска и переноса новые печати не нужны.");
        price(Ritual.sealPrice(s));
        if(!s.attuned())link(WARN,"seal_pedestal","Потратить и установить","!attune");
        else page.status(true,"Печати установлены.");
    }

    /** Right click handlers are also used by the legacy client with no offhand. */
    public static boolean use(Pilgrim p){
        String key=p.hand();
        if(key.equals("pantheon_codex")){open(p);return true;}
        if(key.equals("dedication_tablet")){open(p,"choose",null);return true;}
        if(key.equals("copied_page")){
            String tag=p.tag();
            if(tag.startsWith("page.")&&Content.RITES.containsKey(tag.substring(5))){
                if(!p.data().known(tag.substring(5)))Chime.ENTRY.send(p);
                p.data().discover(tag.substring(5));open(p,"rite:"+tag.substring(5),null);
            }else p.notice("На странице нет записи.");
            return true;
        }
        return false;
    }
    public static boolean block(Pilgrim p,Point pos){
        if(p.world().dimension()==1)return Passages.interact(p,pos,p.world().at(pos));
        if(!p.reach(pos))return false;
        Realm w=p.world();String id=w.at(pos);
        if(w.dimension()!=0)return false;
        Def held=Content.ITEMS.get(p.hand());
        if(held!=null&&held.block&&p.crouching())return false;
        if(id.equals(Waystones.BLOCK)){
            if(!Waystones.nearby(p,pos))return false;
            Waystones.visit(p,pos);
            open(p,"roads",pos);return true;
        }
        if(id.equals("slavic_marker")&&p.hand().equals("home_token")){
            p.notice(Ecology.invite(p,pos));return true;
        }
        if((id.endsWith("_marker")||id.equals("water_bowl"))&&Ritual.associated(w,pos)==null){
            String result=Garden.offer(p,pos,id);
            if(result!=null){p.notice(result);return true;}
        }
        if(Ritual.controller(id)){
            Site s=Ritual.visit(p,pos);
            if(s!=null&&s.rite().finale()&&s.active()){
                p.notice(Passages.enter(p,s));return true;
            }
            if(s==null){
                String choose="choose";
                if(p.hand().equals("dedication_tablet")&&p.tag().startsWith("dedicate.")){
                    String name=p.tag().substring(9);
                    Blueprint b=Blueprint.get(name);
                    if(b!=null&&id.equals(b.controller))choose="select:"+name;
                }
                open(p,choose,pos);return true;
            }
            Profile d=p.data();
            String tool=s.scheme().tool;
            if(!s.active()&&!tool.isEmpty()&&p.hand().equals(tool)&&d.toolPrepared>p.now()
                &&d.toolSite.equals(pos+"."+s.id())){
                d.toolPrepared=0;d.toolSite="";d.session=null;
                p.notice("§6"+s.rite().kind.name+" §7• §f"+Ritual.begin(p,s));
                if(s.active()){Page empty=new Page();empty.clear=true;empty.hide=true;p.display(empty);}
                return true;
            }
            open(p,"altar",pos);return true;
        }
        if(id.equals("inscription")){
            Site target=null;long distance=Long.MAX_VALUE;
            for(Site s:w.archive().near(pos,28)){
                if(s.has("camp")&&s.get("slab").equals(pos.toString())){
                    int group=s.number("school")-1;
                    if(!p.data().has("visited."+s.pos))Chime.DISCOVERY.send(p);
                    p.data().flag("visited."+s.pos,true);p.data().set("last.camp"+group,s.pos.toString());
                    open(p,"school:bestiary"+group,pos);return true;
                }
                if(!s.named()||!w.at(s.pos).equals(s.scheme().controller))continue;
                long d=s.pos.distanceSq(pos);
                if(s.get("slab").equals(pos.toString()))d=0;
                if(d<distance){target=s;distance=d;}
            }
            if(target!=null){
                if(target.rite().mini())p.data().flag("hint."+target.id(),true);
                p.data().discover(target.id());p.data().set("last."+target.id(),target.pos.toString());
                if(!p.data().has("visited."+target.pos))Chime.DISCOVERY.send(p);
                p.data().flag("visited."+target.pos,true);
                open(p,"rite:"+target.id(),target.pos);
            }else open(p,"rituals",null);
            return true;
        }
        String action=Ritual.touch(p,pos);
        if(action!=null){if(!action.isEmpty())p.notice("§6"+Content.name(id)+" §7• §f"+action);return true;}
        return false;
    }
    public static boolean allowBreak(Pilgrim p,Point pos){
        Realm w=p.world();
        if(w.dimension()!=0)return true;
        Site s=w.archive().site(pos);
        if(s!=null&&s.named()&&w.at(pos).equals(s.scheme().controller)){
            p.notice(Ritual.pack(p,s));
            return false;
        }
        if(Ritual.fixed(w,pos)){p.notice("Сначала завершите бой или перенесите алтарь.");return false;}
        return true;
    }
}
