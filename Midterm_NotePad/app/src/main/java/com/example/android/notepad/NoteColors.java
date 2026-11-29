package com.example.android.notepad;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;

/**
 * 笔记配色表。
 *
 * 期中扩展：每条笔记可选一种颜色，整个卡片背景铺满该颜色（而不是只显示一个小色块）。
 * 颜色都取自 iOS 备忘录那种低饱和淡彩，保证深色文字在任何底色上都清晰。
 */
public final class NoteColors {

    /** 可选的笔记颜色（索引即数据库中存放的值） */
    public static final int[] COLORS = new int[] {
            0xD9FFFFFF, // 0 玻璃白（默认）
            0xFFFFF0B8, // 1 柠檬黄
            0xFFC8F0D8, // 2 薄荷绿
            0xFFC7E2FF, // 3 天蓝
            0xFFE1D4FF, // 4 淡紫
            0xFFFFD2E0, // 5 樱粉
            0xFFFFD8BC, // 6 杏橙
            0xFFE3E6EA, // 7 石墨灰
            0xFFFFF6CC  // 8 象牙白
    };

    public static final String[] NAMES = new String[] {
            "玻璃白", "柠檬黄", "薄荷绿", "天蓝", "淡紫", "樱粉", "杏橙", "石墨灰", "象牙白"
    };

    private NoteColors() {
    }

    /** 取颜色，越界时回落到默认玻璃白 */
    public static int color(int index) {
        if (index < 0 || index >= COLORS.length) {
            return COLORS[0];
        }
        return COLORS[index];
    }

    /** 相对亮度，用于决定文字用深色还是浅色 */
    private static double luminance(int color) {
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        return (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
    }

    /** 主文字颜色：浅底用近黑，深底用白色 */
    public static int textPrimary(int color) {
        return luminance(color) > 0.55 ? 0xFF1C1C1E : 0xFFFFFFFF;
    }

    /** 次要文字颜色（时间、预览） */
    public static int textSecondary(int color) {
        return luminance(color) > 0.55 ? 0x996B6B70 : 0xCCFFFFFF;
    }

    /**
     * 生成铺满整卡的圆角卡片背景。
     *
     * 用「上亮下淡」的竖向渐变代替纯色，卡片就像蒙了一层玻璃高光，
     * 底色仍然铺满整块卡片，方便一眼区分不同笔记。
     */
    public static GradientDrawable cardDrawable(Context context, int color) {
        float density = context.getResources().getDisplayMetrics().density;
        float radius = 22f * density;

        int top = blend(color, 0xFFFFFF, 0.30f);
        int bottom = blend(color, 0xFFFFFF, 0.04f);

        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(radius);
        d.setStroke(Math.max(1, (int) (1f * density)), 0x8CFFFFFF);
        return d;
    }

    /** 把颜色往 target 方向混合，保留原透明度 */
    private static int blend(int color, int target, float ratio) {
        int a = (color >>> 24) & 0xFF;
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;

        int tr = (target >> 16) & 0xFF;
        int tg = (target >> 8) & 0xFF;
        int tb = target & 0xFF;

        int nr = (int) (r + (tr - r) * ratio);
        int ng = (int) (g + (tg - g) * ratio);
        int nb = (int) (b + (tb - b) * ratio);

        return (a << 24) | (nr << 16) | (ng << 8) | nb;
    }

    /** 色板上的小圆点 */
    public static GradientDrawable dotDrawable(Context context, int color, boolean selected) {
        float density = context.getResources().getDisplayMetrics().density;
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        d.setStroke(Math.max(2, (int) ((selected ? 2.5f : 1f) * density)),
                selected ? 0xFF1C1C1E : 0x66000000);
        return d;
    }
}
