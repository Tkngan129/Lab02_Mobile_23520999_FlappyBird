package com.example.kimngan_flappybird;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

public class GameView extends SurfaceView implements SurfaceHolder.Callback {

    // Game Thread
    private GameThread gameThread;

    // Screen dimensions
    private int screenW, screenH;

    // Game objects
    private Bird bird;
    private final List<Pipe> pipes = new ArrayList<>();
    private GameState gameState = GameState.WAITING;

    // Score
    private int score = 0;
    private int bestScore = 0;
    private final List<Pipe> scoredPipes = new ArrayList<>();

    // Pipe spawn distance
    private static final float PIPE_SPACING = 780f;
    private float nextPipeX;

    // Paint for background, text
    private Paint bgPaint;
    private Paint groundPaint;
    private Paint textPaint;
    private Paint subTextPaint;
    private Paint scorePaint;
    private Paint overlayPaint;

    // Ground
    private static final float GROUND_HEIGHT = 80f;
    private float groundOffset = 0f;

    // Cloud positions (decoration)
    private final float[] cloudX = {200f, 600f, 1000f};
    private final float[] cloudY = {100f, 180f, 120f};

    // UI Bitmaps
    private Bitmap titleBitmap;
    private Bitmap playButtonBitmap;
    private RectF playButtonRect;

    // Colors from XML
    private int skyTopColor;
    private int skyBottomColor;
    private int groundColor;

    public GameView(Context context) {
        super(context);
        init();
    }

    public GameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        getHolder().addCallback(this);
        setFocusable(true);

