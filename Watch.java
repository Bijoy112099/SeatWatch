package in.seatwatch.kapali;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;

public class Watch extends JobService {
 static final String URL="https://in.bookmyshow.com/cinemas/bengaluru/amb-cinemas-kapali-bengaluru/buytickets/ACKB/20261227";
 static final long END=1798374600000L;
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("watch",0);}
 static boolean enabled(Context c){return prefs(c).getBoolean("on",false)&&System.currentTimeMillis()<END;}
 static void schedule(Context c,boolean on){
   JobScheduler jobs=c.getSystemService(JobScheduler.class);
   if(on&&System.currentTimeMillis()<END){
     try{on=jobs.schedule(new JobInfo.Builder(27,new ComponentName(c,Watch.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).setPeriodic(900000).build())==1;}
     catch(Exception ex){on=false;}
   }else{jobs.cancel(27);on=false;}
   prefs(c).edit().putBoolean("on",on).apply();
 }
 static Intent link(){return new Intent(Intent.ACTION_VIEW,Uri.parse(URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);}
 static boolean allowed(Context c){
   NotificationManager n=c.getSystemService(NotificationManager.class);
   n.createNotificationChannel(new NotificationChannel("grand","Grand seat alerts",4));
   return n.areNotificationsEnabled()&&n.getNotificationChannel("grand").getImportance()>0;
 }
 static void send(Context c,String title,String msg,int id){
   PendingIntent pi=PendingIntent.getActivity(c,0,link(),PendingIntent.FLAG_IMMUTABLE);
   c.getSystemService(NotificationManager.class).notify(id,new Notification.Builder(c,"grand")
    .setSmallIcon(R.drawable.bell).setContentTitle(title).setContentText(msg).setStyle(new Notification.BigTextStyle().bigText(msg))
    .setContentIntent(pi).setAutoCancel(true).build());
 }
 static Scan current;
 Scan job;
 public boolean onStartJob(JobParameters p){
   if(!enabled(this)){schedule(this,false);return false;}
   if(current!=null)return false;
   job=new Scan(this,()->jobFinished(p,false));job.start();return true;
 }
 public boolean onStopJob(JobParameters p){if(current==job&&job!=null)job.stop();return false;}
 static class Scan {
   final Context c; final Runnable done;
   Handler h=new Handler(Looper.getMainLooper());
   WebView w; boolean started;
   Scan(Context context,Runnable callback){c=context.getApplicationContext();done=callback;}
   void start(){
     current=this;
     h.postDelayed(()->finish("Check timed out. Availability unknown."),45000);
     try{
       BufferedReader in=new BufferedReader(new InputStreamReader(c.getAssets().open("watch.js"),"UTF-8"));
       StringBuilder js=new StringBuilder();String line;
       while((line=in.readLine())!=null)js.append(line).append('\n');in.close();
       w=new WebView(c);
       w.layout(0,0,1440,2400);
       WebSettings s=w.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
       s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkImage(true);
       s.setCacheMode(WebSettings.LOAD_NO_CACHE);s.setUseWideViewPort(true);
       w.setWebViewClient(new WebViewClient(){
         public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){return req.isForMainFrame()&&!URL.equalsIgnoreCase(req.getUrl().toString());}
         public void onPageFinished(WebView v,String url){
           if(current!=Scan.this||started)return;
           started=true;
           if(!URL.equalsIgnoreCase(url)){finish("Booking page redirected. Check manually.");return;}
           h.postDelayed(()->{if(current==Scan.this){w.evaluateJavascript(js.toString(),null);poll();}},2600);
         }
         public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail d){finish("Browser stopped. Try again.");return true;}
       });
       w.loadUrl(URL);
     }catch(Exception ex){finish("Cannot start check. Check Android System WebView.");}
   }
   void poll(){
     h.postDelayed(()->{if(current==this)w.evaluateJavascript("window.swResult || null",raw->{
       if(current!=this)return;
       if(raw==null||raw.equals("null")){poll();return;}
       try{read(new JSONObject(raw));}catch(Exception e){finish("Unable to verify Grand availability.");}
     });},800);
   }
   void read(JSONObject data)throws Exception{
     if(data.has("error")){finish(data.getString("error"));return;}
     JSONArray a=data.getJSONArray("results");String msg="";
     SharedPreferences p=prefs(c);
     for(int i=0;i<a.length();i++){
       JSONObject o=a.getJSONObject(i);
       long start=o.getLong("start");
       if(start<=System.currentTimeMillis()||start>=END||start<END-21600000L)continue;
       String key=o.getString("label"),v=o.getString("value");
       if(v.equals("sold"))p.edit().remove(key).apply();
       boolean ok=v.matches("₹ *[0-9,.]+");
       msg+=key+"\n"+(ok?"Grand available · "+v:v.equals("sold")?"Grand sold out":"Grand status unknown")+"\n";
       if(ok&&enabled(c)&&allowed(c)&&!p.getBoolean(key,false)){
         send(c,"Avengers: Doomsday · Grand available","27 Dec · "+key+" · "+v+" · AMB Kapali, Infinity Vision 2D",key.hashCode());
         p.edit().putBoolean(key,true).apply();
       }
     }
     finish(msg.isEmpty()?"No matching afternoon show detected.":msg.trim());
   }
   void stop(){current=null;h.removeCallbacksAndMessages(null);if(w!=null)w.destroy();}
   void finish(String message){
     if(current!=this)return;
     stop();
     prefs(c).edit().putString("status",message).putString("time",ZonedDateTime.now(ZoneId.of("Asia/Kolkata")).format(DateTimeFormatter.ofPattern("d MMM · h:mm a 'IST'",Locale.ENGLISH))).apply();
     done.run();
   }
 }
}
