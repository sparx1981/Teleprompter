package com.polymorphicstudios.teleprompter;
import android.graphics.*;
import android.view.View;
import android.content.Context;
import java.util.*;

/** Native graph draws measured matched-word rates; the text equivalent is exposed to TalkBack. */
final class PracticeChart extends View {
    final List<Integer> values;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final AppPalette palette;
    PracticeChart(Context c,List<Integer> values,AppPalette palette){super(c);this.values=values;this.palette=palette;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);setContentDescription("Matched words per minute, oldest to latest: "+values.toString());}
    @Override protected void onDraw(Canvas c){super.onDraw(c);if(values.size()<2)return;
        float den=getResources().getDisplayMetrics().density;float left=44*den,right=getWidth()-20*den,top=24*den,bottom=getHeight()-25*den;if(right<=left||bottom<=top)return;
        int min=Collections.min(values),max=Collections.max(values);int low=Math.max(0,(min/10)*10-10),high=Math.max(low+20,((max+9)/10)*10+10);
        p.setTextSize(11*getResources().getDisplayMetrics().scaledDensity);p.setTextAlign(Paint.Align.RIGHT);p.setStyle(Paint.Style.FILL);
        for(int i=0;i<3;i++){float y=bottom-i*(bottom-top)/2;p.setColor(palette.line);p.setStrokeWidth(den);c.drawLine(left,y,right,y,p);p.setColor(palette.muted);c.drawText(Integer.toString(low+i*(high-low)/2),left-6*den,y+4*den,p);}
        Path path=new Path();for(int i=0;i<values.size();i++){float x=left+(right-left)*i/(values.size()-1);float y=bottom-(bottom-top)*(values.get(i)-low)/(high-low);if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}
        p.setColor(palette.accent);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.5f*den);p.setStrokeJoin(Paint.Join.ROUND);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);
        for(int i=0;i<values.size();i++){float x=left+(right-left)*i/(values.size()-1);float y=bottom-(bottom-top)*(values.get(i)-low)/(high-low);c.drawCircle(x,y,3.5f*den,p);}
        p.setColor(palette.muted);p.setTextAlign(Paint.Align.LEFT);c.drawText("Earlier",left,getHeight()-5*den,p);p.setTextAlign(Paint.Align.RIGHT);c.drawText("Latest",right,getHeight()-5*den,p);
    }
}
