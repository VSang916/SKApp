package com.example.fittrack;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class GanttChartView extends View {

    private Paint barPaint;
    private Paint textPaint;
    private List<GanttTask> tasks = new ArrayList<>();

    public GanttChartView(Context context) {
        super(context);
        init();
    }

    public GanttChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        barPaint.setColor(Color.parseColor("#FF6200EE"));
        barPaint.setStyle(Paint.Style.FILL);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(36f);
    }

    public void setTasks(List<GanttTask> tasks) {
        this.tasks = tasks;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int barHeight = 60;
        int padding = 20;
        int y = padding;

        for (GanttTask task : tasks) {
            int startX = (int) (task.startPercent * width);
            int endX = (int) (task.endPercent * width);
            canvas.drawRect(startX, y, endX, y + barHeight, barPaint);
            canvas.drawText(task.name, startX + 10, y + barHeight / 2 + 12, textPaint);
            y += barHeight + padding;
        }
    }

    public static class GanttTask {
        public String name;
        public float startPercent; // 0.0 -> 1.0
        public float endPercent;   // 0.0 -> 1.0

        public GanttTask(String name, float startPercent, float endPercent) {
            this.name = name;
            this.startPercent = startPercent;
            this.endPercent = endPercent;
        }
    }
}
