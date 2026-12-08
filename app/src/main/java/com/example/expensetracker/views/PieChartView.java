package com.example.expensetracker.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.expensetracker.R;

/** Graphique en anneau dessiné à la main avec Canvas (aucune bibliothèque externe). */
public class PieChartView extends View {

    private float[] values = new float[0];
    private int[] colors = new int[0];
    private String centerText = "";
    private String emptyText = "";

    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    public PieChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        arcPaint.setStyle(Paint.Style.STROKE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        textPaint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 15, getResources().getDisplayMetrics()));
        emptyText = context.getString(R.string.no_data);
    }

    public void setData(float[] values, int[] colors, String centerText) {
        this.values = values;
        this.colors = colors;
        this.centerText = centerText;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float size = Math.min(getWidth(), getHeight());
        float stroke = size * 0.16f;
        float left = (getWidth() - size) / 2f + stroke / 2f;
        float top = (getHeight() - size) / 2f + stroke / 2f;
        oval.set(left, top, left + size - stroke, top + size - stroke);
        arcPaint.setStrokeWidth(stroke);

        float total = 0;
        for (float v : values) total += v;

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f - (textPaint.descent() + textPaint.ascent()) / 2f;

        if (total <= 0) {
            arcPaint.setColor(ContextCompat.getColor(getContext(), R.color.surface_variant));
            canvas.drawArc(oval, 0, 360, false, arcPaint);
            canvas.drawText(emptyText, cx, cy, textPaint);
            return;
        }

        float start = -90;
        for (int i = 0; i < values.length; i++) {
            float sweep = values[i] / total * 360f;
            arcPaint.setColor(colors[i % colors.length]);
            canvas.drawArc(oval, start, sweep, false, arcPaint);
            start += sweep;
        }
        canvas.drawText(centerText, cx, cy, textPaint);
    }
}
