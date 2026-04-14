package ru.ershov.bookdepository;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Date;
import java.util.UUID;

public class BookFragment extends Fragment {

    private static final String ARG_BOOK_ID = "book_id";
    private static final String DIALOG_DATE = "DialogDate";
    private static final int REQUEST_DATE = 0;
    private static final int REQUEST_COVER = 1;

    private Book mBook;
    private EditText mTitleField;
    private Button mDateButton;
    private CheckBox mReadedCheckBox;
    private Button mReportButton;
    private Button mOpenInBrowserButton;
    private Button mChooseCoverButton;
    private TextView mCoverStatusTextView;
    private ImageView mCoverPreviewImageView;

    public static BookFragment newInstance(UUID bookId) {
        Bundle args = new Bundle();
        args.putSerializable(ARG_BOOK_ID, bookId);

        BookFragment fragment = new BookFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);

        UUID bookId = (UUID) requireArguments().getSerializable(ARG_BOOK_ID);
        mBook = BookLab.get(requireActivity()).getBook(bookId);
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mBook != null) {
            BookLab.get(requireActivity()).updateBook(mBook);
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_book, container, false);

        mTitleField = v.findViewById(R.id.book_title);
        mDateButton = v.findViewById(R.id.book_date);
        mReadedCheckBox = v.findViewById(R.id.book_readed);
        mReportButton = v.findViewById(R.id.book_report);
        mOpenInBrowserButton = v.findViewById(R.id.book_open_in_browser);
        mChooseCoverButton = v.findViewById(R.id.book_choose_cover);
        mCoverStatusTextView = v.findViewById(R.id.book_cover_status);
        mCoverPreviewImageView = v.findViewById(R.id.book_cover_preview);

        if (mBook != null) {
            mTitleField.setText(mBook.getTitle());
            updateDate();
            mReadedCheckBox.setChecked(mBook.isReaded());
            updateCoverPreview();
        }

        mTitleField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (mBook != null) {
                    mBook.setTitle(s.toString());
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        mDateButton.setOnClickListener(v1 -> {
            if (mBook == null) {
                return;
            }

            FragmentManager manager = getParentFragmentManager();
            DatePickerFragment dialog = DatePickerFragment.newInstance(mBook.getDate());
            dialog.setTargetFragment(BookFragment.this, REQUEST_DATE);
            dialog.show(manager, DIALOG_DATE);
        });

        mReadedCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (mBook != null) {
                mBook.setReaded(isChecked);
            }
        });

        mReportButton.setOnClickListener(v12 -> sendBookReport());
        mOpenInBrowserButton.setOnClickListener(v13 -> openBookInBrowser());
        mChooseCoverButton.setOnClickListener(v14 -> pickCoverImage());

        return v;
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);
        inflater.inflate(R.menu.fragment_book, menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.menu_item_delete_book) {
            if (mBook != null) {
                BookLab.get(requireActivity()).deleteBook(mBook);
            }
            requireActivity().finish();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != Activity.RESULT_OK || data == null) {
            return;
        }

        if (requestCode == REQUEST_DATE) {
            Date date = (Date) data.getSerializableExtra(DatePickerFragment.EXTRA_DATE);
            if (mBook != null && date != null) {
                mBook.setDate(date);
                updateDate();
            }
        } else if (requestCode == REQUEST_COVER) {
            Uri selectedImageUri = data.getData();
            if (mBook != null && selectedImageUri != null) {
                String savedImagePath = saveImageToAppStorage(selectedImageUri);
                if (savedImagePath != null) {
                    mBook.setCoverUri(savedImagePath);
                    updateCoverPreview();
                    Toast.makeText(getActivity(), "Обложка сохранена", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(getActivity(), "Не удалось сохранить обложку", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private String saveImageToAppStorage(Uri sourceUri) {
        try {
            String fileName = "cover_" + System.currentTimeMillis() + ".jpg";
            File destinationFile = new File(requireActivity().getFilesDir(), fileName);

            InputStream inputStream = requireActivity().getContentResolver().openInputStream(sourceUri);
            FileOutputStream outputStream = new FileOutputStream(destinationFile);

            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }

            inputStream.close();
            outputStream.close();

            return destinationFile.getAbsolutePath();

        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    private void updateDate() {
        if (mBook == null) {
            return;
        }

        String dateString = android.text.format.DateFormat.getDateFormat(requireActivity())
                .format(mBook.getDate());
        mDateButton.setText(dateString);
    }

    private String getBookReport() {
        if (mBook == null) {
            return "";
        }

        String readedString;
        if (mBook.isReaded()) {
            readedString = getString(R.string.book_report_readed);
        } else {
            readedString = getString(R.string.book_report_unreaded);
        }

        String dateString = DateFormat.getDateFormat(requireActivity()).format(mBook.getDate());
        return getString(
                R.string.book_report,
                getDisplayTitle(),
                dateString,
                readedString
        );
    }

    private void sendBookReport() {
        if (mBook == null) {
            return;
        }

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.putExtra(Intent.EXTRA_TEXT, getBookReport());
        intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.book_report_subject));

        if (mBook.hasCover()) {
            Uri coverUri = Uri.parse(mBook.getCoverUri());
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_STREAM, coverUri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            intent.setType("text/plain");
        }

        PackageManager packageManager = requireActivity().getPackageManager();
        if (intent.resolveActivity(packageManager) != null) {
            Intent chooserIntent = Intent.createChooser(intent, getString(R.string.send_report));
            startActivity(chooserIntent);
        } else {
            Toast.makeText(getActivity(), R.string.no_share_apps, Toast.LENGTH_SHORT).show();
        }
    }

    private void openBookInBrowser() {
        if (mBook == null) {
            return;
        }

        Uri webPage = Uri.parse("https://www.google.com/search?q=" + Uri.encode(getDisplayTitle()));
        Intent intent = new Intent(Intent.ACTION_VIEW, webPage);

        PackageManager packageManager = requireActivity().getPackageManager();
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent);
        } else {
            Toast.makeText(getActivity(), R.string.no_browser_apps, Toast.LENGTH_SHORT).show();
        }
    }

    private void pickCoverImage() {
        Intent pickIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        pickIntent.setType("image/*");

        PackageManager packageManager = requireActivity().getPackageManager();
        if (pickIntent.resolveActivity(packageManager) != null) {
            startActivityForResult(pickIntent, REQUEST_COVER);
        } else {
            Toast.makeText(getActivity(), R.string.no_gallery_apps, Toast.LENGTH_SHORT).show();
        }
    }

    private void updateCoverPreview() {
        if (mBook == null || !mBook.hasCover()) {
            mCoverPreviewImageView.setImageDrawable(null);
            mCoverPreviewImageView.setVisibility(View.GONE);
            mCoverStatusTextView.setText(R.string.cover_not_selected);
            return;
        }

        String coverPath = mBook.getCoverUri();
        File coverFile = new File(coverPath);

        if (coverFile.exists()) {
            Uri coverUri = FileProvider.getUriForFile(
                    requireActivity(),
                    requireActivity().getPackageName() + ".fileprovider",
                    coverFile
            );
            mCoverPreviewImageView.setImageURI(coverUri);
            mCoverPreviewImageView.setVisibility(View.VISIBLE);
            mCoverStatusTextView.setText(R.string.cover_selected);
        } else {
            mCoverPreviewImageView.setImageResource(android.R.drawable.ic_menu_gallery);
            mCoverPreviewImageView.setVisibility(View.VISIBLE);
            mCoverStatusTextView.setText(R.string.cover_selected);
        }
    }

    private String getDisplayTitle() {
        if (mBook == null) {
            return getString(R.string.untitled_book);
        }

        String title = mBook.getTitle();
        if (title == null || title.trim().isEmpty()) {
            return getString(R.string.untitled_book);
        }
        return title.trim();
    }
}