package com.example.aiflower;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.aiflower.network.DeepSeekService;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EnvironmentCheckActivity extends AppCompatActivity implements SensorEventListener {

    private static final String TAG = "EnvironmentCheck";
    private static final int REQ_LOCATION = 100;

    private TextView tvLoadingStatus, tvLight, tvTemperature, tvHumidity, tvRecommendation;
    private View layoutLoading, layoutResult;
    private ProgressBar progressBar;

    private SensorManager sensorManager;
    private Sensor lightSensor;
    private LocationManager locationManager;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final DeepSeekService deepSeek = new DeepSeekService();

    private float lightLux = -1;
    private float temperatureC = Float.MIN_VALUE;
    private float humidityPct = -1;
    private boolean lightReady, weatherReady;
    private volatile boolean destroyed = false;
    private LocationListener pendingLocationListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_environment_check);
        UIUtils.setupStatusBar(this, findViewById(R.id.layout_top_bar));

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        tvLoadingStatus = findViewById(R.id.tv_loading_status);
        tvLight = findViewById(R.id.tv_light);
        tvTemperature = findViewById(R.id.tv_temperature);
        tvHumidity = findViewById(R.id.tv_humidity);
        tvRecommendation = findViewById(R.id.tv_recommendation);
        layoutLoading = findViewById(R.id.layout_loading);
        layoutResult = findViewById(R.id.layout_result);

        findViewById(R.id.btn_retry).setOnClickListener(v -> startDetection());

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        startDetection();
    }

    private void startDetection() {
        layoutLoading.setVisibility(View.VISIBLE);
        layoutResult.setVisibility(View.GONE);
        lightReady = false;
        weatherReady = false;
        lightLux = -1;
        temperatureC = Float.MIN_VALUE;
        humidityPct = -1;

        tvLoadingStatus.setText("正在检测环境...");

        // 光线传感器
        if (lightSensor != null) {
            sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_UI);
            tvLoadingStatus.setText("正在读取光照数据...");
        } else {
            lightLux = -1;
            lightReady = true;
        }

        // GPS + 天气
        requestLocationAndWeather();
    }

    private void requestLocationAndWeather() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            return;
        }
        fetchWeatherFromLocation();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_LOCATION) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
                fetchWeatherFromLocation();
            } else {
                weatherReady = true;
                mainHandler.post(() -> { if (!destroyed) checkAndRecomment(); });
            }
        }
    }

    private void fetchWeatherFromLocation() {
        tvLoadingStatus.setText("正在获取位置与天气...");

        try {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED
                    && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {
                weatherReady = true;
                mainHandler.post(() -> { if (!destroyed) checkAndRecomment(); });
                return;
            }

            Location location = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (location == null) {
                location = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }

            if (location != null) {
                double lat = location.getLatitude();
                double lon = location.getLongitude();
                fetchWeatherData(lat, lon);
            } else {
                LocationListener listener = new LocationListener() {
                    @Override
                    public void onLocationChanged(Location loc) {
                        locationManager.removeUpdates(this);
                        pendingLocationListener = null;
                        fetchWeatherData(loc.getLatitude(), loc.getLongitude());
                    }

                    @Override
                    public void onProviderDisabled(String p) {
                        locationManager.removeUpdates(this);
                        pendingLocationListener = null;
                        weatherReady = true;
                        mainHandler.post(() -> {
                            if (destroyed) return;
                            checkAndRecomment();
                        });
                    }
                };
                pendingLocationListener = listener;
                if (android.os.Build.VERSION.SDK_INT >= 30) {
                    locationManager.getCurrentLocation(LocationManager.NETWORK_PROVIDER,
                            null, ContextCompat.getMainExecutor(this), loc -> {
                                if (destroyed) return;
                                locationManager.removeUpdates(listener);
                                pendingLocationListener = null;
                                fetchWeatherData(loc.getLatitude(), loc.getLongitude());
                            });
                } else {
                    requestSingleLocation(listener);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "定位失败", e);
            weatherReady = true;
            mainHandler.post(() -> { if (!destroyed) checkAndRecomment(); });
        }
    }

    @SuppressWarnings("deprecation")
    private void requestSingleLocation(LocationListener listener) {
        locationManager.requestSingleUpdate(LocationManager.NETWORK_PROVIDER, listener, null);
    }

    private void fetchWeatherData(double lat, double lon) {
        executor.execute(() -> {
            try {
                String url = String.format(Locale.US,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,relative_humidity_2m",
                        lat, lon);
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                conn.disconnect();

                JSONObject json = new JSONObject(sb.toString());
                JSONObject current = json.getJSONObject("current");
                temperatureC = (float) current.getDouble("temperature_2m");
                humidityPct = (float) current.getDouble("relative_humidity_2m");
            } catch (Exception e) {
                Log.e(TAG, "天气API失败", e);
            }
            weatherReady = true;
            mainHandler.post(() -> {
                if (destroyed) return;
                checkAndRecomment();
            });
        });
    }

    // ── 光线传感器 ──

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_LIGHT) {
            lightLux = event.values[0];
            lightReady = true;
            sensorManager.unregisterListener(this);
            mainHandler.post(() -> { if (!destroyed) checkAndRecomment(); });
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    // ── 数据就绪后调用AI ──

    private void checkAndRecomment() {
        if (!lightReady || !weatherReady) return;

        layoutLoading.setVisibility(View.GONE);
        layoutResult.setVisibility(View.VISIBLE);

        tvLight.setText(lightLux >= 0 ? String.format(Locale.getDefault(), "%.0f", lightLux) : "--");
        tvTemperature.setText(temperatureC != Float.MIN_VALUE
                ? String.format(Locale.getDefault(), "%.1f", temperatureC) : "--");
        tvHumidity.setText(humidityPct >= 0
                ? String.format(Locale.getDefault(), "%.0f", humidityPct) : "--");

        tvRecommendation.setText("AI正在分析推荐...");

        executor.execute(() -> {
            try {
                String prompt = buildPrompt();
                String result = deepSeek.generateEnvironmentRecommendation(prompt);
                mainHandler.post(() -> { if (!destroyed) tvRecommendation.setText(result); });
            } catch (Exception e) {
                Log.e(TAG, "AI推荐失败", e);
                mainHandler.post(() -> { if (!destroyed) tvRecommendation.setText("AI推荐暂时无法生成，请检查网络后重试"); });
            }
        });
    }

    private String buildPrompt() {
        StringBuilder sb = new StringBuilder("请根据以下环境条件，推荐3-5种适合养护的花卉：\n\n");
        sb.append("环境数据：\n");
        if (lightLux >= 0) {
            String level;
            if (lightLux < 500) level = "弱光/阴暗";
            else if (lightLux < 2000) level = "散射光/半阴";
            else if (lightLux < 10000) level = "明亮散射光";
            else level = "强光/直射阳光";
            sb.append("- 光照：").append(String.format("%.0f", lightLux)).append(" lux（").append(level).append("）\n");
        }
        if (temperatureC != Float.MIN_VALUE) {
            sb.append("- 温度：").append(String.format("%.1f", temperatureC)).append("℃\n");
        }
        if (humidityPct >= 0) {
            sb.append("- 空气湿度：").append(String.format("%.0f", humidityPct)).append("%\n");
        }
        sb.append("\n请列出每种花卉的名称和推荐理由（结合具体环境数据说明），用简洁中文回答。");
        return sb.toString();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        destroyed = true;
        if (pendingLocationListener != null) {
            locationManager.removeUpdates(pendingLocationListener);
            pendingLocationListener = null;
        }
        sensorManager.unregisterListener(this);
        executor.shutdown();
    }
}
