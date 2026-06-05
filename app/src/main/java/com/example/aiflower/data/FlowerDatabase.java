package com.example.aiflower.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.aiflower.model.FlowerData;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;

public class FlowerDatabase extends SQLiteOpenHelper {

    private static final String DB_NAME = "flower_garden.db";
    private static final int DB_VERSION = 3;
    private static final String TABLE_FAVORITES = "favorites";
    private static final String TABLE_RECOGNITIONS = "recognitions";
    private static final String TABLE_CHECKINS = "checkins";

    private static final String COL_ID = "id";
    private static final String COL_NAME = "name";
    private static final String COL_SCIENTIFIC_NAME = "scientific_name";
    private static final String COL_IMAGE_PATH = "image_path";
    private static final String COL_COLLECT_TIME = "collect_time";
    private static final String COL_CONFIDENCE = "confidence";
    private static final String COL_JSON_CACHE = "json_cache";

    private final Gson gson = new Gson();

    public FlowerDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_FAVORITES + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_NAME + " TEXT NOT NULL, " +
                COL_SCIENTIFIC_NAME + " TEXT, " +
                COL_IMAGE_PATH + " TEXT, " +
                COL_COLLECT_TIME + " INTEGER, " +
                COL_CONFIDENCE + " REAL, " +
                COL_JSON_CACHE + " TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_RECOGNITIONS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_NAME + " TEXT NOT NULL, " +
                COL_IMAGE_PATH + " TEXT, " +
                COL_CONFIDENCE + " REAL, " +
                COL_COLLECT_TIME + " INTEGER, " +
                COL_JSON_CACHE + " TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CHECKINS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_NAME + " TEXT NOT NULL, " +
                "checkin_date" + " TEXT NOT NULL, " +
                COL_COLLECT_TIME + " INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_RECOGNITIONS + " (" +
                    COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_NAME + " TEXT NOT NULL, " +
                    COL_IMAGE_PATH + " TEXT, " +
                    COL_CONFIDENCE + " REAL, " +
                    COL_COLLECT_TIME + " INTEGER, " +
                    COL_JSON_CACHE + " TEXT)");
        }
        if (oldVersion < 3) {
            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CHECKINS + " (" +
                    COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_NAME + " TEXT NOT NULL, " +
                    "checkin_date" + " TEXT NOT NULL, " +
                    COL_COLLECT_TIME + " INTEGER)");
        }
    }

    // ==================== 收藏相关 ====================

    public long insertFavorite(FlowerData flower) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NAME, flower.getName());
        values.put(COL_SCIENTIFIC_NAME, flower.getScientificName());
        values.put(COL_IMAGE_PATH, flower.getImagePath());
        values.put(COL_COLLECT_TIME, System.currentTimeMillis());
        values.put(COL_CONFIDENCE, flower.getConfidence());
        values.put(COL_JSON_CACHE, gson.toJson(flower));
        long id = db.insert(TABLE_FAVORITES, null, values);
        db.close();
        return id;
    }

    public void deleteFavorite(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_FAVORITES, COL_ID + "=?", new String[]{String.valueOf(id)});
        db.close();
    }

    public void deleteFavoriteByName(String flowerName) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_FAVORITES, COL_NAME + "=?", new String[]{flowerName});
        db.close();
    }

    public boolean isFavorited(String flowerName) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_FAVORITES, null,
                COL_NAME + "=?", new String[]{flowerName},
                null, null, null);
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        db.close();
        return exists;
    }

    public List<FlowerData> getAllFavorites() {
        List<FlowerData> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_FAVORITES, null,
                null, null, null, null,
                COL_COLLECT_TIME + " DESC");
        while (cursor.moveToNext()) {
            list.add(cursorToFlower(cursor));
        }
        cursor.close();
        db.close();
        return list;
    }

    public int getFavoriteCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_FAVORITES, null);
        int count = 0;
        if (cursor.moveToFirst()) count = cursor.getInt(0);
        cursor.close();
        db.close();
        return count;
    }

    // ==================== 识花历史 ====================

    public long insertRecognition(FlowerData flower) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NAME, flower.getName());
        values.put(COL_IMAGE_PATH, flower.getImagePath());
        values.put(COL_CONFIDENCE, flower.getConfidence());
        values.put(COL_COLLECT_TIME, System.currentTimeMillis());
        values.put(COL_JSON_CACHE, gson.toJson(flower));
        long id = db.insert(TABLE_RECOGNITIONS, null, values);
        db.close();
        return id;
    }

    public List<FlowerData> getAllRecognitions() {
        List<FlowerData> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_RECOGNITIONS, null,
                null, null, null, null,
                COL_COLLECT_TIME + " DESC");
        while (cursor.moveToNext()) {
            list.add(cursorToFlower(cursor));
        }
        cursor.close();
        db.close();
        return list;
    }

    public int getRecognitionCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_RECOGNITIONS, null);
        int count = 0;
        if (cursor.moveToFirst()) count = cursor.getInt(0);
        cursor.close();
        db.close();
        return count;
    }

    // ==================== 打卡相关 ====================

    public void insertCheckin(String flowerName) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NAME, flowerName);
        values.put("checkin_date", new java.text.SimpleDateFormat("yyyy-MM-dd",
                java.util.Locale.getDefault()).format(new java.util.Date()));
        values.put(COL_COLLECT_TIME, System.currentTimeMillis());
        db.insert(TABLE_CHECKINS, null, values);
        db.close();
    }

    public List<String> getCheckinDatesForMonth(int year, int month) {
        List<String> dates = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String prefix = String.format(java.util.Locale.getDefault(), "%04d-%02d", year, month);
        Cursor cursor = db.query(true, TABLE_CHECKINS,
                new String[]{"checkin_date"}, "checkin_date LIKE ?",
                new String[]{prefix + "%"}, null, null, null, null);
        while (cursor.moveToNext()) {
            dates.add(cursor.getString(0));
        }
        cursor.close();
        db.close();
        return dates;
    }

    public List<String> getFlowerNamesForDate(String date) {
        List<String> names = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(true, TABLE_CHECKINS, new String[]{COL_NAME},
                "checkin_date=?", new String[]{date}, null, null,
                COL_COLLECT_TIME + " DESC", null);
        while (cursor.moveToNext()) {
            names.add(cursor.getString(0));
        }
        cursor.close();
        db.close();
        return names;
    }

    public int getTotalCheckinDays() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(DISTINCT checkin_date) FROM " + TABLE_CHECKINS, null);
        int count = 0;
        if (cursor.moveToFirst()) count = cursor.getInt(0);
        cursor.close();
        db.close();
        return count;
    }

    public int getCurrentStreak() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(true, TABLE_CHECKINS,
                new String[]{"checkin_date"}, null, null, null, null,
                "checkin_date DESC", null);
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd",
                java.util.Locale.getDefault());
        java.util.Calendar cal = java.util.Calendar.getInstance();
        int streak = 0;
        String today = sdf.format(cal.getTime());
        boolean hasToday = false;

        // Check today first
        while (cursor.moveToNext()) {
            String date = cursor.getString(0);
            if (!hasToday) {
                if (date.equals(today)) {
                    hasToday = true;
                    streak = 1;
                } else {
                    // Check if yesterday
                    cal.add(java.util.Calendar.DAY_OF_MONTH, -1);
                    if (date.equals(sdf.format(cal.getTime()))) {
                        streak = 1;
                        hasToday = true;
                    } else {
                        break;
                    }
                }
            } else {
                cal.add(java.util.Calendar.DAY_OF_MONTH, -1);
                if (date.equals(sdf.format(cal.getTime()))) {
                    streak++;
                } else {
                    break;
                }
            }
        }
        cursor.close();
        db.close();
        return streak;
    }

    public int getDistinctFlowerCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(DISTINCT " + COL_NAME + ") FROM " + TABLE_RECOGNITIONS, null);
        int count = 0;
        if (cursor.moveToFirst()) count = cursor.getInt(0);
        cursor.close();
        db.close();
        return count;
    }

    // ==================== 内部方法 ====================

    private FlowerData cursorToFlower(Cursor cursor) {
        FlowerData flower = new FlowerData();
        flower.setName(cursor.getString(cursor.getColumnIndexOrThrow(COL_NAME)));
        flower.setImagePath(cursor.getString(cursor.getColumnIndexOrThrow(COL_IMAGE_PATH)));
        flower.setCollectTime(cursor.getLong(cursor.getColumnIndexOrThrow(COL_COLLECT_TIME)));
        flower.setConfidence(cursor.getFloat(cursor.getColumnIndexOrThrow(COL_CONFIDENCE)));

        int sciIdx = cursor.getColumnIndex(COL_SCIENTIFIC_NAME);
        if (sciIdx >= 0) {
            flower.setScientificName(cursor.getString(sciIdx));
        }

        String json = cursor.getString(cursor.getColumnIndexOrThrow(COL_JSON_CACHE));
        if (json != null && !json.isEmpty()) {
            FlowerData cached = gson.fromJson(json, FlowerData.class);
            if (cached != null) {
                flower.setFlowerLanguage(cached.getFlowerLanguage());
                flower.setDescription(cached.getDescription());
                flower.setCareGuide(cached.getCareGuide());
                flower.setPoetry(cached.getPoetry());
                flower.setLegend(cached.getLegend());
                flower.setVideoUrl(cached.getVideoUrl());
            }
        }
        return flower;
    }
}
