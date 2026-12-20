package tw.local.quicktextsave;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.Editable;
import android.text.InputType;
import android.view.Gravity;
import android.view.inputmethod.BaseInputConnection;
import android.widget.EditText;
import android.widget.Toast;

final class LargeTextEditText extends EditText {
    private static final int BATCH = 4096;
    private final Paint rule = new Paint();
    private final Runnable updateControls;
    private final Runnable nextBatch = this::insertBatch;
    private CharSequence source;
    private int offset, start, end;

    LargeTextEditText(Context context, Runnable updateControls) {
        super(context);
        this.updateControls = updateControls;
        setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        setGravity(Gravity.TOP | Gravity.START);
        setHorizontallyScrolling(false);
        setVerticalScrollBarEnabled(true);
        // 不把長文放進 Activity 的狀態交易或自動填入資料。
        setSaveEnabled(false);
        setImportantForAutofill(IMPORTANT_FOR_AUTOFILL_NO);
        setHint("在這裡輸入或貼上文字…");
        setHintTextColor(0xff748197);
        setTextColor(0xff18253c);
        setTextSize(17);
        setLineSpacing(Math.max(0, 32 * getResources().getDisplayMetrics().density
                - getPaint().getFontSpacing()), 1);
        rule.setColor(0xffedf1f7);
    }

    @Override protected void onDraw(Canvas canvas) {
        int height = Math.max(1, getLineHeight());
        int top = getScrollY() + getPaddingTop();
        for (int y = top + height - getScrollY() % height;
                y < getScrollY() + getHeight() - getPaddingBottom(); y += height) {
            canvas.drawLine(0, y, getWidth(), y, rule);
        }
        super.onDraw(canvas);
    }

    boolean pasting() {
        return source != null;
    }

    @Override public boolean onTextContextMenuItem(int id) {
        if (!isEnabled() || pasting()) return false;
        if (id != android.R.id.paste && id != android.R.id.pasteAsPlainText) {
            return super.onTextContextMenuItem(id);
        }

        CharSequence text;
        try {
            ClipData clip = getContext().getSystemService(ClipboardManager.class).getPrimaryClip();
            if (clip != null && clip.getItemCount() > 1) {
                return warn("剪貼簿有多個項目，請逐項貼上。");
            }
            text = clip == null || clip.getItemCount() == 0 ? null : clip.getItemAt(0).getText();
        } catch (RuntimeException error) {
            return warn("無法讀取剪貼簿，請重新複製。");
        }
        if (text == null || text.length() == 0) return warn("剪貼簿沒有可貼上的文字。");

        Editable body = getText();
        BaseInputConnection.removeComposingSpans(body);
        int a = getSelectionStart(), b = getSelectionEnd();
        start = Math.min(a, b);
        end = Math.max(a, b);
        if (start < 0) start = end = body.length();
        source = text;
        offset = 0;
        if (text.length() > BATCH) {
            setEnabled(false);
            updateControls.run();
        }
        insertBatch();
        return true;
    }

    private void insertBatch() {
        int limit = offset + Math.min(BATCH, source.length() - offset);
        if (limit < source.length() && Character.isSurrogatePair(
                source.charAt(limit - 1), source.charAt(limit))) limit--;

        // 僅複製本批純文字，避免帶入來源格式或每幀複製全文。
        String part = source.subSequence(offset, limit).toString();
        Editable body = getText();
        if (offset == 0) body.replace(start, end, part);
        else body.insert(start, part);
        start += part.length();
        offset = limit;
        if (offset < source.length()) {
            postOnAnimation(nextBatch);
        } else {
            source = null;
            if (!isEnabled()) setEnabled(true);
            setSelection(start);
            updateControls.run();
        }
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (pasting()) postOnAnimation(nextBatch);
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(nextBatch);
        super.onDetachedFromWindow();
    }

    private boolean warn(String message) {
        Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        return true;
    }
}
