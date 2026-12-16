package org.levimc.launcher.nltools;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class NLModel3DView extends View {

    public static final class Cube {
        public final float ox, oy, oz;
        public final float sx, sy, sz;
        public final int color;

        public Cube(float ox, float oy, float oz, float sx, float sy, float sz, int color) {
            this.ox = ox; this.oy = oy; this.oz = oz;
            this.sx = sx; this.sy = sy; this.sz = sz;
            this.color = color;
        }
    }

    private static final class Face {
        final float[] x = new float[4];
        final float[] y = new float[4];
        final float depth;
        final int fill;
        Face(float[] px, float[] py, float depth, int fill) {
            System.arraycopy(px, 0, this.x, 0, 4);
            System.arraycopy(py, 0, this.y, 0, 4);
            this.depth = depth;
            this.fill = fill;
        }
    }

    private final List<Cube> cubes = new ArrayList<>();
    private float yaw = 0.65f;
    private float pitch = 0.40f;
    private float zoom = 9.5f;
    private boolean wireframe = true;
    private float lastX, lastY;

    private final Paint facePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public NLModel3DView(Context ctx) {
        super(ctx);
        facePaint.setStyle(Paint.Style.FILL);
        edgePaint.setStyle(Paint.Style.STROKE);
        edgePaint.setStrokeWidth(2f);
        edgePaint.setColor(0xFF06B6D4);
        axisPaint.setColor(0xFF1E293B);
        axisPaint.setStrokeWidth(2f);
    }

    public void setCubes(List<Cube> list) {
        cubes.clear();
        cubes.addAll(list);
        invalidate();
    }

    public void adjustZoom(float factor) {
        zoom = Math.max(3f, Math.min(28f, zoom * factor));
        invalidate();
    }

    public void toggleWireframe() {
        wireframe = !wireframe;
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            lastX = e.getX();
            lastY = e.getY();
        } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
            yaw += (e.getX() - lastX) * 0.012f;
            pitch = Math.max(-1.35f, Math.min(1.35f, pitch + (e.getY() - lastY) * 0.012f));
            lastX = e.getX();
            lastY = e.getY();
            invalidate();
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(0xFF050814);
        float cx = getWidth() / 2f;
        float cy = getHeight() * 0.62f;

        // Subtle ground grid lines
        canvas.drawLine(0, cy, getWidth(), cy, axisPaint);
        canvas.drawLine(cx, 0, cx, getHeight(), axisPaint);

        double cyaw = Math.cos(yaw), syaw = Math.sin(yaw);
        double cpitch = Math.cos(pitch), spitch = Math.sin(pitch);

        List<Face> faces = new ArrayList<>();
        int[][] quads = {
                {0, 1, 2, 3}, {4, 5, 6, 7},
                {0, 1, 5, 4}, {2, 3, 7, 6},
                {1, 2, 6, 5}, {0, 3, 7, 4}
        };
        float[] shade = {0.78f, 0.95f, 0.62f, 1.0f, 0.85f, 0.72f};

        for (Cube c : cubes) {
            float x0 = c.ox, x1 = c.ox + c.sx;
            float y0 = c.oy, y1 = c.oy + c.sy;
            float z0 = c.oz, z1 = c.oz + c.sz;
            float[][] v = {
                    {x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0},
                    {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}
            };
            float[] sx = new float[8];
            float[] sy = new float[8];
            float[] sz = new float[8];
            for (int i = 0; i < 8; i++) {
                float rx = (float) (v[i][0] * cyaw - v[i][2] * syaw);
                float rz1 = (float) (v[i][0] * syaw + v[i][2] * cyaw);
                float ry = (float) (v[i][1] * cpitch - rz1 * spitch);
                float rz = (float) (v[i][1] * spitch + rz1 * cpitch);
                sx[i] = cx + rx * zoom;
                sy[i] = cy - ry * zoom;
                sz[i] = rz;
            }
            for (int f = 0; f < 6; f++) {
                int[] q = quads[f];
                float avgZ = (sz[q[0]] + sz[q[1]] + sz[q[2]] + sz[q[3]]) / 4f;
                int col = shadeColor(c.color, shade[f]);
                faces.add(new Face(
                        new float[]{sx[q[0]], sx[q[1]], sx[q[2]], sx[q[3]]},
                        new float[]{sy[q[0]], sy[q[1]], sy[q[2]], sy[q[3]]},
                        avgZ, col
                ));
            }
        }

        Collections.sort(faces, (a, b) -> Float.compare(a.depth, b.depth));
        Path path = new Path();
        for (Face f : faces) {
            path.reset();
            path.moveTo(f.x[0], f.y[0]);
            path.lineTo(f.x[1], f.y[1]);
            path.lineTo(f.x[2], f.y[2]);
            path.lineTo(f.x[3], f.y[3]);
            path.close();
            facePaint.setColor(f.fill);
            canvas.drawPath(path, facePaint);
            if (wireframe) canvas.drawPath(path, edgePaint);
        }
    }

    private int shadeColor(int c, float f) {
        int r = Math.min(255, Math.round(Color.red(c) * f));
        int g = Math.min(255, Math.round(Color.green(c) * f));
        int b = Math.min(255, Math.round(Color.blue(c) * f));
        return Color.rgb(r, g, b);
    }
}
