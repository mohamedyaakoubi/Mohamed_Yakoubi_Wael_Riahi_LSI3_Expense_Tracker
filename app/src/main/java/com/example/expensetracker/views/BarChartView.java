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

/** Graphique en barres groupées : revenus (vert) et dépenses (rouge) par mois. */
public class BarChartView extends View {

    private String[] labels = new String[0];
    private float[] income = new float[0];
    private float[] expense = new float[0];

    private final Paint incomePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint expensePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bar = new RectF();
    private final float density;

    public BarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        incomePaint.setColor(ContextCompat.getColor(context, R.color.income));
        expensePaint.setColor(ContextCompat.getColor(context, R.color.expense));
        labelPaint.setColor(ContextCompat.getColor(context, R.color.text_secondary));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12, getResources().getDisplayMetrics()));
        axisPaint.setColor(ContextCompat.getColor(context, R.color.surface_variant));
        axisPaint.setStrokeWidth(density);
    }

    public void setData(String[] labels, float[] income, float[] expense) {
        this.labels = labels;
        this.income = income;
        this.expense = expense;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int count = labels.length;
        float labelSpace = 24 * density;
        float chartBottom = getHeight() - labelSpace;
        canvas.drawLine(0, chartBottom, getWidth(), chartBottom, axisPaint);
        if (count == 0) return;

        float max = 0;
        for (int i = 0; i < count; i++) {
            max = Math.max(max, Math.max(income[i], expense[i]));
        }
        float groupWidth = getWidth() / (float) count;
        float barWidth = groupWidth * 0.28f;
        float radius = 4 * density;
        float chartHeight = chartBottom - 8 * density;

        for (int i = 0; i < count; i++) {
            float center = groupWidth * i + groupWidth / 2f;
            if (max > 0) {
                float hIncome = income[i] / max * chartHeight;
                float hExpense = expense[i] / max * chartHeight;
                bar.set(center - barWidth - 2 * density, chartBottom - hIncome, center - 2 * density, chartBottom);
                canvas.drawRoundRect(bar, radius, radius, incomePaint);
                bar.set(center + 2 * density, chartBottom - hExpense, center + barWidth + 2 * density, chartBottom);
                canvas.drawRoundRect(bar, radius, radius, expensePaint);
            }
            canvas.drawText(labels[i], center, getHeight() - 6 * density, labelPaint);
        }
    }
}
