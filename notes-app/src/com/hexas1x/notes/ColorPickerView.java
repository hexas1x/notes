package com.hexas1x.notes;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/**
 * Интерактивный мини-холст выбора цвета.
 *
 * Квадрат saturation/value + вертикальная hue-шкала. Вместе они покрывают
 * весь RGB-диапазон; можно тыкать пальцем или водить. Дополнительно снаружи
 * доступны текстовые HEX и RGB(r,g,b).
 */
public class ColorPickerView extends View {
    public interface OnColorChangedListener {
        void onColorChanged(int color, boolean committed);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint overlay = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint marker = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF square = new RectF();
    private final RectF hueBar = new RectF();
    private final float[] hsv = new float[]{0f, 1f, 1f};

    private OnColorChangedListener listener;
    private boolean draggingSquare;
    private boolean draggingHue;
    private int hueBarWidth;

    public ColorPickerView(Context context) {
        this(context, null);
    }

    public ColorPickerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        // Ориентир — маленькая заливная точка, без крупного кольца за краем.
        marker.setStyle(Paint.Style.FILL);
        marker.setColor(Color.WHITE);
        hueBarWidth = Ui.dp(context, 28);
    }

    public void setOnColorChangedListener(OnColorChangedListener listener) {
        this.listener = listener;
    }

    public int getColor() {
        return Color.HSVToColor(hsv);
    }

    public void setColor(int color) {
        Color.colorToHSV(color | 0xFF000000, hsv);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = Ui.dp(getContext(), 220);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuild();
    }

    private void rebuild() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        int gap = Ui.dp(getContext(), 12);
        int sqRight = Math.max(1, w - hueBarWidth - gap);
        square.set(0, 0, sqRight, h);
        hueBar.set(sqRight + gap, 0, w, h);

        int hueColor = Color.HSVToColor(new float[]{hsv[0], 1f, 1f});
        paint.setShader(new LinearGradient(
                square.left, square.top, square.right, square.top,
                Color.WHITE, hueColor, Shader.TileMode.CLAMP));
        overlay.setShader(new LinearGradient(
                square.left, square.top, square.left, square.bottom,
                0x00000000, Color.BLACK, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (square.isEmpty()) rebuild();

        float radius = Ui.dp(getContext(), 14);
        // Квадрат: слева белый → чистый оттенок, сверху прозрачно → снизу чёрный.
        canvas.drawRoundRect(square, radius, radius, paint);
        canvas.drawRoundRect(square, radius, radius, overlay);

        // Hue-шкала: весь круг оттенков.
        Paint huePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        int[] hueColors = new int[]{
                0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF,
                0xFF0000FF, 0xFFFF00FF, 0xFFFF0000
        };
        huePaint.setShader(new LinearGradient(
                hueBar.left, hueBar.top, hueBar.left, hueBar.bottom,
                hueColors, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(hueBar, radius, radius, huePaint);

        // Маркер на квадрате.
        float markerRadius = Ui.dp(getContext(), 4);
        float mx = square.left + hsv[1] * square.width();
        float my = square.top + (1f - hsv[2]) * square.height();
        drawMarker(canvas, mx, my, markerRadius,
                square.left, square.top, square.right, square.bottom);

        // Маркер на hue-шкале.
        float hy = hueBar.top + (hsv[0] / 360f) * hueBar.height();
        drawMarker(canvas, hueBar.centerX(), hy, markerRadius,
                hueBar.left, hueBar.top, hueBar.right, hueBar.bottom);
    }

    /** Точка-ориентир: небольшая и строго внутри области. */
    private void drawMarker(Canvas canvas, float x, float y, float r,
                            float left, float top, float right, float bottom) {
        float cx = clamp(x, left + r, right - r);
        float cy = clamp(y, top + r, bottom - r);
        marker.setColor(ThemeManager.contrastOn(getColor()));
        canvas.drawCircle(cx, cy, r, marker);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        boolean inHue = x >= hueBar.left - Ui.dp(getContext(), 12);

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                draggingHue = inHue;
                draggingSquare = !inHue;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                update(x, y, false);
                return true;
            case MotionEvent.ACTION_MOVE:
                update(x, y, false);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                update(x, y, true);
                draggingHue = false;
                draggingSquare = false;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            default:
                return true;
        }
    }

    private void update(float x, float y, boolean committed) {
        if (draggingSquare && square.width() > 0 && square.height() > 0) {
            hsv[1] = clamp((x - square.left) / square.width());
            hsv[2] = clamp(1f - (y - square.top) / square.height());
        } else if (draggingHue && hueBar.height() > 0) {
            float hue = clamp((y - hueBar.top) / hueBar.height()) * 360f;
            hsv[0] = hue >= 360f ? 359.999f : hue;
        }
        rebuild();
        invalidate();
        if (listener != null) listener.onColorChanged(getColor(), committed);
    }

    private static float clamp(float v) {
        if (v < 0f) return 0f;
        if (v > 1f) return 1f;
        return v;
    }

    private static float clamp(float v, float min, float max) {
        if (max < min) return (min + max) * 0.5f;
        if (v < min) return min;
        if (v > max) return max;
        return v;
    }
}
