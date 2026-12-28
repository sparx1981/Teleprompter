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
    static void choose(MainActivity a,String name,String current,Consumer<String> selected){
        PartnerVoice engine=a.partner();String[] chosen={current};int[] filter={0};boolean[] device={false};String[] playing={""};
        LinearLayout panel=a.col();panel.setPadding(a.d(14),a.d(8),a.d(14),a.d(8));
        a.add(panel,a.text("Studio HQ · included and offline",13,MainActivity.MINT),-2);
        LinearLayout filters=a.row();String[] labels={"All","Female","Male","British","American"};
        HorizontalScrollView filterScroll=new HorizontalScrollView(a);filterScroll.setHorizontalScrollBarEnabled(false);filterScroll.addView(filters);a.add(panel,filterScroll,-2);
        ScrollView scroll=new ScrollView(a);LinearLayout list=a.col();scroll.addView(list);panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));TextView status=a.text("Select or preview a voice.",13,MainActivity.MUTED);status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);a.add(panel,status,-2);
        TextView selection=a.heading("Selected: "+label(a,current),14);a.add(panel,selection,-2);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Voice for "+name).setView(panel).setNegativeButton("Cancel",null).setPositiveButton("Use voice",(d,w)->selected.accept(chosen[0])).create();
        Runnable[] render={null};render[0]=()->{
            filters.removeAllViews();for(int i=0;i<labels.length;i++){int n=i;if(i>0)a.gap(filters,5);TextView f=a.action(labels[i],filter[0]==i,filter[0]!=i,()->{filter[0]=n;render[0].run();});f.setSelected(filter[0]==i);filters.addView(f);}
            list.removeAllViews();
            ArrayList<String> keys=new ArrayList<>(),titles=new ArrayList<>(),details=new ArrayList<>();for(int i=0;i<NeuralVoice.IDS.length;i++){String display=NeuralVoice.NAMES[i];if(filter[0]>0&&!display.contains(" · "+labels[filter[0]]))continue;String[] parts=display.split(" · ",2);keys.add(NeuralVoice.PREFIX+NeuralVoice.IDS[i]);titles.add(parts[0]);details.add(parts.length>1?parts[1]:"Studio HQ");}
            if(filter[0]==0){keys.add("auto");titles.add("Automatic");details.add("Studio voice selected for this speaker");}
            for(int i=0;i<keys.size();i++)voiceRow(a,list,engine,name,keys.get(i),titles.get(i),details.get(i),chosen,playing,selection,status,render[0]);
            a.add(list,a.quietButton(device[0]?"Hide installed device voices":"Other installed device voices",()->{device[0]=!device[0];render[0].run();}),-2);
            if(device[0]){List<Voice> voices=engine.voices();if(voices.isEmpty())a.add(list,a.text("No installed English offline device voices found yet.",13,MainActivity.MUTED),-2);
                Map<String,Integer> counts=new HashMap<>();for(Voice v:voices){String acc=accent(v);int n=counts.getOrDefault(acc,0)+1;counts.put(acc,n);String gender=a.getPreferences(0).getString("voiceGender:"+v.getName(),"Gender not provided");String title=acc+" · Voice "+n;a.getPreferences(0).edit().putString("voiceLabel:"+v.getName(),title+" · "+gender).apply();voiceRow(a,list,engine,name,v.getName(),title,gender+" · Offline",chosen,playing,selection,status,render[0]);}
                voiceRow(a,list,engine,name,"lower","Lower pitch","Device voice · not a gender",chosen,playing,selection,status,render[0]);voiceRow(a,list,engine,name,"higher","Higher pitch","Device voice · not a gender",chosen,playing,selection,status,render[0]);
                if(!NeuralVoice.isNeural(chosen[0])&&!Arrays.asList("auto","lower","higher").contains(chosen[0])){a.add(list,a.quietButton("Label selected device voice",()->{String key=chosen[0];String[] genders={"Unlabelled","Female","Male","Other / neutral"};new AlertDialog.Builder(a).setTitle("Confirm label by listening").setItems(genders,(d,w)->{a.getPreferences(0).edit().putString("voiceGender:"+key,genders[w]).putString("voiceLabel:"+key,"Device voice · "+genders[w]).apply();selection.setText("Selected: "+label(a,key));render[0].run();}).show();}),-2);}
            }
        };
        render[0].run();dialog.setOnDismissListener(d->engine.stop());dialog.show();if(dialog.getWindow()!=null)dialog.getWindow().setLayout(Math.min(a.getResources().getDisplayMetrics().widthPixels-a.d(16),a.d(660)),a.d(Math.min(a.windowHeight()-36,720)));engine.whenReady(()->{if(dialog.isShowing()&&device[0])render[0].run();});
    }
    static void voiceRow(MainActivity a,LinearLayout list,PartnerVoice engine,String speaker,String key,String title,String detail,String[] chosen,String[] playing,TextView selection,TextView status,Runnable render){
        LinearLayout r=a.row();r.setPadding(a.d(8),a.d(6),a.d(8),a.d(6));r.setBackground(a.controlBackground(false,false));
        RadioButton option=new RadioButton(a);option.setText(title+"\n"+detail);option.setTextColor(MainActivity.INK);option.setMinHeight(a.d(52));option.setChecked(key.equals(chosen[0]));option.setOnClickListener(v->{chosen[0]=key;selection.setText("Selected: "+(NeuralVoice.isNeural(key)?NeuralVoice.label(key):title));render.run();});a.weighted(r,option);a.gap(r,6);
        TextView preview=a.button(key.equals(playing[0])?"Stop":"Preview",false,()->{if(key.equals(playing[0])){engine.stop();playing[0]="";status.setText("Preview stopped");render.run();return;}playing[0]=key;status.setText("Playing "+title+" sample…");render.run();engine.preview(key,speaker,()->{if(key.equals(playing[0])){playing[0]="";status.setText("Preview complete");render.run();}},message->{if(key.equals(playing[0])){playing[0]="";status.setText(message);render.run();}});});preview.setContentDescription("Preview "+title);r.addView(preview);a.add(list,r,-2);a.gap(list,6);
    }
}
