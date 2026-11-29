package com.theadditya.hanky.data.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.theadditya.hanky.data.model.ActivityEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Integer;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class ActivityDao_Impl implements ActivityDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<ActivityEntity> __insertionAdapterOfActivityEntity;

  private final SharedSQLiteStatement __preparedStmtOfUpdateProgress;

  private final SharedSQLiteStatement __preparedStmtOfAddPenalty;

  private final SharedSQLiteStatement __preparedStmtOfMarkCompleted;

  private final SharedSQLiteStatement __preparedStmtOfMarkIncompleteForPastDates;

  public ActivityDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfActivityEntity = new EntityInsertionAdapter<ActivityEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `activities` (`id`,`userId`,`title`,`targetSeconds`,`elapsedSeconds`,`penaltySeconds`,`isCompleted`,`date`,`createdAt`,`requiresOffline`,`category`,`penaltyMinutesPerInfraction`,`status`,`closedAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final ActivityEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getUserId());
        statement.bindString(3, entity.getTitle());
        statement.bindLong(4, entity.getTargetSeconds());
        statement.bindLong(5, entity.getElapsedSeconds());
        statement.bindLong(6, entity.getPenaltySeconds());
        final int _tmp = entity.isCompleted() ? 1 : 0;
        statement.bindLong(7, _tmp);
        statement.bindString(8, entity.getDate());
        statement.bindLong(9, entity.getCreatedAt());
        final int _tmp_1 = entity.getRequiresOffline() ? 1 : 0;
        statement.bindLong(10, _tmp_1);
        statement.bindString(11, entity.getCategory());
        statement.bindLong(12, entity.getPenaltyMinutesPerInfraction());
        statement.bindString(13, entity.getStatus());
        if (entity.getClosedAt() == null) {
          statement.bindNull(14);
        } else {
          statement.bindLong(14, entity.getClosedAt());
        }
      }
    };
    this.__preparedStmtOfUpdateProgress = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE activities SET elapsedSeconds = ?, penaltySeconds = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfAddPenalty = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE activities SET penaltySeconds = penaltySeconds + ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfMarkCompleted = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE activities SET isCompleted = 1, status = 'COMPLETED', closedAt = ? WHERE id = ? AND date = ? AND status != 'INCOMPLETE'";
        return _query;
      }
    };
    this.__preparedStmtOfMarkIncompleteForPastDates = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE activities SET status = 'INCOMPLETE', closedAt = ? WHERE userId = ? AND date < ? AND isCompleted = 0 AND status != 'INCOMPLETE'";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final ActivityEntity activity,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfActivityEntity.insertAndReturnId(activity);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateProgress(final long id, final long elapsedSeconds, final long penaltySeconds,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateProgress.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, elapsedSeconds);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, penaltySeconds);
        _argIndex = 3;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfUpdateProgress.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object addPenalty(final long id, final long penaltySeconds,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfAddPenalty.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, penaltySeconds);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfAddPenalty.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object markCompleted(final long id, final String expectedDate, final long closedAt,
      final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkCompleted.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, closedAt);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, id);
        _argIndex = 3;
        _stmt.bindString(_argIndex, expectedDate);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfMarkCompleted.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object markIncompleteForPastDates(final String todayDate, final long userId,
      final long closedAt, final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkIncompleteForPastDates.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, closedAt);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, userId);
        _argIndex = 3;
        _stmt.bindString(_argIndex, todayDate);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfMarkIncompleteForPastDates.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<ActivityEntity>> getActivitiesForDate(final String date, final long userId) {
    final String _sql = "SELECT * FROM activities WHERE date = ? AND userId = ? ORDER BY id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, date);
    _argIndex = 2;
    _statement.bindLong(_argIndex, userId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"activities"}, new Callable<List<ActivityEntity>>() {
      @Override
      @NonNull
      public List<ActivityEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfTargetSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "targetSeconds");
          final int _cursorIndexOfElapsedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "elapsedSeconds");
          final int _cursorIndexOfPenaltySeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltySeconds");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfRequiresOffline = CursorUtil.getColumnIndexOrThrow(_cursor, "requiresOffline");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfPenaltyMinutesPerInfraction = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltyMinutesPerInfraction");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfClosedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "closedAt");
          final List<ActivityEntity> _result = new ArrayList<ActivityEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ActivityEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final long _tmpTargetSeconds;
            _tmpTargetSeconds = _cursor.getLong(_cursorIndexOfTargetSeconds);
            final long _tmpElapsedSeconds;
            _tmpElapsedSeconds = _cursor.getLong(_cursorIndexOfElapsedSeconds);
            final long _tmpPenaltySeconds;
            _tmpPenaltySeconds = _cursor.getLong(_cursorIndexOfPenaltySeconds);
            final boolean _tmpIsCompleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp != 0;
            final String _tmpDate;
            _tmpDate = _cursor.getString(_cursorIndexOfDate);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final boolean _tmpRequiresOffline;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfRequiresOffline);
            _tmpRequiresOffline = _tmp_1 != 0;
            final String _tmpCategory;
            _tmpCategory = _cursor.getString(_cursorIndexOfCategory);
            final int _tmpPenaltyMinutesPerInfraction;
            _tmpPenaltyMinutesPerInfraction = _cursor.getInt(_cursorIndexOfPenaltyMinutesPerInfraction);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final Long _tmpClosedAt;
            if (_cursor.isNull(_cursorIndexOfClosedAt)) {
              _tmpClosedAt = null;
            } else {
              _tmpClosedAt = _cursor.getLong(_cursorIndexOfClosedAt);
            }
            _item = new ActivityEntity(_tmpId,_tmpUserId,_tmpTitle,_tmpTargetSeconds,_tmpElapsedSeconds,_tmpPenaltySeconds,_tmpIsCompleted,_tmpDate,_tmpCreatedAt,_tmpRequiresOffline,_tmpCategory,_tmpPenaltyMinutesPerInfraction,_tmpStatus,_tmpClosedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getActivitiesForDateSync(final String date, final long userId,
      final Continuation<? super List<ActivityEntity>> $completion) {
    final String _sql = "SELECT * FROM activities WHERE date = ? AND userId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, date);
    _argIndex = 2;
    _statement.bindLong(_argIndex, userId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<ActivityEntity>>() {
      @Override
      @NonNull
      public List<ActivityEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfTargetSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "targetSeconds");
          final int _cursorIndexOfElapsedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "elapsedSeconds");
          final int _cursorIndexOfPenaltySeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltySeconds");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfRequiresOffline = CursorUtil.getColumnIndexOrThrow(_cursor, "requiresOffline");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfPenaltyMinutesPerInfraction = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltyMinutesPerInfraction");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfClosedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "closedAt");
          final List<ActivityEntity> _result = new ArrayList<ActivityEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ActivityEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final long _tmpTargetSeconds;
            _tmpTargetSeconds = _cursor.getLong(_cursorIndexOfTargetSeconds);
            final long _tmpElapsedSeconds;
            _tmpElapsedSeconds = _cursor.getLong(_cursorIndexOfElapsedSeconds);
            final long _tmpPenaltySeconds;
            _tmpPenaltySeconds = _cursor.getLong(_cursorIndexOfPenaltySeconds);
            final boolean _tmpIsCompleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp != 0;
            final String _tmpDate;
            _tmpDate = _cursor.getString(_cursorIndexOfDate);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final boolean _tmpRequiresOffline;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfRequiresOffline);
            _tmpRequiresOffline = _tmp_1 != 0;
            final String _tmpCategory;
            _tmpCategory = _cursor.getString(_cursorIndexOfCategory);
            final int _tmpPenaltyMinutesPerInfraction;
            _tmpPenaltyMinutesPerInfraction = _cursor.getInt(_cursorIndexOfPenaltyMinutesPerInfraction);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final Long _tmpClosedAt;
            if (_cursor.isNull(_cursorIndexOfClosedAt)) {
              _tmpClosedAt = null;
            } else {
              _tmpClosedAt = _cursor.getLong(_cursorIndexOfClosedAt);
            }
            _item = new ActivityEntity(_tmpId,_tmpUserId,_tmpTitle,_tmpTargetSeconds,_tmpElapsedSeconds,_tmpPenaltySeconds,_tmpIsCompleted,_tmpDate,_tmpCreatedAt,_tmpRequiresOffline,_tmpCategory,_tmpPenaltyMinutesPerInfraction,_tmpStatus,_tmpClosedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<ActivityEntity> getActivityById(final long id) {
    final String _sql = "SELECT * FROM activities WHERE id = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"activities"}, new Callable<ActivityEntity>() {
      @Override
      @Nullable
      public ActivityEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfTargetSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "targetSeconds");
          final int _cursorIndexOfElapsedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "elapsedSeconds");
          final int _cursorIndexOfPenaltySeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltySeconds");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfRequiresOffline = CursorUtil.getColumnIndexOrThrow(_cursor, "requiresOffline");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfPenaltyMinutesPerInfraction = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltyMinutesPerInfraction");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfClosedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "closedAt");
          final ActivityEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final long _tmpTargetSeconds;
            _tmpTargetSeconds = _cursor.getLong(_cursorIndexOfTargetSeconds);
            final long _tmpElapsedSeconds;
            _tmpElapsedSeconds = _cursor.getLong(_cursorIndexOfElapsedSeconds);
            final long _tmpPenaltySeconds;
            _tmpPenaltySeconds = _cursor.getLong(_cursorIndexOfPenaltySeconds);
            final boolean _tmpIsCompleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp != 0;
            final String _tmpDate;
            _tmpDate = _cursor.getString(_cursorIndexOfDate);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final boolean _tmpRequiresOffline;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfRequiresOffline);
            _tmpRequiresOffline = _tmp_1 != 0;
            final String _tmpCategory;
            _tmpCategory = _cursor.getString(_cursorIndexOfCategory);
            final int _tmpPenaltyMinutesPerInfraction;
            _tmpPenaltyMinutesPerInfraction = _cursor.getInt(_cursorIndexOfPenaltyMinutesPerInfraction);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final Long _tmpClosedAt;
            if (_cursor.isNull(_cursorIndexOfClosedAt)) {
              _tmpClosedAt = null;
            } else {
              _tmpClosedAt = _cursor.getLong(_cursorIndexOfClosedAt);
            }
            _result = new ActivityEntity(_tmpId,_tmpUserId,_tmpTitle,_tmpTargetSeconds,_tmpElapsedSeconds,_tmpPenaltySeconds,_tmpIsCompleted,_tmpDate,_tmpCreatedAt,_tmpRequiresOffline,_tmpCategory,_tmpPenaltyMinutesPerInfraction,_tmpStatus,_tmpClosedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getActivityByIdSync(final long id,
      final Continuation<? super ActivityEntity> $completion) {
    final String _sql = "SELECT * FROM activities WHERE id = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<ActivityEntity>() {
      @Override
      @Nullable
      public ActivityEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfTargetSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "targetSeconds");
          final int _cursorIndexOfElapsedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "elapsedSeconds");
          final int _cursorIndexOfPenaltySeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltySeconds");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfRequiresOffline = CursorUtil.getColumnIndexOrThrow(_cursor, "requiresOffline");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfPenaltyMinutesPerInfraction = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltyMinutesPerInfraction");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfClosedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "closedAt");
          final ActivityEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final long _tmpTargetSeconds;
            _tmpTargetSeconds = _cursor.getLong(_cursorIndexOfTargetSeconds);
            final long _tmpElapsedSeconds;
            _tmpElapsedSeconds = _cursor.getLong(_cursorIndexOfElapsedSeconds);
            final long _tmpPenaltySeconds;
            _tmpPenaltySeconds = _cursor.getLong(_cursorIndexOfPenaltySeconds);
            final boolean _tmpIsCompleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp != 0;
            final String _tmpDate;
            _tmpDate = _cursor.getString(_cursorIndexOfDate);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final boolean _tmpRequiresOffline;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfRequiresOffline);
            _tmpRequiresOffline = _tmp_1 != 0;
            final String _tmpCategory;
            _tmpCategory = _cursor.getString(_cursorIndexOfCategory);
            final int _tmpPenaltyMinutesPerInfraction;
            _tmpPenaltyMinutesPerInfraction = _cursor.getInt(_cursorIndexOfPenaltyMinutesPerInfraction);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final Long _tmpClosedAt;
            if (_cursor.isNull(_cursorIndexOfClosedAt)) {
              _tmpClosedAt = null;
            } else {
              _tmpClosedAt = _cursor.getLong(_cursorIndexOfClosedAt);
            }
            _result = new ActivityEntity(_tmpId,_tmpUserId,_tmpTitle,_tmpTargetSeconds,_tmpElapsedSeconds,_tmpPenaltySeconds,_tmpIsCompleted,_tmpDate,_tmpCreatedAt,_tmpRequiresOffline,_tmpCategory,_tmpPenaltyMinutesPerInfraction,_tmpStatus,_tmpClosedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getUnclosedPastActivities(final String todayDate, final long userId,
      final Continuation<? super List<ActivityEntity>> $completion) {
    final String _sql = "SELECT * FROM activities WHERE userId = ? AND date < ? AND isCompleted = 0 AND status != 'INCOMPLETE' ORDER BY date ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, userId);
    _argIndex = 2;
    _statement.bindString(_argIndex, todayDate);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<ActivityEntity>>() {
      @Override
      @NonNull
      public List<ActivityEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfTargetSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "targetSeconds");
          final int _cursorIndexOfElapsedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "elapsedSeconds");
          final int _cursorIndexOfPenaltySeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltySeconds");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfRequiresOffline = CursorUtil.getColumnIndexOrThrow(_cursor, "requiresOffline");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfPenaltyMinutesPerInfraction = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltyMinutesPerInfraction");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfClosedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "closedAt");
          final List<ActivityEntity> _result = new ArrayList<ActivityEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ActivityEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final long _tmpTargetSeconds;
            _tmpTargetSeconds = _cursor.getLong(_cursorIndexOfTargetSeconds);
            final long _tmpElapsedSeconds;
            _tmpElapsedSeconds = _cursor.getLong(_cursorIndexOfElapsedSeconds);
            final long _tmpPenaltySeconds;
            _tmpPenaltySeconds = _cursor.getLong(_cursorIndexOfPenaltySeconds);
            final boolean _tmpIsCompleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp != 0;
            final String _tmpDate;
            _tmpDate = _cursor.getString(_cursorIndexOfDate);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final boolean _tmpRequiresOffline;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfRequiresOffline);
            _tmpRequiresOffline = _tmp_1 != 0;
            final String _tmpCategory;
            _tmpCategory = _cursor.getString(_cursorIndexOfCategory);
            final int _tmpPenaltyMinutesPerInfraction;
            _tmpPenaltyMinutesPerInfraction = _cursor.getInt(_cursorIndexOfPenaltyMinutesPerInfraction);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final Long _tmpClosedAt;
            if (_cursor.isNull(_cursorIndexOfClosedAt)) {
              _tmpClosedAt = null;
            } else {
              _tmpClosedAt = _cursor.getLong(_cursorIndexOfClosedAt);
            }
            _item = new ActivityEntity(_tmpId,_tmpUserId,_tmpTitle,_tmpTargetSeconds,_tmpElapsedSeconds,_tmpPenaltySeconds,_tmpIsCompleted,_tmpDate,_tmpCreatedAt,_tmpRequiresOffline,_tmpCategory,_tmpPenaltyMinutesPerInfraction,_tmpStatus,_tmpClosedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getPastActivityDates(final String todayDate, final long userId,
      final Continuation<? super List<String>> $completion) {
    final String _sql = "SELECT DISTINCT date FROM activities WHERE userId = ? AND date < ? ORDER BY date ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, userId);
    _argIndex = 2;
    _statement.bindString(_argIndex, todayDate);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<String>>() {
      @Override
      @NonNull
      public List<String> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final List<String> _result = new ArrayList<String>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final String _item;
            _item = _cursor.getString(0);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<ActivityEntity>> getAllCompletedActivities(final long userId) {
    final String _sql = "SELECT * FROM activities WHERE isCompleted = 1 AND userId = ? ORDER BY date DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, userId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"activities"}, new Callable<List<ActivityEntity>>() {
      @Override
      @NonNull
      public List<ActivityEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfTargetSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "targetSeconds");
          final int _cursorIndexOfElapsedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "elapsedSeconds");
          final int _cursorIndexOfPenaltySeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltySeconds");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfRequiresOffline = CursorUtil.getColumnIndexOrThrow(_cursor, "requiresOffline");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfPenaltyMinutesPerInfraction = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltyMinutesPerInfraction");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfClosedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "closedAt");
          final List<ActivityEntity> _result = new ArrayList<ActivityEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ActivityEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final long _tmpTargetSeconds;
            _tmpTargetSeconds = _cursor.getLong(_cursorIndexOfTargetSeconds);
            final long _tmpElapsedSeconds;
            _tmpElapsedSeconds = _cursor.getLong(_cursorIndexOfElapsedSeconds);
            final long _tmpPenaltySeconds;
            _tmpPenaltySeconds = _cursor.getLong(_cursorIndexOfPenaltySeconds);
            final boolean _tmpIsCompleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp != 0;
            final String _tmpDate;
            _tmpDate = _cursor.getString(_cursorIndexOfDate);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final boolean _tmpRequiresOffline;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfRequiresOffline);
            _tmpRequiresOffline = _tmp_1 != 0;
            final String _tmpCategory;
            _tmpCategory = _cursor.getString(_cursorIndexOfCategory);
            final int _tmpPenaltyMinutesPerInfraction;
            _tmpPenaltyMinutesPerInfraction = _cursor.getInt(_cursorIndexOfPenaltyMinutesPerInfraction);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final Long _tmpClosedAt;
            if (_cursor.isNull(_cursorIndexOfClosedAt)) {
              _tmpClosedAt = null;
            } else {
              _tmpClosedAt = _cursor.getLong(_cursorIndexOfClosedAt);
            }
            _item = new ActivityEntity(_tmpId,_tmpUserId,_tmpTitle,_tmpTargetSeconds,_tmpElapsedSeconds,_tmpPenaltySeconds,_tmpIsCompleted,_tmpDate,_tmpCreatedAt,_tmpRequiresOffline,_tmpCategory,_tmpPenaltyMinutesPerInfraction,_tmpStatus,_tmpClosedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<ActivityEntity>> getHistoryActivities(final String todayDate,
      final long userId) {
    final String _sql = "SELECT * FROM activities WHERE userId = ? AND (isCompleted = 1 OR status = 'INCOMPLETE' OR date < ?) ORDER BY date DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, userId);
    _argIndex = 2;
    _statement.bindString(_argIndex, todayDate);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"activities"}, new Callable<List<ActivityEntity>>() {
      @Override
      @NonNull
      public List<ActivityEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfTargetSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "targetSeconds");
          final int _cursorIndexOfElapsedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "elapsedSeconds");
          final int _cursorIndexOfPenaltySeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltySeconds");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfRequiresOffline = CursorUtil.getColumnIndexOrThrow(_cursor, "requiresOffline");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfPenaltyMinutesPerInfraction = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltyMinutesPerInfraction");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfClosedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "closedAt");
          final List<ActivityEntity> _result = new ArrayList<ActivityEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ActivityEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final long _tmpTargetSeconds;
            _tmpTargetSeconds = _cursor.getLong(_cursorIndexOfTargetSeconds);
            final long _tmpElapsedSeconds;
            _tmpElapsedSeconds = _cursor.getLong(_cursorIndexOfElapsedSeconds);
            final long _tmpPenaltySeconds;
            _tmpPenaltySeconds = _cursor.getLong(_cursorIndexOfPenaltySeconds);
            final boolean _tmpIsCompleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp != 0;
            final String _tmpDate;
            _tmpDate = _cursor.getString(_cursorIndexOfDate);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final boolean _tmpRequiresOffline;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfRequiresOffline);
            _tmpRequiresOffline = _tmp_1 != 0;
            final String _tmpCategory;
            _tmpCategory = _cursor.getString(_cursorIndexOfCategory);
            final int _tmpPenaltyMinutesPerInfraction;
            _tmpPenaltyMinutesPerInfraction = _cursor.getInt(_cursorIndexOfPenaltyMinutesPerInfraction);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final Long _tmpClosedAt;
            if (_cursor.isNull(_cursorIndexOfClosedAt)) {
              _tmpClosedAt = null;
            } else {
              _tmpClosedAt = _cursor.getLong(_cursorIndexOfClosedAt);
            }
            _item = new ActivityEntity(_tmpId,_tmpUserId,_tmpTitle,_tmpTargetSeconds,_tmpElapsedSeconds,_tmpPenaltySeconds,_tmpIsCompleted,_tmpDate,_tmpCreatedAt,_tmpRequiresOffline,_tmpCategory,_tmpPenaltyMinutesPerInfraction,_tmpStatus,_tmpClosedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<ActivityEntity>> getAllActivitiesForUser(final long userId) {
    final String _sql = "SELECT * FROM activities WHERE userId = ? ORDER BY date ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, userId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"activities"}, new Callable<List<ActivityEntity>>() {
      @Override
      @NonNull
      public List<ActivityEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfTargetSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "targetSeconds");
          final int _cursorIndexOfElapsedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "elapsedSeconds");
          final int _cursorIndexOfPenaltySeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltySeconds");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfRequiresOffline = CursorUtil.getColumnIndexOrThrow(_cursor, "requiresOffline");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfPenaltyMinutesPerInfraction = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltyMinutesPerInfraction");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfClosedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "closedAt");
          final List<ActivityEntity> _result = new ArrayList<ActivityEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ActivityEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final long _tmpTargetSeconds;
            _tmpTargetSeconds = _cursor.getLong(_cursorIndexOfTargetSeconds);
            final long _tmpElapsedSeconds;
            _tmpElapsedSeconds = _cursor.getLong(_cursorIndexOfElapsedSeconds);
            final long _tmpPenaltySeconds;
            _tmpPenaltySeconds = _cursor.getLong(_cursorIndexOfPenaltySeconds);
            final boolean _tmpIsCompleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp != 0;
            final String _tmpDate;
            _tmpDate = _cursor.getString(_cursorIndexOfDate);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final boolean _tmpRequiresOffline;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfRequiresOffline);
            _tmpRequiresOffline = _tmp_1 != 0;
            final String _tmpCategory;
            _tmpCategory = _cursor.getString(_cursorIndexOfCategory);
            final int _tmpPenaltyMinutesPerInfraction;
            _tmpPenaltyMinutesPerInfraction = _cursor.getInt(_cursorIndexOfPenaltyMinutesPerInfraction);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final Long _tmpClosedAt;
            if (_cursor.isNull(_cursorIndexOfClosedAt)) {
              _tmpClosedAt = null;
            } else {
              _tmpClosedAt = _cursor.getLong(_cursorIndexOfClosedAt);
            }
            _item = new ActivityEntity(_tmpId,_tmpUserId,_tmpTitle,_tmpTargetSeconds,_tmpElapsedSeconds,_tmpPenaltySeconds,_tmpIsCompleted,_tmpDate,_tmpCreatedAt,_tmpRequiresOffline,_tmpCategory,_tmpPenaltyMinutesPerInfraction,_tmpStatus,_tmpClosedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getAllActivitiesForUserSync(final long userId,
      final Continuation<? super List<ActivityEntity>> $completion) {
    final String _sql = "SELECT * FROM activities WHERE userId = ? ORDER BY date ASC, id ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, userId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<ActivityEntity>>() {
      @Override
      @NonNull
      public List<ActivityEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfTargetSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "targetSeconds");
          final int _cursorIndexOfElapsedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "elapsedSeconds");
          final int _cursorIndexOfPenaltySeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltySeconds");
          final int _cursorIndexOfIsCompleted = CursorUtil.getColumnIndexOrThrow(_cursor, "isCompleted");
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfRequiresOffline = CursorUtil.getColumnIndexOrThrow(_cursor, "requiresOffline");
          final int _cursorIndexOfCategory = CursorUtil.getColumnIndexOrThrow(_cursor, "category");
          final int _cursorIndexOfPenaltyMinutesPerInfraction = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltyMinutesPerInfraction");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfClosedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "closedAt");
          final List<ActivityEntity> _result = new ArrayList<ActivityEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ActivityEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final long _tmpTargetSeconds;
            _tmpTargetSeconds = _cursor.getLong(_cursorIndexOfTargetSeconds);
            final long _tmpElapsedSeconds;
            _tmpElapsedSeconds = _cursor.getLong(_cursorIndexOfElapsedSeconds);
            final long _tmpPenaltySeconds;
            _tmpPenaltySeconds = _cursor.getLong(_cursorIndexOfPenaltySeconds);
            final boolean _tmpIsCompleted;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsCompleted);
            _tmpIsCompleted = _tmp != 0;
            final String _tmpDate;
            _tmpDate = _cursor.getString(_cursorIndexOfDate);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final boolean _tmpRequiresOffline;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfRequiresOffline);
            _tmpRequiresOffline = _tmp_1 != 0;
            final String _tmpCategory;
            _tmpCategory = _cursor.getString(_cursorIndexOfCategory);
            final int _tmpPenaltyMinutesPerInfraction;
            _tmpPenaltyMinutesPerInfraction = _cursor.getInt(_cursorIndexOfPenaltyMinutesPerInfraction);
            final String _tmpStatus;
            _tmpStatus = _cursor.getString(_cursorIndexOfStatus);
            final Long _tmpClosedAt;
            if (_cursor.isNull(_cursorIndexOfClosedAt)) {
              _tmpClosedAt = null;
            } else {
              _tmpClosedAt = _cursor.getLong(_cursorIndexOfClosedAt);
            }
            _item = new ActivityEntity(_tmpId,_tmpUserId,_tmpTitle,_tmpTargetSeconds,_tmpElapsedSeconds,_tmpPenaltySeconds,_tmpIsCompleted,_tmpDate,_tmpCreatedAt,_tmpRequiresOffline,_tmpCategory,_tmpPenaltyMinutesPerInfraction,_tmpStatus,_tmpClosedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
