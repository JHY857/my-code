package com.example.compass;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

public class MainActivity extends Activity implements SensorEventListener {
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor magnetometer;
    private final float[] gravity = new float[3];
    private final float[] geomagnetic = new float[3];
    private boolean hasGravity;
    private boolean hasGeomagnetic;
    private CompassView compassView;
    private TextView headingText;
    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(32, 48, 32, 48);
        root.setBackgroundColor(Color.rgb(247, 247, 247));

        headingText = new TextView(this);
        headingText.setText("--°");
        headingText.setTextSize(48);
        headingText.setTextColor(Color.rgb(24, 24, 24));
        headingText.setGravity(Gravity.CENTER);

        compassView = new CompassView(this);
        LinearLayout.LayoutParams compassParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);

        statusText = new TextView(this);
        statusText.setTextSize(16);
        statusText.setTextColor(Color.rgb(85, 85, 85));
        statusText.setGravity(Gravity.CENTER);
        statusText.setText("请水平放置手机并远离磁性物体");

        root.addView(headingText, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(compassView, compassParams);
        root.addView(statusText, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (accelerometer == null || magnetometer == null) {
            statusText.setText("当前设备缺少指南针所需传感器");
            return;
        }
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            lowPass(event.values, gravity);
            hasGravity = true;
        } else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            lowPass(event.values, geomagnetic);
            hasGeomagnetic = true;
        }

        if (hasGravity && hasGeomagnetic) {
            float[] rotation = new float[9];
            float[] orientation = new float[3];
            if (SensorManager.getRotationMatrix(rotation, null, gravity, geomagnetic)) {
                SensorManager.getOrientation(rotation, orientation);
                float azimuth = (float) Math.toDegrees(orientation[0]);
                azimuth = (azimuth + 360f) % 360f;
                compassView.setHeading(azimuth);
                headingText.setText(String.format(Locale.CHINA, "%.0f° %s", azimuth, directionName(azimuth)));
                statusText.setText("方位角会随手机朝向实时更新");
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        if (sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD && accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) {
            statusText.setText("磁场读数不稳定，请画 8 字校准手机");
        }
    }

    private void lowPass(float[] input, float[] output) {
        final float alpha = 0.15f;
        for (int i = 0; i < input.length; i++) {
            output[i] = output[i] + alpha * (input[i] - output[i]);
        }
    }

    private String directionName(float degrees) {
        String[] names = {"北", "东北", "东", "东南", "南", "西南", "西", "西北"};
        return names[Math.round(degrees / 45f) % names.length];
    }

    public static class CompassView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float heading;

        public CompassView(Context context) {
            super(context);
        }

        public void setHeading(float heading) {
            this.heading = heading;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int width = getWidth();
            int height = getHeight();
            float cx = width / 2f;
            float cy = height / 2f;
            float radius = Math.min(width, height) * 0.38f;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(cx, cy, radius, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(6f);
            paint.setColor(Color.rgb(30, 144, 255));
            canvas.drawCircle(cx, cy, radius, paint);

            canvas.save();
            canvas.rotate(-heading, cx, cy);
            drawTicks(canvas, cx, cy, radius);
            drawNeedle(canvas, cx, cy, radius);
            canvas.restore();
        }

        private void drawTicks(Canvas canvas, float cx, float cy, float radius) {
            paint.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < 360; i += 15) {
                double angle = Math.toRadians(i - 90);
                float start = radius - (i % 45 == 0 ? 32f : 18f);
                paint.setStrokeWidth(i % 45 == 0 ? 5f : 2f);
                paint.setColor(Color.rgb(65, 65, 65));
                canvas.drawLine(
                        cx + (float) Math.cos(angle) * start,
                        cy + (float) Math.sin(angle) * start,
                        cx + (float) Math.cos(angle) * radius,
                        cy + (float) Math.sin(angle) * radius,
                        paint);
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setTextSize(36f);
            paint.setFakeBoldText(true);
            String[] labels = {"N", "E", "S", "W"};
            int[] angles = {0, 90, 180, 270};
            for (int i = 0; i < labels.length; i++) {
                double angle = Math.toRadians(angles[i] - 90);
                paint.setColor(i == 0 ? Color.rgb(220, 20, 60) : Color.rgb(35, 35, 35));
                canvas.drawText(labels[i],
                        cx + (float) Math.cos(angle) * (radius - 70f),
                        cy + (float) Math.sin(angle) * (radius - 70f) + 12f,
                        paint);
            }
            paint.setFakeBoldText(false);
            paint.setStyle(Paint.Style.STROKE);
        }

        private void drawNeedle(Canvas canvas, float cx, float cy, float radius) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(12f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(Color.rgb(220, 20, 60));
            canvas.drawLine(cx, cy, cx, cy - radius + 95f, paint);
            paint.setColor(Color.rgb(40, 40, 40));
            canvas.drawLine(cx, cy, cx, cy + radius - 105f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.rgb(30, 144, 255));
            canvas.drawCircle(cx, cy, 14f, paint);
            paint.setStrokeCap(Paint.Cap.BUTT);
        }
    }
}
