package com.polymorphicstudios.teleprompter;
import android.app.*;
import android.content.*;
import android.speech.tts.Voice;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

/** Android TTS exposes locale and quality but no standard gender metadata. Labels are user-confirmed. */
final class VoicePicker {
    static String accent(Voice v){
        switch(v.getLocale().getCountry()){
            case "GB": return "British English";case "US":return "American English";case "AU":return "Australian English";
            case "IN":return "Indian English";case "CA":return "Canadian English";case "IE":return "Irish English";case "NZ":return "New Zealand English";
            default:return v.getLocale().getDisplayName(Locale.UK);
        }
    }
    static String label(MainActivity a,String key){
        if(NeuralVoice.isNeural(key))return NeuralVoice.label(key);
        if(key.equals("auto"))return "Automatic · Studio HQ";
        if(key.equals("lower"))return "Device voice · lower pitch (not a gender)";
        if(key.equals("higher"))return "Device voice · higher pitch (not a gender)";
        String saved=a.getPreferences(0).getString("voiceLabel:"+key,"");
        return saved.isEmpty()?"Installed voice · "+key:saved;
    }
    // Keys are stable across versions; changing display order must not change saved voices.
    static ArrayList<String> orderedKeys(Collection<String> deviceKeys,boolean studio,String current){
        LinkedHashSet<String> result=new LinkedHashSet<>();
        if(studio)for(int id:NeuralVoice.IDS)result.add(NeuralVoice.PREFIX+id);
        result.add("auto");result.addAll(deviceKeys);result.add("lower");result.add("higher");
        if(current!=null&&!current.isEmpty())result.add(current);
        return new ArrayList<>(result);
    }
    static boolean studioChoice(String key){return "auto".equals(key)||NeuralVoice.isNeural(key);}
    static boolean matches(String voiceGender,String voiceAccent,String gender,String accent){
        return ("All genders".equals(gender)||gender.equalsIgnoreCase(voiceGender))&&("All accents".equals(accent)||accent.equalsIgnoreCase(voiceAccent));
    }
    static void choose(MainActivity a,String name,String current,Consumer<String> selected){new Chooser(a,name,current,selected).show();}
    private static final class Entry {
        final String key,title,gender,accent,detail;
        Entry(String k,String t,String g,String a,String d){key=k;title=t;gender=g;accent=a;detail=d;}
    }
    private static final class VoiceRow {
        RadioButton radio;TextView preview,status;
    }
    private static final class Chooser {
        final MainActivity a;final String speaker;final Consumer<String> selected;final PartnerVoice engine;
        String chosen,gender="All genders",accent="All accents",playing="";boolean studio,deviceReady,closed;
        int previewGeneration;
        AlertDialog dialog;LinearLayout panel,list,tabs,filters;TextView summary,selection,genderButton,accentButton;ScrollView scroll;
        final Map<String,VoiceRow> rows=new LinkedHashMap<>();
        final ArrayList<Entry> entries=new ArrayList<>();
        Chooser(MainActivity a,String speaker,String current,Consumer<String> selected){this.a=a;this.speaker=speaker;this.selected=selected;engine=a.partner();chosen=current;studio=studioChoice(current);}
        void show(){
            panel=a.col();panel.setPadding(a.d(14),a.d(8),a.d(14),a.d(8));
            tabs=a.compactActions()?a.col():a.row();a.add(panel,tabs,-2);a.gap(panel,8);
            summary=a.text("",13,MainActivity.MUTED);a.add(panel,summary,-2);a.gap(panel,8);
            filters=a.compactActions()?a.col():a.row();genderButton=a.button(gender,false,()->chooseFilter(true));accentButton=a.button(accent,false,()->chooseFilter(false));if(a.compactActions()){a.add(filters,genderButton,-2);a.gap(filters,8);a.add(filters,accentButton,-2);}else{a.weighted(filters,genderButton);a.gap(filters,8);a.weighted(filters,accentButton);}a.add(panel,filters,-2);a.gap(panel,8);
            scroll=new ScrollView(a);list=a.col();scroll.addView(list);panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
            selection=a.heading("Selected: "+label(a,chosen),14);a.add(panel,selection,-2);a.gap(panel,4);
            dialog=new AlertDialog.Builder(a).setTitle("Voice for "+speaker).setView(panel).setNegativeButton("Cancel",null).setPositiveButton("Use voice",null).create();
            dialog.setOnDismissListener(d->{closed=true;stopPreview();});dialog.show();
            dialog.getButton(-1).setOnClickListener(v->{if(isAvailable()){dialog.dismiss();selected.accept(chosen);}});
            if(dialog.getWindow()!=null)dialog.getWindow().setLayout(Math.min(a.getResources().getDisplayMetrics().widthPixels-a.d(16),a.d(660)),a.d(Math.min(a.windowHeight()-24,740)));
            render(true);
            engine.observeReady(()->{deviceReady=true;if(!closed){if(!studio)render(false);else updateSelection();}});
        }
        boolean isAvailable(){if(studioChoice(chosen))return true;if(!deviceReady)return false;ArrayList<String> keys=new ArrayList<>();for(Voice v:engine.voices())keys.add(v.getName());return PartnerVoice.deviceChoiceAvailable(chosen,keys);}
        void tab(boolean value){if(value==studio)return;stopPreview();studio=value;gender="All genders";accent="All accents";render(true);}
        void buildEntries(){
            entries.clear();
            if(studio){for(int i=0;i<NeuralVoice.IDS.length;i++){String[] parts=NeuralVoice.NAMES[i].split(" · ");entries.add(new Entry(NeuralVoice.PREFIX+NeuralVoice.IDS[i],parts[0],parts[1],parts[2],parts[1]+" · "+parts[2]));}entries.add(new Entry("auto","Automatic","","","Studio voice selected for this speaker"));return;}
            Map<String,Integer> counts=new HashMap<>();for(Voice v:engine.voices()){
                String acc=accent(v);int n=counts.getOrDefault(acc,0)+1;counts.put(acc,n);
                String g=a.getPreferences(0).getString("voiceGender:"+v.getName(),"Unlabelled");if(g.equals("Gender not provided"))g="Unlabelled";
                String title=acc+" · Voice "+n;a.getPreferences(0).edit().putString("voiceLabel:"+v.getName(),title+" · "+g).apply();entries.add(new Entry(v.getName(),title,g,acc,g+" · Offline"));
            }
            if(!entries.isEmpty()){entries.add(new Entry("lower","Lower pitch","","","Automatic device voice · not a gender"));entries.add(new Entry("higher","Higher pitch","","","Automatic device voice · not a gender"));}
        }
        void chooseFilter(boolean byGender){
            LinkedHashSet<String> values=new LinkedHashSet<>();values.add(byGender?"All genders":"All accents");for(Entry e:entries){String value=byGender?e.gender:e.accent;if(!value.isEmpty())values.add(value);}
            String[] options=values.toArray(new String[0]);new AlertDialog.Builder(a).setTitle(byGender?"Filter by gender":"Filter by accent").setSingleChoiceItems(options,Arrays.asList(options).indexOf(byGender?gender:accent),(d,i)->{d.dismiss();if(byGender)gender=options[i];else accent=options[i];stopPreview();render(false);}).setNegativeButton("Cancel",null).show();
        }
        void render(boolean resetScroll){
            int y=resetScroll?0:scroll.getScrollY();tabs.removeAllViews();
            TextView studioTab=a.action("Studio voices",studio,false,()->tab(true)),deviceTab=a.action("Device voices",!studio,false,()->tab(false));studioTab.setSelected(studio);deviceTab.setSelected(!studio);studioTab.setContentDescription("Studio voices"+(studio?", selected":""));deviceTab.setContentDescription("Device voices"+(!studio?", selected":""));if(a.compactActions()){a.add(tabs,studioTab,-2);a.gap(tabs,8);a.add(tabs,deviceTab,-2);}else{a.weighted(tabs,studioTab);a.gap(tabs,8);a.weighted(tabs,deviceTab);}
            summary.setText(studio?"Recommended · Natural Studio HQ voices included with the app. Work offline.":"Additional offline English voices installed on your Android device. Quality and accents vary by device.");
            genderButton.setText(gender+" ▾");accentButton.setText(accent+" ▾");
            buildEntries();list.removeAllViews();rows.clear();
            if(!studio){
                if(!deviceReady)a.add(list,a.text("Checking installed voices…",14,MainActivity.MUTED),-2);
                else if(entries.isEmpty())a.add(list,a.text("No offline English device voices found. Install an offline English voice, then return and refresh the list.",14,MainActivity.MUTED),-2);
                a.actionRow(list,a.button("Install more voices",false,()->{stopPreview();try{a.startActivity(new Intent("com.android.settings.TTS_SETTINGS"));}catch(Exception e){a.startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}}),a.button("Refresh voices",false,()->{stopPreview();render(false);}));
                if(deviceReady&&!studioChoice(chosen)&&!isAvailable())a.add(list,a.text("Your assigned voice is unavailable. Pick a replacement or switch to Studio voices.",14,MainActivity.MUTED),-2);
            }
            int count=0;for(Entry e:entries)if(matches(e.gender,e.accent,gender,accent)){row(e);count++;}
            if(count==0&&!entries.isEmpty())a.add(list,a.text("No voices match these filters. Change gender or accent to see more.",14,MainActivity.MUTED),-2);
            if(!studio&&!entries.isEmpty()){
                a.add(list,a.quietButton("Label selected device voice",()->{String key=chosen;if(studioChoice(key)||PartnerVoice.automaticDeviceChoice(key)||!isAvailable()){a.toast("Select an installed named voice first.");return;}String[] genders={"Unlabelled","Female","Male","Other / neutral"};new AlertDialog.Builder(a).setTitle("Confirm label by listening").setItems(genders,(d,w)->{a.getPreferences(0).edit().putString("voiceGender:"+key,genders[w]).apply();render(false);}).show();}),-2);
            }
            updateSelection();scroll.post(()->scroll.scrollTo(0,y));
        }
        void updateSelection(){for(Map.Entry<String,VoiceRow> r:rows.entrySet())r.getValue().radio.setChecked(r.getKey().equals(chosen));selection.setText("Selected: "+label(a,chosen)+(isAvailable()?"":" · unavailable"));dialog.getButton(-1).setEnabled(isAvailable());}
        void row(Entry e){
            LinearLayout card=a.col();card.setPadding(a.d(8),a.d(6),a.d(8),a.d(6));card.setBackground(a.controlBackground(false,false));LinearLayout r=a.row();
            VoiceRow v=new VoiceRow();v.radio=new RadioButton(a);v.radio.setText(e.title+"\n"+e.detail);v.radio.setTextColor(MainActivity.INK);v.radio.setMinHeight(a.d(52));v.radio.setOnClickListener(w->{chosen=e.key;updateSelection();});a.weighted(r,v.radio);a.gap(r,6);
            v.preview=a.button("Preview",false,()->preview(e));v.preview.setContentDescription("Preview "+e.title);r.addView(v.preview);a.add(card,r,-2);
            v.status=a.text("",12,MainActivity.MUTED);v.status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);v.status.setVisibility(android.view.View.GONE);a.add(card,v.status,-2);a.add(list,card,-2);a.gap(list,6);rows.put(e.key,v);
        }
        void status(String key,String text,boolean active){VoiceRow row=rows.get(key);if(row==null)return;row.status.setText(text);row.status.setVisibility(text.isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);row.preview.setText(active?"Stop":"Preview");row.preview.setContentDescription((active?"Stop preview of ":"Preview ")+row.radio.getText());}
        void stopPreview(){previewGeneration++;String previous=playing;playing="";engine.stop();if(!previous.isEmpty())status(previous,"Preview stopped",false);}
        void preview(Entry e){
            if(e.key.equals(playing)){stopPreview();return;}stopPreview();playing=e.key;int token=previewGeneration;status(e.key,"Preparing preview…",true);
            engine.preview(e.key,speaker,()->{if(!closed&&token==previewGeneration)status(e.key,"Playing preview",true);},()->{if(!closed&&token==previewGeneration){playing="";status(e.key,"Preview complete",false);}},message->{if(!closed&&token==previewGeneration){playing="";status(e.key,message,false);}});
        }
    }
}
