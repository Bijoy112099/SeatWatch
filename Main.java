package in.seatwatch.city;
import android.app.*;
import android.os.*;
import android.content.*;
import android.widget.*;
import android.view.*;
import android.graphics.drawable.*;
import android.provider.Settings;
import java.util.*;
import java.time.*;
import java.time.format.*;
import org.json.*;
import android.webkit.*;
import android.net.Uri;
import android.text.InputType;
import static in.seatwatch.city.Watch.*;
public class Main extends Activity {
 final int bg=0xff0c1020,card=0xff191f37,mint=0xff80f3cf,white=0xfff7f8ff,soft=0xffbcc6df;
 LinearLayout root,list;TextView state;Button cinema,date,movie,time,seat,execute;
 Handler h=new Handler(Looper.getMainLooper());
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 GradientDrawable box(int color){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(16));return g;}
 LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(20),dp(18),dp(20),dp(20));return l;}
 TextView label(LinearLayout l,String s,int size,int color,boolean bold){
   TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
   v.setPadding(0,dp(5),0,dp(5));l.addView(v);return v;
 }
 Button action(String s,int color,Runnable cb){
   Button b=new Button(this);b.setAllCaps(false);b.setMinHeight(dp(54));b.setPadding(dp(10),dp(10),dp(10),dp(10));b.setText(s);b.setTextSize(16);b.setTextColor(color==mint?bg:white);b.setBackground(box(color));b.setOnClickListener(v->cb.run());
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(10);root.addView(b,lp);return b;
 }
 public void onCreate(Bundle saved){
   super.onCreate(saved);
   ScrollView sc=new ScrollView(this);sc.setBackgroundColor(bg);root=column();sc.addView(root);setContentView(sc);
   if(Build.VERSION.SDK_INT>=35)sc.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(a.left,a.top,a.right,a.bottom);return i;});
   label(root,"BENGALURU     /     IST",12,mint,true);
   label(root,"SeatWatch",32,white,true);
   state=label(root,"",14,soft,false);
   cinema=action("",card,this::cinemas);
   date=action("",card,this::dates);
   movie=action("",card,this::movies);
   time=action("",card,this::times);
   seat=action("",card,this::seats);
   execute=action("Execute",mint,this::executeWatch);
   action("Open schedule in BookMyShow  ↗",bg,()->open(path()));
   list=new LinearLayout(this);list.setOrientation(1);root.addView(list);
   action("Check all now",card,()->{if(active(this)){batch(this,()->render());render();}else toast("No active watches");});
   action("Test notification",card,()->permit(()->send(this,"SeatWatch test","Test only. Notifications are enabled.",1,path())));
   label(root,"Checks every 5 minutes while open and about every 15 minutes in the background. Android may delay checks. Public listings can be incomplete. Unknown availability never triggers an alert.",14,soft,false);
   setVenue(prefs(this).getString("last",AMB));render();
 }
 static final String AMB="/cinemas/bengaluru/amb-cinemas-kapali-bengaluru/buytickets/ACKB/";
 String base,name,title="",detail="",showId="",category="",note="";
 LocalDate day=LocalDate.now(IST);
 int minutes=-1,revision;
 JSONArray shows,cats;
 String path(){return base+day.format(DateTimeFormatter.BASIC_ISO_DATE);}
 String dateText(){return day.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy",Locale.US));}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 void open(String p){try{startActivity(link(p));}catch(Exception e){toast("No browser found");}}
 void setVenue(String value){
   base=value;String[] tokens=base.split("/")[3].split("-");
   StringBuilder s=new StringBuilder();
   for(String a:tokens)if(!a.isEmpty()&&!a.equals("bengaluru"))s.append(a.length()<5?a.toUpperCase(Locale.US):Character.toUpperCase(a.charAt(0))+a.substring(1)).append(' ');
   name=s.toString().trim();prefs(this).edit().putString("last",base).apply();reset();
 }
 void reset(){shows=null;chooseMovie("");}
 void chooseMovie(String s){title=s;minutes=-1;showId=detail=category=note="";cats=null;revision++;draw();}
 void draw(){
   cinema.setText("Cinema   ·   "+name);date.setText("Date   ·   "+dateText());
   movie.setText(title.isEmpty()?"Choose movie":title);
   time.setText(minutes<0?"Choose showtime":clock(minutes)+"   "+detail);
   seat.setText(category.isEmpty()?"Seats   ·   Any category":"Seats   ·   "+category);
   state.setText(note.isEmpty()?"Choose a show to track seat availability.":note);
 }
 interface Pick{void select(int i);}
 void options(String heading,List<String> names,Pick cb){
   if(isFinishing()||isDestroyed())return;
   new AlertDialog.Builder(this).setTitle(heading).setItems(names.toArray(new String[0]),(d,i)->cb.select(i)).setNegativeButton("Cancel",null).show();
 }
 interface Input{void set(String s);}
 void enter(String heading,String hint,Input cb){
   EditText e=new EditText(this);e.setSingleLine();e.setHint(hint);e.setInputType(InputType.TYPE_CLASS_TEXT);
   new AlertDialog.Builder(this).setTitle(heading).setView(e).setPositiveButton("Use",(d,i)->{String v=e.getText().toString().trim();if(!v.isEmpty())cb.set(v);}).setNegativeButton("Cancel",null).show();
 }
 boolean capture(String url){
   Uri u=Uri.parse(url);
   if(!"https".equals(u.getScheme())||!"in.bookmyshow.com".equals(u.getHost()))return false;
   String p=u.getPath();
   if(p==null||!p.matches("(?i)/cinemas/(bengaluru|bang|bangalore)/[a-z0-9_%-]+/buytickets/[a-z0-9_-]+(/[0-9]{8})?/?"))return false;
   setVenue(p.replaceFirst("(/[0-9]{8})?/?$","")+"/");return true;
 }
 void cinemas(){
   options("Bengaluru cinemas",Arrays.asList("Search by cinema or area","AMB Cinemas Kapali","PVR Orion Mall, Dr Rajkumar Road","Paste BookMyShow cinema link"),i->{
     if(i==1)setVenue(AMB);
     if(i==2)setVenue("/cinemas/bengaluru/pvr-orion-mall-dr-rajkumar-road/buytickets/PVOO/");
     if(i==3)enter("Bengaluru cinema page","https://in.bookmyshow.com/cinemas/…",s->{if(!capture(s))toast("Use the full Bengaluru cinema schedule URL");});
     if(i!=0)return;
     WebView w=new WebView(this);WebSettings ws=w.getSettings();ws.setJavaScriptEnabled(true);ws.setDomStorageEnabled(true);ws.setAllowFileAccess(false);ws.setAllowContentAccess(false);
     AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Select a theatre").setView(w).setNegativeButton("Cancel",null).create();
     dialog.setOnDismissListener(d->{w.stopLoading();w.destroy();});
     w.setWebViewClient(new WebViewClient(){
       void pick(String url){if(dialog.isShowing()&&capture(url))dialog.dismiss();}
       public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
          if(!r.isForMainFrame())return false;
          Uri u=r.getUrl();if(!"https".equals(u.getScheme())||!"in.bookmyshow.com".equals(u.getHost()))return true;
          if(capture(u.toString())){h.post(dialog::dismiss);return true;}return false;
       }
       public void doUpdateVisitedHistory(WebView v,String url,boolean reload){h.post(()->pick(url));}
       public void onPageFinished(WebView v,String url){h.post(()->pick(url));}
     });
     dialog.show();dialog.getWindow().setLayout(-1,-1);w.loadUrl(BASE+"/BANG/venue-list");
   });
 }
 void dates(){
   DatePickerDialog d=new DatePickerDialog(this,(v,y,m,n)->{day=LocalDate.of(y,m+1,n);reset();},day.getYear(),day.getMonthValue()-1,day.getDayOfMonth());
   d.getDatePicker().setMinDate(LocalDate.now(IST).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());d.show();
 }
 JSONObject query(){
   JSONObject q=new JSONObject();put(q,"path",path());put(q,"date",dateText());put(q,"cinema",name);
   long midnight=day.atStartOfDay(IST).toInstant().toEpochMilli();
   put(q,"midnight",midnight);put(q,"start",midnight+minutes*60000L);
   put(q,"minutes",minutes);put(q,"id",showId);put(q,"title",title);put(q,"detail",detail);put(q,"seat",category);return q;
 }
 void load(boolean listing,Runnable cb){
   int rev=++revision;note=listing?"Loading cinema schedule…":"Checking seat categories…";draw();
   check(this,put(query(),"list",listing),data->{
     if(rev!=revision||isDestroyed()||isFinishing())return;
     JSONArray a=data.optJSONArray("results");
     note=data.optString("error","");
     if(a==null)a=new JSONArray();
     if(listing)shows=a;else cats=a.length()==0?null:a.optJSONObject(0).optJSONArray("categories");
     if(listing&&a.length()==0&&note.isEmpty())note="No future shows found. You can enter a title.";
     if(!listing&&(cats==null||cats.length()==0)&&note.isEmpty())note="No categories verified. You can enter one manually.";
     draw();cb.run();
   });
 }
 void movies(){load(true,()->{
   List<String> names=new ArrayList<>();
   for(int i=0;i<shows.length();i++){String s=shows.optJSONObject(i).optString("title");if(!names.contains(s))names.add(s);}
   Collections.sort(names);names.add("Enter exact movie title…");
   options("Movie · "+dateText(),names,i->{if(i==names.size()-1)enter("Movie title","As listed on BookMyShow",this::chooseMovie);else chooseMovie(names.get(i));});
 });}
 void times(){
   if(title.isEmpty()){toast("Choose a movie first");return;}
   List<String> names=new ArrayList<>();List<JSONObject> matches=new ArrayList<>();
   if(shows!=null)for(int i=0;i<shows.length();i++){
     JSONObject o=shows.optJSONObject(i);
     if(title.equalsIgnoreCase(o.optString("title"))){matches.add(o);names.add(clock(o.optInt("minutes"))+" · "+o.optString("detail"));}
   }
   names.add("Enter time manually…");
   options("Showtime · IST",names,i->{
     if(i==matches.size()){
       new TimePickerDialog(this,(v,hour,min)->{chooseMovie(title);minutes=hour*60+min;draw();
         options("Language or format",Arrays.asList("Any at this time","Enter language or format…"),j->{if(j==1)enter("Required label","English, IMAX or Infinity Vision 2D",s->{detail=s;draw();});});
       },15,0,false).show();return;
     }
     JSONObject o=matches.get(i);chooseMovie(title);minutes=o.optInt("minutes");detail=o.optString("detail");showId=o.optString("id");draw();seats();
   });
 }
 void seats(){
   if(minutes<0){toast("Choose a showtime first");return;}
   load(false,()->{
     List<String> names=new ArrayList<>();names.add("Any available category");
     if(cats!=null)for(int j=0;j<cats.length();j++){
       JSONObject o=cats.optJSONObject(j);names.add(o.optString("name")+" · "+o.optString("price")+(o.optBoolean("open")?"":" · Sold out"));
     }
     names.add("Enter category manually…");
     options("Seat category",names,i->{
        if(i==names.size()-1)enter("Seat category","Grand, Classic, Recliner…",v->{category=v;draw();});
        else{category=i==0?"":cats.optJSONObject(i-1).optString("name");draw();}
     });
   });
 }
 Runnable pending;
 void permit(Runnable cb){
   if(allowed(this)){cb.run();return;}
   if(Build.VERSION.SDK_INT>=33&&!prefs(this).getBoolean("asked",false)){
     pending=cb;prefs(this).edit().putBoolean("asked",true).apply();
     requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);
   }else{toast("Enable notifications, then try again");startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));}
 }
 public void onRequestPermissionsResult(int code,String[] perms,int[] results){
   super.onRequestPermissionsResult(code,perms,results);
   if(code==2&&allowed(this)&&pending!=null)pending.run();pending=null;
 }
 void executeWatch(){
   if(title.isEmpty()||minutes<0){toast("Choose a movie and showtime");return;}
   JSONObject q=query();
   if(q.optLong("start")<=System.currentTimeMillis()){toast("Select a future show");return;}
   for(String k:ids(this)){
     JSONObject o=item(this,k);
     if(o.optString("path").equals(path())&&o.optString("title").equalsIgnoreCase(title)&&o.optInt("minutes")==minutes&&o.optString("detail").equalsIgnoreCase(detail)&&o.optString("seat").equalsIgnoreCase(category)){
       toast("Already saved. Tap the watch to manage it.");return;
     }
   }
   permit(()->{
     String k="watch-"+System.currentTimeMillis();prefs(this).edit().putString(k,q.toString()).apply();
     schedule(this,true);revision++;
     note=prefs(this).getBoolean("on",false)?"Watch saved. Checking now…":"Saved, but background scheduling failed.";
     draw();render();one(k);
   });
 }
 void one(String k){
   JSONObject q=item(this,k);if(!live(q))return;
   int rev=revision;
   check(this,q,data->{
     JSONObject now=item(this,k);if(!live(now))return;
     record(this,k,now,data);
     if(!isDestroyed()){if(rev==revision){note=item(this,k).optString("status");draw();}render();}
   });
 }
 void render(){
   list.removeAllViews();List<String> keys=ids(this);
   TextView hdr=label(list,"My watches  ·  "+keys.size()+(running?"   Checking…":""),20,white,true);hdr.setPadding(0,dp(14),0,dp(8));
   if(keys.isEmpty())label(list,"Tap Execute to add your first watch.",14,soft,false);
   for(String k:keys){
     JSONObject q=item(this,k);boolean ended=q.optLong("start")<=System.currentTimeMillis();
     LinearLayout l=column();l.setBackground(box(card));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(10);list.addView(l,lp);
     label(l,(ended?"ENDED":live(q)?allowed(this)?"WATCHING":"ALERTS BLOCKED":"PAUSED")+"    ·    Manage  ›",12,mint,true);
     label(l,q.optString("title"),19,white,true);
     label(l,q.optString("cinema")+"\n"+q.optString("date")+" · "+clock(q.optInt("minutes"))+"\n"+q.optString("detail")+" · "+(q.optString("seat").isEmpty()?"Any category":q.optString("seat")),14,soft,false);
     label(l,q.optString("status","Waiting for first check")+"  "+q.optString("checked"),14,white,false);
     l.setOnClickListener(v->options(q.optString("title"),Arrays.asList("Open BookMyShow",live(q)?"Pause":"Resume","Remove watch"),i->{
       if(i==0){open(q.optString("path"));return;}
       if(i==2)prefs(this).edit().remove(k).apply();
       else{
         if(ended){toast("Showtime has passed");return;}
         JSONObject now=item(this,k);put(now,"paused",live(now));put(now,"sent",false);
         prefs(this).edit().putString(k,now.toString()).apply();if(live(now))one(k);
       }
       schedule(this,active(this));render();
     }));
   }
 }
 long next;
 Runnable tick=new Runnable(){public void run(){
   if(System.currentTimeMillis()>=next){next=System.currentTimeMillis()+300000;if(active(Main.this)&&!running)batch(Main.this,()->render());render();}
   h.postDelayed(this,5000);
 }};
 public void onResume(){super.onResume();render();next=System.currentTimeMillis()+300000;h.post(tick);}
 public void onPause(){h.removeCallbacks(tick);super.onPause();}
}
