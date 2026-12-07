package com.bornomala.keyboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * The keyboard surface: draws keys, handles taps, long-press alternatives,
 * backspace repeat, and glide (swipe) typing with a visible trail.
 */
public class KeyboardView extends View {

    public interface Listener {
        void onKey(Layouts.Key key);
        void onLongPressKey(Layouts.Key key);
        /** Finger slid across letter keys; path = key labels passed over. */
        void onGlide(String path);
        /** Horizontal swipe on the spacebar: move the text cursor. */
        void onSpaceSwipe(int steps);
    }

    private List<List<Layouts.Key>> rows = new ArrayList<List<Layouts.Key>>();
    private Prefs.Theme theme;
    private Bitmap photoBg;
    private Listener listener;
    private boolean glideEnabled = true;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path trail = new Path();

    private Layouts.Key pressedKey;
    private float downX, downY;
    private long downTime;
    private boolean longPressFired;
    private boolean gliding;
    private final StringBuilder glidePath = new StringBuilder();
    private Layouts.Key lastGlideKey;
    private float spaceSwipeAccum;
    private boolean spaceSwiped;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable longPressRunnable = new Runnable() {
        public void run() {
            if (pressedKey == null || gliding) return;
            if (pressedKey.action == Layouts.ACT_BACKSPACE) {
                longPressFired = true;
                if (listener != null) listener.onKey(pressedKey);
                handler.postDelayed(this, 60);
            } else if (pressedKey.alt != null) {
                longPressFired = true;
                if (listener != null) listener.onLongPressKey(pressedKey);
                invalidate();
            }
        }
    };

    public KeyboardView(Context ctx) {
        super(ctx);
        textPaint.setTextAlign(Paint.Align.CENTER);
        hintPaint.setTextAlign(Paint.Align.RIGHT);
    }

    public void setListener(Listener l) { this.listener = l; }
    public void setGlideEnabled(boolean enabled) { this.glideEnabled = enabled; }

    public void setLayout(List<List<Layouts.Key>> rows, Prefs.Theme theme, Bitmap photoBg) {
        this.rows = rows;
        this.theme = theme;
        this.photoBg = photoBg;
        requestLayout();
        invalidate();
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        float rowH = dp(54);
        int height = (int) (rowH * Math.max(1, rows.size()) + dp(6));
        setMeasuredDimension(width, height);
    }

