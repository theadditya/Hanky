package com.theadditya.hanky.data;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import com.theadditya.hanky.data.dao.ActivityDao;
import com.theadditya.hanky.data.dao.ActivityDao_Impl;
import com.theadditya.hanky.data.dao.BadgeDao;
import com.theadditya.hanky.data.dao.BadgeDao_Impl;
import com.theadditya.hanky.data.dao.DailyRecordDao;
import com.theadditya.hanky.data.dao.DailyRecordDao_Impl;
import com.theadditya.hanky.data.dao.DistractionAppDao;
import com.theadditya.hanky.data.dao.DistractionAppDao_Impl;
import com.theadditya.hanky.data.dao.InfractionDao;
import com.theadditya.hanky.data.dao.InfractionDao_Impl;
import com.theadditya.hanky.data.dao.NotificationDao;
import com.theadditya.hanky.data.dao.NotificationDao_Impl;
import com.theadditya.hanky.data.dao.UserDao;
import com.theadditya.hanky.data.dao.UserDao_Impl;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class HankyDatabase_Impl extends HankyDatabase {
  private volatile ActivityDao _activityDao;

  private volatile DailyRecordDao _dailyRecordDao;

  private volatile DistractionAppDao _distractionAppDao;

  private volatile InfractionDao _infractionDao;

  private volatile UserDao _userDao;

  private volatile NotificationDao _notificationDao;

  private volatile BadgeDao _badgeDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(7) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `activities` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `title` TEXT NOT NULL, `targetSeconds` INTEGER NOT NULL, `elapsedSeconds` INTEGER NOT NULL, `penaltySeconds` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL, `date` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `requiresOffline` INTEGER NOT NULL, `category` TEXT NOT NULL, `penaltyMinutesPerInfraction` INTEGER NOT NULL, `status` TEXT NOT NULL, `closedAt` INTEGER)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_activities_userId_date` ON `activities` (`userId`, `date`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_activities_userId_status_date` ON `activities` (`userId`, `status`, `date`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `daily_records` (`date` TEXT NOT NULL, `userId` INTEGER NOT NULL, `totalTargetSeconds` INTEGER NOT NULL, `totalElapsedSeconds` INTEGER NOT NULL, `isStreakMaintained` INTEGER NOT NULL, `activityCount` INTEGER NOT NULL, PRIMARY KEY(`date`, `userId`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `distraction_apps` (`packageName` TEXT NOT NULL, `appName` TEXT NOT NULL, `isBlocked` INTEGER NOT NULL, PRIMARY KEY(`packageName`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `infractions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `activityId` INTEGER NOT NULL, `activityTitle` TEXT NOT NULL, `packageName` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, `penaltyMinutesAdded` INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_infractions_userId_activityId` ON `infractions` (`userId`, `activityId`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `users` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `email` TEXT NOT NULL, `username` TEXT NOT NULL, `passwordHash` TEXT NOT NULL, `profilePictureUri` TEXT, `pronouns` TEXT NOT NULL, `age` INTEGER NOT NULL, `bio` TEXT NOT NULL, `primaryGoal` TEXT NOT NULL, `dailyTargetHours` REAL NOT NULL, `accountabilityPartnerEmail` TEXT NOT NULL, `currentStreak` INTEGER NOT NULL, `longestStreak` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_email` ON `users` (`email`)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_username` ON `users` (`username`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `notifications` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `relatedActivityId` INTEGER, `createdAt` INTEGER NOT NULL, `isRead` INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_notifications_userId_createdAt` ON `notifications` (`userId`, `createdAt`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `user_badges` (`userId` INTEGER NOT NULL, `badgeId` TEXT NOT NULL, `unlockedAt` INTEGER NOT NULL, `snapshotText` TEXT NOT NULL, `isSeen` INTEGER NOT NULL, `isNotified` INTEGER NOT NULL, PRIMARY KEY(`userId`, `badgeId`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'd2626d83413275075a3de727009b3990')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `activities`");
        db.execSQL("DROP TABLE IF EXISTS `daily_records`");
        db.execSQL("DROP TABLE IF EXISTS `distraction_apps`");
        db.execSQL("DROP TABLE IF EXISTS `infractions`");
        db.execSQL("DROP TABLE IF EXISTS `users`");
        db.execSQL("DROP TABLE IF EXISTS `notifications`");
        db.execSQL("DROP TABLE IF EXISTS `user_badges`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsActivities = new HashMap<String, TableInfo.Column>(14);
        _columnsActivities.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsActivities.put("userId", new TableInfo.Column("userId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsActivities.put("title", new TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsActivities.put("targetSeconds", new TableInfo.Column("targetSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsActivities.put("elapsedSeconds", new TableInfo.Column("elapsedSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsActivities.put("penaltySeconds", new TableInfo.Column("penaltySeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsActivities.put("isCompleted", new TableInfo.Column("isCompleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsActivities.put("date", new TableInfo.Column("date", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsActivities.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsActivities.put("requiresOffline", new TableInfo.Column("requiresOffline", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsActivities.put("category", new TableInfo.Column("category", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsActivities.put("penaltyMinutesPerInfraction", new TableInfo.Column("penaltyMinutesPerInfraction", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsActivities.put("status", new TableInfo.Column("status", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsActivities.put("closedAt", new TableInfo.Column("closedAt", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysActivities = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesActivities = new HashSet<TableInfo.Index>(2);
        _indicesActivities.add(new TableInfo.Index("index_activities_userId_date", false, Arrays.asList("userId", "date"), Arrays.asList("ASC", "ASC")));
        _indicesActivities.add(new TableInfo.Index("index_activities_userId_status_date", false, Arrays.asList("userId", "status", "date"), Arrays.asList("ASC", "ASC", "ASC")));
        final TableInfo _infoActivities = new TableInfo("activities", _columnsActivities, _foreignKeysActivities, _indicesActivities);
        final TableInfo _existingActivities = TableInfo.read(db, "activities");
        if (!_infoActivities.equals(_existingActivities)) {
          return new RoomOpenHelper.ValidationResult(false, "activities(com.theadditya.hanky.data.model.ActivityEntity).\n"
                  + " Expected:\n" + _infoActivities + "\n"
                  + " Found:\n" + _existingActivities);
        }
        final HashMap<String, TableInfo.Column> _columnsDailyRecords = new HashMap<String, TableInfo.Column>(6);
        _columnsDailyRecords.put("date", new TableInfo.Column("date", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyRecords.put("userId", new TableInfo.Column("userId", "INTEGER", true, 2, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyRecords.put("totalTargetSeconds", new TableInfo.Column("totalTargetSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyRecords.put("totalElapsedSeconds", new TableInfo.Column("totalElapsedSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyRecords.put("isStreakMaintained", new TableInfo.Column("isStreakMaintained", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDailyRecords.put("activityCount", new TableInfo.Column("activityCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysDailyRecords = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesDailyRecords = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoDailyRecords = new TableInfo("daily_records", _columnsDailyRecords, _foreignKeysDailyRecords, _indicesDailyRecords);
        final TableInfo _existingDailyRecords = TableInfo.read(db, "daily_records");
        if (!_infoDailyRecords.equals(_existingDailyRecords)) {
          return new RoomOpenHelper.ValidationResult(false, "daily_records(com.theadditya.hanky.data.model.DailyRecordEntity).\n"
                  + " Expected:\n" + _infoDailyRecords + "\n"
                  + " Found:\n" + _existingDailyRecords);
        }
        final HashMap<String, TableInfo.Column> _columnsDistractionApps = new HashMap<String, TableInfo.Column>(3);
        _columnsDistractionApps.put("packageName", new TableInfo.Column("packageName", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDistractionApps.put("appName", new TableInfo.Column("appName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDistractionApps.put("isBlocked", new TableInfo.Column("isBlocked", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysDistractionApps = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesDistractionApps = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoDistractionApps = new TableInfo("distraction_apps", _columnsDistractionApps, _foreignKeysDistractionApps, _indicesDistractionApps);
        final TableInfo _existingDistractionApps = TableInfo.read(db, "distraction_apps");
        if (!_infoDistractionApps.equals(_existingDistractionApps)) {
          return new RoomOpenHelper.ValidationResult(false, "distraction_apps(com.theadditya.hanky.data.model.DistractionAppEntity).\n"
                  + " Expected:\n" + _infoDistractionApps + "\n"
                  + " Found:\n" + _existingDistractionApps);
        }
        final HashMap<String, TableInfo.Column> _columnsInfractions = new HashMap<String, TableInfo.Column>(7);
        _columnsInfractions.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsInfractions.put("userId", new TableInfo.Column("userId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsInfractions.put("activityId", new TableInfo.Column("activityId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsInfractions.put("activityTitle", new TableInfo.Column("activityTitle", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsInfractions.put("packageName", new TableInfo.Column("packageName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsInfractions.put("timestamp", new TableInfo.Column("timestamp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsInfractions.put("penaltyMinutesAdded", new TableInfo.Column("penaltyMinutesAdded", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysInfractions = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesInfractions = new HashSet<TableInfo.Index>(1);
        _indicesInfractions.add(new TableInfo.Index("index_infractions_userId_activityId", false, Arrays.asList("userId", "activityId"), Arrays.asList("ASC", "ASC")));
        final TableInfo _infoInfractions = new TableInfo("infractions", _columnsInfractions, _foreignKeysInfractions, _indicesInfractions);
        final TableInfo _existingInfractions = TableInfo.read(db, "infractions");
        if (!_infoInfractions.equals(_existingInfractions)) {
          return new RoomOpenHelper.ValidationResult(false, "infractions(com.theadditya.hanky.data.model.InfractionEntity).\n"
                  + " Expected:\n" + _infoInfractions + "\n"
                  + " Found:\n" + _existingInfractions);
        }
        final HashMap<String, TableInfo.Column> _columnsUsers = new HashMap<String, TableInfo.Column>(14);
        _columnsUsers.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUsers.put("email", new TableInfo.Column("email", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUsers.put("username", new TableInfo.Column("username", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUsers.put("passwordHash", new TableInfo.Column("passwordHash", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUsers.put("profilePictureUri", new TableInfo.Column("profilePictureUri", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUsers.put("pronouns", new TableInfo.Column("pronouns", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUsers.put("age", new TableInfo.Column("age", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUsers.put("bio", new TableInfo.Column("bio", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUsers.put("primaryGoal", new TableInfo.Column("primaryGoal", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUsers.put("dailyTargetHours", new TableInfo.Column("dailyTargetHours", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUsers.put("accountabilityPartnerEmail", new TableInfo.Column("accountabilityPartnerEmail", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUsers.put("currentStreak", new TableInfo.Column("currentStreak", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUsers.put("longestStreak", new TableInfo.Column("longestStreak", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUsers.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysUsers = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesUsers = new HashSet<TableInfo.Index>(2);
        _indicesUsers.add(new TableInfo.Index("index_users_email", true, Arrays.asList("email"), Arrays.asList("ASC")));
        _indicesUsers.add(new TableInfo.Index("index_users_username", true, Arrays.asList("username"), Arrays.asList("ASC")));
        final TableInfo _infoUsers = new TableInfo("users", _columnsUsers, _foreignKeysUsers, _indicesUsers);
        final TableInfo _existingUsers = TableInfo.read(db, "users");
        if (!_infoUsers.equals(_existingUsers)) {
          return new RoomOpenHelper.ValidationResult(false, "users(com.theadditya.hanky.data.model.UserEntity).\n"
                  + " Expected:\n" + _infoUsers + "\n"
                  + " Found:\n" + _existingUsers);
        }
        final HashMap<String, TableInfo.Column> _columnsNotifications = new HashMap<String, TableInfo.Column>(8);
        _columnsNotifications.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsNotifications.put("userId", new TableInfo.Column("userId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsNotifications.put("category", new TableInfo.Column("category", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsNotifications.put("title", new TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsNotifications.put("body", new TableInfo.Column("body", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsNotifications.put("relatedActivityId", new TableInfo.Column("relatedActivityId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsNotifications.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsNotifications.put("isRead", new TableInfo.Column("isRead", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysNotifications = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesNotifications = new HashSet<TableInfo.Index>(1);
        _indicesNotifications.add(new TableInfo.Index("index_notifications_userId_createdAt", false, Arrays.asList("userId", "createdAt"), Arrays.asList("ASC", "ASC")));
        final TableInfo _infoNotifications = new TableInfo("notifications", _columnsNotifications, _foreignKeysNotifications, _indicesNotifications);
        final TableInfo _existingNotifications = TableInfo.read(db, "notifications");
        if (!_infoNotifications.equals(_existingNotifications)) {
          return new RoomOpenHelper.ValidationResult(false, "notifications(com.theadditya.hanky.data.model.NotificationEntity).\n"
                  + " Expected:\n" + _infoNotifications + "\n"
                  + " Found:\n" + _existingNotifications);
        }
        final HashMap<String, TableInfo.Column> _columnsUserBadges = new HashMap<String, TableInfo.Column>(6);
        _columnsUserBadges.put("userId", new TableInfo.Column("userId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserBadges.put("badgeId", new TableInfo.Column("badgeId", "TEXT", true, 2, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserBadges.put("unlockedAt", new TableInfo.Column("unlockedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserBadges.put("snapshotText", new TableInfo.Column("snapshotText", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserBadges.put("isSeen", new TableInfo.Column("isSeen", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserBadges.put("isNotified", new TableInfo.Column("isNotified", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysUserBadges = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesUserBadges = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoUserBadges = new TableInfo("user_badges", _columnsUserBadges, _foreignKeysUserBadges, _indicesUserBadges);
        final TableInfo _existingUserBadges = TableInfo.read(db, "user_badges");
        if (!_infoUserBadges.equals(_existingUserBadges)) {
          return new RoomOpenHelper.ValidationResult(false, "user_badges(com.theadditya.hanky.data.model.BadgeEntity).\n"
                  + " Expected:\n" + _infoUserBadges + "\n"
                  + " Found:\n" + _existingUserBadges);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "d2626d83413275075a3de727009b3990", "d301f3cf8fcd67bc5da7bd25c92a0b51");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "activities","daily_records","distraction_apps","infractions","users","notifications","user_badges");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    try {
      super.beginTransaction();
      _db.execSQL("DELETE FROM `activities`");
      _db.execSQL("DELETE FROM `daily_records`");
      _db.execSQL("DELETE FROM `distraction_apps`");
      _db.execSQL("DELETE FROM `infractions`");
      _db.execSQL("DELETE FROM `users`");
      _db.execSQL("DELETE FROM `notifications`");
      _db.execSQL("DELETE FROM `user_badges`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(ActivityDao.class, ActivityDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(DailyRecordDao.class, DailyRecordDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(DistractionAppDao.class, DistractionAppDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(InfractionDao.class, InfractionDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(UserDao.class, UserDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(NotificationDao.class, NotificationDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(BadgeDao.class, BadgeDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public ActivityDao activityDao() {
    if (_activityDao != null) {
      return _activityDao;
    } else {
      synchronized(this) {
        if(_activityDao == null) {
          _activityDao = new ActivityDao_Impl(this);
        }
        return _activityDao;
      }
    }
  }

  @Override
  public DailyRecordDao dailyRecordDao() {
    if (_dailyRecordDao != null) {
      return _dailyRecordDao;
    } else {
      synchronized(this) {
        if(_dailyRecordDao == null) {
          _dailyRecordDao = new DailyRecordDao_Impl(this);
        }
        return _dailyRecordDao;
      }
    }
  }

  @Override
  public DistractionAppDao distractionAppDao() {
    if (_distractionAppDao != null) {
      return _distractionAppDao;
    } else {
      synchronized(this) {
        if(_distractionAppDao == null) {
          _distractionAppDao = new DistractionAppDao_Impl(this);
        }
        return _distractionAppDao;
      }
    }
  }

  @Override
  public InfractionDao infractionDao() {
    if (_infractionDao != null) {
      return _infractionDao;
    } else {
      synchronized(this) {
        if(_infractionDao == null) {
          _infractionDao = new InfractionDao_Impl(this);
        }
        return _infractionDao;
      }
    }
  }

  @Override
  public UserDao userDao() {
    if (_userDao != null) {
      return _userDao;
    } else {
      synchronized(this) {
        if(_userDao == null) {
          _userDao = new UserDao_Impl(this);
        }
        return _userDao;
      }
    }
  }

  @Override
  public NotificationDao notificationDao() {
    if (_notificationDao != null) {
      return _notificationDao;
    } else {
      synchronized(this) {
        if(_notificationDao == null) {
          _notificationDao = new NotificationDao_Impl(this);
        }
        return _notificationDao;
      }
    }
  }

  @Override
  public BadgeDao badgeDao() {
    if (_badgeDao != null) {
      return _badgeDao;
    } else {
      synchronized(this) {
        if(_badgeDao == null) {
          _badgeDao = new BadgeDao_Impl(this);
        }
        return _badgeDao;
      }
    }
  }
}
