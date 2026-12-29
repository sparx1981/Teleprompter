package com.polymorphicstudios.teleprompter;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.widget.*;
import java.util.*;

/** Explicit, conflict-aware sync UI: no account, background upload, API key or silent overwrite. */
final class SyncController {
    static final int OPEN=71,CREATE=72;
    final MainActivity a;
    String pendingId="";boolean pendingNew;
    SyncController(MainActivity a){this.a=a;}
    void pick(Script s,boolean create){
        a.saveEditor();pendingId=s==null?"":s.id;pendingNew=s==null;
        Intent i=new Intent(create?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).setType("text/plain").addCategory(Intent.CATEGORY_OPENABLE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        if(create)i.putExtra(Intent.EXTRA_TITLE,(s==null?"Shared script":s.title.replaceAll("[/\\\\]","_"))+".txt");
        try{a.startActivityForResult(i,create?CREATE:OPEN);}catch(Exception e){a.toast("Android document picker unavailable.");}
    }
    // The provider flags are masked to exactly the two grant flags accepted by this API.
    @android.annotation.SuppressLint("WrongConstant")
    void result(int code,int result,Intent data){
        String id=pendingId;boolean newScript=pendingNew;pendingId="";pendingNew=false;if(result!=Activity.RESULT_OK||data==null||data.getData()==null)return;Uri uri=data.getData();
        Script existing=null;for(Script s:a.scripts)if(s.id.equals(id))existing=s;final Script owner=existing;if(!newScript&&owner==null){a.toast("The original script is unavailable.");return;}
        for(Script s:a.scripts)if(s!=owner&&s.syncUri.equals(uri.toString())){a.toast("This shared document is already linked to a script.");a.editor(s);return;}
        try{int flags=data.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);a.getContentResolver().takePersistableUriPermission(uri,flags);}catch(Exception e){a.toast("This provider cannot grant lasting document access. Import a copy instead.");return;}
        ProgressDialog wait=ProgressDialog.show(a,"Opening shared document","Reading the selected document…",true,false);
        a.io.execute(()->{try{String remote=DocumentSync.read(a,uri),name=Importer.name(a,uri);a.runOnUiThread(()->{if(a.isDestroyed()||a.isFinishing())return;wait.dismiss();
            if(owner==null){Script s=a.setupProfile.newScript(name.replaceFirst("(?i)\\.txt$",""),remote,"");attach(s,uri,name,remote);a.scripts.add(s);a.save();a.editor(s);return;}
            if(code==CREATE&&remote.isEmpty()&&!owner.text.isEmpty()){new AlertDialog.Builder(a).setTitle("Link new shared document?").setMessage("Create a synchronised text copy of "+owner.title+". Your script stays on this device. You can publish it in the next step.").setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,w)->{attach(owner,uri,name,remote);confirmPublish(owner,remote,()->refresh(owner));}).show();return;}
            String message="Link this script to "+name+". Only plain text will be synchronised. Settings, recordings, speaker photos and rehearsal insights stay on this device."+(owner.source.isEmpty()?"":" Your previous web link will be disconnected.")+(owner.syncUri.isEmpty()?"":" Your previous shared file will be disconnected.");
            if(DocumentSync.hash(owner.text).equals(DocumentSync.hash(remote))){new AlertDialog.Builder(a).setTitle("Link shared document?").setMessage(message).setNegativeButton("Cancel",null).setPositiveButton("Link",(d,w)->{attach(owner,uri,name,remote);refresh(owner);}).show();return;}
            new AlertDialog.Builder(a).setTitle("Choose the starting copy").setMessage(message+"\n\n"+LinkedRevision.comparison(owner.text,remote)).setNegativeButton("Cancel",null).setNeutralButton("Keep local",(d,w)->{attach(owner,uri,name,remote);owner.syncState="Local edits";refresh(owner);}).setPositiveButton("Use shared copy",(d,w)->{if(!backupAndReplace(owner,remote))return;attach(owner,uri,name,remote);refresh(owner);}).show();
        });}catch(Exception e){a.runOnUiThread(()->{if(a.isDestroyed()||a.isFinishing())return;wait.dismiss();a.toast("Could not open shared document: "+e.getMessage());});}});
    }
    void attach(Script s,Uri uri,String name,String remote){s.source="";s.remoteHash="";s.linkState="Not checked";s.checkedAt=0;s.syncUri=uri.toString();s.syncName=name;DocumentSync.accept(s,remote);s.syncBeforeRead=true;a.save();}
    void refresh(Script s){a.save();if("editor".equals(a.screen)&&a.current==s){a.screen="sync-change";a.handler.removeCallbacks(a.autoSave);a.editor(s);}else if("library".equals(a.screen))a.refill();}
    boolean backupAndReplace(Script s,String remote){
        if(DocumentSync.hash(s.text).equals(DocumentSync.hash(remote)))return true;
        try{a.scripts.add(s.revisionBackup());}catch(Exception e){a.toast("Could not create a local backup. No changes made.");return false;}
        if(a.current==s&&"editor".equals(a.screen)){a.screen="sync-change";a.handler.removeCallbacks(a.autoSave);}
        s.text=remote;s.styles="[]";s.resetPositions();s.modified=System.currentTimeMillis();if(!s.cast().contains(s.practiceRole))s.practiceRole="";a.save();
        if("sync-change".equals(a.screen))a.editor(s);return true;
    }
    void menu(Script s){
        a.saveEditor();if(s.syncUri.isEmpty()&&s.source.isEmpty()){new AlertDialog.Builder(a).setTitle("Link a shared text document").setItems(new String[]{"Link existing text file (.txt)","Create shared text file (.txt)","How synchronisation works"},(d,i)->{if(i==2)new AlertDialog.Builder(a).setTitle("How synchronisation works").setMessage("Use a shared plain-text (.txt) file on Google Drive, OneDrive or another Android document provider. Choose the same file on each device. Your provider handles cloud access; the app needs no account or API key. Only text syncs and publish always requires confirmation.").setPositiveButton("OK",(x,w)->menu(s)).show();else pick(s,i==1);}).setNegativeButton("Close",null).show();return;}
        if(s.syncUri.isEmpty()){new AlertDialog.Builder(a).setTitle("Linked web document · read only").setItems(new String[]{"Check now",s.syncBeforeRead?"Turn off checks before reading":"Check before reading automatically","Switch to shared text file (.txt)"},(d,i)->{if(i==0)a.checkLinked(s,()->refresh(s),true);else if(i==1){s.syncBeforeRead=!s.syncBeforeRead;refresh(s);}else pick(s,false);}).setNegativeButton("Close",null).show();return;}
        new AlertDialog.Builder(a).setTitle("Document sync · "+s.syncName).setItems(new String[]{"Check shared file", "Publish local edits",s.syncBeforeRead?"Turn off checks before reading":"Check before reading automatically","Change shared file","Disconnect shared file"},(d,i)->{if(i==0)check(s,()->refresh(s),true,false);else if(i==1)check(s,()->refresh(s),true,true);else if(i==2){s.syncBeforeRead=!s.syncBeforeRead;refresh(s);}else if(i==3)pick(s,false);else new AlertDialog.Builder(a).setTitle("Disconnect shared document?").setMessage("Your local copy will be retained. The shared document will not be deleted or changed.").setNegativeButton("Cancel",null).setPositiveButton("Disconnect",(x,w)->{DocumentSync.detach(s);refresh(s);}).show();}).setNegativeButton("Close",null).show();
    }
    void check(Script s,Runnable next,boolean manual,boolean publish){
        if(s.syncUri.isEmpty()){next.run();return;}a.saveEditor();Uri uri=Uri.parse(s.syncUri);String linked=s.syncUri;boolean[] cancelled={false};
        ProgressDialog wait=new ProgressDialog(a);wait.setTitle("Checking shared document");wait.setMessage("Reading the selected document provider…");wait.setCancelable(false);wait.setButton(DialogInterface.BUTTON_NEGATIVE,manual?"Cancel":"Use saved copy",(d,w)->{cancelled[0]=true;s.syncState="Not verified";a.save();if(!manual)next.run();});wait.show();
        a.io.execute(()->{try{String remote=DocumentSync.read(a,uri);a.runOnUiThread(()->{if(cancelled[0]||a.isDestroyed()||a.isFinishing())return;wait.dismiss();if(!linked.equals(s.syncUri))return;a.saveEditor();s.syncChecked=System.currentTimeMillis();
            DocumentSync.State state=DocumentSync.state(s.syncHash,s.text,remote);
            if(state==DocumentSync.State.SAME){DocumentSync.accept(s,remote);a.save();if(manual)a.toast("Local and shared copies match.");next.run();return;}
            if(state==DocumentSync.State.LOCAL_ONLY){s.syncState="Local edits";a.save();if(publish)confirmPublish(s,remote,next);else{if(manual)a.toast("Shared copy unchanged. Local edits are not published.");next.run();}return;}
            s.syncState=state==DocumentSync.State.CONFLICT?"Conflict · both copies changed":"Shared update available";a.save();
            AlertDialog.Builder dialog=new AlertDialog.Builder(a).setTitle(state==DocumentSync.State.CONFLICT?"Both copies differ":"Shared script has changed").setMessage("Your saved script will never be replaced without your approval. A local backup is made if you use the shared version.\n\n"+LinkedRevision.comparison(s.text,remote)).setNegativeButton("Cancel",null).setPositiveButton("Use shared copy",(d,w)->{if(backupAndReplace(s,remote)){DocumentSync.accept(s,remote);a.save();next.run();}});
            if(manual&&publish)dialog.setNeutralButton("Publish my copy",(d,w)->confirmPublish(s,remote,next));else dialog.setNeutralButton("Keep local copy",(d,w)->next.run());dialog.show();
        });}catch(Exception e){a.runOnUiThread(()->{if(cancelled[0]||a.isDestroyed()||a.isFinishing())return;wait.dismiss();s.syncState="Unable to verify";s.syncChecked=System.currentTimeMillis();a.save();AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle("Shared file unavailable").setMessage("Check provider access or internet connection. Your local copy is safe.\n\n"+e.getMessage()).setNegativeButton("Cancel",null);if(!manual)b.setPositiveButton("Use saved copy",(d,w)->next.run());else b.setPositiveButton("OK",(d,w)->next.run());b.show();});}});
    }
    void confirmPublish(Script s,String remote,Runnable next){
        Uri uri=Uri.parse(s.syncUri);if(!DocumentSync.writable(a,uri)){a.toast("This provider granted read-only access. Choose a writable shared document.");next.run();return;}
        String local=s.text,expected=DocumentSync.hash(remote);
        new AlertDialog.Builder(a).setTitle("Publish local script to shared document?").setMessage("This replaces the shared file's text and may affect other devices. The current shared copy will be backed up locally. Rich formatting, photos and settings are not uploaded. Your provider may sync later.\n\n"+LinkedRevision.comparison(remote,local)).setNegativeButton("Cancel",null).setPositiveButton("Publish",(d,w)->{
            // Preserve the known remote contents before attempting a provider write.
            try{Script backup=s.revisionBackup();backup.title=s.title+" (shared backup)";backup.text=remote;backup.styles="[]";backup.resetPositions();backup.rehearsalHistory="[]";a.scripts.add(backup);a.save();}catch(Exception ex){a.toast("Could not save shared backup. Nothing published.");return;}
            ProgressDialog wait=ProgressDialog.show(a,"Publishing shared document","Writing and verifying the selected file…",true,false);
            a.io.execute(()->{try{DocumentSync.writeChecked(a,uri,expected,local);a.runOnUiThread(()->{if(a.isDestroyed()||a.isFinishing())return;wait.dismiss();if(s.syncUri.equals(uri.toString()))DocumentSync.accept(s,local);a.save();a.toast("Shared file updated and verified locally. Provider handles cloud sync.");next.run();});}catch(Exception e){a.runOnUiThread(()->{if(a.isDestroyed()||a.isFinishing())return;wait.dismiss();s.syncState="Publish not verified";a.save();a.toast("Not verified: "+e.getMessage());next.run();});}});
        }).show();
    }
}
