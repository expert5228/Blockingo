package org.expert5.blockingo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;

import java.util.Random;

public class MainActivity extends Activity {
    private GameView gameView;
    private AlertDialog gameOverDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        gameView = new GameView(this);
        setContentView(gameView);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (gameView != null) gameView.saveBest();
    }

    void showGameOverPopup(final int finalScore, final int recordScore) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (isFinishing()) return;
                if (gameOverDialog != null && gameOverDialog.isShowing()) {
                    gameOverDialog.dismiss();
                }
                gameOverDialog = new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Game Over")
                        .setMessage("Your score: " + finalScore + ", your record: " + recordScore)
                        .setCancelable(false)
                        .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                if (gameView != null) {
                                    gameView.startNewRoundAfterDialog();
                                }
                            }
                        })
                        .create();
                gameOverDialog.show();
            }
        });
    }

    private static final class GameView extends View {
        private static final int GRID = 8;
        private static final int[][][] SHAPES = {
            {{1}},
            {{1, 1}},
            {{1}, {1}},
            {{1, 1, 1}},
            {{1}, {1}, {1}},
            {{1, 1}, {1, 1}},
            {{1, 0}, {1, 0}, {1, 1}},
            {{0, 1}, {0, 1}, {1, 1}},
            {{1, 1, 1}, {0, 1, 0}},
            {{1, 1, 0}, {0, 1, 1}},
            {{0, 1, 1}, {1, 1, 0}}
        };
        private static final int[] COLORS = {
            0xFFE53935, 0xFF1E88E5, 0xFF43A047, 0xFFFB8C00, 0xFF8E24AA, 0xFF00ACC1
        };

        private final int[][] board = new int[GRID][GRID];
        private final int[] slotShape = new int[3];
        private final int[] slotColor = new int[3];
        private final boolean[] slotUsed = new boolean[3];

        private final Paint paint = new Paint();
        private final Random rng = new Random();
        private final SharedPreferences prefs;

        private int score = 0;
        private int best = 0;
        private boolean gameOver = false;

        private int activeSlot = -1;
        private float touchX, touchY;
        private int boardLeft, boardTop, cellSize;
        private int slotTop, slotHeight;

        private final boolean[] fullRow = new boolean[GRID];
        private final boolean[] fullCol = new boolean[GRID];

        GameView(Context ctx) {
            super(ctx);
            prefs = ctx.getSharedPreferences("blockingo_prefs", Context.MODE_PRIVATE);
            best = prefs.getInt("best", 0);
            paint.setAntiAlias(false);
            dealSlots();
        }

        void saveBest() {
            if (score > best) best = score;
            prefs.edit().putInt("best", best).commit();
        }

        void startNewRoundAfterDialog() {
            gameOver = false;
            activeSlot = -1;
            dealSlots();
            invalidate();
        }

        private void clearBoardAndResetScore() {
            for (int r = 0; r < GRID; r++) {
                for (int c = 0; c < GRID; c++) board[r][c] = 0;
            }
            score = 0;
            activeSlot = -1;
        }

        private void triggerGameOver() {
            int finalScore = score;
            if (finalScore > best) best = finalScore;
            saveBest();
            int recordScore = best;

            clearBoardAndResetScore();
            gameOver = true;
            sound.playGameOver();
            invalidate();

            Context ctx = getContext();
            if (ctx instanceof MainActivity) {
                ((MainActivity) ctx).showGameOverPopup(finalScore, recordScore);
            }
        }

        private void dealSlots() {
            for (int i = 0; i < 3; i++) {
                int idx = rng.nextInt(SHAPES.length);
                slotShape[i] = idx;
                slotColor[i] = COLORS[rng.nextInt(COLORS.length)];
                slotUsed[i] = false;
            }
            if (!hasAnyMove()) {
                triggerGameOver();
            }
        }

        private boolean allSlotsUsed() {
            return slotUsed[0] && slotUsed[1] && slotUsed[2];
        }

        private boolean canPlace(int[][] shape, int gx, int gy) {
            int h = shape.length;
            int w = shape[0].length;
            if (gx < 0 || gy < 0 || gx + w > GRID || gy + h > GRID) return false;
            for (int r = 0; r < h; r++) {
                for (int c = 0; c < w; c++) {
                    if (shape[r][c] != 0 && board[gy + r][gx + c] != 0) return false;
                }
            }
            return true;
        }

        private boolean hasAnyMove() {
            for (int s = 0; s < 3; s++) {
                if (slotUsed[s]) continue;
                int[][] shape = SHAPES[slotShape[s]];
                for (int r = 0; r < GRID; r++) {
                    for (int c = 0; c < GRID; c++) {
                        if (canPlace(shape, c, r)) return true;
                    }
                }
            }
            return false;
        }

        private void placeShape(int slot, int gx, int gy) {
            int[][] shape = SHAPES[slotShape[slot]];
            int color = slotColor[slot];
            int placedCells = 0;

            for (int r = 0; r < shape.length; r++) {
                for (int c = 0; c < shape[0].length; c++) {
                    if (shape[r][c] != 0) {
                        board[gy + r][gx + c] = color;
                        placedCells++;
                    }
                }
            }
            slotUsed[slot] = true;

            for (int i = 0; i < GRID; i++) {
                fullRow[i] = true;
                fullCol[i] = true;
            }
            for (int r = 0; r < GRID; r++) {
                for (int c = 0; c < GRID; c++) {
                    if (board[r][c] == 0) {
                        fullRow[r] = false;
                        fullCol[c] = false;
                    }
                }
            }

            int lines = 0;
            for (int r = 0; r < GRID; r++) {
                if (fullRow[r]) {
                    lines++;
                    for (int c = 0; c < GRID; c++) board[r][c] = 0;
                }
            }
            for (int c = 0; c < GRID; c++) {
                if (fullCol[c]) {
                    lines++;
                    for (int r = 0; r < GRID; r++) board[r][c] = 0;
                }
            }

            if (lines > 0) {
                sound.playClear(lines);
            } else {
                sound.playPlace();
            }

            score += placedCells + lines * lines * 10;
            if (score > best) best = score;

            if (allSlotsUsed()) {
                dealSlots();
            } else if (!hasAnyMove()) {
                triggerGameOver();
            }
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            int pad = Math.max(8, w / 24);
            int hudReserve = Math.max(54, h / 9);
            cellSize = (w - pad * 2) / GRID;
            boardLeft = (w - cellSize * GRID) / 2;
            boardTop = hudReserve + pad;
            slotTop = boardTop + cellSize * GRID + pad * 2;
            slotHeight = Math.max(cellSize * 3, h - slotTop - pad);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            canvas.drawColor(0xFF000000);

            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(0xFFFFFFFF);
            paint.setTextSize(Math.max(26f, cellSize * 0.78f));
            float scoreY = Math.max(28f, cellSize * 0.72f);
            canvas.drawText(String.valueOf(score), w * 0.5f, scoreY, paint);

            paint.setColor(0xFF9E9E9E);
            paint.setTextSize(Math.max(13f, cellSize * 0.34f));
            canvas.drawText("Best: " + best, w * 0.5f, scoreY + Math.max(18f, cellSize * 0.42f), paint);
            paint.setTextAlign(Paint.Align.LEFT);

            for (int r = 0; r < GRID; r++) {
                for (int c = 0; c < GRID; c++) {
                    int x = boardLeft + c * cellSize;
                    int y = boardTop + r * cellSize;
                    int val = board[r][c];

                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(val == 0 ? 0xFF2C2C2C : val);
                    canvas.drawRect(x + 2, y + 2, x + cellSize - 2, y + cellSize - 2, paint);

                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(1.5f);
                    paint.setColor(0xFF5A5A5A);
                    canvas.drawRect(x, y, x + cellSize, y + cellSize, paint);
                }
            }
            paint.setStyle(Paint.Style.FILL);

            int slotW = w / 3;
            for (int s = 0; s < 3; s++) {
                if (slotUsed[s] || s == activeSlot) continue;
                int[][] shape = SHAPES[slotShape[s]];
                int mini = Math.max(8, cellSize / 2);
                int sw = shape[0].length * mini;
                int sh = shape.length * mini;
                int sx = s * slotW + (slotW - sw) / 2;
                int sy = slotTop + (slotHeight - sh) / 2;
                paint.setColor(slotColor[s]);
                for (int r = 0; r < shape.length; r++) {
                    for (int c = 0; c < shape[0].length; c++) {
                        if (shape[r][c] != 0) {
                            canvas.drawRect(sx + c * mini + 1, sy + r * mini + 1,
                                    sx + (c + 1) * mini - 1, sy + (r + 1) * mini - 1, paint);
                        }
                    }
                }
            }

            if (activeSlot != -1 && !gameOver) {
                int[][] shape = SHAPES[slotShape[activeSlot]];
                float lift = cellSize * 2.2f;
                float originX = touchX - (shape[0].length * cellSize) * 0.5f;
                float originY = touchY - lift - (shape.length * cellSize) * 0.5f;

                int gx = Math.round((originX - boardLeft) / (float) cellSize);
                int gy = Math.round((originY - boardTop) / (float) cellSize);
                if (canPlace(shape, gx, gy)) {
                    paint.setColor(0x33FFFFFF);
                    for (int r = 0; r < shape.length; r++) {
                        for (int c = 0; c < shape[0].length; c++) {
                            if (shape[r][c] != 0) {
                                int px = boardLeft + (gx + c) * cellSize;
                                int py = boardTop + (gy + r) * cellSize;
                                canvas.drawRect(px + 2, py + 2, px + cellSize - 2, py + cellSize - 2, paint);
                            }
                        }
                    }
                }

                paint.setColor(slotColor[activeSlot]);
                for (int r = 0; r < shape.length; r++) {
                    for (int c = 0; c < shape[0].length; c++) {
                        if (shape[r][c] != 0) {
                            float px = originX + c * cellSize;
                            float py = originY + r * cellSize;
                            canvas.drawRect(px + 2, py + 2, px + cellSize - 2, py + cellSize - 2, paint);
                        }
                    }
                }
            }

            if (gameOver) {
                paint.setColor(0x88000000);
                canvas.drawRect(0, 0, w, h, paint);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getAction();
            touchX = event.getX();
            touchY = event.getY();

            if (gameOver) {
                return true;
            }

            if (action == MotionEvent.ACTION_DOWN) {
                if (touchY >= slotTop) {
                    int s = (int) (touchX / (getWidth() / 3f));
                    if (s >= 0 && s < 3 && !slotUsed[s]) {
                        activeSlot = s;
                        sound.playPickup();
                        invalidate();
                    }
                }
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (activeSlot != -1) invalidate();
                return true;
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                if (activeSlot != -1) {
                    int[][] shape = SHAPES[slotShape[activeSlot]];
                    float lift = cellSize * 2.2f;
                    float originX = touchX - (shape[0].length * cellSize) * 0.5f;
                    float originY = touchY - lift - (shape.length * cellSize) * 0.5f;
                    int gx = Math.round((originX - boardLeft) / (float) cellSize);
                    int gy = Math.round((originY - boardTop) / (float) cellSize);
                    if (canPlace(shape, gx, gy)) {
                        placeShape(activeSlot, gx, gy);
                    }
                    activeSlot = -1;
                    invalidate();
                }
                return true;
            }
            return super.onTouchEvent(event);
        }
    }
}

