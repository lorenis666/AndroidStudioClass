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
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.ContextMenu;
import android.view.ContextMenu.ContextMenuInfo;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * 备忘录列表（期中实验玻璃风格版）。
 *
 * 功能：
 * 1. 每条笔记是一张半透明玻璃卡片，卡片背景整块铺满所选颜色；
 * 2. 卡片显示标题、修改时间与正文预览，含图片时右侧显示首图缩略图；
 * 3. 顶部搜索胶囊按标题或内容即时过滤；
 * 4. 支持列表 / 网格两种视图切换（记忆上次选择）；
 * 5. 长按菜单：打开 / 拷贝 / 分享 / 置顶 / 删除，删除后可撤销；
 * 6. 排序：按修改时间或按标题，置顶笔记始终在最前。
 */
public class NotesList extends Activity {

    private static final String TAG = "NotesList";

    private static final String[] PROJECTION = new String[] {
            NotePad.Notes._ID,
            NotePad.Notes.COLUMN_NAME_TITLE,
            NotePad.Notes.COLUMN_NAME_NOTE,
            NotePad.Notes.COLUMN_NAME_CREATE_DATE,
            NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE,
            NotePad.Notes.COLUMN_NAME_PINNED,
            NotePad.Notes.COLUMN_NAME_COLOR,
            NotePad.Notes.COLUMN_NAME_IMAGES,
    };

    private static final String PREFS = "ui_state";
    private static final String PREF_GRID = "grid_mode";

    private String mSortOrder = NotePad.Notes.DEFAULT_SORT_ORDER;
    private boolean mSortByTitle = false;
    private String mKeyword = "";

    private ListView mList;
    private GridView mGrid;
    private NotesAdapter mListAdapter;
    private NotesAdapter mGridAdapter;
    private EditText mSearch;
    private TextView mHeaderSub;
    private ImageButton mViewModeButton;
    private View mEmptyState;
    private TextView mEmptyTitle;
    private TextView mEmptyHint;

    private LinearLayout mUndoBar;
    private TextView mUndoText;

    private boolean mGridMode = false;

