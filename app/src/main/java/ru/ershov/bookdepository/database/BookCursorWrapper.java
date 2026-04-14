package ru.ershov.bookdepository.database;

import android.database.Cursor;
import android.database.CursorWrapper;

import java.util.Date;
import java.util.UUID;

import ru.ershov.bookdepository.Book;
import ru.ershov.bookdepository.database.BookDbSchema.BookTable;

public class BookCursorWrapper extends CursorWrapper {
    public BookCursorWrapper(Cursor cursor) {
        super(cursor);
    }

    public Book getBook() {
        String uuidString = getString(getColumnIndexOrThrow(BookTable.Cols.UUID));
        String title = getString(getColumnIndexOrThrow(BookTable.Cols.TITLE));
        long date = getLong(getColumnIndexOrThrow(BookTable.Cols.DATE));
        int isReaded = getInt(getColumnIndexOrThrow(BookTable.Cols.READED));
        int coverUriIndex = getColumnIndex(BookTable.Cols.COVER_URI);

        Book book = new Book(UUID.fromString(uuidString));
        book.setTitle(title);
        book.setDate(new Date(date));
        book.setReaded(isReaded != 0);

        if (coverUriIndex >= 0) {
            book.setCoverUri(getString(coverUriIndex));
        }

        return book;
    }
}
