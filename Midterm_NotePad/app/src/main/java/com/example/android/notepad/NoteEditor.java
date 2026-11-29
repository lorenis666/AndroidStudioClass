/*
 * Copyright (C) 2007 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.android.notepad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import java.util.ArrayList;
import java.util.List;

/**
 * 笔记编辑页（期中实验玻璃风格版）。
 *
 * 在原有 NotePad 编辑器基础上增加：
 * 1. 玻璃顶栏，左上角返回按钮（返回时自动保存并回到列表）；
 * 2. 顶部标题编辑区与正文书写区同一张玻璃卡片，卡片背景按所选颜色铺满；
 * 3. 底部色板：9 种颜色，点击即时改变整卡底色；
 * 4. 底部「图片」入口：可从系统相册多选图片插入笔记，支持查看与移除；
 * 5. 页面离开时自动保存草稿，不丢内容。
 */
public class NoteEditor extends Activity {

    private static final String TAG = "NoteEditor";

    private static final String[] PROJECTION = new String[] {
            NotePad.Notes._ID,
            NotePad.Notes.COLUMN_NAME_TITLE,
            NotePad.Notes.COLUMN_NAME_NOTE,
            NotePad.Notes.COLUMN_NAME_COLOR,
            NotePad.Notes.COLUMN_NAME_IMAGES,
    };

    private static final String ORIGINAL_CONTENT = "origContent";
    private static final String ORIGINAL_TITLE = "origTitle";
    private static final String ORIGINAL_COLOR = "origColor";
    private static final String ORIGINAL_IMAGES = "origImages";

    private static final int STATE_EDIT = 0;
    private static final int STATE_INSERT = 1;

    private static final int REQUEST_PICK_IMAGES = 1001;
    private static final int MAX_IMAGES = 9;

    private int mState;
    private Uri mUri;
    private Cursor mCursor;

    private EditText mTitleEdit;
    private EditText mText;
    private View mEditorCard;
    private TextView mHeaderLabel;
    private HorizontalScrollView mImagesScroll;
    private LinearLayout mImagesContainer;
    private LinearLayout mPalette;

    private int mColor = 0;
    private final ArrayList<String> mImages = new ArrayList<String>();
    private final ArrayList<View> mPaletteDots = new ArrayList<View>();

    private String mOriginalContent;
    private String mOriginalTitle;
    private int mOriginalColor = 0;
    private String mOriginalImages = "";

    /** 是否正在执行「保存并退出」，避免 onPause 重复保存 */
    private boolean mFinishing = false;

    /**
     * 保留原课程示例的自定义 View（LinedEditText）。
     * 玻璃风格下不再画纸张横线，保持卡片干净，只留一个空实现占位。
     */
    public static class LinedEditText extends EditText {
        private final Rect mRect = new Rect();
        private final Paint mPaint = new Paint();

