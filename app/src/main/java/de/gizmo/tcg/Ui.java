package de.gizmo.tcg;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

final class Ui {
    static final int BG=0xff101719, PANEL=0xff203033, TEAL=0xff9be7db, WHITE=0xfff0f7f5, MUTED=0xffb8cdca, WARN=0xffe7b86c;
    static int dp(Context c,float d){return Math.round(d*c.getResources().getDisplayMetrics().density);}
    static GradientDrawable bg(int color,int radius,Context c){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));return d;}
    static TextView text(Context c,String words,int size,int color,boolean bold){
        TextView t=new TextView(c);t.setText(words);t.setTextColor(color);t.setTextSize(size);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    static Button button(Context c,String name,boolean primary){
        Button b=new Button(c);b.setText(name);b.setTextSize(15);b.setTextColor(primary?BG:WHITE);b.setAllCaps(false);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        b.setBackground(bg(primary?TEAL:PANEL,13,c));b.setPadding(dp(c,15),dp(c,12),dp(c,15),dp(c,12));b.setMinHeight(dp(c,48));return b;
    }
    static LinearLayout col(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);return l;}
    static void put(LinearLayout l,View v,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(l.getContext(),top);l.addView(v,p);}
}
