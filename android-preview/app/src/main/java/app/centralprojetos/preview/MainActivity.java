package app.centralprojetos.preview;

import android.app.Activity;
import android.content.Intent;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.util.Base64;
import org.json.JSONObject;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import android.os.Bundle;
import android.net.Uri;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebViewClient;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.List;

public final class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private static final String START = "https://" + HOST + "/assets/index.html";
    private static final List<String> PATHS = Arrays.asList("/assets/index.html", "/assets/app.js", "/assets/storage.js", "/assets/ui-extra.js", "/assets/style.css", "/assets/android-preview.js", "/assets/icon-192.png", "/assets/icon-512.png");
    private WebView web;
    private static boolean allowed(Uri uri) {
        return "https".equals(uri.getScheme()) && HOST.equals(uri.getEncodedAuthority())
            && PATHS.contains(uri.getEncodedPath()) && (uri.getEncodedQuery() == null || ("build=14014".equals(uri.getEncodedQuery()) && Arrays.asList("/assets/app.js","/assets/storage.js","/assets/ui-extra.js","/assets/style.css").contains(uri.getEncodedPath())));
    }
    private static WebResourceResponse blocked() {
        return new WebResourceResponse("text/plain", "UTF-8", 403, "Forbidden",
            java.util.Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
    }
    // Lab-only: fixed mapping, never derive a filesystem path from a URL.
    // All three files are bundled, no network or dynamic content.
    private WebResourceResponse bundled(Uri uri) {
        if (!allowed(uri)) return null;
        final String name, type;
        switch (uri.getEncodedPath()) {
            case "/assets/index.html": name = "index.html"; type = "text/html"; break;
            case "/assets/app.js": name = "app.js"; type = "application/javascript"; break;
            case "/assets/storage.js": name = "storage.js"; type = "application/javascript"; break;
            case "/assets/ui-extra.js": name = "ui-extra.js"; type = "application/javascript"; break;
            case "/assets/android-preview.js": name = "android-preview.js"; type = "application/javascript"; break;
            case "/assets/icon-192.png": name = "icon-192.png"; type = "image/png"; break;
            case "/assets/icon-512.png": name = "icon-512.png"; type = "image/png"; break;
            case "/assets/style.css": name = "style.css"; type = "text/css"; break;
            default: return null;
        }
        try {
            return new WebResourceResponse(type, "UTF-8", getAssets().open(name));
        } catch (IOException e) {
            return null;
        }
    }
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        web = new WebView(this);
        WebView.setWebContentsDebuggingEnabled(false);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new PreviewFiles(), "CentralPreviewFiles");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !START.equals(request.getUrl().toString());
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (!"GET".equals(request.getMethod()) || !allowed(request.getUrl())) return blocked();
                WebResourceResponse response = bundled(request.getUrl());
                return response == null ? blocked() : response;
            }
        });
        FrameLayout layout = new FrameLayout(this);
        layout.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        layout.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(layout);
        web.loadUrl(START);
    }
    private static final int MAX=8*1024*1024, SAVE=601, READ=602;
    private String pendingId;
    private byte[] pendingData;
    private int pendingRequest;
    private boolean validId(String id){return id!=null&&id.matches("[0-9]{1,12}");}
    private void result(String id,boolean ok,String payload,String name){
        if(web==null||isDestroyed())return;
        web.evaluateJavascript("window.centralPreviewFileResult("+JSONObject.quote(id)+","+ok+","+JSONObject.quote(payload)+","+JSONObject.quote(name)+")",null);
    }
    private final class PreviewFiles {
        @JavascriptInterface public void saveZip(String id,String name,String encoded){
            if(!validId(id))return;
            if(name==null||!name.matches("TESTE-Central-r[0-9]+-[0-9TZ-]+\\.zip")||encoded==null||encoded.length()>((MAX+2)/3)*4){
                runOnUiThread(()->result(id,false,"ZIP de teste inválido.",""));return;
            }
            final byte[] bytes;
            try{bytes=Base64.decode(encoded,Base64.NO_WRAP);}catch(IllegalArgumentException e){runOnUiThread(()->result(id,false,"Codificação inválida.",""));return;}
            if(bytes.length<4||bytes.length>MAX||bytes[0]!=80||bytes[1]!=75){runOnUiThread(()->result(id,false,"ZIP inválido.",""));return;}
            runOnUiThread(()->launch(id,SAVE,bytes,name));
        }
        @JavascriptInterface public void readZip(String id){if(validId(id))runOnUiThread(()->launch(id,READ,null,""));}
    }
    private void launch(String id,int request,byte[] data,String name){
        if(pendingId!=null){result(id,false,"Outra operação em andamento.","");return;}
        pendingId=id;pendingData=data;pendingRequest=request;
        Intent i=new Intent(request==SAVE?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(request==SAVE?"application/zip":"*/*");
        i.addFlags(request==SAVE?Intent.FLAG_GRANT_WRITE_URI_PERMISSION:Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if(request==SAVE)i.putExtra(Intent.EXTRA_TITLE,name);
        try{startActivityForResult(i,request);}catch(Exception e){clearPending();result(id,false,"Seletor Android indisponível.","");}
    }
    private void clearPending(){pendingId=null;pendingData=null;pendingRequest=0;}
    @Override protected void onActivityResult(int request,int code,Intent data){
        super.onActivityResult(request,code,data);
        if(pendingId==null||request!=pendingRequest)return;
        final String id=pendingId;final byte[] bytes=pendingData;
        if(code!=RESULT_OK||data==null||data.getData()==null||!"content".equals(data.getData().getScheme())){
            clearPending();result(id,false,"Operação cancelada ou arquivo inválido.","");return;
        }
        final Uri uri=data.getData();
        new Thread(()->{
            String payload="",name="teste.zip";boolean ok=false;
            try{
                if(request==SAVE){
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        if(out==null)throw new IOException();out.write(bytes);out.flush();
                    }
                }else{
                    try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){
                        if(in==null)throw new IOException();byte[] buf=new byte[16384];int n,total=0;
                        while((n=in.read(buf))!=-1){total+=n;if(total>MAX)throw new IOException();out.write(buf,0,n);}
                        byte[] b=out.toByteArray();if(b.length<4||b[0]!=80||b[1]!=75)throw new IOException();
                        payload=Base64.encodeToString(b,Base64.NO_WRAP);
                    }
                }
                ok=true;
            }catch(Exception e){payload="Não foi possível concluir o arquivo. Limite de teste: 8 MiB.";}
            final boolean success=ok;final String value=payload,filename=name;
            runOnUiThread(()->{if(id.equals(pendingId)){clearPending();result(id,success,value,filename);}});
        },"central-preview-file").start();
    }
    @Override public void onBackPressed(){if(web!=null&&web.canGoBack())web.goBack();else super.onBackPressed();}
    @Override protected void onDestroy() {
        if (web != null) {
            if (web.getParent() instanceof ViewGroup) ((ViewGroup) web.getParent()).removeView(web);
            web.removeJavascriptInterface("CentralPreviewFiles");
            web.destroy(); web = null;
        }
        super.onDestroy();
    }
}
