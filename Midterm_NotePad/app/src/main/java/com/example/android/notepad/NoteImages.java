package com.example.android.notepad;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.LruCache;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 笔记图片的本地存储与缩略图解码。
 *
 * 期中扩展：新建/编辑笔记时可以插入图片。图片一律复制到应用私有目录
 * ({@code files/images}) 下，只把文件名存进数据库。这样不依赖系统相册的
 * URI 授权（重启、清理缓存后依然可用），也不需要申请存储权限。
 */
public final class NoteImages {

    private static final String DIR_NAME = "images";

    /** 缩略图内存缓存，键为「文件名@尺寸」 */
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(24) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return 1;
        }
    };

    private NoteImages() {
    }

    public static File dir(Context context) {
        File d = new File(context.getFilesDir(), DIR_NAME);
        if (!d.exists()) {
            //noinspection ResultOfMethodCallIgnored
            d.mkdirs();
        }
        return d;
    }

    /** 把外部 URI 的图片复制进私有目录，返回新文件名；失败返回 null */
    public static String importFrom(Context context, Uri uri) {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = context.getContentResolver().openInputStream(uri);
            if (in == null) {
                return null;
            }
            String name = "img_" + System.currentTimeMillis() + "_"
                    + Integer.toHexString((int) (Math.random() * 0xFFFF)) + ".img";
            File target = new File(dir(context), name);
            out = new FileOutputStream(target);
            byte[] buffer = new byte[8 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
            return name;
        } catch (Exception e) {
            return null;
        } finally {
            closeQuietly(in);
            closeQuietly(out);
        }
    }

    /** 解码指定尺寸的缩略图（按需采样，避免大图 OOM） */
    public static Bitmap thumb(Context context, String name, int targetPx) {
        if (name == null || name.length() == 0) {
            return null;
        }
        String key = name + "@" + targetPx;
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        File f = new File(dir(context), name);
        if (!f.exists()) {
            return null;
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
        int sample = 1;
        int max = Math.max(bounds.outWidth, bounds.outHeight);
        while (max / sample > targetPx * 2) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
        if (bmp != null) {
            CACHE.put(key, bmp);
        }
        return bmp;
    }

    /** 解码原图用于全屏查看 */
    public static Bitmap full(Context context, String name) {
        File f = new File(dir(context), name);
        if (!f.exists()) {
            return null;
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
        int sample = 1;
        int max = Math.max(bounds.outWidth, bounds.outHeight);
        while (max / sample > 2048) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        return BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
    }

    public static void delete(Context context, String name) {
        if (name == null || name.length() == 0) {
            return;
        }
        File f = new File(dir(context), name);
        if (f.exists()) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }

    public static void deleteAll(Context context, String csv) {
        for (String name : split(csv)) {
            delete(context, name);
        }
    }

    public static ArrayList<String> split(String csv) {
        ArrayList<String> list = new ArrayList<String>();
        if (csv == null) {
            return list;
        }
        String[] parts = csv.split(",");
        for (String p : parts) {
            String t = p.trim();
            if (t.length() > 0) {
                list.add(t);
            }
        }
        return list;
    }

    public static String join(List<String> names) {
        if (names == null || names.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(names.get(i));
        }
        return sb.toString();
    }

    private static void closeQuietly(java.io.Closeable c) {
        if (c != null) {
            try {
                c.close();
            } catch (Exception ignored) {
            }
        }
    }
}
