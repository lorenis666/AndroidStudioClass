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

import com.example.android.notepad.NotePad;

import android.app.AlertDialog;
import android.app.ListActivity;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.ContextMenu;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ContextMenu.ContextMenuInfo;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Displays a list of notes. Will display notes from the {@link Uri}
 * provided in the incoming Intent if there is one, otherwise it defaults to displaying the
 * contents of the {@link NotePadProvider}.
 *
 * 期中实验扩展内容：
 * 1. 列表条目显示“最后修改时间”时间戳 + 内容预览；
 * 2. 顶部搜索框，按标题或内容模糊查询；
 * 3. 长按菜单支持置顶 / 取消置顶，置顶笔记始终排在最前；
 * 4. 菜单支持按修改时间 / 按标题排序；
 * 5. 支持分享单条笔记、导出全部笔记（系统分享面板）。
 *
 * NOTE: Notice that the provider operations in this Activity are taking place on the UI thread.
 * This is not a good practice. It is only done here to make the code more readable.
 */
public class NotesList extends ListActivity {

    // For logging and debugging
    private static final String TAG = "NotesList";

    /**
     * The columns needed by the cursor adapter
     */
    private static final String[] PROJECTION = new String[] {
            NotePad.Notes._ID,                              // 0
            NotePad.Notes.COLUMN_NAME_TITLE,                // 1
            NotePad.Notes.COLUMN_NAME_NOTE,                 // 2
            NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE,    // 3
            NotePad.Notes.COLUMN_NAME_PINNED,               // 4
    };

    /** The index of the title column */
    private static final int COLUMN_INDEX_TITLE = 1;

    /** 时间戳格式：yyyy-MM-dd HH:mm */
    private static final String TIME_PATTERN = "yyyy-MM-dd HH:mm";

    /** 当前排序方式 */
    private String mSortOrder = NotePad.Notes.DEFAULT_SORT_ORDER;

    /** 是否按标题排序 */
    private boolean mSortByTitle = false;

    /** 当前搜索关键字（为空表示不过滤） */
    private String mKeyword = "";

    private SimpleCursorAdapter mAdapter;
    private TextView mEmptyView;

    private final SimpleDateFormat mTimeFormat = new SimpleDateFormat(TIME_PATTERN, Locale.getDefault());

