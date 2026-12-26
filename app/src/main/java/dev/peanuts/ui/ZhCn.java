package dev.peanuts.ui;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ReplacementSpan;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.widget.EditText;
import android.widget.TextView;

import java.io.InputStream;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Runtime Simplified Chinese UI translator.
 * <p>
 * Runs post-layout (via OnPreDrawListener) so upstream controllers like SettingsPage.lay() and
 * GamePage.lay() keep inspecting original English row titles for categorization and icons.
 * Direct hooks in Sheet, Pop, Toasts, Popups, and notifications handle dialogs, overlays, and system alerts.
 */
public final class ZhCn {
    private ZhCn() {}

    private static volatile boolean loaded;
    private static final WeakHashMap<TextView, CharSequence> LAST_TEXT = new WeakHashMap<>();
    private static final WeakHashMap<TextView, CharSequence> LAST_HINT = new WeakHashMap<>();
    private static final Set<View> WATCHED = Collections.newSetFromMap(new WeakHashMap<>());

    /** Installs the Chinese dictionary and Activity lifecycle hooks. Call once from NxApp.onCreate(). */
    public static void install(Application app) {
        if (!loaded) {
            try (InputStream in = app.getAssets().open("i18n/zh_cn.tsv")) {
                ZhCnCore.load(in);
                loaded = true;
            } catch (Exception ignored) {
                // Keep English if asset fails to open
            }
        }
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityCreated(Activity a, Bundle b) {}
            @Override public void onActivityStarted(Activity a) { watchWindow(a.getWindow()); }
            @Override public void onActivityResumed(Activity a) {
                watchWindow(a.getWindow());
                Window w = a.getWindow();
                if (w != null && w.getDecorView() != null) translateTree(w.getDecorView());
            }
            @Override public void onActivityPaused(Activity a) {}
            @Override public void onActivityStopped(Activity a) {}
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
            @Override public void onActivityDestroyed(Activity a) {}
        });
    }

    /** Translates a plain string. */
    public static String tr(String s) { return ZhCnCore.tr(s); }

    /** Translates a CharSequence while preserving Spanned spans (including PUi.joined's Bar spans). */
    public static CharSequence tr(CharSequence cs) {
        if (cs == null || cs.length() == 0) return cs;
        if (!(cs instanceof Spanned)) {
            String raw = cs.toString();
            String out = ZhCnCore.tr(raw);
            return out.equals(raw) ? cs : out;
        }
        Spanned sp = (Spanned) cs;
        ReplacementSpan[] reps = sp.getSpans(0, sp.length(), ReplacementSpan.class);
        if (reps == null || reps.length == 0) {
            String raw = cs.toString();
            String out = ZhCnCore.tr(raw);
            if (out.equals(raw)) return cs;
            return out;
        }
        // Preserve ReplacementSpan boundaries (such as PUi.joined's thin vertical separator bars)
        int len = sp.length();
        SpannableStringBuilder out = new SpannableStringBuilder(sp);
        boolean changed = false;
        int[] starts = new int[reps.length];
        int[] ends = new int[reps.length];
        for (int i = 0; i < reps.length; i++) {
            starts[i] = sp.getSpanStart(reps[i]);
            ends[i] = sp.getSpanEnd(reps[i]);
        }
        for (int i = 1; i < reps.length; i++) {
            int ks = starts[i], ke = ends[i];
            int j = i - 1;
            while (j >= 0 && starts[j] < ks) {
                starts[j + 1] = starts[j];
                ends[j + 1] = ends[j];
                j--;
            }
            starts[j + 1] = ks;
            ends[j + 1] = ke;
        }
        int segEnd = len;
        for (int i = 0; i <= reps.length; i++) {
            int segStart = i < reps.length ? ends[i] : 0;
            if (segStart < segEnd) {
                String part = out.subSequence(segStart, segEnd).toString();
                String trPart = ZhCnCore.tr(part);
                if (!trPart.equals(part)) {
                    out.replace(segStart, segEnd, trPart);
                    changed = true;
                }
            }
            if (i < reps.length) segEnd = Math.min(segEnd, starts[i]);
        }
        return changed ? out : cs;
    }

    /** Translates an array of dialog items. */
    public static CharSequence[] trArray(CharSequence[] items) {
        if (items == null) return null;
        CharSequence[] out = new CharSequence[items.length];
        for (int i = 0; i < items.length; i++) out[i] = tr(items[i]);
        return out;
    }

    /** Attaches a deduplicated OnPreDrawListener to translate all text in a window (Activity, Dialog, or Presentation). */
    public static void watchWindow(Window w) {
        if (w == null) return;
        watchView(w.getDecorView());
    }

    /** Attaches a deduplicated OnPreDrawListener to translate all text under a detached root (such as a PopupWindow card). */
    public static void watchView(final View root) {
        if (root == null || WATCHED.contains(root)) return;
        WATCHED.add(root);
        root.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                translateTree(root);
                return true;
            }
        });
    }

    /** Recursively translates visible TextViews/Buttons/Hints under root, memoized per view. */
    public static void translateTree(View root) {
        if (root == null) return;
        if (root instanceof TextView) {
            TextView tv = (TextView) root;
            if (tv instanceof EditText) {
                CharSequence hint = tv.getHint();
                if (hint != null && hint.length() > 0) {
                    CharSequence prev = LAST_HINT.get(tv);
                    if (prev != hint && (prev == null || !hint.toString().equals(prev.toString()))) {
                        CharSequence th = tr(hint);
                        if (!th.toString().equals(hint.toString())) {
                            tv.setHint(th);
                            LAST_HINT.put(tv, th);
                        } else {
                            LAST_HINT.put(tv, hint);
                        }
                    }
                }
            } else {
                CharSequence cur = tv.getText();
                if (cur != null && cur.length() > 0) {
                    CharSequence prev = LAST_TEXT.get(tv);
                    if (prev != cur && (prev == null || !cur.toString().equals(prev.toString()))) {
                        // Skip selectable technical details/logs
                        String s = cur.toString();
                        if (tv.isTextSelectable() && (s.contains("[RED]") || s.contains("[vk]") || s.contains("/storage/") || s.contains("code "))) {
                            LAST_TEXT.put(tv, cur);
                        } else {
                            CharSequence trText = tr(cur);
                            if (!trText.toString().equals(s)) {
                                tv.setText(trText);
                                LAST_TEXT.put(tv, trText);
                            } else {
                                LAST_TEXT.put(tv, cur);
                            }
                        }
                    }
                }
            }
        }
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0, n = vg.getChildCount(); i < n; i++) {
                translateTree(vg.getChildAt(i));
            }
        }
    }
}
