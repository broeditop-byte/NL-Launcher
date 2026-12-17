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
import java.util.Deque;

public class NLPixelCanvasView extends View {
    public static final int TOOL_PENCIL = 0;
    public static final int TOOL_ERASER = 1;
    public static final int TOOL_FILL = 2;
    public static final int TOOL_PICKER = 3;
    public static final int TOOL_PAN = 4;

    public interface OnCanvasChangeListener {
        void onBitmapChanged(Bitmap bitmap);
        void onColorPicked(int color);
    }

    private Bitmap bitmap;
    private int currentTool = TOOL_PENCIL;
    private int currentColor = 0xFF06B6D4;
    private int brushSize = 1;
    private boolean mirrorX = false;
    private boolean showGrid = true;

    private float zoom = 1.0f;
    private float panX = 0f;
    private float panY = 0f;
    private float lastTouchX = 0f;
    private float lastTouchY = 0f;
    private boolean strokeSaved = false;

    private Rect guideRect = null;
    private OnCanvasChangeListener listener;

    private final Deque<Bitmap> undoStack = new ArrayDeque<>();
    private final Deque<Bitmap> redoStack = new ArrayDeque<>();
    private static final int MAX_HISTORY = 30;

    private final Paint bmpPaint = new Paint();
    private final Paint gridPaint = new Paint();
    private final Paint checkerLight = new Paint();
    private final Paint checkerDark = new Paint();
    private final Paint borderPaint = new Paint();
    private final Paint guidePaint = new Paint();

    public NLPixelCanvasView(Context context) {
        super(context);
        bmpPaint.setFilterBitmap(false);
        bmpPaint.setAntiAlias(false);
        bmpPaint.setDither(false);

        gridPaint.setColor(0x38FFFFFF);
        gridPaint.setStrokeWidth(1f);

        checkerLight.setColor(0xFF1E293B);
        checkerDark.setColor(0xFF0F172A);

        borderPaint.setColor(0xFF06B6D4);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(3f);

        guidePaint.setColor(0x9938BDF8);
        guidePaint.setStyle(Paint.Style.STROKE);
        guidePaint.setStrokeWidth(3f);
    }

    public void setListener(OnCanvasChangeListener l) {
        this.listener = l;
    }

    public void setGuideRect(Rect rect) {
        this.guideRect = rect;
        invalidate();
    }

    public void setBitmap(Bitmap bmp) {
        if (bmp == null) return;
        this.bitmap = bmp.copy(Bitmap.Config.ARGB_8888, true);
        undoStack.clear();
        redoStack.clear();
        resetView();
        notifyChanged();
    }

    public Bitmap getBitmap() {
        return bitmap;
    }

    public void setTool(int tool) {
        this.currentTool = tool;
    }

    public int getTool() {
        return currentTool;
    }

    public void setColor(int color) {
        this.currentColor = color;
    }

    public int getColor() {
        return currentColor;
    }

    public void setBrushSize(int size) {
        this.brushSize = Math.max(1, Math.min(3, size));
    }

    public int getBrushSize() {
        return brushSize;
    }

    public void setMirrorX(boolean enabled) {
        this.mirrorX = enabled;
    }

    public boolean isMirrorX() {
        return mirrorX;
    }

    public void setShowGrid(boolean show) {
        this.showGrid = show;
        invalidate();
    }

    public boolean isShowGrid() {
        return showGrid;
    }

    public void zoomIn() {
        zoom = Math.min(6.0f, zoom * 1.25f);
        invalidate();
    }

    public void zoomOut() {
        zoom = Math.max(0.5f, zoom / 1.25f);
        invalidate();
    }

    public void resetView() {
        zoom = 1.0f;
        panX = 0f;
        panY = 0f;
        invalidate();
    }

    private void pushUndo() {
        if (bitmap == null) return;
        if (undoStack.size() >= MAX_HISTORY) {
            undoStack.removeLast();
        }
        undoStack.push(bitmap.copy(Bitmap.Config.ARGB_8888, true));
        redoStack.clear();
    }

    public boolean undo() {
        if (undoStack.isEmpty() || bitmap == null) return false;
        redoStack.push(bitmap.copy(Bitmap.Config.ARGB_8888, true));
        bitmap = undoStack.pop();
        invalidate();
        notifyChanged();
        return true;
    }

    public boolean redo() {
        if (redoStack.isEmpty() || bitmap == null) return false;
        undoStack.push(bitmap.copy(Bitmap.Config.ARGB_8888, true));
        bitmap = redoStack.pop();
        invalidate();
        notifyChanged();
        return true;
    }

