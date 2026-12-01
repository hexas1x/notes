package com.hexas1x.notes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;

/** Простой холст для рисования от руки, как в «набросках» Material 3. */
public class DrawingView extends View {

    private static final int MAX_HISTORY = 24;

    private Bitmap bitmap;
    private Canvas canvas;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int strokeColor = Color.BLACK;
    private float strokeWidth = 8f;
    private boolean eraser;

    private float lastX;
    private float lastY;

    private final Deque<Bitmap> undoStack = new ArrayDeque<>();
    private final Deque<Bitmap> redoStack = new ArrayDeque<>();

    public DrawingView(Context context) {
        this(context, null);
    }

    public DrawingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setColor(strokeColor);
        paint.setStrokeWidth(strokeWidth);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) return;
        Bitmap created = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        if (bitmap != null) {
            canvas = new Canvas(created);
            canvas.drawBitmap(bitmap, 0, 0, null);
            bitmap.recycle();
        }
        bitmap = created;
        canvas = new Canvas(bitmap);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas target) {
        super.onDraw(target);
        if (bitmap != null) target.drawBitmap(bitmap, 0, 0, bitmapPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (bitmap == null) return false;
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pushUndo();
                redoStack.clear();
                lastX = x;
                lastY = y;
                applyStroke(x, y, x, y);
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                applyStroke(lastX, lastY, x, y);
                lastX = x;
                lastY = y;
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private void applyStroke(float fromX, float fromY, float toX, float toY) {
        Paint p = new Paint(paint);
        if (eraser) {
            p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        }
        if (fromX == toX && fromY == toY) {
            canvas.drawPoint(fromX, fromY, p);
        } else {
            canvas.drawLine(fromX, fromY, toX, toY, p);
        }
    }

    public void setStrokeColor(int color) {
        strokeColor = color;
        paint.setColor(color);
    }

    public int getStrokeColor() {
        return strokeColor;
    }

    public void setStrokeWidth(float px) {
        strokeWidth = px;
        paint.setStrokeWidth(px);
    }

    public float getStrokeWidth() {
        return strokeWidth;
    }

    public void setEraser(boolean eraser) {
        this.eraser = eraser;
    }

    public boolean isEraser() {
        return eraser;
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public void undo() {
        if (bitmap == null || undoStack.isEmpty()) return;
        redoStack.push(copy(bitmap));
        restore(undoStack.pop());
    }

    public void redo() {
        if (bitmap == null || redoStack.isEmpty()) return;
        undoStack.push(copy(bitmap));
        restore(redoStack.pop());
    }

    public void clearCanvas() {
        if (bitmap == null) return;
        pushUndo();
        redoStack.clear();
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
        invalidate();
    }

    private void restore(Bitmap snapshot) {
        if (bitmap == null) return;
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
        canvas.drawBitmap(snapshot, 0, 0, null);
        snapshot.recycle();
        invalidate();
    }

    private void pushUndo() {
        if (bitmap == null) return;
        undoStack.push(copy(bitmap));
        while (undoStack.size() > MAX_HISTORY) {
            Bitmap old = undoStack.pollLast();
            if (old != null) old.recycle();
        }
    }

    private static Bitmap copy(Bitmap source) {
        return source.copy(Bitmap.Config.ARGB_8888, true);
    }

    /** Сохранить текущий холст как PNG с прозрачным фоном. */
    public boolean savePng(File out) {
        if (bitmap == null) return false;
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(out);
            return bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
        } catch (IOException e) {
            return false;
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException ignored) {
                }
            }
        }
    }
}
