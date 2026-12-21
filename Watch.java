package in.seatwatch.city;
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
 static final ZoneId IST=ZoneId.of("Asia/Kolkata");
 static final String BASE="https://in.bookmyshow.com";
 static String clock(int m){return LocalTime.of(m/60,m%60).format(DateTimeFormatter.ofPattern("h:mm a",Locale.US));}
 static JSONObject get(String s){try{return new JSONObject(s);}catch(Exception e){return new JSONObject();}}
 static JSONObject put(JSONObject o,String k,Object v){try{o.put(k,v);}catch(Exception e){throw new IllegalArgumentException(e);}return o;}
 static List<String> ids(Context c){
   List<String> a=new ArrayList<>();
   for(String k:prefs(c).getAll().keySet())if(k.startsWith("watch-"))a.add(k);
   Collections.sort(a,Collections.reverseOrder());return a;
 }
 static JSONObject item(Context c,String id){return get(prefs(c).getString(id,"{}"));}
 static boolean live(JSONObject q){return !q.optBoolean("paused")&&q.optLong("start")>System.currentTimeMillis();}
 static boolean active(Context c){for(String id:ids(c))if(live(item(c,id)))return true;return false;}
  static SharedPreferences prefs(Context c){return c.getSharedPreferences("watch",0);}
 static void schedule(Context c,boolean on){
   JobScheduler jobs=c.getSystemService(JobScheduler.class);
   if(on){
     try{on=jobs.schedule(new JobInfo.Builder(27,new ComponentName(c,Watch.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).setPeriodic(900000).build())==1;}
     catch(Exception ex){on=false;}
   }else{jobs.cancel(27);on=false;}
   prefs(c).edit().putBoolean("on",on).apply();
 }
 static Intent link(String path){return new Intent(Intent.ACTION_VIEW,Uri.parse(BASE+path)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);}
 static boolean allowed(Context c){
   NotificationManager n=c.getSystemService(NotificationManager.class);
   n.createNotificationChannel(new NotificationChannel("grand","Seat availability",4));
   return n.areNotificationsEnabled()&&n.getNotificationChannel("grand").getImportance()>0;
 }
 static void send(Context c,String title,String msg,int id,String path){
   PendingIntent pi=PendingIntent.getActivity(c,id,link(path),PendingIntent.FLAG_IMMUTABLE);
   c.getSystemService(NotificationManager.class).notify(id,new Notification.Builder(c,"grand")
    .setSmallIcon(R.drawable.bell).setContentTitle(title).setContentText(msg).setStyle(new Notification.BigTextStyle().bigText(msg))
    .setContentIntent(pi).setAutoCancel(true).build());
 }
 interface Callback {void answer(JSONObject result);}
 static Scan current;
 static ArrayDeque<Scan> queue=new ArrayDeque<>();
 static boolean running;
 static void check(Context c,JSONObject q,Callback cb){
   queue.addFirst(new Scan(c,q,cb));pump();
 }
 static void pump(){if(current==null&&!queue.isEmpty())queue.remove().start();}
 static void batch(Context context,Runnable done){
   Context c=context.getApplicationContext();
   if(running){done.run();return;}
   running=true;
   Iterator<String> it=ids(c).iterator();
   new Runnable(){public void run(){
     while(it.hasNext()){
       String id=it.next();JSONObject q=item(c,id);
       if(!live(q))continue;
       queue.addLast(new Scan(c,q,data->{
         JSONObject now=item(c,id);
         if(live(now))record(c,id,now,data);
         run();
       }));pump();return;
     }
     running=false;done.run();
   }}.run();
 }
 static void record(Context c,String id,JSONObject q,JSONObject data){
   String status=data.optString("error","No matching show listed yet.");
   JSONArray rows=data.optJSONArray("results");
   boolean known=false;List<String> available=new ArrayList<>();
   if(rows!=null)for(int j=0;j<rows.length();j++){
      JSONArray cats=rows.optJSONObject(j).optJSONArray("categories");
      status="Seat category unavailable or unverified.";
      if(cats==null)continue;
      for(int i=0;i<cats.length();i++){
        JSONObject a=cats.optJSONObject(i);
        if(!q.optString("seat").isEmpty()&&!q.optString("seat").equalsIgnoreCase(a.optString("name")))continue;
        known=true;
        if(a.optBoolean("open"))available.add(a.optString("name")+" "+a.optString("price"));
      }
   }
   if(!available.isEmpty()){
     status="Available · "+String.join(", ",available);
     if(!q.optBoolean("sent")&&allowed(c)){
       send(c,q.optString("title")+" · Seats available",q.optString("cinema")+" · "+q.optString("date")+" · "+clock(q.optInt("minutes"))+" · "+q.optString("detail")+" · "+status,id.hashCode(),q.optString("path"));
       put(q,"sent",true);
     }
   }else if(known){status="Sold out";put(q,"sent",false);}
   put(q,"status",status);
   put(q,"checked",ZonedDateTime.now(IST).format(DateTimeFormatter.ofPattern("d MMM · h:mm a",Locale.US)));
   prefs(c).edit().putString(id,q.toString()).apply();
 }
 JobParameters job;
 public boolean onStartJob(JobParameters p){
   if(!active(this)){schedule(this,false);return false;}
   if(running)return false;
   job=p;batch(this,()->{if(job==p){job=null;jobFinished(p,false);}});return true;
 }
 public boolean onStopJob(JobParameters p){job=null;return false;}
 static class Scan {
   final Context c; final Callback done;final JSONObject q;final String URL;
   Handler h=new Handler(Looper.getMainLooper());
   WebView w; boolean started;
   Scan(Context context,JSONObject query,Callback callback){q=query;URL=BASE+q.optString("path");c=context.getApplicationContext();done=callback;}
   void start(){
     current=this;
     h.postDelayed(()->finish("Check timed out. Availability unknown."),45000);
     try{
       BufferedReader in=new BufferedReader(new InputStreamReader(c.getAssets().open("watch.js"),"UTF-8"));
       StringBuilder js=new StringBuilder();String line;
       while((line=in.readLine())!=null)js.append(line).append('\n');in.close();
       w=new WebView(c);
       int width=(int)(1200*c.getResources().getDisplayMetrics().density);
       int exact=android.view.View.MeasureSpec.EXACTLY;
       w.measure(android.view.View.MeasureSpec.makeMeasureSpec(width,exact),android.view.View.MeasureSpec.makeMeasureSpec(2400,exact));
       w.layout(0,0,width,2400);
       WebSettings s=w.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
       s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkImage(true);
       s.setCacheMode(WebSettings.LOAD_NO_CACHE);s.setUseWideViewPort(true);
       w.setWebViewClient(new WebViewClient(){
         public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){return req.isForMainFrame()&&!URL.equalsIgnoreCase(req.getUrl().toString());}
         public void onPageFinished(WebView v,String url){
           if(current!=Scan.this||started)return;
           started=true;
           if(!URL.equalsIgnoreCase(url)){finish("Booking page redirected. Check manually.");return;}
           h.postDelayed(()->{if(current==Scan.this){w.evaluateJavascript("window.swQuery="+q.toString()+";"+js.toString(),null);poll();}},2600);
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
       try{read(new JSONObject(raw));}catch(Exception e){finish("Unable to verify seat availability.");}
     });},800);
   }
   void finish(String error){read(put(new JSONObject(),"error",error));}
   void read(JSONObject data){
     if(current!=this)return;
     current=null;h.removeCallbacksAndMessages(null);
     if(w!=null)w.destroy();
     try{done.answer(data);}finally{pump();}
   }
 }
}
