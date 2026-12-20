package com.example.liraassistant;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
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
        addMessage("Лира", "Я пока работаю в базовом режиме. Могу открыть настройки, камеру, браузер или YouTube. Подключение ИИ добавим отдельным защищённым этапом.");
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
            reply("На телефоне не найден сервис распознавания речи. Можно пока вводить команды текстом.");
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
            @Override public void onError(int error) { runOnUiThread(() -> Toast.makeText(MainActivity.this, "Не удалось распознать речь. Попробуй ещё раз.", Toast.LENGTH_SHORT).show()); }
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

    private void handleCommand(String raw) {
        String s = raw.toLowerCase(Locale.ROOT);
        try {
            if (s.contains("настройк")) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
                reply("Открываю настройки телефона.");
            } else if (s.contains("камер")) {
                Intent camera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                if (camera.resolveActivity(getPackageManager()) != null) startActivity(camera);
                else reply("Камера не найдена.");
            } else if (s.contains("браузер") || s.contains("интернет")) {
                openWeb("https://www.google.com");
                reply("Открываю браузер.");
            } else if (s.contains("ютуб") || s.contains("youtube")) {
                openWeb("https://www.youtube.com");
                reply("Открываю YouTube.");
            } else if (s.contains("привет")) {
                reply("Привет. Пока я умею выполнять несколько локальных команд. Следующий этап — подключение ИИ.");
            } else if (s.contains("помощь") || s.contains("что умеешь")) {
                reply("Скажи: открой настройки, открой камеру, открой браузер или открой YouTube.");
            } else {
                reply("Пока не знаю эту команду. Напиши «помощь», чтобы увидеть доступные действия.");
            }
        } catch (Exception e) {
            reply("Не получилось выполнить команду. Возможно, на телефоне нет подходящего приложения.");
        }
    }

    private void openWeb(String url) {
        startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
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
