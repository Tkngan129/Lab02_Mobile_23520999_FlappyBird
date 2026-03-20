package com.example.kimngan_flappybird;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * Bird Class - Uses Avatar as the main character
 */
public class Bird {
    // Position & Size
    private float x, y;
    private final float radius;

    // Physics
    private float velocityY = 0f;
    private static final float GRAVITY = 0.6f;
    private static final float JUMP_FORCE = -13f;

    // Rotation Angle
    private float angle = 0f;

    // Render Avatar
    private final Paint avatarPaint;
    private final Matrix shaderMatrix;
    private final Paint borderPaint; // Add border to make Avatar stand out

    public Bird(float screenWidth, float screenHeight, Bitmap originalBitmap) {
        // Center horizontally and vertically
        x = screenWidth / 2f;
        y = screenHeight / 2f;
        // Increase radius (from 0.055f to 0.08f)
        radius = screenWidth * 0.08f;

        // Initialize Paint for Avatar (anti-aliasing and smooth filtering)
        avatarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        avatarPaint.setFilterBitmap(true);
        shaderMatrix = new Matrix();

        // Initialize border
        borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setColor(android.graphics.Color.WHITE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(8f); // Thicker border for larger avatar

        // Handle creating circular image
        setupAvatar(originalBitmap);
    }

    private void setupAvatar(Bitmap source) {
        if (source == null) return;

        // Crop image to square (Center Crop)
        int size = Math.min(source.getWidth(), source.getHeight());
        int xOffset = (source.getWidth() - size) / 2;
        int yOffset = (source.getHeight() - size) / 2;
        Bitmap squaredBitmap = Bitmap.createBitmap(source, xOffset, yOffset, size, size);

        // Create Shader to draw image into a circle
        BitmapShader shader = new BitmapShader(squaredBitmap,
                Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);

        // Calculate scale ratio to fit the image with Bird's radius
        float scale = (radius * 2f) / size;
        shaderMatrix.reset();
        // Translate image center to (0,0) then scale
        shaderMatrix.setTranslate(-size / 2f, -size / 2f);
        shaderMatrix.postScale(scale, scale);
        shader.setLocalMatrix(shaderMatrix);

        avatarPaint.setShader(shader);
    }

    public void update() {
        velocityY += GRAVITY;
        y += velocityY;

        // Calculate rotation angle when falling or flying up
        angle = Math.max(-25f, Math.min(60f, velocityY * 3f));
    }

    public void jump() {
        velocityY = JUMP_FORCE;
    }

    public void draw(Canvas canvas) {
        canvas.save();

        // Translate coordinate system to Bird's center and rotate
        canvas.translate(x, y);
        canvas.rotate(angle);

        // Draw circular Avatar
        canvas.drawCircle(0, 0, radius, avatarPaint);

        // Draw an additional white border
        canvas.drawCircle(0, 0, radius, borderPaint);

        canvas.restore();
    }

    public void reset(float screenWidth, float screenHeight) {
        x = screenWidth / 2f;
        y = screenHeight / 2f;
        velocityY = 0f;
        angle = 0f;
    }

    public RectF getBounds() {
        // Shrink collision area slightly for fairness (hitbox)
        float shrink = radius * 0.8f;
        return new RectF(x - shrink, y - shrink, x + shrink, y + shrink);
    }

    public float getX() { return x; }
    public float getY() { return y; }
    public float getRadius() { return radius; }
}