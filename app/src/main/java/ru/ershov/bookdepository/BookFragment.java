package ru.ershov.bookdepository;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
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
import android.view.ViewTreeObserver;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import java.io.File;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import ru.ershov.bookdepository.BuildConfig;

public class BookFragment extends Fragment {

    private static final String ARG_BOOK_ID = "book_id";
    private static final String DIALOG_DATE = "DialogDate";
    private static final String DIALOG_PHOTO = "DialogPhoto";
    private static final int REQUEST_DATE = 0;
    private static final int REQUEST_COVER = 1;
    private static final int REQUEST_PHOTO = 2;
    private static final int REQUEST_CAMERA_PERMISSION = 3;

    private Book mBook;
    private File mPhotoFile;

    private EditText mTitleField;
    private Button mDateButton;
    private CheckBox mReadedCheckBox;
    private Button mReportButton;
    private Button mOpenInBrowserButton;
    private Button mChooseCoverButton;
    private ImageButton mPhotoButton;
    private ImageView mPhotoView;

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
        if (mBook != null) {
            mPhotoFile = BookLab.get(requireActivity()).getPhotoFile(mBook);
        }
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
        mPhotoButton = v.findViewById(R.id.book_camera);
        mPhotoView = v.findViewById(R.id.book_photo);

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

        mReportButton.setOnClickListener(v12 -> sendBookReport());
        mOpenInBrowserButton.setOnClickListener(v13 -> openBookInBrowser());
        mChooseCoverButton.setOnClickListener(v14 -> pickCoverImage());

        mPhotoView.setOnClickListener(v15 -> showEnlargedPhoto());
        setupCameraButton();
        updatePhotoView();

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

        if (resultCode != Activity.RESULT_OK) {
            return;
        }

        if (requestCode == REQUEST_DATE) {
            if (data == null) {
                return;
            }
            Date date = (Date) data.getSerializableExtra(DatePickerFragment.EXTRA_DATE);
            if (mBook != null && date != null) {
                mBook.setDate(date);
                updateDate();
            }
        } else if (requestCode == REQUEST_COVER) {
            if (data == null) {
                return;
            }
            Uri coverUri = data.getData();
            if (mBook != null && coverUri != null) {
                mBook.setCoverUri(coverUri.toString());
                updatePhotoView();
            }
        } else if (requestCode == REQUEST_PHOTO) {
            revokeCameraUriPermission();
            if (mBook != null) {
                mBook.setCoverUri(null);
            }
            updatePhotoView();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchCamera();
            } else {
                Toast.makeText(getActivity(), R.string.camera_permission_required, Toast.LENGTH_SHORT).show();
            }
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

    private void setupCameraButton() {
        Intent captureImage = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        PackageManager packageManager = requireActivity().getPackageManager();
        boolean canTakePhoto = mPhotoFile != null && captureImage.resolveActivity(packageManager) != null;
        mPhotoButton.setEnabled(canTakePhoto);

        mPhotoButton.setOnClickListener(v -> {
            if (!canTakePhoto) {
                Toast.makeText(getActivity(), R.string.no_camera_apps, Toast.LENGTH_SHORT).show();
                return;
            }

            if (requireActivity().checkSelfPermission(Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
            } else {
                launchCamera();
            }
        });
    }

    private void launchCamera() {
        if (mPhotoFile == null) {
            Toast.makeText(getActivity(), R.string.camera_file_error, Toast.LENGTH_SHORT).show();
            return;
        }

        Uri uri = getPhotoFileUri();
        Intent captureImage = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        captureImage.putExtra(MediaStore.EXTRA_OUTPUT, uri);

        PackageManager packageManager = requireActivity().getPackageManager();
        List<ResolveInfo> cameraActivities = packageManager.queryIntentActivities(
                captureImage,
                PackageManager.MATCH_DEFAULT_ONLY
        );

        for (ResolveInfo activity : cameraActivities) {
            requireActivity().grantUriPermission(
                    activity.activityInfo.packageName,
                    uri,
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
        }

        startActivityForResult(captureImage, REQUEST_PHOTO);
    }

    private void revokeCameraUriPermission() {
        if (mPhotoFile == null) {
            return;
        }

        Uri uri = getPhotoFileUri();
        requireActivity().revokeUriPermission(
                uri,
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION
        );
    }

    private Uri getPhotoFileUri() {
        return FileProvider.getUriForFile(
                requireActivity(),
                BuildConfig.APPLICATION_ID + ".provider",
                mPhotoFile
        );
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

    private void updatePhotoView() {
        if (mBook != null && mBook.hasCover()) {
            mPhotoView.setImageURI(Uri.parse(mBook.getCoverUri()));
            return;
        }

        if (mPhotoFile == null || !mPhotoFile.exists()) {
            mPhotoView.setImageDrawable(null);
            return;
        }

        int width = mPhotoView.getWidth();
        int height = mPhotoView.getHeight();
        if (width <= 0 || height <= 0) {
            ViewTreeObserver observer = mPhotoView.getViewTreeObserver();
            observer.addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout() {
                    if (mPhotoView.getWidth() > 0 && mPhotoView.getHeight() > 0) {
                        mPhotoView.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                        updatePhotoView();
                    }
                }
            });
            return;
        }

        Bitmap bitmap = PictureUtils.getScaledBitmap(mPhotoFile.getPath(), width, height);
        mPhotoView.setImageBitmap(bitmap);
    }

    private void showEnlargedPhoto() {
        String photoPath = null;
        String coverUri = null;

        if (mBook != null && mBook.hasCover()) {
            coverUri = mBook.getCoverUri();
        } else if (mPhotoFile != null && mPhotoFile.exists()) {
            photoPath = mPhotoFile.getPath();
        } else {
            Toast.makeText(getActivity(), R.string.no_photo_selected, Toast.LENGTH_SHORT).show();
            return;
        }

        PhotoDialogFragment dialog = PhotoDialogFragment.newInstance(photoPath, coverUri);
        dialog.show(getParentFragmentManager(), DIALOG_PHOTO);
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

        Uri imageUri = getCurrentShareableImageUri();
        if (imageUri != null) {
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_STREAM, imageUri);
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

    @Nullable
    private Uri getCurrentShareableImageUri() {
        if (mBook != null && mBook.hasCover()) {
            return Uri.parse(mBook.getCoverUri());
        }

        if (mPhotoFile != null && mPhotoFile.exists()) {
            return FileProvider.getUriForFile(
                    requireActivity(),
                    BuildConfig.APPLICATION_ID + ".provider",
                    mPhotoFile
            );
        }

        return null;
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
