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
        if(key.equals("auto"))return "Automatic · offline";
        if(key.equals("lower"))return "Lower pitch (not a gender)";
        if(key.equals("higher"))return "Higher pitch (not a gender)";
        String saved=a.getPreferences(0).getString("voiceLabel:"+key,"");
        return saved.isEmpty()?"Installed voice · "+key:saved;
    }
    static void choose(MainActivity a,String name,String current,Consumer<String> selected){
        PartnerVoice engine=a.partner();engine.whenReady(()->{
            if(a.isFinishing())return;List<Voice> voices=engine.voices();
            if(voices.isEmpty()){new AlertDialog.Builder(a).setTitle("No offline English voices installed").setMessage("Download an English voice in Android text-to-speech settings, then return. Network voices are never used.").setNegativeButton("Cancel",null).setPositiveButton("Open settings",(d,w)->{try{a.startActivity(new Intent("com.android.settings.TTS_SETTINGS"));}catch(Exception e){a.startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}}).show();return;}
            ArrayList<String> keys=new ArrayList<>(), labels=new ArrayList<>();keys.add("auto");labels.add("Automatic · best available offline voices");
            Map<String,Integer> counts=new HashMap<>();
            for(Voice v:voices){
                String accent=accent(v);int n=counts.getOrDefault(accent,0)+1;counts.put(accent,n);
                String gender=a.getPreferences(0).getString("voiceGender:"+v.getName(),"Unlabelled");
                String display=accent+" · "+gender+" · Voice "+n;
                a.getPreferences(0).edit().putString("voiceLabel:"+v.getName(),display).apply();
                keys.add(v.getName());labels.add(display+"\n"+(v.getQuality()>=Voice.QUALITY_HIGH?"High quality":"Standard quality")+" · Offline");
            }
            // Preserve previously chosen pitch profiles without pretending they are genders.
            keys.add("lower");labels.add("Lower pitch · automatic");keys.add("higher");labels.add("Higher pitch · automatic");
            int[] index={Math.max(0,keys.indexOf(current))};
            LinearLayout box=a.col();box.setPadding(a.d(18),a.d(10),a.d(18),a.d(10));
            a.add(box,a.text("Preview a voice, then optionally label how it sounds. Accents and quality come from installed voice packs.",13,MainActivity.MUTED),-2);
            Spinner picker=new Spinner(a);picker.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,labels));picker.setSelection(index[0]);a.add(box,picker,64);
            Spinner gender=new Spinner(a);String[] genders={"Unlabelled","Female","Male","Other / neutral"};gender.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,genders));a.add(box,a.text("Voice label (confirm by listening)",13,MainActivity.MUTED),-2);a.add(box,gender,48);
            picker.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,android.view.View v,int pos,long id){index[0]=pos;String key=keys.get(pos);boolean real=pos>0&&pos<=voices.size();gender.setEnabled(real);gender.setSelection(Math.max(0,Arrays.asList(genders).indexOf(a.getPreferences(0).getString("voiceGender:"+key,"Unlabelled"))));}});
            a.add(box,a.button("▶ Preview voice",false,()->engine.speak("Hello. I'm your rehearsal partner. Let's take it from the top, at a natural speaking pace.",keys.get(index[0]),name,()->{})),-2);
            AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Voice for "+name).setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{
                String key=keys.get(index[0]);if(index[0]>0&&index[0]<=voices.size()){
                    String old=a.getPreferences(0).getString("voiceLabel:"+key,"");
                    String g=genders[gender.getSelectedItemPosition()];
                    String l=old.replaceFirst(" · (Unlabelled|Female|Male|Other / neutral) · "," · "+g+" · ");
                    a.getPreferences(0).edit().putString("voiceGender:"+key,g).putString("voiceLabel:"+key,l).apply();
                }selected.accept(key);
            }).create();
            dialog.setOnDismissListener(d->engine.stop());dialog.show();
        });
    }
}