    private RectF computeDrawRect() {
        int vw = getWidth();
        int vh = getHeight();
        if (bitmap == null || vw <= 0 || vh <= 0) return new RectF(0, 0, vw, vh);
        float bw = bitmap.getWidth();
        float bh = bitmap.getHeight();
        float pad = 16f;
        float availW = Math.max(1f, vw - pad * 2f);
        float availH = Math.max(1f, vh - pad * 2f);
        float baseScale = Math.min(availW / bw, availH / bh);
        float drawW = bw * baseScale * zoom;
        float drawH = bh * baseScale * zoom;
        float left = (vw - drawW) * 0.5f + panX;
        float top = (vh - drawH) * 0.5f + panY;
        return new RectF(left, top, left + drawW, top + drawH);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(0xFF070C16);
        if (bitmap == null) return;

        RectF dst = computeDrawRect();
        int bw = bitmap.getWidth();
        int bh = bitmap.getHeight();
        float cellW = dst.width() / bw;
        float cellH = dst.height() / bh;

        canvas.save();
        canvas.clipRect(dst);

        int checkStep = Math.max(1, bw / 16);
        float tileW = cellW * checkStep;
        float tileH = cellH * checkStep;
        int cols = (int) Math.ceil(dst.width() / Math.max(4f, tileW));
        int rows = (int) Math.ceil(dst.height() / Math.max(4f, tileH));
        float stepW = Math.max(4f, tileW);
        float stepH = Math.max(4f, tileH);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                float x0 = dst.left + c * stepW;
                float y0 = dst.top + r * stepH;
                canvas.drawRect(x0, y0, x0 + stepW, y0 + stepH, ((r + c) % 2 == 0) ? checkerLight : checkerDark);
            }
        }

        canvas.drawBitmap(bitmap, null, dst, bmpPaint);

        if (showGrid && cellW >= 6f) {
            for (int x = 1; x < bw; x++) {
                float lx = dst.left + x * cellW;
                canvas.drawLine(lx, dst.top, lx, dst.bottom, gridPaint);
            }
            for (int y = 1; y < bh; y++) {
                float ly = dst.top + y * cellH;
                canvas.drawLine(dst.left, ly, dst.right, ly, gridPaint);
            }
        }

        if (guideRect != null) {
            float gx0 = dst.left + guideRect.left * cellW;
            float gy0 = dst.top + guideRect.top * cellH;
            float gx1 = dst.left + guideRect.right * cellW;
            float gy1 = dst.top + guideRect.bottom * cellH;
            canvas.drawRect(gx0, gy0, gx1, gy1, guidePaint);
        }

        canvas.restore();
        canvas.drawRect(dst, borderPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (bitmap == null) return false;
        float tx = event.getX();
        float ty = event.getY();

        if (currentTool == TOOL_PAN) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                lastTouchX = tx;
                lastTouchY = ty;
            } else if (event.getAction() == MotionEvent.ACTION_MOVE) {
                panX += (tx - lastTouchX);
                panY += (ty - lastTouchY);
                lastTouchX = tx;
                lastTouchY = ty;
                invalidate();
            }
            return true;
        }

        RectF dst = computeDrawRect();
        int px = (int) Math.floor((tx - dst.left) / (dst.width() / bitmap.getWidth()));
        int py = (int) Math.floor((ty - dst.top) / (dst.height() / bitmap.getHeight()));

        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            strokeSaved = false;
            if (px < 0 || py < 0 || px >= bitmap.getWidth() || py >= bitmap.getHeight()) return true;
            if (currentTool == TOOL_PICKER) {
                int picked = bitmap.getPixel(px, py);
                if (Color.alpha(picked) > 0) {
                    currentColor = picked;
                    if (listener != null) listener.onColorPicked(picked);
                }
                return true;
            }
            if (currentTool == TOOL_FILL) {
                pushUndo();
                floodFill(px, py, currentColor);
                invalidate();
                notifyChanged();
                return true;
            }
            applyBrush(px, py);
        } else if (event.getAction() == MotionEvent.ACTION_MOVE) {
            if (currentTool == TOOL_PENCIL || currentTool == TOOL_ERASER) {
                if (px >= 0 && py >= 0 && px < bitmap.getWidth() && py < bitmap.getHeight()) {
                    applyBrush(px, py);
                }
            }
        } else if (event.getAction() == MotionEvent.ACTION_UP) {
            strokeSaved = false;
        }
        return true;
    }

    private void applyBrush(int cx, int cy) {
        if (!strokeSaved) {
            pushUndo();
            strokeSaved = true;
        }
        int col = (currentTool == TOOL_ERASER) ? Color.TRANSPARENT : currentColor;
        int half = brushSize / 2;
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        for (int dy = -half; dy <= half; dy++) {
            for (int dx = -half; dx <= half; dx++) {
                if (brushSize == 2 && (dx > 0 || dy > 0)) continue;
                int x = cx + dx;
                int y = cy + dy;
                if (x >= 0 && x < w && y >= 0 && y < h) {
                    bitmap.setPixel(x, y, col);
                    if (mirrorX) {
                        int mx = w - 1 - x;
                        if (mx >= 0 && mx < w) bitmap.setPixel(mx, y, col);
                    }
                }
            }
        }
        invalidate();
        notifyChanged();
    }

    private void floodFill(int sx, int sy, int fillCol) {
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        int target = bitmap.getPixel(sx, sy);
        if (target == fillCol) return;
        int[] stack = new int[w * h];
        int sp = 0;
        stack[sp++] = sy * w + sx;
        boolean[] visited = new boolean[w * h];
        while (sp > 0) {
            int idx = stack[--sp];
            if (visited[idx]) continue;
            visited[idx] = true;
            int x = idx % w;
            int y = idx / w;
            if (bitmap.getPixel(x, y) != target) continue;
            bitmap.setPixel(x, y, fillCol);
            if (x > 0) stack[sp++] = y * w + (x - 1);
            if (x + 1 < w) stack[sp++] = y * w + (x + 1);
            if (y > 0) stack[sp++] = (y - 1) * w + x;
            if (y + 1 < h) stack[sp++] = (y + 1) * w + x;
        }
    }

    private void notifyChanged() {
        if (listener != null && bitmap != null) {
            listener.onBitmapChanged(bitmap);
        }
    }
}
