package com.polymorphicstudios.teleprompter;

import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;

public class FloatingPrompt extends Service {
    WindowManager wm; LinearLayout panel; PromptView view; WindowManager.LayoutParams params;
    int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    @Override public IBinder onBind(Intent i){return null;}
    @Override public int onStartCommand(Intent i,int f,int id){
        if(i==null||!android.provider.Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}
        if("close".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
        try{
            NotificationManager nm=getSystemService(NotificationManager.class);
            if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel("floating","Floating teleprompter",NotificationManager.IMPORTANCE_LOW));
            PendingIntent close=PendingIntent.getService(this,1,new Intent(this,FloatingPrompt.class).setAction("close"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            Notification.Builder nb=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"floating"):new Notification.Builder(this);
            startForeground(7,nb.setSmallIcon(R.drawable.ic_launcher).setContentTitle("Teleprompter overlay").setContentText("Tap Close to stop the floating prompt").setOngoing(true).addAction(android.R.drawable.ic_menu_close_clear_cancel,"Close",close).build());
            if(panel!=null)remove();
            Script s=RichText.presentation(Script.from(new JSONObject(i.getStringExtra("script"))).liveCopy(),true);s.showSpeakerPhotos=false;s.voice=false;s.speechMode=0;s.size=Math.min(s.size,32);s.width=100;s.focus=28;
            wm=(WindowManager)getSystemService(WINDOW_SERVICE);panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable g=new GradientDrawable();g.setColor(0xdd101319);g.setCornerRadius(dp(12));panel.setBackground(g);
            LinearLayout bar=new LinearLayout(this);TextView drag=label("↕ Drag",13);drag.setContentDescription("Drag floating teleprompter");bar.addView(drag,new LinearLayout.LayoutParams(0,dp(48),1));
            TextView play=label("Play",13);bar.addView(play,new LinearLayout.LayoutParams(dp(60),dp(48)));play.setOnClickListener(v->view.toggle());
            TextView minus=label("−",19);bar.addView(minus,new LinearLayout.LayoutParams(dp(48),dp(48)));minus.setOnClickListener(v->{s.wpm=Script.clamp(s.wpm-10,40,300);Toast.makeText(this,s.wpm+" WPM",Toast.LENGTH_SHORT).show();});
            TextView plus=label("+",19);bar.addView(plus,new LinearLayout.LayoutParams(dp(48),dp(48)));plus.setOnClickListener(v->{s.wpm=Script.clamp(s.wpm+10,40,300);Toast.makeText(this,s.wpm+" WPM",Toast.LENGTH_SHORT).show();});
            minus.setContentDescription("Decrease pace");plus.setContentDescription("Increase pace");TextView closeButton=label("×",22);closeButton.setContentDescription("Close floating teleprompter");bar.addView(closeButton,new LinearLayout.LayoutParams(dp(48),dp(48)));closeButton.setOnClickListener(v->stopSelf());
            panel.addView(bar);view=new PromptView(this,s);view.transparent=true;view.changed=()->play.setText(view.playing?"Pause":"Play");panel.addView(view,new LinearLayout.LayoutParams(-1,0,1));
            TextView resize=label("Drag to resize",12);panel.addView(resize,new LinearLayout.LayoutParams(-1,dp(48)));
            int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
            android.util.DisplayMetrics m=getResources().getDisplayMetrics();
            params=new WindowManager.LayoutParams(Math.min(m.widthPixels-dp(20),dp(440)),Math.min(m.heightPixels/2,dp(300)),type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,PixelFormat.TRANSLUCENT);
            params.gravity=Gravity.TOP|Gravity.LEFT;params.x=dp(10);params.y=dp(80);
            drag.setOnTouchListener(new View.OnTouchListener(){float x,y;int ox,oy;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){x=e.getRawX();y=e.getRawY();ox=params.x;oy=params.y;return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){params.x=Math.max(0,ox+(int)(e.getRawX()-x));params.y=Math.max(0,oy+(int)(e.getRawY()-y));clamp();wm.updateViewLayout(panel,params);return true;}return true;}});
            resize.setOnTouchListener(new View.OnTouchListener(){float x,y;int ow,oh;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){x=e.getRawX();y=e.getRawY();ow=params.width;oh=params.height;return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){params.width=Math.max(dp(288),Math.min(m.widthPixels,ow+(int)(e.getRawX()-x)));params.height=Math.max(dp(180),Math.min(m.heightPixels,oh+(int)(e.getRawY()-y)));clamp();wm.updateViewLayout(panel,params);return true;}return true;}});
            clamp();wm.addView(panel,params);
        }catch(Exception e){Toast.makeText(this,"Unable to start floating prompt",Toast.LENGTH_LONG).show();stopSelf();}
        return START_NOT_STICKY;
    }
    void clamp(){android.util.DisplayMetrics m=getResources().getDisplayMetrics();params.width=Math.min(m.widthPixels,params.width);params.height=Math.min(m.heightPixels,params.height);params.x=Math.max(0,Math.min(params.x,m.widthPixels-params.width));params.y=Math.max(0,Math.min(params.y,m.heightPixels-params.height));}
    @Override public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);if(panel!=null){clamp();wm.updateViewLayout(panel,params);}}
    TextView label(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xff83e8ca);t.setGravity(Gravity.CENTER);return t;}
    void remove(){if(view!=null)view.pause();if(wm!=null&&panel!=null)try{wm.removeView(panel);}catch(Exception ignored){}panel=null;view=null;}
    @Override public void onDestroy(){remove();stopForeground(true);super.onDestroy();}
}
