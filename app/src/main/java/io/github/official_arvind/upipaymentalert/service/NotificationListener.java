package io.github.official_arvind.upipaymentalert.service;
import io.github.official_arvind.upipaymentalert.db.AppDatabase;
import io.github.official_arvind.upipaymentalert.db.Transaction;

import android.app.Notification;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import io.github.official_arvind.upipaymentalert.smsparser.SmsParser;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NotificationListener extends NotificationListenerService {

    private final SmsParser smsParser = new SmsParser();
    private static final Object DEDUP_LOCK = new Object();

    private static final String[] RECOGNIZED_UPI_PACKAGES = new String[]{
            "com.phonepe.app", "com.phonepe.app.business",
            "net.one97.paytm", "net.one97.paytm.merchant",
            "com.google.android.apps.nbu.paisa.user", "com.google.android.apps.nbu.paisa.merchant",
            "in.org.npci.upiapp", "com.bharatpe.app",
            "com.sbi.upi", "com.sbi.upi.intent", "com.sbi.lotusintouch",
            "com.csam.icici.bank.imobile", "com.axis.mobile", "com.bob.fe",
            "com.msf.kbank.mobile", "com.lcode.ucomobilebanking",
            "com.idfcfirstbank.optimus", "com.rblbank.mobank", "com.indusind.indie",
            "in.amazon.mShop.android.shopping", "com.dreamplug.androidapp", "com.cred.android",
            "com.canarabank.mobility", "com.infrasoft.uboi", "com.cub.cuphyper", "com.fampay.in",
            "com.snapwork.hdfc", "com.hdfcbank.payzapp", "com.google.android.gm"
    };

    private boolean isUpiApplication(String packageName) {
        if (packageName == null) return false;
        for (String pkg : RECOGNIZED_UPI_PACKAGES) {
            if (packageName.contains(pkg)) {
                return true;
            }
        }
        try {
            Intent upiIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay"));
            List<ResolveInfo> apps = getPackageManager().queryIntentActivities(upiIntent, 0);
            for (ResolveInfo info : apps) {
                if (info.activityInfo != null && packageName.equals(info.activityInfo.packageName)) {
                    return true;
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    private String getAppName(String packageName) {
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo info = pm.getApplicationInfo(packageName, 0);
            return pm.getApplicationLabel(info).toString();
        } catch (Exception e) {
            return packageName;
        }
    }

    private String extractSenderFallback(String messageBody) {
        try {
            Pattern p = Pattern.compile("(?i)(?:from|to|by)\\s+([A-Za-z0-9 .@_-]+?)(?:\\s+in\\s+your|\\s+on\\s+|\\s+via\\s+|\\s+to\\s+your|\\.|$)");
            Matcher m = p.matcher(messageBody);
            if (m.find() && m.group(1) != null) {
                return m.group(1).trim();
            }
        } catch (Exception ignored) {}
        return "";
    }

    private String extractUtrId(String messageBody) {
        try {
            Pattern p = Pattern.compile("(?i)(?:utr|ref(?:\\s*no\\.?)?|upi\\s*ref)[:\\s#-]*([0-9]{10,16})");
            Matcher m = p.matcher(messageBody);
            if (m.find() && m.group(1) != null) {
                return m.group(1).trim();
            }
        } catch (Exception ignored) {}
        return "";
    }

    private boolean isDuplicateTransaction(SharedPreferences prefs, String amountStr, String type) {
        synchronized (DEDUP_LOCK) {
            double currentAmount;
            try {
                currentAmount = Double.parseDouble(amountStr);
            } catch (Exception e) {
                return false;
            }
            if (currentAmount <= 0) return false;

            long now = System.currentTimeMillis();
            long lastTime = prefs.getLong("last_dedup_time", 0L);
            String lastType = prefs.getString("last_dedup_type", "");
            float lastAmount = prefs.getFloat("last_dedup_amount", -1f);

            if (type.equals(lastType)
                    && Math.abs(lastAmount - (float) currentAmount) < 0.01f
                    && (now - lastTime) < 15000L) {
                return true;
            }

            prefs.edit()
                    .putLong("last_dedup_time", now)
                    .putString("last_dedup_type", type)
                    .putFloat("last_dedup_amount", (float) currentAmount)
                    .commit();
            return false;
        }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) return;
        String packageName = sbn.getPackageName();
        if (packageName == null || !isUpiApplication(packageName)) {
            return;
        }

        Notification notification = sbn.getNotification();
        if (notification == null) return;

        Bundle extras = notification.extras;
        if (extras == null) return;

        CharSequence titleSeq = extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence textSeq = extras.getCharSequence(Notification.EXTRA_TEXT);
        String title = titleSeq != null ? titleSeq.toString() : "";
        String text = textSeq != null ? textSeq.toString() : "";

        String messageBody = (title + " " + text).trim();
        if (messageBody.isEmpty()) return;

        boolean isCredit = smsParser.isCreditTransaction(messageBody);
        boolean isDebit = smsParser.isDebitTransaction(messageBody);
        if (!isCredit && !isDebit) {
            return;
        }

        SharedPreferences prefs = getApplicationContext().getSharedPreferences("upi_prefs", Context.MODE_PRIVATE);
        String amountStr = smsParser.extractAmount(messageBody);
        double parsedAmount;
        try {
            parsedAmount = Double.parseDouble(amountStr);
        } catch (Exception e) {
            return;
        }
        if (parsedAmount <= 0) return;

        // Skip duplicate notification arriving within 15 seconds for the same amount
        if (isDuplicateTransaction(prefs, amountStr, isCredit ? "CREDIT" : "DEBIT")) {
            return;
        }

        // Extract sender, app name, and UTR
        String senderName = smsParser.getSenderName(messageBody);
        if (senderName == null || senderName.trim().isEmpty()) {
            senderName = extractSenderFallback(messageBody);
        }
        String appName = getAppName(packageName);
        String utrId = extractUtrId(messageBody);

        // Save directly to the new UI Room Database
        Transaction tx = new Transaction();
        tx.amount = parsedAmount;
        tx.type = isCredit ? "CREDIT" : "DEBIT";
        tx.senderOrPayee = !senderName.isEmpty() ? senderName : (isCredit ? "Received" : "UPI");
        tx.sourceApp = appName;
        tx.packageName = packageName;
        tx.accountName = "Main Account";
        tx.utrId = utrId;
        tx.rawMessage = messageBody;
        tx.status = "CONFIRMED";
        tx.timestamp = System.currentTimeMillis();

        AppDatabase.dbExecutor.execute(() -> {
            try {
                AppDatabase.getInstance(getApplicationContext()).transactionDao().insert(tx);
                Intent intent = new Intent("io.github.official_arvind.upipaymentalert.PAYMENT_RECEIVED");
                intent.setPackage(getApplicationContext().getPackageName());
                getApplicationContext().sendBroadcast(intent);
            } catch (Exception ignored) {}
        });

        // Multi-number SMS Forwarding Logic
        Set<String> forwardNumbers = prefs.getStringSet("forward_numbers", new HashSet<>());
        if (forwardNumbers != null && !forwardNumbers.isEmpty()) {
            String typeFilter = prefs.getString("forward_type", "Credited");
            boolean shouldForward = ("Credited".equals(typeFilter) && isCredit)
                    || ("Debited".equals(typeFilter) && isDebit)
                    || "Both".equals(typeFilter);

            if (shouldForward) {
                try {
                    android.telephony.SmsManager smsManager;
                    if (android.os.Build.VERSION.SDK_INT >= 31) {
                        smsManager = getApplicationContext().getSystemService(android.telephony.SmsManager.class);
                    } else {
                        smsManager = android.telephony.SmsManager.getDefault();
                    }

                    String cleanMsg = ("FWD: " + messageBody)
                            .replace("₹", "Rs.")
                            .replace("’", "'")
                            .replace("‘", "'");

                    ArrayList<String> parts = smsManager.divideMessage(cleanMsg);
                    for (String number : forwardNumbers) {
                        if (number != null && !number.trim().isEmpty()) {
                            smsManager.sendMultipartTextMessage(number.trim(), null, parts, null, null);
                        }
                    }
                } catch (Exception ignored) {}
            }
        }

        // Only announce credit transactions, and respect Master Mute
        if (!isCredit || prefs.getBoolean("master_mute", false)) {
            return;
        }

        String lang = prefs.getString("language", "English");
        boolean announceSender = prefs.getBoolean("announce_sender", true);
        String textToRead = smsParser.getAmountFromMessageBody(getApplicationContext(), messageBody, lang, announceSender, senderName);

        prefs.edit().putString("last_sms", "App: " + appName + "\n\nBody: " + messageBody).apply();

        // Speak via the foreground TTS service
        try {
            Intent svc = new Intent(getApplicationContext(), ForegroundTtsService.class);
            svc.setAction(ForegroundTtsService.ACTION_SPEAK);
            svc.putExtra(ForegroundTtsService.EXTRA_TEXT, textToRead);
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                try {
                    getApplicationContext().startForegroundService(svc);
                } catch (android.app.ForegroundServiceStartNotAllowedException e) {
                    try { getApplicationContext().startService(svc); } catch (Exception ignored) {}
                }
            } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                getApplicationContext().startForegroundService(svc);
            } else {
                getApplicationContext().startService(svc);
            }
        } catch (Exception ignored) {}
    }
}