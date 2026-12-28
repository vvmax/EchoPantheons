package dev.echopantheons;

import dev.echopantheons.Archive.*;
import dev.echopantheons.Content.*;
import dev.echopantheons.Roster.*;
import static dev.echopantheons.Page.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/** Short-lived server navigation. The only client input is a page nonce and a button number. */
public final class Journal {
    private static final String[] PATHS={"home","regions","bestiary","rituals","recipes","map","charm","claims"};
    private static final String[] GROUPS={"Строительство","Инструменты","Подношения","Еда и ростки","Материалы",
        "Оружие","Щиты","Броня","Обереги","Печати","Трофеи","Междумирье"};
    private static final String[] EN_GROUPS={"Building","Tools","Offerings","Food and crops","Materials",
        "Weapons","Shields","Armour","Charms","Seals","Trophies","Interworld"};
    private String categoryName(int i){return (lang==Language.EN?EN_GROUPS:GROUPS)[i];}
    private static final String[] SYMBOLS={"runestone","ritual_axe","honey_offering","rice_ball","woven_cloth","kusanagi",
        "aegis_shield","greek_helmet","wind_mantle","loki_seal","gorgon_eye","star_shard"};

    private final List<String> buttons=new ArrayList<>();
    private static final class Visit {
        final String path,link;
        Visit(String path,String link){this.path=path;this.link=link;}
    }
    private final Deque<Visit> history=new ArrayDeque<>();
    private String restoreLink;
    private final int dimension;
    private final Point anchor;
    private Site inspected;
    private Map<String,Integer> quoted;
    private long expires;
    private String path,feedback="";
    private Page page;
    private Pilgrim player;
    private Language lang;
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
        if(!Market.available(npc,player)){close(lang.tr("Подойдите к собеседнику.","Move closer to talk."));return;}
        Kind k=npc.species();
        title(2,lang.mob(k),lang.region(k.group)+lang.tr(" • Обмен"," • Trade"));
        Market.Counter shop=new Market.Counter(npc,player);
        page.add(PORTRAIT,k.id,shop.greeting,-1);
        for(int i=0;i<shop.goods.size();i++){
            Market.Offer o=shop.goods.get(i);
            String icon=o.item.isEmpty()?o.price.keySet().iterator().next():o.item;
            int left=shop.left(i);
            if(left>0)link(LINK,icon,o.text(left),"!buy:"+i+":"+o.tag);
            else page.add(CARD,icon,o.label+lang.tr(" • завтра"," • tomorrow"),-1);
        }
        if(!shop.goods.isEmpty())page.text(lang.tr("Запас восстанавливается через игровые сутки.","Stock replenishes after one game day."));
        link(lang.tr("Запись в бестиарии","View bestiary entry"),"creature:"+k.id);
    }

    private Journal(Pilgrim p,String page,Point pos){
        anchor=pos;path=page;dimension=p.world().dimension();
        if(anchor!=null&&dimension==0)inspected=p.world().archive().site(anchor);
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
        player=p;lang=p.lang();
        try{
            expires=p.now()+12000;
            page=new Page();
            page.nonce=ThreadLocalRandom.current().nextInt();
            buttons.clear();feedback="";restoreLink=null;
            if(action!=null){
                if(action.startsWith("!"))perform(action.substring(1));
                else go(action);
            }
            if(!page.hide){
                page.back=!history.isEmpty();
                page.english=lang==Language.EN;
                if(!feedback.isEmpty())page.text(feedback);
                render();
                if(restoreLink!=null)page.focus=buttons.indexOf(restoreLink);
            }
            if(page.hide)p.data().session=null;
            p.display(page);
        }finally{player=null;}
    }
    private void go(String to){
        if(!path.equals(to)){
            if(history.size()>=24)history.removeFirst();
            history.addLast(new Visit(path,to));path=to;
        }
    }
    private void close(String result){
        if(!result.isEmpty())player.notice(lang.tr("§6Эхо §7• §f","§6Echo §7• §f")+result);
        page.hide=true;
    }
    private void title(int menu,String title,String sub){page.tab=menu;page.title=title;page.subtitle=sub;}
    private void link(int style,String icon,String label,String target){
        page.add(style,icon,label,buttons.size());
        buttons.add(target);
    }
    private void link(String label,String target){link(LINK,"",label,target);}
    private void item(String id){item(id,lang.item(id));}
    private void item(String id,String label){
        if(Content.ITEMS.containsKey(id))link(LINK,id,label,"item:"+id);
        else page.add(CARD,id,label,-1);
    }
    private void price(Map<String,Integer> list){
        list.forEach((key,n)->{
            int count=player.count(key);
            String label=lang.item(key)+"   "+(player.creative()?"x"+n:count+"/"+n);
            if(!player.creative()&&count<n)label="! "+label;
            item(key,label);
        });
    }
    private Site site(){
        return anchor==null||player.world().dimension()!=0?null:player.world().archive().site(anchor);
    }
    private Site localSite(){
        Site s=site();
        return s==inspected&&Ritual.usable(player,s)?s:null;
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
            case "back":{
                Visit step=history.removeLast();
                path=step.path;restoreLink=step.link;return;
            }
            case "goal":
                if(Content.RITES.containsKey(val)&&enabled(val)){
                    d.set("goal",val);
                    feedback=lang.tr("Ритуал закреплён на главной странице.","Rite pinned to Overview.");
                }
                return;
            case "unpin":d.set("goal","");return;
            case "diadem":feedback=Honors.toggle(player);return;
            case "forgetRoad":
                Waystones.forget(d,Integer.parseInt(val));feedback=lang.tr("Метка удалена из вашей Летописи.","Removed from your Chronicle.");return;
            case "saveRoad":
                feedback=Waystones.visit(player,anchor)<0?lang.tr("Освободите место в списке.","Free up a slot in the list."):lang.tr("Знак записан.","Waystone recorded.");return;
            case "fuel":
                feedback=Waystones.charge(player,anchor);return;
            case "travel":{
                String reason=Waystones.depart(player,anchor,Integer.parseInt(val));
                if(reason!=null){feedback=reason;return;}
                close(lang.tr("Стойте на месте, пока откроется путь.","Stand still while the path opens."));return;
            }
            case "buy":{
                Market.Contact npc=vendor();
                if(!Market.available(npc,player)){close(lang.tr("Подойдите к собеседнику.","Move closer to talk."));return;}
                Market.Counter shop=new Market.Counter(npc,player);
                String[] choice=val.split(":",2);
                int n=Integer.parseInt(choice[0]);
                if(n>=shop.goods.size()||!shop.goods.get(n).tag.equals(choice[1])){
                    feedback=lang.tr("Запасы обновились. Выберите предложение ещё раз.","Stock has changed. Choose an offer again.");return;
                }
                feedback=shop.trade(n);return;
            }
            case "locate":{
                if(player.world().dimension()!=0){feedback=lang.tr("Поиск доступен в обычном мире.","Search is available in the Overworld.");return;}
                if(d.delay("search",player.now())>0){feedback=lang.tr("Подождите немного перед новым поиском.","Wait a moment before searching again.");return;}
                int group=Integer.parseInt(val);
                if(!player.world().rules().school(group)){feedback=disabled();return;}
                d.cooldown("search",player.now(),40);
                Regions.Bearing result=Regions.locate(player,group,true);
                if(result==null&&player.world().rules().frequency==0)
                    feedback=lang.tr("Новых мест не возникает. Постройте святилище по схеме.","New sites are disabled. Build a shrine using the plan.");
                else if(result==null)feedback=lang.tr("В проверенных районах пока нет следов. Повторите поиск дальше или постройте место вручную.","No signs nearby. Search farther afield or build the site yourself.");
                else{
                    d.set("track",result.pos.toString());d.set("trackName",result.title);d.flag("estimated",!result.certain);
                    feedback=result.describe(player.pos(),lang);
                }
                return;
            }
            case "track":{
                Point target=Point.parse(val);
                int slot=Waystones.index(d,target);
                boolean post=slot>=0&&Waystones.known(player,slot);
                if(!post&&!d.keys().stream().anyMatch(k->k.startsWith("last.")&&d.get(k).equals(val))){
                    feedback=lang.tr("Метка больше недоступна.","This marker is no longer available.");return;
                }
                String label=post?"road"+slot:"pin";
                if(!post)for(Camp camp:Camp.ALL)if(d.get(camp.location).equals(val)){label=camp.id;break;}
                d.set("track",target.toString());d.set("trackName",label);d.flag("estimated",false);
                if(post)go("map");
                feedback=post?"":direction();return;
            }
            case "clearMap":d.set("track","");d.set("trackName","");d.flag("estimated",false);return;
            case "recover":feedback=Recovery.retrieve(player,Long.parseLong(val));return;
            case "experience":
                feedback=player instanceof Hero&&Protection.claim((Hero)player)?lang.tr("Опыт возвращён.","Experience recovered."):lang.tr("Нет доступного опыта.","No experience to collect.");
                return;
            case "recharge":
                if(s==null||s.active()){feedback=Ritual.invalid(player);return;}
                feedback=Protection.recharge(player);return;
            case "vision":
                if(d.charm().equals("moon_mirror")){
                    d.flag("night",!d.has("night"));
                    feedback=d.has("night")?lang.tr("Ночное зрение включено.","Night vision enabled."):lang.tr("Зрение вернётся в норму после окончания эффекта.","Vision will return to normal when the effect wears off.");
                }
                return;
            case "equip":feedback=player.equip();return;
            case "remove":feedback=player.remove(false);return;
            case "hide":d.effects.guide=null;page.clear=true;feedback=lang.tr("Подсветка выключена.","Highlights off.");return;
            case "parcel":feedback=d.collect(player,val)?lang.tr("Алтарь возвращён.","Altar recovered."):lang.tr("Нужно свободное место.","Clear one slot.");return;
            case "claim":
                if(d.claim(player,val)>0){
                    Chime.AWARD.send(player);
                    feedback=lang.tr("Получено • ","Received • ")+lang.item(val);
                }else feedback=lang.tr("Освободите место в инвентаре.","Make room in your inventory.");
                return;
            case "all":{
                int n=0;
                for(String id:Content.ITEMS.keySet())n+=d.claim(player,id);
                for(String id:Content.VANILLA.keySet())n+=d.claim(player,id);
                if(n>0)Chime.AWARD.send(player);
                feedback=n>0?lang.tr("Получено предметов • ","Items collected • ")+n:lang.tr("Нужны свободные места.","Clear some inventory slots.");return;
            }
            case "copy":{
                if(!d.known(val)||!Content.RITES.containsKey(val))return;
                if(!player.creative()&&player.count("paper")<1){feedback=lang.tr("Нужен один лист бумаги.","You need a sheet of paper.");return;}
                if(player.give("copied_page",1,"page."+val)!=1){feedback=lang.tr("Нужно одно свободное место.","You need one free slot.");return;}
                player.pay("paper");
                feedback=lang.tr("Передайте копию другу. Ваши знания остались в Летописи.","Give the copy to a friend. Your Chronicle keeps the original entry.");return;
            }
            case "study":{
                if(!Content.RITES.containsKey(val))return;
                if(!player.hand().equals("dedication_tablet")&&!player.creative()){
                    feedback=lang.tr("Держите табличку посвящения в руке.","Hold a dedication tablet.");return;
                }
                if(player.hand().equals("dedication_tablet"))player.tag(player.selected(),"dedicate."+val);
                if(!d.known(val))Chime.ENTRY.send(player);
                d.discover(val);go("rite:"+val);return;
            }
            case "dedicate":{
                if(anchor==null||site()!=null){close(Ritual.invalid(player));return;}
                feedback=Ritual.dedicate(player,anchor,val);
                inspected=site();
                if(localSite()!=null){path="altar";history.clear();}
                return;
            }
            case "hint":{
                String[] choice=val.split(":",2);
                s=hintSite(choice[0]);
                if(s==null){feedback=lang.tr("Подойдите на 16 блоков к посвящённому алтарю.","Move within 16 blocks of the dedicated altar.");return;}
                boolean single=choice.length==2;
                Ritual.Check c=single?Ritual.layer(player,s,Integer.parseInt(choice[1])):Ritual.preview(player,s,true);
                page.clear=true;d.effects.guide=null;
                if(c.highlight.isEmpty()){
                    feedback=(single?"Y = "+choice[1]+" • ":"")+lang.tr("В радиусе 16 недостающих блоков нет.","No missing blocks within 16 blocks.");
                    restoreLink="!"+code;return;
                }
                page.pattern=s.id();page.origin=s.pos;
                page.marks.addAll(c.highlight);
                if(c.next!=null)page.step=page.marks.indexOf(c.next);
                if(page.step>=0)d.effects.guide=new Hints.Guide(s,page.nonce,c.next,player.now());
                String label=(single?"Y = "+choice[1]+" • ":"")+(c.more?
                    lang.tr("Показаны ближайшие 64. После установки обновите схему.","Showing the nearest 64. Refresh the plan as you build."):
                    lang.tr("Подсветка на минуту. Выключить можно в Летописи.","Highlighted for a minute. Disable in the Chronicle."));
                close(label);return;
            }
        }
        if(s==null){close(Ritual.invalid(player));return;}
        switch(parts[0]){
            case "fix":case "ascend":case "weave":{
                if(s.active()||!(player instanceof Hero)){feedback=Ritual.locked(player);break;}
                Hero owner=(Hero)player;
                feedback=parts[0].equals("fix")?Workshop.fix(owner,val):
                    parts[0].equals("ascend")?Workshop.ascend(owner,val):Workshop.weave(owner,val);
                break;
            }
            case "attune":feedback=Ritual.attune(player,s);path="altar";break;
            case "confirm":feedback=Ritual.confirm(player,s);break;
            case "swear":feedback=Ritual.swear(player,s,Integer.parseInt(val));break;
            case "check":path="altar";break;
            case "storm":feedback=Ritual.storm(player,s,val.equals("on"));path="altar";break;
            case "start":{
                if(!s.scheme().tool.isEmpty())return;
                if(quoted==null||!quoted.equals(Ritual.price(player,s))){
                    feedback=lang.tr("Состав дара изменился. Проверьте стоимость и подтвердите ещё раз.",
                        "The offering has changed. Check the cost and confirm again.");break;
                }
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
            case "intro":intro();break;
            case "combat":combat();break;
            case "regions":schools("region");break;
            case "bestiary":schools("bestiary");break;
            case "rituals":schools("rituals");break;
            case "school":school(val);break;
            case "creature":creature(val);break;
            case "rite":rite(val);break;
            case "plan":plan(val);break;
            case "supplies":supplies(val);break;
            case "recipes":categories();break;
            case "group":catalogue(Integer.parseInt(val));break;
            case "item":object(val);break;
            case "map":findings();break;
            case "camp":camp(Camp.find(val));break;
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
        int seals=0,known=0,seen=0,won=0;
        for(Kind k:Roster.ALL.values()){
            if(k.group<5&&k.chief&&d.defeated(k.id))seals++;
            if(k.elite&&d.known(k.id))known++;
            if(d.seen(k.id))seen++;
            if(k.elite&&d.defeated(k.id))won++;
        }
        title(0,d.has("heavens")?lang.tr("Летопись победителя","Victor's Chronicle"):lang.tr("Первые следы","First Signs"),lang.tr("Глав ","Chiefs ")+seals+lang.tr("/5  •  Ритуалов ","/5  •  Rites ")+known+"/41");
        Encounter fight=Encounter.forPlayer(player);
        if(fight!=null&&fight.accepts(player.id()))
            link(BUTTON,"@"+fight.kind.id,lang.mob(fight.kind)+lang.tr(" • мой вклад"," • my contribution"),"combat");
        if(Recovery.count(d)>0)link(BUTTON,"return_cache",lang.tr("Вернуть вещи • ","Recover items • ")+Recovery.count(d),"recovery:0");
        if(d.has("track"))link(LINK,"waystone",direction(),"map");
        if(d.has("heavens")){
            link(BUTTON,"@heavens",lang.tr("Галерея побед","Hall of victories"),"gallery");
            link(LINK,"star_shard",lang.tr("Путевые знаки","Waystones"),"roads");
            link(LINK,"blank_crown",lang.tr("Объединить свойства","Weave two charms"),"item:blank_crown");
        }
        progress(d,won);
        link(LINK,"dedication_tablet",lang.tr("Построить своё святилище","Build your own shrine"),"item:dedication_tablet");
        link(LINK,"trial_banner",lang.tr("Испытания мини-боссов","Miniboss trials"),"school:challenges");
        link(LINK,"waystone",lang.tr("Найти место в мире","Locate a site"),"map");
        page.head(lang.tr("Путь к затмению","Path to the eclipse"));
        page.text(lang.tr("Осмотрите плиту при входе в святилище. Четыре печати открывают бой с главой. Победите пять глав, чтобы встретить Безымянного.","Read the inscription at the shrine entrance. Four seals unlock the chief. Defeat all five chiefs to face the Nameless."));
        for(String id:Content.CHIEFS){
            Kind chief=Roster.ALL.get(id);
            link(LINK,id+"_seal",lang.mob(chief)+(d.defeated(id)?lang.tr(" • победа"," • won"):""),"rite:"+id);
        }
        link(LINK,"convergence_lens",lang.tr("Обсерватория затмения","Eclipse Observatory"),"rite:nameless");
        page.text(lang.tr("Записи хранятся у персонажа. После смерти и потери книги откройте Летопись клавишей J. Для активации оберега нажмите V.","Your character keeps these records. Press J even if you die or lose the book. Activate an equipped charm with V."));
        page.text(lang.tr("Встречено ","Encountered ")+seen+"/"+Roster.ALL.size()+lang.tr(" • Выиграно боёв "," • Trials won ")+won+"/"+Content.RITES.size());
        link(lang.tr("Выключить подсветку","Turn off highlights"),"!hide");
    }
    private boolean enabled(String id){return player.world().rules().enabled(id);}
    private String disabled(){return lang.tr("Отключено на сервере","Disabled by the server");}
    /** A disabled prerequisite does not grant victory. Players may still use seals
     * they earned earlier, as well as an altar prepared by another group. */
    private String next(Profile d,int school){
        if(!player.world().rules().school(school))return "";
        String chief=school==5?"nameless":Content.CHIEFS[school];
        if(d.defeated(chief))return "";
        if(school!=5)for(String key:Blueprint.get(chief).sockets)
            if(!d.defeated(key)&&enabled(key)&&player.count(key+"_seal")==0)return key;
        if(!enabled(chief))return "";
        for(String key:Blueprint.get(chief).sockets)
            if(!d.defeated(key)&&player.count(key+"_seal")==0)return "";
        return chief;
    }
    private void progress(Profile d,int won){
        String pinned=d.get("goal");
        boolean chosen=Content.RITES.containsKey(pinned)&&enabled(pinned);
        if(!chosen&&!pinned.isEmpty())
            link(lang.tr("Снять цель","Unpin goal")+" • "+disabled(),"!unpin");
        String id=chosen?pinned:"";
        if(!d.has("heavens"))for(int i=0;i<6&&id.isEmpty();i++)id=next(d,i);
        if(id.isEmpty()&&!d.has("heavens"))
            page.text(lang.tr("Дальнейшие цели недоступны на этом сервере. Уже заработанные печати и общие алтари сохраняются.",
                "Further targets are unavailable on this server. Existing seals and shared altars are preserved."));
        Kind k=Roster.ALL.get(id);
        boolean justStarting=!chosen&&id.equals("thor")&&won==0&&enabled("draugr_jarl");
        if(k!=null){
            String note=justStarting?lang.tr("Тору нужна гроза или Знак грозы. Для тренировки подойдёт ярл. Можно начать с любого пантеона.",
                "Thor needs thunder or a Storm Sign. Try the Jarl for practice. You can start with any pantheon."):
                k.id.equals("nameless")?lang.tr("Пять печатей и линза открывают путь в Междумирье.","Five seals and a lens open the Interworld."):
                k.chief?lang.tr("Установите четыре печати на общем алтаре.","Install four seals at the shared altar."):
                k.rank.equals("mini")?lang.tr("Потренируйтесь в железной броне.","Try this trial in iron armour."):Ritual.window(lang,Content.RITES.get(id))+".";
            page.add(PORTRAIT,id,note,-1);
            String label=chosen?lang.tr("Цель • ","Goal • "):justStarting?lang.tr("Первый призыв • ","First summon • "):lang.tr("Дальше • ","Next • ");
            link(BUTTON,Blueprint.get(id).controller,label+lang.mob(k),"rite:"+id);
            if(chosen){
                link(LINK,"ritual_basket",lang.tr("Что собрать","Packing list"),"supplies:"+id);
                link(lang.tr("Снять цель","Unpin goal"),"!unpin");
            }
        }
        link(LINK,"pantheon_codex",lang.tr("Как начать • от книги до боя","Getting started"),"intro");
        link(LINK,"blank_shield",lang.tr("Бой и награды группы","Combat and group rewards"),"combat");
    }
    private void intro(){
        title(0,lang.tr("Первые следы","First Signs"),lang.tr("Снаряжение и путь","Gear and exploration"));
        for(Rite r:Content.RITES.values())if(r.mini()&&enabled(r.kind.id)){
            page.add(PORTRAIT,r.kind.id,lang.tr("Железная броня, еда и оружие пригодятся уже в первом логове.","Bring iron armour, food and a weapon to your first lair."),-1);
            link(BUTTON,"@"+r.kind.id,lang.tr("Тренировка • ","Practice • ")+lang.mob(r.kind),"rite:"+r.kind.id);
            break;
        }
        page.head(lang.tr("Поиск святилища","Find a shrine"));
        page.text(lang.tr("Выберите пантеон в «Находках». X и Z указывают район поиска.",
            "Choose a pantheon in Sites. X and Z show the area to search."));
        page.text(lang.tr("Прочтите плиту у входа правой кнопкой мыши. Если она сломана, осмотрите алтарь. Копия для друга стоит один лист бумаги.",
            "Use the entrance inscription to learn the rite. If it is gone, inspect the altar. Make a copy for a friend with one sheet of paper."));
        link(LINK,"waystone",lang.tr("Найти руины","Locate ruins"),"map");
        page.head(lang.tr("Рядом с домом","Build at home"));
        page.text(lang.tr("В любом биоме выберите ритуал и нажмите «Сборы с нуля». Затем откройте схему. Север сверху. Пол находится на один блок ниже основания алтаря.",
            "Choose a rite in any biome and open Materials and crafting order. In the plan, north is up. Build the floor one block below the base of the altar."));
        page.text(lang.tr("Для мини-босса поставьте камень испытания и выберите имя. Для Тора нужна громовая наковальня. Для остальных примените табличку к пустому алтарю пантеона.",
            "Place a Trial Stone and choose a miniboss. Thor needs a Thunder Anvil. For other rites use a tablet on a blank Pantheon Altar."));
        item("challenge_focus");item("runic_altar");item("pantheon_altar");item("dedication_tablet");
        page.text(lang.tr("В пределах 16 блоков включите подсветку схемы. ПКМ по алтарю проверяет готовность. Исправьте ошибки и нажмите «Проверить заново». Проверка бесплатна.",
            "Within 16 blocks turn on plan highlights. Use the altar to check readiness. Fix missing pieces and select Check again. Checks are free."));
        page.head(lang.tr("Когда готовы","Starting a fight"));
        page.text(lang.tr("Положите подношение в основную сумку. Используйте обычные предметы без зачарований и имён. Нажмите кнопку призыва или, если требуется инструмент, откройте алтарь с ним в руке и нажмите ПКМ ещё раз.",
            "Keep the offering in your main inventory. Use plain, unenchanted supplies. Press the summon button or, if a tool is listed, open the altar holding it and use it again."));
        link(BUTTON,"blank_shield",lang.tr("Бой и награды группы","Combat and group rewards"),"combat");
        link(LINK,"@thor",lang.tr("Пример • Тор","Example • Thor"),"rite:thor");
        link(LINK,"pantheon_codex",lang.tr("Ещё одна Летопись","Another Chronicle"),"item:pantheon_codex");
    }
    private void combat(){
        title(0,lang.tr("В бою","In battle"),lang.tr("1 HP • половина сердца","1 HP • half a heart"));
        Encounter fight=Encounter.forPlayer(player);
        if(fight!=null)contribution(fight);
        page.add(PORTRAIT,"tyr",lang.tr("Выйдите за границу удара до конца отсчёта. Пунктир движется вместе с целью.","Leave the marked area before the countdown ends. Dashes track the target."),-1);
        page.text(lang.tr("Смотрите на значок атаки и оружие. После удара есть пауза. Магию обычная броня не остановит. Лучше уйти в сторону.",
            "Watch the attack icon and weapon. Strike during recovery. Sidestep magic, which bypasses ordinary armour."));
        page.head(lang.tr("Защита","Defence"));
        page.text(lang.tr("Удерживайте ПКМ со щитом лицом к удару. Передний сектор 120°. Щит поглощает 60% физического урона, до 12 HP за удар.",
            "Hold use with a shield and face the blow. In a 120° front arc it absorbs 60% of physical damage, up to 12 HP per hit."));
        page.text(lang.tr("Первые 0,5 с дают точный блок. После 3 с защиты потребуется 2 с на отдых. Особый приём щита — присесть и нажать ПКМ.",
            "Block in the first 0.5s for a perfect block. After 3s of guarding, rest for 2s. Sneak and use to trigger a special shield move."));
        item("blank_shield");
        page.text(lang.tr("Ударьте дважды, чтобы разорвать корни или захват. Смотрите в сторону от глаз горгоны. При солнечном жаре стойте в тени одну секунду.",
            "Strike twice to break roots or a grip. Look away from the Gorgon's eyes. Stay in shade for one second to clear solar heat."));
        link(LINK,"wind_knot_amulet",lang.tr("Надеть оберег • клавиша V","Equip a charm • V to activate"),"charm");
        page.head(lang.tr("Бой в группе","Fighting together"));
        page.text(lang.tr("После призыва у вас 5 с на сборы. Войти в бой можно и позже. Число бойцов увеличивает здоровье врага. Для личной награды выполните одно условие.",
            "Gather for 5s after summoning or join later. More fighters increase enemy health. For personal rewards meet one condition."));
        page.text(lang.tr("• Нанесите 1% базового здоровья.\n• Выполните боевую задачу.\n• Убейте двух призванных помощников.\n• Вылечите союзников на 8 HP.\n• Поглотите щитом 10 HP.",
            "• Deal 1% of base HP.\n• Complete a combat objective.\n• Kill two summoned helpers.\n• Heal allies for 8 HP.\n• Block 10 HP with a shield."));
        page.text(lang.tr("Для перевязки возьмите полосу льна, присядьте и нажмите ПКМ по раненому союзнику в трёх блоках от вас. Засчитывается только восстановленное здоровье.",
            "Sneak and use a linen strip on a wounded ally within three blocks. Only health actually restored counts."));
        item(Aid.ITEM);
        page.text(lang.tr("К победе будьте в пределах 64 блоков от центра. Если погибли в этом круге за последние 120 с, вклад тоже зачтётся. При полной сумке проверьте «Награды».",
            "Stay within 64 blocks of the centre at victory. Dying there within the last 120s also counts. Check Rewards if your inventory was full."));
        link(BUTTON,"heart_of_legends",lang.tr("Открыть награды","View rewards"),"claims");
    }

    private void contribution(Encounter fight){
        if(!fight.accepts(player.id()))return;
        page.head(lang.mob(fight.kind)+lang.tr(" • мой вклад"," • my contribution"));
        page.status(fight.qualified(player.id()),fight.progress(player.id(),lang));
    }

    private void schools(String mode){
        int tab=mode.equals("region")?1:mode.equals("bestiary")?2:3;
        title(tab,lang.tab(tab),tab==3?lang.tr("41 встреча и ручные схемы","41 rites and plans"):lang.tr("Пять школ и Междумирье","Five pantheons and the Interworld"));
        for(int i=0;i<6;i++){
            int won=0,total=0;
            for(Kind k:Roster.ALL.values())if(k.group==i&&(tab==2||k.elite)){
                total++;if(tab==2?player.data().seen(k.id):player.data().defeated(k.id))won++;
            }
            link(LINK,i==5?"convergence_lens":Content.SCHOOL[i]+"_sign",lang.region(i)+"   "+won+"/"+total,"school:"+mode+i);
        }
        if(tab==3)link(lang.tr("Все испытания","All trials"),"school:challenges");
    }
    private String role(Kind k){
        switch(k.rank){
            case "god":return lang.tr("Божество","Deity");
            case "mini":return lang.tr("Испытание","Trial");
            case "chief":return lang.tr("Глава пантеона","Pantheon chief");
            case "final":return lang.tr("Пожиратель преданий","Devourer of Legends");
            case "servant":return lang.tr("Прислужник","Servant");
            default:return k.temper.equals("hostile")?lang.tr("Враг","Enemy"):k.temper.equals("passive")?lang.tr("Мирное существо","Peaceful creature"):lang.tr("Хранитель","Guardian");
        }
    }
    private void school(String mode){
        boolean trials=mode.equals("challenges"),mobs=mode.startsWith("bestiary");
        int index=trials?5:mode.charAt(mode.length()-1)-'0';
        title(mobs?2:mode.startsWith("region")?1:3,trials?lang.tr("Испытания","Trials"):lang.region(index),
            trials?lang.tr("Необязательные поединки","Optional fights"):mobs?lang.tr("Встречи и поведение","Encounters and behaviour"):lang.tr("Выберите посвящение","Choose a dedication"));
        Profile d=player.data();
        if(mode.startsWith("region")){
            String goal=next(d,index);
            if(!goal.isEmpty())link(BUTTON,"@"+goal,lang.tr("Следующая цель • ","Up next • ")+lang.mob(Roster.ALL.get(goal)),"rite:"+goal);
            if(!player.world().rules().school(index))page.status(false,disabled());
            if(index<5){
                int victories=0;
                for(String god:Blueprint.get(Content.CHIEFS[index]).sockets)if(d.defeated(god))victories++;
                page.text(lang.tr("Божества • ","Deities • ")+victories+"/4");
                if(player.world().rules().school(index))link(LINK,"waystone",lang.tr("Найти руины","Locate ruins"),"!locate:"+index);
                link(LINK,Content.SCHOOL[index]+"_helmet",lang.tr("Свойства доспехов","Armour set bonuses"),"item:"+Content.SCHOOL[index]+"_helmet");
                link(LINK,"pantheon_codex",lang.tr("Обитатели и тактика","Local bestiary"),"school:bestiary"+index);
                page.head(lang.tr("Лагеря","Camps"));
                for(Camp c:Camp.ALL)if(c.school==index)
                    link(LINK,"@"+c.host,c.title(lang)+" • "+lang.mob(Roster.ALL.get(c.host)),"camp:"+c.id);
            }
        }
        String last="";
        for(Kind k:Roster.ALL.values())if(trials?k.rank.equals("mini"):k.group==index&&(mobs||k.elite)){
            String section=trials?lang.region(k.group):role(k);
            if(!section.equals(last))page.head(last=section);
            String tag=!enabled(k.id)?" • "+disabled():d.defeated(k.id)?"  +":d.seen(k.id)?"  ◇":"";
            link(LINK,"@"+k.id,lang.mob(k)+tag,(mobs?"creature:":"rite:")+k.id);
        }
    }
    private void extra(Kind k,int slot){
        page.head(lang.extra(k,slot));
        page.text(lang.timing(k,slot));
        page.add(REPLAY,k.id,lang.tr("Разобрать приём","Replay attack"),-slot);
    }
    private void creature(String id){
        Kind k=Roster.ALL.get(id);Chronicle lore=Chronicle.page(k,lang);
        Profile d=player.data();
        boolean met=d.seen(id),won=d.defeated(id),full=won||player.creative();
        title(2,lang.mob(k),lang.region(k.group)+" • "+role(k)+" • "+k.hp+" HP");
        page.add(PORTRAIT,id,lore.likeness,-1);
        page.status(met,lang.tr("Встречено","Encountered"));
        if(!k.temper.equals("passive"))page.status(won,lang.tr("Победа","Defeated"));
        if(k.elite){
            page.status(d.known(id),lang.tr("Рецепт известен","Rite known"));
            link(BUTTON,"pantheon_codex",lang.tr("Ритуал и схема","Rite and layout"),"rite:"+id);
        }
        page.head(k.temper.equals("passive")?lang.tr("Взаимодействие","Interaction"):lang.tr("Совет","Field note"));
        page.text(lore.advice);
        if(!enabled(id))page.status(false,disabled());
        if(enabled(id)&&k.group<5)link(LINK,"waystone",lang.tr("Поиск следов • ","Search • ")+lang.region(k.group),"!locate:"+k.group);
        if(k.moves.length>0){
            page.head(lang.tr("Приёмы","Moves"));
            if(k.elite&&(met||full)){
                StringJoiner gates=new StringJoiner(" • ");
                for(int phase=2;phase<=4;phase++)if(k.threshold(phase)>0)gates.add(k.threshold(phase)+"%");
                page.text(lang.tr("Смена фаз при ","New phases at ")+gates+" HP");
            }
            int seen=0;
            for(int i=0;i<k.moves.length;i++){
                if(!full&&!Chronicle.revealed(k,d,i))continue;
                page.head(lang.move(k,i));
                page.text(lang.phases(k,i+1));
                page.text(lang.timing(k,i+1));
                page.text(lore.tactic(i));
                // Local action. Only send it alongside a revealed tactic.
                page.add(REPLAY,id,lang.tr("Разобрать приём","Replay attack"),-i-1);
                seen++;
            }
            if(full&&k.elite){
                extra(k,Cue.MELEE);
                if(k.decoys())extra(k,Cue.KNIFE);
            }
            if(seen<k.moves.length){
                page.text(lang.tr("Открыто ","Known ")+seen+"/"+k.moves.length+lang.tr(
                    ". Наблюдайте за боем. Победа откроет все приёмы.",". Watch the fight up close. Victory reveals every move."));
                if(k.rank.equals("mini")&&!d.has("hint."+id)&&!d.observed(id,1))
                    page.text(lang.tr("Надпись в логове раскроет первый приём.","Read the lair inscription to learn the first move."));
            }
        }
        if(full||!k.elite&&met){page.head(lang.tr("Предание","Legend"));page.text(lore.story);}
        Loot loot=Content.LOOT.get(id);
        if(loot!=null&&loot.drops.length>0){
            page.head(lang.tr("Добыча","Drops"));
            for(String spec:loot.drops){
                String[] pair=spec.split(":");
                item(pair[0],lang.item(pair[0])+" ×"+(pair.length==2?pair[1]:"1"));
            }
        }
        if(full&&k.elite)rewards(Content.RITES.get(id));
    }
    private void rite(String id){
        Rite r=Content.RITES.get(id);Blueprint b=Blueprint.get(id);Profile d=player.data();
        title(3,lang.mob(r.kind),lang.region(r.kind.group)+" • "+role(r.kind));
        String place=r.finale()?lang.tr("Основание 19 x 19 из камня. Бой пройдёт в Междумирье, 41 x 41.","Build a 19 × 19 stone base. The fight takes place in a 41 × 41 arena in the Interworld."):
            lang.tr("Арена ","Arena ")+r.size+" x "+r.size+". "+Ritual.window(lang,r)+".";
        page.add(PORTRAIT,id,place,-1);
        link(BUTTON,b.controller,lang.tr("Схема постройки","Building plan"),"plan:"+id);
        Site s=hintSite(id);
        if(s!=null)link(LINK,"reflector",lang.tr("Показать недостающие блоки","Highlight missing blocks"),"!hint:"+id);
        link(LINK,"ritual_basket",lang.tr("Сборы с нуля • список и крафт","Materials and crafting order"),"supplies:"+id);
        link(LINK,"@"+id,lang.tr("Поведение и тактика","Behaviour and tactics"),"creature:"+id);
        if(id.equals(d.get("goal")))link(lang.tr("Снять цель","Unpin goal"),"!unpin");
        else if(enabled(id))link(LINK,"pantheon_codex",lang.tr("Закрепить на главной","Pin to Overview"),"!goal:"+id);
        if(!enabled(id))page.status(false,disabled());
        String known=d.get("last."+id);
        if(!known.isEmpty())link(LINK,"waystone",lang.tr("Последняя встреча • ","Last visit • ")+known,"!track:"+known);
        if(enabled(id)&&r.kind.group<5)link(LINK,"inscription",lang.tr("Поиск следов • ","Search • ")+lang.region(r.kind.group),"!locate:"+r.kind.group);
        if(r.mini()&&d.has("hint."+id)&&!d.defeated(id))page.text(lang.tr("В бестиарии открыт совет к первому приёму.","The bestiary reveals a counter to the first move."));
        page.status(d.known(id),lang.tr("Рецепт известен","Recipe known"));
        page.status(d.seen(id),lang.tr("Встречено","Encountered"));
        page.status(d.defeated(id),lang.tr("Победа","Defeated"));
        if(!d.known(id))page.text(lang.tr("Чтобы открыть запись для копирования, прочитайте надпись или выберите имя в табличке. Знание не требуется для самого вызова.","Read an inscription or select the name on a tablet to copy this entry. You can perform the ritual before you learn it."));
        else link(LINK,"paper",lang.tr("Скопировать за лист бумаги","Copy for one sheet of paper"),"!copy:"+id);
        forecast(r);
        if(!b.tool.isEmpty()){page.head(lang.tr("Инструмент • тратит 1 прочности","Tool • costs 1 durability"));item(b.tool);}
        if(b.sockets.length>0){
            page.head(lang.tr("Постоянные печати","Permanent seals"));
            page.text(lang.tr("Разовый расход на общую настройку. Порядок от севера по часовой стрелке.","Install once for everyone. Start in the north and go clockwise."));
            for(String key:b.sockets)item(key+"_seal");
            if(r.finale())item("convergence_lens");
        }
        page.head(lang.tr("Подношение","Offering"));
        if(r.mini()&&(r.has("tomb")||r.has("trial")||r.has("gong")||r.has("sarcophagus")||r.has("sunjar")||r.has("veil")))
            page.text(lang.tr("В нетронутом природном логове первый вызов без дара. Для повторного и ручного вызова нужны предметы ниже.","The first summon in an untouched natural lair is free. Pay the items below for repeat summons and player-built lairs."));
        int n=0;
        for(Map<String,Integer> cost:r.prices){if(n++>0)page.head(lang.tr("Или","Or"));price(cost);}
        page.text(lang.tr("Повтор после победы • ","After victory • ")+Ritual.waitTime(lang,r.cooldown())+lang.tr(". После поражения • 60 с.",". After defeat • 60s."));
        rewards(r);
    }
    private void rewards(Rite r){
        String id=r.kind.id;
        page.head(lang.tr("Личные награды","Personal rewards"));
        r.rewards.forEach((k,v)->item(k,lang.item(k)+" x"+v));
        for(Def def:Content.ITEMS.values())if(def.source.equals(id))item(def.id);
    }

    /** Both projections use the same receipt, generated on demand. No world reads or debits. */
    private void supplies(String path){
        String[] parts=path.split(":",2);
        String id=parts[0];
        Blueprint b=Blueprint.get(id);Rite r=b.rite;
        int choice=parts.length==2?Integer.parseInt(parts[1]):0;
        Supplies list=new Supplies(b,choice);
        title(3,lang.tr("Сборы • ","Supplies • ")+lang.mob(r.kind),lang.tr("Постройка и первый вызов","Build and first summon"));
        if(r.prices.size()>1){
            page.text(lang.tr("Дар • ","Offering • ")+lang.describe(list.offering));
            for(int i=0;i<r.prices.size();i++)if(i!=choice)
                link(BUTTON,"ritual_basket",lang.tr("Пересчитать с даром • ","Recalculate with • ")+lang.describe(r.prices.get(i)),"supplies:"+id+":"+i);
        }
        page.head(lang.tr("1. Соберите сырьё","1. Gather materials"));
        page.text(player.creative()
            ?lang.tr("Указано полное количество для сборки с нуля.","Quantities are for a complete build from scratch.")
            :lang.tr("В сумке / нужно с нуля. Знак ! отмечает нехватку. Готовые изделия в расчёт не входят.",
                "In bag / needed from scratch. ! marks a shortage. Finished items are excluded."));
        price(list.materials);
        if(list.anvils>0)page.text(lang.tr("Наковальня • ","Anvil • ")+list.anvils);
        if(list.solids>0)page.text(lang.tr("Дополнительные прочные блоки • ","Extra solid blocks • ")+list.solids);
        if(list.water>0)page.text(lang.tr("Ячеек с водой • ","Water cells • ")+list.water+
            lang.tr(". Хватит одного ведра, если набирать воду из источника.",". Refill one bucket at a water source."));
        if(r.layout=='W')page.text(lang.tr("Четыре раза наполните ведро и полейте чаши.","Refill a water bucket four times to fill the bowls."));
        page.text(lang.tr("Расчёт для пустой площадки. Основной пол не входит в список.",
            "For a bare site. The base floor is excluded."));
        page.head(lang.tr("2. Сделайте по порядку","2. Craft in order"));
        list.crafts.forEach((recipe,runs)->{
            item(recipe.output,lang.item(recipe.output)+" ×"+(recipe.count*runs)+(runs>1?lang.tr(" • партий "," • batches ")+runs:""));
            page.add(RECIPE,Integer.toString(Content.RECIPES.indexOf(recipe)),"",-1);
        });
        if(!list.spare.isEmpty())page.text(lang.tr("Останется • ","Left over • ")+lang.describe(list.spare));
        page.head(lang.tr("3. Постройте и настройте","3. Build and prepare"));
        price(list.build);
        if(!list.terrain.isEmpty()||r.has("water")||r.has("roof")||r.has("scales")){
            page.head(lang.tr("Если место ещё не подходит","If the site needs work"));
            page.text(lang.tr("Уже учтено в сырье. Пропустите, если условие выполнено.",
                "Included above. Skip any conditions the site already meets."));
            price(list.terrain);
            sitePreparation(lang,r,page::text);
        }
        if(!list.attune.isEmpty()){
            page.head(lang.tr("Настройка • один раз","Attunement • once"));
            price(list.attune);
        }
        if(!list.equipment.isEmpty()){
            page.head(lang.tr("Возьмите с собой","Bring along"));
            price(list.equipment);
        }
        page.head(lang.tr("Дар на один бой","Offering per fight"));
        price(list.offering);
        page.text(Ritual.window(lang,r));
        forecast(r);
        link(BUTTON,b.controller,lang.tr("Схема постройки","Building plan"),"plan:"+id);
        link(LINK,"@"+id,lang.tr("К ритуалу","Go to ritual"),"rite:"+id);
    }

    private void forecast(Rite r){
        if(!Ritual.weatherRite(r))return;
        page.text(lang.tr("Можно обойтись без ожидания погоды. У алтаря выберите Знак грозы. Он добавится к дару только на одну попытку.",
            "Skip the weather wait by choosing a Storm Sign at the altar. It is an extra offering for one attempt."));
        item(Ritual.STORM);
    }
    private static void sitePreparation(Language lang,Rite r,Consumer<String> text){
        if(r.has("sand"))text.accept(lang.tr("Вне пустыни замените песком 16 блоков пола в квадрате 15 × 15 вокруг центра.",
            "Outside a desert, replace 16 floor blocks with sand in the 15 × 15 square around the centre."));
        if(r.has("oak"))text.accept(lang.tr("Нужен дуб в радиусе 6. Восемь брёвен по углам слишком далеко. Пример для девятого • 5, 0, 2.",
            "An oak log must be within 6 blocks. The eight corner logs are too far. Try 5, 0, 2 for the ninth."));
        if(r.has("water"))text.accept(lang.tr("Нужен источник воды в радиусе 6. Пример • 5, −1, 2. Под водой оставьте твёрдое дно.",
            "Place a water source within 6 blocks. Try 5, −1, 2. Leave a solid bottom underneath."));
        if(r.has("roof")||r.has("scales"))text.accept(lang.tr("Перекройте небо над центром непрозрачным блоком. Пример • 0, 6, 0.",
            "Block the sky above the centre with an opaque block. Try 0, 6, 0."));
    }

    /** Printed by the book and by the offline construction viewer. */
    static void preparation(Language lang,Blueprint b,Consumer<String> text,Consumer<String> item){
        Rite r=b.rite;
        String id=r.kind.id;
        text.accept(lang.tr("Север сверху. Наведите на клетку для координат X, Y, Z. Включая центр, нужен сплошной пол ","North is up. Hover over a cell for X, Y, Z. The solid floor must include the centre and cover ")+
            (2*b.radius+1)+" x "+(2*b.radius+1)+lang.tr(". Над ним оставьте минимум 3 блока для прохода.",". Leave at least 3 blocks of headroom."));
        if(id.equals("thor"))text.accept(lang.tr("Старая площадка 9 x 9 работает. Для боя лучше 25 x 25 и 6 блоков высоты.","The original 9 × 9 layout works. For the fight allow 25 × 25 and 6 blocks of headroom."));
        if(r.finale())text.accept(lang.tr("Основание сделайте из камня или каменных кирпичей. Через врата войдите в Междумирье и коснитесь знака в центре.","Build the base from stone or stone bricks. Cross the gate to the Interworld and touch the mark at the centre."));
        if(b.controller.equals("pantheon_altar")){
            text.accept(lang.tr("Выберите имя в табличке посвящения. Примените её к пустому алтарю пантеона.","Select a name on the Dedication Tablet. Use it on a blank Pantheon Altar."));
            item.accept("dedication_tablet");
        }
        text.accept(Ritual.window(lang,r)+".");
        sitePreparation(lang,r,text);
        if(r.layout=='W')text.accept(lang.tr("Заполните четыре чаши вёдрами воды один раз. Под алтарём устройте бассейн 3 x 3 на глубине одного блока.","Fill four bowls with water buckets once. Make a 3 × 3 pool one block deep beneath the altar."));
        if(r.has("pool"))text.accept(lang.tr("Бассейн глубиной ","Pool depth • ")+(r.has("basket")?2:1)+lang.tr(" бл. Внизу нужен непрерывный твёрдый пол. Сделайте ступени с востока и запада."," blocks. Use a solid continuous floor underneath. Add steps to the east and west."));
        if(r.has("sarcophagus")||r.has("veil")||r.has("sunjar")||r.has("tomb")||r.has("riddle")||r.has("vessel"))
            text.accept(lang.tr("На контроллере подтвердите действие «","At the altar confirm «")+Ritual.confirmation(lang,r)+"».");
        if(r.has("runes"))text.accept(lang.tr("Откройте четыре руны по часовой стрелке. Вода на севере, перо на востоке, зверь на юге, человек на западе.","Reveal the four runes clockwise. Start with water in the north, then feather east, beast south and human west."));
        if(r.has("statues"))text.accept(lang.tr("Поверните четыре чаши по часовой стрелке, начиная с севера.","Turn four bowls clockwise, starting in the north."));
        if(r.has("drums"))text.accept(lang.tr("Западный барабан, северный, восточный. Порядок тонов • низкий, высокий, низкий. Присядьте и нажмите ПКМ для настройки тона.","Strike the west, north and east drums in order. Play low, high, low. Sneak and use a drum to change its pitch."));
        if(r.has("scales"))text.accept(lang.tr("Покажите перо левой чаше на западе, скарабея правой на востоке.","Show the feather to the western bowl and the scarab to the eastern bowl."));
        if(r.has("cups"))text.accept(lang.tr("Покажите четырём чашам багряный напиток. Чаши дадут по одному заряду.","Show the four bowls the Crimson Brew. Each grants one charge."));
        if(id.equals("susanoo"))text.accept(lang.tr("Поставьте на восемь знаков чаши и покажите каждой рисовый напиток. Спишутся восемь напитков и меч при вызове.","Put bowls on all eight markers. Show the Rice Drink to each. The sword and eight drinks are consumed when the fight begins."));
        if(r.has("flames"))text.accept(lang.tr("Покажите чаше обол и зажгите три светильника правой кнопкой мыши.","Show an obol to the bowl. Use all three lamps to light them."));
        if(r.has("dark"))text.accept(lang.tr("Погасите каждый из четырёх светильников правой кнопкой мыши.","Use all four lamps to extinguish them."));
        if(r.has("oath"))text.accept(lang.tr("Выберите общее условие. Каждый участник должен принять клятву у алтаря.","Choose a shared rule. Each participant must take the oath at the altar."));
        if(b.find("mirror",0)!=null)text.accept(lang.tr("Поверните все зеркала к центру правой кнопкой. Направление показывает стрелка у основания.","Turn all mirrors towards the centre. Check the arrow at each base."));
        if(b.find("call",0)!=null)text.accept(r.has("gong")?lang.tr("Три удара ритуальным молотом по гонгу.","Hit the gong three times with the Ritual Hammer."):lang.tr("Перед вызовом используйте предмет рядом с ядром • ","Before summoning, use the device by the Trial Stone • ")+b.find("call",0).title(lang));
        if(r.has("gong"))item.accept("ritual_hammer");
        if(r.has("lamps"))text.accept(lang.tr("Перед призывом зажгите три светильника правой кнопкой мыши.","Light all three lamps before summoning."));
    }

    private void layer(String id,int level,Site s){
        String text=String.valueOf(level);
        if(s==null)page.add(PLAN,id,text,-1);
        else link(PLAN,id,text,"!hint:"+id+":"+text);
    }
    private void plan(String id){
        Blueprint b=Blueprint.get(id);Rite r=b.rite;
        title(3,lang.tr("Схема • ","Plan • ")+lang.mob(r.kind),lang.tr("Центр 0, 0, 0    Пол Y = -1","Centre 0, 0, 0    Floor Y = -1"));
        Site s=hintSite(id);
        layer(id,0,s);
        if(s!=null)link(BUTTON,"reflector",lang.tr("Показать недостающие блоки","Highlight missing blocks"),"!hint:"+id);
        else page.text(lang.tr("Осмотрите посвящённый алтарь, чтобы подсветить недостающие блоки на месте.","Visit a dedicated altar to highlight the missing blocks on site."));
        if(s!=null)page.text(lang.tr("Нажмите «Этот слой» рядом со схемой, чтобы показать только её высоту. Золотая стрелка ведёт к следующему действию.",
            "Choose “Layer” by a plan to highlight that height only. A gold arrow shows the next interaction."));
        page.head(lang.tr("Подготовка","Preparation"));
        preparation(lang,b,page::text,this::item);
        link(LINK,"ritual_basket",lang.tr("Сборы с нуля • список и крафт","Materials and crafting order"),"supplies:"+id);
        page.head(lang.tr("Нужно построить","Building materials"));
        Map<String,Integer> costs=new LinkedHashMap<>();
        Set<Integer> levels=new TreeSet<>();
        for(Blueprint.Cell c:b.cells){costs.merge(c.block,1,Integer::sum);levels.add(c.offset.y);}
        costs.forEach((key,n)->{
            if(Content.ITEMS.containsKey(key))item(key,lang.item(key)+" x"+n);
            else page.text((key.equals("solid")?lang.tr("Твёрдый блок","Solid block"):key.equals("water")?lang.tr("Вода","Water"):key.equals("anvil")?lang.tr("Наковальня","Anvil"):lang.item(key))+" x"+n);
        });
        for(int level:levels){
            if(level!=0)layer(id,level,s);
            page.head(lang.tr("Координаты • Y = ","Coordinates • Y = ")+level);
            Map<String,StringJoiner> lines=new LinkedHashMap<>();
            for(Blueprint.Cell c:b.cells)if(c.offset.y==level)
                lines.computeIfAbsent(c.label(lang),k->new StringJoiner("   ")).add("("+c.offset.x+", "+c.offset.z+")");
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
        title(4,lang.tr("Предметы и рецепты","Items and recipes"),lang.tr("Верстак, материалы и добыча","Crafting, materials and loot"));
        for(int i=0;i<GROUPS.length;i++)link(LINK,SYMBOLS[i],categoryName(i),"group:"+i);
    }
    private void catalogue(int group){
        title(4,categoryName(group),lang.tr("Нажмите на предмет для рецепта","Select an item to see its recipe"));
        for(Def item:Content.ITEMS.values())if(category(item)==group&&!item.fixture)item(item.id);
    }
    private void object(String id){
        Def d=Content.ITEMS.get(id);
        if(d==null){categories();return;}
        title(4,lang.item(d.id),categoryName(category(d)));
        if(!d.block||d.seed)page.add(PICTURE,id,lang.item(d.id)+(d.durability>0?lang.tr("\nПрочность ","\nDurability ")+d.durability:"")+
            (d.attack>1&&!d.cat.equals("food")?lang.tr("\nУрон ","\nDamage ")+d.attack:"")+(d.armor?lang.tr("\nЗащита ","\nArmour ")+d.defence():""),-1);
        else page.add(CARD,id,lang.item(d.id),-1);
        page.text(lang.use(d));page.text(lang.tip(d));page.text(lang.cost(d));
        if(id.equals("horn_ward")){
            String pos=player.data().get("last.minotaur");
            if(!pos.isEmpty())link(BUTTON,"horn_ward",lang.tr("Отметить вход • ","Mark entrance • ")+Point.parse(pos).label(),"!track:"+pos);
        }
        if(id.equals("blank_crown")||id.equals("woven_crown"))
            page.text(lang.tr("Раздел «Мастерская» на свободном алтаре. Для плетения нужны пустой венец и два разных оберега из списка.","Open the workshop at an idle altar. Weave an empty crown with two different charms from the list."));
        if(id.equals("waystone")){
            page.text(lang.tr("Установите два знака в обычном мире. ПКМ записывает место в Летопись и открывает список ранее посещённых знаков. Одна жемчужина Края даёт четыре перехода. Во время боя путь закрыт.","Place two waystones in the Overworld. Use one to record its location and see previously visited stones. Each ender pearl buys four trips. Combat locks travel."));
            link(LINK,"waystone",lang.tr("Мои путевые знаки","My waystones"),"roads");
        }
        if(id.equals(Ritual.STORM))page.text(lang.tr(
            "Для Зевса входит в дар. Для Тора, Перуна, Сусаноо и Райдзина заменяет ожидание погоды. Выберите знак у алтаря на 60 с. Знак спишется при вызове, только если погода не подойдёт. Погода в мире не изменится.",
            "Part of the offering to Zeus. For Thor, Perun, Susanoo or Raijin, select a sign at the altar for 60s. The summon spends it only if the weather does not match. World weather stays unchanged."));
        if(id.equals("heart_of_legends"))
            page.text(lang.tr("Откройте мастерскую на свободном алтаре с оружием в руке. Одно улучшение на предмет.","Open the workshop at an idle altar while holding the weapon. Each weapon can take one upgrade."));
        if(d.id.equals("dedication_tablet"))page.text(lang.tr("ПКМ в воздухе открывает выбор имени. После выбора используйте табличку на пустом алтаре.","Use in the air to choose a name. Use the tablet on a blank altar to dedicate it."));
        if(id.equals("copied_page"))page.text(lang.tr("Скопируйте открытую статью за один лист бумаги. Дайте копию другу, чтобы он прочитал её правой кнопкой.","Copy an unlocked entry for a sheet of paper. Your friend can use the copy to read it."));
        if(d.seed){
            page.text(lang.tr("У кузнеца и сатира • 2 за изумруд. В храме этого пантеона найдётся сундук с запасом.","Buy two for an emerald from the smith or satyr. Look for a supply chest in a shrine of this pantheon."));
            if(id.equals("olive_sapling"))page.text(lang.tr("Также примените 4 дубовых саженца и самородок золота на отдельной мраморной чаше.","Or offer 4 oak saplings and a gold nugget at a separate Marble Bowl."));
            else page.text(lang.tr("Пшеницу или семена с соответствующим знаком принимает и чаша источника вне алтаря.","A Spring Bowl away from an altar takes wheat or seeds with the matching sign."));
        }
        if(id.equals("shell_chip")){
            page.text(lang.tr("Молодой каппа даст осколок за один огурец раз в сутки. Если рядом есть чаша или надпись, он покажет дорогу.",
                "Trade a cucumber for a shard with a Kappa Scout once a day. It can also lead you to a nearby bowl or inscription."));
            item("cucumber");
        }
        if(id.equals("mail_scrap"))
            page.text(lang.tr("У кузнеца двергов можно обменять 4 железных слитка на 2 лоскута.",
                "Trade 4 iron ingots for 2 scraps at a Dvergr Smith."));
        for(String source:Content.SOURCES.getOrDefault(id,Collections.emptySet())){
            Rite r=Content.RITES.get(source);
            String label=r!=null&&r.rewards.containsKey(id)?lang.tr("Личная награда • ","Personal reward • "):lang.tr("Добыча • ","Drops • ");
            link(LINK,"@"+source,label+lang.mob(Roster.ALL.get(source)),"creature:"+source);
        }
        for(Rite r:Content.RITES.values())for(Map<String,Integer> cost:r.prices)if(cost.containsKey(id)){
            link(LINK,"@"+r.kind.id,lang.tr("Дар • ","Offering • ")+lang.mob(r.kind)+" ×"+cost.get(id),"rite:"+r.kind.id);
            break;
        }
        if(d.cat.equals("seal")||id.equals("convergence_lens")){
            for(Rite r:Content.RITES.values())if(r.sockets().length>0){
                boolean needed=r.finale()&&id.equals("convergence_lens");
                for(String boss:r.sockets())needed|=id.equals(boss+"_seal");
                if(needed)link(LINK,"@"+r.kind.id,lang.tr("Настройка • ","Attunement • ")+lang.mob(r.kind),"rite:"+r.kind.id);
            }
        }
        if(d.armor){
            int worn=player instanceof Hero?((Hero)player).armor(d.group):0;
            page.head(lang.region(d.group)+lang.tr(" • надето "," • worn ")+worn+"/4");
            for(int pieces=2;pieces<=4;pieces+=2)page.status(worn>=pieces,pieces+"/4 • "+lang.setBonus(d.group,pieces));
            for(String part:new String[]{"helmet","chestplate","leggings","boots"}){
                String other=Content.SCHOOL[d.group]+"_"+part;
                if(!id.equals(other))item(other);
            }
        }
        if(d.shield())link(LINK,"blank_shield",lang.tr("Как блокировать удар","How to block"),"combat");
        if(d.recipes.isEmpty()){
            if(id.equals("rice")||id.equals("cucumber")||id.equals("flax")){
                page.text(lang.tr("Вырастите на пашне рядом с водой. Соберите зрелое растение.","Grow on farmland near water. Harvest when ripe."));item(id+"_seed");
            }else if(id.equals("olive_branch")||id.equals("olive")||d.cat.equals("tree")){
                page.text(lang.tr("Оливы дают плоды и ветви в листьях. Нижнее бревно возвращает саженец.","Olive leaves yield fruit and branches. The bottom log returns a sapling."));item("olive_sapling");
            }else if(id.equals("home_token"))page.text(lang.tr("Домовой отдаст жетон за два хлеба в славянском лагере. Примените жетон на отдельном дубовом идоле.","A Domovoy in a Slavic camp offers the sign for two loaves of bread. Use it on an isolated Oak Idol."));
            else if(id.equals("woven_crown"))page.text(lang.tr("Доступно после победы в Междумирье.","Available after victory in the Interworld."));
        }
        int i=0;
        for(Recipe r:d.recipes){
            page.head((++i>1?lang.tr("Или • ","Or • "):"")+(r.shaped?lang.tr("По схеме","Follow the pattern"):lang.tr("Любой порядок","Any order")));
            page.add(RECIPE,Integer.toString(Content.RECIPES.indexOf(r)),"",-1);
            if(r.ingredients.containsKey("iron_sword")||r.ingredients.containsKey("iron_axe")||r.ingredients.containsKey("blank_shield"))
                page.text(lang.tr("Возьмите обычную заготовку без чар, имени, описания и особых меток. Износ и ремонт допустимы.","Use a plain item without enchantments, a custom name, lore or tags. Worn and repaired items work."));
            price(r.ingredients);
        }
        Set<String> products=new LinkedHashSet<>();
        for(Recipe r:Content.RECIPES)if(r.ingredients.containsKey(id)&&products.add(r.output)){
            if(products.size()==1)page.head(lang.tr("Из этого делают","Used to make"));
            item(r.output);
        }
    }
    private String direction(){
        Profile d=player.data();
        if(!d.has("track"))return "";
        if(player.world().dimension()!=0)return lang.tr("Указатель ведёт в обычный мир.","This marker leads to the Overworld.");
        String token=d.get("trackName");
        Point pos=Point.parse(d.get("track"));
        if(token.startsWith("road")){
            int slot=Waystones.index(d,pos);
            if(slot<0||!Waystones.known(player,slot))return lang.tr("Путевой знак недоступен.","Waystone unavailable.");
            token="road"+slot;
        }
        return new Regions.Bearing(pos,token,!d.has("estimated")).describe(player.pos(),lang);
    }
    private void roads(boolean edit){
        Profile d=player.data();
        boolean here=Waystones.nearby(player,anchor);
        int current=here?Waystones.index(d,anchor):-1,n=Waystones.fuel(d);
        boolean connected=here&&Waystones.known(player,current);
        title(5,edit?lang.tr("Удалить метку","Remove marker"):lang.tr("Путевые знаки","Waystones"),lang.tr("Личный запас • ","Your charges • ")+n+"/"+Waystones.USES);
        if(here&&!edit){
            if(connected){
                page.text(lang.tr("Вы у знака ","You are at stone ")+(current+1)+" • "+anchor.label());
                if(n==0)link(BUTTON,"ender_pearl",lang.tr("4 перехода за жемчуг Края","4 trips for an ender pearl"),"!fuel");
            }else{
                page.text(lang.tr("В Летописи восемь мест. Удалите старую метку, если список заполнен.","The Chronicle holds eight markers. Remove an old one if the list is full."));
                link(BUTTON,"waystone",lang.tr("Запомнить этот знак","Record this stone"),"!saveRoad");
            }
        }
        if(edit)page.text(lang.tr("Нажатие удаляет запись только у вас. Блок и заряд сохранятся.","Select to forget this marker for yourself. The stone and your charges stay intact."));
        else if(!connected)page.text(lang.tr("ПКМ по знаку в обычном мире добавляет его в список. Для перехода подойдите к знакомому знаку.","Use an Overworld waystone to record it. Stand by a known stone to travel."));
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
            else if(connected&&n>0)link(BUTTON,"waystone",lang.tr("К знаку ","Travel to stone ")+label,"!travel:"+i);
            else link(LINK,"waystone",label,"!track:"+q);
        }
        if(!edit){
            if(missing)page.text(lang.tr("× Знак убрали или заменили. Посетите новый знак, чтобы снова открыть путь.","× This stone was removed or replaced. Visit the new stone to open the route again."));
            if(count<=1)page.text(lang.tr("Для первого маршрута посетите два разных знака.","Visit two different stones for your first route."));
            if(connected)page.text(lang.tr("Один переход расходует один заряд. После выбора стойте на месте. Во время боя путь закрыт.","Each trip costs one charge. Stand still after choosing. You cannot travel in combat."));
            if(count>0)link(lang.tr("Изменить список • ","Edit list • ")+count+"/"+Waystones.CAPACITY,"roads:edit");
            item("waystone",lang.tr("Рецепт путевых знаков","Waystone recipe"));
        }else link(lang.tr("Готово","Done"),"roads");
    }
    private void camp(Camp c){
        if(c==null){findings();return;}
        Camp.migrate(player);
        Kind host=Roster.ALL.get(c.host);
        title(5,c.title(lang),lang.region(c.school)+" • "+lang.mob(host));
        page.add(PORTRAIT,c.host,c.advice(lang),-1);
        if(!enabled(c.host))page.status(false,disabled());
        else page.text(lang.tr("Когда появляется • ","Arrives • ")+c.arrival(lang));
        String pos=player.data().get(c.location);
        if(!pos.isEmpty())link(BUTTON,"waystone",lang.tr("Отметить на карте • ","Mark on map • ")+Point.parse(pos).label(),"!track:"+pos);
        else page.text(lang.tr("Прочитайте плиту у входа, чтобы запомнить место.","Read the entrance inscription to record this camp."));
        link(LINK,"@"+host.id,lang.mob(host),"creature:"+host.id);
        item(c.item);
        link(LINK,Content.SCHOOL[c.school]+"_sign",lang.tr("Обитатели и тактика","Local bestiary"),"school:bestiary"+c.school);
        link(LINK,"pantheon_codex",lang.tr("Карта находок","Map of discoveries"),"map");
    }
    private void findings(){
        title(5,lang.tr("Карта находок","Map of discoveries"),lang.tr("Последние места • X, Y, Z","Last visits • X, Y, Z"));
        if(player.data().has("track")){
            page.text(direction());link(lang.tr("Снять указатель","Clear marker"),"!clearMap");
        }
        link(LINK,"waystone",lang.tr("Путевые знаки • ","Waystones • ")+Waystones.fuel(player.data())+lang.tr(" из "," of ")+Waystones.USES,"roads");
        page.head(lang.tr("Поиск следов • до 4096 м","Search for signs • up to 4096 m"));
        if(player.world().rules().frequency==0)page.text(lang.tr("Создание новых мест отключено. Поиск показывает только существующие.",
            "New sites are disabled. Search only shows existing ones."));
        for(int i=0;i<5;i++)if(player.world().rules().school(i))
            link(LINK,Content.SCHOOL[i]+"_sign",lang.region(i),"!locate:"+i);
        page.text(lang.tr("Если место ещё не найдено, указатель ведёт к возможной площадке. Там может оказаться другой биом. Вернитесь к карте, чтобы обновить направление.","Until a site is found, the marker points to a likely area. The biome may differ. Reopen this map to update the bearing."));
        page.head(lang.tr("Осмотренные места","Sites visited"));
        int found=0;
        Camp.migrate(player);
        for(Camp c:Camp.ALL){
            String pos=player.data().get(c.location);
            if(!pos.isEmpty()){link(LINK,"@"+c.host,c.title(lang)+" • "+Point.parse(pos).label(),"!track:"+pos);found++;}
        }
        // Keep unresolved legacy markers visible even without a site record.
        for(int i=0;i<5;i++){
            String pos=player.data().get("last.camp"+i);
            if(!pos.isEmpty()){link(LINK,Content.SCHOOL[i]+"_sign",lang.tr("Лагерь • ","Camp • ")+lang.region(i)+" "+pos,"!track:"+pos);found++;}
        }
        for(Kind k:Roster.ALL.values()){
            String pos=player.data().get("last."+k.id);
            if(pos.isEmpty())continue;
            link(LINK,"@"+k.id,lang.mob(k)+" • "+pos,"!track:"+pos);
            found++;
        }
        if(found==0)page.text(lang.tr("Пока нет записей. Осмотрите алтарь или плиту у входа. Биом можно обойти, построив место вручную.","No entries yet. Examine an altar or entrance inscription. Build a site by hand in any biome."));
        link(lang.tr("Ручные схемы","Building plans"),"rituals");
    }
    private void charm(){
        title(6,lang.tr("Оберег","Charm"),lang.tr("Надеть из руки • применить V","Equip from hand • V to use"));
        Profile d=player.data();
        Def c=Content.ITEMS.get(d.charm());
        if(c==null){
            page.text(lang.tr("Ячейка свободна. Возьмите оберег в основную руку. Сменить его можно через 5 секунд после боя.","Empty slot. Hold a charm in your main hand. You can switch 5 seconds after combat."));
            link(BUTTON,"woven_crown",lang.tr("Надеть из руки","Equip from hand"),"!equip");
        }else{
            page.add(PICTURE,c.id,lang.item(c.id)+lang.tr("\nПрочность ","\nDurability ")+(c.durability-d.number("wear"))+"/"+c.durability,-1);
            page.text(lang.tip(c));
            if(c.id.equals("woven_crown"))page.text(Workshop.describe(d.get("mark"),lang)+lang.tr(" • по 50% пассивных свойств"," • half of each passive effect"));
            if(d.get("mark").equals("spent"))page.status(false,lang.tr("Узел развязан. Зарядите у алтаря.","Knot undone. Recharge at an altar."));
            if(c.cooldown>0)page.text(lang.tr("Восстановление • ","Cooldown • ")+Ritual.waitTime(lang,d.delay(c.id,player.now())));
            if(c.id.equals("moon_mirror"))
                link(BUTTON,c.id,d.has("night")?lang.tr("Выключить ночное зрение","Disable night vision"):lang.tr("Включить ночное зрение","Enable night vision"),"!vision");
            link(BUTTON,c.id,lang.tr("Снять оберег","Remove charm"),"!remove");
        }
        link(lang.tr("Все обереги","All charms"),"group:8");
    }
    private void recovery(int part){
        Profile d=player.data();
        List<Long> ids=Recovery.items(d);
        int pageCount=Math.max(1,(ids.size()+Recovery.PAGE-1)/Recovery.PAGE);
        part=Math.min(pageCount-1,Math.max(0,part));
        title(7,lang.tr("Сундук возврата","Return Chest"),lang.tr("Личные вещи • ","Your items • ")+ids.size()+(pageCount>1?lang.tr("  ·  Набор ","     Set ")+(part+1)+"/"+pageCount:""));
        if(ids.isEmpty())page.text(lang.tr("Сундук пуст. Вещи, потерянные в Междумирье, доступны здесь и в разделе «Награды».","Empty. Items lost in the Interworld are available here and on the Rewards tab."));
        else{
            link(BUTTON,"return_cache",lang.tr("Забрать всё, что влезет","Collect all that fits"),"!recover:0");
            if(part>0)link(lang.tr("Предыдущие стопки","Previous stacks"),"recovery:"+(part-1));
            for(int i=part*Recovery.PAGE;i<Math.min(ids.size(),(part+1)*Recovery.PAGE);i++){
                long id=ids.get(i);
                link(LINK,Recovery.icon(d,id),Recovery.label(d,id,lang),"!recover:"+id);
            }
            if(part+1<pageCount)link(lang.tr("Следующие стопки","Next stacks"),"recovery:"+(part+1));
            page.text(lang.tr("Нажмите на предмет, чтобы забрать его отдельно. Каждой стопке нужен свободный слот.","Select a stack to collect it separately. Each stack needs a free slot."));
        }
        link(lang.tr("Все награды","All rewards"),"claims");
    }
    private void gallery(String group){
        Profile d=player.data();
        if(group.isEmpty()){
            int won=0;
            for(String id:Content.RITES.keySet())if(d.defeated(id))won++;
            title(7,lang.tr("Галерея побед","Hall of victories"),lang.tr("Испытания • ","Trials • ")+won+"/"+Content.RITES.size());
            boolean open=d.has("heavens");
            page.add(PORTRAIT,"heavens",lang.tr(Honors.NAME,"Crown of Five Skies")+(open?
                lang.tr(". Украшение над шлемом. Не занимает слот и не меняет силу.",". A decoration above your helmet. It takes no slot and grants no power."):lang.tr(". Впервые победите Безымянного и получите право на награду.",". Earn a personal reward for defeating the Nameless to unlock it.")),-1);
            if(open)link(BUTTON,"@heavens",Honors.worn(d)?lang.tr("Скрыть венец","Hide diadem"):lang.tr("Надеть венец","Wear diadem"),"!diadem");
            else link(LINK,"convergence_lens",lang.tr("Путь к Безымянному","Path to the Nameless"),"rite:nameless");
            page.head(lang.tr("Личные победы","Personal victories"));
            for(int i=0;i<6;i++){
                int n=0,total=0;
                for(Kind k:Roster.ALL.values())if(k.elite&&k.group==i){
                    total++;
                    if(d.defeated(k.id))n++;
                }
                link(LINK,i==5?"convergence_lens":Content.SCHOOL[i]+"_sign",lang.region(i)+"  •  "+n+"/"+total,"gallery:"+i);
            }
            return;
        }
        int index=Integer.parseInt(group);
        title(7,lang.region(index),lang.tr("Число побед • нажмите для записи","Wins • select an entry"));
        for(Kind k:Roster.ALL.values())if(k.elite&&k.group==index){
            int wins=d.number("victory."+k.id);
            link(wins>0?BUTTON:LINK,"@"+k.id,lang.mob(k)+(wins>0?"  ×"+wins:""),"creature:"+k.id);
        }
        link(lang.tr("Галерея побед","Hall of victories"),"gallery");
    }
    private void claims(){
        title(7,lang.tr("Награды","Rewards"),lang.tr("Получение и возврат","Claims and recovery"));
        Profile d=player.data();
        link(d.has("heavens")?BUTTON:LINK,"@heavens",lang.tr("Галерея побед","Hall of victories"),"gallery");
        int entries=0;
        if(Recovery.count(d)>0){
            entries++;
            link(BUTTON,"return_cache",lang.tr("Сундук возврата • ","Return Chest • ")+Recovery.count(d),"recovery:0");
        }
        if(d.number("saved.xp")>0){
            entries++;
            link(BUTTON,"funerary_amulet",lang.tr("Забрать опыт • ","Collect experience • ")+d.number("saved.xp"),"!experience");
        }
        for(String tag:d.parcels()){
            if(entries++==10)break;
            link(BUTTON,"pantheon_altar",lang.tr("Вернуть алтарь • ","Recover altar • ")+Ritual.label(tag,lang),"!parcel:"+tag);
        }
        List<String> due=new ArrayList<>();
        for(String key:Content.ITEMS.keySet())if(d.pending(key)>0)due.add(key);
        for(String key:Content.VANILLA.keySet())if(d.pending(key)>0)due.add(key);
        if(due.isEmpty()&&entries==0)page.text(lang.tr("Все награды получены. Если багаж полон, ваши предметы останутся здесь до следующего визита.","All rewards collected. If your inventory fills up, your items will wait here."));
        else if(!due.isEmpty()){
            link(BUTTON,"heart_of_legends",lang.tr("Забрать доступное","Collect available rewards"),"!all");
            for(String key:due)link(LINK,key,lang.item(key)+" x"+d.pending(key),"!claim:"+key);
        }
        page.head(lang.tr("Как получить награду","How to earn rewards"));
        page.text(lang.tr("Нанесите 1% базового здоровья, выполните задачу, одолейте двух помощников, исцелите союзников на 8 HP или примите щитом 10 урона.","Deal 1% of the boss's base HP, complete an objective, defeat two minions, heal allies for 8 HP or block 10 damage with a shield."));
        page.text(lang.tr("При победе оставайтесь в пределах 64 блоков. Гибель в этой зоне сохраняет право на награду на две минуты.","Be within 64 blocks at victory. Dying in that area keeps you eligible for two minutes."));
    }

    private void choices(){
        String block=anchor==null?"":player.world().at(anchor);
        title(3,block.equals("challenge_focus")?lang.tr("Место испытания","Trial site"):lang.tr("Табличка посвящения","Dedication Tablet"),lang.tr("Сначала выберите пантеон","First choose a pantheon"));
        for(int i=0;i<(block.equals("challenge_focus")?5:6);i++)
            link(LINK,i==5?"convergence_lens":Content.SCHOOL[i]+"_sign",lang.region(i),"pick:"+i);
        if(anchor!=null&&block.equals("pantheon_altar"))
            page.text(lang.tr("Посвящение расходует одну табличку. Бой начинается отдельно.","Dedication consumes one tablet. Start the battle separately."));
    }
    private void pick(int group){
        String block=anchor==null?"":player.world().at(anchor);
        title(3,lang.region(group),lang.tr("Знание рецепта не требуется","No prior knowledge required"));
        boolean available=false;
        for(Rite r:Content.RITES.values())if(r.kind.group==group&&(anchor==null||Blueprint.get(r.kind.id).controller.equals(block))){
            if(anchor!=null&&!enabled(r.kind.id))continue;
            available=true;
            link(LINK,"@"+r.kind.id,lang.mob(r.kind)+(enabled(r.kind.id)?"":" • "+disabled()),"select:"+r.kind.id);
        }
        if(!available)page.status(false,disabled());
    }
    private void select(String id){
        Blueprint b=Blueprint.get(id);
        title(3,lang.mob(b.rite.kind),lang.tr("Посвящение • ","Dedication • ")+lang.region(b.rite.kind.group));
        page.add(PORTRAIT,id,ritualDescription(b),-1);
        String key=anchor==null?"study":"dedicate";
        if(!enabled(id))page.status(false,disabled());
        if(anchor==null){
            link(BUTTON,"dedication_tablet",lang.tr("Выбрать имя","Choose name"),"!"+key+":"+id);
            page.text(lang.tr("Табличка остаётся у вас до установки на алтарь.","You keep the tablet until it is installed."));
        }else if(enabled(id)){
            if(b.controller.equals("pantheon_altar"))page.text(lang.tr("Расход • одна табличка посвящения. Вызов выполняется отдельно.","Costs one Dedication Tablet. Summon separately."));
            link(BUTTON,b.controller,lang.tr("Подтвердить посвящение","Confirm dedication"),"!"+key+":"+id);
        }
        link(lang.tr("Как построить","Building instructions"),"plan:"+id);
    }
    private String ritualDescription(Blueprint b){
        return lang.item(b.controller)+"\n"+Ritual.window(lang,b.rite)+".";
    }
    private void altar(){
        Site s=localSite();
        if(s==null){close(Ritual.invalid(player));return;}
        Rite r=s.rite();Blueprint b=s.scheme();
        title(3,lang.mob(r.kind)+" • "+lang.item(b.controller),s.pos.label());
        if(s.active()){
            page.head(lang.tr("Идёт испытание","Trial in progress"));
            Encounter fight=Encounter.resume(player.world(),s.get("active"));
            if(fight!=null){page.text(fight.summary(lang));contribution(fight);}
            if(r.has("oath")&&!Ritual.sworn(player,s))link(BUTTON,"oath_link",
                lang.tr("Принять • ","Accept • ")+lang.oath(s.number("oath")-1),"!swear:"+(s.number("oath")-1));
            link(lang.tr("Тактика","Tactics"),"creature:"+s.id());
            return;
        }
        Ritual.refresh(player.world(),s);
        Ritual.Check c=Ritual.preview(player,s);
        page.status(c.valid(),c.status());
        page.text(lang.tr("Дар • ","Offering • ")+(c.cost.isEmpty()?lang.tr("первое испытание без платы","first trial free"):lang.describe(c.cost)));
        if(Ritual.weatherRite(r)&&enabled(s.id())){
            if(Ritual.pending(player,s)){
                page.text(lang.tr("Знак действует ещё ","Sign ready for ")+Ritual.waitTime(lang,player.data().stormUntil-player.now())+
                    lang.tr(". При подходящей погоде он останется у вас.",". Suitable weather saves it."));
                link(LINK,Ritual.STORM,lang.tr("Отменить Знак грозы","Cancel Storm Sign"),"!storm:off");
            }else if(Ritual.dry(player.world(),r)){
                link(BUTTON,Ritual.STORM,lang.tr("Применить Знак грозы • +1 к дару","Use Storm Sign • costs 1 extra"),"!storm:on");
                item(Ritual.STORM,lang.tr("Как изготовить знак","How to craft the sign"));
            }
        }
        if(b.sockets.length>0){
            if(s.attuned())page.status(true,lang.tr("Печати уже установлены","Seals already installed"));
            else if(enabled(s.id()))link(BUTTON,"seal_pedestal",lang.tr("Установить печати","Install seals"),"attune");
        }
        if(r.has("oath")&&!Ritual.sworn(player,s)){
            page.head(lang.tr("Общая клятва","Group oath"));
            for(int i=0;i<3;i++)if(!s.has("oath")||s.number("oath")==i+1)
                link(LINK,"oath_link",lang.oath(i),"!swear:"+i);
        }
        if(!Ritual.confirmation(lang,r).isEmpty()&&!s.has("confirm"))
            link(WARN,"",Ritual.confirmation(lang,r),"!confirm");
        if(c.valid()){
            if(b.tool.isEmpty()){
                if(r.finale())page.text(lang.tr("Плата за открытие врат. Выход до начала боя не возвращает дар.","Pay to open the gate. Leaving before the fight forfeits your offering."));
                quoted=c.cost;
                link(BUTTON,b.controller,r.finale()?lang.tr("Открыть врата","Open gate"):lang.tr("Начать испытание","Begin trial"),"!start");
            }else{
                player.data().toolSite=s;player.data().toolCost=c.cost;
                player.data().toolPrepared=player.now()+600;
                page.add(CARD,b.tool,lang.tr("Закройте окно и примените инструмент к алтарю в течение 30 с.","Close this window and use the tool on the altar within 30s."),-1);
            }
        }
        link(LINK,"inscription",lang.tr("Схема постройки","Building plan"),"plan:"+s.id());
        link(LINK,"pantheon_codex",lang.tr("Рецепты и условия","Recipes and requirements"),"rite:"+s.id());
        if(!player.data().known(s.id())){
            page.add(PORTRAIT,s.id(),Chronicle.page(r.kind,lang).advice,-1);
            if(s.has("slab"))page.text(lang.tr("Прочитайте плиту преданий у входа • ","Read the entrance inscription at ")+Point.parse(s.get("slab")).label());
        }
        if(!c.highlight.isEmpty())link(LINK,"reflector",lang.tr("Показать недостающие блоки","Highlight missing blocks"),"!hint:"+s.id());
        else link(lang.tr("Выключить подсветку","Turn off highlights"),"!hide");
        link(lang.tr("Проверить заново","Check again"),"!check");
        if(c.issues.size()>1){
            page.head(lang.tr("Что осталось","Still needed"));
            for(int i=1;i<c.issues.size();i++)page.status(false,c.issues.get(i));
        }
        link(BUTTON,"forge_ward",lang.tr("Мастерская • ремонт и улучшения","Workshop • repairs and upgrades"),"workshop");
        page.head(lang.tr("Инвентарь","Inventory"));
        price(c.cost);
        if(!b.tool.isEmpty())item(b.tool);
        if(player.data().charm().equals("fate_amulet")&&player.data().get("mark").equals("spent"))
            link(BUTTON,"fate_amulet",lang.tr("Завязать узел • 4 нити и самородок","Retie • 4 string and a gold nugget"),"!recharge");
        page.head(lang.tr("Перенос","Relocation"));
        page.text(lang.tr("Алтарь вернётся в инвентарь вместе с посвящением и оттисками. Печати не извлекаются.","Pack the altar with its dedication and imprints. Seals remain bound to the altar."));
        link(WARN,b.controller,lang.tr("Снять алтарь","Pack altar"),"!pack");
    }
    private void workshop(String first){
        Site site=localSite();
        if(site==null||site.active()||!(player instanceof Hero)){close(Ritual.invalid(player));return;}
        Hero p=(Hero)player;
        title(3,lang.tr("Мастерская","Workshop"),site.pos.label()+lang.tr(" • вне боя"," • out of combat"));
        if(first.isEmpty()){
            Def d=Content.ITEMS.get(p.hand());
            if(d!=null&&d.durability>0){
                page.add(PICTURE,d.id,lang.item(d.id)+lang.tr("\nПрочность • ","\nDurability • ")+(d.durability-p.wear(p.selected()))+"/"+d.durability,-1);
                int n=Workshop.gain(p,d);
                if(n>0){
                    page.text(lang.tr("Цена ремонта • ","Repair cost • ")+lang.describe(Content.cost(Workshop.price(d))));
                    if(Workshop.bonus(p))page.text(lang.tr("Кузнечный оберег • +20% к ремонту за 1 прочность. Заряд вернётся через минуту.","Smith's Charm • 20% better repair for 1 durability. Recharges in a minute."));
                    link(BUTTON,"forge_ward",lang.tr("Починить • +","Repair • +")+n,"!fix:"+d.id);
                }
                if(Workshop.canUpgrade(d)){
                    if(p.tag().isEmpty()){
                        page.head(lang.tr("Сердце преданий","Heart of Legends"));
                        page.text(lang.tr("Урон способности +10%. Восстановление быстрее на 10%. Имя, чары и прочность сохраняются.","Ability damage +10%. Cooldown reduced by 10%. Keeps the name, enchantments and durability."));
                        link(WARN,"heart_of_legends",lang.tr("Потратить 1 сердце","Spend 1 heart"),"!ascend:"+d.id);
                    }else page.status(true,lang.tr("Оружие отмечено","Weapon marked"));
                }
            }else page.text(lang.tr("Для ремонта возьмите предмет пантеона в основную руку. Божественное оружие можно улучшить сердцем.","Hold a pantheon item in your main hand to repair it. A heart can upgrade a divine weapon."));
            link(BUTTON,"woven_crown",lang.tr("Сплести венец","Weave crown"),"workshop:pair");
            link(lang.tr("Вернуться к испытанию","Return to trial"),"altar");
            return;
        }
        page.head(lang.tr("Венец пяти небес","Crown of Five Skies"));
        String[] selected=first.split(":");
        if(selected.length==2){
            String a=selected[0],b=selected[1];
            if(Workshop.pair(a,b).isEmpty())return;
            page.text(lang.tr("Три предмета будут израсходованы. Венец получит по половине пассивных свойств каждого оберега.","Costs all three items. The crown inherits half of each charm's passive effects."));
            price(Content.cost("blank_crown "+a+" "+b));
            link(WARN,"woven_crown",lang.tr("Подтвердить плетение","Confirm weaving"),"!weave:"+first);
            link(lang.tr("Выбрать заново","Choose again"),"workshop:pair");
        }else{
            boolean second=Workshop.PASSIVE.contains(first);
            page.text(second?lang.tr("Первое свойство • ","First trait • ")+lang.item(first)+lang.tr(". Выберите второе.",". Choose the second."):lang.tr("Выберите два разных оберега. Работают только пассивные свойства по 50%. Цена • оба оберега и пустой венец.","Choose two different charms. The crown grants half of each passive effect. Costs both charms and an empty crown."));
            for(String id:Workshop.PASSIVE)if(!id.equals(first))
                link(LINK,id,lang.item(id)+" • "+p.count(id),"workshop:"+(second?first+":":"")+id);
        }
    }
    private void attune(){
        Site s=localSite();
        if(s==null||s.active()){close(Ritual.invalid(player));return;}
        title(3,lang.tr("Настройка • ","Attune • ")+lang.mob(s.rite().kind),lang.tr("Постоянные оттиски","Permanent imprints"));
        page.text(lang.tr("Предметы ниже будут потрачены один раз. После поражения, перезапуска и переноса новые печати не нужны.","The following items are consumed once. The imprints survive defeat, restart and relocation."));
        price(Ritual.sealPrice(s));
        if(!s.attuned())link(WARN,"seal_pedestal",lang.tr("Потратить и установить","Spend and install"),"!attune");
        else page.status(true,lang.tr("Печати установлены.","Seals installed."));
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
            }else p.notice(p.tr("На странице нет записи.","This page is blank."));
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
                &&d.toolSite==s){
                boolean same=Ritual.price(p,s).equals(d.toolCost);
                d.clearTool();d.session=null;
                if(!same){open(p,"altar",pos);return true;}
                p.notice("§6"+p.lang().mob(s.rite().kind)+" §7• §f"+Ritual.begin(p,s));
                if(s.active()){Page empty=new Page();empty.clear=true;empty.hide=true;p.display(empty);}
                return true;
            }
            open(p,"altar",pos);return true;
        }
        if(id.equals("inscription")){
            Site target=null;long distance=Long.MAX_VALUE;
            for(Site s:w.archive().near(pos,28)){
                if(s.has("camp")&&s.get("slab").equals(pos.toString())){
                    Camp c=Camp.at(s);
                    if(c==null)continue;
                    Camp.remember(p,s);
                    open(p,"camp:"+c.id,pos);return true;
                }
                if(!s.named()||!w.at(s.pos).equals(s.scheme().controller))continue;
                long d=s.pos.distanceSq(pos);
                if(s.get("slab").equals(pos.toString()))d=0;
                if(d<distance){target=s;distance=d;}
            }
            if(target!=null){
                Ritual.read(p,target);
                open(p,"rite:"+target.id(),target.pos);
            }else open(p,"rituals",null);
            return true;
        }
        String action=Ritual.touch(p,pos);
        if(action!=null){
            String name=id.equals("anvil")||id.endsWith("_anvil")?p.tr("Наковальня","Anvil"):p.lang().item(id);
            if(!action.isEmpty())p.notice("§6"+name+" §7• §f"+action);
            return true;
        }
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
        if(Ritual.fixed(w,pos)){p.notice(p.tr("Сначала завершите бой или перенесите алтарь.","Finish the fight or move the altar first."));return false;}
        return true;
    }
}
