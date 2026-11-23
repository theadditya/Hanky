package com.theadditya.hanky.data.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.theadditya.hanky.data.model.DailyRecordEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Integer;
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
public final class DailyRecordDao_Impl implements DailyRecordDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<DailyRecordEntity> __insertionAdapterOfDailyRecordEntity;

  public DailyRecordDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfDailyRecordEntity = new EntityInsertionAdapter<DailyRecordEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `daily_records` (`date`,`userId`,`totalTargetSeconds`,`totalElapsedSeconds`,`isStreakMaintained`,`activityCount`) VALUES (?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final DailyRecordEntity entity) {
        statement.bindString(1, entity.getDate());
        statement.bindLong(2, entity.getUserId());
        statement.bindLong(3, entity.getTotalTargetSeconds());
        statement.bindLong(4, entity.getTotalElapsedSeconds());
        final int _tmp = entity.isStreakMaintained() ? 1 : 0;
        statement.bindLong(5, _tmp);
        statement.bindLong(6, entity.getActivityCount());
      }
    };
  }

  @Override
  public Object insertOrUpdate(final DailyRecordEntity record,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfDailyRecordEntity.insert(record);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<DailyRecordEntity>> getAllRecords(final long userId) {
    final String _sql = "SELECT * FROM daily_records WHERE userId = ? ORDER BY date DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, userId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"daily_records"}, new Callable<List<DailyRecordEntity>>() {
      @Override
      @NonNull
      public List<DailyRecordEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfTotalTargetSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "totalTargetSeconds");
          final int _cursorIndexOfTotalElapsedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "totalElapsedSeconds");
          final int _cursorIndexOfIsStreakMaintained = CursorUtil.getColumnIndexOrThrow(_cursor, "isStreakMaintained");
          final int _cursorIndexOfActivityCount = CursorUtil.getColumnIndexOrThrow(_cursor, "activityCount");
          final List<DailyRecordEntity> _result = new ArrayList<DailyRecordEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final DailyRecordEntity _item;
            final String _tmpDate;
            _tmpDate = _cursor.getString(_cursorIndexOfDate);
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final long _tmpTotalTargetSeconds;
            _tmpTotalTargetSeconds = _cursor.getLong(_cursorIndexOfTotalTargetSeconds);
            final long _tmpTotalElapsedSeconds;
            _tmpTotalElapsedSeconds = _cursor.getLong(_cursorIndexOfTotalElapsedSeconds);
            final boolean _tmpIsStreakMaintained;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsStreakMaintained);
            _tmpIsStreakMaintained = _tmp != 0;
            final int _tmpActivityCount;
            _tmpActivityCount = _cursor.getInt(_cursorIndexOfActivityCount);
            _item = new DailyRecordEntity(_tmpDate,_tmpUserId,_tmpTotalTargetSeconds,_tmpTotalElapsedSeconds,_tmpIsStreakMaintained,_tmpActivityCount);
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
  public Object getRecordForDate(final String date, final long userId,
      final Continuation<? super DailyRecordEntity> $completion) {
    final String _sql = "SELECT * FROM daily_records WHERE date = ? AND userId = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, date);
    _argIndex = 2;
    _statement.bindLong(_argIndex, userId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<DailyRecordEntity>() {
      @Override
      @Nullable
      public DailyRecordEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfDate = CursorUtil.getColumnIndexOrThrow(_cursor, "date");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfTotalTargetSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "totalTargetSeconds");
          final int _cursorIndexOfTotalElapsedSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "totalElapsedSeconds");
          final int _cursorIndexOfIsStreakMaintained = CursorUtil.getColumnIndexOrThrow(_cursor, "isStreakMaintained");
          final int _cursorIndexOfActivityCount = CursorUtil.getColumnIndexOrThrow(_cursor, "activityCount");
          final DailyRecordEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpDate;
            _tmpDate = _cursor.getString(_cursorIndexOfDate);
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final long _tmpTotalTargetSeconds;
            _tmpTotalTargetSeconds = _cursor.getLong(_cursorIndexOfTotalTargetSeconds);
            final long _tmpTotalElapsedSeconds;
            _tmpTotalElapsedSeconds = _cursor.getLong(_cursorIndexOfTotalElapsedSeconds);
            final boolean _tmpIsStreakMaintained;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsStreakMaintained);
            _tmpIsStreakMaintained = _tmp != 0;
            final int _tmpActivityCount;
            _tmpActivityCount = _cursor.getInt(_cursorIndexOfActivityCount);
            _result = new DailyRecordEntity(_tmpDate,_tmpUserId,_tmpTotalTargetSeconds,_tmpTotalElapsedSeconds,_tmpIsStreakMaintained,_tmpActivityCount);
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
  public Flow<Integer> getTotalSuccessfulDays(final long userId) {
    final String _sql = "SELECT COUNT(*) FROM daily_records WHERE isStreakMaintained = 1 AND userId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, userId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"daily_records"}, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Integer _result;
          if (_cursor.moveToFirst()) {
            final int _tmp;
            _tmp = _cursor.getInt(0);
            _result = _tmp;
          } else {
            _result = 0;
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