    private void layoutKeys() {
        float width = getWidth();
        float pad = dp(3);
        float rowH = (getHeight() - dp(6)) / Math.max(1, rows.size());
        for (int r = 0; r < rows.size(); r++) {
            List<Layouts.Key> row = rows.get(r);
            float totalWeight = 0;
            for (Layouts.Key k : row) totalWeight += k.weight;
            float x = pad;
            float usable = width - pad * 2;
            for (Layouts.Key k : row) {
                float w = usable * k.weight / totalWeight;
                k.left = x;
                k.right = x + w;
                k.top = dp(3) + r * rowH;
                k.bottom = k.top + rowH;
                x += w;
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (theme == null) return;
        layoutKeys();

        if (photoBg != null && !photoBg.isRecycled()) {
            // Centre-crop the photo to fill the keyboard area.
            float scale = Math.max((float) getWidth() / photoBg.getWidth(),
                    (float) getHeight() / photoBg.getHeight());
            float w = photoBg.getWidth() * scale;
            float h = photoBg.getHeight() * scale;
            rect.set((getWidth() - w) / 2f, (getHeight() - h) / 2f,
                    (getWidth() + w) / 2f, (getHeight() + h) / 2f);
            paint.setAlpha(255);
            canvas.drawBitmap(photoBg, null, rect, paint);
            // Soft overlay so keys stay readable on any photo.
            paint.setColor(theme.dark ? 0x66000000 : 0x4DFFFFFF);
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
        } else {
            canvas.drawColor(theme.bg);
        }

        float gap = dp(3);
        float radius = dp(8);
        for (List<Layouts.Key> row : rows) {
            for (Layouts.Key k : row) {
                if (k.label.length() == 0) continue; // spacer
                rect.set(k.left + gap / 2, k.top + gap / 2,
                        k.right - gap / 2, k.bottom - gap / 2);
                int color;
                if (k == pressedKey && !gliding) color = theme.keyPressed;
                else if (k.accent) color = theme.accent;
                else if (k.special) color = theme.keySpecial;
                else color = theme.keyBg;
                paint.setColor(color);
                paint.setAlpha(photoBg != null ? 215 : 255);
                canvas.drawRoundRect(rect, radius, radius, paint);
                paint.setAlpha(255);

                boolean big = k.label.length() <= 2;
                textPaint.setColor(k.accent ? theme.accentText : theme.text);
                textPaint.setTextSize(dp(big ? 19 : 13));
                float cy = rect.centerY()
                        - (textPaint.descent() + textPaint.ascent()) / 2f;
                canvas.drawText(k.label, rect.centerX(), cy, textPaint);

                if (k.alt != null && k.alt.length() <= 2) {
                    hintPaint.setColor(theme.hint);
                    hintPaint.setTextSize(dp(9));
                    canvas.drawText(k.alt, rect.right - dp(4), rect.top + dp(11), hintPaint);
                }
            }
        }

        if (gliding) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(4));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(theme.accent);
            paint.setAlpha(170);
            canvas.drawPath(trail, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha(255);
        }
    }

    private Layouts.Key keyAt(float x, float y) {
        for (List<Layouts.Key> row : rows) {
            for (Layouts.Key k : row) {
                if (k.label.length() > 0 && k.contains(x, y)) return k;
            }
        }
        return null;
    }

    private boolean isGlideKey(Layouts.Key k) {
        return k != null && k.action == Layouts.ACT_NONE
                && k.output != null && k.output.length() == 1
                && !Character.isDigit(k.output.charAt(0));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                layoutKeys();
                pressedKey = keyAt(x, y);
                downX = x;
                downY = y;
                downTime = System.currentTimeMillis();
                longPressFired = false;
                gliding = false;
                spaceSwipeAccum = 0;
                spaceSwiped = false;
                glidePath.setLength(0);
                lastGlideKey = null;
                trail.reset();
                trail.moveTo(x, y);
                if (pressedKey != null) {
                    handler.postDelayed(longPressRunnable, 380);
                }
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                // Spacebar cursor control: horizontal swipe moves cursor.
                if (pressedKey != null
                        && pressedKey.action == Layouts.ACT_SPACE) {
                    float dx = x - downX;
                    float stepPx = dp(22);
                    int steps = (int) (dx / stepPx);
                    int prevSteps = (int) (spaceSwipeAccum / stepPx);
                    if (steps != prevSteps) {
                        spaceSwiped = true;
                        handler.removeCallbacks(longPressRunnable);
                        if (listener != null) {
                            listener.onSpaceSwipe(steps - prevSteps);
                        }
                    }
                    spaceSwipeAccum = dx;
                    return true;
                }
                trail.lineTo(x, y);
                float dist = (float) Math.hypot(x - downX, y - downY);
                if (glideEnabled && !longPressFired && dist > dp(28)
                        && isGlideKey(pressedKey)) {
                    if (!gliding) {
                        gliding = true;
                        handler.removeCallbacks(longPressRunnable);
                        glidePath.append(pressedKey.output);
                        lastGlideKey = pressedKey;
                    }
                    Layouts.Key k = keyAt(x, y);
                    if (isGlideKey(k) && k != lastGlideKey) {
                        glidePath.append(k.output);
                        lastGlideKey = k;
                    }
                }
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_UP: {
                handler.removeCallbacks(longPressRunnable);
                Layouts.Key upKey = keyAt(x, y);
                if (gliding) {
                    if (listener != null && glidePath.length() >= 2) {
                        listener.onGlide(glidePath.toString());
                    }
                } else if (!longPressFired && !spaceSwiped && pressedKey != null) {
                    // Accept the key under the finger on release if it is
                    // the same key or a neighbour slide of a few pixels.
                    Layouts.Key target = upKey != null ? upKey : pressedKey;
                    if (listener != null) listener.onKey(target);
                }
                pressedKey = null;
                gliding = false;
                glidePath.setLength(0);
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_CANCEL: {
                handler.removeCallbacks(longPressRunnable);
                pressedKey = null;
                gliding = false;
                glidePath.setLength(0);
                invalidate();
                return true;
            }
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        handler.removeCallbacks(longPressRunnable);
        super.onDetachedFromWindow();
    }
}
