package tw.local.quicktextsave;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

public final class MainActivity extends Activity {
    private static final int BLUE = 0xff225cdf;
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private LargeTextEditText editor;
    private Button download;
    private boolean saving;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Window window = getWindow();
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setFitsSystemWindows(true);
        page.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xffedf3ff, 0xfff7f9fe, 0xfff1f5fc}));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageDrawable(icon(false));
        header.addView(logo, dp(36), dp(38));
        TextView title = label("快存 TXT", 23, 0xff14213a);
        title.setPadding(dp(11), 0, 0, 0);
        header.addView(title, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1));
        header.addView(label("UTF-8 BOM", 12, 0xff516787));
        page.addView(header, row(WRAP_CONTENT, 21, 21, 0));

        editor = new LargeTextEditText(this, this::refreshButton);
        StateListDrawable field = new StateListDrawable();
        field.addState(new int[]{android.R.attr.state_focused}, box(Color.WHITE, 19, 0xff7098ff));
        field.addState(new int[0], box(Color.WHITE, 19, 0xffd9e1ef));
        editor.setBackground(field);
        editor.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout.LayoutParams space = row(0, 18, 22, 0);
        space.weight = 1;
        page.addView(editor, space);

        download = new Button(this);
        download.setText("下載");
        download.setTextSize(18);
        download.setTextColor(Color.WHITE);
        download.setTypeface(Typeface.DEFAULT_BOLD);
        download.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),
                box(BLUE, 28, 0), null));
        download.setPadding(0, 0, 0, 0);
        download.setMinHeight(dp(56));
        download.setGravity(Gravity.CENTER);
        Drawable arrow = icon(true);
        arrow.setBounds(0, 0, dp(23), dp(23));
        download.setCompoundDrawables(arrow, null, null, null);
        download.setCompoundDrawablePadding(dp(9));
        download.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob) -> {
            int pad = Math.max(0, (r - l - dp(32)
                    - (int) Math.ceil(download.getPaint().measureText("下載"))) / 2 - dp(2));
            if (v.getPaddingLeft() != pad) v.setPadding(pad, 0, pad, 0);
        });
        download.setOnClickListener(v -> save());
        page.addView(download, row(WRAP_CONTENT, 18, 16, 18));
        setContentView(page);
    }

    private int dp(int units) {
        return Math.round(units * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams row(int height, int side, int top, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(MATCH_PARENT, height);
        p.setMargins(dp(side), dp(top), dp(side), dp(bottom));
        return p;
    }

    private TextView label(String text, int size, int color) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    private GradientDrawable box(int fill, int radius, int border) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radius));
        if (border != 0) d.setStroke(dp(1), border);
        return d;
    }

    private Drawable icon(boolean arrow) {
        int w = arrow ? 24 : 36, h = arrow ? 24 : 38;
        Bitmap image = Bitmap.createBitmap(dp(w), dp(h), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(image);
        c.scale((float) dp(w) / w, (float) dp(h) / h);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (!arrow) {
            p.setColor(0xffa8c5ff);
            c.save();
            c.rotate(-8, 14, 21);
            c.drawRoundRect(2, 6, 26, 36, 5, 5, p);
            c.restore();
            p.setColor(BLUE);
            c.drawRoundRect(7, 1, 34, 34, 5, 5, p);
            p.setColor(0xff91baff);
            c.drawRoundRect(25, 1, 34, 10, 2, 2, p);
        }
        p.setColor(Color.WHITE);
        p.setStrokeWidth(2);
        p.setStrokeCap(Paint.Cap.ROUND);
        c.drawLines(arrow ? new float[]{12,3,12,15, 7,10,12,15, 12,15,17,10,
                4,16,4,21, 4,21,20,21, 20,21,20,16}
                : new float[]{13,15,28,15, 13,20,28,20, 13,25,22,25}, p);
        return new BitmapDrawable(getResources(), image);
    }

    private void refreshButton() {
        boolean ready = !saving && !editor.pasting();
        download.setEnabled(ready);
        download.setAlpha(ready ? 1f : .55f);
    }

    private void save() {
        if (saving || editor.pasting()) return;
        saving = true;
        int length = editor.length();
        editor.setEnabled(false);
        refreshButton();
        IO.execute(() -> {
            boolean success = false;
            try {
                export(length);
                success = true;
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            } catch (IOException | ExecutionException | RuntimeException error) {
                // 不記錄正文、檔名或可能包含私人路徑的例外訊息。
            } finally {
                String message = success ? "已存至下載資料夾" : "下載失敗，請檢查可用空間後重試";
                ui.post(() -> {
                    if (isDestroyed()) return;
                    saving = false;
                    editor.setEnabled(true);
                    refreshButton();
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    // 背景端一次只取一批。讀取 Editable 必須回到主執行緒，主執行緒不等待磁碟。
    private int readBlock(int pos, int length, char[] buffer)
            throws InterruptedException, ExecutionException {
        FutureTask<Integer> read = new FutureTask<>(() -> {
            if (editor.length() != length) throw new IOException();
            int n = Math.min(buffer.length, length - pos);
            editor.getText().getChars(pos, pos + n, buffer, 0);
            if (pos + n < length && Character.isHighSurrogate(buffer[n - 1])) n--;
            return n;
        });
        ui.post(read);
        return read.get();
    }

    private static boolean isTrimSpace(char c) {
        return c == 0xfeff || Character.isSpaceChar(c) || (c >= 9 && c <= 13);
    }

    // 第一行末尾的空白若後面還有正文，須照原版保留；全文尾端空白才去掉。
    private String fileName(int length, char[] buffer)
            throws InterruptedException, ExecutionException {
        StringBuilder name = new StringBuilder(10);
        int confirmed = 0;
        boolean lineEnded = false;
        scan: for (int pos = 0; pos < length; ) {
            int n = readBlock(pos, length, buffer);
            for (int i = 0; i < n; i++) {
                char ch = buffer[i];
                boolean space = isTrimSpace(ch);
                if (name.length() == 0 && space) continue;
                if (ch == '\r' || ch == '\n') lineEnded = true;
                if (!lineEnded && name.length() < 10) {
                    if (name.length() == 9 && Character.isHighSurrogate(ch)) {
                        confirmed = 9;
                        break scan;
                    }
                    name.append("\\/:*?\"<>|".indexOf(ch) >= 0 || ch < 32 ? '_' : ch);
                }
                if (!space) confirmed = name.length();
                if ((lineEnded || name.length() == 10) && confirmed == name.length()) break scan;
            }
            pos += n;
        }
        name.setLength(confirmed);
        return "txt（UTF-8）" + (name.length() == 0 ? "data" : name.toString()) + ".txt";
    }

    private void export(int length) throws IOException, InterruptedException, ExecutionException {
        char[] buffer = new char[32768];
        ContentResolver resolver = getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName(length, buffer));
        values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);
        // 每次要求新的項目，不查找或覆寫同名舊檔。
        Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri == null) throw new IOException();
        boolean published = false;
        try {
            OutputStream stream = resolver.openOutputStream(uri);
            if (stream == null) throw new IOException();
            try (Writer out = new OutputStreamWriter(stream, StandardCharsets.UTF_8.newEncoder())) {
                out.write(0xfeff);
                for (int pos = 0; pos < length; ) {
                    int n = readBlock(pos, length, buffer);
                    out.write(buffer, 0, n);
                    pos += n;
                }
            }
            values.clear();
            values.put(MediaStore.MediaColumns.IS_PENDING, 0);
            published = resolver.update(uri, values, null, null) == 1;
            if (!published) throw new IOException();
        } finally {
            if (!published) resolver.delete(uri, null, null);
        }
    }
}
