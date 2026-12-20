package com.example.liraassistant;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQUEST_AUDIO = 41;
    private LinearLayout messages;
    private EditText input;
    private ScrollView scroll;
    private SpeechRecognizer recognizer;
    private TextToSpeech tts;
    private boolean ttsReady = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF101820);
        getWindow().setNavigationBarColor(0xFF101820);
        buildUi();
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("ru", "RU"));
                ttsReady = true;
            }
        });
        addMessage("Лира", "Я обновилась. Могу открывать приложения и системные разделы телефона. Напиши «помощь», чтобы увидеть команды.");
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18, 18, 18, 14);
        root.setBackgroundColor(0xFF101820);
        TextView title = new TextView(this);
        title.setText("ЛИРА");
        title.setTextColor(0xFFEAF2F5);
        title.setTextSize(25);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 10, 0, 4);
        root.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText("МОБИЛЬНЫЙ ПОМОЩНИК · NOVA 12i");
        subtitle.setTextColor(0xFF91A4AE);
        subtitle.setTextSize(11);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 0, 0, 16);
        root.addView(subtitle);
        scroll = new ScrollView(this);
        messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(messages);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Напиши команду...");
        input.setHintTextColor(0xFF82949D);
        input.setTextColor(0xFFFFFFFF);
        input.setPadding(14, 10, 14, 10);
        input.setBackgroundColor(0xFF24323B);
        root.addView(input, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button mic = button("ГОВОРИТЬ");
        Button send = button("ОТПРАВИТЬ");
        actions.addView(mic, new LinearLayout.LayoutParams(0, 52, 1));
        actions.addView(send, new LinearLayout.LayoutParams(0, 52, 1));
        root.addView(actions);
        mic.setOnClickListener(v -> startListening());
        send.setOnClickListener(v -> submitText());
        setContentView(root);
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(0xFFFFFFFF);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF276477));
        return b;
    }

    private void addMessage(String who, String text) {
        TextView bubble = new TextView(this);
        bubble.setText(who + "\n" + text);
        bubble.setTextColor(0xFFEAF2F5);
        bubble.setTextSize(15);
        bubble.setPadding(14, 12, 14, 12);
        bubble.setBackgroundColor(who.equals("Ты") ? 0xFF263B49 : 0xFF1D3038);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 6, 0, 6);
        messages.addView(bubble, lp);
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void submitText() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        input.setText("");
        addMessage("Ты", text);
        handleCommand(text);
    }

    private void startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            reply("На телефоне не найден сервис распознавания речи. Можно вводить команды текстом.");
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_AUDIO);
            return;
        }
        if (recognizer != null) recognizer.destroy();
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new android.speech.RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) { }
            @Override public void onBeginningOfSpeech() { }
            @Override public void onRmsChanged(float rmsdB) { }
            @Override public void onBufferReceived(byte[] buffer) { }
            @Override public void onEndOfSpeech() { }
            @Override public void onError(int error) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Не удалось распознать речь. Попробуй ещё раз.", Toast.LENGTH_SHORT).show());
            }
            @Override public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    input.setText(matches.get(0));
                    submitText();
                }
            }
            @Override public void onPartialResults(Bundle partialResults) { }
            @Override public void onEvent(int eventType, Bundle params) { }
        });
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Скажи команду");
        recognizer.startListening(intent);
    }

    private boolean hasAny(String text, String... words) {
        for (String word : words) if (text.contains(word)) return true;
        return false;
    }

    private void openSystem(String action, String message) {
        try {
            startActivity(new Intent(action));
            reply(message);
        } catch (Exception e) {
            reply("Этот раздел настроек недоступен на данной версии Android.");
        }
    }

    private void openApp(String packageName, String fallbackUrl, String label) {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
            if (launch != null) {
                startActivity(launch);
                reply("Открываю " + label + ".");
            } else {
                openWeb(fallbackUrl);
                reply(label + " не найдено как установленное приложение. Открываю страницу в браузере.");
            }
        } catch (Exception e) {
            reply("Не получилось открыть " + label + ".");
        }
    }

    private void launchIntent(Intent intent, String error) {
        if (intent.resolveActivity(getPackageManager()) != null) startActivity(intent);
        else reply(error);
    }

    private void openWeb(String url) {
        launchIntent(new Intent(Intent.ACTION_VIEW, Uri.parse(url)), "Не удалось открыть ссылку.");
    }

    private void handleCommand(String raw) {
        String s = raw.toLowerCase(Locale.ROOT).replace("ё", "е").trim();
        if (hasAny(s, "помощь", "что умеешь", "какие команды")) {
            reply("Команды: открой настройки, Bluetooth, Wi-Fi, камеру, галерею, Telegram, YouTube, браузер. Также могу открыть приложение телефона для ручного набора номера. Примеры: «открой Telegram», «покажи фото», «позвони».");
        } else if (hasAny(s, "bluetooth", "блютуз")) {
            openSystem(Settings.ACTION_BLUETOOTH_SETTINGS, "Открываю настройки Bluetooth. Переключатель включается там вручную.");
        } else if (hasAny(s, "wi-fi", "вайфай", "вай фай", "интернет настройки")) {
            openSystem(Settings.ACTION_WIFI_SETTINGS, "Открываю настройки Wi-Fi.");
        } else if (hasAny(s, "настройк")) {
            openSystem(Settings.ACTION_SETTINGS, "Открываю настройки телефона.");
        } else if (hasAny(s, "камер")) {
            launchIntent(new Intent(MediaStore.ACTION_IMAGE_CAPTURE), "Не удалось открыть камеру.");
            reply("Запускаю камеру.");
        } else if (hasAny(s, "галере", "фото", "снимк")) {
            Intent gallery = new Intent(Intent.ACTION_GET_CONTENT);
            gallery.setType("image/*");
            launchIntent(gallery, "Не удалось открыть выбор фотографий.");
        } else if (hasAny(s, "telegram", "телеграм", "телегу")) {
            openApp("org.telegram.messenger", "https://t.me", "Telegram");
        } else if (hasAny(s, "youtube", "ютуб")) {
            openApp("com.google.android.youtube", "https://www.youtube.com", "YouTube");
        } else if (hasAny(s, "chrome", "браузер", "интернет")) {
            openApp("com.android.chrome", "https://www.google.com", "браузер");
        } else if (hasAny(s, "позвони", "набери", "телефон", "звонок")) {
            launchIntent(new Intent(Intent.ACTION_DIAL), "Не удалось открыть приложение телефона.");
            reply("Открываю номеронабиратель. Номер и сам звонок подтвердишь на телефоне.");
        } else if (hasAny(s, "привет")) {
            reply("Привет. Я уже умею выполнять несколько действий на телефоне. Следующий крупный этап — подключение полноценного ИИ.");
        } else {
            reply("Эту команду я пока не понимаю. Напиши «помощь», чтобы увидеть список доступных действий.");
        }
    }

    private void reply(String text) {
        addMessage("Лира", text);
        if (ttsReady) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "lira-reply");
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_AUDIO && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) startListening();
        else if (requestCode == REQUEST_AUDIO) Toast.makeText(this, "Для голосового ввода нужен доступ к микрофону.", Toast.LENGTH_LONG).show();
    }

    @Override protected void onDestroy() {
        if (recognizer != null) recognizer.destroy();
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}