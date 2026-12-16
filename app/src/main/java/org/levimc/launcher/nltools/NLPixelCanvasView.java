package org.levimc.launcher.nltools;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

public class NLPixelCanvasView extends View {

    public enum Tool { PENCIL, ERASER, FILL, EYEDROPPER, PAN }

    public interface OnChangeListener {
        void onBitmapChanged(Bitmap bmp);
        void onColorPicked(int color);
    }

    private Bitmap bitmap;
    private Tool activeTool = Tool.PENCIL;
    private int activeColor = 0xFF06B6D4;
    private boolean showGrid = true;
    private boolean mirrorX = false;
    private float zoom = 1f;
    private float panX = 0f;
    private float panY = 0f;

    private final List<int[]> undoStack = new ArrayList<>();
    private final List<int[]> redoStack = new ArrayList<>();
    private OnChangeListener listener;

    private final Paint bmpPaint = new Paint();
    private final Paint checkerLight = new Paint();
    private final Paint checkerDark = new Paint();
    private final Paint gridPaint = new Paint();
    private final Paint borderPaint = new Paint();

    private float lastTouchX, lastTouchY;
    private int[] strokeSnapshot;

    public NLPixelCanvasView(Context ctx) {
        super(ctx);
        bmpPaint.setFilterBitmap(false);
        bmpPaint.setAntiAlias(false);
        checkerLight.setColor(0xFF1E293B);
        checkerDark.setColor(0xFF0F172A);
        gridPaint.setColor(0x33FFFFFF);
        gridPaint.setStrokeWidth(1f);
        borderPaint.setColor(0xFF06B6D4);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(3f);
        setBitmap(Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888));
    }

    public void setListener(OnChangeListener l) { this.listener = l; }
    public void setTool(Tool t) { this.activeTool = t; }
    public Tool getTool() { return activeTool; }
    public void setActiveColor(int c) { this.activeColor = c; }
    public int getActiveColor() { return activeColor; }
    public void setShowGrid(boolean g) { this.showGrid = g; invalidate(); }
    public boolean isShowGrid() { return showGrid; }
    public void setMirrorX(boolean m) { this.mirrorX = m; }
    public boolean isMirrorX() { return mirrorX; }

    public void setZoom(float z) {
        this.zoom = Math.max(0.5f, Math.min(8f, z));
        invalidate();
    }
    public float getZoom() { return zoom; }
    public void resetView() { zoom = 1f; panX = 0f; panY = 0f; invalidate(); }

    public Bitmap getBitmap() { return bitmap; }

    public void setBitmap(Bitmap src) {
        this.bitmap = src.copy(Bitmap.Config.ARGB_8888, true);
        undoStack.clear();
        redoStack.clear();
        resetView();
        invalidate();
        if (listener != null) listener.onBitmapChanged(this.bitmap);
    }

    public void pushUndoState(int[] before) {
        if (before == null) return;
        undoStack.add(before);
        if (undoStack.size() > 40) undoStack.remove(0);
        redoStack.clear();
    }

    public boolean undo() {
        if (undoStack.isEmpty()) return false;
        redoStack.add(snapshot());
        int[] prev = undoStack.remove(undoStack.size() - 1);
        bitmap.setPixels(prev, 0, bitmap.getWidth(), 0, 0, bitmap.getWidth(), bitmap.getHeight());
        invalidate();
        if (listener != null) listener.onBitmapChanged(bitmap);
        return true;
    }

    public boolean redo() {
        if (redoStack.isEmpty()) return false;
        undoStack.add(snapshot());
        int[] next = redoStack.remove(redoStack.size() - 1);
        bitmap.setPixels(next, 0, bitmap.getWidth(), 0, 0, bitmap.getWidth(), bitmap.getHeight());
        invalidate();
        if (listener != null) listener.onBitmapChanged(bitmap);
        return true;
    }

    public int[] snapshot() {
        int[] px = new int[bitmap.getWidth() * bitmap.getHeight()];
        bitmap.getPixels(px, 0, bitmap.getWidth(), 0, 0, bitmap.getWidth(), bitmap.getHeight());
        return px;
    }

    private RectF getCanvasRect() {
        float vw = getWidth();
        float vh = getHeight();
        float bw = bitmap.getWidth();
        float bh = bitmap.getHeight();
        float scale = Math.min((vw - 24f) / bw, (vh - 24f) / bh) * zoom;
        float dw = bw * scale;
        float dh = bh * scale;
        float left = (vw - dw) / 2f + panX;
        float top = (vh - dh) / 2f + panY;
        return new RectF(left, top, left + dw, top + dh);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(0xFF050814);
        if (bitmap == null || getWidth() == 0 || getHeight() == 0) return;

        RectF dst = getCanvasRect();
        int bw = bitmap.getWidth();
        int bh = bitmap.getHeight();
        float cellW = dst.width() / bw;
        float cellH = dst.height() / bh;

        // Draw checkerboard only when cells are large enough, else solid dark
        if (cellW >= 4f && bw <= 64 && bh <= 64) {
            for (int y = 0; y < bh; y++) {
                for (int x = 0; x < bw; x++) {
                    Paint p = ((x + y) % 2 == 0) ? checkerLight : checkerDark;
                    canvas.drawRect(dst.left + x * cellW, dst.top + y * cellH,
                            dst.left + (x + 1) * cellW, dst.top + (y + 1) * cellH, p);
                }
            }
        } else {
            canvas.drawRect(dst, checkerDark);
        }

        canvas.drawBitmap(bitmap, new Rect(0, 0, bw, bh), dst, bmpPaint);

        if (showGrid && cellW >= 6f && bw <= 64 && bh <= 64) {
            for (int x = 1; x < bw; x++) {
                float px = dst.left + x * cellW;
                canvas.drawLine(px, dst.top, px, dst.bottom, gridPaint);
            }
            for (int y = 1; y < bh; y++) {
                float py = dst.top + y * cellH;
                canvas.drawLine(dst.left, py, dst.right, py, gridPaint);
            }
        }
        canvas.drawRect(dst, borderPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (bitmap == null) return false;
        int action = event.getActionMasked();

        if (activeTool == Tool.PAN) {
            if (action == MotionEvent.ACTION_DOWN) {
                lastTouchX = event.getX();
                lastTouchY = event.getY();
            } else if (action == MotionEvent.ACTION_MOVE) {
                panX += event.getX() - lastTouchX;
                panY += event.getY() - lastTouchY;
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                invalidate();
            }
            return true;
        }

        RectF dst = getCanvasRect();
        int px = (int) ((event.getX() - dst.left) / dst.width() * bitmap.getWidth());
        int py = (int) ((event.getY() - dst.top) / dst.height() * bitmap.getHeight());
        if (px < 0 || py < 0 || px >= bitmap.getWidth() || py >= bitmap.getHeight()) {
            if (action == MotionEvent.ACTION_UP && strokeSnapshot != null) {
                pushUndoState(strokeSnapshot);
                strokeSnapshot = null;
            }
            return true;
        }

        if (activeTool == Tool.EYEDROPPER) {
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                int c = bitmap.getPixel(px, py);
                if (Color.alpha(c) > 0) {
                    activeColor = c;
                    if (listener != null) listener.onColorPicked(c);
                }
            }
            return true;
        }

        if (activeTool == Tool.FILL) {
            if (action == MotionEvent.ACTION_DOWN) {
                pushUndoState(snapshot());
                floodFill(px, py, activeColor);
                invalidate();
                if (listener != null) listener.onBitmapChanged(bitmap);
            }
            return true;
        }

        if (action == MotionEvent.ACTION_DOWN) {
            strokeSnapshot = snapshot();
        }
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            int drawColor = (activeTool == Tool.ERASER) ? Color.TRANSPARENT : activeColor;
            bitmap.setPixel(px, py, drawColor);
            if (mirrorX) {
                int mx = bitmap.getWidth() - 1 - px;
                bitmap.setPixel(mx, py, drawColor);
            }
            invalidate();
            if (listener != null) listener.onBitmapChanged(bitmap);
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (strokeSnapshot != null) {
                pushUndoState(strokeSnapshot);
                strokeSnapshot = null;
            }
        }
        return true;
    }

    private void floodFill(int sx, int sy, int replacement) {
        int target = bitmap.getPixel(sx, sy);
        if (target == replacement) return;
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        ArrayDeque<Integer> q = new ArrayDeque<>();
        q.add(sy * w + sx);
        while (!q.isEmpty()) {
            int idx = q.poll();
            int x = idx % w;
            int y = idx / w;
            if (bitmap.getPixel(x, y) != target) continue;
            bitmap.setPixel(x, y, replacement);
            if (x > 0) q.add(idx - 1);
            if (x + 1 < w) q.add(idx + 1);
            if (y > 0) q.add(idx - w);
            if (y + 1 < h) q.add(idx + w);
        }
    }
}
