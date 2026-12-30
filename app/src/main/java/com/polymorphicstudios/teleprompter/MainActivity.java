package com.polymorphicstudios.teleprompter;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;

public class MainActivity extends Activity {
    static AppPalette palette=new AppPalette(false);
    static int BG=palette.bg,PANEL=palette.panel,LINE=palette.line,INK=palette.ink,MUTED=palette.muted,MINT=palette.accent;
    int themePreference;
    void loadTheme(){themePreference=getPreferences(0).getInt("appTheme",AppPalette.SYSTEM);boolean night=(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;palette=new AppPalette(AppPalette.isLight(themePreference,night));BG=palette.bg;PANEL=palette.panel;LINE=palette.line;INK=palette.ink;MUTED=palette.muted;MINT=palette.accent;setTheme(palette.light?R.style.AppThemeLight:R.style.AppTheme);}
    void changeTheme(int mode){if(mode==themePreference)return;getPreferences(0).edit().putInt("appTheme",mode).apply();recreate();}
    boolean compactActions(){return UiLayout.compactActions(windowWidth(),getResources().getConfiguration().fontScale);}
    boolean practiceOrigin,practiceFromEditor;
    View paceControls,readerFixed;
    Runnable practiceBack;
    
    final ArrayList<Script> scripts=new ArrayList<>();
    final ExecutorService io=Executors.newSingleThreadExecutor();
    Script current; LinearLayout root, list; EditText titleEdit, bodyEdit; PromptView prompt; TextView play, stats, pace, recordStatus, slower, faster; SeekBar seek; boolean movingSeek, runLogged, recording;
    String pendingPhotoScript="",pendingPhotoName="";Runnable photoRefresh;
    String screen="library", query=""; int libraryFilter=0; long runStart; VoiceGate voice; android.hardware.Camera camera; android.media.MediaRecorder recorder; java.io.File recordingFile; boolean cameraMode, immersive, liveMode; LinearLayout readerControls; View readerHeader, readerHeaderGap, slowerGap, fasterGap, readerPanel, editorFooter; TextView speechStatus; TextView exitFull, recordInfo, reviewTake; long recordStarted;
    final Handler handler=new Handler(Looper.getMainLooper());
    final SyncController documentSync=new SyncController(this); Runnable analyticsBack; int memoryMode; long metricsSavedAt;
    SetupProfile setupProfile=new SetupProfile(); Onboarding onboarding; boolean launchIntentHandled=false;
    volatile OfflineSpeech offline; CaptureAudio recordedAudio; boolean finalisingTake; SpeechMatcher matcher; int speechRevision=-1; String speechState=""; boolean speechError, speechListening; PartnerVoice partnerVoice;
    @Override public void onCreate(Bundle state){
        loadTheme();super.onCreate(state);getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);load();setupProfile=SetupProfile.from(getPreferences(0).getString("setupProfile","{}"));
        if(state!=null){documentSync.pendingId=state.getString("pendingSyncId","");documentSync.pendingNew=state.getBoolean("pendingSyncNew");pendingPhotoScript=state.getString("pendingPhotoScript","");pendingPhotoName=state.getString("pendingPhotoName","");launchIntentHandled=state.getBoolean("launchIntentHandled");String id=state.getString("script");for(Script s:scripts)if(s.id.equals(id))current=s;}
        if(state!=null&&state.containsKey("walkthrough")){onboarding=new Onboarding(this,SetupProfile.from(state.getString("walkthrough")),state.getBoolean("firstSetup"),state.getInt("setupStep"));onboarding.show();}
        else if(state!=null&&state.getString("view","").equals("global"))GlobalSettings.show(this);else if(state!=null&&state.getString("view","").equals("practice")&&current!=null)practice(current,this::library);else if(state!=null&&state.getBoolean("settingsOpen")&&current!=null){Script restored=current;String context=state.getString("settingsContext","All reading modes");screen="settings";settingsScreen=new SettingsScreen(this,restored,()->{if(context.equals("Presentation"))reader(restored,false,true);else if(context.equals("Rehearsal"))reader(restored,false);else if(context.equals("Recording"))reader(restored,true);else editor(restored);},context);settingsScreen.page=state.getInt("settingsPage",-1);settingsScreen.show();}else if(state!=null&&current!=null&&state.getString("view","").equals("editor"))editor(current);
        else if(state!=null&&current!=null&&state.getString("view","").equals("reader")&&!state.getBoolean("restoreRecord")){Script restored=current;practiceOrigin=state.getBoolean("restorePractice");practiceBack=this::library;int memory=state.getInt("restoreMemory");reader(restored,false,state.getBoolean("restoreLive"),memory);int anchor=state.getInt("restoreAnchor",-1);if(memory>0&&anchor>=0&&prompt!=null)prompt.restoreChar(anchor);}
        else if(state!=null&&current!=null&&state.getString("view","").equals("analytics"))RehearsalHistory.show(this,current,this::library);
        else if(state!=null&&state.getString("view","").equals("speakerPrefs"))GlobalSettings.speakers(this);
        else if(state!=null&&state.getString("view","").equals("import"))importOptions();
        else if(state==null)splash();else afterSplash();
    }
    void splash(){
        base("splash");root.setBackgroundColor(BG);root.setPadding(0,0,0,0);
        long duration=Build.VERSION.SDK_INT>=26&&!android.animation.ValueAnimator.areAnimatorsEnabled()?550:getPreferences(0).getBoolean("setupComplete",false)?750:SplashLayout.DURATION_MS;
        SplashView view=new SplashView(this,duration);root.addView(view,new LinearLayout.LayoutParams(-1,-1));
        if(Build.VERSION.SDK_INT>=35){
            root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());view.setPadding(b.left,b.top,b.right,b.bottom);return i;});root.requestApplyInsets();
        }
        handler.postDelayed(()->{if(!isFinishing()&&"splash".equals(screen))afterSplash();},duration);
    }
    void afterSplash(){if(!getPreferences(0).getBoolean("setupComplete",false))startSetup(true);else{library();deliverLaunchIntent();}}
    void deliverLaunchIntent(){if(!launchIntentHandled){launchIntentHandled=true;handleIntent(getIntent());}}
    void startSetup(boolean first){
        stopSession();saveEditor();hideKeyboard();
        String profile=first?getPreferences(0).getString("setupDraft",getPreferences(0).getString("setupProfile","{}")):getPreferences(0).getString("setupProfile","{}");
        int step=first?getPreferences(0).getInt("setupDraftStep",0):0;
        onboarding=new Onboarding(this,SetupProfile.from(profile),first,step);onboarding.show();
    }
    void saveSetupDraft(SetupProfile p,int step,boolean first){if(first)try{getPreferences(0).edit().putString("setupDraft",p.json().toString()).putInt("setupDraftStep",step).apply();}catch(Exception ignored){}}
    void completeSetup(SetupProfile p,boolean first){
        if(partnerVoice!=null)partnerVoice.stop();onboarding=null;
        android.content.SharedPreferences.Editor preferences=getPreferences(0).edit();
        if(p!=null){setupProfile=p;try{preferences.putString("setupProfile",p.json().toString());}catch(Exception ex){toast("Could not save setup preferences.");}}
        if(first){
            String sampleId=getPreferences(0).getString("initialSetupSample","");
            if(p!=null&&!sampleId.isEmpty())for(Script s:scripts)p.personaliseStarter(s,sampleId);
            preferences.putBoolean("setupComplete",true).remove("setupDraft").remove("setupDraftStep").remove("initialSetupSample");
        }
        preferences.apply();save();library();deliverLaunchIntent();
        if(p!=null)toast("Default script settings saved. Existing scripts are unchanged.");
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);launchIntentHandled=false;if(!"onboarding".equals(screen)&&!"splash".equals(screen))deliverLaunchIntent();}
    void handleIntent(Intent i){if(i==null||!Intent.ACTION_SEND.equals(i.getAction()))return;CharSequence t=i.getCharSequenceExtra(Intent.EXTRA_TEXT);Uri uri=i.getParcelableExtra(Intent.EXTRA_STREAM);if(uri!=null){importFile(uri);return;}if(t!=null){String v=t.toString();if(v.trim().startsWith("https://")&&!v.trim().contains("\n")){linkDialog(v.trim());}else create("Shared script",v,"");}}
    @Override protected void onSaveInstanceState(Bundle b){saveEditor();save();if(current!=null)b.putString("script",current.id);b.putBoolean("restoreLive",liveMode);b.putBoolean("restoreRecord",cameraMode);b.putInt("restoreMemory",memoryMode);b.putInt("restoreAnchor",prompt!=null&&prompt.layout!=null?prompt.readingCharacter():-1);b.putBoolean("restorePractice",practiceOrigin);b.putString("view",settingsScreen!=null&&settingsScreen.global()&&"settings".equals(screen)?"global":screen);b.putBoolean("launchIntentHandled",launchIntentHandled);b.putString("pendingSyncId",documentSync.pendingId);b.putBoolean("pendingSyncNew",documentSync.pendingNew);if(settingsScreen!=null&&"settings".equals(screen)){b.putBoolean("settingsOpen",true);b.putString("settingsContext",settingsScreen.context);b.putInt("settingsPage",settingsScreen.page);}if(onboarding!=null&&("onboarding".equals(screen)||testing())){onboarding.captureNames();try{b.putString("walkthrough",onboarding.profile.json().toString());b.putBoolean("firstSetup",onboarding.first);b.putInt("setupStep",onboarding.step);}catch(Exception ignored){}}b.putString("pendingPhotoScript",pendingPhotoScript);b.putString("pendingPhotoName",pendingPhotoName);super.onSaveInstanceState(b);}
    void load(){try{JSONArray a=new JSONArray(getPreferences(0).getString("scripts","[]"));for(int i=0;i<a.length();i++)scripts.add(Script.from(a.getJSONObject(i)));}catch(Exception ignored){}
        if(!getPreferences(0).getBoolean("initialised",false)){Script s=Script.starter();scripts.add(s);getPreferences(0).edit().putString("initialSetupSample",s.id).apply();save();}
    }
    void save(){try{JSONArray a=new JSONArray();for(Script s:scripts)a.put(s.json());getPreferences(0).edit().putString("scripts",a.toString()).putBoolean("initialised",true).apply();}catch(Exception ex){toast("Could not save scripts");}}
    int d(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(d(radius));return g;}
    GradientDrawable outlined(int color){GradientDrawable g=shape(color,13);g.setStroke(d(1),LINE);return g;}
    TextView text(String v,int size,int color){TextView t=new TextView(this);t.setText(v);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);t.setFontFeatureSettings("kern");return t;}
    TextView heading(String v,int size){TextView t=text(v,size,INK);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
    int windowWidth(){return getResources().getConfiguration().screenWidthDp;}
    int windowHeight(){return getResources().getConfiguration().screenHeightDp;}
    Drawable controlBackground(boolean primary,boolean quiet){
        return controlBackground(primary,quiet,false);
    }
    Drawable controlBackground(boolean primary,boolean quiet,boolean danger){
        int fill=danger?palette.danger:primary?MINT:quiet?Color.TRANSPARENT:PANEL;
        GradientDrawable normal=shape(fill,10);if(!primary&&!quiet)normal.setStroke(d(1),palette.outline);
        GradientDrawable focused=shape(fill,10);focused.setStroke(d(2),primary||danger?palette.onAccent:MINT);
        StateListDrawable states=new StateListDrawable();states.addState(new int[]{-android.R.attr.state_enabled},shape(palette.disabled,10));states.addState(new int[]{android.R.attr.state_focused},focused);states.addState(new int[]{},normal);
        return new RippleDrawable(ColorStateList.valueOf(primary?0x33101318:(MINT&0x00ffffff)|0x30000000),states,shape(Color.WHITE,10));
    }
    TextView button(String v,boolean primary,Runnable r){return action(v,primary,false,r);}
    TextView quietButton(String v,Runnable r){return action(v,false,true,r);}
    TextView action(String v,boolean primary,boolean quiet,Runnable r){
        Button t=new Button(this);t.setText(v);t.setAllCaps(false);t.setTextSize(14);t.setTextColor(actionColors(primary,quiet));
        t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));t.setGravity(Gravity.CENTER);t.setPadding(d(12),d(8),d(12),d(8));
        t.setMinimumWidth(d(UiLayout.TOUCH));t.setMinWidth(d(UiLayout.TOUCH));t.setMinimumHeight(d(UiLayout.TOUCH));t.setMinHeight(d(UiLayout.TOUCH));
        t.setStateListAnimator(null);t.setBackgroundTintList(null);t.setBackground(controlBackground(primary,quiet));t.setOnClickListener(x->r.run());return t;
    }
    Drawable filterBackground(boolean chosen){GradientDrawable shape=shape(chosen?palette.selected:Color.TRANSPARENT,10);if(chosen)shape.setStroke(d(1),MINT);GradientDrawable focus=shape(chosen?palette.selected:Color.TRANSPARENT,10);focus.setStroke(d(2),MINT);StateListDrawable state=new StateListDrawable();state.addState(new int[]{android.R.attr.state_focused},focus);state.addState(new int[]{},shape);return new RippleDrawable(ColorStateList.valueOf((MINT&0xffffff)|0x30000000),state,shape(Color.WHITE,10));}
    ColorStateList actionColors(boolean primary,boolean quiet){return new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{palette.disabledInk,primary?palette.onAccent:quiet?MINT:INK});}
    ImageButton iconButton(int resource,String label,Runnable click){ImageButton b=new ImageButton(this);b.setImageResource(resource);b.setImageTintList(ColorStateList.valueOf(MUTED));b.setBackground(controlBackground(false,true));b.setPadding(d(12),d(12),d(12),d(12));b.setMinimumWidth(d(48));b.setMinimumHeight(d(48));b.setContentDescription(label);b.setOnClickListener(v->click.run());return b;}
    void utility(LinearLayout parent,int resource,String label,Runnable click){parent.addView(iconButton(resource,label,click),new LinearLayout.LayoutParams(d(48),d(48)));}
    void prominent(TextView v){v.setMinHeight(d(56));v.setTextSize(16);}
    void actionRow(LinearLayout parent,View... items){LinearLayout group=compactActions()?col():row();for(int i=0;i<items.length;i++){if(i>0)gap(group,8);if(group.getOrientation()==LinearLayout.VERTICAL)add(group,items[i],-2);else weighted(group,items[i]);}add(parent,group,-2);}
    void option(LinearLayout host,String title,String detail,Runnable click){LinearLayout item=row();item.setPadding(d(14),d(12),d(14),d(12));item.setMinimumHeight(d(64));item.setBackground(controlBackground(false,false));LinearLayout words=col();add(words,heading(title,16),-2);gap(words,3);add(words,text(detail,13,MUTED),-2);weighted(item,words);gap(item,8);item.addView(text("›",24,MUTED));item.setContentDescription(title+". "+detail);item.setFocusable(true);item.setOnClickListener(v->click.run());add(host,item,-2);gap(host,8);}
    LinearLayout pageBody(String name,String title,String subtitle,Runnable back){stopSession();saveEditor();base(name);LinearLayout top=row();top.addView(quietButton("Back",back));gap(top,8);weighted(top,heading(title,23));add(root,top,-2);if(!subtitle.isEmpty()){gap(root,4);add(root,text(subtitle,13,MUTED),-2);}gap(root,16);ScrollView scroll=new ScrollView(this);LinearLayout body=col();body.setPadding(0,0,0,d(12));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));return body;}
    void sectionHeading(LinearLayout box,String title){gap(box,UiLayout.SECTION);add(box,heading(title,18),-2);gap(box,UiLayout.GAP);}
    void menu(View anchor,String[] names,java.util.function.IntConsumer selected){
        PopupMenu menu=new PopupMenu(this,anchor);for(int i=0;i<names.length;i++)menu.getMenu().add(0,i,i,names[i]);menu.setOnMenuItemClickListener(i->{selected.accept(i.getItemId());return true;});menu.show();
    }
    void add(LinearLayout parent,View v,int height){parent.addView(v,new LinearLayout.LayoutParams(-1,height<0?height:d(height)));}
    void gap(LinearLayout parent,int size){View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(parent.getOrientation()==LinearLayout.HORIZONTAL?d(size):1,parent.getOrientation()==LinearLayout.HORIZONTAL?1:d(size)));}
    void weighted(LinearLayout parent,View v){parent.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    void base(String name){screen=name;immersive=false;editorFooter=null;root=col();root.setBackgroundColor(BG);int margin=name.equals("editor")?UiLayout.contentMargin(windowWidth(),880):name.equals("library")?UiLayout.contentMargin(windowWidth(),1240):name.equals("global")||name.equals("practice")||name.equals("analytics")||name.equals("import")||name.equals("speakerPrefs")?UiLayout.contentMargin(windowWidth(),800):UiLayout.margin(windowWidth());root.setPadding(d(margin),d(8),d(margin),d(12));setContentView(root);
        if(Build.VERSION.SDK_INT>=35){root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()),ime=i.getInsets(WindowInsets.Type.ime());int inset=immersive&&"reader".equals(screen)?0:d(margin);v.setPadding(inset+b.left,(immersive?0:d(8))+b.top,inset+b.right,(immersive?0:d(12))+Math.max(b.bottom,ime.bottom));if(editorFooter!=null)editorFooter.setVisibility(i.isVisible(WindowInsets.Type.ime())?View.GONE:View.VISIBLE);return i;});root.requestApplyInsets();}
        getWindow().getDecorView().setSystemUiVisibility(palette.light?(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|(Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0)):0);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);if(Build.VERSION.SDK_INT>=30&&getWindow().getInsetsController()!=null)getWindow().getInsetsController().show(WindowInsets.Type.systemBars());getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    void toast(String t){Toast.makeText(this,t,Toast.LENGTH_LONG).show();}
    void library(){
        libraryLimit=40;stopSession();saveEditor();save();base("library");current=null;practiceOrigin=false;practiceBack=null;
        LinearLayout bar=row();LinearLayout brand=col();TextView mark=text("POLYMORPHIC STUDIOS",10,MINT);mark.setLetterSpacing(.10f);add(brand,mark,-2);add(brand,heading("Teleprompter Pro",26),-2);weighted(bar,brand);gap(bar,8);utility(bar,R.drawable.ic_settings,"Application settings",()->GlobalSettings.show(this));add(root,bar,-2);gap(root,12);
        // Scroll the whole library body so search/import remain reachable on short windows.
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(false);LinearLayout content=col();scroll.addView(content);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        actionRow(content,button("+ New script",true,this::newScript),button("Import script",false,this::importOptions));gap(content,12);
        EditText search=field("Search scripts",query,false);search.setSingleLine(true);search.setMinHeight(d(48));add(content,search,-2);
        gap(content,12);LinearLayout filters=compactActions()?col():row();String[] filterNames={"All scripts","Favourites","Rehearsed"};ArrayList<TextView> filterButtons=new ArrayList<>();
        for(int i=0;i<filterNames.length;i++){final int f=i;if(i>0)gap(filters,8);TextView tab=button(filterNames[i],libraryFilter==i,()->{libraryFilter=f;libraryLimit=40;for(int n=0;n<filterButtons.size();n++){TextView item=filterButtons.get(n);item.setBackground(filterBackground(n==f));item.setTextColor(n==f?MINT:MUTED);item.setSelected(n==f);}refill();});tab.setPadding(d(4),d(8),d(4),d(8));tab.setBackground(filterBackground(libraryFilter==i));tab.setTextColor(libraryFilter==i?MINT:MUTED);tab.setSelected(libraryFilter==i);filterButtons.add(tab);if(compactActions())add(filters,tab,-2);else weighted(filters,tab);}
        add(content,filters,-2);gap(content,16);add(content,heading("Your scripts",20),-2);gap(content,8);list=col();add(content,list,-2);
        refill();search.addTextChangedListener(watch(()->{query=search.getText().toString();libraryLimit=40;handler.removeCallbacks(searchRefresh);handler.postDelayed(searchRefresh,180);}));root.setFocusableInTouchMode(true);root.requestFocus();
    }
    int libraryLimit=40;
    final Runnable searchRefresh=()->{if("library".equals(screen))refill();};
    void refill(){if(list==null)return;list.removeAllViews();ArrayList<Script> sorted=new ArrayList<>(scripts);sorted.sort((a,b)->a.pinned!=b.pinned?(a.pinned?-1:1):Long.compare(b.modified,a.modified));String q=query.toLowerCase(Locale.ROOT);int shown=0,matched=0,columns=UiLayout.columns(windowWidth(),getResources().getConfiguration().fontScale);LinearLayout cardRow=null;
        for(Script s:sorted){if(libraryFilter==1&&!s.pinned||libraryFilter==2&&s.runs==0&&RehearsalMetrics.records(s.rehearsalHistory).length()==0)continue;if(!s.title.toLowerCase(Locale.ROOT).contains(q)&&!s.text.toLowerCase(Locale.ROOT).contains(q))continue;matched++;if(shown>=libraryLimit)continue;shown++;
            Dialogue dialogue=s.dialogue();LinearLayout card=col();card.setPadding(d(14),d(10),d(14),d(14));card.setBackground(outlined(PANEL));
            LinearLayout top=row();TextView t=heading(s.title,19);t.setMaxLines(2);t.setEllipsize(TextUtils.TruncateAt.END);weighted(top,t);gap(top,8);utility(top,s.pinned?R.drawable.ic_star_filled:R.drawable.ic_star,s.pinned?"Remove "+s.title+" from favourites":"Favourite "+s.title,()->{s.pinned=!s.pinned;save();refill();});utility(top,R.drawable.ic_more,"More options for "+s.title,()->scriptMenu(s));add(card,top,-2);
            TextView meta=text(s.words()+" words  ·  "+PacingMode.estimate(s.speechMode,s.estimate(),s.wpm)+(!dialogue.speakers.isEmpty()?"  ·  "+dialogue.speakers.size()+" speakers":"")+(s.runs>0?"  ·  "+s.runs+" completed":""),12,MUTED);add(card,meta,-2);
            if(!s.source.isEmpty()||!s.syncUri.isEmpty()){gap(card,4);add(card,text(!s.syncUri.isEmpty()?"Shared document · "+DocumentSync.status(s):"Linked · "+LinkedRevision.status(s),12,MUTED),-2);}gap(card,8);
            TextView preview=text(s.text.trim().isEmpty()?"Nothing written yet":dialogue.plain("",false).replaceAll("\\[CUE:[^\\]]*\\]","").trim().replaceAll("\\s+"," "),14,INK);preview.setMaxLines(2);preview.setEllipsize(TextUtils.TruncateAt.END);add(card,preview,-2);
            ArrayList<String> cast=s.cast();if(!cast.isEmpty()){gap(card,8);TextView tags=text(TextUtils.join("  ·  ",cast),12,MUTED);tags.setMaxLines(2);tags.setEllipsize(TextUtils.TruncateAt.END);add(card,tags,-2);}gap(card,12);
            if(s.progress>.01&&s.progress<.99){add(card,text("Rehearsal · "+Math.round(s.progress*100)+"% complete",12,MUTED),-2);ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setProgress(Math.round(s.progress*100));progress.setContentDescription("Rehearsal progress");add(card,progress,8);gap(card,8);}
            actionRow(card,button("Present",true,()->openLive(s)),button(s.progress>.01&&s.progress<.99?"Rehearse · "+Math.round(s.progress*100)+"%":"Rehearse",false,()->practice(s,this::library)));
            gap(card,4);int sessions=RehearsalMetrics.records(s.rehearsalHistory).length();
            actionRow(card,quietButton(sessions==0?"Practice history":"Practice history · "+sessions,()->RehearsalHistory.show(this,s,()->practice(s,this::library))),quietButton("Edit",()->editor(s)));
            
            if(columns>1){if((shown-1)%columns==0){cardRow=row();cardRow.setGravity(Gravity.TOP);add(list,cardRow,-2);gap(list,12);}else gap(cardRow,12);weighted(cardRow,card);}else{add(list,card,-2);gap(list,12);}
        }
        if(columns>1&&shown%columns!=0&&cardRow!=null)for(int i=shown%columns;i<columns;i++){gap(cardRow,12);weighted(cardRow,new View(this));}
        if(matched>shown)add(list,button("Show more scripts · "+shown+" of "+matched,false,()->{libraryLimit+=40;refill();}),-2);
        if(shown==0){LinearLayout empty=col();empty.setPadding(d(16),d(28),d(16),d(28));TextView heading=heading(query.isEmpty()?(libraryFilter==1?"No favourites yet":libraryFilter==2?"No rehearsed scripts yet":"No scripts yet"):"No matching scripts",20);heading.setGravity(Gravity.CENTER);add(empty,heading,-2);gap(empty,8);TextView hint=text(!query.isEmpty()?"Try a different search.":libraryFilter==1?"Tap Favourite on a script to save it here.":libraryFilter==2?"Practise a script to see it here.":"Create or import a script to get started.",14,MUTED);hint.setGravity(Gravity.CENTER);add(empty,hint,-2);if(!query.isEmpty())add(empty,button("Clear search",false,()->{query="";library();}),-2);if(libraryFilter!=0)add(empty,button("Show all scripts",false,()->{query="";libraryFilter=0;library();}),-2);if(query.isEmpty()&&libraryFilter==0)add(empty,button("Create a script",true,this::newScript),-2);add(list,empty,-2);}
    }
    EditText field(String hint,String value,boolean multi){EditText e=new EditText(this);e.setTextColor(INK);e.setHintTextColor(MUTED);e.setTextSize(16);e.setHint(hint);e.setText(value);e.setPadding(d(14),d(12),d(14),d(12));StateListDrawable fields=new StateListDrawable();GradientDrawable focus=outlined(PANEL);focus.setStroke(d(2),MINT);fields.addState(new int[]{android.R.attr.state_focused},focus);GradientDrawable normal=shape(PANEL,13);normal.setStroke(d(1),palette.outline);fields.addState(new int[]{},normal);e.setBackground(fields);e.setSingleLine(!multi);if(multi){e.setGravity(Gravity.TOP|Gravity.START);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);e.setHorizontallyScrolling(false);}return e;}
    TextWatcher watch(Runnable r){return new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int b,int c){r.run();}public void afterTextChanged(Editable e){}};}
    void importOptions(){LinearLayout body=pageBody("import","Import script","Choose where your script comes from",this::library);
        option(body,"Import a file copy","TXT, Word and supported PDF documents · no automatic syncing",this::chooseFile);
        option(body,"Import from a public link","Save a local copy and check for updates, including Google Docs",()->linkDialog(""));
        option(body,"Link a shared text file","Synchronise a .txt file through your document provider",()->documentSync.pick(null,false));
        option(body,"Paste text","Paste copied text into a new local script",this::pasteScript);
        add(body,quietButton("How linked scripts stay up to date",()->new AlertDialog.Builder(this).setTitle("Linked script updates").setMessage("Public document links can be checked for updates. Shared plain-text documents can synchronise through your document provider. Changes are reviewed before replacing local text. When offline, you can still use the last saved script.").setPositiveButton("Close",null).show()),-2);
    }
    void pasteScript(){EditText input=field("Paste or type your script","",true);input.setMinHeight(d(160));input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(300000)});AlertDialog dlg=new AlertDialog.Builder(this).setTitle("Paste script").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Create",null).create();dlg.setOnShowListener(w->dlg.getButton(-1).setOnClickListener(v->{String text=input.getText().toString();if(text.trim().isEmpty()){input.setError("Paste or type some text first");return;}dlg.dismiss();create("Imported script",text,"");}));dlg.show();}
    void practice(Script s,Runnable back){saveEditor();current=s;practiceOrigin=true;practiceBack=back;LinearLayout body=pageBody("practice","Rehearse",s.title,()->{practiceOrigin=false;back.run();});
        if(s.progress>.01&&s.progress<.99){TextView resume=button("Resume rehearsal · "+Math.round(s.progress*100)+"%",true,()->openReader(s,false));prominent(resume);add(body,resume,-2);gap(body,16);}
        option(body,s.progress>.01&&s.progress<.99?"Start a new rehearsal":"Practise reading","Start from the beginning with your current pacing and speaker settings",()->startFreshRehearsal(s));
        option(body,"Memorise your script","Hide words and reveal them when you need a hint",()->chooseMemory(s));
        sectionHeading(body,"Review and record");
        option(body,"Rehearsal insights","Review measured progress, pace and past sessions",()->RehearsalHistory.show(this,s,()->practice(s,back)));
        option(body,"Record a practice take","Film yourself with the script over the camera preview",()->openReader(s,true));
        if(!s.lastTake.isEmpty())option(body,"Recording history",TakeHistory.records(s).length()+" saved takes",()->reviewRecording(s));
        add(body,quietButton("Script settings",()->settings(s,()->practice(s,back))),-2);
    }
    void startFreshRehearsal(Script s){saveEditor();checkLinked(s,()->{s.position(false,0);s.anchor(false,-1,0);save();reader(s,false);},false);}
    void returnPractice(Script s){Runnable back=practiceBack==null?this::library:practiceBack;practice(s,back);}
    void newScript(){
        if(!setupProfile.multi){create("Untitled script","","");return;}
        new AlertDialog.Builder(this).setTitle("New script").setItems(new String[]{"Use saved cast ("+setupProfile.names.size()+" speakers)","Blank script"},(d,i)->create("Untitled script",i==0?setupProfile.template():"","")).setNegativeButton("Cancel",null).show();
    }
    void create(String title,String text,String source){Script s=setupProfile.newScript(title,text,source);scripts.add(s);save();editor(s);}
    final ArrayDeque<String[]> undo=new ArrayDeque<>(),redo=new ArrayDeque<>();boolean restoringEditor;
    void rememberEditor(){if(restoringEditor||bodyEdit==null)return;undo.push(new String[]{bodyEdit.getText().toString(),RichText.serialize(bodyEdit.getText())});while(undo.size()>30)undo.removeLast();redo.clear();}
    void editorHistory(boolean backward){ArrayDeque<String[]> from=backward?undo:redo,to=backward?redo:undo;if(from.isEmpty()){toast(backward?"Nothing to undo":"Nothing to redo");return;}to.push(new String[]{bodyEdit.getText().toString(),RichText.serialize(bodyEdit.getText())});String[] data=from.pop();restoringEditor=true;bodyEdit.setText(RichText.render(data[0],data[1],false));bodyEdit.setSelection(bodyEdit.length());restoringEditor=false;saveEditor();}
    void editor(Script s){
        stopSession();saveEditor();practiceOrigin=false;current=s;base("editor");undo.clear();redo.clear();
        LinearLayout top=row();top.addView(button("‹ Library",false,this::library));gap(top,8);weighted(top,heading("Script editor",24));gap(top,8);top.addView(quietButton("Done",()->{saveEditor();save();hideKeyboard();library();}));add(root,top,-2);gap(root,15);
        titleEdit=field("Script title",s.title,false);titleEdit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(160)});titleEdit.setMinHeight(d(52));add(root,titleEdit,-2);gap(root,8);
        TextView metrics=text("",12,MUTED);
        if(!s.source.isEmpty()||!s.syncUri.isEmpty()){LinearLayout link=row();weighted(link,text(!s.syncUri.isEmpty()?"Shared document\n"+DocumentSync.status(s):"Linked document\n"+LinkedRevision.status(s),12,MUTED));link.addView(button("Sync",false,()->documentSync.menu(s)));add(root,link,-2);}
        bodyEdit=field("Write or paste your script…",s.text,true);bodyEdit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(300000)});bodyEdit.setText(RichText.render(s.text,s.styles,false));
        LinearLayout format=row();weighted(format,button("Format",false,this::formatDialog));gap(format,8);weighted(format,button("Cue",false,this::cueDialog));gap(format,8);weighted(format,button("Speaker",false,this::speakerDialog));if(compactActions()){TextView formatting=button("Formatting & cues",false,()->new AlertDialog.Builder(this).setTitle("Script tools").setItems(new String[]{"Format selected text","Insert cue","Insert speaker"},(d,i)->{if(i==0)formatDialog();else if(i==1)cueDialog();else speakerDialog();}).setNegativeButton("Cancel",null).show());add(root,formatting,-2);}else add(root,format,-2);gap(root,8);root.addView(bodyEdit,new LinearLayout.LayoutParams(-1,0,1));gap(root,10);
        Runnable update=()->{RichText.editorTags(bodyEdit.getText());String value=bodyEdit.getText().toString();int n=Script.words(value);int speakers=new Dialogue(value).speakers.size();metrics.setText("Autosave · "+n+" words  ·  "+Script.duration(Math.round(n*60.0/s.wpm))+" est."+(speakers>0?"  ·  "+speakers+" speakers":""));handler.removeCallbacks(autoSave);handler.postDelayed(autoSave,450);};
        bodyEdit.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence t,int start,int count,int after){rememberEditor();}public void onTextChanged(CharSequence t,int start,int before,int count){update.run();}public void afterTextChanged(Editable e){}});titleEdit.addTextChangedListener(watch(update));update.run();
        add(root,metrics,-2);gap(root,8);LinearLayout tools=row();editorFooter=tools;
        TextView more=quietButton("More",()->{});more.setOnClickListener(v->menu(more,new String[]{"Undo","Redo","Preview script","Share","Document sync","Find section"},i->{saveEditor();if(i==0)editorHistory(true);else if(i==1)editorHistory(false);else if(i==2)previewScript(s);else if(i==3)share(s);else if(i==4)documentSync.menu(s);else sections(bodyEdit.getText().toString(),pos->{bodyEdit.requestFocus();bodyEdit.setSelection(Math.min(pos,bodyEdit.length()));});}));more.setContentDescription("More editor tools");tools.addView(more);gap(tools,8);
        weighted(tools,button("Settings",false,()->{saveEditor();settings(s,()->editor(s));}));gap(tools,8);weighted(tools,button("Read",true,()->{saveEditor();hideKeyboard();new AlertDialog.Builder(this).setTitle("Read your script").setItems(new String[]{"Present live","Rehearse, memorise or record"},(a,b)->{if(b==0)openLive(s);else practice(s,()->editor(s));}).setNegativeButton("Cancel",null).show();}));add(root,tools,-2);
        if(Build.VERSION.SDK_INT<35)root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->{if(editorFooter!=tools)return;int threshold=d(windowHeight()*.57f);tools.setVisibility(b-t<threshold?View.GONE:View.VISIBLE);});
        root.setFocusableInTouchMode(true);root.requestFocus();
    }
    final Runnable autoSave=()->{saveEditor();save();};
    void saveEditor(){if(!"editor".equals(screen)||current==null||titleEdit==null||bodyEdit==null)return;String t=titleEdit.getText().toString().trim(), b=bodyEdit.getText().toString(), styles=RichText.serialize(bodyEdit.getText());if(t.isEmpty())t="Untitled script";if(!t.equals(current.title)||!b.equals(current.text)||!styles.equals(current.styles)){if(!b.equals(current.text))current.resetPositions();current.title=t;current.text=b;current.styles=styles;current.modified=System.currentTimeMillis();save();}}
    void formatDialog(){
        int lo=Math.min(bodyEdit.getSelectionStart(),bodyEdit.getSelectionEnd()),hi=Math.max(bodyEdit.getSelectionStart(),bodyEdit.getSelectionEnd());
        if(lo<0||lo==hi){toast("Select the words to format first.");return;}
        new AlertDialog.Builder(this).setTitle("Format selected text").setItems(RichText.TOOLS,(a,b)->{rememberEditor();RichText.toggle(bodyEdit.getText(),lo,hi,RichText.TOOLS[b].toLowerCase(Locale.ROOT));RichText.editorTags(bodyEdit.getText());saveEditor();bodyEdit.setSelection(lo,hi);}).show();
    }
    void insertMarker(String marker){
        int lo=Math.max(0,Math.min(bodyEdit.getSelectionStart(),bodyEdit.getSelectionEnd())),hi=Math.max(lo,Math.max(bodyEdit.getSelectionStart(),bodyEdit.getSelectionEnd()));
        String value=(lo>0&&bodyEdit.getText().charAt(lo-1)!='\n'?"\n":"")+marker+"\n";
        bodyEdit.getText().replace(lo,hi,value);bodyEdit.setSelection(Math.min(bodyEdit.length(),lo+value.length()));saveEditor();
    }
    void cueDialog(){String[] names={"Look up","Smile","Take a breath","Manual pause","Timed pause (3 seconds)","Custom cue"};new AlertDialog.Builder(this).setTitle("Insert a presentation cue").setItems(names,(a,b)->{
        if(b<3)insertMarker("[CUE: "+names[b]+"]");else if(b==3)insertMarker("[PAUSE]");else if(b==4)insertMarker("[PAUSE:3]");else{EditText e=field("Cue text","",false);new AlertDialog.Builder(this).setTitle("Custom cue").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Insert",(x,y)->{String v=Dialogue.safe(e.getText().toString().trim());if(!v.isEmpty())insertMarker("[CUE: "+v.substring(0,Math.min(100,v.length()))+"]");}).show();}
    }).show();}
    void speakerDialog(){
        saveEditor();ArrayList<String> list=current.speakerSuggestions();
        if(list.isEmpty()){customSpeaker();return;}
        list.add("Add a different speaker…");
        new AlertDialog.Builder(this).setTitle("Insert a speaker").setItems(list.toArray(new String[0]),(d,i)->{if(i<list.size()-1)insertMarker("[SPEAKER: "+list.get(i)+"]");else customSpeaker();}).setNegativeButton("Cancel",null).show();
    }
    void addCastSpeaker(Script s,Runnable refresh){
        EditText e=field("Speaker name","",false);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Add speaker to this script").setMessage("The name will appear in the speaker picker. Insert their tag in the editor to assign dialogue.").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Add",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{if(!s.addSpeaker(e.getText().toString())){e.setError("Enter a unique name without brackets, colon or |");return;}save();dialog.dismiss();refresh.run();}));dialog.show();
    }
    void customSpeaker(){
        EditText e=field("Speaker name","",false);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        new AlertDialog.Builder(this).setTitle("Insert speaker").setMessage("Label dialogue with a speaker. You can also import scripts using Name: dialogue. Choose who reads aloud in Script settings.").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Insert",(x,y)->{String v=Dialogue.safe(e.getText().toString().trim());if(!v.isEmpty())insertMarker("[SPEAKER: "+v+"]");}).show();
    }
    void hideKeyboard(){View v=getCurrentFocus();if(v!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(v.getWindowToken(),0);}
    void scriptMenu(Script s){String[] items={"Duplicate","Share text","Export TXT","Document sync","Delete"};new AlertDialog.Builder(this).setTitle(s.title).setItems(items,(dialog,i)->{switch(i){case 0:try{Script copy=Script.from(s.json());copy.id=UUID.randomUUID().toString();copy.title+=" (copy)";copy.resetPositions();copy.lastTake="";copy.lastTakeName="";copy.takeHistory="[]";copy.runs=0;copy.rehearsalHistory="[]";DocumentSync.detach(copy);copy.source="";copy.remoteHash="";copy.modified=System.currentTimeMillis();scripts.add(copy);save();refill();}catch(Exception ignored){}break;case 1:share(s);break;case 2:export(s);break;case 3:documentSync.menu(s);break;case 4:new AlertDialog.Builder(this).setTitle("Delete script?").setMessage(s.title).setNegativeButton("Cancel",null).setPositiveButton("Delete",(a,b)->{scripts.remove(s);save();refill();}).show();break;}}).show();}
    void share(Script s){Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_SUBJECT,s.title);i.putExtra(Intent.EXTRA_TEXT,s.text);startActivity(Intent.createChooser(i,"Share script"));}
    Script exporting;
    void export(Script s){exporting=s;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/plain").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,s.title+".txt");startActivityForResult(i,12);}
    void chooseFile(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_MIME_TYPES,Build.VERSION.SDK_INT>=35?new String[]{"text/*","application/vnd.openxmlformats-officedocument.wordprocessingml.document","application/pdf"}:new String[]{"text/*","application/vnd.openxmlformats-officedocument.wordprocessingml.document"});startActivityForResult(i,11);}
    @Override protected void onActivityResult(int r,int result,Intent data){super.onActivityResult(r,result,data);if(r==SyncController.OPEN||r==SyncController.CREATE){documentSync.result(r,result,data);return;}if(r==57){finishTakeExport(result,data);return;}if(r==14){receiveSpeakerPhoto(result,data);return;}if(r==13){if(Settings.canDrawOverlays(this)&&current!=null)floating(current);else toast("Floating mode needs permission to display over other apps.");return;}if(result!=RESULT_OK||data==null)return;if(r==11&&data.getData()!=null)importFile(data.getData());if(r==12&&exporting!=null&&data.getData()!=null){try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new Exception();out.write(exporting.text.getBytes(java.nio.charset.StandardCharsets.UTF_8));toast("Script exported");}catch(Exception e){toast("Export failed");}exporting=null;}}
    void linkDialog(String initial){EditText e=field("https://…",initial,false);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);new AlertDialog.Builder(this).setTitle("Import document link").setMessage("Use a public HTTPS link to a text, Word, PDF or web document. Google Docs links must allow access. For dialogue, put a name followed by a colon at the start of each speaker’s turn, or use [SPEAKER: Name].").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Import",(a,b)->importLink(e.getText().toString(),null)).show();}
    interface ImportTask{Importer.Result run()throws Exception;}
    void importFile(Uri uri){runImport(()->Importer.file(this,uri),null);}
    void importLink(String u,Script replace){runImport(()->Importer.url(this,u),replace);}
    void runImport(ImportTask task,Script replace){
        ProgressDialog dialog=ProgressDialog.show(this,"Importing document","Extracting script text…",true,false);
        io.execute(()->{try{Importer.Result r=task.run();runOnUiThread(()->{if(isFinishing())return;dialog.dismiss();if(replace==null)create(r.title,r.text,r.source);else new AlertDialog.Builder(this).setTitle("Replace script text?").setMessage("Your local edits will be replaced by the latest document.").setNegativeButton("Cancel",null).setPositiveButton("Replace",(a,b)->{replace.text=r.text;replace.styles="[]";replace.practiceRole="";replace.progress=0;replace.modified=System.currentTimeMillis();save();editor(replace);}).show();});}catch(Exception e){runOnUiThread(()->{if(isFinishing())return;dialog.dismiss();new AlertDialog.Builder(this).setTitle("Couldn't import document").setMessage(e.getMessage()==null?"Try exporting as a text document.":e.getMessage()).setPositiveButton("OK",null).show();});}});
    }
    void openReader(Script s,boolean record){if(prompt!=null)prompt.pause();saveEditor();checkLinked(s,()->{if(record)explainRecording(s);else reader(s,false);},false);}
    void openLive(Script s){practiceOrigin=false;saveEditor();checkLinked(s,()->presentationCheck(s),false);}
    void presentationCheck(Script s){
        boolean resume=s.liveProgress>.01&&s.liveProgress<.99,check=getPreferences(0).getBoolean("presentationCheck",true);
        if(!check&&!resume){startPresentation(s);return;}
        LinearLayout panel=col();panel.setPadding(d(20),d(4),d(20),d(4));
        if(check){add(panel,text("Pacing: "+PacingMode.label(s.speechMode),15,INK),-2);add(panel,text(s.speechMode==0?"Microphone: not needed":checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED?"Microphone permission granted · tested when reader opens":"Microphone permission needed for speech pacing",14,MUTED),-2);add(panel,text(s.source.isEmpty()&&s.syncUri.isEmpty()?"Script: saved on device":"Script: "+(!s.syncUri.isEmpty()?DocumentSync.status(s):LinkedRevision.status(s)),14,MUTED),-2);}
        if(resume)add(panel,text("Saved presentation position: "+Math.round(s.liveProgress*100)+"%",15,INK),-2);
        CheckBox again=new CheckBox(this);again.setText("Show this readiness check next time");again.setTextColor(INK);again.setChecked(check);add(panel,again,-2);
        Runnable remember=()->getPreferences(0).edit().putBoolean("presentationCheck",again.isChecked()).apply();
        AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle("Present: "+s.title).setView(panel).setNegativeButton("Cancel",null).setPositiveButton(resume?"Resume":"Open reader",(d,w)->{remember.run();if(resume)reader(s,false,true);else startPresentation(s);});
        if(resume)dialog.setNeutralButton("From beginning",(d,w)->{remember.run();s.position(true,0);s.anchor(true,-1,0);save();reader(s,false,true);});dialog.show();
    }
    void startPresentation(Script s){s.position(true,0);s.anchor(true,-1,0);save();reader(s,false,true);}
    void previewScript(Script s){hideKeyboard();Script demo=RichText.presentation(AppearanceProfiles.effective(s,1),false);demo.progress=0;PromptView v=new PromptView(this,demo);v.previewOnly();new AlertDialog.Builder(this).setTitle("Reading preview").setView(v).setPositiveButton("Done",null).show().getWindow().setLayout(-1,d(Math.min(windowHeight()-64,520)));}
    void applyRemote(Script s,String remote){
        boolean reopen=current==s&&("editor".equals(screen)||"reader".equals(screen));if(prompt!=null)stopSession();if(reopen){screen="link-update";handler.removeCallbacks(autoSave);}try{scripts.add(s.revisionBackup());}catch(Exception ex){toast("Could not create revision backup.");return;}s.text=remote;s.styles="[]";s.resetPositions();s.modified=System.currentTimeMillis();LinkedRevision.accept(s,remote);
        if(!s.cast().contains(s.practiceRole))s.practiceRole="";save();if(reopen)editor(s);else if("library".equals(screen))refill();
    }
    void checkLinked(Script s,Runnable next,boolean manual){
        if(!manual&&!s.syncBeforeRead){next.run();return;}if(!s.syncUri.isEmpty()){documentSync.check(s,next,manual,false);return;}if(s.source.isEmpty()){next.run();return;}
        ProgressDialog waiting=new ProgressDialog(this);waiting.setTitle("Checking linked document");waiting.setMessage("Checking the latest version…");waiting.setCancelable(false);boolean[] cancelled={false};waiting.setButton(DialogInterface.BUTTON_NEGATIVE,manual?"Cancel":"Use saved copy",(d,w)->{cancelled[0]=true;s.linkState="Not verified";save();if(!manual)next.run();});waiting.show();
        io.execute(()->{try{Importer.Result remote=Importer.url(this,s.source);runOnUiThread(()->{
            if(cancelled[0]||isFinishing()||isDestroyed())return;waiting.dismiss();
            s.checkedAt=System.currentTimeMillis();
            if(!LinkedRevision.changed(s,remote.text)){
                if(s.remoteHash.isEmpty())LinkedRevision.accept(s,remote.text);s.linkState="Current";save();
                if(manual){toast(LinkedRevision.localEdits(s)?"Remote unchanged. Your local edits are retained.":"Linked document is up to date.");next.run();}
                else if(LinkedRevision.localEdits(s))new AlertDialog.Builder(this).setTitle("Local script has edits").setMessage("The remote document has not changed since import, but your local script differs. A backup is saved if you use the remote version.").setNegativeButton("Cancel",null).setNeutralButton("Use remote",(d,w)->{applyRemote(s,remote.text);next.run();}).setPositiveButton("Use local edits",(d,w)->next.run()).show();else next.run();return;
            }
            s.linkState="Update available";save();new AlertDialog.Builder(this).setTitle("Linked document has changed").setMessage("The source may contain a newer script. Updating will replace local text and formatting, and reset reading progress. Your speaker settings are retained where names match. A backup of this version will be saved in your library.\n\n"+LinkedRevision.comparison(s.text,remote.text)).setNegativeButton("Cancel",null).setNeutralButton("Keep local copy",(d,w)->next.run()).setPositiveButton("Use latest version",(d,w)->{applyRemote(s,remote.text);next.run();}).show();
        });}catch(Exception e){runOnUiThread(()->{if(cancelled[0]||isFinishing()||isDestroyed())return;waiting.dismiss();s.linkState="Unable to verify";s.checkedAt=System.currentTimeMillis();save();new AlertDialog.Builder(this).setTitle("Couldn't verify linked document").setMessage("The saved script may be out of date. Check internet access and document sharing permissions.").setNegativeButton("Cancel",null).setPositiveButton("Use saved copy",(d,w)->next.run()).show();});}});
    }
    void chooseSpeakerPhoto(Script script,String name,Runnable refresh){
        Runnable pick=()->{pendingPhotoScript=script.id;pendingPhotoName=name;photoRefresh=refresh;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,14);}catch(Exception e){pendingPhotoScript="";pendingPhotoName="";toast("No photo picker available.");}};
        if(SpeakerPhotos.get(script,name).isEmpty()){pick.run();return;}
        new AlertDialog.Builder(this).setTitle("Photo for "+name).setItems(new String[]{"Change photo","Remove photo"},(d,n)->{if(n==0)pick.run();else{SpeakerPhotos.set(script,name,"");save();SpeakerPhotos.prune(this,scripts);refresh.run();}}).setNegativeButton("Cancel",null).show();
    }
    void receiveSpeakerPhoto(int result,Intent data){
        String id=pendingPhotoScript,name=pendingPhotoName;Runnable refresh=photoRefresh;photoRefresh=null;pendingPhotoScript="";pendingPhotoName="";
        if(result!=RESULT_OK||data==null||data.getData()==null||name.isEmpty())return;
        Uri uri=data.getData();io.execute(()->{try{String token=SpeakerPhotos.copy(this,uri);runOnUiThread(()->{
            if(isFinishing()||isDestroyed())return;
            for(Script s:scripts)if(s.id.equals(id)){SpeakerPhotos.set(s,name,token);save();SpeakerPhotos.prune(this,scripts);if(refresh!=null)refresh.run();toast("Photo saved for "+name);return;}
        });}catch(Exception e){runOnUiThread(()->toast("Could not open this photo. Choose a different image."));}});
    }
    void speakerPhotoRow(LinearLayout box,Script s,String name,Runnable refresh){
        LinearLayout line=row();android.graphics.Bitmap bitmap=SpeakerPhotos.read(this,s,name);
        if(bitmap!=null){ImageView avatar=new ImageView(this);avatar.setImageBitmap(bitmap);avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);avatar.setBackground(shape(PANEL,24));avatar.setClipToOutline(true);avatar.setContentDescription("Photo of "+name);line.addView(avatar,new LinearLayout.LayoutParams(d(46),d(46)));gap(line,10);}
        weighted(line,heading(name,16));line.addView(button(bitmap==null?"Add photo":"Change photo",false,()->chooseSpeakerPhoto(s,name,refresh)));add(box,line,-2);gap(box,6);
    }
    void slider(LinearLayout box,String label,int min,int max,int value,String unit,IntConsumer change){TextView t=text(label+"  ·  "+value+unit,14,INK);add(box,t,-2);SeekBar b=new SeekBar(this);b.setMax(max-min);b.setProgress(value-min);b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar k,int p,boolean user){int n=p+min;t.setText(label+"  ·  "+n+unit);if(user)change.accept(n);}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){save();}});add(box,b,48);}
    void switcher(LinearLayout b,String label,boolean checked,Consumer<Boolean> cb){Switch sw=new Switch(this);sw.setText(label);sw.setTextColor(INK);sw.setTextSize(15);sw.setChecked(checked);sw.setOnCheckedChangeListener((v,c)->{cb.accept(c);if(settingsScreen!=null&&settingsScreen.global()&&"settings".equals(screen))settingsScreen.save();else save();});sw.setMinHeight(d(48));sw.setPadding(0,d(8),0,d(8));add(b,sw,-2);}
    void radioOptions(LinearLayout box,String[] options,int selected,IntConsumer changed){
        RadioGroup group=new RadioGroup(this);
        for(String option:options){RadioButton b=new RadioButton(this);b.setId(View.generateViewId());b.setText(option);b.setTextColor(INK);b.setMinHeight(d(48));group.addView(b);}
        group.check(group.getChildAt(Math.max(0,Math.min(selected,options.length-1))).getId());
        group.setOnCheckedChangeListener((g,id)->changed.accept(g.indexOfChild(g.findViewById(id))));add(box,group,-2);
    }
    SettingsScreen settingsScreen;
    void settings(Script s,Runnable after){
        boolean fromReader="reader".equals(screen);String context=fromReader?(cameraMode?"Recording":liveMode?"Presentation":"Rehearsal"):"All reading modes";
        int anchor=prompt!=null&&prompt.layout!=null?prompt.readingCharacter():-1;String rendered=prompt==null?"":prompt.s.text;
        saveEditor();stopSession();hideKeyboard();current=s;screen="settings";
        settingsScreen=new SettingsScreen(this,s,()->{after.run();if(fromReader&&anchor>=0&&prompt!=null&&rendered.equals(prompt.s.text)){PromptView p=prompt;p.post(()->{if(prompt==p)p.restoreChar(anchor);});}},context);settingsScreen.show();
    }
    Script setupTest; boolean testMatched,testSpeech,testPartner;
    boolean testing(){return setupTest!=null&&current==setupTest&&onboarding!=null;}
    void testSetup(){
        if(onboarding==null)return;testMatched=testSpeech=testPartner=false;setupTest=onboarding.profile.quickTestScript();reader(setupTest,false);
    }
    void returnToSetup(){
        if(testing()&&prompt!=null)onboarding.testResult="Reader: "+(prompt.progress()>.01?"Progress observed":"Not advanced yet")+"\nMicrophone / pacing: "+(speechError?"Speech unavailable":setupTest.speechMode==2?(testMatched?"Words matched":"Not verified — try speaking again"):setupTest.speechMode==1?(testSpeech?"Speech detected":"Not verified — try speaking again"):"Not needed for fixed speed")+"\nPartner audio: "+(StudioDialogue.parts(setupTest,prompt.tokens).isEmpty()?"Not needed":testPartner?"Playback completed":"Not verified — reach an assigned line")+"\nAppearance: confirm that text and eye-line looked comfortable.";
        stopSession();setupTest=null;current=null;if(onboarding!=null)onboarding.show();else library();
    }
    void reader(Script s,boolean record){reader(s,record,false);}
    void chooseMemory(Script s){saveEditor();if(s.words()==0){toast("Add spoken text first.");return;}new AlertDialog.Builder(this).setTitle("Memorise your script").setItems(new String[]{"Beginner · hide 25%\nSpeak ———— and clearly.","Intermediate · hide 50%\nSpeak ———— and ————.","Full recall · hide all words\n———— ———— ———— ————"},(d,w)->{int level=new int[]{25,50,100}[w];checkLinked(s,()->reader(s,false,false,level),false);}).setNegativeButton("Cancel",null).show();}
    void reader(Script s,boolean record,boolean live){reader(s,record,live,0);}
    void reader(Script s,boolean record,boolean live,int memory){
        if(s.words()==0){toast("Add some spoken script text first.");if(onboarding!=null&&s==setupTest)returnToSetup();else editor(s);return;}stopSession();saveEditor();current=s;cameraMode=record;liveMode=live;memoryMode=memory;metricsSavedAt=0;wasPlaying=false;recordInfo=null;recordStatus=null;reviewTake=null;speechState="";runLogged=false;runStart=0;base("reader");getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout bar=row();bar.addView(button(testing()?"‹ Setup":"‹ Back",false,()->{if(testing())returnToSetup();else leaveReader(s);}));gap(bar,8);TextView label=heading((live?"Live · ":record?"Record · ":memory>0?"Memorise · ":"Rehearse · ")+s.title,18);label.setMaxLines(1);label.setEllipsize(TextUtils.TruncateAt.END);weighted(bar,label);gap(bar,8);bar.addView(button(testing()?"Adjust setup":"Settings",false,()->{if(testing()){returnToSetup();return;}if(recording){toast("Stop recording first");return;}settings(s,()->{reader(s,record,live,memory);});}));add(root,bar,-2);readerHeader=bar;gap(root,8);readerHeaderGap=root.getChildAt(root.getChildCount()-1);
        boolean landscape=UiLayout.readerSide(windowWidth(),windowHeight());boolean compactReader=landscape||compactActions()||windowHeight()<680; LinearLayout layout=landscape?row():col();root.addView(layout,new LinearLayout.LayoutParams(-1,0,1));
        FrameLayout stage=new FrameLayout(this);stage.setBackgroundColor(Color.BLACK);layout.addView(stage,landscape?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(-1,0,1));
        if(record){SurfaceView surface=new SurfaceView(this);stage.addView(surface,new FrameLayout.LayoutParams(-1,-1));surface.getHolder().addCallback(new SurfaceHolder.Callback(){public void surfaceCreated(SurfaceHolder h){openCamera(h);}public void surfaceChanged(SurfaceHolder h,int f,int w,int ht){}public void surfaceDestroyed(SurfaceHolder h){releaseCamera();}});}
        Script source;try{source=live||record?s.liveCopy():Script.from(s.json());if(record)source.loop=s.loop;AppearanceProfiles.applyMode(source,s,record?2:live?0:1);}catch(Exception e){toast("Could not prepare script");editor(s);return;}Script shown=RichText.presentation(source,record||live);if(record){shown.progress=0;shown.color=SettingsConfig.recordingTheme(shown.color);}if(record||live){shown.speechMode=s.speechMode;shown.voice=s.speechMode==1;}if(memory>0){shown.progress=0;shown.loop=false;}prompt=new PromptView(this,shown);prompt.memory(memory);if(!record&&!live&&!testing())prompt.metrics=new RehearsalMetrics(prompt.tokens.words.size(),s.speechMode,memory,LinkedRevision.hash(s.text));if(prompt.metrics!=null)prompt.metrics.partialStart=memory==0&&s.position(false)>.01;prompt.transparent=record;stage.addView(prompt,new FrameLayout.LayoutParams(-1,-1));prompt.changed=this::updateReader;prompt.restartRequested=this::restartReader;prompt.partnerLine=this::playPartnerLine;if(!record&&memory==0)prompt.restoreChar(s.anchor(live,shown.text.hashCode()));
        exitFull=button("Controls",false,this::toggleImmersive);FrameLayout.LayoutParams exitParams=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);exitParams.setMargins(0,d(8),d(8),0);stage.addView(exitFull,exitParams);exitFull.setVisibility(View.GONE);
        readerControls=col();paceControls=null;readerFixed=null;if(landscape){ScrollView controlsScroll=new ScrollView(this);controlsScroll.setFillViewport(true);controlsScroll.setPadding(d(12),0,0,0);controlsScroll.addView(readerControls);readerPanel=controlsScroll;layout.addView(controlsScroll,new LinearLayout.LayoutParams(d(UiLayout.readerPanel(windowWidth())),-1));readerControls.setGravity(Gravity.CENTER_VERTICAL);}else{if(compactReader){ScrollView scrollControls=new ScrollView(this){@Override protected void onMeasure(int w,int h){int max=d(Math.max(120,Math.min(192,windowHeight()/4)));super.onMeasure(w,View.MeasureSpec.makeMeasureSpec(Math.min(max,View.MeasureSpec.getMode(h)==View.MeasureSpec.UNSPECIFIED?max:View.MeasureSpec.getSize(h)),View.MeasureSpec.AT_MOST));}};scrollControls.addView(readerControls);readerPanel=scrollControls;layout.addView(scrollControls,new LinearLayout.LayoutParams(-1,-2));}else{readerPanel=readerControls;layout.addView(readerControls,new LinearLayout.LayoutParams(-1,-2));}}
        gap(readerControls,8);boolean stackPace=compactActions()||windowWidth()<380;LinearLayout info=stackPace?col():row();stats=text("",12,MUTED);if(stackPace)add(info,stats,-2);else weighted(info,stats);gap(info,8);pace=button(PacingMode.chip(s.speechMode,s.speechMode,s.wpm)+" ▾",false,this::showPacingMenu);pace.setTextColor(MINT);pace.setMinHeight(d(48));if(stackPace)add(info,pace,-2);else info.addView(pace,new LinearLayout.LayoutParams(0,-2,1.4f));add(readerControls,info,-2);
        speechStatus=text("",13,MINT);speechStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);speechStatus.setVisibility(View.GONE);add(readerControls,speechStatus,-2);
        seek=new SeekBar(this);seek.setMax(1000);seek.setProgress(memory>0?0:(int)(s.position(live)*1000));seek.setContentDescription("Script progress");seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int n,boolean user){if(user&&prompt!=null){prompt.pause();prompt.seek(n/1000f);}}public void onStartTrackingTouch(SeekBar b){movingSeek=true;}public void onStopTrackingTouch(SeekBar b){movingSeek=false;}});add(readerControls,seek,48);
        LinearLayout controls=row();
        slower=button("− WPM",false,()->adjust(-10));faster=button("+ WPM",false,()->adjust(10));play=button("Play",!record,this::toggle);prominent(play);
        if(compactReader){weighted(controls,slower);gap(controls,8);slowerGap=controls.getChildAt(controls.getChildCount()-1);weighted(controls,faster);fasterGap=new View(this);paceControls=controls;add(readerControls,controls,-2);if(landscape){add(readerControls,play,-2);} }
        else {weighted(controls,slower);gap(controls,8);slowerGap=controls.getChildAt(controls.getChildCount()-1);weighted(controls,play);gap(controls,8);fasterGap=controls.getChildAt(controls.getChildCount()-1);weighted(controls,faster);add(readerControls,controls,-2);}
        gap(readerControls,8);
        LinearLayout nav=row();weighted(nav,button("Previous",false,()->prompt.cue(-1)));gap(nav,8);weighted(nav,button("Restart",false,()->{restartReader();}));gap(nav,8);weighted(nav,button("Next",false,()->prompt.cue(1)));boolean directNav=!live&&!compactReader;if(directNav){add(readerControls,nav,-2);gap(readerControls,8);}
        LinearLayout extra=row();TextView memoryReveal=null;
        if(testing()){weighted(extra,button("End test",false,this::returnToSetup));}else if(memory>0){TextView reveal=button("Reveal words",false,()->{});reveal.setOnClickListener(v->{prompt.revealMemory();reveal.setText(prompt.memoryRevealed?"Hide words":"Reveal words");});if(compactReader&&!landscape){memoryReveal=reveal;}else{weighted(extra,reveal);gap(extra,8);}weighted(extra,button("Insights",false,()->{Script script=current;saveMetrics();RehearsalHistory.show(this,script,()->returnPractice(script));}));}else if(record){recordStatus=button("Start recording",true,this::toggleRecord);prominent(recordStatus);if(!compactReader)weighted(extra,recordStatus);}else if(live){weighted(extra,button("Sections",false,this::readerSections));gap(extra,8);weighted(extra,quietButton("Restart",this::restartReader));}else{TextView tools=quietButton("Tools",()->{});tools.setOnClickListener(v->{ArrayList<String> names=new ArrayList<>();ArrayList<Runnable> calls=new ArrayList<>();names.add("Find section");calls.add(this::readerSections);names.add("Float widget");calls.add(()->{if(prompt!=null)prompt.pause();checkLinked(s,()->floating(s),false);});if(!StudioDialogue.parts(s,prompt.tokens).isEmpty()){names.add("Prepare Studio dialogue");calls.add(()->prepareStudio(s));}if(!directNav){names.add("Previous paragraph");calls.add(()->prompt.cue(-1));names.add("Next paragraph");calls.add(()->prompt.cue(1));names.add("Restart");calls.add(this::restartReader);}names.add("Rehearsal insights");calls.add(()->{saveMetrics();RehearsalHistory.show(this,s,()->returnPractice(s));});menu(tools,names.toArray(new String[0]),i->calls.get(i).run());});weighted(extra,tools);gap(extra,8);weighted(extra,button("Record",false,()->openReader(s,true)));}
        if(!record&&memory==0){gap(extra,8);weighted(extra,button("Full screen",false,this::toggleImmersive));}if(!(compactReader&&record))add(readerControls,extra,-2);if(record){recordInfo=text(finalisingTake?"Saving previous recording…":"Camera preview · not recording",13,MUTED);recordStatus.setEnabled(!finalisingTake);add(readerControls,recordInfo,-2);reviewTake=quietButton("Recording history",()->reviewRecording(s));reviewTake.setVisibility(s.lastTake.isEmpty()?View.GONE:View.VISIBLE);add(readerControls,reviewTake,-2);}
        if(compactReader){LinearLayout fixed=row();if(record){if(!landscape){weighted(fixed,play);gap(fixed,8);}weighted(fixed,recordStatus);}else if(!landscape){weighted(fixed,play);if(memoryReveal!=null){gap(fixed,8);weighted(fixed,memoryReveal);}}if(fixed.getChildCount()>0){gap(root,8);add(root,fixed,-2);readerFixed=fixed;}}
        if(prompt.tokens.words.isEmpty()){prompt.wordFollow=false;prompt.s.speechMode=0;prompt.audible=true;}
        if(record&&s.speechMode==1)prompt.audible=false;
        if(s.speechMode>0&&!record&&!prompt.tokens.words.isEmpty()){if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){prompt.ready=false;requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},33);}else startVoice();}
        updateReader();
    }
    ProgressDialog studioPreparation;
    void cancelStudioPreparation(){
        if(studioPreparation==null)return;
        ProgressDialog dialog=studioPreparation;studioPreparation=null;
        if(partnerVoice!=null)partnerVoice.neural.stop();dialog.dismiss();
    }
    void prepareStudio(Script s){
        if(prompt==null||current!=s)return;
        ArrayList<String[]> parts=StudioDialogue.parts(s,prompt.tokens);
        if(parts.isEmpty()){toast("No Studio dialogue is assigned to the app.");return;}
        prompt.pause();
        new AlertDialog.Builder(this).setTitle("Prepare Studio dialogue?").setMessage(
            "Generate audio for "+parts.size()+" app-spoken "+(parts.size()==1?"passage":"passages")+" before you rehearse, so voices can respond more quickly. This is optional. Audio stays on your device and can be reused while cached. Your script and settings stay unchanged. Unrecognised words may use a device voice.").setNegativeButton("Not now",null).setPositiveButton("Prepare",(d,w)->{
            if(prompt==null||current!=s)return;
            ProgressDialog progress=new ProgressDialog(this);studioPreparation=progress;
            progress.setTitle("Preparing Studio dialogue");progress.setMessage("Generating and saving audio on this device…");progress.setCancelable(true);
            progress.setOnCancelListener(x->cancelStudioPreparation());progress.show();
            partner().neural.prepare(parts,message->{if(studioPreparation==progress)progress.setMessage(message);},result->{
                if(studioPreparation==progress&&!isFinishing()&&!isDestroyed()){studioPreparation=null;progress.dismiss();toast(result);}
            });
        }).show();
    }
    void toggleImmersive(){
        immersive=!immersive;
        readerHeader.setVisibility(immersive?View.GONE:View.VISIBLE);
        readerHeaderGap.setVisibility(immersive?View.GONE:View.VISIBLE);
        readerPanel.setVisibility(immersive?View.GONE:View.VISIBLE);if(readerFixed!=null)readerFixed.setVisibility(immersive?View.GONE:View.VISIBLE);root.requestApplyInsets();if(Build.VERSION.SDK_INT<35){int margin=immersive?0:d(UiLayout.margin(windowWidth()));root.setPadding(margin,immersive?0:d(8),margin,immersive?0:d(12));}
        exitFull.setVisibility(immersive?View.VISIBLE:View.GONE);
        if(Build.VERSION.SDK_INT>=30){WindowInsetsController c=getWindow().getInsetsController();if(c!=null){if(immersive){c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);c.hide(WindowInsets.Type.systemBars());}else c.show(WindowInsets.Type.systemBars());}}
        else getWindow().getDecorView().setSystemUiVisibility(immersive?5894:0);
    }
    void showPacingMenu(){
        if(prompt==null||current==null)return;
        if(PacingMode.locked(recording,finalisingTake)){toast("Stop and save this recording before changing pacing.");return;}
        final PromptView target=prompt;final Script owner=current;
        target.pause();
        String[] choices=new String[3];for(int i=0;i<3;i++)choices[i]=PacingMode.LABELS[i]+"\n"+PacingMode.DETAILS[i];
        AlertDialog.Builder menu=new AlertDialog.Builder(this).setTitle("Pacing mode").setSingleChoiceItems(choices,owner.speechMode,(dialog,i)->{dialog.dismiss();if(prompt==target&&current==owner)changeReaderPacing(i);}).setNegativeButton("Cancel",null);
        if(target.s.speechMode!=owner.speechMode)menu.setTitle("Pacing mode · retry or change");
        menu.setNeutralButton("Help",(dialog,w)->new AlertDialog.Builder(this).setTitle("Choosing a pace").setMessage("Voice follow needs microphone access and follows English speech offline. Pause during silence detects speech rather than matching words. Fixed speed needs no microphone. If access was denied, allow microphone permission in Android app settings. Press Play when ready.").setNeutralButton("Android settings",(d,n)->startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())))).setPositiveButton("Close",null).show());
        menu.show();
    }
    void changeReaderPacing(int mode){
        if(prompt==null||current==null||PacingMode.locked(recording,finalisingTake))return;
        mode=Script.clamp(mode,0,2);prompt.pause();
        if(mode!=current.speechMode&&prompt.metrics!=null){saveMetrics();prompt.metrics=new RehearsalMetrics(prompt.tokens.words.size(),mode,memoryMode,LinkedRevision.hash(current.text));prompt.metrics.partialStart=prompt.readingCharacter()>0;metricsSavedAt=0;}
        boolean releasingSpeech=offline!=null;stopOffline();handler.removeCallbacks(voicePoll);if(voice!=null){voice.stop();voice=null;}
        current.speechMode=mode;current.voice=mode==1;prompt.changePacing(prompt.tokens.words.isEmpty()?0:mode);
        save();
        if(mode>0&&!cameraMode&&!prompt.tokens.words.isEmpty()){
            if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){prompt.ready=false;requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},33);}else if(releasingSpeech&&mode==1){PromptView target=prompt;target.ready=false;speechState="Preparing microphone…";handler.postDelayed(()->{if(prompt==target&&current!=null&&current.speechMode==1&&!target.ready&&voice==null)startVoice();},250);}else startVoice();
        }
        updateReader();pace.announceForAccessibility("Pacing changed. Press Play when ready.");
    }
    void fallbackPacing(String reason){
        if(prompt==null||current==null)return;
        prompt.pause();if(prompt.metrics!=null)prompt.metrics.usedFallback=true;
        prompt.changePacing(0);speechError=true;speechState=reason+" · fixed speed available. Tap pacing to retry.";updateReader();
    }
    void toggle(){if(prompt!=null){if(prompt.finished)restartReader();prompt.toggle();updateReader();}}
    void adjust(int delta){if(current!=null&&prompt!=null&&!prompt.wordFollow){current.wpm=Script.clamp(current.wpm+delta,40,300);prompt.s.wpm=current.wpm;save();updateReader();pace.announceForAccessibility("Reading pace: "+current.wpm+" words per minute");}}
    boolean wasPlaying;
    void saveMetrics(){if(prompt==null||prompt.metrics==null||current==null||!prompt.metrics.meaningful())return;prompt.metrics.position=prompt.progress();current.rehearsalHistory=RehearsalMetrics.upsert(current.rehearsalHistory,prompt.metrics.snapshot());metricsSavedAt=SystemClock.elapsedRealtime();save();}
    void restartReader(){if(prompt==null)return;prompt.pause();saveMetrics();if(prompt.metrics!=null)prompt.metrics=new RehearsalMetrics(prompt.tokens.words.size(),current.speechMode,memoryMode,LinkedRevision.hash(current.text));prompt.seek(0);prompt.elapsed=0;runLogged=false;}
    void updateReader(){if(prompt==null||current==null||stats==null||play==null||seek==null)return;if(wasPlaying&&!prompt.playing&&partnerVoice!=null)partnerVoice.stop();wasPlaying=prompt.playing;if(!cameraMode&&memoryMode==0&&prompt.layout!=null){current.position(liveMode,prompt.progress());current.anchor(liveMode,prompt.readingCharacter(),prompt.s.text.hashCode());}float position=prompt.progress();if(!movingSeek)seek.setProgress((int)(position*1000));play.setEnabled(prompt.ready);play.setText(!prompt.ready?"Preparing…":prompt.playing?"Pause":"Play");String paceLabel=PacingMode.chip(current.speechMode,prompt.s.speechMode,current.wpm);String paceText=paceLabel+" ▾";if(!paceText.contentEquals(pace.getText()))pace.setText(paceText);String paceDescription="Pacing mode: "+paceLabel+". Change pacing";if(!paceDescription.contentEquals(pace.getContentDescription()==null?"":pace.getContentDescription()))pace.setContentDescription(paceDescription);if(slower!=null&&faster!=null){int visibility=current.showWpmControls(prompt.wordFollow)?View.VISIBLE:View.GONE;if(slower.getVisibility()!=visibility){slower.setVisibility(visibility);faster.setVisibility(visibility);slowerGap.setVisibility(visibility);fasterGap.setVisibility(visibility);if(paceControls!=null)paceControls.setVisibility(visibility);}slower.setText(prompt.wordFollow?"− WPM":"− WPM\n"+Math.max(40,current.wpm-10));faster.setText(prompt.wordFollow?"+ WPM":"+ WPM\n"+Math.min(300,current.wpm+10));slower.setEnabled(!prompt.wordFollow&&current.wpm>40);faster.setEnabled(!prompt.wordFollow&&current.wpm<300);slower.setContentDescription("Decrease reading pace by 10 words per minute");faster.setContentDescription("Increase reading pace by 10 words per minute");}stats.setText(Math.round(position*100)+"%  ·  "+Script.duration(prompt.elapsed/1000)+" elapsed"+(!prompt.wordFollow?"  ·  "+Script.duration(Math.round((1-position)*prompt.tokens.words.size()*60.0/current.wpm))+" left":""));String status=!speechState.isEmpty()?speechState:recordedAudio!=null?(recordedAudio.speaking?"Voice detected":"Listening"):voice!=null?(voice.speaking?"Voice detected":"Listening"):"";if(recordedAudio!=null&&prompt.s.speechMode==2&&"Offline speech ready".equals(status))status=prompt.canListen()?"Listening offline · recording":"Offline speech ready · recording";if(cameraMode&&!recording&&current.speechMode>0&&status.isEmpty())status="Microphone pacing begins when recording starts";if(!status.contentEquals(speechStatus.getText()))speechStatus.setText(status);speechStatus.setVisibility(status.isEmpty()?View.GONE:View.VISIBLE);
        syncSpeech();if(prompt.metrics!=null&&prompt.metrics.meaningful()&&SystemClock.elapsedRealtime()-metricsSavedAt>15000)saveMetrics();
        if(prompt.finished&&!runLogged){runLogged=true;if(testing()){toast("Test complete. Return to setup to adjust or finish.");}else if(!cameraMode){if(!liveMode){current.runs++;current.lastSeconds=prompt.elapsed/1000;saveMetrics();}save();Script completed=current;boolean presented=liveMode;handler.post(()->{if(prompt!=null&&current==completed&&prompt.finished&&!prompt.s.loop)new AlertDialog.Builder(this).setTitle(presented?"Presentation complete":memoryMode>0?"Memorisation complete":"Rehearsal complete").setMessage("Elapsed: "+Script.duration(prompt.elapsed/1000)).setNegativeButton("Library",(d,w)->library()).setNeutralButton(presented?"Close":"Insights",(d,w)->{if(!presented)RehearsalHistory.show(this,completed,()->returnPractice(completed));}).setPositiveButton("Read again",(d,w)->{restartReader();updateReader();}).show();});}}if(prompt.playing&&position<.05f)runLogged=false;}
    void startVoice(){if(prompt==null||cameraMode||current==null||current.speechMode==0||prompt.tokens.words.isEmpty())return;if(prompt.s.speechMode!=current.speechMode)prompt.changePacing(current.speechMode);if(current.speechMode==2){startOffline();return;}if(voice!=null)voice.stop();voice=new VoiceGate();if(!voice.start(this)){voice=null;fallbackPacing("Microphone unavailable");return;}prompt.ready=true;speechState="";speechError=false;handler.removeCallbacks(voicePoll);handler.post(voicePoll);}
    PartnerVoice partner(){if(partnerVoice==null)partnerVoice=new PartnerVoice(this);return partnerVoice;}
    String voiceChoice(Script s,String name){return s.voiceChoice(name);}
    void choosePartnerVoice(Script s,String name,Runnable refresh){
        VoicePicker.choose(this,name,voiceChoice(s,name),key->{try{JSONObject o=new JSONObject(s.partnerVoices);o.put(name,key);s.partnerVoices=o.toString();save();refresh.run();}catch(Exception e){toast("Could not save voice choice");}});
    }
    void playPartnerLine(String line){
        if(prompt==null||cameraMode||liveMode)return;final PromptView target=prompt;int split=line.indexOf('|');String speaker=split<0?"Partner":line.substring(0,split), words=split<0?line:line.substring(split+1);
        PartnerVoice engine=partner();if(prompt!=target||!target.playing||target.cueUntil!=Long.MAX_VALUE)return;
        engine.speak(words,voiceChoice(current,speaker),speaker,()->{if(prompt==target){if(testing())testPartner=true;target.finishPartner();}},message->{if(prompt!=target||!target.playing||target.cueUntil!=Long.MAX_VALUE)return;new AlertDialog.Builder(this).setTitle("Could not play "+speaker+"’s line").setMessage(message).setCancelable(false).setNegativeButton("Pause",(d,w)->{target.pause();updateReader();}).setNeutralButton("Skip line",(d,w)->target.skipPartner()).setPositiveButton("Recover",(d,w)->{target.pause();new AlertDialog.Builder(this).setTitle("Recover partner voice").setItems(new String[]{"Choose replacement voice","Retry line (press Play)"},(dialog,i)->{if(i==0)choosePartnerVoice(current,speaker,this::updateReader);else updateReader();}).setNegativeButton("Cancel",null).show();}).show();});
    }
    void startOffline(){
        if(offline!=null||prompt==null)return;
        if(prompt.tokens.words.isEmpty()){toast("No spoken words in this rehearsal.");prompt.wordFollow=false;prompt.ready=true;return;}
        final PromptView target=prompt;target.ready=false;speechState="Preparing offline speech…";speechRevision=-1;speechError=false;
        offline=new OfflineSpeech(this,new OfflineSpeech.Listener(){
            public void status(String status,boolean error){if(prompt!=target)return;boolean wasPreparing=!target.ready;speechState=status;speechError=error;target.ready=!status.startsWith("Preparing");if(error){fallbackPacing("Speech recognition unavailable");}else if(wasPreparing&&target.ready&&recording&&!target.playing)target.toggle();updateReader();}
            public void words(String words,boolean end,int gen){if(prompt!=target||offline==null||gen!=offline.generation()||!target.canListen()||matcher==null)return;int matched=matcher.accept(words,end);if(testing()&&matched>target.wordIndex)testMatched=true;target.advanceWords(matched,matcher.recentMatches());}
        },cameraMode);syncSpeech();
    }
    void syncSpeech(){
        if(prompt==null||offline==null||speechError)return;
        boolean listen=prompt.canListen();if(speechRevision!=prompt.revision||listen!=speechListening){speechRevision=prompt.revision;speechListening=listen;matcher=new SpeechMatcher(prompt.tokens,prompt.wordIndex);offline.reset();}
        offline.listen(listen);
    }
    void stopOffline(){speechListening=false;if(offline!=null){offline.close();offline=null;}matcher=null;speechRevision=-1;speechState="";speechError=false;}
    final Runnable voicePoll=new Runnable(){public void run(){if(prompt!=null&&(voice!=null||recordedAudio!=null)){if(prompt.s.speechMode==1){prompt.audible=recordedAudio!=null?recordedAudio.speaking:voice.speaking;if(testing()&&prompt.audible)testSpeech=true;}if(recordedAudio!=null&&recordedAudio.failed){toast("Microphone capture stopped; ending this take.");finishRecording();return;}handler.postDelayed(this,80);}}};
    void stopSession(){cancelStudioPreparation();if(partnerVoice!=null)partnerVoice.stop();stopOffline();if(prompt!=null){prompt.pause();saveMetrics();if(current!=null&&!cameraMode&&memoryMode==0&&prompt.layout!=null){current.position(liveMode,prompt.progress());current.anchor(liveMode,prompt.readingCharacter(),prompt.s.text.hashCode());}prompt=null;wasPlaying=false;save();}handler.removeCallbacks(voicePoll);if(voice!=null){voice.stop();voice=null;}releaseCamera();}
    void floating(Script s){if(s.text.trim().isEmpty()){toast("Add a script first.");return;}if(!Settings.canDrawOverlays(this)){current=s;startActivityForResult(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())),13);return;}if(prompt!=null)prompt.pause();Intent i=new Intent(this,FloatingPrompt.class);try{i.putExtra("script",s.json().toString());if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);toast("Floating prompt opened. Switch to your camera or streaming app.");}catch(Exception e){toast("Could not open floating prompt");}}
    void explainRecording(Script s){
        if(s.words()==0){toast("Add some spoken script text first.");return;}
        new AlertDialog.Builder(this).setTitle("Record a video take")
            .setMessage("Practise a presentation or film yourself while reading your script over the camera preview. The script is not included in the saved video.\n\nTap Start recording to begin capturing video and microphone audio. Tap Stop recording to finish and save your take to your device. On Android 10 and later, look in Movies/Teleprompter.\n\nApp-spoken dialogue is shown as text in recording mode. Your selected pacing mode still applies; microphone-based pacing works while recording.")
            .setPositiveButton("Continue to recording",(dialog,which)->startCamera(s))
            .setNegativeButton("Cancel",null).show();
    }
    void startCamera(Script s){if(s.text.trim().isEmpty()){toast("Add some script text first.");return;}current=s;if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.CAMERA,Manifest.permission.RECORD_AUDIO},32);return;}reader(s,true);}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==36&&settingsScreen!=null){settingsScreen.permission(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED);return;}if(r==32&&current!=null){if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)reader(current,true);else toast("Camera and microphone permissions are required for recording.");}if(r==33&&prompt!=null&&current!=null&&current.speechMode>0&&!cameraMode){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startVoice();else {if(prompt!=null&&current!=null&&current.speechMode>0)fallbackPacing("Microphone permission denied");}}}
    android.hardware.Camera.CameraInfo cameraInfo; int cameraId; SurfaceHolder cameraHolder;
    void openCamera(SurfaceHolder h){if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){toast("Camera permission is required.");return;}try{cameraHolder=h;int n=android.hardware.Camera.getNumberOfCameras();if(n==0)throw new Exception();cameraId=0;for(int i=0;i<n;i++){android.hardware.Camera.CameraInfo info=new android.hardware.Camera.CameraInfo();android.hardware.Camera.getCameraInfo(i,info);if(info.facing==android.hardware.Camera.CameraInfo.CAMERA_FACING_FRONT){cameraId=i;break;}}cameraInfo=new android.hardware.Camera.CameraInfo();android.hardware.Camera.getCameraInfo(cameraId,cameraInfo);camera=android.hardware.Camera.open(cameraId);camera.setDisplayOrientation(cameraOrientation());camera.setPreviewDisplay(h);camera.startPreview();}catch(Exception e){releaseCamera();toast("Camera preview unavailable.");}}
    int degrees(){int r=getWindowManager().getDefaultDisplay().getRotation();return r==Surface.ROTATION_90?90:r==Surface.ROTATION_180?180:r==Surface.ROTATION_270?270:0;}
    int cameraOrientation(){int d=degrees();return cameraInfo.facing==android.hardware.Camera.CameraInfo.CAMERA_FACING_FRONT?(360-(cameraInfo.orientation+d)%360)%360:(cameraInfo.orientation-d+360)%360;}
    void toggleRecord(){if(finalisingTake){toast("Finishing previous recording…");return;}if(recording){finishRecording();return;}if(camera==null){toast("Camera unavailable");return;}if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){toast("Camera and microphone permission are required.");return;}try{
        java.io.File dir=new java.io.File(getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES),"Takes");if(!dir.exists()&&!dir.mkdirs())throw new Exception("Storage unavailable");recordingFile=new java.io.File(dir,"Take-"+System.currentTimeMillis()+".mp4");
        camera.unlock();recorder=new android.media.MediaRecorder();recorder.setCamera(camera);boolean shared=current.speechMode>0; if(!shared)recorder.setAudioSource(android.media.MediaRecorder.AudioSource.CAMCORDER);recorder.setVideoSource(android.media.MediaRecorder.VideoSource.CAMERA);
        int quality=android.media.CamcorderProfile.hasProfile(cameraId,android.media.CamcorderProfile.QUALITY_1080P)?android.media.CamcorderProfile.QUALITY_1080P:android.media.CamcorderProfile.QUALITY_HIGH;android.media.CamcorderProfile profile=android.media.CamcorderProfile.get(cameraId,quality);if(!shared)recorder.setProfile(profile);else{recorder.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4);recorder.setVideoEncoder(profile.videoCodec);recorder.setVideoSize(profile.videoFrameWidth,profile.videoFrameHeight);recorder.setVideoFrameRate(profile.videoFrameRate);recorder.setVideoEncodingBitRate(profile.videoBitRate);}recorder.setOrientationHint(cameraInfo.facing==android.hardware.Camera.CameraInfo.CAMERA_FACING_FRONT?(cameraInfo.orientation+degrees())%360:(cameraInfo.orientation-degrees()+360)%360);
        recorder.setOutputFile(recordingFile.getAbsolutePath());recorder.setPreviewDisplay(cameraHolder.getSurface());recorder.prepare();recorder.start();long videoStart=System.nanoTime();if(shared){prompt.pause();if(prompt.s.speechMode!=current.speechMode)prompt.changePacing(current.speechMode);if(current.speechMode==2){startOffline();}recordedAudio=new CaptureAudio(this,new java.io.File(dir,recordingFile.getName()+".pcm"),videoStart,bytes->{OfflineSpeech recognizer=offline;if(recognizer!=null)recognizer.feed(bytes);});handler.removeCallbacks(voicePoll);handler.post(voicePoll);}recording=true;recordStarted=SystemClock.elapsedRealtime();recordStatus.setText("Stop & save");recordStatus.setBackground(controlBackground(true,false,true));recordStatus.setTextColor(palette.onDanger);handler.removeCallbacks(recordTick);handler.post(recordTick);if(!prompt.playing&&prompt.ready)prompt.toggle();
        }catch(Exception e){if(recordedAudio!=null){recordedAudio.stop();recordedAudio.file.delete();recordedAudio=null;}stopOffline();if(recorder!=null){recorder.release();recorder=null;}if(camera!=null)try{camera.lock();camera.startPreview();}catch(Exception ignored){}if(recordingFile!=null)recordingFile.delete();toast("Recording could not start: "+e.getMessage());}}
    final Runnable recordTick=new Runnable(){public void run(){if(!recording)return;if(recordInfo!=null){recordInfo.setText("● REC · "+Script.duration((SystemClock.elapsedRealtime()-recordStarted)/1000)+" · microphone active");recordInfo.setTextColor(palette.danger);}handler.postDelayed(this,500);}};
    void recordMessage(String message,boolean busy){finalisingTake=busy;if(recordStatus!=null){recordStatus.setEnabled(!busy);recordStatus.setText(busy?"Saving…":"Start recording");recordStatus.setBackground(controlBackground(true,false));recordStatus.setTextColor(actionColors(true,false));}if(recordInfo!=null){recordInfo.setTextColor(MUTED);recordInfo.setText(message);}}
    void finishRecording(){if(!recording)return;recording=false;handler.removeCallbacks(recordTick);Script owner=current;boolean ok=true;
        CaptureAudio audio=recordedAudio;recordedAudio=null;if(audio!=null)audio.stop();stopOffline();handler.removeCallbacks(voicePoll);
        try{recorder.stop();}catch(Exception e){ok=false;}try{recorder.release();}catch(Exception ignored){}recorder=null;if(camera!=null)try{camera.lock();camera.startPreview();}catch(Exception ignored){}recordMessage("Saving recording…",true);if(prompt!=null){prompt.pause();prompt.changePacing(current.speechMode);prompt.ready=true;}
        final java.io.File video=recordingFile;
        if(!ok){if(video!=null)video.delete();if(audio!=null)audio.file.delete();recordMessage("Recording too short or could not be saved.",false);toast("Recording was too short or could not be saved.");return;}
        if(audio==null){publishTake(video,owner);return;}
        finalisingTake=true;toast("Combining video and microphone audio…");
        io.execute(()->{java.io.File output=new java.io.File(video.getParentFile(),"Final-"+video.getName());try{
            if(audio.failed)throw new java.io.IOException("Microphone capture was interrupted");
            CaptureAudio.mux(video,audio.file,output,audio.rate,audio.offsetUs);video.delete();audio.file.delete();runOnUiThread(()->{if(!io.isShutdown())publishTake(output,owner);else rememberTake(owner,Uri.fromFile(output),output.getName(),"Take saved in app storage");});
        }catch(Exception e){output.delete();runOnUiThread(()->{recordMessage("Audio could not be combined. Original files retained.",false);toast("Could not combine audio. Video and raw audio retained in app storage: "+video.getName());});}});
    }
    void readerSections(){if(prompt==null)return;PromptView target=prompt;target.pause();sections(target.s.text,pos->{if(prompt==target){target.seekChar(pos);target.pause();}});}
    void sections(String value,java.util.function.IntConsumer callback){
        LinearLayout box=col();box.setPadding(d(16),0,d(16),0);EditText search=field("Find section or words","",false);add(box,search,-2);
        TextView empty=text("No matching sections",14,MUTED);empty.setVisibility(View.GONE);add(box,empty,-2);ListView results=new ListView(this);box.addView(results,new LinearLayout.LayoutParams(-1,d(Math.max(100,Math.min(410,windowHeight()/2)))));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Go to section").setView(box).setNegativeButton("Cancel",null).create();
        Runnable update=()->{java.util.List<ScriptSections.Section> found=ScriptSections.list(value,search.getText().toString());empty.setVisibility(found.isEmpty()?View.VISIBLE:View.GONE);String[] labels=new String[found.size()];for(int i=0;i<labels.length;i++)labels[i]=found.get(i).label;results.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,labels));results.setOnItemClickListener((p,v,i,id)->{dialog.dismiss();callback.accept(found.get(i).start);});};search.addTextChangedListener(watch(update));update.run();dialog.show();
    }
    void rememberTake(Script owner,Uri uri,String name,String message){if(owner!=null){TakeHistory.add(owner,uri.toString(),name,System.currentTimeMillis());save();}recordMessage(message,false);if(current==owner&&reviewTake!=null)reviewTake.setVisibility(View.VISIBLE);toast(message);}
    void publishTake(java.io.File file,Script owner){if(file==null){recordMessage("Recording unavailable",false);return;}if(Build.VERSION.SDK_INT>=29){io.execute(()->{Uri uri=null;try{ContentValues v=new ContentValues();v.put(android.provider.MediaStore.Video.Media.DISPLAY_NAME,file.getName());v.put(android.provider.MediaStore.Video.Media.MIME_TYPE,"video/mp4");v.put(android.provider.MediaStore.Video.Media.RELATIVE_PATH,"Movies/Teleprompter");v.put(android.provider.MediaStore.Video.Media.IS_PENDING,1);uri=getContentResolver().insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,v);if(uri==null)throw new Exception();try(java.io.InputStream in=new java.io.FileInputStream(file);java.io.OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new Exception();byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}v.clear();v.put(android.provider.MediaStore.Video.Media.IS_PENDING,0);getContentResolver().update(uri,v,null,null);file.delete();final Uri saved=uri;runOnUiThread(()->rememberTake(owner,saved,file.getName(),"Take saved to Movies/Teleprompter"));}catch(Exception e){if(uri!=null)getContentResolver().delete(uri,null,null);runOnUiThread(()->rememberTake(owner,Uri.fromFile(file),file.getName(),"Take saved in app storage"));}});}else rememberTake(owner,Uri.fromFile(file),file.getName(),"Take saved in app storage");}
    void leaveReader(Script s){if(recording){new AlertDialog.Builder(this).setTitle("Stop and save recording?").setMessage("Your current take will be saved before you leave.").setNegativeButton("Keep recording",null).setPositiveButton("Stop and save",(d,w)->{finishRecording();if(practiceOrigin)returnPractice(s);else editor(s);}).show();}else if(liveMode)library();else if(practiceOrigin)returnPractice(s);else editor(s);}
    void reviewRecording(Script s){
        JSONArray takes=TakeHistory.records(s);if(takes.length()==0){toast("No saved recording yet.");return;}
        String[] labels=new String[takes.length()];for(int i=0;i<labels.length;i++){JSONObject o=takes.optJSONObject(i);long time=o.optLong("time");labels[i]=o.optString("name","Recording")+(time>0?"\n"+java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(time)):"\nEarlier recording");}
        new AlertDialog.Builder(this).setTitle("Recording history").setItems(labels,(d,i)->{JSONObject o=takes.optJSONObject(i);new AlertDialog.Builder(this).setTitle(o.optString("name")).setItems(new String[]{"Play recording","Compare with another take","Rename in history","Export video copy","Remove from history","Delete video and history"},(x,j)->{if(j==0)playTake(o);else if(j==1){compareTakes(takes,i);}else if(j==2){EditText name=field("Take name",o.optString("name"),false);new AlertDialog.Builder(this).setTitle("Rename take").setView(name).setNegativeButton("Cancel",null).setPositiveButton("Save",(a,b)->{String n=name.getText().toString().trim();if(!n.isEmpty()){try{o.put("name",n);TakeHistory.update(s,takes);save();}catch(Exception ignored){}}reviewRecording(s);}).show();}else if(j==3){exportTake(o);}else if(j==5){deleteTake(s,takes,i);}else new AlertDialog.Builder(this).setTitle("Remove this history entry?").setMessage("The video file stays on your device.").setNegativeButton("Cancel",null).setPositiveButton("Remove",(a,b)->{takes.remove(i);TakeHistory.update(s,takes);save();if(takes.length()>0)reviewRecording(s);else if(reviewTake!=null)reviewTake.setVisibility(View.GONE);}).show();}).setNegativeButton("Back",(x,j)->reviewRecording(s)).show();}).setNegativeButton("Close",null).show();
    }
    void compareTakes(JSONArray takes,int first){ArrayList<String> names=new ArrayList<>();ArrayList<JSONObject> choices=new ArrayList<>();for(int i=0;i<takes.length();i++)if(i!=first){JSONObject o=takes.optJSONObject(i);choices.add(o);names.add(o.optString("name"));}if(choices.isEmpty()){toast("Record another take to compare.");return;}new AlertDialog.Builder(this).setTitle("Compare with").setItems(names.toArray(new String[0]),(d,i)->{JSONObject a=takes.optJSONObject(first),b=choices.get(i);LinearLayout box=col();VideoView video=new VideoView(this);add(box,video,Math.min(320,windowHeight()/2));TextView label=heading(a.optString("name"),16);add(box,label,-2);Runnable playA=()->{label.setText(a.optString("name"));video.setVideoURI(Uri.parse(a.optString("uri")));video.start();};Runnable playB=()->{label.setText(b.optString("name"));video.setVideoURI(Uri.parse(b.optString("uri")));video.start();};actionRow(box,button("Play first take",false,playA),button("Play second take",false,playB));AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Compare recordings").setView(box).setPositiveButton("Close",null).create();video.setOnErrorListener((m,w,x)->{toast("Video unavailable");return true;});dialog.setOnDismissListener(x->video.stopPlayback());dialog.show();playA.run();}).setNegativeButton("Cancel",null).show();}
    Uri pendingTakeExport;
    void exportTake(JSONObject o){pendingTakeExport=Uri.parse(o.optString("uri"));Intent pick=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("video/mp4");String name=o.optString("name","Recording");pick.putExtra(Intent.EXTRA_TITLE,name.endsWith(".mp4")?name:name+".mp4");startActivityForResult(pick,57);}
    void finishTakeExport(int result,Intent data){Uri source=pendingTakeExport;pendingTakeExport=null;if(result!=RESULT_OK||data==null||source==null||data.getData()==null)return;Uri destination=data.getData();io.execute(()->{try(java.io.InputStream in=getContentResolver().openInputStream(source);java.io.OutputStream out=getContentResolver().openOutputStream(destination)){if(in==null||out==null)throw new Exception();byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);runOnUiThread(()->toast("Video copy exported"));}catch(Exception e){runOnUiThread(()->toast("Could not export this video"));}});}
    void deleteTake(Script s,JSONArray takes,int i){JSONObject o=takes.optJSONObject(i);new AlertDialog.Builder(this).setTitle("Permanently delete this video?").setMessage("The original recording and its history entry will be removed. Exported copies are unaffected.").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{try{Uri uri=Uri.parse(o.optString("uri"));boolean deleted;if("content".equals(uri.getScheme()))deleted=getContentResolver().delete(uri,null,null)>0;else if("file".equals(uri.getScheme())){java.io.File file=new java.io.File(uri.getPath()).getCanonicalFile();java.io.File root=new java.io.File(getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES),"Takes").getCanonicalFile();deleted=file.getPath().startsWith(root.getPath()+java.io.File.separator)&&file.delete();}else deleted=false;if(!deleted){toast("Could not remove video. You can remove its history entry separately.");return;}takes.remove(i);TakeHistory.update(s,takes);save();if(takes.length()>0)reviewRecording(s);else if(reviewTake!=null)reviewTake.setVisibility(View.GONE);}catch(Exception e){toast("Android prevented video deletion. Use your gallery or file manager.");}}).show();}
    void playTake(JSONObject take){VideoView video=new VideoView(this);video.setVideoURI(Uri.parse(take.optString("uri")));video.setOnErrorListener((m,w,x)->{toast("This recording is no longer available on your device.");return true;});AlertDialog dialog=new AlertDialog.Builder(this).setTitle(take.optString("name","Recording")).setView(video).setPositiveButton("Close",null).create();dialog.setOnDismissListener(d->video.stopPlayback());dialog.show();dialog.getWindow().setLayout(-1,d(Math.min(windowHeight()-50,520)));MediaController media=new MediaController(this);media.setAnchorView(video);video.setMediaController(media);video.start();}
    void releaseCamera(){if(recording)finishRecording();if(recorder!=null){try{recorder.release();}catch(Exception ignored){}recorder=null;}if(camera!=null){try{camera.stopPreview();camera.release();}catch(Exception ignored){}camera=null;}}
    @Override public boolean dispatchKeyEvent(KeyEvent e){if("settings".equals(screen)&&settingsScreen!=null&&settingsScreen.remote(e))return true;if("reader".equals(screen)&&prompt!=null&&current.remoteKeys){int k=e.getKeyCode();View focus=getCurrentFocus();if(focus!=null&&focus!=prompt&&(k==KeyEvent.KEYCODE_ENTER||k==KeyEvent.KEYCODE_DPAD_CENTER||k==KeyEvent.KEYCODE_DPAD_UP||k==KeyEvent.KEYCODE_DPAD_DOWN||k==KeyEvent.KEYCODE_DPAD_LEFT||k==KeyEvent.KEYCODE_DPAD_RIGHT||k==KeyEvent.KEYCODE_SPACE))return super.dispatchKeyEvent(e);if(k==KeyEvent.KEYCODE_SPACE||k==KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE||k==KeyEvent.KEYCODE_ENTER||k==KeyEvent.KEYCODE_DPAD_CENTER||k==KeyEvent.KEYCODE_VOLUME_UP||k==KeyEvent.KEYCODE_VOLUME_DOWN||k==KeyEvent.KEYCODE_DPAD_UP||k==KeyEvent.KEYCODE_DPAD_DOWN||k==KeyEvent.KEYCODE_DPAD_LEFT||k==KeyEvent.KEYCODE_DPAD_RIGHT||k==KeyEvent.KEYCODE_PAGE_UP||k==KeyEvent.KEYCODE_PAGE_DOWN){if(e.getAction()==KeyEvent.ACTION_DOWN){if(k==KeyEvent.KEYCODE_VOLUME_UP||k==KeyEvent.KEYCODE_DPAD_RIGHT)adjust(10);else if(k==KeyEvent.KEYCODE_VOLUME_DOWN||k==KeyEvent.KEYCODE_DPAD_LEFT)adjust(-10);else if(k==KeyEvent.KEYCODE_DPAD_UP||k==KeyEvent.KEYCODE_PAGE_UP)prompt.step(-1);else if(k==KeyEvent.KEYCODE_DPAD_DOWN||k==KeyEvent.KEYCODE_PAGE_DOWN)prompt.step(1);else if(e.getRepeatCount()==0)toggle();}return true;}}return super.dispatchKeyEvent(e);}
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);if("settings".equals(screen)&&settingsScreen!=null){settingsScreen.refresh();return;}if("analytics".equals(screen)&&current!=null){RehearsalHistory.show(this,current,analyticsBack==null?this::library:analyticsBack);return;}if("reader".equals(screen)&&prompt!=null&&!recording){boolean wasPlaying=prompt.playing;long elapsed=prompt.elapsed;boolean wasFull=immersive;int memorise=memoryMode;int anchor=prompt.readingCharacter();RehearsalMetrics metrics=prompt.metrics;reader(current,cameraMode,liveMode,memorise);prompt.elapsed=elapsed;if(metrics!=null)prompt.metrics=metrics;if(memorise>0){prompt.restoreChar(anchor);}if(wasFull)toggleImmersive();if(wasPlaying&&prompt.ready){prompt.playing=true;prompt.countdownEnd=0;prompt.invalidate();}}else if("global".equals(screen))GlobalSettings.show(this);else if("speakerPrefs".equals(screen))GlobalSettings.speakers(this);else if("practice".equals(screen)&&current!=null)returnPractice(current);else if("import".equals(screen))importOptions();else if("library".equals(screen))library();else if("editor".equals(screen)&&current!=null){int pos=Math.max(0,bodyEdit.getSelectionStart());boolean focused=bodyEdit.hasFocus();saveEditor();editor(current);if(focused){bodyEdit.requestFocus();bodyEdit.setSelection(Math.min(pos,bodyEdit.length()));}}else if("onboarding".equals(screen)&&onboarding!=null){onboarding.captureNames();onboarding.show();}}
    @Override protected void onPause(){super.onPause();if(settingsScreen!=null&&"settings".equals(screen))settingsScreen.stop();cancelStudioPreparation();if(onboarding!=null&&"onboarding".equals(screen))onboarding.storeDraft();if(partnerVoice!=null)partnerVoice.stop();stopOffline();saveEditor();if(prompt!=null){prompt.pause();saveMetrics();}if(voice!=null){voice.stop();voice=null;handler.removeCallbacks(voicePoll);}if(cameraMode)releaseCamera();save();}
    @Override protected void onResume(){super.onResume();if(settingsScreen!=null&&"settings".equals(screen))settingsScreen.refresh();if(prompt!=null&&current!=null&&current.speechMode>0&&!cameraMode&&voice==null&&offline==null&&checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)startVoice();if(cameraMode&&prompt!=null&&camera==null&&cameraHolder!=null&&cameraHolder.getSurface().isValid())openCamera(cameraHolder);}
    @Override public void onBackPressed(){if("global".equals(screen)||"import".equals(screen)){library();return;}if("speakerPrefs".equals(screen)){GlobalSettings.show(this);return;}if("practice".equals(screen)){Runnable back=practiceBack==null?this::library:practiceBack;practiceOrigin=false;back.run();return;}if("analytics".equals(screen)){if(analyticsBack!=null)analyticsBack.run();else library();return;}if("settings".equals(screen)&&settingsScreen!=null){settingsScreen.back();return;}if("onboarding".equals(screen)&&onboarding!=null){onboarding.back();return;}if("reader".equals(screen)){if(immersive){toggleImmersive();return;}if(testing())returnToSetup();else leaveReader(current);}else if("editor".equals(screen)){library();}else super.onBackPressed();}
    @Override protected void onDestroy(){if(settingsScreen!=null)settingsScreen.stop();stopSession();if(partnerVoice!=null){partnerVoice.close();partnerVoice=null;}handler.removeCallbacksAndMessages(null);io.shutdown();super.onDestroy();}
}
