package app.shiye.reader;
import android.app.*;
import android.os.*;
import android.content.*;
import android.view.*;
import android.webkit.*;
import android.net.Uri;
import java.io.*;
import java.net.*;
import org.json.JSONObject;
public class Reader extends Activity {
 WebView web;
 ValueCallback<Uri[]> chooser;
 String pending;
 boolean full;
 android.widget.FrameLayout frame;
 void bars(boolean value){
  full=value;
  if(Build.VERSION.SDK_INT>=30){
   WindowInsetsController ctl=getWindow().getInsetsController();
   if(ctl!=null){
    ctl.setSystemBarsAppearance(WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS);
    ctl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    if(value)ctl.hide(WindowInsets.Type.systemBars());
    else ctl.show(WindowInsets.Type.systemBars());
   }
  }else getWindow().getDecorView().setSystemUiVisibility(value?5894:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
  if(frame!=null)frame.requestApplyInsets();
 }
 @Override public void onWindowFocusChanged(boolean yes){super.onWindowFocusChanged(yes);if(yes)bars(full);}
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  web=new WebView(this);
  frame=new android.widget.FrameLayout(this);
  frame.setBackgroundColor(0xfff7f5ee);
  frame.addView(web,new android.widget.FrameLayout.LayoutParams(-1,-1));
  if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
  getWindow().setStatusBarColor(0xfff7f5ee);
  frame.setOnApplyWindowInsetsListener((v,i)->{
   if(Build.VERSION.SDK_INT>=30){
    // Keep reading controls clear of cutouts and transient status bars.
    android.graphics.Insets fixed=i.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()|WindowInsets.Type.displayCutout());
    android.graphics.Insets live=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime());
    v.setPadding(Math.max(fixed.left,live.left),Math.max(fixed.top,live.top),Math.max(fixed.right,live.right),Math.max(fixed.bottom,live.bottom));
    return WindowInsets.CONSUMED;
   }
   int l=i.getSystemWindowInsetLeft(),t=i.getSystemWindowInsetTop(),r=i.getSystemWindowInsetRight(),b=i.getSystemWindowInsetBottom();
   if(Build.VERSION.SDK_INT>=28&&i.getDisplayCutout()!=null){
    DisplayCutout c=i.getDisplayCutout();
    l=Math.max(l,c.getSafeInsetLeft());r=Math.max(r,c.getSafeInsetRight());
    t=Math.max(t,c.getSafeInsetTop());b=Math.max(b,c.getSafeInsetBottom());
   }
   v.setPadding(l,t,r,b);
   return i.consumeSystemWindowInsets();
  });
  setContentView(frame);
  frame.requestApplyInsets();
  WebSettings s=web.getSettings();
  s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest r){return true;}
   public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
    return new WebResourceResponse("text/plain","utf-8",new ByteArrayInputStream(new byte[0]));
   }
  });
  web.setWebChromeClient(new WebChromeClient(){
   public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> c,FileChooserParams p){
    if(chooser!=null)chooser.onReceiveValue(null);
    chooser=c;
    startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),1);
    return true;
   }
  });
  web.addJavascriptInterface(this,"Shiye");
  try(InputStream f=getAssets().open("index.html")){
   web.loadDataWithBaseURL("https://shiye.invalid/",read(f),"text/html","UTF-8",null);
  }catch(Exception e){finish();}
 }
 static String read(InputStream in)throws IOException{
  ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[8192];int len;
  while((len=in.read(buf))!=-1){if(b.size()>4000000)throw new IOException();b.write(buf,0,len);}
  return b.toString("UTF-8");
 }
 @JavascriptInterface public void immersive(boolean on){runOnUiThread(()->bars(on));}
 @JavascriptInterface public void exportNovel(String name,String data){runOnUiThread(()->{
  pending=data;
  startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain").putExtra(Intent.EXTRA_TITLE,name),2);
 });}
 @JavascriptInterface public void exportBook(String data){runOnUiThread(()->{
  pending=data;
  startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE,"Shiye.json"),2);
 });}
 @Override protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  Uri uri=result==RESULT_OK&&data!=null?data.getData():null;
  if(code==1&&chooser!=null){chooser.onReceiveValue(uri==null?null:new Uri[]{uri});chooser=null;}
  if(code==2&&pending!=null){
   if(uri!=null)try(OutputStream out=getContentResolver().openOutputStream(uri)){out.write(pending.getBytes("UTF-8"));}
   catch(Exception ex){android.widget.Toast.makeText(this,"Export failed",1).show();}
   pending=null;
  }
 }
 @JavascriptInterface public void chat(int id,String token,String payload){
  new Thread(()->{
   int status=0;String response="";HttpURLConnection c=null;
   try{
    c=(HttpURLConnection)new URL("https://api.deepseek.com/chat/completions").openConnection();
    c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(45000);
    c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Authorization",token);
    c.setRequestProperty("Content-Type","application/json");
    try(OutputStream out=c.getOutputStream()){out.write(payload.getBytes("UTF-8"));}
    status=c.getResponseCode();
    if(status==200)try(InputStream in=c.getInputStream()){response=read(in);}
   }catch(Exception ex){status=0;}finally{if(c!=null)c.disconnect();}
   String js="chatDone("+id+","+status+","+JSONObject.quote(response)+")";
   runOnUiThread(()->{if(!isDestroyed())web.evaluateJavascript(js,null);});
  }).start();
 }
 @Override public void onBackPressed(){
  web.evaluateJavascript("typeof mobileBack==='function' && mobileBack()",r->{if(!"true".equals(r))moveTaskToBack(true);});
 }
 @Override public void onDestroy(){web.destroy();super.onDestroy();}
}



