package com.polymorphicstudios.teleprompter;

/** UI colours are independent from the reading-stage theme. */
final class AppPalette {
    static final int SYSTEM=0,DARK=1,LIGHT=2;
    static final String[] MODES={"Follow system","Dark","Light"};
    final int bg,panel,line,outline,ink,muted,accent,onAccent,selected,disabled,disabledInk,warning,danger,onDanger;
    final boolean light;
    AppPalette(boolean light){
        this.light=light;
        bg=light?0xfff5f6fa:0xff101318;panel=light?0xffffffff:0xff1c222c;
        line=light?0xffd9dde7:0xff343e4c;outline=light?0xff788292:0xff657487;
        ink=light?0xff191d28:0xfff4f5f9;muted=light?0xff535e70:0xffa9b3c3;
        accent=light?0xff4449a8:0xff878df5;onAccent=light?0xffffffff:0xff101318;
        selected=light?0xffe8e9ff:0xff292e4b;disabled=light?0xffe3e6ed:0xff2b303a;
        disabledInk=light?0xff566174:0xff9ca6b5;
        warning=light?0xff8c5200:0xfff4bd68;danger=light?0xffb12635:0xffff747c;
        onDanger=light?0xffffffff:0xff101318;
    }
    static boolean isLight(int preference,boolean systemNight){return preference==LIGHT||preference!=DARK&&!systemNight;}
    static double luminance(int c){double[] k={.2126,.7152,.0722};double n=0;for(int i=0;i<3;i++){double x=((c>>(16-i*8))&255)/255.0;n+=k[i]*(x<=.04045?x/12.92:Math.pow((x+.055)/1.055,2.4));}return n;}
    static double contrast(int a,int b){double x=luminance(a),y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
}
