package ru.ershov.bookdepository.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import ru.ershov.bookdepository.database.BookDbSchema.BookTable;

public class BookBaseHelper extends SQLiteOpenHelper {
    private static final int VERSION = 2;
    private static final String DATABASE_NAME = "bookBase.db";

    public BookBaseHelper(@Nullable Context context) {
        super(context, DATABASE_NAME, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("create table " + BookTable.NAME + " (" +
                "_id integer primary key autoincrement, " +
                BookTable.Cols.UUID + " text, " +
                BookTable.Cols.TITLE + " text, " +
                BookTable.Cols.DATE + " integer, " +
                BookTable.Cols.READED + " integer, " +
                BookTable.Cols.COVER_URI + " text" +
                ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("alter table " + BookTable.NAME +
                    " add column " + BookTable.Cols.COVER_URI + " text");
        }
    }
}
