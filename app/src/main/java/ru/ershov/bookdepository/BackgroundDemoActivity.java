package ru.ershov.bookdepository;

import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.lang.ref.WeakReference;
import java.util.Random;

public class BackgroundDemoActivity extends AppCompatActivity {

    private TextView mTimerText;
    private Button mStartTimerButton;
    private Button mStopTimerButton;
    private final Handler mHandler = new Handler();
    private int mSeconds = 0;
    private boolean mTimerRunning = false;

    private ProgressBar mProgressBar;
    private TextView mProgressText;
    private TextView mResultText;
    private Button mStartLoadingButton;
    private Button mCancelLoadingButton;
    private CheckBox mSimulateErrorCheckBox;
    private LoadingTask mLoadingTask;

    private Button mStartParallelTasksButton;
    private ProgressBar[] mParallelProgressBars;
    private TextView[] mParallelProgressTexts;
    private ParallelLoadingTask[] mParallelTasks;

    private final Runnable mTimerRunnable = new Runnable() {
        @Override
        public void run() {
            if (mTimerRunning) {
                mSeconds++;
                mTimerText.setText(getString(R.string.timer_seconds, mSeconds));
                mHandler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_background_demo);

        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
        }
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.background_screen_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        initTimerUI();
        initLoadingUI();
        initParallelUI();
    }

    private void initTimerUI() {
        mTimerText = findViewById(R.id.timer_text);
        mStartTimerButton = findViewById(R.id.start_timer_button);
        mStopTimerButton = findViewById(R.id.stop_timer_button);

        mStartTimerButton.setOnClickListener(v -> startTimer());
        mStopTimerButton.setOnClickListener(v -> stopTimer());
    }

    private void startTimer() {
        mTimerRunning = true;
        mSeconds = 0;
        mTimerText.setText(getString(R.string.timer_seconds, mSeconds));
        mStartTimerButton.setEnabled(false);
        mStopTimerButton.setEnabled(true);
        mHandler.post(mTimerRunnable);
    }

    private void stopTimer() {
        mTimerRunning = false;
        mStartTimerButton.setEnabled(true);
        mStopTimerButton.setEnabled(false);
        mHandler.removeCallbacks(mTimerRunnable);
    }

    private void initLoadingUI() {
        mProgressBar = findViewById(R.id.progress_bar);
        mProgressText = findViewById(R.id.progress_text);
        mResultText = findViewById(R.id.result_text);
        mStartLoadingButton = findViewById(R.id.start_loading_button);
        mCancelLoadingButton = findViewById(R.id.cancel_loading_button);
        mSimulateErrorCheckBox = findViewById(R.id.simulate_error_checkbox);

        mStartLoadingButton.setOnClickListener(v -> startLoading());
        mCancelLoadingButton.setOnClickListener(v -> cancelLoading());
    }

    private void startLoading() {
        mStartLoadingButton.setEnabled(false);
        mCancelLoadingButton.setEnabled(true);
        mResultText.setText("");
        mProgressBar.setProgress(0);
        mProgressText.setText(getString(R.string.progress_default));

        mLoadingTask = new LoadingTask(this, mSimulateErrorCheckBox.isChecked());
        mLoadingTask.execute(100);
    }

    private void cancelLoading() {
        if (mLoadingTask != null) {
            mLoadingTask.cancel(true);
        }
    }

    private void initParallelUI() {
        mStartParallelTasksButton = findViewById(R.id.start_parallel_tasks_button);
        mParallelProgressBars = new ProgressBar[]{
                findViewById(R.id.parallel_progress_bar_1),
                findViewById(R.id.parallel_progress_bar_2),
                findViewById(R.id.parallel_progress_bar_3)
        };
        mParallelProgressTexts = new TextView[]{
                findViewById(R.id.parallel_progress_text_1),
                findViewById(R.id.parallel_progress_text_2),
                findViewById(R.id.parallel_progress_text_3)
        };
        mParallelTasks = new ParallelLoadingTask[3];

        mStartParallelTasksButton.setOnClickListener(v -> startParallelTasks());
    }

