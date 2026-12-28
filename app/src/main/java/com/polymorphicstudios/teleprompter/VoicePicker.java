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
        PartnerVoice engine=a.partner();boolean[] opened={false};Runnable open=()->{
            if(opened[0])return;opened[0]=true;
            if(a.isFinishing())return;List<Voice> voices=engine.voices();
            LinkedHashMap<String,String> deviceLabels=new LinkedHashMap<>();
            Map<String,Integer> counts=new HashMap<>();
            for(Voice v:voices){
                String accent=accent(v);int n=counts.getOrDefault(accent,0)+1;counts.put(accent,n);
                String gender=a.getPreferences(0).getString("voiceGender:"+v.getName(),"Unlabelled");
                String display=accent+" · "+gender+" · Voice "+n;
                a.getPreferences(0).edit().putString("voiceLabel:"+v.getName(),display).apply();
                deviceLabels.put(v.getName(),"Device · "+display+"\n"+(v.getQuality()>=Voice.QUALITY_HIGH?"High quality":"Standard quality")+" · Offline");
            }
            ArrayList<String> keys=orderedKeys(deviceLabels.keySet(),engine.neural.available(),current),labels=new ArrayList<>();
            for(String key:keys){
                if(NeuralVoice.isNeural(key))labels.add(NeuralVoice.label(key));
                else if(key.equals("auto"))labels.add("Automatic · Studio HQ preferred");
                else if(key.equals("lower"))labels.add("Device voice · lower pitch");
                else if(key.equals("higher"))labels.add("Device voice · higher pitch");
                else labels.add(deviceLabels.getOrDefault(key,"Previously selected · device voice unavailable"));
            }
            int[] index={keys.contains(current)?keys.indexOf(current):keys.indexOf("auto")};
            LinearLayout box=a.col();box.setPadding(a.d(18),a.d(10),a.d(18),a.d(10));
            a.add(box,a.text("Studio HQ voices are recommended and work offline. Device voices are also available if installed.",13,MainActivity.MUTED),-2);
            ScrollView scroll=new ScrollView(a);RadioGroup picker=new RadioGroup(a);for(int i=0;i<labels.size();i++){if(i==0||keys.get(i).equals("auto")){TextView group=a.heading(i==0&&NeuralVoice.isNeural(keys.get(i))?"Studio HQ":"Other offline voices",15);picker.addView(group);}RadioButton item=new RadioButton(a);item.setId(1000+i);item.setText(labels.get(i));item.setTextColor(MainActivity.INK);item.setMinHeight(a.d(48));picker.addView(item);}picker.check(1000+index[0]);scroll.addView(picker);a.add(box,scroll,Math.min(320,Math.max(112,a.windowHeight()/3)));
            Spinner gender=new Spinner(a);String[] genders={"Unlabelled","Female","Male","Other / neutral"};gender.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,genders));TextView genderLabel=a.text("Device voice label (confirm by listening)",13,MainActivity.MUTED);a.add(box,genderLabel,-2);a.add(box,gender,48);

            TextView previewStatus=a.text("Ready to preview",13,MainActivity.MUTED);
            TextView[] previewButton={null};boolean[] playing={false};
            Runnable reset=()->{playing[0]=false;previewButton[0].setText("▶ Preview voice");previewStatus.setText("Ready to preview");};
            previewButton[0]=a.button("▶ Preview voice",false,()->{
                if(playing[0]){engine.stop();reset.run();return;}
                playing[0]=true;previewButton[0].setText("■ Stop preview");previewStatus.setText("Playing sample · check media volume");
                engine.preview(keys.get(index[0]),name,reset,message->{reset.run();previewStatus.setText(message);});
            });a.add(box,previewButton[0],-2);a.add(box,previewStatus,-2);
            Runnable updateGender=()->{String key=keys.get(index[0]);boolean real=deviceLabels.containsKey(key);gender.setVisibility(real?android.view.View.VISIBLE:android.view.View.GONE);genderLabel.setVisibility(real?android.view.View.VISIBLE:android.view.View.GONE);gender.setSelection(Math.max(0,Arrays.asList(genders).indexOf(a.getPreferences(0).getString("voiceGender:"+key,"Unlabelled"))));};
            picker.setOnCheckedChangeListener((group,id)->{int pos=id-1000;if(pos<0||pos>=keys.size())return;if(index[0]!=pos){engine.stop();reset.run();}index[0]=pos;updateGender.run();});updateGender.run();
            AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Voice for "+name).setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{
                String key=keys.get(index[0]);if(deviceLabels.containsKey(key)){
                    String old=a.getPreferences(0).getString("voiceLabel:"+key,"");
                    String g=genders[gender.getSelectedItemPosition()];
                    String l=old.replaceFirst(" · (Unlabelled|Female|Male|Other / neutral) · "," · "+g+" · ");
                    a.getPreferences(0).edit().putString("voiceGender:"+key,g).putString("voiceLabel:"+key,l).apply();
                }selected.accept(key);
            }).create();
            dialog.setOnDismissListener(d->engine.stop());dialog.show();
        };engine.whenReady(open);new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(open,800);
    }
}
