package com.polymorphicstudios.teleprompter;

import android.content.Context;
import android.graphics.*;
import android.text.*;
import android.view.*;
import android.os.SystemClock;

final class PromptView extends View {
    final Script s;
    final ScriptTokens tokens;
    final TextPaint textPaint=new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    StaticLayout layout;
    float offset=0, max=1, startY, startOffset, initial, targetOffset;
    int pendingAnchor=-1; int count=0, wordIndex=0, cueIndex=0, revision=0;
    long last=0, countdownEnd=0, elapsed=0, cueUntil=0;
    boolean readOnly=false; boolean playing=false, dragged=false, audible=true, finished=false, transparent=false, wordFollow=false, ready=true;
    String activeCue="";
    final java.util.Map<String,Bitmap> speakerPhotos=new java.util.HashMap<>();
    int memoryPercent;boolean memoryRevealed;RehearsalMetrics metrics;
    void memory(int percent){memoryPercent=percent;memoryRevealed=false;}
    void revealMemory(){if(memoryPercent<=0)return;memoryRevealed=!memoryRevealed;if(memoryRevealed&&metrics!=null)metrics.hints++;invalidate();sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);}
    Runnable changed,restartRequested; java.util.function.Consumer<String> partnerLine;
    PromptView(Context c,Script script){super(c);s=script;tokens=new ScriptTokens(s.text);initial=s.progress;wordFollow=s.speechMode==2;if(s.showSpeakerPhotos)for(SpeakerColors.Range range:s.speakerRanges)if(!speakerPhotos.containsKey(range.speaker)){Bitmap image=SpeakerPhotos.read(c,s,range.speaker);speakerPhotos.put(range.speaker,image);}setFocusable(true);setClickable(true);setContentDescription("Teleprompter. Tap to play or pause, drag to scroll.");}
    void previewOnly(){readOnly=true;setClickable(false);setFocusable(true);setEnabled(false);setContentDescription("Reading preview");}
    float dp(float n){return n*getResources().getDisplayMetrics().density;}
    float sp(float n){return n*getResources().getDisplayMetrics().scaledDensity;}
        @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo info){
        super.onInitializeAccessibilityNodeInfo(info);if(readOnly){info.setClassName(android.widget.TextView.class.getName());info.setClickable(false);info.setText(s.text.substring(0,Math.min(s.text.length(),500)));info.setContentDescription("Reading preview");return;}info.setClassName(android.widget.Button.class.getName());info.setClickable(true);
        int start=layout==null?0:charAt(offset);int end=Math.min(s.text.length(),start+500);
        info.setText(MemoryMask.accessible(s.text,tokens,Math.min(start,end),end,memoryPercent,memoryRevealed));info.setContentDescription(playing?"Pause teleprompter":"Play teleprompter");
        info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }
    @Override public boolean performAccessibilityAction(int action,android.os.Bundle args){
        if(readOnly)return false;if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD){pause();step(1);return true;}
        if(action==android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD){pause();step(-1);return true;}
        return super.performAccessibilityAction(action,args);
    }
    int fg(){return s.color==1?0xffffe0a0:s.color==2?0xff171b20:0xfff4f7fa;}
    int bg(){return s.color==2?0xfff7f4eb:0xff080a0d;}
    void rebuild(){
        float fraction=layout==null?initial:progress();
        int w=Math.max(1,Math.round(getWidth()*s.width/100f-dp(30)));
        textPaint.setColor(fg());textPaint.setTextSize(sp(s.size));textPaint.setTypeface(Typeface.create(s.font,Typeface.NORMAL));
        CharSequence rich=RichText.renderPrompt(s);if(memoryPercent>0){SpannableStringBuilder masked=new SpannableStringBuilder(rich);for(int i=0;i<tokens.words.size();i++){ScriptTokens.Word word=tokens.words.get(i);if(MemoryMask.hidden(i,memoryPercent))masked.setSpan(new MemorySpan(()->memoryRevealed),word.start,word.end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);}rich=masked;}
        layout=StaticLayout.Builder.obtain(rich,0,rich.length(),textPaint,w)
            .setAlignment(s.center?Layout.Alignment.ALIGN_CENTER:Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(dp(2),1+s.spacing/100f).setIncludePad(false).build();
        max=Math.max(1,layout.getHeight());
        setPosition(fraction);invalidate();
    }
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){rebuild();if(pendingAnchor>=0){int position=pendingAnchor;pendingAnchor=-1;seekChar(position);}}
    void restoreChar(int position){if(position<0)return;if(layout==null)pendingAnchor=position;else seekChar(position);}
    int readingCharacter(){return wordFollow?wordChar(wordIndex):charAt(offset);}
    float progress(){if(layout==null)return initial;return wordFollow&&!tokens.words.isEmpty()?wordIndex/(float)tokens.words.size():Math.max(0,Math.min(1,offset/max));}
    float positionForChar(int character){
        if(layout==null)return 0;
        if(character>=s.text.length())return max;
        int line=layout.getLineForOffset(Math.max(0,character));
        int from=layout.getLineStart(line),to=layout.getLineEnd(line);
        return layout.getLineTop(line)+(layout.getLineTop(line+1)-layout.getLineTop(line))*Math.max(0,character-from)/Math.max(1f,to-from);
    }
    int charAt(float value){
        if(layout==null)return 0;
        if(value>=max)return s.text.length();
        int line=layout.getLineForVertical((int)Math.max(0,value));
        int from=layout.getLineStart(line),to=layout.getLineEnd(line);
        float q=(value-layout.getLineTop(line))/Math.max(1f,layout.getLineTop(line+1)-layout.getLineTop(line));
        return Math.min(s.text.length(),Math.max(from,from+(int)((to-from)*q)));
    }
    int wordChar(int index){return index>=tokens.words.size()?s.text.length():tokens.words.get(Math.max(0,index)).start;}
    void resetCues(int character){cueIndex=0;while(cueIndex<tokens.cues.size()&&tokens.cues.get(cueIndex).start<character)cueIndex++;activeCue="";cueUntil=0;}
    void setPosition(float q){
        q=Math.max(0,Math.min(1,q));initial=q;
        if(layout==null)return;
        if(wordFollow&&!tokens.words.isEmpty()){
            wordIndex=Math.min(tokens.words.size(),Math.round(q*tokens.words.size()));
            offset=wordIndex==tokens.words.size()?max:positionForChar(wordChar(wordIndex));
        }else{offset=q*max;wordIndex=tokens.wordAt(charAt(offset));}
        targetOffset=offset;resetCues(q==0?0:wordFollow?wordChar(wordIndex):charAt(offset));
    }
    void seek(float q){setPosition(q);finished=false;revision++;invalidate();notifyChange();}
    void seekChar(int character){
        if(layout==null)return;
        if(wordFollow&&!tokens.words.isEmpty())seek(tokens.wordAt(character)/(float)tokens.words.size());else seek(positionForChar(character)/max);
    }
    void changePacing(int mode){
        // Preserve the character anchor (not percentage, which differs by pacing).
        int anchor=layout==null?pendingAnchor:readingCharacter();boolean pendingCue=!activeCue.isEmpty();int cue=cueIndex;
        boolean partnerPending=cueUntil==Long.MAX_VALUE;
        boolean wasFinished=finished;pause();int retainedCue=partnerPending?Math.max(0,cue-1):cue;
        s.speechMode=mode;s.voice=mode==1;wordFollow=mode==2&&!tokens.words.isEmpty();audible=mode!=1;ready=true;
        if(layout!=null){if(anchor>=0)setPosition(wordFollow?tokens.wordAt(anchor)/(float)tokens.words.size():positionForChar(anchor)/max);if(pendingCue)cueIndex=retainedCue;finished=wasFinished;}else if(anchor>=0)pendingAnchor=anchor;
        revision++;invalidate();notifyChange();
    }
    void toggle(){
        if(playing){pause();return;}if(!ready)return;
        if(finished){if(restartRequested!=null)restartRequested.run();else seek(0);}
        boolean resumeCue=!activeCue.isEmpty();activeCue="";cueUntil=0;
        if(!resumeCue&&progress()>=.999f)seek(0);
        playing=true;last=0;countdownEnd=SystemClock.uptimeMillis()+(resumeCue?0:s.countdown*1000L);invalidate();notifyChange();
    }
    void pause(){if(playing&&metrics!=null)metrics.pauseActions++;if(cueUntil==Long.MAX_VALUE&&cueIndex>0){cueIndex--;cueUntil=0;}playing=false;countdownEnd=0;last=0;invalidate();notifyChange();}
    void step(int dir){if(layout==null)return;int line=layout.getLineForVertical((int)Math.min(max-1,offset));int target=Math.max(0,Math.min(layout.getLineCount()-1,line+dir*3));seekChar(layout.getLineStart(target));}
    void cue(int dir){
        if(layout==null)return;
        int position=wordFollow?wordChar(wordIndex):charAt(offset);
        String t=s.text;int target;
        if(dir>0){target=t.indexOf("\n\n",position+1);target=target<0?t.length():target+2;}
        else{target=t.lastIndexOf("\n\n",Math.max(-1,position-3));target=target<0?0:target+2;}
        seekChar(target);
    }
    boolean canListen(){long now=SystemClock.uptimeMillis();return wordFollow&&playing&&now>=countdownEnd&&cueUntil<=now&&!finished;}
    ScriptTokens.Cue pendingPause(int character){
        while(cueIndex<tokens.cues.size()&&tokens.cues.get(cueIndex).start<=character){
            ScriptTokens.Cue c=tokens.cues.get(cueIndex++);
            if(c.seconds>=0||c.seconds==-2)return c;
        }return null;
    }
    void activateCue(ScriptTokens.Cue cue,long now){
        activeCue=cue.label;offset=targetOffset=positionForChar(cue.start);
        if(wordFollow)wordIndex=tokens.wordAt(cue.end);
        revision++;
        if(cue.seconds==-2){cueUntil=Long.MAX_VALUE;last=0;notifyChange();if(partnerLine!=null)partnerLine.accept(cue.label);else finishPartner();return;}
        if(cue.seconds==0){playing=false;cueUntil=0;}else cueUntil=now+cue.seconds*1000L;
        last=0;notifyChange();
    }
    void skipPartner(){if(cueUntil==Long.MAX_VALUE){cueUntil=0;activeCue="";revision++;invalidate();}}
    void finishPartner(){if(cueUntil==Long.MAX_VALUE){cueUntil=SystemClock.uptimeMillis();invalidate();}}
    void advanceWords(int next){advanceWords(next,java.util.Collections.emptyList());}
    void advanceWords(int next,java.util.List<Integer> matches){
        if(!canListen()||layout==null||next<=wordIndex)return;
        ScriptTokens.Cue pause=pendingPause(wordChar(next));
        if(pause!=null){if(metrics!=null)metrics.matched(matches,tokens.wordAt(pause.start));activateCue(pause,SystemClock.uptimeMillis());invalidate();return;}
        wordIndex=Math.min(tokens.words.size(),next);if(metrics!=null)metrics.matched(matches,wordIndex);targetOffset=positionForChar(wordChar(wordIndex));
        if(wordIndex>=tokens.words.size()){offset=max;complete();}
        invalidate();notifyChange();
    }
    void complete(){if(metrics!=null)metrics.completed();if(s.loop){seek(0);playing=true;}else{offset=max;targetOffset=max;playing=false;finished=true;}}
    void notifyChange(){if(changed!=null)changed.run();}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        if(!transparent)c.drawColor(bg());else c.drawColor(0x99101419);
        if(layout==null)return;
        long now=SystemClock.uptimeMillis();count=playing&&countdownEnd>now?(int)Math.ceil((countdownEnd-now)/1000.0):0;
        if(playing&&count==0){
            if(cueUntil>0&&cueUntil<=now){cueUntil=0;activeCue="";revision++;last=0;if(wordFollow)targetOffset=positionForChar(wordChar(wordIndex));}
            long dt=last==0?0:Math.min(100,now-last);
            elapsed+=dt;if(metrics!=null)metrics.tick(dt,cueUntil!=0,wordFollow,s.speechMode==1,audible);
            if(cueUntil==0){
                if(wordFollow){
                    ScriptTokens.Cue pause=pendingPause(wordChar(wordIndex));
                    if(pause!=null)activateCue(pause,now);
                    else if(wordIndex>=tokens.words.size()){complete();}else{float delta=targetOffset-offset;offset+=delta*Math.min(1,dt/100f);if(Math.abs(delta)<.5f)offset=targetOffset;}
                }else if(audible){
                    float duration=Math.max(1,s.words())*60f/s.wpm;
                    float next=Math.min(max,offset+max/duration*dt/1000f);
                    ScriptTokens.Cue pause=pendingPause(charAt(next));
                    if(pause!=null)activateCue(pause,now);else{if(metrics!=null)metrics.traversed(tokens.wordAt(charAt(offset)),tokens.wordAt(charAt(next)));offset=next;if(offset>=max)complete();}
                }
            }
            last=now;
        }else last=0;
        float focus=getHeight()*s.focus/100f;
        c.save();c.scale(s.mirror?-1:1,s.flip?-1:1,getWidth()/2f,getHeight()/2f);
        c.translate((getWidth()-layout.getWidth())/2f,focus-offset);
        if(wordFollow&&wordIndex<tokens.words.size()){
            ScriptTokens.Word word=tokens.words.get(wordIndex);Path selection=new Path();layout.getSelectionPath(word.start,word.end,selection);p.setColor(0x6683e8ca);c.drawPath(selection,p);
        }
        layout.draw(c);c.restore();
        if(s.guide){p.setColor(s.color==2?0xff4449a8:0xffa5a9ff);float lineY=s.flip?getHeight()-focus:focus;
        Path marker=new Path();marker.moveTo(dp(3),lineY+dp(8));marker.lineTo(dp(13),lineY+dp(14));marker.lineTo(dp(3),lineY+dp(20));marker.close();c.drawPath(marker,p);
        p.setStrokeWidth(dp(s.guideWeight));p.setColor(s.color==2?0xff4449a8:0xcca5a9ff);p.setPathEffect(new DashPathEffect(new float[]{dp(5),dp(5)},0));c.drawLine(0,lineY-dp(2),getWidth(),lineY-dp(2),p);p.setPathEffect(null);p.setColor(s.color==2?0xff4449a8:0xffa5a9ff);c.drawLine(dp(4),lineY-dp(10),dp(4),lineY+dp(10),p);c.drawLine(getWidth()-dp(4),lineY-dp(10),getWidth()-dp(4),lineY+dp(10),p);}
        if(cueUntil==Long.MAX_VALUE||(!activeCue.isEmpty()&&cueUntil==0)){p.setColor(0xe0101319);c.drawRect(0,0,getWidth(),dp(38),p);p.setColor(0xffa5a9ff);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(sp(13));c.drawText(cueUntil==Long.MAX_VALUE?"PARTNER SPEAKING":"PAUSED · TAP TO CONTINUE",getWidth()/2f,dp(24),p);}
        else if(count>0||!activeCue.isEmpty()){
            p.setColor(0xbb000000);c.drawRect(0,0,getWidth(),getHeight(),p);p.setColor(0xffa5a9ff);p.setTextAlign(Paint.Align.CENTER);
            if(count>0||cueUntil>now){p.setTextSize(sp(84));c.drawText(""+(count>0?count:(int)Math.ceil((cueUntil-now)/1000.0)),getWidth()/2f,getHeight()/2f,p);}
            p.setTextSize(sp(14));c.drawText(count>0?"GET READY":cueUntil>now?"TIMED PAUSE":"PAUSED · TAP TO CONTINUE",getWidth()/2f,getHeight()/2f+dp(32),p);
        }
        if(s.showSpeakerPhotos&&count==0&&!speakerPhotos.isEmpty()&&getHeight()>dp(140)){
            int position=charAt(offset);String speaker="";
            for(SpeakerColors.Range range:s.speakerRanges){if(range.start>position)break;if(position>=range.start&&position<range.end)speaker=range.speaker;}
            if(cueUntil==Long.MAX_VALUE&&activeCue.contains("|"))speaker=activeCue.substring(0,activeCue.indexOf('|'));
            Bitmap image=speakerPhotos.get(speaker);
            if(image!=null){
                float size=dp(getWidth()>dp(600)?52:40),x=getWidth()-size-dp(12),y=dp(42);
                c.save();c.scale(s.mirror?-1:1,s.flip?-1:1,getWidth()/2f,getHeight()/2f);
                RectF rect=new RectF(x,y,x+size,y+size);Path clip=new Path();clip.addOval(rect,Path.Direction.CW);
                c.save();c.clipPath(clip);p.setColor(Color.WHITE);p.setFilterBitmap(true);c.drawBitmap(image,null,rect,p);c.restore();
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));p.setColor(SpeakerColors.color(s,speaker));c.drawOval(rect,p);p.setStyle(Paint.Style.FILL);c.restore();
            }
        }
        if(playing)postInvalidateOnAnimation();
        if(now-lastNotify>180||finished){lastNotify=now;notifyChange();}
    }
    long lastNotify=0;
    @Override public boolean onTouchEvent(MotionEvent e){
        if(!isEnabled())return false;switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:startY=e.getY();startOffset=offset;dragged=false;return true;
            case MotionEvent.ACTION_MOVE:float d=e.getY()-startY;if(Math.abs(d)>dp(8))dragged=true;if(dragged){if(playing)pause();float pos=Math.max(0,Math.min(max,startOffset-d*(s.flip?-1:1)));if(wordFollow)seekChar(charAt(pos));else seek(pos/max);}return true;
            case MotionEvent.ACTION_UP:if(!dragged){performClick();}return true;
            default:return true;
        }
    }
    @Override public boolean performClick(){super.performClick();if(isEnabled()&&!readOnly)toggle();return true;}
}
