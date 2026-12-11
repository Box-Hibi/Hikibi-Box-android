package com.hikibi.box;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.widget.Toast;
public class UpdateInstallReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){
 int status=i.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
 if(status==PackageInstaller.STATUS_PENDING_USER_ACTION){
 Intent confirm=i.getParcelableExtra(Intent.EXTRA_INTENT);
 if(confirm!=null){confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);try{c.startActivity(confirm);}catch(Exception e){Toast.makeText(c,"Abre HiKibi Box para confirmar la instalación.",Toast.LENGTH_LONG).show();}}
 }else if(status!=PackageInstaller.STATUS_SUCCESS){Toast.makeText(c,"Instalación cancelada o no completada.",Toast.LENGTH_LONG).show();}
 }
}