    /**
     * onCreate is called when Android starts this Activity from scratch.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // The user does not need to hold down the key to use menu shortcuts.
        setDefaultKeyMode(DEFAULT_KEYS_SHORTCUT);

        // If there is no data associated with the Intent, sets the data to the default URI.
        Intent intent = getIntent();
        if (intent.getData() == null) {
            intent.setData(NotePad.Notes.CONTENT_URI);
        }

        // 使用自定义布局：顶部搜索框 + 笔记列表 + 空状态提示
        setContentView(R.layout.notes_list);

        mEmptyView = (TextView) findViewById(R.id.empty_view);

        // 搜索框：输入即过滤（按标题或内容）
        EditText search = (EditText) findViewById(R.id.search);
        search.addTextChangedListener(new TextWatcher() {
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

        // 列表适配器：标题 + （时间戳 + 内容预览）
        mAdapter = new SimpleCursorAdapter(
                this,
                R.layout.noteslist_item,
                null,
                new String[] {
                        NotePad.Notes.COLUMN_NAME_TITLE,
                        NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE
                },
                new int[] { R.id.note_title, R.id.note_sub },
                0
        );

        mAdapter.setViewBinder(new SimpleCursorAdapter.ViewBinder() {
            @Override
            public boolean setViewValue(View view, Cursor cursor, int columnIndex) {
                String title = cursor.getString(
                        cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE));
                String note = cursor.getString(
                        cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE));
                long modified = cursor.getLong(
                        cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE));
                boolean pinned = cursor.getInt(
                        cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_PINNED)) == 1;

                if (view.getId() == R.id.note_title) {
                    String shown = (title == null || title.trim().length() == 0)
                            ? getString(R.string.title_untitled) : title;
                    ((TextView) view).setText((pinned ? "★ " : "") + shown);
                    return true;
                } else if (view.getId() == R.id.note_sub) {
                    String preview = note == null ? "" : note.replace('\n', ' ').trim();
                    if (preview.length() > 28) {
                        preview = preview.substring(0, 28) + "…";
                    }
                    // 时间戳（必做项 1）
                    String text = mTimeFormat.format(new Date(modified));
                    if (preview.length() > 0) {
                        text = text + "    " + preview;
                    }
                    ((TextView) view).setText(text);
                    return true;
                }
                return false;
            }
        });

        setListAdapter(mAdapter);

        getListView().setOnCreateContextMenuListener(this);
        getListView().setEmptyView(mEmptyView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 从编辑页返回、或数据发生变化后刷新列表
        requery();
    }

    /**
     * 按当前的关键字和排序方式重新查询列表。
     * 关键字非空时使用 “title LIKE ? OR note LIKE ?”，实现按标题或内容查询（必做项 2）。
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
                getIntent().getData(),
                PROJECTION,
                selection,
                selectionArgs,
                mSortOrder
        );

        if (cursor != null) {
            mAdapter.changeCursor(cursor);
            mEmptyView.setText(mKeyword.length() > 0
                    ? getString(R.string.empty_search)
                    : getString(R.string.empty_notes));
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate menu from XML resource
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.list_options_menu, menu);

        // Generate any additional actions that can be performed on the overall list.
        Intent intent = new Intent(null, getIntent().getData());
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, NotesList.class), null, intent, 0, null);

        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        super.onPrepareOptionsMenu(menu);

        // The paste menu item is enabled if there is data on the clipboard.
        ClipboardManager clipboard = (ClipboardManager)
                getSystemService(Context.CLIPBOARD_SERVICE);
        MenuItem mPasteItem = menu.findItem(R.id.menu_paste);
        if (mPasteItem != null) {
            mPasteItem.setEnabled(clipboard.hasPrimaryClip());
        }

        // 排序菜单的当前状态：在选中的方式标题后打勾
        MenuItem sortTime = menu.findItem(R.id.menu_sort_time);
        MenuItem sortTitle = menu.findItem(R.id.menu_sort_title);
        if (sortTime != null) {
            sortTime.setTitle(mSortByTitle
                    ? getString(R.string.menu_sort_time)
                    : getString(R.string.menu_sort_time) + "  ✓");
        }
        if (sortTitle != null) {
            sortTitle.setTitle(mSortByTitle
                    ? getString(R.string.menu_sort_title) + "  ✓"
                    : getString(R.string.menu_sort_title));
        }

        // Gets the number of notes currently being displayed.
        final boolean haveItems = getListAdapter().getCount() > 0;

        if (haveItems) {
            // This is the selected item.
            Uri uri = ContentUris.withAppendedId(getIntent().getData(), getSelectedItemId());

            Intent[] specifics = new Intent[1];
            specifics[0] = new Intent(Intent.ACTION_EDIT, uri);

            MenuItem[] items = new MenuItem[1];
            Intent intent = new Intent(null, uri);
            intent.addCategory(Intent.CATEGORY_ALTERNATIVE);

            menu.addIntentOptions(
                Menu.CATEGORY_ALTERNATIVE,
                Menu.NONE,
                Menu.NONE,
                null,
                specifics,
                intent,
                Menu.NONE,
                items
            );

            if (items[0] != null) {
                items[0].setShortcut('1', 'e');
            }
        } else {
            menu.removeGroup(Menu.CATEGORY_ALTERNATIVE);
        }

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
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
        return super.onOptionsItemSelected(item);
    }

    /**
     * 导出全部笔记：把当前数据库里的所有笔记拼成文本，交给系统分享面板。
     */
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
            String title = cursor.getString(titleIndex);
            String note = cursor.getString(noteIndex);
            sb.append("【").append(title == null ? "" : title).append("】\n");
            sb.append(mTimeFormat.format(new Date(cursor.getLong(modifiedIndex)))).append("\n");
            sb.append(note == null ? "" : note).append("\n\n");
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

