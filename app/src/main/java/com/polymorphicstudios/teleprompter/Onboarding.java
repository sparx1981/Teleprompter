package com.polymorphicstudios.teleprompter;

import android.app.*;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.speech.tts.Voice;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.IntConsumer;

/** Branching setup wizard; drafts are local and sets new-script defaults; existing scripts keep their own settings. */
final class Onboarding {
    private final MainActivity a;
    final SetupProfile profile;
    final boolean first;
    int step=0;String testResult="";
    private LinearLayout body;
    private TextView continueButton; private ScrollView scrolling;
    private final ArrayList<EditText> nameFields=new ArrayList<>();
    private boolean rendering;
    Onboarding(MainActivity activity,SetupProfile profile,boolean first,int step){
        a=activity;this.profile=profile;this.first=first;this.step=Script.clamp(step,0,5);
        if(!profile.multi&&(step==1||step==2))this.step=3;
    }
    int[] route(){return profile.steps();}
    int routeIndex(){int[] r=route();for(int i=0;i<r.length;i++)if(r[i]==step)return i;return 0;}
    void storeDraft(){captureNames();a.saveSetupDraft(profile,step,first);}
    void next(){
        captureNames();
        if(step==1){String error=profile.validateNames();if(!error.isEmpty()){a.toast(error);return;}}
        if(step==5){finish();return;}
        int[] r=route();int index=routeIndex();step=r[Math.min(index+1,r.length-1)];storeDraft();a.hideKeyboard();show();
    }
    void back(){
        captureNames();
        if(step==0){exit();return;}
        int[] r=route();step=r[Math.max(0,routeIndex()-1)];storeDraft();a.hideKeyboard();show();
    }
    void exit(){
        if(a.partnerVoice!=null)a.partnerVoice.stop();
        if(first)new AlertDialog.Builder(a).setTitle("Skip setup?").setMessage("You can change your new-script defaults later from the library.").setNegativeButton("Keep setting up",null).setPositiveButton("Skip",(d,w)->a.completeSetup(null,true)).show();
        else new AlertDialog.Builder(a).setTitle("Discard changes?").setMessage("Your current defaults and scripts will stay unchanged.").setNegativeButton("Keep editing",null).setPositiveButton("Discard",(d,w)->a.completeSetup(null,false)).show();
    }
    void finish(){
        captureNames();if(profile.multi&&!profile.validateNames().isEmpty()){step=1;show();a.toast(profile.validateNames());return;}
        if(a.partnerVoice!=null)a.partnerVoice.stop();a.completeSetup(profile,first);
    }
    void captureNames(){
        if(step==1&&nameFields.size()==profile.names.size())for(int i=0;i<nameFields.size();i++){String old=profile.name(i),updated=nameFields.get(i).getText().toString();if(!old.equalsIgnoreCase(updated.trim())&&!SpokenParts.speaks(SpokenParts.SPECIFIC,profile.spokenExclusions,old)){profile.spokenExclusions=SpokenParts.set(profile.spokenExclusions,old,true);profile.spokenExclusions=SpokenParts.set(profile.spokenExclusions,updated.trim(),false);}profile.names.set(i,updated);}
    }
    void refreshAtCurrentScroll(){int y=scrolling==null?0:scrolling.getScrollY();show();if(scrolling!=null)scrolling.post(()->scrolling.scrollTo(0,y));}
    void show(){
        if(rendering)return;rendering=true;if(step!=5)testResult="";
        if(a.partnerVoice!=null)a.partnerVoice.stop();
        a.base("onboarding");nameFields.clear();a.root.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout frame=a.col();frame.setPadding(a.d(2),a.d(8),a.d(2),a.d(4));
        int available=a.getResources().getConfiguration().screenWidthDp;
        int width=available>=720?a.d(650):-1;
        a.root.addView(frame,new LinearLayout.LayoutParams(width,-1));
        LinearLayout top=a.row();
        TextView brand=a.text("POLYMORPHIC STUDIOS",10,MainActivity.MINT);brand.setLetterSpacing(.14f);a.weighted(top,brand);
        TextView close=a.button(first?"Skip":"Cancel",false,this::exit);top.addView(close);a.add(frame,top,-2);
        int[] route=route();int index=routeIndex();
        LinearLayout progress=a.row();for(int i=0;i<route.length;i++){View bar=new View(a);bar.setBackground(a.shape(i<=index?MainActivity.MINT:MainActivity.LINE,3));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,a.d(4),1);if(i>0)lp.leftMargin=a.d(5);progress.addView(bar,lp);}a.gap(frame,12);a.add(frame,progress,4);
        a.gap(frame,9);a.add(frame,a.text("STEP "+(index+1)+" OF "+route.length,11,MainActivity.MUTED),-2);
        ScrollView scroll=new ScrollView(a);scrolling=scroll;scroll.setFillViewport(false);body=a.col();body.setPadding(0,a.d(14),0,a.d(18));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));frame.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        switch(step){case 0:primary();break;case 1:cast();break;case 2:partner();break;case 3:pacing();break;case 4:display();break;default:review();}
        LinearLayout nav=a.row();
        if(step!=0){a.weighted(nav,a.button("Back",false,this::back));a.gap(nav,10);}
        continueButton=a.button(step==5?(first?"Finish setup":"Save defaults"):"Continue",true,this::next);a.weighted(nav,continueButton);a.add(frame,nav,-2);
        a.gap(frame,6);TextView hint=a.text("Future scripts only · adjustable per script",11,MainActivity.MUTED);hint.setGravity(Gravity.CENTER);a.add(frame,hint,-2);
        frame.setFocusableInTouchMode(true);frame.requestFocus();
        rendering=false;
    }
    void heading(String title,String subtitle){
        TextView h=a.heading(title,27);h.setGravity(Gravity.START);a.add(body,h,-2);a.gap(body,8);
        TextView s=a.text(subtitle,15,MainActivity.MUTED);s.setGravity(Gravity.START);a.add(body,s,-2);a.gap(body,21);
    }
    void section(String label){a.add(body,a.heading(label,17),-2);a.gap(body,10);}
    LinearLayout card(LinearLayout parent,String title,String description,boolean selected,Runnable action){
        LinearLayout card=a.row();card.setPadding(a.d(16),a.d(15),a.d(16),a.d(15));card.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable border=a.shape(selected?MainActivity.palette.selected:MainActivity.PANEL,14);border.setStroke(a.d(selected?2:1),selected?MainActivity.MINT:MainActivity.palette.outline);android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();GradientDrawable focus=a.shape(selected?MainActivity.palette.selected:MainActivity.PANEL,14);focus.setStroke(a.d(2),MainActivity.MINT);states.addState(new int[]{android.R.attr.state_focused},focus);states.addState(new int[]{},border);card.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf((MainActivity.MINT&0xffffff)|0x30000000),states,a.shape(android.graphics.Color.WHITE,14)));
        LinearLayout words=a.col();a.add(words,a.heading(title,17),-2);if(!description.isEmpty()){a.gap(words,5);a.add(words,a.text(description,13,MainActivity.MUTED),-2);}a.weighted(card,words);a.gap(card,12);
        RadioButton indicator=new RadioButton(a);indicator.setChecked(selected);indicator.setClickable(false);indicator.setFocusable(false);indicator.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);card.addView(indicator,new LinearLayout.LayoutParams(a.d(32),a.d(40)));
        card.setClickable(true);card.setFocusable(true);card.setSelected(selected);card.setContentDescription(title+", "+description+(selected?", selected":""));card.setOnClickListener(v->action.run());
        a.add(parent,card,-2);a.gap(parent,10);return card;
    }
    void primary(){
        heading(first?"How will you use Teleprompter?":"Default script settings","Choose your usual setup. These settings are copied into new and imported scripts, and can be customised separately in each script’s settings. Changing defaults does not change existing scripts.");
        card(body,"Solo speaker","Presentations, speeches, videos or practising by yourself.",!profile.multi,()->{profile.multi=false;show();});
        card(body,"Multiple speakers","Shared presentations, interviews, dialogue or actors rehearsing lines.",profile.multi,()->{profile.multi=true;show();});
        a.gap(body,8);a.add(body,a.text("You can create both types of script at any time.",13,MainActivity.MUTED),-2);
    }
    void cast(){
        heading("Who's speaking?","Include yourself in the number of presenters or characters. Give each person a name so you can identify their lines.");
        section("Number of speakers");
        LinearLayout count=a.row();TextView n=a.heading(Integer.toString(profile.names.size()),26);n.setGravity(Gravity.CENTER);
        count.addView(a.button("−",false,()->changeCount(-1)),new LinearLayout.LayoutParams(a.d(56),-2));a.weighted(count,n);count.addView(a.button("+",false,()->changeCount(1)),new LinearLayout.LayoutParams(a.d(56),-2));a.add(body,count,-2);a.gap(body,16);
        section("Speaker names");
        for(int i=0;i<profile.names.size();i++){
            LinearLayout row=a.row();TextView label=a.text("Speaker "+(i+1),13,MainActivity.MUTED);row.addView(label,new LinearLayout.LayoutParams(a.d(81),-2));EditText e=a.field("Name",profile.names.get(i),false);e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(40)});nameFields.add(e);a.weighted(row,e);a.add(body,row,-2);a.gap(body,8);
        }
    }
    void changeCount(int delta){captureNames();int next=Script.clamp(profile.names.size()+delta,2,SetupProfile.MAX_SPEAKERS);if(next!=profile.names.size()){profile.resize(next);a.hideKeyboard();show();}}
    void partner(){
        heading("Who reads aloud?","Choose whether the app reads any named parts during rehearsal.");
        if(profile.spokenMode==SpokenParts.LEGACY){
            profile.spokenMode=profile.playback==1&&profile.role>=0?SpokenParts.SPECIFIC:SpokenParts.NONE;
            if(profile.spokenMode==SpokenParts.SPECIFIC)profile.spokenExclusions=SpokenParts.set("[]",profile.name(profile.role),false);
        }
        String[] desc={"No artificial voices; people read the script.","The app reads every named speaker's lines.","Select which named speakers the app reads."};
        for(int i=0;i<3;i++){final int value=i;card(body,SpokenParts.LABELS[i],desc[i],profile.spokenMode==i,()->{if(value==SpokenParts.SPECIFIC&&profile.spokenMode!=value)profile.spokenExclusions="[]";profile.spokenMode=value;if(value!=SpokenParts.NONE)profile.role=-1;show();});}
        if(profile.spokenMode==SpokenParts.NONE){
            section("Which human lines should be shown?");
            card(body,"All speakers","Show all dialogue for people to read.",profile.role<0,()->{profile.role=-1;show();});
            for(int i=0;i<profile.names.size();i++){final int n=i;card(body,profile.name(i),"Focus on this speaker’s lines.",profile.role==i,()->{profile.role=n;show();});}
            return;
        }
        a.gap(body,10);section("Speaker voices");
        for(int i=0;i<profile.names.size();i++){final int index=i;String name=profile.name(i);
            if(profile.spokenMode==SpokenParts.SPECIFIC){Switch sw=new Switch(a);sw.setText(name+" · read aloud");sw.setTextColor(MainActivity.INK);sw.setChecked(SpokenParts.speaks(profile.spokenMode,profile.spokenExclusions,name));sw.setOnCheckedChangeListener((v,c)->{profile.spokenExclusions=SpokenParts.set(profile.spokenExclusions,name,c);refreshAtCurrentScroll();});sw.setMinHeight(a.d(48));a.add(body,sw,-2);}
            if(!SpokenParts.speaks(profile.spokenMode,profile.spokenExclusions,name)){a.add(body,a.text(name+" · read by a person",13,MainActivity.MUTED),-2);continue;}
            LinearLayout r=a.row();LinearLayout info=a.col();a.add(info,a.heading(name,16),-2);a.add(info,a.text(VoicePicker.label(a,profile.voices.get(i)),12,MainActivity.MUTED),-2);a.weighted(r,info);r.addView(a.button("Choose voice",false,()->VoicePicker.choose(a,name,profile.voices.get(index),key->{profile.voices.set(index,key);storeDraft();refreshAtCurrentScroll();})));a.add(body,r,-2);a.gap(body,9);
        }
        a.add(body,a.text("Studio voices work offline. In the reader, Prepare Studio dialogue can generate app-spoken audio in advance for quicker playback. It is optional. Camera and floating mode display human-readable lines instead.",13,MainActivity.MUTED),-2);
    }
    void noVoices(){new AlertDialog.Builder(a).setTitle("No offline English voices found").setMessage("Install an offline English voice pack in Android text-to-speech settings. You can continue setup and select voices later.").setNegativeButton("Continue setup",null).setPositiveButton("Open settings",(d,w)->{try{a.startActivity(new Intent("com.android.settings.TTS_SETTINGS"));}catch(Exception e){a.startActivity(new Intent(Settings.ACTION_SETTINGS));}}).show();}
    void pacing(){
        heading("How should the script move?","Choose your default reading mode. You can switch modes for each script.");
        String[] descriptions={"Scroll at a steady pace that you can adjust.","Pause scrolling when the microphone detects silence.","Use the bundled offline English speech model to match the words you say. No account or API key."};
        for(int i=0;i<3;i++){final int value=i;card(body,SetupProfile.PACE[i],descriptions[i],profile.speechMode==i,()->{profile.speechMode=value;show();});}
        a.gap(body,10);slider(profile.speechMode==2?"Fallback fixed speed":"Starting reading speed",40,300,profile.wpm," WPM",v->profile.wpm=v);
        a.add(body,a.text(profile.speechMode==0?"Adjust this to your natural reading speed.":"This is the fallback pace for floating mode; built-in camera recording supports microphone pacing.",13,MainActivity.MUTED),-2);
    }
    void slider(String label,int min,int max,int value,String unit,IntConsumer update){
        TextView t=a.heading(label+" · "+value+unit,16);a.add(body,t,-2);SeekBar slider=new SeekBar(a);slider.setMax(max-min);slider.setProgress(value-min);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){if(user){int v=min+p;t.setText(label+" · "+v+unit);update.accept(v);}}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){storeDraft();}});a.add(body,slider,48);a.gap(body,8);
    }
    void display(){
        heading("Make it comfortable to read","Set basic display preferences for your phone, tablet or mirrored teleprompter rig.");
        LinearLayout preview=a.col();preview.setPadding(a.d(12),a.d(15),a.d(12),a.d(15));preview.setBackground(a.shape(profile.color==2?0xfff7f4eb:0xff080a0d,13));
        TextView sample=a.text("Speak naturally.\nLook up and connect.",profile.size,profile.color==2?0xff171b20:profile.color==1?0xffffe0a0:0xfff4f7fa);sample.setGravity(profile.center?Gravity.CENTER:Gravity.START);sample.setScaleX(profile.mirror?-1:1);a.add(preview,sample,-2);a.add(body,preview,-2);a.gap(body,16);
        slider("Text size",18,100,profile.size," sp",v->{profile.size=v;sample.setTextSize(v);});
        slider("Start countdown",0,10,profile.countdown," sec",v->profile.countdown=v);
        Switch mirror=new Switch(a);mirror.setText("Mirror horizontally (reflective glass)");mirror.setTextColor(MainActivity.INK);mirror.setChecked(profile.mirror);mirror.setOnCheckedChangeListener((v,c)->{profile.mirror=c;sample.setScaleX(c?-1:1);});mirror.setMinHeight(a.d(52));a.add(body,mirror,-2);
        Switch center=new Switch(a);center.setText("Centre text");center.setTextColor(MainActivity.INK);center.setChecked(profile.center);center.setOnCheckedChangeListener((v,c)->{profile.center=c;sample.setGravity(c?Gravity.CENTER:Gravity.START);});center.setMinHeight(a.d(52));a.add(body,center,-2);
        Switch hide=new Switch(a);hide.setText("Hide unused reader controls");hide.setTextColor(MainActivity.INK);hide.setChecked(profile.hideUnusedControls);hide.setOnCheckedChangeListener((v,c)->profile.hideUnusedControls=c);hide.setMinHeight(a.d(52));a.add(body,hide,-2);
        a.add(body,a.text("Hide WPM buttons when following your spoken words. They return if fixed pacing is needed.",13,MainActivity.MUTED),-2);
        section("Reading theme");RadioGroup themes=new RadioGroup(a);
        for(String label:SetupProfile.THEMES){RadioButton r=new RadioButton(a);r.setId(View.generateViewId());r.setText(label);r.setTextColor(MainActivity.INK);themes.addView(r);}themes.check(themes.getChildAt(profile.color).getId());themes.setOnCheckedChangeListener((g,id)->{profile.color=g.indexOfChild(g.findViewById(id));preview.setBackground(a.shape(profile.color==2?0xfff7f4eb:0xff080a0d,13));sample.setTextColor(profile.color==2?0xff171b20:profile.color==1?0xffffe0a0:0xfff4f7fa);});a.add(body,themes,-2);
    }
    void review(){
        heading("Try your settings","Try your pace, reading guide, microphone and voices on a temporary test script. You can return to adjust these defaults or skip the test.");
        a.add(body,a.text(testResult.isEmpty()?"Reader, microphone and partner audio: not tested. You can skip and check them later.":testResult,14,MainActivity.MUTED),-2);a.gap(body,8);a.add(body,a.button(testResult.isEmpty()?"Start quick test":"Try again",false,a::testSetup),-2);a.gap(body,16);
        a.add(body,a.text("These defaults apply to new and imported scripts. Each script can be customised independently. Existing scripts, their text and progress stay unchanged.",13,MainActivity.MUTED),-2);a.gap(body,10);
        summary("Primary use",profile.multi?"Multiple speakers":"Solo speaker",0);
        if(profile.multi){summary("Cast",profile.names.size()+" speakers",1);summary("Who reads aloud?",profile.spokenMode<0?SetupProfile.PLAYBACK[profile.playback]:SpokenParts.LABELS[profile.spokenMode],2);if(profile.spokenMode==SpokenParts.NONE)summary("Human lines",profile.roleName(),2);else for(int i=0;i<profile.names.size();i++)summary(profile.name(i),SpokenParts.speaks(profile.spokenMode,profile.spokenExclusions,profile.name(i))?VoicePicker.label(a,profile.voices.get(i)):"Read by a person",2);}
        summary("Pacing",SetupProfile.PACE[profile.speechMode]+" · "+profile.wpm+" WPM",3);
        summary("Display",profile.size+" sp · "+profile.countdown+"s countdown · "+SetupProfile.THEMES[profile.color]+(profile.mirror?" · Mirrored":"")+(profile.hideUnusedControls?" · Hide unused controls":""),4);
        a.gap(body,12);a.add(body,a.text("Change defaults in Settings → Default script settings. To change one script, open it and use Script settings.",13,MainActivity.MUTED),-2);
    }
    void summary(String title,String value,int target){
        LinearLayout line=a.row();line.setBackground(a.outlined(MainActivity.PANEL));line.setPadding(a.d(14),a.d(12),a.d(10),a.d(12));LinearLayout t=a.col();a.add(t,a.text(title,12,MainActivity.MUTED),-2);a.gap(t,4);a.add(t,a.heading(value,15),-2);a.weighted(line,t);line.addView(a.button("Edit",false,()->{step=target;show();}));a.add(body,line,-2);a.gap(body,8);
    }
}
