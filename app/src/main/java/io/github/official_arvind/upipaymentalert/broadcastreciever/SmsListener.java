package io.github.official_arvind.upipaymentalert.broadcastreciever;
import io.github.official_arvind.upipaymentalert.db.AppDatabase;
import io.github.official_arvind.upipaymentalert.db.Transaction;
import io.github.official_arvind.upipaymentalert.service.ForegroundTtsService;
import io.github.official_arvind.upipaymentalert.service.NotificationListener;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.provider.Telephony;
import android.telephony.SmsManager;
import android.telephony.SmsMessage;

import io.github.official_arvind.upipaymentalert.smsparser.SmsParser;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SmsListener extends BroadcastReceiver {

    private final SmsParser smsParser = new SmsParser();
    private static final Object DEDUP_LOCK = new Object();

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
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) {
            return;
        }

        SmsMessage[] messages = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (messages == null || messages.length == 0) return;

        StringBuilder fullBody = new StringBuilder();
        String originatingAddress = "";
        for (SmsMessage msg : messages) {
            if (msg != null) {
                if (originatingAddress.isEmpty() && msg.getOriginatingAddress() != null) {
                    originatingAddress = msg.getOriginatingAddress();
                }
                if (msg.getMessageBody() != null) {
                    fullBody.append(msg.getMessageBody());
                }
            }
        }

        String messageBody = fullBody.toString().trim();
        if (messageBody.isEmpty()) return;

        boolean isCredit = smsParser.isCreditTransaction(messageBody);
        boolean isDebit = smsParser.isDebitTransaction(messageBody);
        if (!isCredit && !isDebit) {
            return;
        }

        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences("upi_prefs", Context.MODE_PRIVATE);
        String amountStr = smsParser.extractAmount(messageBody);
        double parsedAmount;
        try {
            parsedAmount = Double.parseDouble(amountStr);
        } catch (Exception e) {
            return;
        }
        if (parsedAmount <= 0) return;

        // Skip if NotificationListener already processed this same payment within 15 seconds
        if (isDuplicateTransaction(prefs, amountStr, isCredit ? "CREDIT" : "DEBIT")) {
            return;
        }

        String senderName = smsParser.getSenderName(messageBody);
        if (senderName == null || senderName.trim().isEmpty()) {
            senderName = extractSenderFallback(messageBody);
        }
        String utrId = extractUtrId(messageBody);
        String bankLabel = !originatingAddress.isEmpty() ? originatingAddress : "Bank SMS";

        // Save to the new UI Room Database
        Transaction tx = new Transaction();
        tx.amount = parsedAmount;
        tx.type = isCredit ? "CREDIT" : "DEBIT";
        tx.senderOrPayee = !senderName.isEmpty() ? senderName : (isCredit ? "Received" : "UPI");
        tx.sourceApp = "Bank SMS";
        tx.packageName = bankLabel;
        tx.accountName = "Main Account";
        tx.utrId = utrId;
        tx.rawMessage = messageBody;
        tx.status = "CONFIRMED";
        tx.timestamp = System.currentTimeMillis();

        AppDatabase.dbExecutor.execute(() -> {
            try {
                AppDatabase.getInstance(context.getApplicationContext()).transactionDao().insert(tx);
                Intent broadcast = new Intent("io.github.official_arvind.upipaymentalert.PAYMENT_RECEIVED");
                broadcast.setPackage(context.getPackageName());
                context.getApplicationContext().sendBroadcast(broadcast);
            } catch (Exception ignored) {}
        });

        // Multi-number SMS Forwarding
        Set<String> forwardNumbers = prefs.getStringSet("forward_numbers", new HashSet<>());
        if (forwardNumbers != null && !forwardNumbers.isEmpty()) {
            String typeFilter = prefs.getString("forward_type", "Credited");
            boolean shouldForward = ("Credited".equals(typeFilter) && isCredit)
                    || ("Debited".equals(typeFilter) && isDebit)
                    || "Both".equals(typeFilter);

            if (shouldForward) {
                try {
                    SmsManager smsManager = (Build.VERSION.SDK_INT >= 31)
                            ? context.getApplicationContext().getSystemService(SmsManager.class)
                            : SmsManager.getDefault();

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
        String textToRead = smsParser.getAmountFromMessageBody(context.getApplicationContext(), messageBody, lang, announceSender, senderName);

        prefs.edit().putString("last_sms", "SMS: " + bankLabel + "\n\nBody: " + messageBody).apply();

        // Speak via the foreground TTS service
        try {
            Intent svc = new Intent(context.getApplicationContext(), ForegroundTtsService.class);
            svc.setAction(ForegroundTtsService.ACTION_SPEAK);
            svc.putExtra(ForegroundTtsService.EXTRA_TEXT, textToRead);
            if (Build.VERSION.SDK_INT >= 31) {
                try {
                    context.getApplicationContext().startForegroundService(svc);
                } catch (android.app.ForegroundServiceStartNotAllowedException e) {
                    try { context.getApplicationContext().startService(svc); } catch (Exception ignored) {}
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.getApplicationContext().startForegroundService(svc);
            } else {
                context.getApplicationContext().startService(svc);
            }
        } catch (Exception ignored) {}
    }
}