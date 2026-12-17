package org.levimc.launcher.nltools;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class NLPreview3DView extends View {
    public static final int MODE_2D = 0;
    public static final int MODE_TOTEM_3D = 1;
    public static final int MODE_SKIN_3D = 2;
    public static final int MODE_CAPE_3D = 3;
    public static final int MODE_BLOCK_3D = 4;
    public static final int MODE_HUD_2D = 5;

    private Bitmap sourceBitmap;
    private int mode = MODE_2D;
    private float yaw = -28f;
    private float pitch = 16f;
    private boolean autoSpin = true;
    private float lastX, lastY;
    private boolean dragging = false;

    private final Paint pixelPaint = new Paint();
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hudBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path quadPath = new Path();
    private final Matrix polyMatrix = new Matrix();

    private static class Quad3D implements Comparable<Quad3D> {
        float x0, y0, x1, y1, x2, y2, x3, y3;
        float depth;
        int color;
        Bitmap tex;
        float shade;

        @Override
        public int compareTo(Quad3D o) {
            return Float.compare(o.depth, this.depth);
        }
    }

    public NLPreview3DView(Context context) {
        super(context);
        pixelPaint.setFilterBitmap(false);
        pixelPaint.setAntiAlias(false);
        pixelPaint.setDither(false);
        fillPaint.setStyle(Paint.Style.FILL);
        shadePaint.setStyle(Paint.Style.FILL);
        hudBgPaint.setColor(0xFF1E293B);
    }

    public void setMode(int mode) {
        this.mode = mode;
        invalidate();
    }

    public int getMode() {
        return mode;
    }

    public void setAutoSpin(boolean spin) {
        this.autoSpin = spin;
        invalidate();
    }

    public boolean isAutoSpin() {
        return autoSpin;
    }

    public void setSourceBitmap(Bitmap bmp) {
        this.sourceBitmap = bmp;
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (mode == MODE_2D || mode == MODE_HUD_2D) return false;
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                dragging = true;
                autoSpin = false;
                lastX = event.getX();
                lastY = event.getY();
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = event.getX() - lastX;
                float dy = event.getY() - lastY;
                yaw += dx * 0.7f;
                pitch = Math.max(-70f, Math.min(70f, pitch + dy * 0.6f));
                lastX = event.getX();
                lastY = event.getY();
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(0xFF0A101D);
        if (sourceBitmap == null) return;

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        if (mode == MODE_2D) {
            draw2DCrisp(canvas, w, h);
            return;
        }
        if (mode == MODE_HUD_2D) {
            drawHudPreview(canvas, w, h);
            return;
        }

        if (autoSpin && !dragging) {
            yaw = (yaw + 1.1f) % 360f;
            postInvalidateOnAnimation();
        }

        if (mode == MODE_TOTEM_3D) {
            drawTotem3D(canvas, w, h);
        } else if (mode == MODE_CAPE_3D) {
            drawCape3D(canvas, w, h);
        } else if (mode == MODE_SKIN_3D) {
            drawSkin3D(canvas, w, h);
        } else if (mode == MODE_BLOCK_3D) {
            drawBlock3D(canvas, w, h);
        }
    }

    private void draw2DCrisp(Canvas canvas, int w, int h) {
        float pad = 16f;
        float bw = sourceBitmap.getWidth();
        float bh = sourceBitmap.getHeight();
        float scale = Math.min((w - pad * 2) / bw, (h - pad * 2) / bh);
        float dw = bw * scale;
        float dh = bh * scale;
        RectF dst = new RectF((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f);
        canvas.drawBitmap(sourceBitmap, null, dst, pixelPaint);
    }

    private void drawHudPreview(Canvas canvas, int w, int h) {
        float pad = 14f;
        canvas.drawRoundRect(new RectF(pad, h * 0.25f, w - pad, h * 0.75f), 14f, 14f, hudBgPaint);
        float iconSize = Math.min((w - pad * 4) / 5f, h * 0.34f);
        float startX = (w - iconSize * 5f - 16f) / 2f;
        float y = (h - iconSize) / 2f;
        for (int i = 0; i < 5; i++) {
            float x = startX + i * (iconSize + 4f);
            canvas.drawBitmap(sourceBitmap, null, new RectF(x, y, x + iconSize, y + iconSize), pixelPaint);
        }
    }

    private float[] project(float x, float y, float z, float cx, float cy, float scale) {
        double ry = Math.toRadians(yaw);
        double rx = Math.toRadians(pitch);
        float cosY = (float) Math.cos(ry);
        float sinY = (float) Math.sin(ry);
        float cosX = (float) Math.cos(rx);
        float sinX = (float) Math.sin(rx);

        float x1 = x * cosY - z * sinY;
        float z1 = x * sinY + z * cosY;
        float y2 = y * cosX - z1 * sinX;
        float z2 = y * sinX + z1 * cosX;

        float dist = 5.2f;
        float persp = dist / Math.max(0.8f, dist - z2);
        return new float[]{cx + x1 * scale * persp, cy + y2 * scale * persp, z2};
    }

    private int shadeColor(int c, float factor) {
        int a = Color.alpha(c);
        int r = Math.min(255, Math.max(0, (int) (Color.red(c) * factor)));
        int g = Math.min(255, Math.max(0, (int) (Color.green(c) * factor)));
        int b = Math.min(255, Math.max(0, (int) (Color.blue(c) * factor)));
        return Color.argb(a, r, g, b);
    }

    private void addColoredQuad(List<Quad3D> list, float[] a, float[] b, float[] c, float[] d, int color) {
        Quad3D q = new Quad3D();
        q.x0 = a[0]; q.y0 = a[1];
        q.x1 = b[0]; q.y1 = b[1];
        q.x2 = c[0]; q.y2 = c[1];
        q.x3 = d[0]; q.y3 = d[1];
        q.depth = (a[2] + b[2] + c[2] + d[2]) * 0.25f;
        q.color = color;
        list.add(q);
    }

    private void drawTotem3D(Canvas canvas, int w, int h) {
        int bw = Math.min(16, sourceBitmap.getWidth());
        int bh = Math.min(16, sourceBitmap.getHeight());
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float scale = Math.min(w, h) * 0.36f;

        List<Quad3D> quads = new ArrayList<>();
        float cell = 2.0f / 16f;
        float halfZ = cell * 0.75f;

        boolean[][] solid = new boolean[bw][bh];
        int[][] cols = new int[bw][bh];
        for (int y = 0; y < bh; y++) {
            for (int x = 0; x < bw; x++) {
                int col = sourceBitmap.getPixel(x, y);
                cols[x][y] = col;
                solid[x][y] = Color.alpha(col) > 25;
            }
        }

        for (int y = 0; y < bh; y++) {
            for (int x = 0; x < bw; x++) {
                if (!solid[x][y]) continue;
                int c = cols[x][y];
                float x0 = (x - bw * 0.5f) * cell;
                float x1 = x0 + cell;
                float y0 = (y - bh * 0.5f) * cell;
                float y1 = y0 + cell;

                float[] f0 = project(x0, y0, halfZ, cx, cy, scale);
                float[] f1 = project(x1, y0, halfZ, cx, cy, scale);
                float[] f2 = project(x1, y1, halfZ, cx, cy, scale);
                float[] f3 = project(x0, y1, halfZ, cx, cy, scale);

                float[] b0 = project(x0, y0, -halfZ, cx, cy, scale);
                float[] b1 = project(x1, y0, -halfZ, cx, cy, scale);
                float[] b2 = project(x1, y1, -halfZ, cx, cy, scale);
                float[] b3 = project(x0, y1, -halfZ, cx, cy, scale);

                addColoredQuad(quads, f0, f1, f2, f3, shadeColor(c, 1.0f));
                addColoredQuad(quads, b1, b0, b3, b2, shadeColor(c, 0.78f));

                if (x == 0 || !solid[x - 1][y]) {
                    addColoredQuad(quads, b0, f0, f3, b3, shadeColor(c, 0.70f));
                }
                if (x == bw - 1 || !solid[x + 1][y]) {
                    addColoredQuad(quads, f1, b1, b2, f2, shadeColor(c, 0.85f));
                }
                if (y == 0 || !solid[x][y - 1]) {
                    addColoredQuad(quads, b0, b1, f1, f0, shadeColor(c, 1.08f));
                }
                if (y == bh - 1 || !solid[x][y + 1]) {
                    addColoredQuad(quads, f3, f2, b2, b3, shadeColor(c, 0.62f));
                }
            }
        }
        renderQuads(canvas, quads);
    }

    private Bitmap safeCrop(Bitmap src, int x, int y, int w, int h) {
        int sw = src.getWidth();
        int sh = src.getHeight();
        int cx = Math.max(0, Math.min(sw - 1, x));
        int cy = Math.max(0, Math.min(sh - 1, y));
        int cw = Math.max(1, Math.min(sw - cx, w));
        int ch = Math.max(1, Math.min(sh - cy, h));
        return Bitmap.createBitmap(src, cx, cy, cw, ch);
    }

    private void addTexturedBox(List<Quad3D> quads, float x0, float y0, float z0, float x1, float y1, float z1,
                                Bitmap front, Bitmap back, Bitmap left, Bitmap right, Bitmap top, Bitmap bottom,
                                float cx, float cy, float scale) {
        float[] v000 = project(x0, y0, z0, cx, cy, scale);
        float[] v100 = project(x1, y0, z0, cx, cy, scale);
        float[] v110 = project(x1, y1, z0, cx, cy, scale);
        float[] v010 = project(x0, y1, z0, cx, cy, scale);

        float[] v001 = project(x0, y0, z1, cx, cy, scale);
        float[] v101 = project(x1, y0, z1, cx, cy, scale);
        float[] v111 = project(x1, y1, z1, cx, cy, scale);
        float[] v011 = project(x0, y1, z1, cx, cy, scale);

        addTexFace(quads, v001, v101, v111, v011, front, 1.0f);
        addTexFace(quads, v100, v000, v010, v110, back, 0.80f);
        addTexFace(quads, v000, v001, v011, v010, left, 0.72f);
        addTexFace(quads, v101, v100, v110, v111, right, 0.86f);
        addTexFace(quads, v000, v100, v101, v001, top, 1.05f);
        addTexFace(quads, v011, v111, v110, v010, bottom, 0.60f);
    }

    private void addTexFace(List<Quad3D> list, float[] a, float[] b, float[] c, float[] d, Bitmap tex, float shade) {
        float cross = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
        if (cross <= 0) return;
        Quad3D q = new Quad3D();
        q.x0 = a[0]; q.y0 = a[1];
        q.x1 = b[0]; q.y1 = b[1];
        q.x2 = c[0]; q.y2 = c[1];
        q.x3 = d[0]; q.y3 = d[1];
        q.depth = (a[2] + b[2] + c[2] + d[2]) * 0.25f;
        q.tex = tex;
        q.shade = shade;
        list.add(q);
    }

    private void drawCape3D(Canvas canvas, int w, int h) {
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float scale = Math.min(w, h) * 0.36f;
        Bitmap front = safeCrop(sourceBitmap, 1, 1, 10, 16);
        Bitmap back = safeCrop(sourceBitmap, 12, 1, 10, 16);
        Bitmap side = safeCrop(sourceBitmap, 0, 1, 1, 16);
        Bitmap top = safeCrop(sourceBitmap, 1, 0, 10, 1);

        List<Quad3D> quads = new ArrayList<>();
        addTexturedBox(quads, -0.58f, -0.92f, -0.07f, 0.58f, 0.92f, 0.07f,
                front, back, side, side, top, top, cx, cy, scale);
        renderQuads(canvas, quads);
    }

    private void drawBlock3D(Canvas canvas, int w, int h) {
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float scale = Math.min(w, h) * 0.32f;
        List<Quad3D> quads = new ArrayList<>();
        addTexturedBox(quads, -0.75f, -0.75f, -0.75f, 0.75f, 0.75f, 0.75f,
                sourceBitmap, sourceBitmap, sourceBitmap, sourceBitmap, sourceBitmap, sourceBitmap,
                cx, cy, scale);
        renderQuads(canvas, quads);
    }

    private void drawSkin3D(Canvas canvas, int w, int h) {
        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float scale = Math.min(w, h) * 0.24f;
        List<Quad3D> quads = new ArrayList<>();

        // Head
        addTexturedBox(quads, -0.45f, -1.55f, -0.45f, 0.45f, -0.65f, 0.45f,
                safeCrop(sourceBitmap, 8, 8, 8, 8),
                safeCrop(sourceBitmap, 24, 8, 8, 8),
                safeCrop(sourceBitmap, 0, 8, 8, 8),
                safeCrop(sourceBitmap, 16, 8, 8, 8),
                safeCrop(sourceBitmap, 8, 0, 8, 8),
                safeCrop(sourceBitmap, 16, 0, 8, 8),
                cx, cy, scale);

        // Body
        addTexturedBox(quads, -0.45f, -0.65f, -0.22f, 0.45f, 0.65f, 0.22f,
                safeCrop(sourceBitmap, 20, 20, 8, 12),
                safeCrop(sourceBitmap, 32, 20, 8, 12),
                safeCrop(sourceBitmap, 16, 20, 4, 12),
                safeCrop(sourceBitmap, 28, 20, 4, 12),
                safeCrop(sourceBitmap, 20, 16, 8, 4),
                safeCrop(sourceBitmap, 28, 16, 8, 4),
                cx, cy, scale);

        // Right Arm
        addTexturedBox(quads, -0.90f, -0.65f, -0.22f, -0.45f, 0.65f, 0.22f,
                safeCrop(sourceBitmap, 44, 20, 4, 12),
                safeCrop(sourceBitmap, 52, 20, 4, 12),
                safeCrop(sourceBitmap, 40, 20, 4, 12),
                safeCrop(sourceBitmap, 48, 20, 4, 12),
                safeCrop(sourceBitmap, 44, 16, 4, 4),
                safeCrop(sourceBitmap, 48, 16, 4, 4),
                cx, cy, scale);

        // Left Arm
        addTexturedBox(quads, 0.45f, -0.65f, -0.22f, 0.90f, 0.65f, 0.22f,
                safeCrop(sourceBitmap, 36, 52, 4, 12),
                safeCrop(sourceBitmap, 44, 52, 4, 12),
                safeCrop(sourceBitmap, 32, 52, 4, 12),
                safeCrop(sourceBitmap, 40, 52, 4, 12),
                safeCrop(sourceBitmap, 36, 48, 4, 4),
                safeCrop(sourceBitmap, 40, 48, 4, 4),
                cx, cy, scale);

        // Right Leg
        addTexturedBox(quads, -0.45f, 0.65f, -0.22f, 0.0f, 1.85f, 0.22f,
                safeCrop(sourceBitmap, 4, 20, 4, 12),
                safeCrop(sourceBitmap, 12, 20, 4, 12),
                safeCrop(sourceBitmap, 0, 20, 4, 12),
                safeCrop(sourceBitmap, 8, 20, 4, 12),
                safeCrop(sourceBitmap, 4, 16, 4, 4),
                safeCrop(sourceBitmap, 8, 16, 4, 4),
                cx, cy, scale);

        // Left Leg
        addTexturedBox(quads, 0.0f, 0.65f, -0.22f, 0.45f, 1.85f, 0.22f,
                safeCrop(sourceBitmap, 20, 52, 4, 12),
                safeCrop(sourceBitmap, 28, 52, 4, 12),
                safeCrop(sourceBitmap, 16, 52, 4, 12),
                safeCrop(sourceBitmap, 24, 52, 4, 12),
                safeCrop(sourceBitmap, 20, 48, 4, 4),
                safeCrop(sourceBitmap, 24, 48, 4, 4),
                cx, cy, scale);

        renderQuads(canvas, quads);
    }

    private void renderQuads(Canvas canvas, List<Quad3D> quads) {
        Collections.sort(quads);
        for (Quad3D q : quads) {
            if (q.tex != null) {
                float[] src = new float[]{0, 0, q.tex.getWidth(), 0, q.tex.getWidth(), q.tex.getHeight(), 0, q.tex.getHeight()};
                float[] dst = new float[]{q.x0, q.y0, q.x1, q.y1, q.x2, q.y2, q.x3, q.y3};
                polyMatrix.reset();
                if (polyMatrix.setPolyToPoly(src, 0, dst, 0, 4)) {
                    canvas.drawBitmap(q.tex, polyMatrix, pixelPaint);
                    if (q.shade < 0.99f) {
                        int alpha = (int) ((1.0f - q.shade) * 140);
                        shadePaint.setColor(Color.argb(alpha, 0, 0, 0));
                        quadPath.reset();
                        quadPath.moveTo(q.x0, q.y0);
                        quadPath.lineTo(q.x1, q.y1);
                        quadPath.lineTo(q.x2, q.y2);
                        quadPath.lineTo(q.x3, q.y3);
                        quadPath.close();
                        canvas.drawPath(quadPath, shadePaint);
                    }
                }
            } else {
                fillPaint.setColor(q.color);
                quadPath.reset();
                quadPath.moveTo(q.x0, q.y0);
                quadPath.lineTo(q.x1, q.y1);
                quadPath.lineTo(q.x2, q.y2);
                quadPath.lineTo(q.x3, q.y3);
                quadPath.close();
                canvas.drawPath(quadPath, fillPaint);
            }
        }
    }
}