        public LinedEditText(Context context, AttributeSet attrs) {
            super(context, attrs);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setColor(0x00000000);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            // 玻璃卡片不放横线，交给底色表现纸张质感
            super.onDraw(canvas);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final Intent intent = getIntent();
        final String action = intent.getAction();

        if (Intent.ACTION_EDIT.equals(action)) {
            mState = STATE_EDIT;
            mUri = intent.getData();
        } else if (Intent.ACTION_INSERT.equals(action) || Intent.ACTION_PASTE.equals(action)) {
            mState = STATE_INSERT;
            mUri = getContentResolver().insert(intent.getData(), null);
            if (mUri == null) {
                Log.e(TAG, "Failed to insert new note into " + intent.getData());
                finish();
                return;
            }
            setResult(RESULT_OK, new Intent().setAction(mUri.toString()));
        } else {
            Log.e(TAG, "Unknown action, exiting");
            finish();
            return;
        }

        setContentView(R.layout.note_editor);

        mTitleEdit = (EditText) findViewById(R.id.note_title_edit);
        mText = (EditText) findViewById(R.id.note);
        mEditorCard = findViewById(R.id.editor_card);
        mHeaderLabel = (TextView) findViewById(R.id.header_label);
        mImagesScroll = (HorizontalScrollView) findViewById(R.id.images_scroll);
        mImagesContainer = (LinearLayout) findViewById(R.id.images_container);
        mPalette = (LinearLayout) findViewById(R.id.palette);

        mCursor = getContentResolver().query(mUri, PROJECTION, null, null, null);

        if (Intent.ACTION_PASTE.equals(action)) {
            performPaste();
            mState = STATE_EDIT;
        }

        // 先读一次数据，把内容填进界面
        loadFromCursor();

        if (savedInstanceState != null) {
            mOriginalContent = savedInstanceState.getString(ORIGINAL_CONTENT);
            mOriginalTitle = savedInstanceState.getString(ORIGINAL_TITLE);
            mOriginalColor = savedInstanceState.getInt(ORIGINAL_COLOR, 0);
            mOriginalImages = savedInstanceState.getString(ORIGINAL_IMAGES, "");
        } else {
            mOriginalContent = mText.getText().toString();
            mOriginalTitle = mTitleEdit.getText().toString();
            mOriginalColor = mColor;
            mOriginalImages = NoteImages.join(mImages);
        }

        buildPalette();
        applyColor();
        refreshImages();

        mHeaderLabel.setText(mState == STATE_EDIT
                ? getString(R.string.title_edit) : getString(R.string.title_create));

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveAndFinish();
            }
        });

        // Android 13 起系统返回走 OnBackInvokedCallback（Android 16 起默认启用预测式返回），
        // 只重写 onBackPressed 会收不到手势返回，这里补一个注册。
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    new OnBackInvokedCallback() {
                        @Override
                        public void onBackInvoked() {
                            saveAndFinish();
                        }
                    });
        }

        findViewById(R.id.btn_save).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveAndFinish();
            }
        });

        findViewById(R.id.btn_more).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMoreMenu(v);
            }
        });

        findViewById(R.id.btn_add_image).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickImages();
            }
        });
    }

    /** 从数据库游标读取标题、正文、颜色、图片 */
    private void loadFromCursor() {
        if (mCursor == null) {
            mHeaderLabel.setText(getString(R.string.error_title));
            mText.setText(getString(R.string.error_message));
            return;
        }
        if (!mCursor.moveToFirst()) {
            return;
        }
        String title = mCursor.getString(
                mCursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE));
        String note = mCursor.getString(
                mCursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE));
        mColor = mCursor.getInt(
                mCursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_COLOR));
        String images = mCursor.getString(
                mCursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_IMAGES));

        String shownTitle = title == null ? "" : title;
        // 新建笔记时 Provider 会写入默认标题 "<Untitled>"，这里留空以显示"标题"提示
        if (mState == STATE_INSERT && "<Untitled>".equals(shownTitle)) {
            shownTitle = "";
        }
        mTitleEdit.setTextKeepState(shownTitle);
        mText.setTextKeepState(note == null ? "" : note);

        mImages.clear();
        mImages.addAll(NoteImages.split(images));
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(ORIGINAL_CONTENT, mOriginalContent);
        outState.putString(ORIGINAL_TITLE, mOriginalTitle);
        outState.putInt(ORIGINAL_COLOR, mOriginalColor);
        outState.putString(ORIGINAL_IMAGES, mOriginalImages);
    }

    /**
     * 离开页面自动保存（草稿保护）。
     * 只有在「保存并退出」流程中才跳过，避免重复写库。
     */
    @Override
    protected void onPause() {
        super.onPause();
        if (!mFinishing) {
            autoSave();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mCursor != null) {
            mCursor.close();
            mCursor = null;
        }
    }

    @Override
    public void onBackPressed() {
        saveAndFinish();
    }

    // ------------------------------------------------------------------
    // 保存
    // ------------------------------------------------------------------

    /** 静默保存当前内容（不改状态机、不退出） */
    private void autoSave() {
        if (mCursor == null || mUri == null) {
            return;
        }
        String body = mText.getText().toString();
        String title = mTitleEdit.getText().toString().trim();

        // 完全空白的草稿不写库，交给 saveAndFinish 清理
        if (TextUtils.isEmpty(body) && TextUtils.isEmpty(title) && mImages.isEmpty()) {
            return;
        }

        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, System.currentTimeMillis());
        if (mState == STATE_INSERT) {
            values.put(NotePad.Notes.COLUMN_NAME_TITLE, buildTitle(title, body));
        } else if (title.length() > 0) {
            values.put(NotePad.Notes.COLUMN_NAME_TITLE, title);
        }
        values.put(NotePad.Notes.COLUMN_NAME_NOTE, body);
        values.put(NotePad.Notes.COLUMN_NAME_COLOR, mColor);
        values.put(NotePad.Notes.COLUMN_NAME_IMAGES, NoteImages.join(mImages));

        getContentResolver().update(mUri, values, null, null);
        mState = STATE_EDIT;
    }

    /** 标题为空时，取正文第一行的前 30 个字符作为标题 */
    private String buildTitle(String title, String body) {
        if (title != null && title.length() > 0) {
            return title;
        }
        String firstLine = body == null ? "" : body.trim();
        int newline = firstLine.indexOf('\n');
        if (newline > 0) {
            firstLine = firstLine.substring(0, newline);
        }
        if (firstLine.length() > 30) {
            firstLine = firstLine.substring(0, 30);
        }
        return firstLine;
    }

    /** 保存并返回列表；空白新建笔记会被丢弃 */
    private void saveAndFinish() {
        mFinishing = true;

        if (mCursor != null && mUri != null) {
            String body = mText.getText().toString();
            String title = mTitleEdit.getText().toString().trim();

            // 只改了颜色但没写内容，也算空白草稿（否则会留下一条空笔记）
            boolean empty = TextUtils.isEmpty(body) && TextUtils.isEmpty(title)
                    && mImages.isEmpty();

            if (empty) {
                NoteImages.deleteAll(this, NoteImages.join(mImages));
                getContentResolver().delete(mUri, null, null);
                setResult(RESULT_CANCELED);
            } else {
                ContentValues values = new ContentValues();
                values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE,
                        System.currentTimeMillis());
                values.put(NotePad.Notes.COLUMN_NAME_TITLE, buildTitle(title, body));
                values.put(NotePad.Notes.COLUMN_NAME_NOTE, body);
                values.put(NotePad.Notes.COLUMN_NAME_COLOR, mColor);
                values.put(NotePad.Notes.COLUMN_NAME_IMAGES, NoteImages.join(mImages));
                getContentResolver().update(mUri, values, null, null);
                setResult(RESULT_OK);
            }
        }

        finish();
    }

    // ------------------------------------------------------------------
    // 顶栏「更多」：撤销更改 / 删除
    // ------------------------------------------------------------------

    private void showMoreMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.editor_options_menu, popup.getMenu());
        popup.getMenu().findItem(R.id.menu_save).setVisible(false);

        popup.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {
                int id = item.getItemId();
                if (id == R.id.menu_revert) {
                    revertChanges();
                    return true;
                } else if (id == R.id.menu_delete) {
                    confirmDelete();
                    return true;
                }
                return false;
            }
        });
        popup.show();
    }

    private void revertChanges() {
        mTitleEdit.setText(mOriginalTitle == null ? "" : mOriginalTitle);
        mText.setText(mOriginalContent == null ? "" : mOriginalContent);

        // 还原图片，删掉本次新导入的文件
        List<String> original = NoteImages.split(mOriginalImages);
        for (String name : new ArrayList<String>(mImages)) {
            if (!original.contains(name)) {
                NoteImages.delete(this, name);
            }
        }
        mImages.clear();
        mImages.addAll(original);

        setColor(mOriginalColor, false);
        refreshImages();

        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_TITLE, mOriginalTitle);
        values.put(NotePad.Notes.COLUMN_NAME_NOTE, mOriginalContent);
        values.put(NotePad.Notes.COLUMN_NAME_COLOR, mOriginalColor);
        values.put(NotePad.Notes.COLUMN_NAME_IMAGES, mOriginalImages);
        values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, System.currentTimeMillis());
        getContentResolver().update(mUri, values, null, null);
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(getString(R.string.dialog_delete_message,
                        buildTitle(mTitleEdit.getText().toString(),
                                mText.getText().toString())))
                .setPositiveButton(R.string.dialog_delete_ok,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                mFinishing = true;
                                NoteImages.deleteAll(NoteEditor.this, NoteImages.join(mImages));
                                if (mUri != null) {
                                    getContentResolver().delete(mUri, null, null);
                                }
                                setResult(RESULT_CANCELED);
                                finish();
                            }
                        })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    // ------------------------------------------------------------------
    // 颜色
    // ------------------------------------------------------------------

    /** 生成底部色板 */
    private void buildPalette() {
        mPalette.removeAllViews();
        mPaletteDots.clear();

        // 9 个圆点 + 左侧「图片」按钮要在一行内放下，不留横向滚动
        int size = dp(26);
        int margin = dp(4);
        for (int i = 0; i < NoteColors.COLORS.length; i++) {
            final int index = i;
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(margin, 0, margin, 0);
            dot.setLayoutParams(lp);
            dot.setBackground(NoteColors.dotDrawable(this, NoteColors.color(i), i == mColor));
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setColor(index, true);
                }
            });
            mPalette.addView(dot);
            mPaletteDots.add(dot);
        }
    }

    private void setColor(int index, boolean save) {
        mColor = index;
        applyColor();
        for (int i = 0; i < mPaletteDots.size(); i++) {
            mPaletteDots.get(i).setBackground(
                    NoteColors.dotDrawable(this, NoteColors.color(i), i == mColor));
        }
        if (save) {
            ContentValues values = new ContentValues();
            values.put(NotePad.Notes.COLUMN_NAME_COLOR, mColor);
            getContentResolver().update(mUri, values, null, null);
        }
    }

    /** 整张编辑卡片铺满所选颜色，文字颜色随底色自动反转 */
    private void applyColor() {
        int fill = NoteColors.color(mColor);
        mEditorCard.setBackground(NoteColors.cardDrawable(this, fill));
        mTitleEdit.setTextColor(NoteColors.textPrimary(fill));
        mText.setTextColor(NoteColors.textPrimary(fill));
    }

    // ------------------------------------------------------------------
    // 图片
    // ------------------------------------------------------------------

    private void pickImages() {
        if (mImages.size() >= MAX_IMAGES) {
            Toast.makeText(this, R.string.toast_image_limit, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try {
            startActivityForResult(intent, REQUEST_PICK_IMAGES);
        } catch (Exception e) {
            Toast.makeText(this, R.string.toast_image_failed, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_PICK_IMAGES || resultCode != RESULT_OK || data == null) {
            return;
        }

        ArrayList<Uri> uris = new ArrayList<Uri>();
        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int i = 0; i < clip.getItemCount(); i++) {
                Uri u = clip.getItemAt(i).getUri();
                if (u != null) {
                    uris.add(u);
                }
            }
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }

        int added = 0;
        for (Uri uri : uris) {
            if (mImages.size() >= MAX_IMAGES) {
                Toast.makeText(this, R.string.toast_image_limit, Toast.LENGTH_SHORT).show();
                break;
            }
            String name = NoteImages.importFrom(this, uri);
            if (name != null) {
                mImages.add(name);
                added++;
            }
        }

        if (added == 0) {
            Toast.makeText(this, R.string.toast_image_failed, Toast.LENGTH_SHORT).show();
            return;
        }

        refreshImages();
        // 立即落库，避免返回时丢失
        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_IMAGES, NoteImages.join(mImages));
        values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, System.currentTimeMillis());
        getContentResolver().update(mUri, values, null, null);
    }

    /** 重建图片缩略图条 */
    private void refreshImages() {
        mImagesContainer.removeAllViews();

        for (final String name : mImages) {
            ImageView thumb = new ImageView(this);
            int size = dp(74);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(dp(4), 0, dp(4), 0);
            thumb.setLayoutParams(lp);
            thumb.setBackgroundResource(R.drawable.thumb_bg);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Bitmap bmp = NoteImages.thumb(this, name, dp(150));
            if (bmp != null) {
                thumb.setImageBitmap(bmp);
            }
            thumb.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showFullImage(name);
                }
            });
            thumb.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    confirmRemoveImage(name);
                    return true;
                }
            });
            mImagesContainer.addView(thumb);
        }

        mImagesScroll.setVisibility(mImages.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void showFullImage(String name) {
        Bitmap bmp = NoteImages.full(this, name);
        if (bmp == null) {
            return;
        }
        ImageView view = new ImageView(this);
        view.setImageBitmap(bmp);
        view.setAdjustViewBounds(true);
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setBackgroundColor(0xFF101014);
        view.setPadding(dp(6), dp(6), dp(6), dp(6));

        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_image_title)
                .setView(view)
                .setPositiveButton(R.string.button_ok, null)
                .show();
    }

    private void confirmRemoveImage(final String name) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_remove_image_title)
                .setPositiveButton(R.string.dialog_delete_ok,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                mImages.remove(name);
                                NoteImages.delete(NoteEditor.this, name);
                                refreshImages();

                                ContentValues values = new ContentValues();
                                values.put(NotePad.Notes.COLUMN_NAME_IMAGES,
                                        NoteImages.join(mImages));
                                getContentResolver().update(mUri, values, null, null);
                                Toast.makeText(NoteEditor.this, R.string.toast_image_removed,
                                        Toast.LENGTH_SHORT).show();
                            }
                        })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    // ------------------------------------------------------------------
    // 粘贴
    // ------------------------------------------------------------------

    private void performPaste() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ContentResolver cr = getContentResolver();
        ClipData clip = clipboard.getPrimaryClip();
        if (clip == null) {
            return;
        }

        String text = null;
        ClipData.Item item = clip.getItemAt(0);
        Uri uri = item.getUri();
        if (uri != null && NotePad.Notes.CONTENT_ITEM_TYPE.equals(cr.getType(uri))) {
            Cursor orig = cr.query(uri, PROJECTION, null, null, null);
            if (orig != null) {
                if (orig.moveToFirst()) {
                    text = orig.getString(
                            orig.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE));
                }
                orig.close();
            }
        }
        if (text == null) {
            text = item.coerceToText(this).toString();
        }

        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_NOTE, text);
        values.put(NotePad.Notes.COLUMN_NAME_TITLE, buildTitle("", text));
        values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, System.currentTimeMillis());
        cr.update(mUri, values, null, null);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
