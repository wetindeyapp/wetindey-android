/*
 * Wetin Dey — the Hub tab: banners, news & blog, Discover, Meet and the Code Academy link,
 * served from your own server (see WetinDey.HUB_URL) and managed from the admin dashboard.
 * Licensed under GNU GPL v. 2 or later, like the rest of this project.
 */

package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.view.ViewCompat;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.StatsController;
import org.telegram.messenger.WetinDey;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

public class HubActivity extends BaseFragment implements MainTabsActivity.TabFragmentDelegate {

    private static final int BG_DARK = 0xff050a08;
    private static final int BG_LIGHT = 0xfff6faf8;

    private boolean hasMainTabs;
    private WebView webView;
    private LinearLayout errorView;
    private int insetTop, insetBottom;
    private boolean loadedOnce;

    public HubActivity(Bundle args) {
        super(args);
    }

    @Override
    public boolean onFragmentCreate() {
        hasMainTabs = arguments != null && arguments.getBoolean("hasMainTabs", false);
        return super.onFragmentCreate();
    }

    @Override
    public ActionBar createActionBar(Context context) {
        return null; // the Hub page draws its own glass header
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        FrameLayout root = new FrameLayout(context);
        final int bg = Theme.isCurrentThemeDark() ? BG_DARK : BG_LIGHT;
        root.setBackgroundColor(bg);

        webView = new WebView(context);
        webView.setBackgroundColor(bg);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT); // cached pages and images save data
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setUserAgentString(s.getUserAgentString() + " WetinDeyApp/" + BuildVars.BUILD_VERSION_STRING);
        webView.addJavascriptInterface(new Bridge(), "WetinDeyApp");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleLink(request.getUrl());
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                loadedOnce = true;
                showError(false);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    showError(true);
                }
            }
        });
        root.addView(webView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        errorView = buildErrorView(context);
        errorView.setVisibility(View.GONE);
        root.addView(errorView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));

        fragmentView = root;
        ViewCompat.setOnApplyWindowInsetsListener(root, this::onInsetsInternal);
        webView.loadUrl(hubUrl());
        return fragmentView;
    }

    /** The Hub follows the app's Light / Dark mode. */
    private static String themeName() {
        return Theme.isCurrentThemeDark() ? "dark" : "light";
    }

    private static String hubUrl() {
        return WetinDey.HUB_URL + "?theme=" + themeName();
    }

    @Override
    public void onInsets(int left, int top, int right, int bottom) {
        insetTop = top;
        insetBottom = bottom;
        applyInsets();
    }

    private void applyInsets() {
        if (webView == null) {
            return;
        }
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) webView.getLayoutParams();
        lp.topMargin = insetTop;
        lp.bottomMargin = insetBottom + (hasMainTabs ? dp(DialogsActivity.MAIN_TABS_HEIGHT_WITH_MARGINS) : 0);
        webView.setLayoutParams(lp);
    }

    /** Pages of the Hub stay here; everything else leaves the tab. */
    private boolean handleLink(Uri uri) {
        if (uri == null) {
            return true;
        }
        final String scheme = uri.getScheme() == null ? "" : uri.getScheme();
        final String host = uri.getHost() == null ? "" : uri.getHost();
        final String path = uri.getPath() == null ? "" : uri.getPath();
        if (("https".equals(scheme) || "http".equals(scheme)) && host.equalsIgnoreCase(WetinDey.HUB_HOST) && path.startsWith(WetinDey.HUB_PATH)) {
            return false;
        }
        if (getParentActivity() == null) {
            return true;
        }
        try {
            if (host.endsWith("meet.google.com") || "mailto".equals(scheme) || "tel".equals(scheme)) {
                // Google Meet opens in the Meet app when installed, else the browser
                getParentActivity().startActivity(new Intent(Intent.ACTION_VIEW, uri));
            } else {
                // t.me links open inside Wetin Dey; other sites in the in-app browser
                Browser.openUrl(getParentActivity(), uri.toString());
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return true;
    }

    private LinearLayout buildErrorView(Context context) {
        LinearLayout ll = new LinearLayout(context);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setGravity(Gravity.CENTER_HORIZONTAL);
        ll.setPadding(dp(32), dp(24), dp(32), dp(24));

        TextView title = new TextView(context);
        title.setText("No connection");
        title.setTextColor(0xffeafff4);
        title.setTextSize(20);
        title.setTypeface(AndroidUtilities.bold());
        title.setGravity(Gravity.CENTER);
        ll.addView(title);

        TextView sub = new TextView(context);
        sub.setText("The Hub needs internet. Your chats still work.");
        sub.setTextColor(0xffa9cbbb);
        sub.setTextSize(15);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(8), 0, dp(20));
        ll.addView(sub);

        TextView retry = new TextView(context);
        retry.setText("Try again");
        retry.setTextColor(0xffffffff);
        retry.setTextSize(15);
        retry.setTypeface(AndroidUtilities.bold());
        retry.setGravity(Gravity.CENTER);
        retry.setPadding(dp(28), dp(12), dp(28), dp(12));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{0xff4fa328, 0xff2f6e13});
        bg.setCornerRadius(dp(15));
        retry.setBackground(bg);
        retry.setOnClickListener(v -> {
            showError(false);
            webView.reload();
        });
        ll.addView(retry, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        return ll;
    }

    private void showError(boolean show) {
        if (errorView != null) {
            errorView.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (webView != null) {
            webView.setVisibility(show ? View.INVISIBLE : View.VISIBLE);
        }
    }

    @Override
    public void onParentScrollToTop() {
        if (webView == null) {
            return;
        }
        if (webView.getScrollY() > 0) {
            webView.scrollTo(0, 0);
        } else if (webView.canGoBack()) {
            webView.loadUrl(hubUrl()); // second tap on the Hub tab: home
        } else {
            webView.reload();
        }
    }

    @Override
    public void onParentTabAppear() {
        if (webView != null && loadedOnce) {
            final int bg = Theme.isCurrentThemeDark() ? BG_DARK : BG_LIGHT;
            webView.setBackgroundColor(bg);
            if (fragmentView != null) {
                fragmentView.setBackgroundColor(bg);
            }
            webView.evaluateJavascript("window.wdSetTheme && window.wdSetTheme('" + themeName() + "');window.wdOnAppear && window.wdOnAppear()", null);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (webView != null) {
            webView.onPause();
        }
    }

    @Override
    public void onFragmentDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("WetinDeyApp");
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }
        super.onFragmentDestroy();
    }

    /** What the Hub page may ask the app. Only Hub pages load in this WebView (see handleLink). */
    private class Bridge {

        /** Mobile and Wi-Fi data Wetin Dey has used since the counters were last reset. */
        @JavascriptInterface
        public String getDataUsage() {
            try {
                StatsController st = StatsController.getInstance(currentAccount);
                JSONObject o = new JSONObject();
                o.put("mobile", usage(st, StatsController.TYPE_MOBILE));
                o.put("roaming", usage(st, StatsController.TYPE_ROAMING));
                o.put("wifi", usage(st, StatsController.TYPE_WIFI));
                o.put("since", st.getResetStatsDate(StatsController.TYPE_MOBILE));
                return o.toString();
            } catch (Exception e) {
                FileLog.e(e);
                return "{}";
            }
        }

        private JSONObject usage(StatsController st, int net) throws Exception {
            JSONObject o = new JSONObject();
            o.put("total", st.getReceivedBytesCount(net, StatsController.TYPE_TOTAL) + st.getSentBytesCount(net, StatsController.TYPE_TOTAL));
            o.put("photos", st.getReceivedBytesCount(net, StatsController.TYPE_PHOTOS) + st.getSentBytesCount(net, StatsController.TYPE_PHOTOS));
            o.put("videos", st.getReceivedBytesCount(net, StatsController.TYPE_VIDEOS) + st.getSentBytesCount(net, StatsController.TYPE_VIDEOS));
            o.put("voice", st.getReceivedBytesCount(net, StatsController.TYPE_AUDIOS) + st.getSentBytesCount(net, StatsController.TYPE_AUDIOS));
            o.put("files", st.getReceivedBytesCount(net, StatsController.TYPE_FILES) + st.getSentBytesCount(net, StatsController.TYPE_FILES)
                + st.getReceivedBytesCount(net, StatsController.TYPE_MUSIC) + st.getSentBytesCount(net, StatsController.TYPE_MUSIC));
            o.put("messages", st.getReceivedBytesCount(net, StatsController.TYPE_MESSAGES) + st.getSentBytesCount(net, StatsController.TYPE_MESSAGES));
            o.put("calls", st.getReceivedBytesCount(net, StatsController.TYPE_CALLS) + st.getSentBytesCount(net, StatsController.TYPE_CALLS));
            return o;
        }

        @JavascriptInterface
        public void resetDataUsage() {
            AndroidUtilities.runOnUIThread(() -> {
                StatsController st = StatsController.getInstance(currentAccount);
                st.resetStats(StatsController.TYPE_MOBILE);
                st.resetStats(StatsController.TYPE_ROAMING);
                st.resetStats(StatsController.TYPE_WIFI);
            });
        }

        /** Auto-download and data settings (Lite mode lives here). */
        @JavascriptInterface
        public void openDataSettings() {
            AndroidUtilities.runOnUIThread(() -> presentFragment(new DataSettingsActivity()));
        }

        /** Power saving: animations and effects. */
        @JavascriptInterface
        public void openPowerSaving() {
            AndroidUtilities.runOnUIThread(() -> presentFragment(new LiteModeSettingsActivity()));
        }

        @JavascriptInterface
        public String appVersion() {
            return BuildVars.BUILD_VERSION_STRING;
        }
    }
}
