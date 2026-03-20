package com.example.kimngan_flappybird;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import androidx.core.content.ContextCompat;
import java.util.Random;

/**
 * Class Pipe
 */
public class Pipe {

    private float x;
    private final float width;
    private float topHeight;
    private float bottomY;
    private final float gap;
    private final float screenH;
    private static final float SPEED = 6f;

    private final Paint pipePaint;
    private final Paint pipeDarkPaint;
    private final Paint capPaint;

    private static final Random RANDOM = new Random();

    private static final float CAP_EXTRA = 12f;
    private static final float CAP_HEIGHT = 28f;

    public Pipe(float startX, float screenWidth, float screenHeight, Context context) {
        this.x = startX;
        this.screenH = screenHeight;
        this.width = screenWidth * 0.13f;
        this.gap = screenHeight * 0.28f;

        float minTop = screenHeight * 0.15f;
        float maxTop = screenHeight * 0.6f;
        topHeight = minTop + RANDOM.nextFloat() * (maxTop - minTop);
        bottomY = topHeight + gap;

        int pipeColor = ContextCompat.getColor(context, R.color.pipe_green);

        pipePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pipePaint.setColor(pipeColor);

        float[] hsv = new float[3];
        Color.colorToHSV(pipeColor, hsv);
        hsv[2] *= 0.7f; // Darken by 30%
        int pipeDarkColor = Color.HSVToColor(hsv);

        pipeDarkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pipeDarkPaint.setColor(pipeDarkColor);

        capPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        capPaint.setColor(pipeColor);
    }

    public void update() {
        x -= SPEED;
    }

    public void draw(Canvas canvas) {
        float pipeLeft = x - width / 2f;
        float pipeRight = x + width / 2f;

        canvas.drawRoundRect(
                new RectF(pipeLeft, 0, pipeRight, topHeight),
                8f, 8f, pipePaint
        );
        canvas.drawRoundRect(
                new RectF(pipeRight - 10f, 0, pipeRight, topHeight),
                4f, 4f, pipeDarkPaint
        );
        canvas.drawRoundRect(
                new RectF(pipeLeft - CAP_EXTRA, topHeight - CAP_HEIGHT,
                        pipeRight + CAP_EXTRA, topHeight),
                6f, 6f, capPaint
        );

        canvas.drawRoundRect(
                new RectF(pipeLeft, bottomY, pipeRight, screenH),
                8f, 8f, pipePaint
        );

        canvas.drawRoundRect(
                new RectF(pipeRight - 10f, bottomY, pipeRight, screenH),
                4f, 4f, pipeDarkPaint
        );

        canvas.drawRoundRect(
                new RectF(pipeLeft - CAP_EXTRA, bottomY,
                        pipeRight + CAP_EXTRA, bottomY + CAP_HEIGHT),
                6f, 6f, capPaint
        );
    }

    public boolean isOffScreen() {
        return x + width / 2f + CAP_EXTRA < 0;
    }

    public boolean collidesWith(RectF birdBounds) {
        float pipeLeft  = x - width / 2f - CAP_EXTRA;
        float pipeRight = x + width / 2f + CAP_EXTRA;

        if (birdBounds.right < pipeLeft || birdBounds.left > pipeRight) return false;

        if (birdBounds.top < topHeight) return true;
        if (birdBounds.bottom > bottomY) return true;

        return false;
    }

    public boolean hasPassed(float birdX) {
        return x < birdX;
    }

    public float getX() { return x; }
}