    private void startParallelTasks() {
        mStartParallelTasksButton.setEnabled(false);
        for (int i = 0; i < mParallelProgressBars.length; i++) {
            mParallelProgressBars[i].setProgress(0);
            mParallelProgressTexts[i].setText(getString(R.string.parallel_progress, i + 1, 0));
            mParallelTasks[i] = new ParallelLoadingTask(this, i);
            mParallelTasks[i].executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, 100);
        }
    }

    private void onParallelTaskProgress(int index, int progress) {
        mParallelProgressBars[index].setProgress(progress);
        mParallelProgressTexts[index].setText(getString(R.string.parallel_progress, index + 1, progress));
    }

    private void onParallelTaskFinished(int index, boolean success) {
        mParallelProgressTexts[index].setText(success
                ? getString(R.string.parallel_complete, index + 1)
                : getString(R.string.parallel_error, index + 1));

        boolean allFinished = true;
        for (ParallelLoadingTask task : mParallelTasks) {
            if (task != null && task.getStatus() != AsyncTask.Status.FINISHED) {
                allFinished = false;
                break;
            }
        }
        if (allFinished) {
            mStartParallelTasksButton.setEnabled(true);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTimer();
        if (mLoadingTask != null) {
            mLoadingTask.cancel(true);
        }
        if (mParallelTasks != null) {
            for (ParallelLoadingTask task : mParallelTasks) {
                if (task != null) {
                    task.cancel(true);
                }
            }
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    private static class LoadingTask extends AsyncTask<Integer, Integer, String> {
        private final WeakReference<BackgroundDemoActivity> mActivityRef;
        private final boolean mSimulateErrors;
        private final Random mRandom = new Random();

        LoadingTask(BackgroundDemoActivity activity, boolean simulateErrors) {
            mActivityRef = new WeakReference<>(activity);
            mSimulateErrors = simulateErrors;
        }

        @Override
        protected void onPreExecute() {
            BackgroundDemoActivity activity = mActivityRef.get();
            if (activity != null) {
                activity.mResultText.setText(activity.getString(R.string.loading_started));
            }
        }

        @Override
        protected String doInBackground(Integer... params) {
            int max = params[0];
            try {
                for (int i = 1; i <= max; i++) {
                    if (isCancelled()) {
                        return null;
                    }
                    Thread.sleep(60);
                    if (mSimulateErrors && i > 10 && mRandom.nextInt(40) == 0) {
                        BackgroundDemoActivity activity = mActivityRef.get();
                        if (activity == null) {
                            return null;
                        }
                        return activity.getString(R.string.loading_error, i, max);
                    }
                    publishProgress(i, max);
                }
            } catch (InterruptedException e) {
                return null;
            }

            BackgroundDemoActivity activity = mActivityRef.get();
            if (activity == null) {
                return null;
            }
            return activity.getString(R.string.loading_complete, max);
        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            BackgroundDemoActivity activity = mActivityRef.get();
            if (activity == null) {
                return;
            }
            int current = values[0];
            int total = values[1];
            int percent = (current * 100) / total;

            activity.mProgressBar.setProgress(percent);
            activity.mProgressText.setText(activity.getString(
                    R.string.progress_template,
                    percent,
                    current,
                    total
            ));
        }

        @Override
        protected void onPostExecute(String result) {
            BackgroundDemoActivity activity = mActivityRef.get();
            if (activity == null) {
                return;
            }
            activity.mResultText.setText(result);
            activity.mStartLoadingButton.setEnabled(true);
            activity.mCancelLoadingButton.setEnabled(false);
        }

        @Override
        protected void onCancelled() {
            BackgroundDemoActivity activity = mActivityRef.get();
            if (activity == null) {
                return;
            }
            activity.mResultText.setText(R.string.loading_interrupted);
            activity.mStartLoadingButton.setEnabled(true);
            activity.mCancelLoadingButton.setEnabled(false);
        }
    }

    private static class ParallelLoadingTask extends AsyncTask<Integer, Integer, Boolean> {
        private final WeakReference<BackgroundDemoActivity> mActivityRef;
        private final int mIndex;
        private final Random mRandom = new Random();

        ParallelLoadingTask(BackgroundDemoActivity activity, int index) {
            mActivityRef = new WeakReference<>(activity);
            mIndex = index;
        }

        @Override
        protected Boolean doInBackground(Integer... params) {
            int max = params[0];
            for (int i = 1; i <= max; i++) {
                if (isCancelled()) {
                    return false;
                }
                try {
                    Thread.sleep(25L + (mIndex * 10L));
                } catch (InterruptedException e) {
                    return false;
                }
                if (mRandom.nextInt(500) == 0) {
                    return false;
                }
                publishProgress(i);
            }
            return true;
        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            BackgroundDemoActivity activity = mActivityRef.get();
            if (activity != null) {
                activity.onParallelTaskProgress(mIndex, values[0]);
            }
        }

        @Override
        protected void onPostExecute(Boolean success) {
            BackgroundDemoActivity activity = mActivityRef.get();
            if (activity != null) {
                activity.onParallelTaskFinished(mIndex, success);
            }
        }

        @Override
        protected void onCancelled() {
            BackgroundDemoActivity activity = mActivityRef.get();
            if (activity != null) {
                activity.mParallelProgressTexts[mIndex].setText(
                        activity.getString(R.string.parallel_cancelled, mIndex + 1)
                );
                activity.mStartParallelTasksButton.setEnabled(true);
            }
        }
    }
}