    /** 最近一次删除的整行数据，用于撤销 */
    private ContentValues mPendingDeleted;
    private String mPendingDeletedImages;
    private final Handler mHandler = new Handler();
    private final Runnable mHideUndo = new Runnable() {
        @Override
        public void run() {
            mUndoBar.setVisibility(View.GONE);
            showFab(true);
            // 撤销窗口结束，真正丢掉图片文件
            NoteImages.deleteAll(NotesList.this, mPendingDeletedImages);
            mPendingDeleted = null;
            mPendingDeletedImages = null;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setDefaultKeyMode(DEFAULT_KEYS_SHORTCUT);

        Intent intent = getIntent();
        if (intent.getData() == null) {
            intent.setData(NotePad.Notes.CONTENT_URI);
        }

        setContentView(R.layout.notes_list);

        mList = (ListView) findViewById(R.id.notes_list);
        mGrid = (GridView) findViewById(R.id.notes_grid);
        mSearch = (EditText) findViewById(R.id.search);
        mHeaderSub = (TextView) findViewById(R.id.header_sub);
        mViewModeButton = (ImageButton) findViewById(R.id.btn_view_mode);
        mEmptyState = findViewById(R.id.empty_state);
        mEmptyTitle = (TextView) findViewById(R.id.empty_title);
        mEmptyHint = (TextView) findViewById(R.id.empty_hint);
        mUndoBar = (LinearLayout) findViewById(R.id.undo_bar);
        mUndoText = (TextView) findViewById(R.id.undo_text);

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        mGridMode = prefs.getBoolean(PREF_GRID, false);

        mListAdapter = new NotesAdapter(this, R.layout.noteslist_item);
        mGridAdapter = new NotesAdapter(this, R.layout.notes_grid_item);
        mList.setAdapter(mListAdapter);
        mGrid.setAdapter(mGridAdapter);

        // 清理异常退出留下的空白草稿（没有标题、没有正文、没有图片）
        getContentResolver().delete(getIntent().getData(),
                "(title IS NULL OR title='' OR title='<Untitled>')"
                        + " AND (note IS NULL OR note='')"
                        + " AND (images IS NULL OR images='')", null);

        mViewModeButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setGridMode(!mGridMode);
            }
        });

        findViewById(R.id.btn_more).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showOptionsMenu(v);
            }
        });

        findViewById(R.id.fab).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Intent.ACTION_INSERT, getIntent().getData()));
            }
        });

        mSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                mKeyword = s.toString().trim();
                requery();
            }
        });

        mUndoBar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                undoDelete();
            }
        });

        registerForContextMenu(mList);
        registerForContextMenu(mGrid);

        mGrid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                openNote(position, id);
            }
        });

        mList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                openNote(position, id);
            }
        });

        setGridMode(mGridMode);
    }

    @Override
    protected void onResume() {
        super.onResume();
        requery();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 页面不可见时不必再挂着撤销条
        mUndoBar.setVisibility(View.GONE);
        mHandler.removeCallbacks(mHideUndo);
    }

    /** 切换列表 / 网格视图 */
    private void setGridMode(boolean grid) {
        mGridMode = grid;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(PREF_GRID, grid).apply();

        mViewModeButton.setImageResource(grid ? R.drawable.ic_rows : R.drawable.ic_grid);
        mList.setVisibility(grid ? View.GONE : View.VISIBLE);
        mGrid.setVisibility(grid ? View.VISIBLE : View.GONE);
        requery();
    }

    /**
     * 按当前关键字、排序方式重新查询，并刷新列表/网格与空状态。
     */
    private void requery() {
        String selection = null;
        String[] selectionArgs = null;

        if (mKeyword.length() > 0) {
            selection = "(" + NotePad.Notes.COLUMN_NAME_TITLE + " LIKE ? OR "
                    + NotePad.Notes.COLUMN_NAME_NOTE + " LIKE ?)";
            selectionArgs = new String[] { "%" + mKeyword + "%", "%" + mKeyword + "%" };
        }

        Cursor cursor = getContentResolver().query(
                getIntent().getData(), PROJECTION, selection, selectionArgs, mSortOrder);
        if (cursor == null) {
            return;
        }

        int count = cursor.getCount();

        // 两个适配器各持有自己的游标，切换视图时不互相干扰
        if (mGridMode) {
            mListAdapter.changeCursor(null);
            mGridAdapter.changeCursor(cursor);
            mGrid.setAdapter(mGridAdapter);
        } else {
            mGridAdapter.changeCursor(null);
            mListAdapter.changeCursor(cursor);
            mList.setAdapter(mListAdapter);
        }

        // 头部计数
        mHeaderSub.setText(mKeyword.length() > 0
                ? getString(R.string.note_count_search, count)
                : getString(R.string.note_count, count));

        // 空状态
        if (count == 0) {
            mEmptyState.setVisibility(View.VISIBLE);
            if (mKeyword.length() > 0) {
                mEmptyTitle.setText(R.string.empty_search);
                mEmptyHint.setText("");
            } else {
                mEmptyTitle.setText(R.string.empty_title);
                mEmptyHint.setText(R.string.empty_notes);
            }
        } else {
            mEmptyState.setVisibility(View.GONE);
        }
    }

    /** 顶部「更多」：新建 / 粘贴 / 排序 / 导出 */
    private void showOptionsMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.list_options_menu, popup.getMenu());

        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        MenuItem paste = popup.getMenu().findItem(R.id.menu_paste);
        if (paste != null) {
            paste.setVisible(clipboard.hasPrimaryClip());
        }

        // 排序方式后面打勾
        MenuItem sortTime = popup.getMenu().findItem(R.id.menu_sort_time);
        MenuItem sortTitle = popup.getMenu().findItem(R.id.menu_sort_title);
        if (sortTime != null) {
            sortTime.setTitle(getString(R.string.menu_sort_time) + (mSortByTitle ? "" : "  ✓"));
        }
        if (sortTitle != null) {
            sortTitle.setTitle(getString(R.string.menu_sort_title) + (mSortByTitle ? "  ✓" : ""));
        }

        popup.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {
                int id = item.getItemId();
                if (id == R.id.menu_add) {
                    startActivity(new Intent(Intent.ACTION_INSERT, getIntent().getData()));
                    return true;
                } else if (id == R.id.menu_paste) {
                    startActivity(new Intent(Intent.ACTION_PASTE, getIntent().getData()));
                    return true;
                } else if (id == R.id.menu_sort_time) {
                    mSortByTitle = false;
                    mSortOrder = NotePad.Notes.DEFAULT_SORT_ORDER;
                    requery();
                    return true;
                } else if (id == R.id.menu_sort_title) {
                    mSortByTitle = true;
                    mSortOrder = NotePad.Notes.TITLE_SORT_ORDER;
                    requery();
                    return true;
                } else if (id == R.id.menu_export_all) {
                    exportAllNotes();
                    return true;
                }
                return false;
            }
        });

        // 兼容旧版入口：仍然允许外部 Activity 追加的替代动作
        Intent intent = new Intent(null, getIntent().getData());
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        popup.getMenu().addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, NotesList.class), null, intent, 0, null);

        popup.show();
    }

    /** 导出全部笔记为纯文本分享 */
    private void exportAllNotes() {
        Cursor cursor = getContentResolver().query(
                getIntent().getData(), PROJECTION, null, null, NotePad.Notes.DEFAULT_SORT_ORDER);
        if (cursor == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        int titleIndex = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE);
        int noteIndex = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE);
        int modifiedIndex = cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE);
        while (cursor.moveToNext()) {
            sb.append("【").append(nullToEmpty(cursor.getString(titleIndex))).append("】\n");
            sb.append(formatFullTime(cursor.getLong(modifiedIndex))).append("\n");
            sb.append(nullToEmpty(cursor.getString(noteIndex))).append("\n\n");
        }
        cursor.close();

        if (sb.length() == 0) {
            sb.append(getString(R.string.empty_notes));
        }

        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.export_subject));
        send.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(send, getString(R.string.menu_export_all)));
    }

    private void shareNote(Uri noteUri) {
        Cursor cursor = getContentResolver().query(noteUri, PROJECTION, null, null, null);
        if (cursor == null) {
            return;
        }
        String title = "";
        String note = "";
        long modified = 0L;
        if (cursor.moveToFirst()) {
            title = nullToEmpty(cursor.getString(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE)));
            note = nullToEmpty(cursor.getString(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE)));
            modified = cursor.getLong(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE));
        }
        cursor.close();

        String text = "【" + title + "】\n" + formatFullTime(modified) + "\n\n" + note;
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, title);
        send.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, getString(R.string.menu_share)));
    }

    // ------------------------------------------------------------------
    // 长按菜单
    // ------------------------------------------------------------------

    @Override
    public void onCreateContextMenu(ContextMenu menu, View view, ContextMenuInfo menuInfo) {
        AdapterView.AdapterContextMenuInfo info;
        try {
            info = (AdapterView.AdapterContextMenuInfo) menuInfo;
        } catch (ClassCastException e) {
            Log.e(TAG, "bad menuInfo", e);
            return;
        }

        Cursor cursor = getCursorAt(info.position);
        if (cursor == null) {
            return;
        }

        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.list_context_menu, menu);

        String title = cursor.getString(
                cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE));
        menu.setHeaderTitle(TextUtils.isEmpty(title) ? getString(R.string.title_untitled) : title);

        boolean pinned = cursor.getInt(
                cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_PINNED)) == 1;
        MenuItem pinItem = menu.findItem(R.id.context_pin);
        if (pinItem != null) {
            pinItem.setTitle(pinned ? R.string.menu_unpin : R.string.menu_pin);
        }

        Intent intent = new Intent(null, Uri.withAppendedPath(getIntent().getData(),
                Integer.toString((int) info.id)));
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, NotesList.class), null, intent, 0, null);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        AdapterView.AdapterContextMenuInfo info;
        try {
            info = (AdapterView.AdapterContextMenuInfo) item.getMenuInfo();
        } catch (ClassCastException e) {
            Log.e(TAG, "bad menuInfo", e);
            return false;
        }

        final Uri noteUri = ContentUris.withAppendedId(getIntent().getData(), info.id);
        int id = item.getItemId();

        if (id == R.id.context_open) {
            startActivity(new Intent(Intent.ACTION_EDIT, noteUri));
            return true;
        } else if (id == R.id.context_copy) {
            ClipboardManager clipboard = (ClipboardManager)
                    getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newUri(getContentResolver(), "Note", noteUri));
            return true;
        } else if (id == R.id.context_share) {
            shareNote(noteUri);
            return true;
        } else if (id == R.id.context_pin) {
            togglePin(noteUri);
            return true;
        } else if (id == R.id.context_delete) {
            deleteWithUndo(noteUri);
            return true;
        }
        return super.onContextItemSelected(item);
    }

    private void togglePin(Uri noteUri) {
        Cursor cursor = getContentResolver().query(noteUri, PROJECTION, null, null, null);
        if (cursor == null) {
            return;
        }
        int pinned = 0;
        if (cursor.moveToFirst()) {
            pinned = cursor.getInt(cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_PINNED));
        }
        cursor.close();

        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_PINNED, pinned == 1 ? 0 : 1);
        getContentResolver().update(noteUri, values, null, null);
        requery();
    }

    /**
     * 删除笔记并弹出可撤销提示：
     * 先把整行数据存下来，撤销时原样插回（图片文件在撤销窗口内不删）。
     */
    private void deleteWithUndo(Uri noteUri) {
        Cursor cursor = getContentResolver().query(noteUri, PROJECTION, null, null, null);
        if (cursor == null || !cursor.moveToFirst()) {
            if (cursor != null) {
                cursor.close();
            }
            return;
        }

        String title = nullToEmpty(cursor.getString(
                cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE)));

        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_TITLE, cursor.getString(
                cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE)));
        values.put(NotePad.Notes.COLUMN_NAME_NOTE, cursor.getString(
                cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE)));
        values.put(NotePad.Notes.COLUMN_NAME_CREATE_DATE, cursor.getLong(
                cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_CREATE_DATE)));
        values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, cursor.getLong(
                cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE)));
        values.put(NotePad.Notes.COLUMN_NAME_PINNED, cursor.getInt(
                cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_PINNED)));
        values.put(NotePad.Notes.COLUMN_NAME_COLOR, cursor.getInt(
                cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_COLOR)));
        values.put(NotePad.Notes.COLUMN_NAME_IMAGES, cursor.getString(
                cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_IMAGES)));
        cursor.close();

        // 记录待删除的图片，撤销窗口过后再真正删文件
        mPendingDeletedImages = values.getAsString(NotePad.Notes.COLUMN_NAME_IMAGES);
        mPendingDeleted = values;

        getContentResolver().delete(noteUri, null, null);
        requery();

        mUndoText.setText(getString(R.string.undo_deleted,
                TextUtils.isEmpty(title) ? getString(R.string.title_untitled) : title));
        mUndoBar.setVisibility(View.VISIBLE);
        showFab(false);
        mHandler.removeCallbacks(mHideUndo);
        mHandler.postDelayed(mHideUndo, 5000);
    }

    /** 撤销条弹出时先收起「新建」按钮，避免两个浮层叠在一起 */
    private void showFab(boolean visible) {
        View fab = findViewById(R.id.fab);
        if (fab == null) {
            return;
        }
        fab.animate().cancel();
        if (visible) {
            fab.setVisibility(View.VISIBLE);
            fab.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(160).start();
        } else {
            fab.animate().alpha(0f).scaleX(0.6f).scaleY(0.6f).setDuration(160)
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            View v = findViewById(R.id.fab);
                            if (v != null && v.getAlpha() == 0f) {
                                v.setVisibility(View.GONE);
                            }
                        }
                    }).start();
        }
    }

    private void undoDelete() {
        if (mPendingDeleted == null) {
            return;
        }
        mHandler.removeCallbacks(mHideUndo);
        getContentResolver().insert(getIntent().getData(), mPendingDeleted);
        mPendingDeleted = null;
        mPendingDeletedImages = null;
        mUndoBar.setVisibility(View.GONE);
        showFab(true);
        requery();
    }

    private Cursor getCursorAt(int position) {
        NotesAdapter adapter = mGridMode ? mGridAdapter : mListAdapter;
        Object item = adapter == null ? null : adapter.getItem(position);
        return item instanceof Cursor ? (Cursor) item : null;
    }

    private void openNote(int position, long id) {
        Uri uri = ContentUris.withAppendedId(getIntent().getData(), id);
        String action = getIntent().getAction();
        if (Intent.ACTION_PICK.equals(action) || Intent.ACTION_GET_CONTENT.equals(action)) {
            setResult(RESULT_OK, new Intent().setData(uri));
            finish();
        } else {
            startActivity(new Intent(Intent.ACTION_EDIT, uri));
        }
    }

    // ------------------------------------------------------------------
    // 适配器
    // ------------------------------------------------------------------

    /**
     * 卡片适配器：负责整卡着色、时间与预览文案、图片缩略图。
     */
    private class NotesAdapter extends SimpleCursorAdapter {

        private final int mLayout;

        NotesAdapter(Context context, int layout) {
            super(context, layout, null, new String[0], new int[0], 0);
            mLayout = layout;
        }

        @Override
        public View newView(Context context, Cursor cursor, ViewGroup parent) {
            return LayoutInflater.from(context).inflate(mLayout, parent, false);
        }

        @Override
        public void bindView(View view, Context context, Cursor cursor) {
            String title = cursor.getString(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE));
            String note = cursor.getString(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE));
            long modified = cursor.getLong(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE));
            boolean pinned = cursor.getInt(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_PINNED)) == 1;
            int colorIndex = cursor.getInt(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_COLOR));
            String images = cursor.getString(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_IMAGES));

            int fill = NoteColors.color(colorIndex);

            // 整卡铺满颜色
            View card = view.findViewById(R.id.note_card);
            if (card != null) {
                card.setBackground(NoteColors.cardDrawable(context, fill));
            }

            TextView titleView = (TextView) view.findViewById(R.id.note_title);
            if (titleView != null) {
                String shown = TextUtils.isEmpty(title) ? getString(R.string.title_untitled) : title;
                titleView.setText((pinned ? "★ " : "") + shown);
                titleView.setTextColor(NoteColors.textPrimary(fill));
            }

            TextView subView = (TextView) view.findViewById(R.id.note_sub);
            TextView previewView = (TextView) view.findViewById(R.id.note_preview);
            String previewText = note == null ? "" : note.replace('\n', ' ').trim();
            if (subView != null) {
                StringBuilder sb = new StringBuilder(formatShortTime(modified));
                if (previewView == null && mLayout == R.layout.noteslist_item) {
                    String preview = previewText;
                    if (preview.length() > 34) {
                        preview = preview.substring(0, 34) + "…";
                    }
                    if (preview.length() > 0) {
                        sb.append("    ").append(preview);
                    }
                }
                subView.setText(sb.toString());
                subView.setTextColor(NoteColors.textSecondary(fill));
            }
            if (previewView != null) {
                previewView.setText(previewText);
                previewView.setTextColor(NoteColors.textSecondary(fill));
            }

            // 缩略图（仅列表布局有位置）
            View thumbBox = view.findViewById(R.id.note_thumb_box);
            ImageView thumb = (ImageView) view.findViewById(R.id.note_thumb);
            TextView badge = (TextView) view.findViewById(R.id.note_image_count);
            List<String> names = NoteImages.split(images);
            if (thumbBox != null && thumb != null) {
                if (names.isEmpty() || mLayout != R.layout.noteslist_item) {
                    thumbBox.setVisibility(View.GONE);
                } else {
                    Bitmap bmp = NoteImages.thumb(context, names.get(0), dp(56));
                    if (bmp == null) {
                        thumbBox.setVisibility(View.GONE);
                    } else {
                        thumbBox.setVisibility(View.VISIBLE);
                        thumb.setImageBitmap(bmp);
                        if (badge != null) {
                            if (names.size() > 1) {
                                badge.setVisibility(View.VISIBLE);
                                badge.setText(String.valueOf(names.size()));
                            } else {
                                badge.setVisibility(View.GONE);
                            }
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // 工具
    // ------------------------------------------------------------------

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    /** 短时间：今天显示 HH:mm，今年显示 M月d日，跨年显示 yyyy/M/d */
    private static String formatShortTime(long ts) {
        Calendar now = Calendar.getInstance();
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(ts);

        boolean sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR);
        boolean sameDay = sameYear
                && now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR);

        if (sameDay) {
            return String.format(Locale.getDefault(), "%02d:%02d",
                    target.get(Calendar.HOUR_OF_DAY), target.get(Calendar.MINUTE));
        }
        if (sameYear) {
            return String.format(Locale.getDefault(), "%d月%d日",
                    target.get(Calendar.MONTH) + 1, target.get(Calendar.DAY_OF_MONTH));
        }
        return String.format(Locale.getDefault(), "%d/%d/%d",
                target.get(Calendar.YEAR),
                target.get(Calendar.MONTH) + 1,
                target.get(Calendar.DAY_OF_MONTH));
    }

    private static String formatFullTime(long ts) {
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(ts);
        return String.format(Locale.getDefault(), "%d年%d月%d日 %02d:%02d",
                target.get(Calendar.YEAR),
                target.get(Calendar.MONTH) + 1,
                target.get(Calendar.DAY_OF_MONTH),
                target.get(Calendar.HOUR_OF_DAY),
                target.get(Calendar.MINUTE));
    }
}
