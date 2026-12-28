package firefly.ui;

import java.awt.Graphics2D;
import java.awt.Color;
import firefly.sound.Chimes.Cue;
import firefly.ui.ForestPanel.Dialog;
import static firefly.ui.Ink.*;

/** 拖动时即时试听，松开时只写一次档案。设置页从暂停层进入时仍返回暂停层。 */
final class Preferences {
    private static final int LEFT=598, LENGTH=296;
    private final ForestPanel app;
    private Dialog parent;
    private int dragging=-1;

    Preferences(ForestPanel owner) { app=owner; }

    void open() {
        parent=app.dialog;
        app.dialog=Dialog.SETTINGS;
        app.controls.reset();
    }

    void close() {
        release();
        app.dialog=parent;
        app.controls.reset();
        app.writeBook();
    }

    void drag() {
        if (dragging<0 || app.dialog!=Dialog.SETTINGS) return;
        int position=Math.max(0,Math.min(LENGTH,app.controls.x-LEFT));
        app.adjustVolume(dragging==0,Math.round(position*100f/LENGTH));
        app.repaint();
    }

    void release() {
        if(dragging<0) return;
        if(dragging==1) app.cue(Cue.BUILD);
        dragging=-1;
        app.writeBook();
    }

    void draw(Graphics2D g) {
        Controls ui=app.controls;
        ui.shade(g,788,600);
        mid(g,"游戏设置",680,162,32,LIGHT);
        star(g,574,162,9,4,GOLD);
        star(g,786,162,9,4,GOLD);
        slider(g,241,true);
        slider(g,315,false);
        line(g,338,367,1022,367,1.5f,EDGE);
        label(g,"新敌提示",342,404,21,LIGHT);
        left(g,"首次遇见时显示战术卡，收集进度始终保留。",342,437,17,MUTE);
        ui.button(g,894,397,120,45,app.book.tips()?"已开启":"已关闭",app.book.tips(),() -> {
            app.book.tips(!app.book.tips());
            if(!app.book.tips()) app.lessons.dismissAll();
            app.writeBook();
            app.cue(Cue.CLICK);
        });
        label(g,"新手引导",342,497,21,LIGHT);
        left(g,"开局跟随提示侦察、选塔与布阵，可随时跳过。",342,530,17,MUTE);
        boolean teaching=!app.book.tutorialDone();
        ui.button(g,894,490,120,45,teaching?"已开启":"已关闭",teaching,() -> {
            app.book.tutorialDone(teaching);
            app.writeBook();
            app.cue(Cue.CLICK);
        });
        mid(g,"调整后自动保存     ·     Esc 返回",680,591,16,MUTE);
        ui.button(g,524,621,312,51,"完成",true,this::close);
    }

    private void slider(Graphics2D g,int y,boolean music) {
        Controls ui=app.controls;
        boolean active=music ? app.musicEnabled : app.book.sound();
        int value=music?app.book.musicVolume():app.book.soundVolume();
        int x=LEFT+Math.round(value*LENGTH/100f);
        boolean hot=ui.over(LEFT-12,y-22,LENGTH+24,44);
        Color color=active?(music?GOLD:MINT):MUTE;
        label(g,music?"背景音乐":"动作音效",342,y,21,LIGHT);
        ui.button(g,470,y-19,87,38,active?"静音":"开启",false,
                music ? app::toggleMusic : app::toggleSound);
        box(g,LEFT,y-5,LENGTH,10,5,SKY,EDGE);
        if(x>LEFT) box(g,LEFT,y-5,x-LEFT,10,5,color,null);
        if(hot) glow(g,x,y,26,alpha(color,112));
        disk(g,x,y,11,DEEP);
        disk(g,x,y,8,color);
        right(g,value+"%",1006,y,20,color);
        ui.add(LEFT-12,y-22,LENGTH+24,44,() -> { dragging=music?0:1; drag(); });
    }
}