        // Load colors from colors.xml
        skyTopColor = ContextCompat.getColor(getContext(), R.color.sky_top);
        skyBottomColor = ContextCompat.getColor(getContext(), R.color.sky_bottom);
        groundColor = ContextCompat.getColor(getContext(), R.color.ground_brown);
    }

    // SurfaceHolder Callbacks

    @Override
    public void surfaceCreated(@NonNull SurfaceHolder holder) {
        screenW = getWidth();
        screenH = getHeight();
        initPaints();
        initUI();
        initGame();
        startThread();
    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {
        screenW = width;
        screenH = height;
    }

    @Override
    public void surfaceDestroyed(@NonNull SurfaceHolder holder) {
        stopThread();
    }

    // Init
    private void initPaints() {
        bgPaint = new Paint();

        groundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        groundPaint.setColor(groundColor);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(screenH * 0.08f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setShadowLayer(6f, 3f, 3f, Color.BLACK);

        subTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subTextPaint.setColor(Color.parseColor("#FFFFAA"));
        subTextPaint.setTextSize(screenH * 0.035f);
        subTextPaint.setTextAlign(Paint.Align.CENTER);
        subTextPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        scorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        scorePaint.setColor(Color.WHITE);
        scorePaint.setTextSize(screenH * 0.10f);
        scorePaint.setTextAlign(Paint.Align.CENTER);
        scorePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        scorePaint.setShadowLayer(8f, 4f, 4f, Color.parseColor("#333333"));

        overlayPaint = new Paint();
        overlayPaint.setColor(Color.parseColor("#AA000000"));
    }

    private void initUI() {
        // Load Title
        int titleResId = getResources().getIdentifier("title", "drawable", getContext().getPackageName());
        Bitmap titleRaw = titleResId != 0 ? BitmapFactory.decodeResource(getResources(), titleResId) : null;
        if (titleRaw != null) {
            float titleRatio = (float) titleRaw.getHeight() / titleRaw.getWidth();
            int titleWidth = (int) (screenW * 0.7f);
            int titleHeight = (int) (titleWidth * titleRatio);
            titleBitmap = Bitmap.createScaledBitmap(titleRaw, titleWidth, titleHeight, true);
        }

        // Load Play Button
        int playResId = getResources().getIdentifier("play", "drawable", getContext().getPackageName());
        Bitmap playRaw = playResId != 0 ? BitmapFactory.decodeResource(getResources(), playResId) : null;
        if (playRaw != null) {
            float playRatio = (float) playRaw.getHeight() / playRaw.getWidth();
            int playWidth = (int) (screenW * 0.35f);
            int playHeight = (int) (playWidth * playRatio);
            playButtonBitmap = Bitmap.createScaledBitmap(playRaw, playWidth, playHeight, true);

            // Position Play Button in center
            float left = (screenW - playWidth) / 2f;
            float top = (screenH * 0.65f); // Move down slightly to clear bigger bird
            playButtonRect = new RectF(left, top, left + playWidth, top + playHeight);
        }
    }

    private void initGame() {
        int faceResId = getResources().getIdentifier("my_face_image", "drawable", getContext().getPackageName());
        Bitmap original = faceResId != 0 ? BitmapFactory.decodeResource(getResources(), faceResId) : null;
        if (original == null) {
            original = BitmapFactory.decodeResource(getResources(), android.R.drawable.sym_def_app_icon);
        }

        bird = new Bird(screenW, screenH, original);

        pipes.clear();
        scoredPipes.clear();
        score = 0;
        nextPipeX = screenW + 200f;
        gameState = GameState.WAITING;
        groundOffset = 0f;
    }

    // Touch Input

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            float tx = event.getX();
            float ty = event.getY();

            if (gameState == GameState.WAITING) {
                // Check if play button clicked
                if (playButtonRect != null && playButtonRect.contains(tx, ty)) {
                    gameState = GameState.PLAYING;
                    bird.jump();
                } else if (playButtonBitmap == null) {
                    // Fallback for text-only button
                    gameState = GameState.PLAYING;
                    bird.jump();
                }
            } else if (gameState == GameState.PLAYING) {
                bird.jump();
            } else if (gameState == GameState.DEAD) {
                // If dead, clicking play button or screen restarts
                if (playButtonRect != null && playButtonRect.contains(tx, ty)) {
                    initGame();
                    gameState = GameState.WAITING;
                } else {
                    // Also allow general tap to restart and go back to waiting
                    initGame();
                    gameState = GameState.WAITING;
                }
            }
            return true;
        }
        return super.onTouchEvent(event);
    }

    // Game Logic Update
    private void update() {
        if (gameState != GameState.PLAYING) return;

        // Move ground
        groundOffset -= 6f;
        if (groundOffset < -40f) groundOffset = 0f;

        // Move clouds
        for (int i = 0; i < cloudX.length; i++) {
            cloudX[i] -= 1.5f;
            if (cloudX[i] < -150f) cloudX[i] = screenW + 100f;
        }

        bird.update();

        // Spawn new pipe
        if (pipes.isEmpty() || pipes.get(pipes.size() - 1).getX() < nextPipeX - PIPE_SPACING) {
            pipes.add(new Pipe(screenW + 100f, screenW, screenH - GROUND_HEIGHT, getContext()));
        }

        // Update pipes
        for (Pipe p : pipes) {
            p.update();
        }

        // Calculate score
        for (Pipe p : pipes) {
            // Check based on bird's X position (which is now screenW/2)
            if (!scoredPipes.contains(p) && p.hasPassed(bird.getX())) {
                score++;
                scoredPipes.add(p);
            }
        }

        // Remove off-screen pipes
        pipes.removeIf(Pipe::isOffScreen);
        scoredPipes.removeIf(p -> !pipes.contains(p));

        // Check collision with ground/ceiling
        if (bird.getY() + bird.getRadius() >= screenH - GROUND_HEIGHT) {
            gameOver();
            return;
        }
        if (bird.getY() - bird.getRadius() <= 0) {
            gameOver();
            return;
        }

        // Check collision with pipes
        RectF birdBounds = bird.getBounds();
        for (Pipe p : pipes) {
            if (p.collidesWith(birdBounds)) {
                gameOver();
                return;
            }
        }
    }

    private void gameOver() {
        gameState = GameState.DEAD;
        if (score > bestScore) bestScore = score;
    }

    // Render

    private void render(Canvas canvas) {
        if (canvas == null) return;

        LinearGradient skyGradient = new LinearGradient(
                0, 0, 0, screenH - GROUND_HEIGHT,
                new int[]{skyTopColor, skyBottomColor},
                null, Shader.TileMode.CLAMP
        );
        bgPaint.setShader(skyGradient);
        canvas.drawRect(0, 0, screenW, screenH - GROUND_HEIGHT, bgPaint);

        // Draw clouds
        drawClouds(canvas);

        // Draw pipes
        for (Pipe p : pipes) {
            p.draw(canvas);
        }

        // Draw ground
        drawGround(canvas);

        // Draw bird
        bird.draw(canvas);

        // Draw score
        if (gameState == GameState.PLAYING || gameState == GameState.DEAD) {
            canvas.drawText(String.valueOf(score),
                    screenW / 2f, screenH * 0.12f, scorePaint);
        }

        // Screen Overlay
        if (gameState == GameState.WAITING) {
            drawWaitingScreen(canvas);
        } else if (gameState == GameState.DEAD) {
            drawDeadScreen(canvas);
        }
    }

    private void drawClouds(Canvas canvas) {
        Paint cloudPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        cloudPaint.setColor(Color.parseColor("#DDEEFF"));
        for (int i = 0; i < cloudX.length; i++) {
            float cx = cloudX[i];
            float cy = cloudY[i];
            canvas.drawOval(new RectF(cx, cy, cx + 120f, cy + 50f), cloudPaint);
            canvas.drawOval(new RectF(cx + 20f, cy - 20f, cx + 100f, cy + 40f), cloudPaint);
            canvas.drawOval(new RectF(cx + 50f, cy - 10f, cx + 140f, cy + 45f), cloudPaint);
        }
    }

    private void drawGround(Canvas canvas) {
        // Ground base (uses ground_brown from colors.xml)
        Paint groundBase = new Paint();
        groundBase.setColor(groundColor);
        canvas.drawRect(0, screenH - GROUND_HEIGHT, screenW, screenH, groundBase);

        // Grass
        Paint grassPaint = new Paint();
        grassPaint.setColor(Color.parseColor("#5DBB3F"));
        canvas.drawRect(0, screenH - GROUND_HEIGHT, screenW, screenH - GROUND_HEIGHT + 20f, grassPaint);

        // Motion lines
        Paint linePaint = new Paint();
        linePaint.setColor(Color.parseColor("#C8A05A"));
        linePaint.setStrokeWidth(2f);
        for (float lx = groundOffset; lx < screenW + 40f; lx += 40f) {
            canvas.drawLine(lx, screenH - GROUND_HEIGHT + 22f,
                    lx + 20f, screenH - 10f, linePaint);
        }
    }

    private void drawWaitingScreen(Canvas canvas) {
        // Draw Title
        if (titleBitmap != null) {
            float titleX = (screenW - titleBitmap.getWidth()) / 2f;
            float titleY = screenH * 0.20f;
            canvas.drawBitmap(titleBitmap, titleX, titleY, null);
        } else {
            canvas.drawText("FLAPPY BIRD", screenW / 2f, screenH * 0.35f, textPaint);
        }

        // Draw Play Button
        if (playButtonBitmap != null && playButtonRect != null) {
            canvas.drawBitmap(playButtonBitmap, playButtonRect.left, playButtonRect.top, null);
        } else {
            subTextPaint.setColor(Color.parseColor("#FFFF99"));
            canvas.drawText("Tap to start", screenW / 2f, screenH * 0.65f, subTextPaint);
        }
    }

    private void drawDeadScreen(Canvas canvas) {
        canvas.drawRect(0, 0, screenW, screenH, overlayPaint);
        canvas.drawText("GAME OVER", screenW / 2f, screenH * 0.38f, textPaint);

        Paint infoP = new Paint(Paint.ANTI_ALIAS_FLAG);
        infoP.setTextAlign(Paint.Align.CENTER);
        infoP.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        infoP.setColor(Color.WHITE);
        infoP.setTextSize(screenH * 0.045f);
        canvas.drawText("Score: " + score, screenW / 2f, screenH * 0.50f, infoP);

        infoP.setColor(Color.parseColor("#FFD700"));
        canvas.drawText("Best Score: " + bestScore, screenW / 2f, screenH * 0.57f, infoP);

        // Reuse play button for restart
        if (playButtonBitmap != null && playButtonRect != null) {
            canvas.drawBitmap(playButtonBitmap, playButtonRect.left, playButtonRect.top, null);
        } else {
            subTextPaint.setColor(Color.parseColor("#CCFFCC"));
            canvas.drawText("Tap to restart", screenW / 2f, screenH * 0.68f, subTextPaint);
        }
    }

    // Public controls (called from MainActivity)
    public void pause() {
        stopThread();
    }

    public void resume() {
        startThread();
    }

    private synchronized void startThread() {
        if (gameThread == null || !gameThread.isAlive()) {
            gameThread = new GameThread(getHolder());
            gameThread.setRunning(true);
            gameThread.start();
        }
    }

    private synchronized void stopThread() {
        if (gameThread != null) {
            gameThread.setRunning(false);
            boolean retry = true;
            while (retry) {
                try {
                    gameThread.join();
                    retry = false;
                } catch (InterruptedException ignored) {}
            }
            gameThread = null;
        }
    }

    // Inner Class: Game Thread

    private class GameThread extends Thread {
        private final SurfaceHolder surfaceHolder;
        private volatile boolean running = false;
        private static final int TARGET_FPS = 60;
        private static final long FRAME_TIME_MS = 1000 / TARGET_FPS;

        GameThread(SurfaceHolder holder) {
            this.surfaceHolder = holder;
        }

        public void setRunning(boolean running) {
            this.running = running;
        }

        @Override
        public void run() {
            while (running) {
                long startTime = System.currentTimeMillis();
                Canvas canvas = null;
                try {
                    canvas = surfaceHolder.lockCanvas();
                    if (canvas != null) {
                        synchronized (surfaceHolder) {
                            update();
                            render(canvas);
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    if (canvas != null) {
                        try {
                            surfaceHolder.unlockCanvasAndPost(canvas);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                long elapsed = System.currentTimeMillis() - startTime;
                long sleepTime = FRAME_TIME_MS - elapsed;
                if (sleepTime > 0) {
                    try { Thread.sleep(sleepTime); }
                    catch (InterruptedException ignored) {}
                }
            }
        }
    }
}
