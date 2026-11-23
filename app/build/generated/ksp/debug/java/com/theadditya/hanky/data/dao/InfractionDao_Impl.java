package com.theadditya.hanky.data.dao;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.theadditya.hanky.data.model.InfractionEntity;
import java.lang.Class;
import java.lang.Exception;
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
public final class InfractionDao_Impl implements InfractionDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<InfractionEntity> __insertionAdapterOfInfractionEntity;

  public InfractionDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfInfractionEntity = new EntityInsertionAdapter<InfractionEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `infractions` (`id`,`userId`,`activityId`,`activityTitle`,`packageName`,`timestamp`,`penaltyMinutesAdded`) VALUES (nullif(?, 0),?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final InfractionEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getUserId());
        statement.bindLong(3, entity.getActivityId());
        statement.bindString(4, entity.getActivityTitle());
        statement.bindString(5, entity.getPackageName());
        statement.bindLong(6, entity.getTimestamp());
        statement.bindLong(7, entity.getPenaltyMinutesAdded());
      }
    };
  }

  @Override
  public Object insert(final InfractionEntity infraction,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfInfractionEntity.insert(infraction);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<InfractionEntity>> getInfractionsForActivity(final long activityId,
      final long userId) {
    final String _sql = "SELECT * FROM infractions WHERE activityId = ? AND userId = ? ORDER BY timestamp DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, activityId);
    _argIndex = 2;
    _statement.bindLong(_argIndex, userId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"infractions"}, new Callable<List<InfractionEntity>>() {
      @Override
      @NonNull
      public List<InfractionEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfActivityId = CursorUtil.getColumnIndexOrThrow(_cursor, "activityId");
          final int _cursorIndexOfActivityTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "activityTitle");
          final int _cursorIndexOfPackageName = CursorUtil.getColumnIndexOrThrow(_cursor, "packageName");
          final int _cursorIndexOfTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "timestamp");
          final int _cursorIndexOfPenaltyMinutesAdded = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltyMinutesAdded");
          final List<InfractionEntity> _result = new ArrayList<InfractionEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final InfractionEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final long _tmpActivityId;
            _tmpActivityId = _cursor.getLong(_cursorIndexOfActivityId);
            final String _tmpActivityTitle;
            _tmpActivityTitle = _cursor.getString(_cursorIndexOfActivityTitle);
            final String _tmpPackageName;
            _tmpPackageName = _cursor.getString(_cursorIndexOfPackageName);
            final long _tmpTimestamp;
            _tmpTimestamp = _cursor.getLong(_cursorIndexOfTimestamp);
            final int _tmpPenaltyMinutesAdded;
            _tmpPenaltyMinutesAdded = _cursor.getInt(_cursorIndexOfPenaltyMinutesAdded);
            _item = new InfractionEntity(_tmpId,_tmpUserId,_tmpActivityId,_tmpActivityTitle,_tmpPackageName,_tmpTimestamp,_tmpPenaltyMinutesAdded);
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
  public Flow<List<InfractionEntity>> getAllInfractions(final long userId) {
    final String _sql = "SELECT * FROM infractions WHERE userId = ? ORDER BY timestamp DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, userId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"infractions"}, new Callable<List<InfractionEntity>>() {
      @Override
      @NonNull
      public List<InfractionEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfActivityId = CursorUtil.getColumnIndexOrThrow(_cursor, "activityId");
          final int _cursorIndexOfActivityTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "activityTitle");
          final int _cursorIndexOfPackageName = CursorUtil.getColumnIndexOrThrow(_cursor, "packageName");
          final int _cursorIndexOfTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "timestamp");
          final int _cursorIndexOfPenaltyMinutesAdded = CursorUtil.getColumnIndexOrThrow(_cursor, "penaltyMinutesAdded");
          final List<InfractionEntity> _result = new ArrayList<InfractionEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final InfractionEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final long _tmpActivityId;
            _tmpActivityId = _cursor.getLong(_cursorIndexOfActivityId);
            final String _tmpActivityTitle;
            _tmpActivityTitle = _cursor.getString(_cursorIndexOfActivityTitle);
            final String _tmpPackageName;
            _tmpPackageName = _cursor.getString(_cursorIndexOfPackageName);
            final long _tmpTimestamp;
            _tmpTimestamp = _cursor.getLong(_cursorIndexOfTimestamp);
            final int _tmpPenaltyMinutesAdded;
            _tmpPenaltyMinutesAdded = _cursor.getInt(_cursorIndexOfPenaltyMinutesAdded);
            _item = new InfractionEntity(_tmpId,_tmpUserId,_tmpActivityId,_tmpActivityTitle,_tmpPackageName,_tmpTimestamp,_tmpPenaltyMinutesAdded);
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
