package cm.supptic.quizmaster.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import androidx.core.content.ContextCompat;
import cm.supptic.quizmaster.R;

/** Anneau de score : piste claire, arc de réussite, pourcentage au centre. */
public class CircleScoreView extends View {
    private double percentage;
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public CircleScoreView(Context context) {
        super(context);
        init(context);
    }

    public CircleScoreView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(28f);
        trackPaint.setColor(ContextCompat.getColor(context, R.color.qm_surface_variant));
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(28f);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        arcPaint.setColor(ContextCompat.getColor(context, R.color.qm_success));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(ContextCompat.getColor(context, R.color.qm_on_background));
    }

    public void setPercentage(double value) {
        percentage = Math.max(0, Math.min(100, value));
        arcPaint.setColor(ContextCompat.getColor(getContext(),
                percentage >= 50 ? R.color.qm_success : R.color.qm_warning));
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float inset = 24f;
        RectF box = new RectF(inset, inset, getWidth() - inset, getHeight() - inset);
        canvas.drawArc(box, 0, 360, false, trackPaint);
        float sweep = (float) (360 * percentage / 100.0);
        if (sweep > 0) canvas.drawArc(box, -90, sweep, false, arcPaint);
        textPaint.setTextSize(getWidth() * 0.24f);
        textPaint.setFakeBoldText(true);
        float cy = getHeight() / 2f - (textPaint.descent() + textPaint.ascent()) / 2f;
        canvas.drawText(Math.round((float) percentage) + "%", getWidth() / 2f, cy, textPaint);
    }
}
