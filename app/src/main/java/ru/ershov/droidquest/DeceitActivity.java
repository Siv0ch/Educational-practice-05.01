package ru.ershov.droidquest;

import android.animation.Animator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewAnimationUtils;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class DeceitActivity extends AppCompatActivity {

    private static final String EXTRA_ANSWER_IS_TRUE =
            "ru.ershov.droidquest.answer_is_true";
    private static final String EXTRA_ANSWER_SHOWN =
            "ru.ershov.droidquest.answer_shown";
    private static final String KEY_ANSWER_SHOWN = "answerShown";

    private boolean mAnswerIsTrue;
    private boolean mAnswerShown;

    private TextView mAnswerTextView;
    private TextView mApiLevelTextView;
    private Button mShowAnswerButton;
    private View mAnswerContainer;

    public static Intent newIntent(Context packageContext, boolean answerIsTrue) {
        Intent intent = new Intent(packageContext, DeceitActivity.class);
        intent.putExtra(EXTRA_ANSWER_IS_TRUE, answerIsTrue);
        return intent;
    }

    public static boolean wasAnswerShown(Intent result) {
        return result != null && result.getBooleanExtra(EXTRA_ANSWER_SHOWN, false);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_deceit);

        mAnswerIsTrue = getIntent().getBooleanExtra(EXTRA_ANSWER_IS_TRUE, false);
        if (savedInstanceState != null) {
            mAnswerShown = savedInstanceState.getBoolean(KEY_ANSWER_SHOWN, false);
        }

        mAnswerTextView = findViewById(R.id.answer_text_view);
        mApiLevelTextView = findViewById(R.id.api_level_text_view);
        mShowAnswerButton = findViewById(R.id.show_answer_button);
        mAnswerContainer = findViewById(R.id.answer_container);

        mApiLevelTextView.setText(getString(R.string.api_level_text, Build.VERSION.SDK_INT));

        if (mAnswerShown) {
            revealAnswer(false);
            setAnswerShownResult(true);
        }

        mShowAnswerButton.setOnClickListener(v -> {
            mAnswerShown = true;
            revealAnswer(true);
            setAnswerShownResult(true);
        });
    }

    private void revealAnswer(boolean withAnimation) {
        showAnswer();

        if (withAnimation && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            int cx = mAnswerContainer.getWidth() / 2;
            int cy = mAnswerContainer.getHeight() / 2;
            float finalRadius = (float) Math.hypot(cx, cy);

            Animator animator = ViewAnimationUtils.createCircularReveal(
                    mAnswerContainer,
                    cx,
                    cy,
                    0f,
                    finalRadius
            );
            animator.start();
        }

        mShowAnswerButton.setVisibility(View.GONE);
    }

    private void showAnswer() {
        mAnswerTextView.setText(mAnswerIsTrue ? R.string.answer_true : R.string.answer_false);
    }

    private void setAnswerShownResult(boolean isAnswerShown) {
        Intent data = new Intent();
        data.putExtra(EXTRA_ANSWER_SHOWN, isAnswerShown);
        setResult(Activity.RESULT_OK, data);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(KEY_ANSWER_SHOWN, mAnswerShown);
    }
}
