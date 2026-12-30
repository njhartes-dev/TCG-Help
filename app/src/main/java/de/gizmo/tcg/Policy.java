package de.gizmo.tcg;

import java.text.Normalizer;
import java.util.*;

public final class Policy {
    public static final String TARGET="jp.pokemon.pokemontcgp";
    public static final int REWARD=0, BATTLE=1, PACK=2, WONDER=3, MISSIONS=4, GIFTS=5, SHOP_FREE=6;
    public static String modeName(int mode){switch(mode){case PACK:return "Booster";case WONDER:return "Wunderwahl";case MISSIONS:return "Missionen";case GIFTS:return "Geschenke";case SHOP_FREE:return "Gratis-Shop";case BATTLE:return "Solo-Kämpfe";default:return "Belohnungen";}}
    public static final class Line {
        public final String text,n;
        public final float x,y,confidence;
        public Line(String t,float x,float y,float c){this.text=t;this.n=normalize(t);this.x=x;this.y=y;this.confidence=c;}
    }
    public static final class Action {
        public final String id,label;
        public final float x,y,endX,endY;
        public final boolean solo,start;
        public final float[] trajectory;
        public final long duration;
        public Action(String id,String label,float x,float y,boolean solo,boolean start){this(id,label,x,y,x,y,solo,start);}
        public Action(String id,String label,float x,float y,float endX,float endY,boolean solo,boolean start){this(id,label,x,y,endX,endY,solo,start,new float[]{x,y,endX,endY},Math.abs(x-endX)>.024f||Math.abs(y-endY)>.024f?520:85);}
        public Action(String id,String label,float x,float y,float endX,float endY,boolean solo,boolean start,float[] trajectory,long duration){this.id=id;this.label=label;this.x=x;this.y=y;this.endX=endX;this.endY=endY;this.solo=solo;this.start=start;this.trajectory=trajectory;this.duration=duration;}
        public boolean swipe(){for(int i=0;i+1<trajectory.length;i+=2)if(Math.abs(x-trajectory[i])>.024f||Math.abs(y-trajectory[i+1])>.024f)return true;return false;}
    }
    public static String normalize(String s) {
        return Normalizer.normalize(s==null?"":s,Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).replace("ß","ss")
                .replaceAll("[^a-z0-9]+"," ").trim().replaceAll(" +"," ");
    }
    public static String joined(List<Line> lines) {
        StringBuilder s=new StringBuilder(" ");
        for(Line l:lines) if(l.confidence>=35&&!l.n.isEmpty())s.append(l.n).append(" ");
        return s.toString();
    }
    static boolean has(String text,String... words) {
        for(String w:words) if((" "+text+" ").contains(" "+normalize(w)+" ")) return true;
        return false;
    }
    static boolean contains(String text,String... words) {
        for(String w:words) if(text.contains(normalize(w)))return true;
        return false;
    }
    public static String blockReason(List<Line> lines) {
        String t=joined(lines);
        // A currency-shaped speck on card artwork is not a monetary price.
        String price=SafetyGate.priceBlock(lines);if(price!=null)return price;
        if(contains(t,"sanduhren ausgeben","sanduhren benutzen","sanduhren verbrauchen","sanduhr verwenden","mit pokegold","mit poke gold","use pack points","pack punkte ausgeben","spend hourglasses","spend poke gold","zahlungspflichtig","kauf bestatigen","purchase confirmation","confirm purchase","payment method","zahlungsmethode","google play","payment required","buy now","jetzt kaufen","kaufen fur","purchase for","pokegold verwenden","poke gold verwenden","pokegold einsetzen","poke gold einsetzen","use poke gold","use pokegold","spend gold","premium pass kaufen","premium pass abonnieren","subscribe","abonnieren","stunden glas verwenden","sanduhren verwenden","sanduhren einsetzen","use hourglasses","use pack hourglasses","consume hourglasses","ausdauer auffullen","restore stamina","refill stamina","kostenpflichtig","tauschen gegen","exchange for","booster sanduhr verwenden","wunder sanduhr verwenden","wunder ausdauer auffullen","pack hourglass verwenden","restore wonder stamina","pokegold ausgeben","poke gold ausgeben","use hourglass","wartezeit verkurzen","wartezeit reduzieren","wartezeit verkuerzen","waiting time shorter","reduce the wait time","reduce the waiting time","shorten the waiting time","use items to reduce","mit items verkurzen","event sanduhren einsetzen","use event hourglasses"))
            return "Kauf/Ressourcenverbrauch erkannt";
        if(has(t,"nachfullen","auffullen","refill","recharge","purchase","bestatige den kauf","passwort","password","anmelden","sign in","kaufen","buy","purchase","zahlung","bezahlen","pay","kostenpflichtig")) return "Kaufoption erkannt";
        if(multiplayer(lines)&&exact(lines,"solo","einzelspieler","solo kampfe","solo battle","solo battles","cpu kampf","cpu battle")==null)return "Mehrspieler erkannt";
        return null;
    }
    public static boolean multiplayer(List<Line> lines){
        String t=joined(lines);
        if(hardMultiplayer(t))return true;
        // The game also has a solo AI Random Battle mode. Allow only when
        // the screen explicitly identifies CPU/AI opponents.
        return has(t,"zufallskampf","zufallskampfe","random match","random battle","random battles")&&!explicitAI(t)&&!confirmedSoloContext(lines);
    }
    static boolean hardMultiplayer(String t){
        return has(t,"ranglistenmatch","ranglistenkampf","ranglistenkampfe","ranked match","ranked battle","ranked battles","privater kampf","private match","versus","versus match","pvp","online kampf","online battle","gegen andere spieler","against other players");
    }
    static boolean explicitAI(String t){
        return contains(t,"cpu gegner","cpu opponent","ai opponent","ai opponents","ki gegner","ki kampf","computer gegner","computer opponent","gegen die ki","against the ai","against ai","computer controlled");
    }
    static Line exact(List<Line> lines, String... words){
        for(String word:words){String n=normalize(word); for(Line l:lines) if(l.confidence>=68&&l.n.equals(n)&&l.x>=.025&&l.x<=.975&&l.y>=.045&&l.y<=.975)return l;}
        // Treat inserted spaces as an OCR segmentation issue, not as a fuzzy edit.
        for(String word:words){String n=normalize(word).replace(" ","");if(n.length()<6)continue;
            for(Line l:lines)if(l.confidence>=64&&l.n.replace(" ","").equals(n)&&l.x>=.025&&l.x<=.975&&l.y>=.045&&l.y<=.975)return l;
        }
        // Tesseract occasionally splits a single short button over two lines.
        for(String word:words){String term=normalize(word);if(!term.contains(" "))continue;
            for(Line top:lines)for(Line bottom:lines){
                if(top==bottom||top.confidence<72||bottom.confidence<72||bottom.y<=top.y||bottom.y-top.y>.046f||Math.abs(top.x-bottom.x)>.12f)continue;
                if((top.n+" "+bottom.n).equals(term)&&top.y>.045f&&bottom.y<.975f&&top.x>.03f&&top.x<.97f)
                    return new Line(word,(top.x+bottom.x)/2,(top.y+bottom.y)/2,Math.min(top.confidence,bottom.confidence));
            }
        }
        return null;
    }
    static Action a(Line l,String id,boolean solo,boolean start){return l==null?null:new Action(id,l.text,l.x,l.y,solo,start);}
    static Action find(List<Line> lines, String id,boolean s,boolean start,String... terms){return a(exact(lines,terms),id,s,start);}
    public static boolean soloScreen(List<Line> lines) {
        String t=joined(lines);
        return has(t,"solo","einzelspieler","solo kampf","solo kampfe","solo battle","solo battles","cpu kampf","cpu battle","stufen kampfe","stufenkampf","stufenkampfe","step up battle","step up battles","stufenkampf modus","ki kampf")||explicitAI(t);
    }
    static boolean confirmedSoloContext(List<Line> lines){
        String t=joined(lines);
        if(hardMultiplayer(t))return false;
        if(explicitAI(t))return true;
        if(contains(t,"stufen kampfe","stufenkampfe","stufenkampf","step up battle","step up battles","event kampfe","event battle","drop event","solo kampfe","solo battles","cpu kampf","cpu battle","ki kampf"))return true;
        return exact(lines,"solo","einzelspieler")!=null&&contains(t,"schwierigkeit","difficulty","deck","anfanger","beginner","expert","profi","kampfaufgaben","battle tasks","stufe","stage","zufallskampfe","random battles");
    }
    static boolean soloBoard(List<Line> lines){
        String t=joined(lines);
        return !multiplayer(lines)&&contains(t,"dein zug","your turn","zug beenden","zugende","end turn","turn end","angriff","attack","gegnerischer zug","opponent's turn")&&
            exact(lines,"auto aus","auto off","autokampf aus","auto battle off","automatisch aus","auto","auto battle","autokampf","auto an","auto on")!=null;
    }
    static boolean soloRules(List<Line> lines){
        return contains(joined(lines),"kampfregeln","kampf regeln","battle rules","regeln fur den kampf")&&!multiplayer(lines);
    }
    static boolean soloLobby(List<Line> lines,boolean wasSolo){
        String t=joined(lines);
        if(!wasSolo||multiplayer(lines)||blockReason(lines)!=null||contains(t,"niederlage","defeat","kampf ergebnis","battle result","belohnung erhalten","rewards received","dein zug","your turn"))return false;
        if(exact(lines,"sieg","victory","ergebnis","result")!=null)return false;
        if(soloRules(lines)&&exact(lines,"kampf","kampfen","battle","kampf starten","start battle","begin battle")!=null)return true;
        return (soloScreen(lines)||has(t,"deck","kampfaufgaben","battle tasks","schwierigkeit","difficulty"))&&
            exact(lines,"kampf starten","kampf beginnen","start battle","begin battle","kampfen","stufenkampfe","stufen kampfe","step up battles","step up battle","event battles","event kampfe","event kampf","anfanger","beginner","expert","profi","fortgeschritten","intermediate")!=null;
    }
    public static boolean lootScreen(List<Line> lines) {
        String t=joined(lines);
        if(contains(t,"bereits erhalten","already claimed","bereits abgeholt","already completed","alle belohnungen erhalten","all rewards collected","keine belohnung","no reward")) return false;
        return contains(t,"erstabschlussbelohnung","erstabschluss belohnung","belohnung fur den ersten sieg","first time reward","first clear reward","first win reward","noch nicht abgeschlossen","not cleared","unclaimed reward","nicht abgeholte belohnung","ungeholte belohnung","drop belohnung","drop reward","drop event","promo pack","promopack boosterpack","erstmalige belohnung","erste sieg belohnung","first clear","first completion","first time rewards","erste abschliessbelohnung","noch nicht erhalten","unclaimed rewards","kampfaufgabe","battle task","belohnung fur den erstabschluss");
    }
    static boolean packAvailable(List<Line> lines){
        String t=joined(lines);
        if(contains(t,"pack available in","booster verfugbar in","boosterpack verfugbar in","next pack in","nachste boosterpack offnung in")&&!contains(t,"you can open a booster pack","du kannst ein boosterpack offnen","booster ausdauer max","pack stamina max"))return false;
        if(contains(t,"free pack","free booster","booster ausdauer voll","du kannst jetzt ein boosterpack offnen","du kannst jetzt 1 boosterpack offnen","du kannst 1 boosterpack offnen","you can now open a booster pack","du kannst ein boosterpack offnen","you can open a booster pack","du kannst ein booster pack offnen","booster kostenlos offnen","free booster pack","free opening available","kostenlose boosterpack offnung","pack stamina full","pack stamina is full","booster ausdauer max","pack stamina max"))return true;
        // A bare MAX or a 10-pack button says nothing about free stamina.
        for(Line l:lines){if(l.confidence<68)continue;if(contains(l.n,"pack stamina","booster ausdauer")&&
            java.util.regex.Pattern.compile("(?:^|[^0-9])[12]\\s*/\\s*2(?:[^0-9]|$)").matcher(l.text).find())return true;}
        return contains(t,"kostenlos verfugbar")&&contains(t,"boosterpack","booster pack","pack offnen");
    }
    static boolean packMaxOnDetail(List<Line> lines,Set<String> seen){
        if(!seen.contains("pack-menu"))return false;
        Line max=exact(lines,"max"),open=exact(lines,"offnen","open","1 boosterpack offnen","open 1 pack");
        return max!=null&&max.x>.53f&&max.y<.23f&&open!=null&&open.x>.23f&&open.x<.77f&&open.y>.62f&&
            contains(joined(lines),"offering rates","bereitstellungsraten","angebotsraten","wahrscheinlichkeiten","pack details","boosterpack details","boosterpack","booster pack","andere boosterpacks","select other booster packs");
    }
    static boolean shopFreeContext(List<Line> lines){
        String t=joined(lines);
        return contains(t,"daily gifts","tagliche geschenke","tagesgeschenke","geschenk des tages","tagliches geschenk","tagesgeschenk","daily gift")&&
            contains(t,"complimentary item set","gratis item set","kostenloses item set","kostenloses set","gratis geschenk","kostenloses geschenk","no cost","kostenlos","gratis");
    }
    public static boolean wonderContext(List<Line> lines){return contains(joined(lines),"wunderwahl","wunder wahl","wonder pick","wonder stamina","wunder ausdauer");}
    public static int availableWonder(List<Line> lines){
        for(Line l:lines){
            if(l.confidence<65)continue;
            String n=l.n;
            if(contains(n,"wunder ausdauer","wonder stamina")&&contains(n,"vorhanden","aktuell","verfugbar","remaining","available","current")){
                java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?:^| )([0-9]{1,2})(?: |$)").matcher(n);
                if(m.find())return Integer.parseInt(m.group(1));
            }
            if(contains(n,"wunder ausdauer","wonder stamina")){
                java.util.regex.Matcher m=java.util.regex.Pattern.compile("([0-9]{1,2})\\s*/\\s*([0-9]{1,2})").matcher(l.text);
                if(m.find())return Integer.parseInt(m.group(1));
            }
        }
        return -1;
    }
    public static boolean wonderEmpty(List<Line> lines){return availableWonder(lines)==0||contains(joined(lines),"nicht genug wunder ausdauer","zu wenig wunder ausdauer","not enough wonder stamina","insufficient wonder stamina");}
    public static int wonderCostAt(List<Line> lines,float x,float y){
        if(!wonderContext(lines))return 0;
        for(int cost=3;cost>=1;cost--)for(Line l:lines)if(l.confidence>=58&&Math.abs(l.x-x)<.22f&&Math.abs(l.y-y)<.07f&&isCost(l.n,cost))return cost;
        return 0;
    }
    static boolean isCost(String n,int c){
        String k=Integer.toString(c);
        return n.equals(k+" wunderwahl ausdauer")||n.equals(k+" wonder pick stamina")||n.equals(k+" wunderwahl energie")||n.equals(k+" wonder energy")||n.equals(k+" energie")||n.equals(k+" ausdauer")||n.equals(k+" wunder ausdauer")||n.equals(k+" wonder stamina")||n.equals("kosten "+k)||n.equals("cost "+k)||n.equals(k+" stamina");
    }
    public static Action choose(List<Line> lines,int phase,boolean solo,boolean battleStarted,Set<String> visited){
        return choose(lines,phase,solo,battleStarted,visited,false);
    }
    public static Action choose(List<Line> lines,int phase,boolean solo,boolean battleStarted,Set<String> visited,boolean loop){
        if(blockReason(lines)!=null)return null;
        String t=joined(lines);
        // A combined game-mode menu may display multiplayer entries alongside Solo.
        if(multiplayer(lines))return phase==BATTLE&&!visited.contains("solo")?find(lines,"solo",true,false,"solo","einzelspieler","solo kampfe","solo battle","solo battles","cpu kampf","cpu battle"):null;
        if(phase==WONDER&&WonderRoute.missions(lines))return Handoff.exit(lines);
        if(phase==WONDER&&wonderEmpty(lines)&&!visited.contains("pick-card")&&!visited.contains("wonder-active"))return null;
        if(phase==GIFTS&&Handoff.emptyGifts(lines))return Handoff.exit(lines);
        Action a=Flow.follow(lines,phase,solo,battleStarted,visited);
        if(a!=null)return a;
        if(phase==WONDER&&visited.contains("pick-card"))return null;
        if(phase==SHOP_FREE){
            if(visited.contains("shop-free")){
                Action close=find(lines,"reward-close",false,false,"ok","weiter","next","schliessen","close","fertig","done");
                if(close!=null&&contains(t,"erhalten","belohnung","reward","received","items obtained"))return close;
                return null;
            }
            if(shopFreeContext(lines)){
                Action free=find(lines,"shop-free",false,false,"no cost","kostenlos","gratis","claim free","kostenlos abholen","gratis abholen");
                if(free!=null)return free;
            }
            if(contains(t,"shop","laden")){Action daily=find(lines,"shop-gifts",false,false,"daily gifts","tagliche geschenke","tagesgeschenke","daily gift","tagesgeschenk");if(daily!=null&&!visited.contains("shop-gifts"))return daily;}
            if(!visited.contains("shop-menu"))return find(lines,"shop-menu",false,false,"shop","laden");
            return null;
        }
        boolean rewardContext=has(t,"missionen","missions","daily missions","tagliche missionen","geschenke","gifts","gift box","geschenkbox","belohnungen","rewards","postfach","inbox")||contains(t,"mission abgeschlossen","mission complete","belohnung erhalten","reward received","rewards received");
        if(phase==PACK){
            if(visited.contains("pack-open")&&!visited.contains("tear")&&!visited.contains("pack-select")&&contains(t,"wahle ein boosterpack","wahle einen booster","wahle ein pack","choose a booster pack","choose a pack","select a booster pack","select a pack","select the pack you want to open","wahle das boosterpack")&&!contains(t,"andere boosterpacks","select other booster packs")){
                return new Action("pack-select","Aktuellen Booster wählen",.5f,.45f,false,false);
            }
            if(visited.contains("pack-open")&&contains(t,"swipe to open","swipe across","zum offnen wischen","streiche zum offnen","wische zum offnen","wische uber den booster","swipe along the dotted line")&&!visited.contains("tear")){
                // A visual cut line is preferred (Navigation.scan). If the instruction
                // is explicit, this fallback sweeps the pack-top region only.
                return new Action("tear","Booster aufreißen",.12f,.29f,.88f,.29f,false,false);
            }
            boolean free=packAvailable(lines)||packMaxOnDetail(lines,visited)||visited.contains("pack-free-context");

            a=find(lines,"pack-free",false,false,"kostenlos offnen","gratis offnen","kostenloser booster","gratis booster","free pack","open free pack","free booster","kostenlos ziehen","gratis boosterpack offnen","kostenloses boosterpack offnen","open free booster","open free booster pack");if(a!=null)return a;
            if(free){a=find(lines,"pack-open",false,false,"booster offnen","boosterpack offnen","1 boosterpack offnen","1 booster offnen","1 pack offnen","1 boosterpack ziehen","open a pack","open 1 pack","pack offnen","offnen","open","open pack","open booster pack","1 boosterpack","open 1 booster pack","1 pack","open a booster pack","open one pack","boosterpack ziehen","1 pack ziehen");if(a!=null)return a;}
            if(visited.contains("pack-open")&&contains(t,"karten erhalten","neue karten","cards obtained","new cards")){
                a=find(lines,"pack-result",false,false,"weiter","next","schliessen","close","ok");if(a!=null)return a;
            }
            if(!visited.contains("pack-menu")){
                Action menu=find(lines,"pack-menu",false,false,"booster","boosterpacks","booster packs","pack","boosterpack","pack opening","packs");
                if(menu!=null)return menu;
                // OCR text is on the pack art itself. Known home context is required.
                if(SafetyGate.homeEvidence(lines))return find(lines,"pack-menu",false,false,"duale fusion","dual fusion","legend of the silver ocean","legende der silbernen ozeane","legende des silbernen ozeans","mega aufstieg","mega rising");
            }
            return null;
        }
        if(phase==WONDER){
            if(WonderRoute.canPick(lines,visited)&&WonderRoute.prompt(lines))
                return find(lines,"pick-card",false,false,"karte 1","card 1");
            if(wonderEmpty(lines))return null;
            if(visited.contains("wonder-active"))return null;
            if(wonderContext(lines)){
                int available=availableWonder(lines);
                for(int cost=3;cost>=1;cost--){
                    if(available>=0&&cost>available)continue;
                    for(Line l:lines)if(l.confidence>=74&&isCost(l.n,cost)&&l.x>=.025&&l.x<=.975&&l.y>=.045&&l.y<=.975){
                        // Only an explicit stamina cost, not a random number. Refill and Gold are blocked above.
                        return a(l,"wonder-cost-"+cost,false,false);
                    }
                }
                a=find(lines,"wonder-free",false,false,"kostenlose wunderwahl","gratis wunderwahl","free wonder pick");if(a!=null)return a;
                
                if(contains(t,"karte erhalten","card obtained","wunderwahl abgeschlossen","wonder pick complete")){
                    a=find(lines,"wonder-result",false,false,"weiter","next","schliessen","close","ok");if(a!=null)return a;
                }
            }
            if(!visited.contains("wonder-menu")&&!visited.contains("wonder-active")){
                Action menu=find(lines,"wonder-menu",false,false,"wunderwahl","wunder wahl","wonder pick");
                if(menu!=null&&menu.y>.22f)return menu;
            }
            return null;
        }
        if(phase==REWARD||phase==MISSIONS||phase==GIFTS){
            if(phase==MISSIONS&&contains(t,"no claimable items","keine abholbaren geschenke"))return find(lines,"return",false,false,"zuruck","back","schliessen","close");
            a=find(lines,"free",false,false,"kostenlos abholen","gratis abholen","kostenlos erhalten","gratis erhalten","kostenlos offnen","gratis offnen","claim free","claim free gift","get free","open free pack","free pack","kostenloses geschenk","free gift","kostenloser booster","gratis booster","free booster","kostenlos einfordern","gratis einfordern");
            if(a!=null)return a;
            a=find(lines,"free-labelled",false,false,"kostenlos","gratis","free");
            if(a!=null&&rewardContext)return a;
            a=find(lines,"claim-all",false,false,"alle abschliessen","complete all","alle abschliessen und abholen","alle abholen","alle erhalten","alles abholen","alles erhalten","claim all","receive all","collect all","accept all","alle annehmen","alle einfordern","alles einsammeln","alle belohnungen abholen","alle belohnungen erhalten","claim all rewards","collect all rewards","alle missionen abschliessen");
            if(a!=null&&rewardContext)return a;
            a=find(lines,"claim",false,false,"abholen","erhalten","claim","collect","receive","belohnung abholen","claim reward","receive reward","einfordern","annehmen","einsammeln","belohnungen abholen","belohnung erhalten","geschenk abholen","receive gift");
            if(a!=null&&rewardContext)return a;
            if(contains(t,"belohnung erhalten","belohnungen erhalten","rewards received","reward received","mission abgeschlossen","mission complete")){
                a=find(lines,"reward-close",false,false,"ok","schliessen","close","weiter","next");if(a!=null)return a;
            }
            if(phase!=GIFTS&&!visited.contains("missions")){
                a=find(lines,"missions",false,false,"missionen","missions","daily missions","tagliche missionen"); if(a!=null)return a;
            }
            if(phase!=MISSIONS&&!visited.contains("gifts")){
                a=find(lines,"gifts",false,false,"geschenke","geschenkbox","gifts","gift box","postfach","inbox");if(a!=null)return a;
            }
            if(rewardContext&&!visited.contains("return")){
                a=find(lines,"return",false,false,"zuruck","back","schliessen","close","home","startseite");if(a!=null)return a;
            }
        } else {
            // Built-in auto battle is allowed only after entering a recognized solo area.
            if(solo&&battleStarted) {
                if(contains(t,"sieg","victory","niederlage","defeat","kampf beendet","battle complete","belohnung erhalten","rewards received","result","ergebnis")){
                    a=find(lines,"result",true,false,"belohnung abholen","claim reward","ok","weiter","next","schliessen","close","zuruck","back");if(a!=null)return a;
                }
                if(contains(t,"zug beenden","turn end","end turn","angriff","attack","runde","turn","dein zug","your turn")){
                    a=find(lines,"auto",true,false,"auto","automatisch","auto kampf","auto battle","autokampf","autoplay","auto aus","auto off","autokampf aus","auto battle off","automatisch aus");if(a!=null&&!visited.contains("auto"))return a;
                }
            }
            if(!solo&&!confirmedSoloContext(lines)&&!visited.contains("solo")) {
                a=find(lines,"solo",true,false,"solo","einzelspieler","solo kampfe","solo kampf","solo battle","solo battles","cpu kampf","cpu battle");if(a!=null)return a;
            }
            boolean insideSolo=solo||confirmedSoloContext(lines);
            if(insideSolo&&!battleStarted){
                // Solo loop repeats a recognized CPU stage even when first-clear
                // rewards are exhausted, but never guesses from a generic Start.
                boolean playable=lootScreen(lines)||(insideSolo&&soloRules(lines))||(loop&&solo&&soloLobby(lines,true));
                if(playable&&!visited.contains("auto")&&exact(lines,"kampf","kampfen","battle","kampf starten","kampf beginnen","start battle","begin battle")!=null){
                    a=find(lines,"auto",true,false,"auto aus","auto off","autokampf aus","automatisch aus");if(a!=null)return a;
                }
                // Do not guess that a stage or a repeated battle still pays rewards.
                if(playable) {
                    a=lootScreen(lines)?find(lines,"battle-start",true,true,"kampf starten","kampf beginnen","kampfen","start battle","battle","begin battle","start","spielen","play"):
                        find(lines,"battle-start",true,true,"kampf starten","kampf beginnen","start battle","begin battle","kampfen","battle","kampf");if(a!=null)return a;
                }
                // Headers and category names often have identical text.
                List<Line> controls=new ArrayList<>();
                for(Line line:lines)if(line.y>=.18f&&line.y<.94f)controls.add(line);
                if(!visited.contains("loot-stage")&&(confirmedSoloContext(lines)||visited.contains("event-menu")||lootScreen(lines))){
                    a=find(controls,"loot-stage",true,false,"anfanger","beginner","fortgeschritten","intermediate","advanced","expert","profi","experte","stufe 1","stage 1");
                    if(a!=null)return a;
                }
                if(!visited.contains("event-menu")&&!visited.contains("loot-stage")){
                    a=find(controls,"event-menu",true,false,"event kampfe","event kampf","drop event","event battle","event battles","stufen kampfe","stufenkampfe","step up battle","step up battles","challenge battles","challenge kampfe","herausforderung","herausforderungen","zufallskampfe","zufallskampf","random battles","random battle");if(a!=null)return a;
                }
            }
            if(!insideSolo&&!visited.contains("battle-menu")) {
                a=find(lines,"battle-menu",false,false,"kampf","kampfe","battle","battles");if(a!=null)return a;
            }
        }
        return null;
    }
}
