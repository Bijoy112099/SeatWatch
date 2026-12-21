package in.seatwatch.kapali;
import android.app.*;
import android.os.*;
import android.content.*;
import android.widget.*;
import android.view.*;
import android.graphics.drawable.*;
import android.provider.Settings;
import static in.seatwatch.kapali.Watch.*;
public class Main extends Activity {
 final int bg=0xff0c1020,card=0xff191f37,mint=0xff80f3cf,white=0xfff7f8ff,soft=0xffbcc6df;
 LinearLayout root;TextView status,time,state;Button toggle,check,test;
 Handler h=new Handler(Looper.getMainLooper());
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 GradientDrawable box(int color){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(16));return g;}
 LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(20),dp(18),dp(20),dp(20));return l;}
 TextView label(LinearLayout l,String s,int size,int color,boolean bold){
   TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
   v.setPadding(0,dp(5),0,dp(5));l.addView(v);return v;
 }
 Button action(String s,int color,Runnable cb){
   Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(16);b.setTextColor(color==mint?bg:white);b.setBackground(box(color));b.setOnClickListener(v->cb.run());
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(52));lp.topMargin=dp(10);root.addView(b,lp);return b;
 }
 public void onCreate(Bundle saved){
   super.onCreate(saved);
   ScrollView sc=new ScrollView(this);sc.setBackgroundColor(bg);root=column();sc.addView(root);setContentView(sc);
   if(Build.VERSION.SDK_INT>=35)sc.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(a.left,a.top,a.right,a.bottom);return i;});
   label(root,"SeatWatch",30,white,true);
   state=label(root,"",14,mint,true);state.setPadding(0,dp(4),0,dp(18));
   LinearLayout ticket=column();ticket.setBackground(box(card));root.addView(ticket);
   label(ticket,"SUN   27 DEC 2026     /     BENGALURU",12,mint,true);
   label(ticket,"Avengers: Doomsday",24,white,true);
   label(ticket,"AMB Cinemas Kapali",17,soft,false);
   label(ticket,"Noon to before 6 PM IST",16,white,false);
   label(ticket,"Infinity Vision 2D   •   Grand",16,mint,true);
   time=label(root,"",13,soft,true);time.setPadding(0,dp(22),0,dp(4));status=label(root,"",16,white,false);
   toggle=action("Start watching",mint,()->{starting=true;if(enabled(this)){schedule(this,false);refresh();}else if(permit()){schedule(this,true);if(enabled(this))scan();else toast("Could not schedule checks");refresh();}});
   check=action("Check now",card,this::scan);
   action("Open BookMyShow  ↗",card,()->{try{startActivity(link());}catch(Exception e){toast("Install a browser to open the link");}});
   test=action("Test notification",bg,()->{starting=false;if(permit())send(this,"SeatWatch test","Notifications are on. This is a test only.",1);});
   label(root,"Checks every 5 minutes while open. Android schedules background checks about every 15 minutes and may delay them. Monitoring ends at 6 PM IST on 27 Dec.",14,soft,false);
   label(root,"Uses public BookMyShow listings. Only confirmed Grand availability triggers an alert. No login, reservations or purchases.",14,soft,false);
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 boolean starting;
 boolean permit(){
   if(allowed(this))return true;
   if(Build.VERSION.SDK_INT>=33&&!prefs(this).getBoolean("asked",false)){
     prefs(this).edit().putBoolean("asked",true).apply();
     requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);
   }else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
   return false;
 }
 public void onRequestPermissionsResult(int code,String[] perms,int[] results){
   super.onRequestPermissionsResult(code,perms,results);
   if(code==2&&allowed(this)){if(starting)toggle.performClick();else test.performClick();}
 }
 void scan(){if(current==null&&System.currentTimeMillis()<END){new Scan(this,()->refresh()).start();refresh();}}
 void refresh(){
   boolean on=enabled(this),expired=System.currentTimeMillis()>=END;
   state.setText(expired?"Watch ended":on?(allowed(this)?"●  Watching  ·  Alerts on":"Alerts blocked · Enable notifications"):"○  Monitoring off");
   toggle.setText(on?"Pause watching":expired?"Watch ended":"Start watching");toggle.setEnabled(!expired);
   check.setEnabled(!expired&&current==null);
   time.setText(current!=null?"CHECKING BOOKMYSHOW…":prefs(this).getString("time","NO CHECKS YET"));
   status.setText(current!=null?"Reading the AMB listing…":prefs(this).getString("status","Start watching to receive Grand seat alerts."));
 }
 long next;
 Runnable tick=new Runnable(){public void run(){refresh();if(enabled(Main.this)&&System.currentTimeMillis()>=next){next=System.currentTimeMillis()+300000;scan();}h.postDelayed(this,2000);}};
 public void onResume(){super.onResume();next=System.currentTimeMillis()+300000;h.post(tick);}
 public void onPause(){h.removeCallbacks(tick);super.onPause();}
}
