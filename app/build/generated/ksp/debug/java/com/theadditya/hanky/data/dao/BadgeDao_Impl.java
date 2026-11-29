package com.theadditya.hanky.data.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.room.util.StringUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.theadditya.hanky.data.model.BadgeEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.StringBuilder;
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
public final class BadgeDao_Impl implements BadgeDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<BadgeEntity> __insertionAdapterOfBadgeEntity;

  private final SharedSQLiteStatement __preparedStmtOfMarkAllSeen;

  public BadgeDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfBadgeEntity = new EntityInsertionAdapter<BadgeEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR IGNORE INTO `user_badges` (`userId`,`badgeId`,`unlockedAt`,`snapshotText`,`isSeen`,`isNotified`) VALUES (?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final BadgeEntity entity) {
        statement.bindLong(1, entity.getUserId());
        statement.bindString(2, entity.getBadgeId());
        statement.bindLong(3, entity.getUnlockedAt());
        statement.bindString(4, entity.getSnapshotText());
        final int _tmp = entity.isSeen() ? 1 : 0;
        statement.bindLong(5, _tmp);
        final int _tmp_1 = entity.isNotified() ? 1 : 0;
        statement.bindLong(6, _tmp_1);
      }
    };
    this.__preparedStmtOfMarkAllSeen = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE user_badges SET isSeen = 1 WHERE userId = ? AND isSeen = 0";
        return _query;
      }
    };
  }

  @Override
  public Object insertOrIgnore(final List<BadgeEntity> badges,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfBadgeEntity.insert(badges);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object markAllSeen(final long userId, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkAllSeen.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, userId);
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
          __preparedStmtOfMarkAllSeen.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<BadgeEntity>> getBadgesForUser(final long userId) {
    final String _sql = "SELECT * FROM user_badges WHERE userId = ? ORDER BY unlockedAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, userId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"user_badges"}, new Callable<List<BadgeEntity>>() {
      @Override
      @NonNull
      public List<BadgeEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfBadgeId = CursorUtil.getColumnIndexOrThrow(_cursor, "badgeId");
          final int _cursorIndexOfUnlockedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "unlockedAt");
          final int _cursorIndexOfSnapshotText = CursorUtil.getColumnIndexOrThrow(_cursor, "snapshotText");
          final int _cursorIndexOfIsSeen = CursorUtil.getColumnIndexOrThrow(_cursor, "isSeen");
          final int _cursorIndexOfIsNotified = CursorUtil.getColumnIndexOrThrow(_cursor, "isNotified");
          final List<BadgeEntity> _result = new ArrayList<BadgeEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BadgeEntity _item;
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final String _tmpBadgeId;
            _tmpBadgeId = _cursor.getString(_cursorIndexOfBadgeId);
            final long _tmpUnlockedAt;
            _tmpUnlockedAt = _cursor.getLong(_cursorIndexOfUnlockedAt);
            final String _tmpSnapshotText;
            _tmpSnapshotText = _cursor.getString(_cursorIndexOfSnapshotText);
            final boolean _tmpIsSeen;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsSeen);
            _tmpIsSeen = _tmp != 0;
            final boolean _tmpIsNotified;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsNotified);
            _tmpIsNotified = _tmp_1 != 0;
            _item = new BadgeEntity(_tmpUserId,_tmpBadgeId,_tmpUnlockedAt,_tmpSnapshotText,_tmpIsSeen,_tmpIsNotified);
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
  public Object getBadgesForUserSync(final long userId,
      final Continuation<? super List<BadgeEntity>> $completion) {
    final String _sql = "SELECT * FROM user_badges WHERE userId = ? ORDER BY unlockedAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, userId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<BadgeEntity>>() {
      @Override
      @NonNull
      public List<BadgeEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfUserId = CursorUtil.getColumnIndexOrThrow(_cursor, "userId");
          final int _cursorIndexOfBadgeId = CursorUtil.getColumnIndexOrThrow(_cursor, "badgeId");
          final int _cursorIndexOfUnlockedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "unlockedAt");
          final int _cursorIndexOfSnapshotText = CursorUtil.getColumnIndexOrThrow(_cursor, "snapshotText");
          final int _cursorIndexOfIsSeen = CursorUtil.getColumnIndexOrThrow(_cursor, "isSeen");
          final int _cursorIndexOfIsNotified = CursorUtil.getColumnIndexOrThrow(_cursor, "isNotified");
          final List<BadgeEntity> _result = new ArrayList<BadgeEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BadgeEntity _item;
            final long _tmpUserId;
            _tmpUserId = _cursor.getLong(_cursorIndexOfUserId);
            final String _tmpBadgeId;
            _tmpBadgeId = _cursor.getString(_cursorIndexOfBadgeId);
            final long _tmpUnlockedAt;
            _tmpUnlockedAt = _cursor.getLong(_cursorIndexOfUnlockedAt);
            final String _tmpSnapshotText;
            _tmpSnapshotText = _cursor.getString(_cursorIndexOfSnapshotText);
            final boolean _tmpIsSeen;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsSeen);
            _tmpIsSeen = _tmp != 0;
            final boolean _tmpIsNotified;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsNotified);
            _tmpIsNotified = _tmp_1 != 0;
            _item = new BadgeEntity(_tmpUserId,_tmpBadgeId,_tmpUnlockedAt,_tmpSnapshotText,_tmpIsSeen,_tmpIsNotified);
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
  public Object markNotified(final long userId, final List<String> badgeIds,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final StringBuilder _stringBuilder = StringUtil.newStringBuilder();
        _stringBuilder.append("UPDATE user_badges SET isNotified = 1 WHERE userId = ");
        _stringBuilder.append("?");
        _stringBuilder.append(" AND badgeId IN (");
        final int _inputSize = badgeIds.size();
        StringUtil.appendPlaceholders(_stringBuilder, _inputSize);
        _stringBuilder.append(")");
        final String _sql = _stringBuilder.toString();
        final SupportSQLiteStatement _stmt = __db.compileStatement(_sql);
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, userId);
        _argIndex = 2;
        for (String _item : badgeIds) {
          _stmt.bindString(_argIndex, _item);
          _argIndex++;
        }
        __db.beginTransaction();
        try {
          _stmt.executeUpdateDelete();
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
