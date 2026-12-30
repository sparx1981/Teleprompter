package com.polymorphicstudios.teleprompter;

import android.app.AlertDialog;
import android.widget.*;
import android.view.View;
import java.util.*;

/** Application-wide appearance and future-script preferences, independent of existing scripts. */
final class GlobalSettings {
    static void persist(MainActivity a){try{a.getPreferences(0).edit().putString("setupProfile",a.setupProfile.json().toString()).apply();}catch(Exception e){a.toast("Could not save preferences");}}
    static void show(MainActivity a){
        LinearLayout body=a.pageBody("global","Settings","Application preferences and defaults for future scripts",a::library);a.current=null;
        a.sectionHeading(body,"Application appearance");
        a.radioOptions(body,AppPalette.MODES,a.themePreference,a::changeTheme);
        a.add(body,a.text("Reading colours are set separately for each script.",13,MainActivity.MUTED),-2);
        a.switcher(body,"Show presentation readiness check",a.getPreferences(0).getBoolean("presentationCheck",true),v->a.getPreferences(0).edit().putBoolean("presentationCheck",v).apply());
        a.sectionHeading(body,"Default script settings");
        a.option(body,"Pacing","Reading mode, speed and countdown",()->defaults(a,0));
        a.option(body,"Reading appearance","Text size, layout, theme and reading guide",()->defaults(a,1));
        a.option(body,"Display & hardware","Mirroring and reader controls",()->defaults(a,3));
        a.option(body,"Speaker preferences","Default cast and rehearsal voices",()->speakers(a));
        a.option(body,"Reading presets","Save, apply or delete reusable reading configurations",()->defaults(a,4));
        a.sectionHeading(body,"Help & setup");
        a.option(body,"Setup walkthrough","Review all defaults and run a quick test",()->a.startSetup(false));
        a.option(body,"Privacy policy","Read our privacy policy online",()->openExternal(a,android.content.Intent.ACTION_VIEW,"https://sites.google.com/view/polymorphic-teleprompter/home"));
        a.option(body,"Contact support","craigtrickett@gmail.com",()->openExternal(a,android.content.Intent.ACTION_SENDTO,"mailto:craigtrickett@gmail.com"));
        a.option(body,"Help & about","Pacing, speaker voices, document imports and privacy",()->new AlertDialog.Builder(a).setTitle("Teleprompter Pro help").setItems(new String[]{"Pacing and microphone","Speaker roles and voices","Import and document sync","Privacy and about"},(d,i)->{
            String[] messages={"Tap the pace control in the reader to change modes. Voice follow uses offline English recognition; Pause during silence detects speech at a fixed speed. Fixed speed needs no microphone. Changing modes pauses playback until you press Play.","Present shows all lines without app voices. Rehearse lets the app read assigned partner lines. Studio voices are included; Device voices are additional offline English voices installed on Android. Set assignments in each script’s Speakers settings.","Import a file, paste text, import a public link or link a shared plain-text document. Public links can be checked for new revisions but are not silently overwritten. Shared documents require access to their provider. Review changes before using the updated script.","Teleprompter Pro · Polymorphic Studios · Version "+version(a)+"\nScripts, Studio voices and recognition are local. Linked documents require provider access for checks or publishing. Defaults apply only to new and imported scripts."};
            new AlertDialog.Builder(a).setTitle(new String[]{"Pacing and microphone","Speaker roles and voices","Import and document sync","Privacy and about"}[i]).setMessage(messages[i]).setPositiveButton("Close",null).show();
        }).setNegativeButton("Close",null).show());
    }
    static String version(MainActivity a){try{return a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;}catch(android.content.pm.PackageManager.NameNotFoundException e){return "Unknown";}}
    static void openExternal(MainActivity a,String action,String uri){try{a.startActivity(new android.content.Intent(action,android.net.Uri.parse(uri)));}catch(android.content.ActivityNotFoundException e){new AlertDialog.Builder(a).setTitle("Open manually").setMessage(uri).setPositiveButton("Close",null).show();}}
    static void defaults(MainActivity a,int page){
        Script draft=a.setupProfile.newScript("Default script settings",a.setupProfile.quickSample(),"");
        a.current=null;a.screen="settings";a.settingsScreen=new SettingsScreen(a,draft,()->show(a),"Future scripts");
        a.settingsScreen.page=page;a.settingsScreen.show();
    }
    static void speakers(MainActivity a){
        SetupProfile p=a.setupProfile;LinearLayout body=a.pageBody("speakerPrefs","Speaker preferences","Defaults for new scripts only",()->show(a));
        a.radioOptions(body,new String[]{"Solo speaker","Multiple speakers"},p.multi?1:0,i->{p.multi=i==1;persist(a);speakers(a);});
        if(!p.multi){a.add(body,a.text("New scripts start without a cast. You can add speakers to any script later.",14,MainActivity.MUTED),-2);return;}
        a.sectionHeading(body,"Default cast");
        LinearLayout count=a.row();count.addView(a.button("−",false,()->{p.resize(p.names.size()-1);persist(a);speakers(a);}));a.weighted(count,a.heading(p.names.size()+" speakers",16));count.addView(a.button("+",false,()->{p.resize(p.names.size()+1);persist(a);speakers(a);}));a.add(body,count,-2);
        for(int i=0;i<p.names.size();i++){int n=i;String name=p.name(i);
            a.option(body,name,VoicePicker.label(a,p.voices.get(i)),()->{
                String[] options={"Rename speaker","Choose Studio or device voice","Preview voice"};
                new AlertDialog.Builder(a).setTitle(name).setItems(options,(d,j)->{if(j==0)rename(a,n);else if(j==1)VoicePicker.choose(a,name,p.voices.get(n),key->{p.voices.set(n,key);persist(a);speakers(a);});else a.partner().preview(p.voices.get(n),name,()->a.toast("Preview complete"),a::toast);}).setNegativeButton("Cancel",null).show();
            });
        }
        a.sectionHeading(body,"How will you rehearse?");
        int mode=p.spokenMode==SpokenParts.LEGACY?(p.playback==1?SpokenParts.SPECIFIC:SpokenParts.NONE):p.spokenMode;
        int scenario=mode>0?2:p.role>=0?1:0;
        a.radioOptions(body,new String[]{"Everyone reads their own lines","Practise my lines only","Practise with Studio voices"},scenario,i->{if(i==2){if(p.spokenMode<=0){p.spokenMode=SpokenParts.SPECIFIC;if(p.role>=0)p.spokenExclusions=SpokenParts.set("[]",p.name(p.role),false);}}else{p.spokenMode=SpokenParts.NONE;p.role=i==0?-1:Math.max(0,p.role);}persist(a);speakers(a);});
        if(scenario==2){a.sectionHeading(body,"Advanced speaker assignments");a.radioOptions(body,new String[]{"All named lines","Specific speakers"},mode==SpokenParts.ALL?0:1,i->{p.spokenMode=i==0?SpokenParts.ALL:SpokenParts.SPECIFIC;persist(a);speakers(a);});if(mode==SpokenParts.SPECIFIC)for(String name:p.names)a.switcher(body,"Read "+name+" aloud",SpokenParts.speaks(mode,p.spokenExclusions,name),v->{p.spokenExclusions=SpokenParts.set(p.spokenExclusions,name,v);persist(a);});}
        if(scenario==1){a.sectionHeading(body,"I am");a.radioOptions(body,p.names.toArray(new String[0]),Math.max(0,p.role),i->{p.role=i;persist(a);speakers(a);});a.switcher(body,"Show other speakers as context cues",p.playback!=2,v->{p.playback=v?0:2;persist(a);});}
        a.add(body,a.text("The speaking assignments apply to rehearsal. Live presentation always shows all lines.",13,MainActivity.MUTED),-2);
    }
    static void rename(MainActivity a,int index){SetupProfile p=a.setupProfile;String old=p.name(index);EditText field=a.field("Speaker name",old,false);AlertDialog dlg=new AlertDialog.Builder(a).setTitle("Rename default speaker").setView(field).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();dlg.setOnShowListener(v->dlg.getButton(-1).setOnClickListener(w->{String name=field.getText().toString().trim();p.names.set(index,name);String error=p.validateNames();if(!error.isEmpty()){p.names.set(index,old);field.setError(error);return;}if(p.spokenMode==SpokenParts.SPECIFIC){boolean read=SpokenParts.speaks(p.spokenMode,p.spokenExclusions,old);p.spokenExclusions=SpokenParts.set(p.spokenExclusions,old,true);p.spokenExclusions=SpokenParts.set(p.spokenExclusions,name,read);}persist(a);dlg.dismiss();speakers(a);}));dlg.show();}
}