    /**
     * 分享单条笔记。
     */
    private void shareNote(Uri noteUri) {
        Cursor cursor = getContentResolver().query(noteUri, PROJECTION, null, null, null);
        if (cursor == null) {
            return;
        }
        String title = "";
        String note = "";
        long modified = 0L;
        if (cursor.moveToFirst()) {
            title = cursor.getString(cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_TITLE));
            note = cursor.getString(cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_NOTE));
            modified = cursor.getLong(
                    cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE));
        }
        cursor.close();

        String text = "【" + (title == null ? "" : title) + "】\n"
                + mTimeFormat.format(new Date(modified)) + "\n\n"
                + (note == null ? "" : note);

        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, title == null ? "" : title);
        send.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, getString(R.string.menu_share)));
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View view, ContextMenuInfo menuInfo) {
        AdapterView.AdapterContextMenuInfo info;
        try {
            info = (AdapterView.AdapterContextMenuInfo) menuInfo;
        } catch (ClassCastException e) {
            Log.e(TAG, "bad menuInfo", e);
            return;
        }

        Cursor cursor = (Cursor) getListAdapter().getItem(info.position);
        if (cursor == null) {
            return;
        }

        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.list_context_menu, menu);

        // 菜单标题为笔记标题
        menu.setHeaderTitle(cursor.getString(COLUMN_INDEX_TITLE));

        // 置顶项的文案随当前状态切换
        boolean pinned = cursor.getInt(
                cursor.getColumnIndexOrThrow(NotePad.Notes.COLUMN_NAME_PINNED)) == 1;
        MenuItem pinItem = menu.findItem(R.id.context_pin);
        if (pinItem != null) {
            pinItem.setTitle(pinned ? R.string.menu_unpin : R.string.menu_pin);
        }

        // 追加其它可以处理这条笔记的应用
        Intent intent = new Intent(null, Uri.withAppendedPath(getIntent().getData(),
                                        Integer.toString((int) info.id) ));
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
            clipboard.setPrimaryClip(ClipData.newUri(
                    getContentResolver(),
                    "Note",
                    noteUri));
            return true;
        } else if (id == R.id.context_share) {
            shareNote(noteUri);
            return true;
        } else if (id == R.id.context_pin) {
            togglePin(noteUri);
            return true;
        } else if (id == R.id.context_delete) {
            confirmDelete(noteUri, item.getTitle() == null ? "" : item.getTitle().toString());
            return true;
        }
        return super.onContextItemSelected(item);
    }

    /**
     * 置顶 / 取消置顶：更新 pinned 字段后重新查询，置顶笔记会自动排到最前。
     */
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
     * 删除前弹确认框，避免误删。
     */
    private void confirmDelete(final Uri noteUri, String title) {
        Cursor cursor = getContentResolver().query(noteUri, PROJECTION, null, null, null);
        String shownTitle = title;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                shownTitle = cursor.getString(COLUMN_INDEX_TITLE);
            }
            cursor.close();
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_delete_title)
                .setMessage(getString(R.string.dialog_delete_message, shownTitle))
                .setPositiveButton(R.string.dialog_delete_ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        getContentResolver().delete(noteUri, null, null);
                        requery();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    protected void onListItemClick(ListView l, View v, int position, long id) {
        Uri uri = ContentUris.withAppendedId(getIntent().getData(), id);
        String action = getIntent().getAction();

        if (Intent.ACTION_PICK.equals(action) || Intent.ACTION_GET_CONTENT.equals(action)) {
            setResult(RESULT_OK, new Intent().setData(uri));
        } else {
            startActivity(new Intent(Intent.ACTION_EDIT, uri));
        }
    }
}
