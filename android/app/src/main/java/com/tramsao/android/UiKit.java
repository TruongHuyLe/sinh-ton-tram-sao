package com.tramsao.android;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class UiKit {
    public static int dp(Context ctx, float dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }

    public static Drawable roundedBox(Context ctx, int fill, int stroke, float radiusDp, float strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(dp(ctx, radiusDp));
        if (stroke != 0 && strokeDp > 0) {
            d.setStroke(Math.max(1, dp(ctx, strokeDp)), stroke);
        }
        return d;
    }

    public static Drawable buttonBackground(Context ctx, boolean primary, int customAccent) {
        int normalFill = primary ? (customAccent != 0 ? customAccent : Palette.ACCENT) : Palette.PANEL;
        int pressedFill = Palette.darker(normalFill);
        int disabledFill = Palette.BG;
        int normalStroke = primary ? normalFill : Palette.LINE;

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {-android.R.attr.state_enabled},
                roundedBox(ctx, disabledFill, Palette.withAlpha(Palette.LINE, 110), 10f, 1.2f));
        states.addState(new int[] {android.R.attr.state_pressed},
                roundedBox(ctx, pressedFill, Palette.TEXT, 10f, 1.5f));
        states.addState(new int[] {},
                roundedBox(ctx, normalFill, normalStroke, 10f, 1.2f));
        return states;
    }

    public static TextView label(Context ctx, String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL);
        return tv;
    }

    public static TextView monoLabel(Context ctx, String text, float sp, int color) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        return tv;
    }

    public static Button button(Context ctx, String title, boolean primary, Runnable action) {
        return button(ctx, title, primary, 0, action);
    }

    public static Button button(Context ctx, String title, boolean primary, int accent, Runnable action) {
        Button btn = new Button(ctx);
        btn.setText(title);
        btn.setAllCaps(false);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        btn.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        btn.setTextColor(primary ? Palette.BG : Palette.TEXT);
        btn.setBackground(buttonBackground(ctx, primary, accent));
        btn.setPadding(dp(ctx, 14), dp(ctx, 10), dp(ctx, 14), dp(ctx, 10));
        btn.setMinHeight(dp(ctx, 44));
        btn.setMinimumHeight(dp(ctx, 44));
        btn.setMinWidth(0);
        btn.setMinimumWidth(0);
        if (action != null) {
            btn.setOnClickListener(v -> action.run());
        }
        return btn;
    }

    public static Button compactButton(Context ctx, String title, boolean primary, Runnable action) {
        Button btn = button(ctx, title, primary, action);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        btn.setPadding(dp(ctx, 10), dp(ctx, 6), dp(ctx, 10), dp(ctx, 6));
        btn.setMinHeight(dp(ctx, 36));
        btn.setMinimumHeight(dp(ctx, 36));
        return btn;
    }

    public static Button repeatButton(Context ctx, String symbol, Runnable stepAction) {
        Button btn = new Button(ctx);
        btn.setText(symbol);
        btn.setAllCaps(false);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        btn.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        btn.setTextColor(Palette.TEXT);
        btn.setBackground(buttonBackground(ctx, false, 0));
        btn.setPadding(0, 0, 0, 0);
        btn.setGravity(Gravity.CENTER);
        btn.setMinHeight(0);
        btn.setMinimumHeight(0);
        btn.setMinWidth(0);
        btn.setMinimumWidth(0);

        final Handler handler = new Handler(Looper.getMainLooper());
        final Runnable repeater = new Runnable() {
            @Override
            public void run() {
                if (btn.isPressed()) {
                    stepAction.run();
                    handler.postDelayed(this, 165L);
                }
            }
        };
        btn.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    v.setPressed(true);
                    stepAction.run();
                    handler.removeCallbacks(repeater);
                    handler.postDelayed(repeater, 230L);
                    return true;
                }
                case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.setPressed(false);
                    handler.removeCallbacks(repeater);
                    return true;
                }
                default -> {
                    return false;
                }
            }
        });
        return btn;
    }

    public static EditText inputField(Context ctx, String hint, boolean password) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(Palette.withAlpha(Palette.MUTED, 150));
        et.setTextColor(Palette.TEXT);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        et.setSingleLine(true);
        et.setInputType(password
                ? (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD)
                : (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        et.setBackground(roundedBox(ctx, Palette.BG, Palette.LINE, 8f, 1.2f));
        et.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        return et;
    }

    public static CheckBox checkBox(Context ctx, String text, boolean checked, int textColor) {
        CheckBox cb = new CheckBox(ctx);
        cb.setText(text);
        cb.setChecked(checked);
        cb.setTextColor(textColor);
        cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        return cb;
    }

    public static LinearLayout card(Context ctx) {
        return card(ctx, Palette.PANEL, Palette.LINE);
    }

    public static LinearLayout card(Context ctx, int fill, int stroke) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(roundedBox(ctx, fill, stroke, 12f, 1.2f));
        int p = dp(ctx, 14);
        box.setPadding(p, p, p, p);
        return box;
    }

    public static LinearLayout premiumCard(Context ctx, int accent) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        Drawable outer = roundedBox(ctx, Palette.PANEL, Palette.GOLD, 12f, 1.4f);
        Drawable inner = roundedBox(ctx, Palette.PANEL, Palette.withAlpha(accent, 140), 10f, 1.2f);
        LayerDrawable layered = new LayerDrawable(new Drawable[] {outer, inner});
        int inset = dp(ctx, 3);
        layered.setLayerInset(1, inset, inset, inset, inset);
        box.setBackground(layered);
        int p = dp(ctx, 13);
        box.setPadding(p, p, p, p);
        return box;
    }

    public static LinearLayout row(Context ctx) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    public static LinearLayout.LayoutParams weighted(Context ctx, float weight, int marginEndDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
        lp.setMarginEnd(dp(ctx, marginEndDp));
        return lp;
    }

    public static LinearLayout.LayoutParams fullWidth(Context ctx, int marginBottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, marginBottomDp);
        return lp;
    }

    public static final class MeterBar extends View {
        private int max = 100;
        private int value = 100;
        private int barColor = Palette.ACCENT;
        private String label = "100%";
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();
        private final float density;

        public MeterBar(Context ctx) {
            super(ctx);
            this.density = ctx.getResources().getDisplayMetrics().density;
            fill.setStyle(Paint.Style.FILL);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(1.1f * density);
            text.setTypeface(Typeface.MONOSPACE);
            text.setFakeBoldText(true);
            text.setTextAlign(Paint.Align.CENTER);
            text.setTextSize(11.5f * density);
        }

        public void setState(int value, int max, int color, String label) {
            this.value = Math.max(0, Math.min(max, value));
            this.max = Math.max(1, max);
            this.barColor = color;
            this.label = label;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float r = 6f * density;
            fill.setColor(Palette.BG);
            rf.set(0, 0, w, h);
            canvas.drawRoundRect(rf, r, r, fill);

            float frac = value / (float) max;
            if (frac > 0f) {
                fill.setColor(barColor);
                rf.set(1.5f, 1.5f, Math.max(r, (w - 1.5f) * frac), h - 1.5f);
                canvas.drawRoundRect(rf, r - 1f, r - 1f, fill);
            }

            stroke.setColor(Palette.LINE);
            rf.set(0.5f, 0.5f, w - 0.5f, h - 0.5f);
            canvas.drawRoundRect(rf, r, r, stroke);

            text.setColor(frac > 0.55f ? Palette.BG : Palette.TEXT);
            Paint.FontMetrics fm = text.getFontMetrics();
            float ty = (h - fm.ascent - fm.descent) * 0.5f;
            canvas.drawText(label, w * 0.5f, ty, text);
        }
    }

    public static final class GlyphBadgeView extends View {
        private final char glyph;
        private final int accent;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();
        private final Path path = new Path();

        public GlyphBadgeView(Context ctx, char glyph, int accent) {
            super(ctx);
            this.glyph = glyph;
            this.accent = accent != 0 ? accent : StationMapView.tileColor(glyph, true);
            fill.setStyle(Paint.Style.FILL);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float r = w * 0.24f;
            fill.setColor(Palette.BG);
            rf.set(0, 0, w, h);
            canvas.drawRoundRect(rf, r, r, fill);
            fill.setColor(Palette.withAlpha(accent, 34));
            canvas.drawRoundRect(rf, r, r, fill);
            stroke.setColor(Palette.withAlpha(accent, 145));
            stroke.setStrokeWidth(Math.max(1.2f, w * 0.03f));
            rf.set(1f, 1f, w - 1f, h - 1f);
            canvas.drawRoundRect(rf, r, r, stroke);
            StationMapView.drawGlyph(canvas, glyph, w * 0.5f, h * 0.5f, w / 36f,
                    accent, true, 0L, false, fill, stroke, rf, path);
        }
    }

    public static final class SkinPortraitView extends View {
        private final Skin skin;

        public SkinPortraitView(Context ctx, Skin skin) {
            super(ctx);
            this.skin = skin;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            long now = System.currentTimeMillis();
            SkinRenderer.paintCardBackdrop(skin, canvas, w, h, now);
            // Leave comfortable margin so VIP halos, horns, seraph wings and tilted rings never clip
            float size = Math.min(w * 0.66f, h * 0.72f);
            if (size > 0f) {
                SkinRenderer.paint(skin, canvas, (w - size) * 0.5f, (h - size) * 0.5f - h * 0.02f, size, now);
            }
        }
    }

    private UiKit() {}
}
