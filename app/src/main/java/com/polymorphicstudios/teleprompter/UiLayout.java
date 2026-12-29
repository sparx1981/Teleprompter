package com.polymorphicstudios.teleprompter;

/** Window-size rules; deliberately independent of physical device names and orientation. */
final class UiLayout {
    static final int TOUCH=48, GAP=8, SECTION=16;
    static int margin(int width){return width>=840?24:width>=360?16:12;}
    static int columns(int width){return width>=1080?3:width>=680?2:1;}
    static boolean compactActions(int width,float fontScale){return width<350||width/fontScale<335;}
    static int columns(int width,float fontScale){return columns((int)(width/Math.max(1f,fontScale)));}
    static boolean wideToolbar(int width){return width>=720;}
    static boolean readerSide(int width,int height){return width>=840||(width>=480&&height<560);}
    static int readerPanel(int width){return Math.max(208,Math.min(332,(int)(width*.39f)));}
    static boolean previewSide(int width,int height){return width>=700||(width>=500&&height<520);}
    static int previewHeight(int height){return Math.max(112,Math.min(212,(int)(height*.28f)));}
    static int contentMargin(int width,int max){return Math.max(margin(width),(width-max)/2);}
    private UiLayout(){}
}
