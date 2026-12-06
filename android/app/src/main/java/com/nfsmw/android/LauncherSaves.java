// SPDX-License-Identifier: GPL-3.0-only
package com.nfsmw.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import java.io.*;
import java.text.DateFormat;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/** SAF documents, private backups and background transactions. No storage permission or automatic upload. */
final class LauncherSaves {
    private static final int EXPORT = 81, IMPORT = 82;
    private final Activity activity;
    private final Executor worker;
    private final Consumer<Boolean> setBusy;
    private final File root, backups;
    private boolean busy, failedRecovery;
    private final Handler main = new Handler(Looper.getMainLooper());
    LauncherSaves(Activity activity, Executor worker, Consumer<Boolean> setBusy) {
        this.activity = activity; this.worker = worker; this.setBusy = setBusy;
        root = new File(activity.getFilesDir(), "nfsmw/user");
        backups = new File(activity.getFilesDir(), "save-backups");
    }
    boolean blocked() { return busy || failedRecovery; }
    private void message(String text) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        new AlertDialog.Builder(activity).setTitle(activity.getString(R.string.option_saves))
                .setMessage(text).setPositiveButton(activity.getString(R.string.action_accept), null).show();
    }
    void recover() {
        if (GameActivity.gameRunning) return;
        busy = true; setBusy.accept(true);
        worker.execute(() -> {
            String error = null;
            try { SaveArchive.recover(root); }
            catch (IOException failure) {
                error = activity.getString(R.string.saves_recover_failed, Text.message(failure.getMessage()));
            }
            String report = error;
            main.post(() -> { busy = false; failedRecovery = report != null; setBusy.accept(failedRecovery); if (report != null) message(report); });
        });
    }
    private File latest() {
        File[] files = backups.listFiles(file -> file.isFile() && file.getName().endsWith(".zip"));
        return files == null ? null : Arrays.stream(files).max(Comparator.comparingLong(File::lastModified)).orElse(null);
    }
    void menu() {
        if (blocked()) { message(activity.getString(R.string.saves_wait_recovery)); return; }
        if (GameActivity.gameRunning) { message(activity.getString(R.string.saves_leave_game)); return; }
        File last = latest();
        String info = last == null ? activity.getString(R.string.saves_no_backups)
                : activity.getString(R.string.saves_last_backup, DateFormat.getDateTimeInstance().format(new Date(last.lastModified())));
        new AlertDialog.Builder(activity).setTitle(activity.getString(R.string.option_saves))
            .setItems(new String[] {activity.getString(R.string.saves_export_zip), activity.getString(R.string.saves_backup_create),
                    activity.getString(R.string.action_import_zip), activity.getString(R.string.saves_restore)}, (dialog, which) -> {
                if (which == 0) picker(EXPORT);
                else if (which == 1) run(() -> activity.getString(R.string.saves_backup_created, SaveArchive.backup(root, backups).getName()));
                else if (which == 2) picker(IMPORT);
                else if (last == null) message(info);
                else confirm(() -> run(() -> { SaveArchive.restore(root, new FileInputStream(last), backups); return activity.getString(R.string.saves_restored); }));
            }).setNeutralButton(activity.getString(R.string.action_info),
                    (dialog, which) -> message(info + "\n" + activity.getString(R.string.saves_info_text)))
            .setNegativeButton(activity.getString(R.string.action_close), null).show();
    }
    private void picker(int request) {
        Intent intent = new Intent(request == EXPORT ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip");
        if (request == EXPORT) intent.putExtra(Intent.EXTRA_TITLE, "NFSMW-partidas-" + System.currentTimeMillis() + ".zip");
        try { activity.startActivityForResult(intent, request); }
        catch (Exception error) { message(activity.getString(R.string.saves_doc_failed)); }
    }
    private void confirm(Runnable action) {
        new AlertDialog.Builder(activity).setTitle(activity.getString(R.string.saves_import_title))
            .setMessage(activity.getString(R.string.saves_import_msg))
            .setPositiveButton(activity.getString(R.string.action_import_backup), (dialog, which) -> action.run())
            .setNegativeButton(activity.getString(R.string.action_cancel), null).show();
    }
    boolean result(int request, int result, Intent data) {
        if (request != EXPORT && request != IMPORT) return false;
        if (result != Activity.RESULT_OK || data == null || data.getData() == null) return true;
        Uri uri = data.getData();
        if (request == EXPORT) run(() -> {
            OutputStream out = activity.getContentResolver().openOutputStream(uri, "w");
            if (out == null) throw new IOException(activity.getString(R.string.saves_doc_write));
            int count = SaveArchive.export(root, out);
            return activity.getString(R.string.saves_exported, count);
        });
        else confirm(() -> run(() -> {
            InputStream in = activity.getContentResolver().openInputStream(uri);
            if (in == null) throw new IOException(activity.getString(R.string.saves_doc_read));
            File backup = SaveArchive.restore(root, in, backups);
            return activity.getString(R.string.saves_imported, backup.getName());
        }));
        return true;
    }
    interface Job { String run() throws IOException; }
    private void run(Job job) {
        if (blocked() || GameActivity.gameRunning) { message(activity.getString(R.string.saves_busy)); return; }
        busy = true; setBusy.accept(true);
        worker.execute(() -> {
            String result;
            try { SaveArchive.recover(root); result = job.run(); }
            catch (IOException error) {
                result = activity.getString(R.string.saves_failed, Text.message(error.getMessage()));
            }
            boolean recoveryFailed = false;
            try { SaveArchive.recover(root); }
            catch (IOException error) {
                recoveryFailed = true;
                result += " " + activity.getString(R.string.saves_recovery_pending);
            }
            String report = result;
            boolean blocked = recoveryFailed;
            main.post(() -> { busy = false; failedRecovery = blocked; setBusy.accept(blocked); message(report); });
        });
    }
}
