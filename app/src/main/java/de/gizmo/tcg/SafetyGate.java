package de.gizmo.tcg;
import java.util.*;import java.util.regex.*;
/** Evidence-based cost gate. A stray OCR currency-shaped mark isn't a price. */
final class SafetyGate{
 static final Pattern MONEY=Pattern.compile("(?iu)(?:[€$£]\\s*\\d{1,5}(?:[.,]\\d{1,2})?|\\d{1,5}(?:[.,]\\d{1,2})?\\s*(?:[€$£]|\\b(?:eur|usd|gbp)\\b))");
 static boolean homeEvidence(List<Policy.Line> lines){
  String t=Policy.joined(lines);
  return Policy.has(t,"wunderwahl","wonder pick")&&Policy.has(t,"shop","laden")&&Policy.has(t,"missionen","missions")&&
      (Policy.has(t,"lv","level","game view")||Policy.contains(t,"duale fusion","dual fusion","boosterpack","booster pack","abo"));
 }
 static boolean paymentContext(List<Policy.Line> lines){
  String t=Policy.joined(lines);
  return Policy.contains(t,"zahlungsmethode","payment method","purchase confirmation","kauf bestatigen","shop angebot","buy now","jetzt kaufen","kaufen fur","purchase for","mit pokegold","use poke gold","premium pass kaufen","zahlungspflichtig","kostenpflichtig","wartezeit verkurzen","wait time");
 }
 static Policy.Line priceLine(List<Policy.Line> lines){
  boolean ctx=paymentContext(lines);
  for(Policy.Line l:lines){
   if(MONEY.matcher(l.text).find()&&(l.confidence>=55||ctx&&l.confidence>=30))return l;
   if(ctx&&l.confidence>=35&&l.text.matches(".*[€$£].*"))return l;
  }return null;
 }
 static String priceBlock(List<Policy.Line> lines){
  Policy.Line p=priceLine(lines);if(p==null)return null;
  if(homeEvidence(lines)&&!paymentContext(lines))return null;
  return "Preis erkannt";
 }
 static String actionBlock(Policy.Action a,List<Policy.Line> lines){
  if(a==null)return null;
  Policy.Line money=priceLine(lines);
  // A verified home page may contain unrelated prices or OCR artifacts. Only navigation,
  // not claiming/spending/confirming, can proceed when a plausible amount is displayed.
  if(money!=null&&(!LoopControl.isNavigation(a.id)||!homeEvidence(lines)||paymentContext(lines)))return "Möglicher Preis am Ziel";
  String t=Policy.normalize(a.label);
  if(Policy.has(t,"kaufen","buy","purchase","zahlung","bezahlen","pay","pokegold","gold einsetzen","sanduhren einsetzen","refill"))return "Kaufziel blockiert";
  return null;
 }
 static boolean strongSafeTarget(Policy.Action a,List<Policy.Line> lines,boolean fastVisual){
  boolean nav=LoopControl.isNavigation(a.id);
  String t=Policy.joined(lines);
  boolean claim=(a.id.equals("claim")||a.id.equals("claim-all"))&&Policy.has(t,"missionen","missions","gifts","geschenke","gift box")&&
      Policy.contains(Policy.normalize(a.label),"annehmen","alle abschliessen","alle abholen","abholen","claim all","receive all","claim reward");
  if(!nav&&!claim)return false;
  if(nav&&fastVisual)return true;
  String label=Policy.normalize(a.label);for(Policy.Line l:lines)if(l.confidence>=80&&l.n.equals(label)&&Math.abs(l.x-a.x)<.035f&&Math.abs(l.y-a.y)<.022f)return true;
  return false;
 }
 static String describe(List<Policy.Line> lines){
  Policy.Line p=priceLine(lines);if(p==null)return "";
  String content=p.text.replace('\n',' ').replace('\r',' ');if(content.length()>60)content=content.substring(0,60);
  return " Preis-OCR: ["+content+"] "+Math.round(p.confidence)+"% bei "+Math.round(p.x*100)+","+Math.round(p.y*100);
 }
}
