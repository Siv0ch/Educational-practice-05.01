package ru.ershov.bookdepository;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import java.io.File;

public class PhotoDialogFragment extends DialogFragment {

    private static final String ARG_PHOTO_PATH = "photo_path";
    private static final String ARG_COVER_URI = "cover_uri";

    public static PhotoDialogFragment newInstance(@Nullable String photoPath, @Nullable String coverUri) {
        Bundle args = new Bundle();
        args.putString(ARG_PHOTO_PATH, photoPath);
        args.putString(ARG_COVER_URI, coverUri);

        PhotoDialogFragment fragment = new PhotoDialogFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_photo, container, false);
        ImageView imageView = view.findViewById(R.id.dialog_photo_image);

        Bundle args = requireArguments();
        String photoPath = args.getString(ARG_PHOTO_PATH);
        String coverUri = args.getString(ARG_COVER_URI);

        if (photoPath != null && new File(photoPath).exists()) {
            Bitmap bitmap = PictureUtils.getScaledBitmap(photoPath, requireActivity());
            imageView.setImageBitmap(bitmap);
        } else if (coverUri != null && !coverUri.trim().isEmpty()) {
            imageView.setImageURI(Uri.parse(coverUri));
        }

        imageView.setOnClickListener(v -> dismiss());
        return view;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            getDialog().getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            );
        }
    }
}
