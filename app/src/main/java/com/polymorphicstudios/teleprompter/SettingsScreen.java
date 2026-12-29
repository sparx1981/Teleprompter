package com.polymorphicstudios.teleprompter;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.util.function.*;

/** Full-screen, script-scoped settings. Phone categories navigate; expanded windows keep a rail. */
final class SettingsScreen {
    static final String[] TITLES={"Pacing","Appearance","Speakers & rehearsal","Display & hardware","Presets & defaults"};
    static final String[] DESC={"Speed, countdown and speech tracking","Text, themes and reading guide","Cast, roles, voices and photos","Mirroring and reader controls","Reusable reading preferences"};
    final MainActivity a;final Script s;final Runnable done;final String context;
    int page=-1,previewMode=0,previewSpeaker=0;boolean fallback,advancedAssignments,remoteTest,preparing;
    int appearanceScope=-1;FrameLayout appearancePreview;final String originalAppearance,originalOverrides;
    LinearLayout body;ScrollView scroll;TextView micStatus,micButton,remoteStatus,prepStatus,prepButton;VoiceGate mic;OfflineSpeech recognition;boolean heard;String micMessage="Microphone not tested";long micDeadline;boolean microphoneActive;
    final Handler handler=new Handler(Looper.getMainLooper());
    SettingsScreen(MainActivity a,Script s,Runnable done,String context){this.a=a;this.s=s;this.done=done;this.context=context;originalAppearance=AppearanceProfiles.capture(s);originalOverrides=s.appearanceOverrides;previewMode=context.equals("Recording")?2:context.equals("Rehearsal")?1:0;}
    boolean active(){return a.settingsScreen==this&&"settings".equals(a.screen);}
    boolean global(){return context.equals("Future scripts");}
    void save(){if(global()){SettingsConfig.saveDefaults(a.setupProfile,s);GlobalSettings.persist(a);}else a.save();}
    final Runnable delayedSave=this::save;
    void scheduleSave(){handler.removeCallbacks(delayedSave);handler.postDelayed(delayedSave,250);}
    boolean wide(){return !global()&&SettingsConfig.tablet((int)(a.windowWidth()/Math.max(1f,a.getResources().getConfiguration().fontScale)),a.windowHeight());}
    void show(){
        if(!active())return;
        boolean wide=wide();
        a.base("settings");LinearLayout root=a.root;
        LinearLayout header=a.row();header.addView(a.quietButton(page>=0&&!wide?"Back":"Close",this::back));a.gap(header,8);
        LinearLayout title=a.col();a.add(title,a.heading(page>=0&&!wide?TITLES[page]:"Script settings",22),-2);TextView name=a.text(global()?"Future scripts only":s.title+" · "+context,12,MainActivity.MUTED);name.setMaxLines(2);a.add(title,name,-2);a.weighted(header,title);a.add(root,header,-2);a.gap(root,8);
        a.add(root,a.text(global()?"Saved automatically · existing scripts unchanged":"Saved automatically · this script only",13,MainActivity.MINT),-2);a.gap(root,12);
        LinearLayout content=wide?a.row():a.col();content.setGravity(Gravity.TOP);root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        if(wide){if(page<0)page=0;ScrollView navScroll=new ScrollView(a);LinearLayout nav=a.col();navScroll.addView(nav);for(int i=0;i<TITLES.length;i++){final int index=i;TextView tab=a.action(TITLES[i],page==i,page!=i,()->navigate(index));tab.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);tab.setSelected(page==i);a.add(nav,tab,-2);a.gap(nav,6);}content.addView(navScroll,new LinearLayout.LayoutParams(a.d(a.windowWidth()>=900?225:180),-1));a.gap(content,16);}
        LinearLayout work=a.col();content.addView(work,wide?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(-1,0,1));if(page==1)buildAppearancePreview(work);
        scroll=new ScrollView(a);scroll.setFillViewport(false);body=a.col();body.setPadding(0,0,a.d(4),a.d(16));scroll.addView(body);work.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(page<0){for(int i=0;i<TITLES.length;i++){final int index=i;choice(body,TITLES[i],DESC[i],false,()->navigate(index),false);}}
        else{if(wide){a.add(body,a.heading(TITLES[page],25),-2);a.gap(body,8);}switch(page){case 0:pacing();break;case 1:appearance();break;case 2:speakers();break;case 3:hardware();break;case 4:advanced();break;}}
        a.gap(root,8);a.add(root,a.button("Done",true,this::finish),-2);
    }
    void navigate(int p){stopMic();remoteTest=false;if(a.partnerVoice!=null)a.partnerVoice.stop();preparing=false;page=p;show();}
    void refresh(){if(!active())return;int y=scroll==null?0:scroll.getScrollY();show();scroll.post(()->{if(active())scroll.scrollTo(0,y);});}
    void back(){if(global()){finish();return;}if(page>=0&&!wide()){navigate(-1);}else finish();}
    void finish(){stop();save();a.settingsScreen=null;done.run();}
    void stop(){handler.removeCallbacks(delayedSave);save();stopMic();remoteTest=false;if(a.partnerVoice!=null)a.partnerVoice.stop();preparing=false;}
    void section(String name){a.sectionHeading(body,name);}
    void hint(String message){a.add(body,a.text(message,13,MainActivity.MUTED),-2);a.gap(body,8);}
    void choice(LinearLayout host,String title,String description,boolean selected,Runnable action,boolean selectable){
        LinearLayout row=a.row();row.setPadding(a.d(12),a.d(10),a.d(12),a.d(10));row.setMinimumHeight(a.d(56));row.setBackground(a.controlBackground(false,false));
        LinearLayout info=a.col();a.add(info,a.heading(title,16),-2);if(!description.isEmpty()){a.gap(info,4);a.add(info,a.text(description,13,MainActivity.MUTED),-2);}a.weighted(row,info);a.gap(row,8);
        if(selectable){RadioButton indicator=new RadioButton(a);indicator.setChecked(selected);indicator.setClickable(false);indicator.setFocusable(false);indicator.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(indicator,new LinearLayout.LayoutParams(a.d(40),a.d(48)));}else row.addView(a.text("›",24,MainActivity.MINT));
        row.setFocusable(true);row.setClickable(true);row.setSelected(selected);row.setContentDescription(title+". "+description+(selectable?(selected?". Selected":". Not selected"):""));row.setOnClickListener(v->action.run());a.add(host,row,-2);a.gap(host,8);
    }
    void slider(LinearLayout host,String label,int min,int max,int value,String unit,IntConsumer change,boolean exact){
        LinearLayout line=a.row();a.weighted(line,a.heading(label,14));TextView number=a.quietButton(value+unit,()->{});number.setContentDescription("Enter "+label+" value");if(exact){line.addView(number);}else {number=a.text(value+unit,14,MainActivity.MINT);line.addView(number);}final TextView shown=number;a.add(host,line,-2);
        SeekBar bar=new SeekBar(a);bar.setMax(max-min);bar.setProgress(value-min);bar.setContentDescription(label+", "+value+unit);bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int progress,boolean user){int n=progress+min;shown.setText(n+unit);bar.setContentDescription(label+", "+n+unit);if(user){change.accept(n);scheduleSave();}}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){save();}});a.add(host,bar,48);a.gap(host,6);
        if(exact)shown.setOnClickListener(v->{EditText edit=a.field(label,Integer.toString(bar.getProgress()+min),false);edit.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);AlertDialog dialog=new AlertDialog.Builder(a).setTitle(label).setMessage("Enter "+min+"–"+max+unit).setView(edit).setNegativeButton("Cancel",null).setPositiveButton("Apply",null).create();dialog.setOnShowListener(d->dialog.getButton(-1).setOnClickListener(w->{try{int n=Integer.parseInt(edit.getText().toString());if(n<min||n>max)throw new NumberFormatException();bar.setProgress(n-min);change.accept(n);save();dialog.dismiss();}catch(Exception e){edit.setError("Enter a value between "+min+" and "+max);}}));dialog.show();});
    }
    void pacing(){
        hint("Applies to presenting, rehearsing and recording. Floating mode uses fixed speed.");
        String[] labels=PacingMode.LABELS,desc=PacingMode.DETAILS;
        for(int i=0;i<3;i++){int n=i;choice(body,labels[i],desc[i],s.speechMode==i,()->{stopMic();s.speechMode=n;s.voice=n==1;save();refresh();},true);}
        if(s.speechMode!=2||fallback)slider(body,s.speechMode==2?"Fallback reading speed":"Reading speed",40,300,s.wpm," WPM",v->s.wpm=v,true);
        if(s.speechMode==2){a.add(body,a.quietButton(fallback?"Hide fallback settings":"Advanced pacing settings",()->{fallback=!fallback;refresh();}),-2);if(fallback)hint("Used only if speech recognition is unavailable, or in floating mode.");}
        slider(body,"Start countdown",0,10,s.countdown," sec",v->s.countdown=v,true);
        section("Microphone check");hint("Read a few words aloud. The test ends automatically after 30 seconds.");
        micStatus=a.text(micMessage,14,MainActivity.MUTED);micStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);a.add(body,micStatus,-2);
        micButton=a.button(microphoneActive?"Stop microphone test":"Test microphone",false,()->{if(microphoneActive)stopMic();else testMic();});a.add(body,micButton,-2);
    }
    void testMic(){
        if(a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){a.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},36);return;}
        stopMic();microphoneActive=true;heard=false;micDeadline=SystemClock.elapsedRealtime()+30000;micButton.setText("Stop microphone test");setMic("Starting microphone…");
        if(s.speechMode==2){recognition=new OfflineSpeech(a,new OfflineSpeech.Listener(){public void status(String status,boolean error){if(!microphoneActive||!active())return;setMic(error?"Speech recognition unavailable. Check microphone access and free storage.":status);if(error){stopMic();return;}if(status.equals("Offline speech ready")&&recognition!=null)recognition.listen(true);}public void words(String words,boolean end,int gen){if(microphoneActive&&!words.trim().isEmpty()){heard=true;setMic("Recognised: "+words);}}});}
        else{mic=new VoiceGate();if(!mic.start(a)){setMic("Microphone unavailable. Check Android permissions.");stopMic();return;}setMic("Listening · speak now");}
        handler.post(micTick);
    }
    final Runnable micTick=new Runnable(){public void run(){if(!microphoneActive||!active())return;if(SystemClock.elapsedRealtime()>=micDeadline){stopMic();return;}if(mic!=null){if(mic.speaking){heard=true;setMic("Voice detected");}else setMic(heard?"Voice detected earlier · listening":"Listening · speak now");}handler.postDelayed(this,250);}};
    void setMic(String message){micMessage=message;if(micStatus!=null&&!message.contentEquals(micStatus.getText()))micStatus.setText(message);}
    void stopMic(){boolean was=microphoneActive;microphoneActive=false;handler.removeCallbacks(micTick);if(mic!=null){mic.stop();mic=null;}if(recognition!=null){recognition.close();recognition=null;}if(was){if(heard)setMic("Test complete · speech detected");else if(!micMessage.contains("unavailable"))setMic("Test ended · speech not yet verified");}if(micButton!=null)micButton.setText("Test microphone");}
    void permission(boolean granted){if(active()&&page==0){if(granted)testMic();else setMic("Microphone permission denied. Enable it in Android settings to test speech.");}}
    Script sample(){
        Script source;try{source=previewMode==1?Script.from(s.json()):s.liveCopy();}catch(Exception e){source=new Script();}
        AppearanceProfiles.applyMode(source,s,previewMode);
        if(source.text.trim().isEmpty())source.text="Speak naturally. Take your time. Look towards your audience.";
        if(source.text.length()>900){Dialogue d=new Dialogue(source.text);StringBuilder b=new StringBuilder();int n=0;Set<String> seen=new HashSet<>();for(Dialogue.Turn t:d.turns)if(t.end>t.start&&seen.add(t.name)&&n++<3){b.append("[SPEAKER: ").append(t.name).append("]\n").append(source.text.substring(t.start,Math.min(t.end,t.start+160))).append("\n\n");}if(b.length()>0){source.text=b.toString();source.styles="[]";}else source.text=source.text.substring(0,900);}
        source.progress=0;Script demo=RichText.presentation(source,previewMode!=1);demo.progress=0;demo.speechMode=0;if(previewMode==2)demo.color=SettingsConfig.recordingTheme(source.color);return demo;
    }
    void buildAppearancePreview(LinearLayout host){
        LinearLayout bar=a.row();a.weighted(bar,a.quietButton("Preview: "+AppearanceProfiles.NAMES[previewMode]+(AppearanceProfiles.has(s,previewMode)?" · Custom":"")+" ▾",()->new AlertDialog.Builder(a).setTitle("Preview reader mode").setItems(AppearanceProfiles.NAMES,(d,i)->{previewMode=i;refresh();}).setNegativeButton("Cancel",null).show()));bar.addView(a.quietButton("Expand",()->{PromptView p=new PromptView(a,sample());p.previewOnly();p.transparent=previewMode==2;AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Reading preview").setView(p).setPositiveButton("Close",null).create();dialog.show();dialog.getWindow().setLayout(-1,a.d(Math.min(620,a.windowHeight()-64)));}));a.add(host,bar,-2);
        appearancePreview=new FrameLayout(a);a.add(host,appearancePreview,Math.max(76,Math.min(160,a.windowHeight()/5)));paintAppearance();a.gap(host,8);
    }
    void paintAppearance(){if(appearancePreview==null)return;appearancePreview.removeAllViews();Script demo=sample();PromptView preview=new PromptView(a,demo);preview.transparent=previewMode==2;preview.previewOnly();appearancePreview.setBackgroundColor(previewMode==2?0xff52626a:Color.BLACK);appearancePreview.addView(preview,new FrameLayout.LayoutParams(-1,-1));if(previewSpeaker>0&&!demo.speakerRanges.isEmpty()){ArrayList<Integer> starts=new ArrayList<>();for(SpeakerColors.Range r:demo.speakerRanges)if(r.name)starts.add(r.start);if(!starts.isEmpty())preview.restoreChar(starts.get((previewSpeaker-1)%starts.size()));}}
    void changedAppearance(Script e){if(appearanceScope>=0)AppearanceProfiles.save(s,appearanceScope,e);scheduleSave();if(appearancePreview!=null&&appearancePreview.getChildCount()>0){PromptView p=(PromptView)appearancePreview.getChildAt(0);AppearanceProfiles.apply(p.s,AppearanceProfiles.capture(s));AppearanceProfiles.applyMode(p.s,s,previewMode);if(previewMode==2)p.s.color=SettingsConfig.recordingTheme(p.s.color);p.rebuild();}else paintAppearance();}
    void appearance(){
        final Script e=appearanceScope<0?s:AppearanceProfiles.effective(s,appearanceScope);
        hint(global()?"New scripts share this appearance across all modes.":appearanceScope<0?"Editing shared appearance. Custom modes keep their own appearance.":"Editing "+AppearanceProfiles.NAMES[appearanceScope]+" only.");
        if(!global()){a.add(body,a.button("Edit: "+(appearanceScope<0?"Shared appearance":AppearanceProfiles.NAMES[appearanceScope])+" ▾",false,()->new AlertDialog.Builder(a).setTitle("Appearance editing scope").setItems(new String[]{"Shared appearance (all modes without overrides)","Present only","Rehearse only","Record only"},(d,i)->{appearanceScope=i-1;if(appearanceScope>=0){previewMode=appearanceScope;if(!AppearanceProfiles.has(s,appearanceScope))AppearanceProfiles.save(s,appearanceScope,s);}save();refresh();}).setNegativeButton("Cancel",null).show()),-2);
            if(appearanceScope>=0)a.add(body,a.quietButton("Use shared appearance for this mode",()->{AppearanceProfiles.clear(s,appearanceScope);appearanceScope=-1;save();refresh();}),-2);
            else if(!"{}".equals(s.appearanceOverrides))a.add(body,a.quietButton("Apply shared appearance to all modes",()->new AlertDialog.Builder(a).setTitle("Remove custom appearances?").setMessage("All three modes will use shared appearance.").setNegativeButton("Cancel",null).setPositiveButton("Apply",(d,i)->{s.appearanceOverrides="{}";save();refresh();}).show()),-2);
            if(appearanceScope<0&&AppearanceProfiles.has(s,previewMode))hint("This preview uses a custom appearance; shared edits do not affect it.");
        }
        if(!s.cast().isEmpty())a.add(body,a.quietButton("Next speaker in preview",()->{previewSpeaker++;paintAppearance();}),-2);
        a.add(body,a.quietButton("Undo appearance changes",()->{AppearanceProfiles.apply(s,originalAppearance);s.appearanceOverrides=originalOverrides;appearanceScope=-1;save();refresh();}),-2);
        if(previewMode==2&&e.color==2)hint("Recording uses light text on a dark overlay for readability.");
        slider(body,"Text size",18,100,e.size," sp",v->{e.size=v;changedAppearance(e);},true);slider(body,"Line spacing",0,100,e.spacing,"%",v->{e.spacing=v;changedAppearance(e);},true);slider(body,"Text width",40,100,e.width,"%",v->{e.width=v;changedAppearance(e);},true);
        a.switcher(body,"Centre text",e.center,v->{e.center=v;changedAppearance(e);});section("Typeface");String[] fonts={"sans-serif","sans-serif-condensed","serif","monospace"};String[] labels={"Standard sans","Condensed","Serif","Monospace"};int current=Math.max(0,Arrays.asList(fonts).indexOf(e.font));a.radioOptions(body,labels,current,v->{e.font=fonts[v];changedAppearance(e);save();});
        section("Reading theme");LinearLayout themes=a.compactActions()?a.col():a.row();for(int i=0;i<3;i++){int n=i;if(i>0)a.gap(themes,6);LinearLayout tile=a.col();tile.setPadding(a.d(5),a.d(5),a.d(5),a.d(5));tile.setBackground(a.controlBackground(e.color==i,false));TextView aa=a.heading("Aa",28);aa.setGravity(Gravity.CENTER);aa.setTextColor(SpeakerColors.foreground(i));aa.setBackground(a.shape(i==2?0xfff7f4eb:0xff080a0d,8));a.add(tile,aa,56);TextView name=a.text(new String[]{"Dark","Amber","Light"}[i],13,e.color==i?MainActivity.palette.onAccent:MainActivity.INK);name.setGravity(Gravity.CENTER);a.add(tile,name,-2);tile.setFocusable(true);tile.setClickable(true);tile.setSelected(e.color==i);tile.setContentDescription(new String[]{"Dark","Amber","Light"}[i]+" reading theme"+(e.color==i?", selected":""));tile.setOnClickListener(v->{e.color=n;changedAppearance(e);refresh();});if(a.compactActions())a.add(themes,tile,-2);else a.weighted(themes,tile);}a.add(body,themes,-2);
        section("Reading guide");a.switcher(body,"Show reading eye-line",e.guide,v->{e.guide=v;changedAppearance(e);refresh();});if(e.guide){slider(body,"Eye-line position",20,70,e.focus,"%",v->{e.focus=v;changedAppearance(e);},true);slider(body,"Guide thickness",1,3,e.guideWeight,"",v->{e.guideWeight=v;changedAppearance(e);},false);}
        if(!e.cast().isEmpty()){section("Speaker appearance");a.radioOptions(body,new String[]{"Standard theme","Speaker names only","Speaker dialogue only","Names and dialogue"},e.speakerColors,v->{e.speakerColors=v;save();changedAppearance(e);});a.switcher(body,"Show speaker photos",e.showSpeakerPhotos,v->{e.showSpeakerPhotos=v;changedAppearance(e);paintAppearance();});}
    }
    void speakers(){
        hint("Rehearsal only. Live presentation always displays every speaker’s lines and never plays Studio voices.");
        ArrayList<String> cast=s.cast();if(cast.isEmpty()){a.add(body,a.heading("Solo script",19),-2);hint("No speaker labels found. Add a speaker if your script contains dialogue. Insert their tag in the editor.");a.add(body,a.button("Add speaker",false,()->a.addCastSpeaker(s,this::refresh)),-2);return;}
        if(s.spokenMode==SpokenParts.LEGACY){if(s.partnerSpeak&&!s.practiceRole.isEmpty()){s.spokenMode=SpokenParts.SPECIFIC;s.spokenExclusions=SpokenParts.set("[]",s.practiceRole,false);}else s.spokenMode=SpokenParts.NONE;save();}
        int scenario=SettingsConfig.scenario(s);
        String[] modes={"Everyone reads their own lines","Practise my lines only","Practise with Studio voices"};String[] descriptions={"All dialogue is displayed for people to read.","Focus on a single speaker; optionally see context cues.","Assign app-spoken dialogue and rehearse your own parts."};
        for(int i=0;i<3;i++){int n=i;choice(body,modes[i],descriptions[i],scenario==i,()->{SettingsConfig.switchScenario(s,n);save();refresh();},true);}
        if(scenario==1){a.add(body,a.button("I am: "+s.practiceRole,false,()->new AlertDialog.Builder(a).setTitle("Which speaker are you?").setItems(cast.toArray(new String[0]),(d,i)->{s.practiceRole=cast.get(i);s.rememberedRole=s.practiceRole;save();refresh();}).setNegativeButton("Cancel",null).show()),-2);a.switcher(body,"Show other speakers as context cues",s.partnerCues,v->s.partnerCues=v);}
        if(scenario==2){
            int app=0,human=0;for(String name:cast)if(CastEditing.passages(s,name)>0){if(SpokenParts.speaks(s.spokenMode,s.spokenExclusions,name))app++;else human++;}
            a.add(body,a.text(human+" human speakers · "+app+" app speakers with dialogue",15,MainActivity.MINT),-2);if(human==0&&app>0)hint("All named dialogue is assigned to the app. Untagged opening text remains human. Turn off an assignment to practise your own lines.");
            a.add(body,a.quietButton(advancedAssignments?"Hide assignment options":"Advanced speaker assignments",()->{advancedAssignments=!advancedAssignments;refresh();}),-2);
            if(advancedAssignments){a.radioOptions(body,new String[]{"None · people read","All · application reads","Specific speakers"},Math.max(0,s.spokenMode),v->{if(v==0)SettingsConfig.switchScenario(s,0);else s.spokenMode=v;save();refresh();});}
        }
        section("Cast · "+cast.size());a.add(body,a.button("Add speaker",false,()->a.addCastSpeaker(s,this::refresh)),-2);a.gap(body,8);
        for(String name:cast){LinearLayout card=a.col();card.setBackground(a.outlined(MainActivity.PANEL));card.setPadding(a.d(12),a.d(10),a.d(12),a.d(12));
            LinearLayout row=a.row();android.graphics.Bitmap bitmap=SpeakerPhotos.read(a,s,name);if(bitmap!=null){ImageView photo=new ImageView(a);photo.setImageBitmap(bitmap);photo.setScaleType(ImageView.ScaleType.CENTER_CROP);photo.setContentDescription("Photo of "+name);photo.setBackground(a.shape(MainActivity.PANEL,24));photo.setClipToOutline(true);row.addView(photo,new LinearLayout.LayoutParams(a.d(44),a.d(44)));}else{TextView initial=a.heading(name.substring(0,1).toUpperCase(Locale.ROOT),20);initial.setGravity(Gravity.CENTER);initial.setTextColor(MainActivity.BG);initial.setBackground(a.shape(SpeakerColors.color(s,name),24));row.addView(initial,new LinearLayout.LayoutParams(a.d(44),a.d(44)));}a.gap(row,10);LinearLayout info=a.col();a.add(info,a.heading(name,18),-2);int passages=CastEditing.passages(s,name);a.add(info,a.text(passages==0?"No assigned lines · add a tag in editor":CastEditing.words(s,name)+" words · "+passages+" passages",12,MainActivity.MUTED),-2);a.weighted(row,info);TextView more=a.quietButton("Manage",()->{});more.setContentDescription("Manage "+name);more.setOnClickListener(v->a.menu(more,new String[]{"Rename speaker","Remove speaker","Speaker colour"},i->{if(i==0)rename(name);else if(i==1)remove(name);else colour(name);}));row.addView(more);a.add(card,row,-2);
            if(scenario==2){boolean reads=SpokenParts.speaks(s.spokenMode,s.spokenExclusions,name);a.switcher(card,"Application reads "+name+"’s lines",reads,v->{if(s.spokenMode==SpokenParts.ALL){s.spokenMode=SpokenParts.SPECIFIC;s.spokenExclusions="[]";}s.spokenExclusions=SpokenParts.set(s.spokenExclusions,name,v);refresh();});if(reads){a.add(card,a.text(VoicePicker.label(a,s.voiceChoice(name)),13,MainActivity.MUTED),-2);LinearLayout controls=a.row();a.weighted(controls,a.button("Choose voice",false,()->chooseVoice(name)));a.gap(controls,6);a.weighted(controls,a.button("Preview",false,()->{cancelAudioIfPreparing();a.partner().preview(s.voiceChoice(name),name,()->a.toast("Preview complete"),a::toast);}));a.add(card,controls,-2);}}
            LinearLayout tools=a.row();a.weighted(tools,a.quietButton(bitmap==null?"Add photo":"Change photo",()->a.chooseSpeakerPhoto(s,name,this::refresh)));a.gap(tools,4);a.weighted(tools,a.quietButton("Colour",()->colour(name)));a.add(card,tools,-2);a.add(body,card,-2);a.gap(body,10);
        }
        if(scenario==2){section("Rehearsal audio");audioPreparation();}
    }
    void cancelAudioIfPreparing(){if(preparing){a.partner().stop();preparing=false;if(prepStatus!=null)prepStatus.setText("Preparation stopped");if(prepButton!=null)prepButton.setText("Prepare rehearsal audio");}}
    void chooseVoice(String name){cancelAudioIfPreparing();a.choosePartnerVoice(s,name,this::refresh);}
    void rename(String name){EditText edit=a.field("Speaker name",name,false);AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Rename "+name).setMessage("Updates speaker tags, voice, photo and rehearsal assignment.").setView(edit).setNegativeButton("Cancel",null).setPositiveButton("Rename",null).create();dialog.setOnShowListener(d->dialog.getButton(-1).setOnClickListener(v->{String next=edit.getText().toString().trim();if(next.isEmpty()||!CastEditing.edit(s,name,next)){edit.setError("Enter a unique speaker name");return;}save();dialog.dismiss();refresh();}));dialog.show();}
    void remove(String name){int n=CastEditing.passages(s,name);new AlertDialog.Builder(a).setTitle("Remove "+name+"?").setMessage(n>0?"This removes "+n+" dialogue passages from this script. A separate backup of the original script will be created first.":"Remove this unused speaker and their preferences?").setNegativeButton("Cancel",null).setPositiveButton("Remove",(d,w)->{if(n>0)try{a.scripts.add(s.revisionBackup());}catch(Exception e){a.toast("Could not create backup; nothing removed.");return;}CastEditing.edit(s,name,"");save();refresh();}).show();}
    void colour(String name){LinearLayout box=a.col();a.add(box,a.button("Automatic colour",false,()->{}),-2);AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Colour for "+name).setView(box).setNegativeButton("Cancel",null).create();box.getChildAt(0).setOnClickListener(v->{SpeakerColors.set(s,name,-1);save();dialog.dismiss();refresh();});for(int row=0;row<3;row++){LinearLayout line=a.row();for(int x=0;x<4;x++){int i=row*4+x;TextView sw=a.button("Aa",false,()->{SpeakerColors.set(s,name,i);save();dialog.dismiss();refresh();});sw.setBackground(a.shape(SpeakerColors.DARK[i],8));sw.setTextColor(0xff101318);sw.setContentDescription("Speaker colour "+(i+1)+(SpeakerColors.index(s,name)==i?", selected":""));if(x>0)a.gap(line,6);a.weighted(line,sw);}a.add(box,line,-2);a.gap(box,6);}dialog.show();}
    void hardware(){
        hint("Use these controls for your phone, tablet or reflective teleprompter glass.");
        FrameLayout host=new FrameLayout(a);a.add(body,host,140);Script rig=new Script();rig.text="Reading direction →\nTop of page";rig.size=25;rig.mirror=s.mirror;rig.flip=s.flip;PromptView pv=new PromptView(a,rig);pv.previewOnly();host.addView(pv,new FrameLayout.LayoutParams(-1,-1));
        a.switcher(body,"Horizontal mirror (reflective glass)",s.mirror,v->{s.mirror=v;rig.mirror=v;pv.invalidate();});a.switcher(body,"Vertical flip (inverted mount)",s.flip,v->{s.flip=v;rig.flip=v;pv.invalidate();});
        section("Reader controls");a.switcher(body,"Hide unused controls",s.hideUnusedControls,v->s.hideUnusedControls=v);hint("WPM buttons are hidden while following spoken words. They return if recognition falls back to fixed speed.");
        a.switcher(body,"Loop rehearsal at end",s.loop,v->s.loop=v);hint("Rehearsal and recording only. Live presentations end normally.");
        section("Bluetooth or keyboard remote");a.switcher(body,"Enable remote shortcuts",s.remoteKeys,v->s.remoteKeys=v);hint("Play/pause: Space, Enter or media play/pause. Pace: volume or left/right. Scroll: up/down or Page Up/Down.");remoteStatus=a.text("Remote not tested",13,MainActivity.MUTED);a.add(body,remoteStatus,-2);a.add(body,a.button("Test remote buttons",false,()->{remoteTest=!remoteTest;remoteStatus.setText(remoteTest?"Press a remote button. Back or Done ends the test.":"Remote test ended");}),-2);
    }
    boolean remote(KeyEvent key){if(!remoteTest||key.getKeyCode()==KeyEvent.KEYCODE_BACK)return false;if(key.getAction()==KeyEvent.ACTION_DOWN&&remoteStatus!=null)remoteStatus.setText("Received: "+KeyEvent.keyCodeToString(key.getKeyCode()).replace("KEYCODE_","").replace('_',' '));return true;}
    void audioPreparation(){
        Script demo=RichText.presentation(s,false);ArrayList<String[]> parts=StudioDialogue.parts(s,new ScriptTokens(demo.text));if(parts.isEmpty()){hint("No Studio dialogue assigned to the application.");return;}
        NeuralVoice engine=a.partner().neural;int cached=engine.cachedCount(parts);
        prepStatus=a.text(preparing?"Preparing rehearsal audio…":cached==parts.size()?"Ready to rehearse · "+cached+" lines ready to play":cached+" of "+parts.size()+" lines ready to play",14,MainActivity.MUTED);prepStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);a.add(body,prepStatus,-2);
        hint("Optional: generate partner lines before rehearsal for smoother playback. Changes to dialogue or voices need new audio.");
        prepButton=a.button(preparing?"Cancel preparation":"Prepare rehearsal audio",false,()->{if(preparing){engine.stop();preparing=false;refresh();return;}preparing=true;prepButton.setText("Cancel preparation");engine.prepare(parts,message->{if(active()&&prepStatus!=null)prepStatus.setText(message);},result->{preparing=false;if(active()){if(prepStatus!=null)prepStatus.setText(result);if(prepButton!=null)prepButton.setText("Prepare again");}});});a.add(body,prepButton,-2);
    }
    void advanced(){
        hint(global()?"Apply a preset to future scripts only, or save your current defaults as a named preset.":"Presets change reading and appearance only. Script text, progress, speaker roles, voices and photos remain untouched. Custom mode appearances remain unless you clear them in Appearance.");
        if(!global()){section("Default script settings");
        a.add(body,a.button("Restore default script settings",false,()->new AlertDialog.Builder(a).setTitle("Reset reading settings?").setMessage("Restore pacing, appearance and hardware options from your default script settings.").setNegativeButton("Cancel",null).setPositiveButton("Reset",(d,w)->{SettingsConfig.reset(s,a.setupProfile);save();refresh();}).show()),-2);
        a.gap(body,8);a.add(body,a.button("Use these settings for future scripts",false,()->{SettingsConfig.saveDefaults(a.setupProfile,s);try{a.getPreferences(0).edit().putString("setupProfile",a.setupProfile.json().toString()).apply();a.toast("Defaults saved for future scripts only.");}catch(Exception e){a.toast("Unable to save defaults");}}),-2);
        }
        section("Reading presets");String[] names={"Stage presentation","Video recording","Dialogue rehearsal","Mirror rig"};for(int i=0;i<names.length;i++){final int n=i;choice(body,names[i],new String[]{"Voice follow, large text, no mirroring","Camera-friendly white text and fixed pace","Fixed pace with rehearsal looping","Horizontal mirroring for glass"}[i],false,()->{Script preset=new Script();if(n==0){preset.speechMode=2;preset.size=48;}if(n==1){preset.size=28;preset.color=0;}if(n==2)preset.loop=true;if(n==3)preset.mirror=true;confirmPreset(names[n],SettingsConfig.capture(preset));},false);}
        JSONObject custom;try{custom=new JSONObject(a.getPreferences(0).getString("readingPresets","{}"));}catch(Exception e){custom=new JSONObject();}final JSONObject presets=custom;for(Iterator<String> it=presets.keys();it.hasNext();){String name=it.next();LinearLayout row=a.row();a.weighted(row,a.button(name,false,()->confirmPreset(name,presets.optString(name))));row.addView(a.quietButton("Delete",()->new AlertDialog.Builder(a).setTitle("Delete preset?").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{presets.remove(name);a.getPreferences(0).edit().putString("readingPresets",presets.toString()).apply();refresh();}).show()));a.add(body,row,-2);a.gap(body,6);}
        a.add(body,a.button("Save current settings as preset",false,()->{EditText edit=a.field("Preset name","",false);AlertDialog dlg=new AlertDialog.Builder(a).setTitle("Save preset").setView(edit).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();dlg.setOnShowListener(d->dlg.getButton(-1).setOnClickListener(v->{String name=edit.getText().toString().trim();if(name.isEmpty()||name.length()>50||presets.has(name)){edit.setError("Enter a unique name up to 50 characters");return;}try{presets.put(name,SettingsConfig.capture(s));a.getPreferences(0).edit().putString("readingPresets",presets.toString()).apply();dlg.dismiss();refresh();}catch(Exception e){a.toast("Could not save preset");}}));dlg.show();}),-2);
    }
    void confirmPreset(String name,String value){new AlertDialog.Builder(a).setTitle("Apply "+name+"?").setMessage(global()?"Only default reading preferences for future scripts will change.":"Your current reading preferences will change. Script text and cast assignments stay unchanged.").setNegativeButton("Cancel",null).setPositiveButton("Apply",(d,w)->{SettingsConfig.apply(s,value);save();refresh();}).show();}
}
