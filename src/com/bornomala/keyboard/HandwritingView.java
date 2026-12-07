package com.bornomala.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Drawing surface for handwriting input: one character at a time. */
public class HandwritingView extends View {

    public interface Listener {
        void onStroke(List<String> candidates);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final List<double[]> points = new ArrayList<double[]>();
    private Listener listener;
    private int inkColor = 0xFF263238;
    private int guideColor = 0xFFB0BEC5;

    public HandwritingView(Context ctx) {
        super(ctx);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(7f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        guidePaint.setStyle(Paint.Style.STROKE);
        guidePaint.setStrokeWidth(1.5f);
    }

    public void setListener(Listener l) { this.listener = l; }

    public void setColors(int ink, int guide) {
        inkColor = ink;
        guideColor = guide;
        invalidate();
    }

    public void clear() {
        path.reset();
        points.clear();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        guidePaint.setColor(guideColor);
        // Baseline + midline guides.
        canvas.drawLine(0, getHeight() * 0.78f, getWidth(),
                getHeight() * 0.78f, guidePaint);
        canvas.drawLine(0, getHeight() * 0.30f, getWidth(),
                getHeight() * 0.30f, guidePaint);
        paint.setColor(inkColor);
        canvas.drawPath(path, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                path.reset();
                points.clear();
                path.moveTo(x, y);
                points.add(new double[]{x, y});
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                path.lineTo(x, y);
                points.add(new double[]{x, y});
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                if (listener != null && points.size() >= 4) {
                    double[][] raw = points.toArray(new double[points.size()][]);
                    listener.onStroke(Handwriting.recognize(raw, 5));
                }
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }
}
