package ru.ershov.bookdepository;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class BookListFragment extends Fragment {

    private static final String SAVED_SUBTITLE_VISIBLE = "subtitle";

    private RecyclerView mBookRecyclerView;
    private TextView mEmptyTextView;
    private BookAdapter mAdapter;
    private boolean mSubtitleVisible;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);

        if (savedInstanceState != null) {
            mSubtitleVisible = savedInstanceState.getBoolean(SAVED_SUBTITLE_VISIBLE, false);
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_book_list, container, false);

        mBookRecyclerView = view.findViewById(R.id.book_recycler_view);
        mBookRecyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));

        mEmptyTextView = view.findViewById(R.id.empty_books_text_view);

        updateUI();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        updateUI();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(SAVED_SUBTITLE_VISIBLE, mSubtitleVisible);
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);
        inflater.inflate(R.menu.fragment_book_list, menu);

        MenuItem subtitleItem = menu.findItem(R.id.menu_item_show_subtitle);
        subtitleItem.setTitle(mSubtitleVisible
                ? R.string.hide_subtitle
                : R.string.show_subtitle);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.menu_item_new_book) {
            Book book = new Book();
            BookLab.get(requireActivity()).addBook(book);

            Intent intent = BookPagerActivity.newIntent(requireActivity(), book.getId());
            startActivity(intent);
            return true;
        }

        if (item.getItemId() == R.id.menu_item_share_book_list) {
            shareBookList();
            return true;
        }

        if (item.getItemId() == R.id.menu_item_background_demo) {
            startActivity(new Intent(requireActivity(), BackgroundDemoActivity.class));
            return true;
        }

        if (item.getItemId() == R.id.menu_item_notification_demo) {
            startActivity(new Intent(requireActivity(), NotificationDemoActivity.class));
            return true;
        }

        if (item.getItemId() == R.id.menu_item_show_subtitle) {
            mSubtitleVisible = !mSubtitleVisible;
            requireActivity().invalidateOptionsMenu();
            updateSubtitle();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void updateUI() {
        BookLab bookLab = BookLab.get(requireActivity());
        List<Book> books = bookLab.getBooks();

        if (mAdapter == null) {
            mAdapter = new BookAdapter(books);
            mBookRecyclerView.setAdapter(mAdapter);
        } else {
            mAdapter.setBooks(books);
        }

        if (books.isEmpty()) {
            mBookRecyclerView.setVisibility(View.GONE);
            mEmptyTextView.setVisibility(View.VISIBLE);
        } else {
            mBookRecyclerView.setVisibility(View.VISIBLE);
            mEmptyTextView.setVisibility(View.GONE);
        }

        updateSubtitle();
    }

    private void updateSubtitle() {
        int bookCount = BookLab.get(requireActivity()).getBooks().size();
        String subtitle = getResources().getQuantityString(
                R.plurals.subtitle_plural,
                bookCount,
                bookCount
        );

        if (!mSubtitleVisible) {
            subtitle = null;
        }

        AppCompatActivity activity = (AppCompatActivity) requireActivity();
        if (activity.getSupportActionBar() != null) {
            activity.getSupportActionBar().setSubtitle(subtitle);
        }
    }

    private void shareBookList() {
        List<Book> books = BookLab.get(requireActivity()).getBooks();
        StringBuilder builder = new StringBuilder();

        for (int i = 0; i < books.size(); i++) {
            Book book = books.get(i);
            String title = book.getTitle();
            if (title == null || title.trim().isEmpty()) {
                title = getString(R.string.untitled_book);
            }

            String status = book.isReaded()
                    ? getString(R.string.book_report_readed)
                    : getString(R.string.book_report_unreaded);

            builder.append(getString(R.string.book_list_item, i + 1, title.trim(), status));
            if (i < books.size() - 1) {
                builder.append("\n");
            }
        }

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.book_list_share_subject));
        intent.putExtra(Intent.EXTRA_TEXT, builder.toString());

        PackageManager packageManager = requireActivity().getPackageManager();
        if (intent.resolveActivity(packageManager) != null) {
            Intent chooserIntent = Intent.createChooser(intent,
                    getString(R.string.book_list_share_title));
            startActivity(chooserIntent);
        } else {
            Toast.makeText(getActivity(), R.string.no_share_apps, Toast.LENGTH_SHORT).show();
        }
    }

    private class BookHolder extends RecyclerView.ViewHolder implements View.OnClickListener {
        private Book mBook;
        private final TextView mTitleTextView;
        private final TextView mDateTextView;
        private final CheckBox mReadedCheckBox;

        BookHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_book, parent, false));

            mTitleTextView = itemView.findViewById(R.id.list_item_book_title_text_view);
            mDateTextView = itemView.findViewById(R.id.list_item_book_date_text_view);
            mReadedCheckBox = itemView.findViewById(R.id.list_item_book_readed_check_box);

            itemView.setOnClickListener(this);
        }

        void bind(Book book) {
            mBook = book;
            String title = mBook.getTitle();
            if (title == null || title.trim().isEmpty()) {
                title = getString(R.string.untitled_book);
            }
            mTitleTextView.setText(title);

            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
            mDateTextView.setText(sdf.format(mBook.getDate()));

            mReadedCheckBox.setChecked(mBook.isReaded());
            mReadedCheckBox.setEnabled(false);
        }

        @Override
        public void onClick(View v) {
            Intent intent = BookPagerActivity.newIntent(requireActivity(), mBook.getId());
            startActivity(intent);
        }
    }

    private class BookAdapter extends RecyclerView.Adapter<BookHolder> {
        private List<Book> mBooks;

        BookAdapter(List<Book> books) {
            mBooks = books;
        }

        void setBooks(List<Book> books) {
            mBooks = books;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public BookHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inflater = LayoutInflater.from(getActivity());
            return new BookHolder(inflater, parent);
        }

        @Override
        public void onBindViewHolder(@NonNull BookHolder holder, int position) {
            holder.bind(mBooks.get(position));
        }

        @Override
        public int getItemCount() {
            return mBooks.size();
        }
    }
}
