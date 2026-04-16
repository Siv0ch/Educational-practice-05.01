package ru.ershov.bookdepository;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.NotificationCompat;

public class NotificationDemoActivity extends AppCompatActivity {

    private NotificationManager mNotificationManager;
    private ActivityResultLauncher<String> mNotificationPermissionLauncher;
    private Runnable mPendingAction;

    private final Handler mHandler = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_demo);

        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
        }
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.notification_screen_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        mNotificationManager = NotificationUtils.getManager(this);
        NotificationUtils.createNotificationChannel(this);
        initPermissionLauncher();
        handleIncomingAction(getIntent());
        initButtons();
    }

    private void initPermissionLauncher() {
        mNotificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted && mPendingAction != null) {
                        Runnable action = mPendingAction;
                        mPendingAction = null;
                        action.run();
                    } else if (!isGranted) {
                        Toast.makeText(this, R.string.notifications_permission_needed, Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void initButtons() {
        Button simpleButton = findViewById(R.id.simple_notification_button);
        Button actionButton = findViewById(R.id.action_notification_button);
        Button progressButton = findViewById(R.id.progress_notification_button);
        Button bigTextButton = findViewById(R.id.big_text_notification_button);
        Button bigPictureButton = findViewById(R.id.big_picture_notification_button);
        Button groupedButton = findViewById(R.id.grouped_notification_button);
        Button enablePeriodicButton = findViewById(R.id.enable_periodic_notification_button);
        Button disablePeriodicButton = findViewById(R.id.disable_periodic_notification_button);
        Button cancelButton = findViewById(R.id.cancel_notification_button);

        simpleButton.setOnClickListener(v -> runWithNotificationPermission(this::showSimpleNotification));
        actionButton.setOnClickListener(v -> runWithNotificationPermission(this::showActionNotification));
        progressButton.setOnClickListener(v -> runWithNotificationPermission(this::showProgressNotification));
        bigTextButton.setOnClickListener(v -> runWithNotificationPermission(this::showBigTextNotification));
        bigPictureButton.setOnClickListener(v -> runWithNotificationPermission(this::showBigPictureNotification));
        groupedButton.setOnClickListener(v -> runWithNotificationPermission(this::showGroupedNotifications));
        enablePeriodicButton.setOnClickListener(v -> runWithNotificationPermission(this::enablePeriodicNotifications));
        disablePeriodicButton.setOnClickListener(v -> disablePeriodicNotifications());
        cancelButton.setOnClickListener(v -> {
            if (mNotificationManager != null) {
                mNotificationManager.cancelAll();
            }
        });
    }

    private void runWithNotificationPermission(Runnable action) {
        if (NotificationUtils.hasNotificationPermission(this)) {
            action.run();
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            mPendingAction = action;
            mNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            action.run();
        }
    }

    private void handleIncomingAction(Intent intent) {
        if (intent == null || !intent.hasExtra(NotificationUtils.EXTRA_ACTION)) {
            return;
        }
        String action = intent.getStringExtra(NotificationUtils.EXTRA_ACTION);
        Toast.makeText(this, getString(R.string.action_done_toast, action), Toast.LENGTH_SHORT).show();
        intent.removeExtra(NotificationUtils.EXTRA_ACTION);
    }

    private PendingIntent createActivityPendingIntent(int requestCode, Intent intent) {
        return PendingIntent.getActivity(
                this,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private void showSimpleNotification() {
        Intent intent = new Intent(this, NotificationDemoActivity.class);
        PendingIntent pendingIntent = createActivityPendingIntent(0, intent);

        NotificationCompat.Builder builder = NotificationUtils.baseBuilder(this)
                .setContentTitle(getString(R.string.simple_notification_title))
                .setContentText(getString(R.string.simple_notification_text))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        mNotificationManager.notify(NotificationUtils.NOTIFICATION_ID, builder.build());
    }

    private void showActionNotification() {
        Intent okIntent = new Intent(this, NotificationDemoActivity.class);
        okIntent.putExtra(NotificationUtils.EXTRA_ACTION, getString(R.string.action_ok));
        PendingIntent okPendingIntent = createActivityPendingIntent(1, okIntent);

        Intent cancelIntent = new Intent(this, NotificationDemoActivity.class);
        cancelIntent.putExtra(NotificationUtils.EXTRA_ACTION, getString(R.string.action_cancel));
        PendingIntent cancelPendingIntent = createActivityPendingIntent(2, cancelIntent);

        NotificationCompat.Builder builder = NotificationUtils.baseBuilder(this)
                .setContentTitle(getString(R.string.action_notification_title))
                .setContentText(getString(R.string.action_notification_text))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .addAction(android.R.drawable.ic_menu_save, getString(R.string.action_ok), okPendingIntent)
                .addAction(android.R.drawable.ic_menu_delete, getString(R.string.action_cancel), cancelPendingIntent)
                .setAutoCancel(true);

        mNotificationManager.notify(NotificationUtils.NOTIFICATION_ID + 1, builder.build());
    }

    private void showProgressNotification() {
        NotificationCompat.Builder builder = NotificationUtils.baseBuilder(this)
                .setContentTitle(getString(R.string.progress_notification_title))
                .setContentText(getString(R.string.progress_notification_text))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOnlyAlertOnce(true)
                .setProgress(100, 0, false);

        mNotificationManager.notify(NotificationUtils.NOTIFICATION_ID + 2, builder.build());

        mHandler.postDelayed(() -> updateProgress(30), 1000);
        mHandler.postDelayed(() -> updateProgress(60), 2000);
        mHandler.postDelayed(() -> {
            updateProgress(100);
            showProgressComplete();
        }, 3000);
    }

    private void updateProgress(int progress) {
        NotificationCompat.Builder builder = NotificationUtils.baseBuilder(this)
                .setContentTitle(getString(R.string.progress_notification_title))
                .setContentText(getString(R.string.progress_notification_percent, progress))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOnlyAlertOnce(true)
                .setProgress(100, progress, false);

        mNotificationManager.notify(NotificationUtils.NOTIFICATION_ID + 2, builder.build());
    }

    private void showProgressComplete() {
        NotificationCompat.Builder builder = NotificationUtils.baseBuilder(this)
                .setContentTitle(getString(R.string.progress_complete_title))
                .setContentText(getString(R.string.progress_complete_text))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setProgress(0, 0, false)
                .setAutoCancel(true);

        mNotificationManager.notify(NotificationUtils.NOTIFICATION_ID + 2, builder.build());
    }

    private void showBigTextNotification() {
        String longText = getString(R.string.big_text_full);

        NotificationCompat.BigTextStyle bigTextStyle = new NotificationCompat.BigTextStyle()
                .bigText(longText)
                .setBigContentTitle(getString(R.string.big_text_expanded_title))
                .setSummaryText(getString(R.string.big_text_summary));

        NotificationCompat.Builder builder = NotificationUtils.baseBuilder(this)
                .setContentTitle(getString(R.string.big_text_notification_title))
                .setContentText(getString(R.string.big_text_notification_short))
                .setStyle(bigTextStyle)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        mNotificationManager.notify(NotificationUtils.NOTIFICATION_ID + 3, builder.build());
    }

    private void showBigPictureNotification() {
        Bitmap bitmap = BitmapFactory.decodeResource(getResources(), R.drawable.test_image);

        int maxHeight = 512;
        int maxWidth = 512;
        if (bitmap.getHeight() > maxHeight || bitmap.getWidth() > maxWidth) {
            bitmap = Bitmap.createScaledBitmap(bitmap, maxWidth, maxHeight, true);
        }

        NotificationCompat.BigPictureStyle style = new NotificationCompat.BigPictureStyle()
                .bigPicture(bitmap)
                .setBigContentTitle(getString(R.string.big_picture_title))
                .setSummaryText(getString(R.string.big_picture_summary));

        NotificationCompat.Builder builder = NotificationUtils.baseBuilder(this)
                .setContentTitle(getString(R.string.big_picture_title))
                .setContentText(getString(R.string.big_picture_text))
                .setStyle(style)
                .setLargeIcon(bitmap)
                .setAutoCancel(true);

        mNotificationManager.notify(NotificationUtils.NOTIFICATION_ID + 4, builder.build());
    }

    private void showGroupedNotifications() {
        for (int i = 1; i <= 3; i++) {
            NotificationCompat.Builder itemBuilder = NotificationUtils.baseBuilder(this)
                    .setContentTitle(getString(R.string.group_item_title, i))
                    .setContentText(getString(R.string.group_item_text, i))
                    .setGroup(NotificationUtils.GROUP_KEY_DEMO)
                    .setAutoCancel(true);

            mNotificationManager.notify(NotificationUtils.NOTIFICATION_ID + 10 + i, itemBuilder.build());
        }

        NotificationCompat.Builder summaryBuilder = NotificationUtils.baseBuilder(this)
                .setContentTitle(getString(R.string.group_summary_title))
                .setContentText(getString(R.string.group_summary_text))
                .setStyle(new NotificationCompat.InboxStyle()
                        .addLine(getString(R.string.group_item_title, 1))
                        .addLine(getString(R.string.group_item_title, 2))
                        .addLine(getString(R.string.group_item_title, 3))
                        .setSummaryText(getString(R.string.group_summary_text)))
                .setGroup(NotificationUtils.GROUP_KEY_DEMO)
                .setGroupSummary(true)
                .setAutoCancel(true);

        mNotificationManager.notify(NotificationUtils.GROUP_SUMMARY_ID, summaryBuilder.build());
    }

    private void enablePeriodicNotifications() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        PendingIntent pendingIntent = getPeriodicPendingIntent();
        long intervalMillis = AlarmManager.INTERVAL_HOUR;
        long triggerAtMillis = System.currentTimeMillis() + 10_000;

        alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                intervalMillis,
                pendingIntent
        );
        Toast.makeText(this, R.string.periodic_enabled, Toast.LENGTH_SHORT).show();
    }

    private void disablePeriodicNotifications() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        PendingIntent pendingIntent = getPeriodicPendingIntent();
        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }
        pendingIntent.cancel();
        Toast.makeText(this, R.string.periodic_disabled, Toast.LENGTH_SHORT).show();
    }

    private PendingIntent getPeriodicPendingIntent() {
        Intent intent = new Intent(this, NotificationPublisherReceiver.class);
        return PendingIntent.getBroadcast(
                this,
                99,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingAction(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mHandler.removeCallbacksAndMessages(null);
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
