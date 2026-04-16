package ru.ershov.bookdepository;

import java.util.Date;
import java.util.UUID;

public class Book {
    private final UUID mId;
    private String mTitle;
    private Date mDate;
    private boolean mReaded;
    private String mCoverUri;

    public Book() {
        this(UUID.randomUUID());
    }

    public Book(UUID id) {
        mId = id;
        mTitle = "";
        mDate = new Date();
        mReaded = false;
        mCoverUri = null;
    }

    public UUID getId() {
        return mId;
    }

    public String getTitle() {
        return mTitle;
    }

    public void setTitle(String title) {
        mTitle = title;
    }

    public Date getDate() {
        return mDate;
    }

    public void setDate(Date date) {
        mDate = date;
    }

    public boolean isReaded() {
        return mReaded;
    }

    public void setReaded(boolean readed) {
        mReaded = readed;
    }

    public String getCoverUri() {
        return mCoverUri;
    }

    public void setCoverUri(String coverUri) {
        mCoverUri = coverUri;
    }

    public boolean hasCover() {
        return mCoverUri != null && !mCoverUri.trim().isEmpty();
    }

    public String getPhotoFilename() {
        return "IMG_" + mId.toString() + ".jpg";
    }
}
