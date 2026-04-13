package ru.ershov.bookdepository;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class BookFragment extends Fragment {

    private static final String ARG_BOOK_ID = "book_id";
    private static final String DIALOG_DATE = "DialogDate";
    private static final int REQUEST_DATE = 0;

    private Book mBook;
    private EditText mTitleField;
    private Button mDateButton;
    private CheckBox mReadedCheckBox;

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

        if (mBook != null) {
            mTitleField.setText(mBook.getTitle());
            updateDate();
            mReadedCheckBox.setChecked(mBook.isReaded());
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
        }
    }

    private void updateDate() {
        if (mBook == null) {
            return;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        mDateButton.setText(sdf.format(mBook.getDate()));
    }
}
