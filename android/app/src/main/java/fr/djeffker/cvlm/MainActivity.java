package fr.djeffker.cvlm;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.io.OutputStream;

public class MainActivity extends Activity {
    private static final String SITE = "https://ententecyclotouristealbanaise.github.io/cvlm-conceptor/";
    private static final int PICK = 10, SAVE = 11;
    private static final int MAX_BYTES = 24 * 1024 * 1024;
    private WebView web;
    private ValueCallback<Uri[]> chooser;
    private byte[] pendingFile;
    private boolean printing;
    private static boolean trusted(Uri uri) {
        return uri != null && "https".equals(uri.getScheme())
            && "ententecyclotouristealbanaise.github.io".equals(uri.getHost())
            && uri.getPort() == -1 && uri.getPath() != null
            && uri.getPath().startsWith("/cvlm-conceptor/");
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        setContentView(web);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setSupportZoom(false);
        web.addJavascriptInterface(new NativeBridge(), "CVLMAndroid");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (!request.isForMainFrame()) return !trusted(request.getUrl());
                Uri uri = request.getUrl();
                if (trusted(uri)) return false;
                if ("https".equals(uri.getScheme()) || "mailto".equals(uri.getScheme()) || "tel".equals(uri.getScheme())) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); } catch (Exception e) { toast("Impossible d’ouvrir ce lien"); }
                }
                return true;
            }
            @Override public void onPageFinished(WebView view, String url) {
                if (trusted(Uri.parse(url))) inject();
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest req, android.webkit.WebResourceError error) {
                if (req.isForMainFrame()) new AlertDialog.Builder(MainActivity.this)
                    .setTitle("Connexion indisponible").setMessage("CVLM nécessite Internet pour charger le site et ses outils.")
                    .setPositiveButton("Réessayer",(d,w)-> web.loadUrl(SITE)).setNegativeButton("Fermer",(d,w)->finish()).show();
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (!trusted(Uri.parse(view.getUrl() == null ? "" : view.getUrl()))) return false;
                if (chooser != null) chooser.onReceiveValue(null);
                chooser = cb;
                try { startActivityForResult(params.createIntent(), PICK); }
                catch (Exception e) { chooser.onReceiveValue(null); chooser = null; toast("Aucun sélecteur de fichiers disponible"); }
                return true;
            }
        });
        if (state == null || web.restoreState(state) == null) web.loadUrl(SITE);
    }
    @Override protected void onSaveInstanceState(Bundle out) { web.saveState(out); super.onSaveInstanceState(out); }
    private void inject() {
        web.evaluateJavascript("(function(){if(window.__cvlmNative)return;window.__cvlmNative=true;" +
          "window.print=function(){CVLMAndroid.print();};" +
          "var old=HTMLAnchorElement.prototype.click;HTMLAnchorElement.prototype.click=function(){" +
          "if(this.download&&this.href.startsWith('blob:')){var name=this.download;fetch(this.href).then(r=>r.blob()).then(b=>{" +
          "var f=new FileReader();f.onload=()=>CVLMAndroid.save(name,b.type||'application/octet-stream',String(f.result).split(',')[1]);f.readAsDataURL(b);" +
          "}).catch(()=>alert('Export impossible'));return;}return old.apply(this,arguments);};})()",null);
    }
    private boolean currentTrusted() { return web != null && trusted(Uri.parse(web.getUrl() == null ? "" : web.getUrl())); }
    private final class NativeBridge {
        @JavascriptInterface public void print() {
            runOnUiThread(() -> {
                if (!currentTrusted() || printing) return;
                try {
                    printing = true;
                    PrintManager manager = (PrintManager)getSystemService(PRINT_SERVICE);
                    manager.print("CVLM Conceptor",web.createPrintDocumentAdapter("CVLM Conceptor"),
                        new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build());
                } catch (Exception e) { printing = false; toast("Impression impossible"); }
            });
        }
        @JavascriptInterface public void save(String name, String mime, String encoded) {
            if (encoded == null || encoded.length() > MAX_BYTES * 4L / 3 + 16) { runOnUiThread(()->toast("Fichier trop volumineux"));return; }
            runOnUiThread(() -> {
                if (!currentTrusted() || pendingFile != null) return;
                try {
                    pendingFile = Base64.decode(encoded, Base64.DEFAULT);
                    if (pendingFile.length > MAX_BYTES) throw new IllegalArgumentException();
                    String safe = name == null ? "document" : name.replaceAll("[/\\\\\\p{Cntrl}]", "_");
                    if (safe.length() > 200) safe = safe.substring(0,200);
                    Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType(mime != null && mime.matches("[a-zA-Z0-9.+-]+/[a-zA-Z0-9.+-]+") ? mime : "application/octet-stream");
                    intent.putExtra(Intent.EXTRA_TITLE,safe);
                    startActivityForResult(intent,SAVE);
                } catch(Exception e) { pendingFile=null; toast("Export impossible"); }
            });
        }
    }
    @Override protected void onResume() { super.onResume(); if (printing) { printing=false; if (web!=null) web.evaluateJavascript("window.dispatchEvent(new Event('afterprint'))",null); } }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if (requestCode==PICK && chooser!=null) {
            ValueCallback<Uri[]> cb=chooser;chooser=null;
            cb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode,data));
        } else if (requestCode==SAVE) {
            byte[] bytes=pendingFile;pendingFile=null;
            if (resultCode==RESULT_OK && data!=null && data.getData()!=null && bytes!=null) {
                try(OutputStream stream=getContentResolver().openOutputStream(data.getData())) {
                    if(stream==null) throw new IllegalStateException(); stream.write(bytes); toast("Document enregistré");
                } catch(Exception e){toast("Enregistrement impossible");}
            }
        }
    }
    private void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    @Override public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
    @Override protected void onDestroy(){if(chooser!=null)chooser.onReceiveValue(null);if(web!=null){web.removeJavascriptInterface("CVLMAndroid");web.destroy();}super.onDestroy();}
}
