package com.example.activitytrack;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import com.google.android.material.color.MaterialColors;
import java.util.Locale;

// Small hand-drawn bar chart (distance in km per day)
public class BarChartView extends View {

    private double[] values = new double[0];
    private String[] labels = new String[0];
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public BarChartView(Context context) {
        this(context, null);
    }

    public BarChartView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public BarChartView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        int primary = MaterialColors.getColor(context, androidx.appcompat.R.attr.colorPrimary, Color.BLUE);

        int onSurface = MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnSurface, Color.DKGRAY);

        barPaint.setColor(primary);
        textPaint.setColor(onSurface);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12, getResources().getDisplayMetrics()));
        axisPaint.setColor(onSurface);
        axisPaint.setAlpha(60);
        axisPaint.setStrokeWidth(2f);
    }

    public void setData(double[] values, String[] labels) {
        this.values = values;
        this.labels = labels;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (values.length == 0) {

            return;
        }

        float w = getWidth();
        float h = getHeight();
        float margin = textPaint.getTextSize()*1.6f;
        float chartH = h - 2 * margin;
        float baseY = margin + chartH;

        double max = 0;
        for (double v : values) {
            max = Math.max(max, v);
        }
        if (max == 0) {
            max = 1;
        }

        float slot = w / values.length;
        float barW = slot * 0.6f;

        for (int i = 0; i < values.length; i++) {
            float cx = slot * i + slot / 2;
            float barH = (float) (values[i] / max * chartH);
            float top = baseY - barH;

            canvas.drawRect(cx - barW/2, top, cx+barW/2,baseY,barPaint);

            if (values[i] > 0) {
                canvas.drawText(String.format(Locale.getDefault(), "%.1f", values[i] / 1000.0), cx,
                        top - 8, textPaint);
            }
            canvas.drawText(labels[i], cx, baseY + margin * 0.8f, textPaint);
        }
        canvas.drawLine(0, baseY, w, baseY, axisPaint);
    }
}