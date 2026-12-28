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

/** Branching setup wizard; drafts are local and never modify saved scripts until confirmed. */
final class Onboarding {
    private final MainActivity a;
    final SetupProfile profile;
    final boolean first;
    int step=0;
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
        if(first)new AlertDialog.Builder(a).setTitle("Skip setup?").setMessage("You can run the walkthrough later from Setup in the script library.").setNegativeButton("Keep setting up",null).setPositiveButton("Skip",(d,w)->a.completeSetup(null,true)).show();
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
        if(rendering)return;rendering=true;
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
        continueButton=a.button(step==5?"Finish setup":"Continue",true,this::next);a.weighted(nav,continueButton);a.add(frame,nav,-2);
        a.gap(frame,6);TextView hint=a.text("You can change these defaults at any time.",11,MainActivity.MUTED);hint.setGravity(Gravity.CENTER);a.add(frame,hint,22);
        frame.setFocusableInTouchMode(true);frame.requestFocus();
        rendering=false;
    }
    void heading(String title,String subtitle){
        TextView h=a.heading(title,29);h.setGravity(Gravity.START);a.add(body,h,-2);a.gap(body,8);
        TextView s=a.text(subtitle,15,MainActivity.MUTED);s.setGravity(Gravity.START);a.add(body,s,-2);a.gap(body,21);
    }
    void section(String label){a.add(body,a.heading(label,17),-2);a.gap(body,10);}
    LinearLayout card(LinearLayout parent,String title,String description,boolean selected,Runnable action){
        LinearLayout card=a.row();card.setPadding(a.d(16),a.d(15),a.d(16),a.d(15));card.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable border=a.shape(selected?0xff203b36:MainActivity.PANEL,14);border.setStroke(a.d(selected?2:1),selected?MainActivity.MINT:MainActivity.LINE);card.setBackground(border);
        LinearLayout words=a.col();a.add(words,a.heading(title,17),-2);if(!description.isEmpty()){a.gap(words,5);a.add(words,a.text(description,13,MainActivity.MUTED),-2);}a.weighted(card,words);a.gap(card,12);
        TextView indicator=a.text(selected?"✓":"○",22,selected?MainActivity.MINT:MainActivity.MUTED);indicator.setGravity(Gravity.CENTER);card.addView(indicator,new LinearLayout.LayoutParams(a.d(28),a.d(32)));
        card.setClickable(true);card.setFocusable(true);card.setContentDescription(title+", "+description+(selected?", selected":""));card.setOnClickListener(v->action.run());
        a.add(parent,card,-2);a.gap(parent,10);return card;
    }
    void primary(){
        heading("How will you use Teleprompter?","We'll tailor your prompting experience around your main use case.");
        card(body,"Solo speaker","Presentations, speeches, videos or practising by yourself.",!profile.multi,()->{profile.multi=false;show();});
        card(body,"Multiple speakers","Shared presentations, interviews, dialogue or actors rehearsing lines.",profile.multi,()->{profile.multi=true;show();});
        a.gap(body,8);a.add(body,a.text("You can still create both types of script later. This just sets your starting preferences.",13,MainActivity.MUTED),-2);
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
        a.gap(body,12);section("Which part would you normally read?");
        RadioGroup roles=new RadioGroup(a);for(int i=-1;i<profile.names.size();i++){RadioButton b=new RadioButton(a);b.setId(View.generateViewId());b.setText(i<0?"All speakers on stage":profile.name(i)+" (my part)");b.setTextColor(MainActivity.INK);roles.addView(b);}
        for(int i=0;i<nameFields.size();i++){final int index=i;final EditText field=nameFields.get(i);field.addTextChangedListener(a.watch(()->{String updatedName=field.getText().toString().trim();((RadioButton)roles.getChildAt(index+1)).setText((updatedName.isEmpty()?"Speaker "+(index+1):updatedName)+" (my part)");}));}
        roles.check(roles.getChildAt(profile.role+1).getId());roles.setOnCheckedChangeListener((g,id)->profile.role=g.indexOfChild(g.findViewById(id))-1);a.add(body,roles,-2);
    }
    void changeCount(int delta){captureNames();int next=Script.clamp(profile.names.size()+delta,2,SetupProfile.MAX_SPEAKERS);if(next!=profile.names.size()){profile.resize(next);a.hideKeyboard();show();}}
    void partner(){
        heading("Application spoken parts","Choose who the app reads aloud. Unselected parts remain for human speakers.");
        if(profile.spokenMode==SpokenParts.LEGACY){
            profile.spokenMode=profile.playback==1&&profile.role>=0?SpokenParts.SPECIFIC:SpokenParts.NONE;
            if(profile.spokenMode==SpokenParts.SPECIFIC)profile.spokenExclusions=SpokenParts.set("[]",profile.name(profile.role),false);
        }
        String[] desc={"No artificial voices; people read the script.","The app reads every named speaker's lines.","Select which named speakers the app reads."};
        for(int i=0;i<3;i++){final int value=i;card(body,SpokenParts.LABELS[i],desc[i],profile.spokenMode==i,()->{if(value==SpokenParts.SPECIFIC&&profile.spokenMode!=value)profile.spokenExclusions="[]";profile.spokenMode=value;show();});}
        if(profile.spokenMode==SpokenParts.NONE){a.add(body,a.text("Your practice-role selection controls which human lines are displayed.",13,MainActivity.MUTED),-2);return;}
        a.gap(body,10);section("Speaker voices");
        for(int i=0;i<profile.names.size();i++){final int index=i;String name=profile.name(i);
            if(profile.spokenMode==SpokenParts.SPECIFIC){Switch sw=new Switch(a);sw.setText(name+" · read aloud");sw.setTextColor(MainActivity.INK);sw.setChecked(SpokenParts.speaks(profile.spokenMode,profile.spokenExclusions,name));sw.setOnCheckedChangeListener((v,c)->{profile.spokenExclusions=SpokenParts.set(profile.spokenExclusions,name,c);refreshAtCurrentScroll();});a.add(body,sw,48);}
            if(!SpokenParts.speaks(profile.spokenMode,profile.spokenExclusions,name))continue;
            LinearLayout r=a.row();LinearLayout info=a.col();a.add(info,a.heading(name,16),-2);a.add(info,a.text(VoicePicker.label(a,profile.voices.get(i)),12,MainActivity.MUTED),-2);a.weighted(r,info);r.addView(a.button("Choose voice",false,()->VoicePicker.choose(a,name,profile.voices.get(index),key->{profile.voices.set(index,key);storeDraft();refreshAtCurrentScroll();})));a.add(body,r,-2);a.gap(body,9);
        }
        a.add(body,a.text("Only installed offline voices are used. Camera and floating mode display human-readable lines instead of playing voices.",13,MainActivity.MUTED),-2);
    }
    void noVoices(){new AlertDialog.Builder(a).setTitle("No offline English voices found").setMessage("Install an offline English voice pack in Android text-to-speech settings. You can continue setup and select voices later.").setNegativeButton("Continue setup",null).setPositiveButton("Open settings",(d,w)->{try{a.startActivity(new Intent("com.android.settings.TTS_SETTINGS"));}catch(Exception e){a.startActivity(new Intent(Settings.ACTION_SETTINGS));}}).show();}
    void pacing(){
        heading("How should the script move?","Choose your default reading mode. You can switch modes for each script.");
        String[] descriptions={"Scroll at a steady pace that you can adjust.","Pause scrolling when the microphone detects silence.","Use the bundled offline English speech model to match the words you say. No account or API key."};
        for(int i=0;i<3;i++){final int value=i;card(body,SetupProfile.PACE[i],descriptions[i],profile.speechMode==i,()->{profile.speechMode=value;show();});}
        a.gap(body,10);slider("Starting reading speed",40,300,profile.wpm," WPM",v->profile.wpm=v);
        a.add(body,a.text(profile.speechMode==0?"Adjust this to your natural reading speed.":"This is also the fallback pace for recording and floating mode, where microphone-based pacing is unavailable.",13,MainActivity.MUTED),-2);
    }
    void slider(String label,int min,int max,int value,String unit,IntConsumer update){
        TextView t=a.heading(label+" · "+value+unit,16);a.add(body,t,-2);SeekBar slider=new SeekBar(a);slider.setMax(max-min);slider.setProgress(value-min);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){if(user){int v=min+p;t.setText(label+" · "+v+unit);update.accept(v);}}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){storeDraft();}});a.add(body,slider,44);a.gap(body,8);
    }
    void display(){
        heading("Make it comfortable to read","Set basic display preferences for your phone, tablet or mirrored teleprompter rig.");
        LinearLayout preview=a.col();preview.setPadding(a.d(12),a.d(15),a.d(12),a.d(15));preview.setBackground(a.shape(profile.color==2?0xfff7f4eb:0xff080a0d,13));
        TextView sample=a.text("Speak naturally.\nLook up and connect.",profile.size,profile.color==2?0xff171b20:profile.color==1?0xffffe0a0:MainActivity.INK);sample.setGravity(profile.center?Gravity.CENTER:Gravity.START);sample.setScaleX(profile.mirror?-1:1);a.add(preview,sample,-2);a.add(body,preview,-2);a.gap(body,16);
        slider("Text size",18,100,profile.size," sp",v->{profile.size=v;sample.setTextSize(v);});
        slider("Start countdown",0,10,profile.countdown," sec",v->profile.countdown=v);
        Switch mirror=new Switch(a);mirror.setText("Mirror horizontally (reflective glass)");mirror.setTextColor(MainActivity.INK);mirror.setChecked(profile.mirror);mirror.setOnCheckedChangeListener((v,c)->{profile.mirror=c;sample.setScaleX(c?-1:1);});a.add(body,mirror,52);
        Switch center=new Switch(a);center.setText("Centre text");center.setTextColor(MainActivity.INK);center.setChecked(profile.center);center.setOnCheckedChangeListener((v,c)->{profile.center=c;sample.setGravity(c?Gravity.CENTER:Gravity.START);});a.add(body,center,52);
        section("Reading theme");RadioGroup themes=new RadioGroup(a);
        for(String label:SetupProfile.THEMES){RadioButton r=new RadioButton(a);r.setId(View.generateViewId());r.setText(label);r.setTextColor(MainActivity.INK);themes.addView(r);}themes.check(themes.getChildAt(profile.color).getId());themes.setOnCheckedChangeListener((g,id)->{profile.color=g.indexOfChild(g.findViewById(id));preview.setBackground(a.shape(profile.color==2?0xfff7f4eb:0xff080a0d,13));sample.setTextColor(profile.color==2?0xff171b20:profile.color==1?0xffffe0a0:MainActivity.INK);});a.add(body,themes,-2);
    }
    void review(){
        heading("Try your settings","Run a short rehearsal with your actual pace, reading guide, microphone and selected voices. Return here if anything needs changing, or finish setup without testing.");
        a.add(body,a.button("▶ Start quick test",true,a::testSetup),52);a.gap(body,16);
        a.add(body,a.text("Your defaults apply to new scripts. Existing scripts are unchanged.",13,MainActivity.MUTED),-2);a.gap(body,10);
        summary("Primary use",profile.multi?"Multiple speakers":"Solo speaker",0);
        if(profile.multi){summary("Cast",profile.names.size()+" speakers · "+profile.roleName(),1);summary("Application spoken parts",profile.spokenMode<0?SetupProfile.PLAYBACK[profile.playback]:SpokenParts.LABELS[profile.spokenMode],2);for(int i=0;i<profile.names.size();i++)summary(profile.name(i),VoicePicker.label(a,profile.voices.get(i)),2);}
        summary("Pacing",SetupProfile.PACE[profile.speechMode]+" · "+profile.wpm+" WPM",3);
        summary("Display",profile.size+" sp · "+profile.countdown+"s countdown · "+SetupProfile.THEMES[profile.color]+(profile.mirror?" · Mirrored":""),4);
        a.gap(body,12);a.add(body,a.text("You'll find Setup in the script library. Script-specific options are always available in Prompt settings.",13,MainActivity.MUTED),-2);
    }
    void summary(String title,String value,int target){
        LinearLayout line=a.row();line.setBackground(a.outlined(MainActivity.PANEL));line.setPadding(a.d(14),a.d(12),a.d(10),a.d(12));LinearLayout t=a.col();a.add(t,a.text(title,12,MainActivity.MUTED),-2);a.gap(t,4);a.add(t,a.heading(value,15),-2);a.weighted(line,t);line.addView(a.button("Edit",false,()->{step=target;show();}));a.add(body,line,-2);a.gap(body,8);
    }
}
