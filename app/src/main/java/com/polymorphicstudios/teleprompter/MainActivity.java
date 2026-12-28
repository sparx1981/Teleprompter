package com.polymorphicstudios.teleprompter;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
    static final int BG=0xff101319, PANEL=0xff1c232d, LINE=0xff34404c, INK=0xfff3f6f8, MUTED=0xffa8b5c3, MINT=0xff83e8ca;
    final ArrayList<Script> scripts=new ArrayList<>();
    final ExecutorService io=Executors.newSingleThreadExecutor();
    Script current; LinearLayout root, list; EditText titleEdit, bodyEdit; PromptView prompt; TextView play, stats, pace, recordStatus; SeekBar seek; boolean movingSeek, runLogged, recording;
    String screen="library", query=""; long runStart; VoiceGate voice; android.hardware.Camera camera; android.media.MediaRecorder recorder; java.io.File recordingFile; boolean cameraMode, immersive; LinearLayout readerControls; View readerHeader, readerHeaderGap; TextView exitFull;
    final Handler handler=new Handler(Looper.getMainLooper());
    @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);load();if(state!=null){String id=state.getString("script");for(Script s:scripts)if(s.id.equals(id))current=s;}library();handleIntent(getIntent());}
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);handleIntent(i);}
    void handleIntent(Intent i){if(i==null||!Intent.ACTION_SEND.equals(i.getAction()))return;CharSequence t=i.getCharSequenceExtra(Intent.EXTRA_TEXT);Uri uri=i.getParcelableExtra(Intent.EXTRA_STREAM);if(uri!=null){importFile(uri);return;}if(t!=null){String v=t.toString();if(v.trim().startsWith("https://")&&!v.trim().contains("\n")){linkDialog(v.trim());}else create("Shared script",v,"");}}
    @Override protected void onSaveInstanceState(Bundle b){saveEditor();save();if(current!=null)b.putString("script",current.id);super.onSaveInstanceState(b);}
    void load(){try{JSONArray a=new JSONArray(getPreferences(0).getString("scripts","[]"));for(int i=0;i<a.length();i++)scripts.add(Script.from(a.getJSONObject(i)));}catch(Exception ignored){}
        if(!getPreferences(0).getBoolean("initialised",false)){Script s=new Script();s.title="Your first take";s.text="Welcome to Teleprompter.\n\nGreat presentations start with a clear message and a comfortable pace.\n\nTake a breath. Look towards the camera. Speak as if you are talking to one person.\n\nUse the controls to find your natural reading speed, and tap the screen to pause whenever you need to.\n\nYou are ready for your first take.";scripts.add(s);save();}
    }
    void save(){try{JSONArray a=new JSONArray();for(Script s:scripts)a.put(s.json());getPreferences(0).edit().putString("scripts",a.toString()).putBoolean("initialised",true).apply();}catch(Exception ex){toast("Could not save scripts");}}
    int d(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(d(radius));return g;}
    GradientDrawable outlined(int color){GradientDrawable g=shape(color,13);g.setStroke(d(1),LINE);return g;}
    TextView text(String v,int size,int color){TextView t=new TextView(this);t.setText(v);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);t.setFontFeatureSettings("kern");return t;}
    TextView heading(String v,int size){TextView t=text(v,size,INK);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
    TextView button(String v,boolean primary,Runnable r){TextView t=text(v,14,primary?BG:INK);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));t.setGravity(Gravity.CENTER);t.setPadding(d(13),d(10),d(13),d(10));t.setMinHeight(d(48));t.setBackground(shape(primary?MINT:PANEL,12));t.setClickable(true);t.setFocusable(true);t.setOnClickListener(x->r.run());return t;}
    void add(LinearLayout parent,View v,int height){parent.addView(v,new LinearLayout.LayoutParams(-1,height<0?height:d(height)));}
    void gap(LinearLayout parent,int size){View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(parent.getOrientation()==0?d(size):1,parent.getOrientation()==0?1:d(size)));}
    void weighted(LinearLayout parent,View v){parent.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    void base(String name){screen=name;immersive=false;root=col();root.setBackgroundColor(BG);root.setPadding(d(18),d(10),d(18),d(12));setContentView(root);
        if(Build.VERSION.SDK_INT>=35){root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(d(18)+b.left,d(10)+b.top,d(18)+b.right,d(12)+b.bottom);return i;});root.requestApplyInsets();}
        getWindow().getDecorView().setSystemUiVisibility(0);if(Build.VERSION.SDK_INT>=30&&getWindow().getInsetsController()!=null)getWindow().getInsetsController().show(WindowInsets.Type.systemBars());getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    void toast(String t){Toast.makeText(this,t,Toast.LENGTH_LONG).show();}
    void library(){
        stopSession();saveEditor();save();base("library");current=null;
        LinearLayout bar=row();LinearLayout brand=col();TextView mark=text("POLYMORPHIC STUDIOS",10,MINT);mark.setLetterSpacing(.16f);add(brand,mark,-2);add(brand,heading("Teleprompter",30),-2);weighted(bar,brand);bar.addView(button("+ New",true,()->create("Untitled script","","")));add(root,bar,-2);
        gap(root,18);TextView subtitle=text("Your scripts",19,INK);subtitle.setTypeface(Typeface.DEFAULT_BOLD);add(root,subtitle,-2);gap(root,9);
        EditText search=field("Search scripts",query,false);search.setSingleLine(true);add(root,search,52);gap(root,12);
        LinearLayout actions=row();weighted(actions,button("Import file",false,this::chooseFile));gap(actions,8);weighted(actions,button("Import link",false,()->linkDialog("")));add(root,actions,-2);
        gap(root,18);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);list=col();scroll.addView(list);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        refill();search.addTextChangedListener(watch(()->{query=search.getText().toString();refill();}));
        TextView foot=text("Private by design  •  Scripts stored on this device",12,MUTED);foot.setGravity(Gravity.CENTER);add(root,foot,32);
    }
    void refill(){if(list==null)return;list.removeAllViews();ArrayList<Script> sorted=new ArrayList<>(scripts);sorted.sort((a,b)->a.pinned!=b.pinned?(a.pinned?-1:1):Long.compare(b.modified,a.modified));String q=query.toLowerCase(Locale.ROOT);int shown=0;boolean grid=getResources().getConfiguration().screenWidthDp>=680;LinearLayout cardRow=null;
        for(Script s:sorted){if(!s.title.toLowerCase(Locale.ROOT).contains(q)&&!s.text.toLowerCase(Locale.ROOT).contains(q))continue;shown++;
            LinearLayout card=col();card.setPadding(d(16),d(14),d(16),d(12));card.setBackground(outlined(PANEL));
            LinearLayout top=row();TextView t=heading((s.pinned?"★  ":"")+s.title,20);t.setMaxLines(2);weighted(top,t);top.addView(button("•••",false,()->scriptMenu(s)));add(card,top,-2);
            TextView meta=text(s.words()+" words   •   "+s.estimate()+" at "+s.wpm+" WPM"+(s.runs>0?"   •   "+s.runs+" takes":""),12,MINT);add(card,meta,-2);gap(card,8);
            TextView preview=text(s.text.trim().isEmpty()?"Nothing written yet":s.text.trim().replaceAll("\\s+"," "),14,MUTED);preview.setMaxLines(2);preview.setEllipsize(android.text.TextUtils.TruncateAt.END);add(card,preview,-2);gap(card,10);
            LinearLayout controls=row();weighted(controls,button("Edit",false,()->editor(s)));gap(controls,8);weighted(controls,button(s.progress>.01&&s.progress<.99?"Resume":"Prompt",true,()->reader(s,false)));add(card,controls,-2);if(grid){if((shown-1)%2==0){cardRow=row();cardRow.setGravity(Gravity.TOP);add(list,cardRow,-2);gap(list,10);}else gap(cardRow,10);weighted(cardRow,card);}else{add(list,card,-2);gap(list,10);}
        }if(grid&&shown%2==1&&cardRow!=null){gap(cardRow,10);weighted(cardRow,new View(this));}if(shown==0){TextView empty=text(query.isEmpty()?"No scripts yet. Create or import one to get started.":"No matching scripts.",16,MUTED);empty.setGravity(Gravity.CENTER);add(list,empty,120);}
    }
    EditText field(String hint,String value,boolean multi){EditText e=new EditText(this);e.setTextColor(INK);e.setHintTextColor(MUTED);e.setTextSize(16);e.setHint(hint);e.setText(value);e.setPadding(d(14),d(12),d(14),d(12));e.setBackground(outlined(PANEL));e.setSingleLine(!multi);if(multi){e.setGravity(Gravity.TOP|Gravity.START);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);e.setHorizontallyScrolling(false);}return e;}
    TextWatcher watch(Runnable r){return new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int b,int c){r.run();}public void afterTextChanged(Editable e){}};}
    void create(String title,String text,String source){Script s=new Script();s.title=title.length()>160?title.substring(0,160):title;s.text=text;s.source=source;scripts.add(s);save();editor(s);}
    void editor(Script s){
        stopSession();saveEditor();current=s;base("editor");
        LinearLayout top=row();top.addView(button("‹ Scripts",false,this::library));gap(top,8);weighted(top,heading("Script editor",24));top.addView(button("Prompt",true,()->{saveEditor();hideKeyboard();reader(s,false);}));add(root,top,-2);gap(root,15);
        titleEdit=field("Script title",s.title,false);titleEdit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(160)});add(root,titleEdit,54);gap(root,10);
        TextView metrics=text("",13,MINT);add(root,metrics,30);
        if(!s.source.isEmpty()){TextView source=text("Linked document · imported copy",12,MUTED);add(root,source,25);}
        bodyEdit=field("Write or paste your script…",s.text,true);bodyEdit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(300000)});root.addView(bodyEdit,new LinearLayout.LayoutParams(-1,0,1));gap(root,10);
        Runnable update=()->{int n=Script.words(bodyEdit.getText().toString());metrics.setText(n+" words   •   "+Script.duration(Math.round(n*60.0/s.wpm))+" estimated   •   Auto-saved");handler.removeCallbacks(autoSave);handler.postDelayed(autoSave,450);};
        bodyEdit.addTextChangedListener(watch(update));titleEdit.addTextChangedListener(watch(update));update.run();
        LinearLayout tools=row();weighted(tools,button("Settings",false,()->{saveEditor();settings(s,()->editor(s));}));gap(tools,8);weighted(tools,button("Share",false,()->{saveEditor();share(s);}));gap(tools,8);weighted(tools,button("Record",false,()->{saveEditor();hideKeyboard();startCamera(s);}));add(root,tools,-2);
        root.setFocusableInTouchMode(true);root.requestFocus();
    }
    final Runnable autoSave=()->{saveEditor();save();};
    void saveEditor(){if(!"editor".equals(screen)||current==null||titleEdit==null||bodyEdit==null)return;String t=titleEdit.getText().toString().trim(), b=bodyEdit.getText().toString();if(t.isEmpty())t="Untitled script";if(!t.equals(current.title)||!b.equals(current.text)){if(!b.equals(current.text))current.progress=0;current.title=t;current.text=b;current.modified=System.currentTimeMillis();save();}}
    void hideKeyboard(){View v=getCurrentFocus();if(v!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(v.getWindowToken(),0);}
    void scriptMenu(Script s){String[] items={s.pinned?"Unpin":"Pin to top","Duplicate","Share text","Export TXT","Re-import linked document","Delete"};new AlertDialog.Builder(this).setTitle(s.title).setItems(items,(dialog,i)->{switch(i){case 0:s.pinned=!s.pinned;save();refill();break;case 1:try{Script copy=Script.from(s.json());copy.id=UUID.randomUUID().toString();copy.title+=" (copy)";copy.progress=0;copy.runs=0;copy.modified=System.currentTimeMillis();scripts.add(copy);save();refill();}catch(Exception ignored){}break;case 2:share(s);break;case 3:export(s);break;case 4:if(s.source.isEmpty())toast("This script has no document link.");else importLink(s.source,s);break;case 5:new AlertDialog.Builder(this).setTitle("Delete script?").setMessage(s.title).setNegativeButton("Cancel",null).setPositiveButton("Delete",(a,b)->{scripts.remove(s);save();refill();}).show();}}).show();}
    void share(Script s){Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_SUBJECT,s.title);i.putExtra(Intent.EXTRA_TEXT,s.text);startActivity(Intent.createChooser(i,"Share script"));}
    Script exporting;
    void export(Script s){exporting=s;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/plain").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,s.title+".txt");startActivityForResult(i,12);}
    void chooseFile(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"text/*","application/vnd.openxmlformats-officedocument.wordprocessingml.document","application/pdf","application/octet-stream"});startActivityForResult(i,11);}
    @Override protected void onActivityResult(int r,int result,Intent data){super.onActivityResult(r,result,data);if(r==13){if(Settings.canDrawOverlays(this)&&current!=null)floating(current);else toast("Floating mode needs permission to display over other apps.");return;}if(result!=RESULT_OK||data==null)return;if(r==11&&data.getData()!=null)importFile(data.getData());if(r==12&&exporting!=null&&data.getData()!=null){try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new Exception();out.write(exporting.text.getBytes(java.nio.charset.StandardCharsets.UTF_8));toast("Script exported");}catch(Exception e){toast("Export failed");}exporting=null;}}
    void linkDialog(String initial){EditText e=field("https://…",initial,false);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);new AlertDialog.Builder(this).setTitle("Import document link").setMessage("Use a public HTTPS link to a text, Word, PDF or web document. Google Docs links must allow access.").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Import",(a,b)->importLink(e.getText().toString(),null)).show();}
    interface ImportTask{Importer.Result run()throws Exception;}
    void importFile(Uri uri){runImport(()->Importer.file(this,uri),null);}
    void importLink(String u,Script replace){runImport(()->Importer.url(this,u),replace);}
    void runImport(ImportTask task,Script replace){
        ProgressDialog dialog=ProgressDialog.show(this,"Importing document","Extracting script text…",true,false);
        io.execute(()->{try{Importer.Result r=task.run();runOnUiThread(()->{if(isFinishing())return;dialog.dismiss();if(replace==null)create(r.title,r.text,r.source);else new AlertDialog.Builder(this).setTitle("Replace script text?").setMessage("Your local edits will be replaced by the latest document.").setNegativeButton("Cancel",null).setPositiveButton("Replace",(a,b)->{replace.text=r.text;replace.progress=0;replace.modified=System.currentTimeMillis();save();editor(replace);}).show();});}catch(Exception e){runOnUiThread(()->{if(isFinishing())return;dialog.dismiss();new AlertDialog.Builder(this).setTitle("Couldn't import document").setMessage(e.getMessage()==null?"Try exporting as a text document.":e.getMessage()).setPositiveButton("OK",null).show();});}});
    }
    void slider(LinearLayout box,String label,int min,int max,int value,String unit,IntConsumer change){TextView t=text(label+"  ·  "+value+unit,14,INK);add(box,t,30);SeekBar b=new SeekBar(this);b.setMax(max-min);b.setProgress(value-min);b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar k,int p,boolean user){int n=p+min;t.setText(label+"  ·  "+n+unit);if(user)change.accept(n);}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){save();}});add(box,b,40);}
    void switcher(LinearLayout b,String label,boolean checked,Consumer<Boolean> cb){Switch sw=new Switch(this);sw.setText(label);sw.setTextColor(INK);sw.setTextSize(15);sw.setChecked(checked);sw.setOnCheckedChangeListener((v,c)->{cb.accept(c);save();});add(b,sw,50);}
    void settings(Script s,Runnable after){
        if(prompt!=null)prompt.pause();LinearLayout box=col();box.setPadding(d(18),d(8),d(18),d(8));ScrollView scroll=new ScrollView(this);scroll.addView(box);
        slider(box,"Reading pace",40,300,s.wpm," WPM",v->s.wpm=v);slider(box,"Text size",18,100,s.size," sp",v->s.size=v);slider(box,"Text width",40,100,s.width,"%",v->s.width=v);slider(box,"Line spacing",0,100,s.spacing,"%",v->s.spacing=v);slider(box,"Reading guide",20,70,s.focus,"%",v->s.focus=v);slider(box,"Countdown",0,10,s.countdown," sec",v->s.countdown=v);
        switcher(box,"Horizontal mirror",s.mirror,v->s.mirror=v);switcher(box,"Vertical flip",s.flip,v->s.flip=v);switcher(box,"Centre text",s.center,v->s.center=v);switcher(box,"Loop at end",s.loop,v->s.loop=v);switcher(box,"Voice activity pacing (rehearsal only)",s.voice,v->s.voice=v);
        TextView info=text("Voice activity pauses the scroll during silence. It does not recognise or match words.",12,MUTED);add(box,info,-2);RadioGroup colors=new RadioGroup(this);for(String name:new String[]{"White on black","Amber on black","Black on cream"}){RadioButton r=new RadioButton(this);r.setId(View.generateViewId());r.setText(name);r.setTextColor(INK);colors.addView(r);}colors.check(colors.getChildAt(s.color).getId());colors.setOnCheckedChangeListener((g,id)->{s.color=g.indexOfChild(g.findViewById(id));save();});add(box,colors,-2);
        AlertDialog a=new AlertDialog.Builder(this).setTitle("Prompt settings").setView(scroll).setPositiveButton("Done",null).create();a.setOnDismissListener(x->{save();after.run();});a.show();
    }
    void reader(Script s,boolean record){
        if(s.text.trim().isEmpty()){toast("Add some script text first.");editor(s);return;}stopSession();saveEditor();current=s;cameraMode=record;runLogged=false;runStart=0;base("reader");getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout bar=row();bar.addView(button("‹ Back",false,()->editor(s)));gap(bar,8);TextView label=heading(s.title,18);label.setMaxLines(1);label.setEllipsize(TextUtils.TruncateAt.END);weighted(bar,label);bar.addView(button("Settings",false,()->{if(recording){toast("Stop recording first");return;}settings(s,()->{if(cameraMode)reader(s,true);else reader(s,false);});}));add(root,bar,-2);readerHeader=bar;gap(root,8);readerHeaderGap=root.getChildAt(root.getChildCount()-1);
        boolean landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE; LinearLayout layout=landscape?row():col();root.addView(layout,new LinearLayout.LayoutParams(-1,0,1));
        FrameLayout stage=new FrameLayout(this);stage.setBackgroundColor(Color.BLACK);layout.addView(stage,landscape?new LinearLayout.LayoutParams(0,-1,1):new LinearLayout.LayoutParams(-1,0,1));
        if(record){SurfaceView surface=new SurfaceView(this);stage.addView(surface,new FrameLayout.LayoutParams(-1,-1));surface.getHolder().addCallback(new SurfaceHolder.Callback(){public void surfaceCreated(SurfaceHolder h){openCamera(h);}public void surfaceChanged(SurfaceHolder h,int f,int w,int ht){}public void surfaceDestroyed(SurfaceHolder h){releaseCamera();}});}
        prompt=new PromptView(this,s);prompt.transparent=record;stage.addView(prompt,new FrameLayout.LayoutParams(-1,-1));prompt.changed=this::updateReader;
        exitFull=button("Controls",false,this::toggleImmersive);FrameLayout.LayoutParams exitParams=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);exitParams.setMargins(0,d(8),d(8),0);stage.addView(exitFull,exitParams);exitFull.setVisibility(View.GONE);
        readerControls=col();if(landscape){readerControls.setPadding(d(10),0,0,0);layout.addView(readerControls,new LinearLayout.LayoutParams(d(285),-1));readerControls.setGravity(Gravity.CENTER_VERTICAL);}else layout.addView(readerControls,new LinearLayout.LayoutParams(-1,-2));
        gap(readerControls,6);LinearLayout info=row();stats=text("",12,MUTED);weighted(info,stats);pace=text(s.wpm+" WPM",13,MINT);info.addView(pace);add(readerControls,info,30);
        seek=new SeekBar(this);seek.setMax(1000);seek.setProgress((int)(s.progress*1000));seek.setContentDescription("Script progress");seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int n,boolean user){if(user&&prompt!=null){prompt.pause();prompt.seek(n/1000f);}}public void onStartTrackingTouch(SeekBar b){movingSeek=true;}public void onStopTrackingTouch(SeekBar b){movingSeek=false;}});add(readerControls,seek,36);
        LinearLayout controls=row();weighted(controls,button("− WPM",false,()->adjust(-10)));gap(controls,6);play=button("Play",true,this::toggle);weighted(controls,play);gap(controls,6);weighted(controls,button("+ WPM",false,()->adjust(10)));add(readerControls,controls,-2);gap(readerControls,6);
        LinearLayout nav=row();weighted(nav,button("Previous ¶",false,()->prompt.cue(-1)));gap(nav,6);weighted(nav,button("Restart",false,()->{prompt.pause();prompt.seek(0);prompt.elapsed=0;runLogged=false;}));gap(nav,6);weighted(nav,button("Next ¶",false,()->prompt.cue(1)));add(readerControls,nav,-2);gap(readerControls,6);
        LinearLayout extra=row();
        if(record){recordStatus=button("Start recording",true,this::toggleRecord);weighted(extra,recordStatus);}else{weighted(extra,button("Float",false,()->floating(s)));gap(extra,6);weighted(extra,button("Record",false,()->startCamera(s)));}
        gap(extra,6);weighted(extra,button("Full screen",false,this::toggleImmersive));add(readerControls,extra,-2);
        if(s.voice&&!record){if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},33);}else startVoice();}
        updateReader();
    }
    void toggleImmersive(){
        immersive=!immersive;
        readerHeader.setVisibility(immersive?View.GONE:View.VISIBLE);
        readerHeaderGap.setVisibility(immersive?View.GONE:View.VISIBLE);
        readerControls.setVisibility(immersive?View.GONE:View.VISIBLE);
        exitFull.setVisibility(immersive?View.VISIBLE:View.GONE);
        if(Build.VERSION.SDK_INT>=30){WindowInsetsController c=getWindow().getInsetsController();if(c!=null){if(immersive){c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);c.hide(WindowInsets.Type.systemBars());}else c.show(WindowInsets.Type.systemBars());}}
        else getWindow().getDecorView().setSystemUiVisibility(immersive?5894:0);
    }
    void toggle(){if(prompt!=null){prompt.toggle();updateReader();}}
    void adjust(int delta){if(current!=null&&prompt!=null){current.wpm=Script.clamp(current.wpm+delta,40,300);pace.setText(current.wpm+" WPM");save();updateReader();}}
    void updateReader(){if(prompt==null||current==null||stats==null||play==null||seek==null)return;current.progress=prompt.progress();if(!movingSeek)seek.setProgress((int)(current.progress*1000));play.setText(prompt.playing?"Pause":"Play");pace.setText(current.wpm+" WPM");stats.setText(Math.round(current.progress*100)+"%  •  "+Script.duration(prompt.elapsed/1000)+" elapsed  •  "+Script.duration(Math.round((1-current.progress)*current.words()*60.0/current.wpm))+" left"+(voice!=null?(voice.speaking?"  •  Voice":"  •  Listening"):""));
        if(prompt.finished&&!runLogged){runLogged=true;current.runs++;current.lastSeconds=prompt.elapsed/1000;save();}if(prompt.playing&&current.progress<.05f)runLogged=false;}
    void startVoice(){if(prompt==null||cameraMode)return;if(voice!=null)voice.stop();voice=new VoiceGate();if(!voice.start()){voice=null;toast("Microphone unavailable; using normal pacing.");return;}handler.removeCallbacks(voicePoll);handler.post(voicePoll);}
    final Runnable voicePoll=new Runnable(){public void run(){if(prompt!=null&&voice!=null){prompt.audible=voice.speaking;handler.postDelayed(this,80);}}};
    void stopSession(){if(prompt!=null){prompt.pause();if(current!=null)current.progress=prompt.progress();prompt=null;save();}handler.removeCallbacks(voicePoll);if(voice!=null){voice.stop();voice=null;}releaseCamera();}
    void floating(Script s){if(s.text.trim().isEmpty()){toast("Add a script first.");return;}if(!Settings.canDrawOverlays(this)){current=s;startActivityForResult(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())),13);return;}if(prompt!=null)prompt.pause();Intent i=new Intent(this,FloatingPrompt.class);try{i.putExtra("script",s.json().toString());if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);toast("Floating prompt opened. Switch to your camera or streaming app.");}catch(Exception e){toast("Could not open floating prompt");}}
    void startCamera(Script s){if(s.text.trim().isEmpty()){toast("Add some script text first.");return;}current=s;if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.CAMERA,Manifest.permission.RECORD_AUDIO},32);return;}reader(s,true);}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==32&&current!=null){if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)reader(current,true);else toast("Camera and microphone permissions are required for recording.");}if(r==33){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startVoice();else toast("Microphone denied; using normal pacing.");}}
    android.hardware.Camera.CameraInfo cameraInfo; int cameraId; SurfaceHolder cameraHolder;
    void openCamera(SurfaceHolder h){try{cameraHolder=h;int n=android.hardware.Camera.getNumberOfCameras();if(n==0)throw new Exception();cameraId=0;for(int i=0;i<n;i++){android.hardware.Camera.CameraInfo info=new android.hardware.Camera.CameraInfo();android.hardware.Camera.getCameraInfo(i,info);if(info.facing==android.hardware.Camera.CameraInfo.CAMERA_FACING_FRONT){cameraId=i;break;}}cameraInfo=new android.hardware.Camera.CameraInfo();android.hardware.Camera.getCameraInfo(cameraId,cameraInfo);camera=android.hardware.Camera.open(cameraId);camera.setDisplayOrientation(cameraOrientation());camera.setPreviewDisplay(h);camera.startPreview();}catch(Exception e){releaseCamera();toast("Camera preview unavailable.");}}
    int degrees(){int r=getWindowManager().getDefaultDisplay().getRotation();return r==Surface.ROTATION_90?90:r==Surface.ROTATION_180?180:r==Surface.ROTATION_270?270:0;}
    int cameraOrientation(){int d=degrees();return cameraInfo.facing==android.hardware.Camera.CameraInfo.CAMERA_FACING_FRONT?(360-(cameraInfo.orientation+d)%360)%360:(cameraInfo.orientation-d+360)%360;}
    void toggleRecord(){if(recording){finishRecording();return;}if(camera==null){toast("Camera unavailable");return;}try{
        java.io.File dir=new java.io.File(getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES),"Takes");if(!dir.exists()&&!dir.mkdirs())throw new Exception("Storage unavailable");recordingFile=new java.io.File(dir,"Take-"+System.currentTimeMillis()+".mp4");
        camera.unlock();recorder=new android.media.MediaRecorder();recorder.setCamera(camera);recorder.setAudioSource(android.media.MediaRecorder.AudioSource.CAMCORDER);recorder.setVideoSource(android.media.MediaRecorder.VideoSource.CAMERA);
        int quality=android.media.CamcorderProfile.hasProfile(cameraId,android.media.CamcorderProfile.QUALITY_1080P)?android.media.CamcorderProfile.QUALITY_1080P:android.media.CamcorderProfile.QUALITY_HIGH;recorder.setProfile(android.media.CamcorderProfile.get(cameraId,quality));recorder.setOrientationHint(cameraInfo.facing==android.hardware.Camera.CameraInfo.CAMERA_FACING_FRONT?(cameraInfo.orientation+degrees())%360:(cameraInfo.orientation-degrees()+360)%360);
        recorder.setOutputFile(recordingFile.getAbsolutePath());recorder.setPreviewDisplay(cameraHolder.getSurface());recorder.prepare();recorder.start();recording=true;recordStatus.setText("Stop recording");if(!prompt.playing)prompt.toggle();
        }catch(Exception e){if(recorder!=null){recorder.release();recorder=null;}if(camera!=null)try{camera.lock();}catch(Exception ignored){}if(recordingFile!=null)recordingFile.delete();toast("Recording could not start: "+e.getMessage());}}
    void finishRecording(){if(!recording)return;recording=false;boolean ok=true;try{recorder.stop();}catch(Exception e){ok=false;}try{recorder.release();}catch(Exception ignored){}recorder=null;if(camera!=null)try{camera.lock();camera.startPreview();}catch(Exception ignored){}if(recordStatus!=null)recordStatus.setText("Start recording");if(prompt!=null)prompt.pause();
        if(!ok){if(recordingFile!=null)recordingFile.delete();toast("Recording was too short or could not be saved.");return;}publishTake(recordingFile);}
    void publishTake(java.io.File file){if(file==null)return;if(Build.VERSION.SDK_INT>=29){io.execute(()->{Uri uri=null;try{ContentValues v=new ContentValues();v.put(android.provider.MediaStore.Video.Media.DISPLAY_NAME,file.getName());v.put(android.provider.MediaStore.Video.Media.MIME_TYPE,"video/mp4");v.put(android.provider.MediaStore.Video.Media.RELATIVE_PATH,"Movies/Teleprompter");v.put(android.provider.MediaStore.Video.Media.IS_PENDING,1);uri=getContentResolver().insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,v);if(uri==null)throw new Exception();try(java.io.InputStream in=new java.io.FileInputStream(file);java.io.OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new Exception();byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}v.clear();v.put(android.provider.MediaStore.Video.Media.IS_PENDING,0);getContentResolver().update(uri,v,null,null);file.delete();runOnUiThread(()->toast("Take saved to Movies/Teleprompter"));}catch(Exception e){if(uri!=null)getContentResolver().delete(uri,null,null);runOnUiThread(()->toast("Take saved in app storage: "+file.getName()));}});}else toast("Take saved in app storage: "+file.getName());}
    void releaseCamera(){if(recording)finishRecording();if(recorder!=null){try{recorder.release();}catch(Exception ignored){}recorder=null;}if(camera!=null){try{camera.stopPreview();camera.release();}catch(Exception ignored){}camera=null;}}
    @Override public boolean dispatchKeyEvent(KeyEvent e){if("reader".equals(screen)&&prompt!=null){int k=e.getKeyCode();if(k==KeyEvent.KEYCODE_SPACE||k==KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE||k==KeyEvent.KEYCODE_ENTER||k==KeyEvent.KEYCODE_DPAD_CENTER||k==KeyEvent.KEYCODE_VOLUME_UP||k==KeyEvent.KEYCODE_VOLUME_DOWN||k==KeyEvent.KEYCODE_DPAD_UP||k==KeyEvent.KEYCODE_DPAD_DOWN||k==KeyEvent.KEYCODE_DPAD_LEFT||k==KeyEvent.KEYCODE_DPAD_RIGHT||k==KeyEvent.KEYCODE_PAGE_UP||k==KeyEvent.KEYCODE_PAGE_DOWN){if(e.getAction()==KeyEvent.ACTION_DOWN){if(k==KeyEvent.KEYCODE_VOLUME_UP||k==KeyEvent.KEYCODE_DPAD_RIGHT)adjust(10);else if(k==KeyEvent.KEYCODE_VOLUME_DOWN||k==KeyEvent.KEYCODE_DPAD_LEFT)adjust(-10);else if(k==KeyEvent.KEYCODE_DPAD_UP||k==KeyEvent.KEYCODE_PAGE_UP)prompt.step(-1);else if(k==KeyEvent.KEYCODE_DPAD_DOWN||k==KeyEvent.KEYCODE_PAGE_DOWN)prompt.step(1);else if(e.getRepeatCount()==0)toggle();}return true;}}return super.dispatchKeyEvent(e);}
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);if("reader".equals(screen)&&prompt!=null&&!recording){boolean wasPlaying=prompt.playing;long elapsed=prompt.elapsed;boolean wasFull=immersive;reader(current,cameraMode);prompt.elapsed=elapsed;if(wasFull)toggleImmersive();if(wasPlaying){prompt.playing=true;prompt.countdownEnd=0;prompt.invalidate();}}else if("library".equals(screen))refill();}
    @Override protected void onPause(){super.onPause();saveEditor();if(prompt!=null)prompt.pause();if(voice!=null){voice.stop();voice=null;handler.removeCallbacks(voicePoll);}if(cameraMode)releaseCamera();save();}
    @Override protected void onResume(){super.onResume();if(prompt!=null&&current!=null&&current.voice&&!cameraMode&&voice==null&&checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)startVoice();if(cameraMode&&prompt!=null&&camera==null&&cameraHolder!=null&&cameraHolder.getSurface().isValid())openCamera(cameraHolder);}
    @Override public void onBackPressed(){if("reader".equals(screen)){editor(current);}else if("editor".equals(screen)){library();}else super.onBackPressed();}
    @Override protected void onDestroy(){stopSession();handler.removeCallbacksAndMessages(null);io.shutdown();super.onDestroy();}
}
