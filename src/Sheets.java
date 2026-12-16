package games.tandrift.puzzle;

import android.app.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.Html;
import android.view.*;
import android.widget.*;
import java.time.LocalDate;
import java.io.*;
import java.util.*;

final class Sheets {
    final Main host;
    final Art art;
    final Journal j;
    Dialog dialog;
    LinearLayout body;
    Sheets(Main host){this.host=host;art=host.field.art;j=host.j;}
    int dp(float x){return Math.round(x*host.field.scale);}
    void dismiss(){if(dialog!=null){dialog.dismiss();dialog=null;}}
    GradientDrawable round(int fill,float radius){
        GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));return d;
    }
    void open(String title){
        dismiss();
        dialog=new Dialog(host,android.R.style.Theme_Material_Dialog_NoActionBar);
        dialog.setTitle(title);
        LinearLayout outer=new LinearLayout(host);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(dp(18),dp(15),dp(18),dp(18));outer.setBackground(round(art.bg,26));
        LinearLayout bar=new LinearLayout(host);bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading=text(title,23,art.ink,true);heading.setPadding(dp(5),0,0,0);
        bar.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        Button close=button("×");close.setContentDescription("Close");close.setTextSize(25);
        close.setGravity(Gravity.CENTER);close.setPadding(0,0,0,0);
        close.setOnClickListener(v->dismiss());bar.addView(close,dp(48),dp(48));outer.addView(bar);
        ScrollView scroll=new ScrollView(host);
        body=new LinearLayout(host);body.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(body);outer.addView(scroll,new LinearLayout.LayoutParams(-1,-2,1));
        dialog.setContentView(outer);
        Window window=dialog.getWindow();window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setDimAmount(.56f);window.setGravity(Gravity.CENTER);window.setWindowAnimations(0);
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();resize();
    }
    void resize(){
        if(dialog!=null){
            int w=host.getResources().getDisplayMetrics().widthPixels;
            dialog.getWindow().setLayout(Math.min(dp(422),w-dp(28)),WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }
    TextView text(CharSequence s,int size,int color,boolean bold){
        TextView t=new TextView(host);t.setText(s);t.setTextColor(color);t.setTextSize(size);
        t.setTypeface(bold?art.medium:art.normal);t.setLineSpacing(0,1.09f);return t;
    }
    void para(CharSequence s){
        TextView v=text(s,15,art.muted,false);
        v.setPadding(dp(6),dp(13),dp(6),dp(9));body.addView(v);
    }
    Button button(String name){
        Button b=new Button(host);b.setAllCaps(false);b.setText(name);b.setTextColor(art.ink);b.setTextSize(16);
        b.setTypeface(art.medium);b.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        b.setMinHeight(dp(50));b.setMinWidth(0);b.setPadding(dp(16),dp(11),dp(16),dp(11));
        b.setSoundEffectsEnabled(false);b.setStateListAnimator(null);
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(Art.alpha(art.sea,65)),round(art.button,15),null));
        return b;
    }
    Button row(String label,Runnable action){
        Button b=button(label);b.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);body.addView(b,lp);
        return b;
    }
    void modes(){
        open("Game mode");
        String[] details={"Learn and progress","4 × 4  –  5 × 5","5 × 5  –  6 × 6","7 × 7  –  8 × 8"};
        if(j.replay!=null)row("Return to "+Generator.MODES[j.mode],host::next);
        for(int i=0;i<4;i++){
            final int m=i;
            Button b=row(Generator.MODES[i]+"   ·   "+j.runs[i].number+"\n"+details[i],()->{j.select(m,Main.today());host.change();});
            if(j.mode==i&&j.replay==null)b.setTextColor(art.sea);
            if(i==0)row("Choose level or restart Journey",this::journeyLevels);
        }
        row("Daily   ·   "+LocalDate.now(),()->{j.select(4,Main.today());host.change();});
        row("History & statistics",()->history(0));
        para("Each path saves your place. Switch whenever you like.");
    }
    void journeyLevels(){
        open("Journey levels");
        para("Each level always has the same board. Jump to any number and come back to your unfinished puzzles anytime.");
        EditText input=new EditText(host);
        input.setSingleLine(true);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);
        input.setTextColor(art.ink);input.setTextSize(20);
        input.setContentDescription("Journey level number");
        input.setText(String.valueOf(j.runs[0].number));input.setSelectAllOnFocus(true);
        input.setPadding(dp(16),dp(12),dp(16),dp(12));input.setBackground(round(art.tile,12));
        input.setMinHeight(dp(50));body.addView(input);
        Runnable go=()->{
            try{
                int number=Integer.parseInt(input.getText().toString());
                if(number<1||number>=Integer.MAX_VALUE)throw new NumberFormatException();
                j.journey(number);host.change();
            }catch(NumberFormatException e){input.setError("Enter a level from 1 to 2147483646");}
        };
        input.setOnEditorActionListener((v,action,event)->{go.run();return true;});
        row("Play level",go).setTextColor(art.sea);
        row("Restart Journey",()->{
            open("Restart Journey?");
            para("Return to level 1 and clear unfinished Journey moves. Keep all your stars, best scores and other game modes.");
            row("Restart at level 1",()->{j.restartJourney();host.change();}).setTextColor(art.sun);
            row("Cancel",this::journeyLevels);
        });
        if(!j.paused.isEmpty()){
            para("Continue a level");
            for(int number:j.paused.keySet())row("Level "+number+"   ·   "+j.paused.get(number).length()+" moves",()->{
                j.journey(number);host.change();
            });
        }
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
    }
    void toggle(String name,boolean enabled,Runnable change){
        Switch b=new Switch(host);
        b.setText(name);b.setTextColor(art.ink);b.setTextSize(16);b.setTypeface(art.medium);
        b.setBackground(round(art.button,15));b.setPadding(dp(16),dp(10),dp(15),dp(10));
        b.setMinHeight(dp(50));b.setChecked(enabled);b.setSoundEffectsEnabled(false);
        int[][] states={{android.R.attr.state_checked},{}};
        b.setThumbTintList(new android.content.res.ColorStateList(states,new int[]{art.sea,art.muted}));
        b.setTrackTintList(new android.content.res.ColorStateList(states,new int[]{Art.alpha(art.sea,95),art.dot}));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);body.addView(b,lp);
        b.setOnCheckedChangeListener((v,checked)->{
            change.run();host.storage.save(j);
            if(name.equals("Light theme")){host.field.update(true);host.bars();settings();}
        });
    }
    void settings(){
        open("Settings");
        row("History & statistics",()->history(0));
        row("How to play",this::help);
        row("Journey levels & restart",this::journeyLevels);
        toggle("Light theme",j.light,()->j.light=!j.light);
        toggle("Sound",j.sound,()->j.sound=!j.sound);
        toggle("Haptics",j.haptics,()->j.haptics=!j.haptics);
        toggle("Reduce motion",j.quiet,()->j.quiet=!j.quiet);
        row("Privacy policy",this::privacy);
        para("Tandrift   ·   1.0.2");
    }
    void help(){
        open("How to play");
        para("Swipe across the board or tap an arrow. The circle moves one tile in that direction. The diamond moves the opposite way.");
        para("Edges and striped tiles stop each shape separately. The shapes can pass through each other. Bring both to their matching outlines at the same time.");
        para("Optimal is the fewest moves from the start. Earn three stars by matching it, two for a close finish and one for any solution. Hints show a shortest route from where you are.");
        para("Use Mode to switch difficulty, pick a Journey level or restart Journey. In Gentle, Focus and Expert, Random skips to a new puzzle at the same difficulty. Daily opens today’s puzzle. Tap Back to return.");
        row("Settings",this::settings);
    }
    void privacy(){
        open("Privacy policy");
        try(BufferedReader r=new BufferedReader(new InputStreamReader(host.getAssets().open("privacy.html"),"UTF-8"))){
            StringBuilder html=new StringBuilder();String line;
            while((line=r.readLine())!=null)if(line.startsWith("<p>"))html.append(line);
            para(Html.fromHtml(html.toString(),Html.FROM_HTML_MODE_LEGACY));
        }catch(IOException e){para("Tandrift is offline. No data is collected or shared.");}
        row("Settings",this::settings);
    }
    void history(int page){
        open("Your puzzles");
        int perfect=0,daily=0,total=0;
        for(Map.Entry<Long,Journal.Result> e:j.best.entrySet()){
            if(e.getValue().stars()==3)perfect++;
            if(e.getKey()>>>32==4)daily++;
            total+=e.getValue().stars();
        }
        para(j.best.size()+" solved    ·    "+perfect+" perfect    ·    "+daily+" daily\n"+total+" stars earned");
        if(j.best.isEmpty())para("Solved puzzles will appear here for replay.");
        else para("Tap a puzzle to replay it. Your best result stays saved.");
        ArrayList<Long> ids=new ArrayList<>(j.best.keySet());
        if(page>0)row("Newer",()->history(page-1));
        for(int i=ids.size()-1-12*page;i>=Math.max(0,ids.size()-12*(page+1));i--){
            long id=ids.get(i);int mode=(int)(id>>>32),n=(int)id;
            String title=Generator.MODES[mode]+" "+(mode==4?LocalDate.ofEpochDay(n):n);
            Journal.Result best=j.best.get(id);
            Button b=row(title+"    "+"★★★".substring(0,best.stars())+"\n"+best.moves+" moves   ·   "+best.optimal+" optimal",()->{j.revisit(id);host.change();});
            b.setContentDescription("Replay "+title+", "+best.stars()+" stars, "+best.moves+" moves");
        }
        if(ids.size()>(page+1)*12)row("Older",()->history(page+1));
        row("Choose puzzles",this::modes);
    }
}
