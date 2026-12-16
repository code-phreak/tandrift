package games.tandrift.puzzle;

import android.app.Activity;
import android.os.*;
import android.view.*;
import android.media.*;
import android.content.res.*;
import java.io.*;
import java.time.LocalDate;

public final class Main extends Activity {
    Journal j;
    Storage storage;
    Playfield field;
    Sheets sheets;
    SoundPool audio;
    final int[] sounds=new int[3];
    static int today(){return (int)LocalDate.now().toEpochDay();}
    public void onCreate(Bundle state){
        super.onCreate(state);
        storage=new Storage(getFilesDir());j=storage.load();
        field=new Playfield(this);sheets=new Sheets(this);
        setContentView(field);
        bars();
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        audio=new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        int i=0;
        for(String file:new String[]{"move","stop","solve"}){
            try(AssetFileDescriptor fd=getAssets().openFd(file+".wav")){sounds[i++]=audio.load(fd,1);}
            catch(IOException ignored){}
        }
    }
    void bars(){
        int flags=j.light?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0;
        getWindow().getDecorView().setSystemUiVisibility(flags);
        getWindow().setStatusBarColor(field.art.top);
        getWindow().setNavigationBarColor(field.art.bg);
    }
    boolean animations(){return !j.quiet&&android.animation.ValueAnimator.areAnimatorsEnabled();}
    void feedback(int type){
        if(j.sound)audio.play(sounds[type],1,1,1,0,1);
        if(j.haptics)field.performHapticFeedback(type==2?HapticFeedbackConstants.LONG_PRESS:HapticFeedbackConstants.KEYBOARD_TAP);
    }
    void move(int d){
        Session s=j.active();if(s.won())return;
        int old=s.current();
        boolean moved=s.move(d);
        feedback(!moved?1:s.won()?2:0);
        if(moved){j.record();storage.save(j);}
        field.transition(old,d);
    }
    void revert(boolean restart){
        Session s=j.active();if(s.moves()==0)return;
        int old=s.current();
        if(restart)s.restart();else s.undo();
        storage.save(j);
        if(restart)field.update(true);else field.transition(old,-1);
    }
    void change(){
        sheets.dismiss();storage.save(j);field.update(true);bars();
    }
    void next(){j.next();change();}
    void shuffle(){
        if(j.shuffle(java.util.concurrent.ThreadLocalRandom.current().nextInt(1,1000))){
            change();
            field.announceForAccessibility(field.modeName()+" "+field.title()+". "+field.positions());
        }
    }
    void daily(){
        if(j.mode==4&&j.replay==null&&j.active().number==today())j.select(j.previous,today());
        else j.select(4,today());
        change();
    }
    void modes(){sheets.modes();}
    void menu(){sheets.settings();}
    public boolean onKeyDown(int key,KeyEvent e){
        switch(key){
            case KeyEvent.KEYCODE_A:case KeyEvent.KEYCODE_DPAD_LEFT:move(0);break;
            case KeyEvent.KEYCODE_W:case KeyEvent.KEYCODE_DPAD_UP:move(1);break;
            case KeyEvent.KEYCODE_D:case KeyEvent.KEYCODE_DPAD_RIGHT:move(2);break;
            case KeyEvent.KEYCODE_S:case KeyEvent.KEYCODE_DPAD_DOWN:move(3);break;
            case KeyEvent.KEYCODE_Z:revert(false);break;
            case KeyEvent.KEYCODE_H:if(!j.active().won())field.showHint();break;
            default:return super.onKeyDown(key,e);
        }
        return true;
    }
    public void onConfigurationChanged(Configuration configuration){
        super.onConfigurationChanged(configuration);
        field.requestApplyInsets();field.requestLayout();field.invalidate();
        sheets.resize();bars();
    }
    protected void onPause(){super.onPause();storage.flush();audio.autoPause();}
    protected void onDestroy(){sheets.dismiss();audio.release();super.onDestroy();}
}
