package com.hexas1x.notes;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.widget.EditText;

/**
 * EditText, который сам следит за цветом курсора.
 *
 * Прошивка может пересоздать системный курсор после фокуса и вернуть
 * colorControlActivated из темы. Поэтому цвет проверяется прямо перед
 * отрисовкой, а не только один раз после inflate.
 */
public class AccentEditText extends EditText {

    public AccentEditText(Context context) {
        super(context);
    }

    public AccentEditText(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public AccentEditText(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        ThemeManager.keepCursorAccent(this);
        super.onDraw(canvas);
    }
}
