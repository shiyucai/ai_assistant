package com.example.lifeassistant;

import android.Manifest;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.CalendarContract;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final int PICK_FILE_REQUEST = 1001;
    private static final int CALENDAR_PERMISSION_REQUEST = 1002;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private EditText baseUrlInput;
    private EditText usernameInput;
    private EditText passwordInput;
    private EditText importTextInput;
    private EditText fileDescriptionInput;
    private CheckBox autoApplyCheck;
    private CheckBox writeCalendarCheck;
    private TextView selectedFileView;
    private TextView resultView;

    private Uri selectedFileUri;
    private String token;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences prefs = getSharedPreferences("life-assistant", MODE_PRIVATE);
        token = prefs.getString("token", "");
        buildUi(prefs);
        requestCalendarPermissionIfNeeded();
    }

    private void buildUi(SharedPreferences prefs) {
        ScrollView scrollView = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 28, 28, 28);
        scrollView.addView(root);

        TextView title = title("生活助手");
        root.addView(title);

        baseUrlInput = input("后端地址，例如 http://10.0.2.2");
        baseUrlInput.setText(prefs.getString("baseUrl", "http://10.0.2.2"));
        root.addView(label("后端地址"));
        root.addView(baseUrlInput);

        usernameInput = input("用户名");
        passwordInput = input("密码");
        passwordInput.setInputType(0x00000081);
        root.addView(label("账号"));
        root.addView(usernameInput);
        root.addView(passwordInput);

        LinearLayout authRow = row();
        Button loginBtn = button("登录");
        Button registerBtn = button("注册");
        authRow.addView(loginBtn);
        authRow.addView(registerBtn);
        root.addView(authRow);

        importTextInput = multiInput("输入要分析的文字");
        root.addView(label("文字导入"));
        root.addView(importTextInput);

        autoApplyCheck = new CheckBox(this);
        autoApplyCheck.setText("自动写入后端待办、日程、账单");
        autoApplyCheck.setChecked(true);
        root.addView(autoApplyCheck);

        writeCalendarCheck = new CheckBox(this);
        writeCalendarCheck.setText("把生成的日程写入手机系统日历");
        writeCalendarCheck.setChecked(true);
        root.addView(writeCalendarCheck);

        Button analyzeTextBtn = button("分析文字");
        root.addView(analyzeTextBtn);

        fileDescriptionInput = multiInput("图片请填写其中的文字或关键信息；文档可补充处理要求");
        selectedFileView = text("未选择文件");
        Button pickFileBtn = button("选择文档/图片");
        Button analyzeFileBtn = button("分析文件");
        root.addView(label("文档/图片导入"));
        root.addView(fileDescriptionInput);
        root.addView(selectedFileView);
        root.addView(pickFileBtn);
        root.addView(analyzeFileBtn);

        resultView = text("等待操作");
        root.addView(label("结果"));
        root.addView(resultView);

        loginBtn.setOnClickListener(v -> authenticate(false));
        registerBtn.setOnClickListener(v -> authenticate(true));
        analyzeTextBtn.setOnClickListener(v -> analyzeText());
        pickFileBtn.setOnClickListener(v -> pickFile());
        analyzeFileBtn.setOnClickListener(v -> analyzeFile());

        setContentView(scrollView);
    }

    private TextView title(String value) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(24);
        view.setPadding(0, 0, 0, 18);
        return view;
    }

    private TextView label(String value) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(16);
        view.setPadding(0, 18, 0, 8);
        return view;
    }

    private TextView text(String value) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setPadding(0, 8, 0, 8);
        return view;
    }

    private EditText input(String hint) {
        EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setSingleLine(true);
        return editText;
    }

    private EditText multiInput(String hint) {
        EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setMinLines(4);
        editText.setGravity(48);
        return editText;
    }

    private Button button(String value) {
        Button button = new Button(this);
        button.setText(value);
        return button;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    private void authenticate(boolean register) {
        runAsync(() -> {
            String path = register ? "/api/auth/register" : "/api/auth/login";
            JSONObject body = new JSONObject();
            body.put("username", usernameInput.getText().toString().trim());
            body.put("password", passwordInput.getText().toString());
            if (register) {
                body.put("nickname", usernameInput.getText().toString().trim());
            }
            JSONObject response = requestJson(path, body);
            token = response.getJSONObject("data").getString("token");
            getSharedPreferences("life-assistant", MODE_PRIVATE)
                    .edit()
                    .putString("token", token)
                    .putString("baseUrl", baseUrl())
                    .apply();
            show("登录成功");
        });
    }

    private void analyzeText() {
        runAsync(() -> {
            JSONObject body = new JSONObject();
            body.put("content", importTextInput.getText().toString());
            body.put("sourceName", "android-text");
            body.put("autoApply", autoApplyCheck.isChecked());
            JSONObject response = requestJson("/api/import/analyze-text", body);
            handleAnalysis(response.getJSONObject("data"));
        });
    }

    private void pickFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, PICK_FILE_REQUEST);
    }

    private void analyzeFile() {
        if (selectedFileUri == null) {
            show("请先选择文件");
            return;
        }
        runAsync(() -> {
            JSONObject response = requestMultipart(
                    "/api/import/analyze-file",
                    selectedFileUri,
                    fileDescriptionInput.getText().toString(),
                    autoApplyCheck.isChecked()
            );
            handleAnalysis(response.getJSONObject("data"));
        });
    }

    private JSONObject requestJson(String path, JSONObject body) throws Exception {
        HttpURLConnection connection = openConnection(path);
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        if (token != null && !token.isEmpty()) {
            connection.setRequestProperty("Authorization", "Bearer " + token);
        }
        connection.setDoOutput(true);
        try (OutputStream os = connection.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }
        return parseResponse(connection);
    }

    private JSONObject requestMultipart(String path, Uri fileUri, String description, boolean autoApply) throws Exception {
        String boundary = "----LifeAssistant" + System.currentTimeMillis();
        HttpURLConnection connection = openConnection(path + "?autoApply=" + autoApply);
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
        if (token != null && !token.isEmpty()) {
            connection.setRequestProperty("Authorization", "Bearer " + token);
        }
        connection.setDoOutput(true);

        try (OutputStream os = connection.getOutputStream()) {
            writeFormField(os, boundary, "description", description);
            writeFileField(os, boundary, "file", fileUri);
            os.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        }
        return parseResponse(connection);
    }

    private HttpURLConnection openConnection(String path) throws Exception {
        URL url = new URL(baseUrl() + path);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setConnectTimeout(20000);
        connection.setReadTimeout(120000);
        return connection;
    }

    private JSONObject parseResponse(HttpURLConnection connection) throws Exception {
        InputStream stream = connection.getResponseCode() >= 400 ? connection.getErrorStream() : connection.getInputStream();
        String text = readAll(stream);
        JSONObject response = new JSONObject(text);
        if (response.optInt("code", -1) != 0) {
            throw new IllegalStateException(response.optString("message", "请求失败"));
        }
        return response;
    }

    private void writeFormField(OutputStream os, String boundary, String name, String value) throws Exception {
        os.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        os.write(("Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        os.write((value == null ? "" : value).getBytes(StandardCharsets.UTF_8));
        os.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    private void writeFileField(OutputStream os, String boundary, String name, Uri uri) throws Exception {
        String fileName = fileName(uri);
        String mimeType = getContentResolver().getType(uri);
        if (mimeType == null) {
            mimeType = "application/octet-stream";
        }
        os.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        os.write(("Content-Disposition: form-data; name=\"" + name + "\"; filename=\"" + fileName + "\"\r\n").getBytes(StandardCharsets.UTF_8));
        os.write(("Content-Type: " + mimeType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            byte[] buffer = new byte[8192];
            int read;
            while (in != null && (read = in.read(buffer)) != -1) {
                os.write(buffer, 0, read);
            }
        }
        os.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    private void handleAnalysis(JSONObject data) throws Exception {
        StringBuilder builder = new StringBuilder();
        builder.append("模型：").append(data.optString("modelName")).append('\n');
        builder.append("摘要：").append(data.optString("summary")).append('\n');
        builder.append("待办：").append(data.optJSONArray("createdTodos") == null ? 0 : data.optJSONArray("createdTodos").length()).append(" 个\n");
        builder.append("日程：").append(data.optJSONArray("createdCalendars") == null ? 0 : data.optJSONArray("createdCalendars").length()).append(" 个\n");
        builder.append("账单：").append(data.optJSONArray("createdBills") == null ? 0 : data.optJSONArray("createdBills").length()).append(" 个\n");

        JSONArray calendars = data.optJSONArray("createdCalendars");
        if (writeCalendarCheck.isChecked() && calendars != null) {
            int count = writeCalendars(calendars);
            builder.append("已写入手机日历：").append(count).append(" 个\n");
        }
        show(builder.toString());
    }

    private int writeCalendars(JSONArray calendars) throws Exception {
        if (checkSelfPermission(Manifest.permission.WRITE_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            requestCalendarPermissionIfNeeded();
            return 0;
        }
        long calendarId = findCalendarId();
        if (calendarId <= 0) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < calendars.length(); i++) {
            JSONObject event = calendars.getJSONObject(i);
            ContentValues values = new ContentValues();
            values.put(CalendarContract.Events.CALENDAR_ID, calendarId);
            values.put(CalendarContract.Events.TITLE, event.optString("title", "生活助手日程"));
            values.put(CalendarContract.Events.DESCRIPTION, event.optString("description", ""));
            values.put(CalendarContract.Events.EVENT_LOCATION, event.optString("location", ""));
            values.put(CalendarContract.Events.DTSTART, toMillis(event.getString("startTime")));
            values.put(CalendarContract.Events.DTEND, toMillis(event.getString("endTime")));
            values.put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().getID());
            Uri uri = getContentResolver().insert(CalendarContract.Events.CONTENT_URI, values);
            if (uri != null) {
                ContentUris.parseId(uri);
                count++;
            }
        }
        return count;
    }

    private long findCalendarId() {
        if (checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            return -1;
        }
        Cursor cursor = getContentResolver().query(
                CalendarContract.Calendars.CONTENT_URI,
                new String[]{CalendarContract.Calendars._ID},
                CalendarContract.Calendars.VISIBLE + " = 1",
                null,
                null
        );
        if (cursor == null) {
            return -1;
        }
        try {
            if (cursor.moveToFirst()) {
                return cursor.getLong(0);
            }
            return -1;
        } finally {
            cursor.close();
        }
    }

    private long toMillis(String isoDateTime) {
        return LocalDateTime.parse(isoDateTime)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();
    }

    private String baseUrl() {
        String value = baseUrlInput.getText().toString().trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private String fileName(Uri uri) {
        ContentResolver resolver = getContentResolver();
        Cursor cursor = resolver.query(uri, null, null, null, null);
        if (cursor != null) {
            try {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0 && cursor.moveToFirst()) {
                    return cursor.getString(index);
                }
            } finally {
                cursor.close();
            }
        }
        return "upload.bin";
    }

    private String readAll(InputStream inputStream) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = inputStream.read(buffer)) != -1) {
            output.write(buffer, 0, read);
        }
        return output.toString(StandardCharsets.UTF_8.name());
    }

    private void requestCalendarPermissionIfNeeded() {
        if (checkSelfPermission(Manifest.permission.WRITE_CALENDAR) != PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.READ_CALENDAR,
                    Manifest.permission.WRITE_CALENDAR
            }, CALENDAR_PERMISSION_REQUEST);
        }
    }

    private void runAsync(Task task) {
        show("处理中...");
        executor.submit(() -> {
            try {
                task.run();
            } catch (Exception ex) {
                show("失败：" + ex.getMessage());
            }
        });
    }

    private void show(String message) {
        mainHandler.post(() -> resultView.setText(message));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FILE_REQUEST && resultCode == RESULT_OK && data != null) {
            selectedFileUri = data.getData();
            if (selectedFileUri != null) {
                int flags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
                if (flags != 0) {
                    getContentResolver().takePersistableUriPermission(selectedFileUri, flags);
                }
                selectedFileView.setText("已选择：" + fileName(selectedFileUri));
            }
        }
    }

    private interface Task {
        void run() throws Exception;
    }
}
