package com.theadditya.hanky.data.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.theadditya.hanky.data.model.UserEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Integer;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class UserDao_Impl implements UserDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<UserEntity> __insertionAdapterOfUserEntity;

  private final EntityDeletionOrUpdateAdapter<UserEntity> __updateAdapterOfUserEntity;

  private final SharedSQLiteStatement __preparedStmtOfUpdateStreak;

  public UserDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfUserEntity = new EntityInsertionAdapter<UserEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `users` (`id`,`email`,`username`,`passwordHash`,`profilePictureUri`,`pronouns`,`age`,`bio`,`primaryGoal`,`dailyTargetHours`,`accountabilityPartnerEmail`,`currentStreak`,`longestStreak`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final UserEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getEmail());
        statement.bindString(3, entity.getUsername());
        statement.bindString(4, entity.getPasswordHash());
        if (entity.getProfilePictureUri() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getProfilePictureUri());
        }
        statement.bindString(6, entity.getPronouns());
        statement.bindLong(7, entity.getAge());
        statement.bindString(8, entity.getBio());
        statement.bindString(9, entity.getPrimaryGoal());
        statement.bindDouble(10, entity.getDailyTargetHours());
        statement.bindString(11, entity.getAccountabilityPartnerEmail());
        statement.bindLong(12, entity.getCurrentStreak());
        statement.bindLong(13, entity.getLongestStreak());
        statement.bindLong(14, entity.getCreatedAt());
      }
    };
    this.__updateAdapterOfUserEntity = new EntityDeletionOrUpdateAdapter<UserEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `users` SET `id` = ?,`email` = ?,`username` = ?,`passwordHash` = ?,`profilePictureUri` = ?,`pronouns` = ?,`age` = ?,`bio` = ?,`primaryGoal` = ?,`dailyTargetHours` = ?,`accountabilityPartnerEmail` = ?,`currentStreak` = ?,`longestStreak` = ?,`createdAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final UserEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getEmail());
        statement.bindString(3, entity.getUsername());
        statement.bindString(4, entity.getPasswordHash());
        if (entity.getProfilePictureUri() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getProfilePictureUri());
        }
        statement.bindString(6, entity.getPronouns());
        statement.bindLong(7, entity.getAge());
        statement.bindString(8, entity.getBio());
        statement.bindString(9, entity.getPrimaryGoal());
        statement.bindDouble(10, entity.getDailyTargetHours());
        statement.bindString(11, entity.getAccountabilityPartnerEmail());
        statement.bindLong(12, entity.getCurrentStreak());
        statement.bindLong(13, entity.getLongestStreak());
        statement.bindLong(14, entity.getCreatedAt());
        statement.bindLong(15, entity.getId());
      }
    };
    this.__preparedStmtOfUpdateStreak = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE users SET currentStreak = ?, longestStreak = MAX(longestStreak, ?) WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final UserEntity user, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfUserEntity.insertAndReturnId(user);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final UserEntity user, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfUserEntity.handle(user);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateStreak(final long userId, final int streak,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateStreak.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, streak);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, streak);
        _argIndex = 3;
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
          __preparedStmtOfUpdateStreak.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object getUserByEmail(final String email,
      final Continuation<? super UserEntity> $completion) {
    final String _sql = "SELECT * FROM users WHERE LOWER(email) = LOWER(?) LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, email);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<UserEntity>() {
      @Override
      @Nullable
      public UserEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "email");
          final int _cursorIndexOfUsername = CursorUtil.getColumnIndexOrThrow(_cursor, "username");
          final int _cursorIndexOfPasswordHash = CursorUtil.getColumnIndexOrThrow(_cursor, "passwordHash");
          final int _cursorIndexOfProfilePictureUri = CursorUtil.getColumnIndexOrThrow(_cursor, "profilePictureUri");
          final int _cursorIndexOfPronouns = CursorUtil.getColumnIndexOrThrow(_cursor, "pronouns");
          final int _cursorIndexOfAge = CursorUtil.getColumnIndexOrThrow(_cursor, "age");
          final int _cursorIndexOfBio = CursorUtil.getColumnIndexOrThrow(_cursor, "bio");
          final int _cursorIndexOfPrimaryGoal = CursorUtil.getColumnIndexOrThrow(_cursor, "primaryGoal");
          final int _cursorIndexOfDailyTargetHours = CursorUtil.getColumnIndexOrThrow(_cursor, "dailyTargetHours");
          final int _cursorIndexOfAccountabilityPartnerEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "accountabilityPartnerEmail");
          final int _cursorIndexOfCurrentStreak = CursorUtil.getColumnIndexOrThrow(_cursor, "currentStreak");
          final int _cursorIndexOfLongestStreak = CursorUtil.getColumnIndexOrThrow(_cursor, "longestStreak");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final UserEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpEmail;
            _tmpEmail = _cursor.getString(_cursorIndexOfEmail);
            final String _tmpUsername;
            _tmpUsername = _cursor.getString(_cursorIndexOfUsername);
            final String _tmpPasswordHash;
            _tmpPasswordHash = _cursor.getString(_cursorIndexOfPasswordHash);
            final String _tmpProfilePictureUri;
            if (_cursor.isNull(_cursorIndexOfProfilePictureUri)) {
              _tmpProfilePictureUri = null;
            } else {
              _tmpProfilePictureUri = _cursor.getString(_cursorIndexOfProfilePictureUri);
            }
            final String _tmpPronouns;
            _tmpPronouns = _cursor.getString(_cursorIndexOfPronouns);
            final int _tmpAge;
            _tmpAge = _cursor.getInt(_cursorIndexOfAge);
            final String _tmpBio;
            _tmpBio = _cursor.getString(_cursorIndexOfBio);
            final String _tmpPrimaryGoal;
            _tmpPrimaryGoal = _cursor.getString(_cursorIndexOfPrimaryGoal);
            final float _tmpDailyTargetHours;
            _tmpDailyTargetHours = _cursor.getFloat(_cursorIndexOfDailyTargetHours);
            final String _tmpAccountabilityPartnerEmail;
            _tmpAccountabilityPartnerEmail = _cursor.getString(_cursorIndexOfAccountabilityPartnerEmail);
            final int _tmpCurrentStreak;
            _tmpCurrentStreak = _cursor.getInt(_cursorIndexOfCurrentStreak);
            final int _tmpLongestStreak;
            _tmpLongestStreak = _cursor.getInt(_cursorIndexOfLongestStreak);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _result = new UserEntity(_tmpId,_tmpEmail,_tmpUsername,_tmpPasswordHash,_tmpProfilePictureUri,_tmpPronouns,_tmpAge,_tmpBio,_tmpPrimaryGoal,_tmpDailyTargetHours,_tmpAccountabilityPartnerEmail,_tmpCurrentStreak,_tmpLongestStreak,_tmpCreatedAt);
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
  public Object getUserByUsername(final String username,
      final Continuation<? super UserEntity> $completion) {
    final String _sql = "SELECT * FROM users WHERE LOWER(username) = LOWER(?) LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, username);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<UserEntity>() {
      @Override
      @Nullable
      public UserEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "email");
          final int _cursorIndexOfUsername = CursorUtil.getColumnIndexOrThrow(_cursor, "username");
          final int _cursorIndexOfPasswordHash = CursorUtil.getColumnIndexOrThrow(_cursor, "passwordHash");
          final int _cursorIndexOfProfilePictureUri = CursorUtil.getColumnIndexOrThrow(_cursor, "profilePictureUri");
          final int _cursorIndexOfPronouns = CursorUtil.getColumnIndexOrThrow(_cursor, "pronouns");
          final int _cursorIndexOfAge = CursorUtil.getColumnIndexOrThrow(_cursor, "age");
          final int _cursorIndexOfBio = CursorUtil.getColumnIndexOrThrow(_cursor, "bio");
          final int _cursorIndexOfPrimaryGoal = CursorUtil.getColumnIndexOrThrow(_cursor, "primaryGoal");
          final int _cursorIndexOfDailyTargetHours = CursorUtil.getColumnIndexOrThrow(_cursor, "dailyTargetHours");
          final int _cursorIndexOfAccountabilityPartnerEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "accountabilityPartnerEmail");
          final int _cursorIndexOfCurrentStreak = CursorUtil.getColumnIndexOrThrow(_cursor, "currentStreak");
          final int _cursorIndexOfLongestStreak = CursorUtil.getColumnIndexOrThrow(_cursor, "longestStreak");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final UserEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpEmail;
            _tmpEmail = _cursor.getString(_cursorIndexOfEmail);
            final String _tmpUsername;
            _tmpUsername = _cursor.getString(_cursorIndexOfUsername);
            final String _tmpPasswordHash;
            _tmpPasswordHash = _cursor.getString(_cursorIndexOfPasswordHash);
            final String _tmpProfilePictureUri;
            if (_cursor.isNull(_cursorIndexOfProfilePictureUri)) {
              _tmpProfilePictureUri = null;
            } else {
              _tmpProfilePictureUri = _cursor.getString(_cursorIndexOfProfilePictureUri);
            }
            final String _tmpPronouns;
            _tmpPronouns = _cursor.getString(_cursorIndexOfPronouns);
            final int _tmpAge;
            _tmpAge = _cursor.getInt(_cursorIndexOfAge);
            final String _tmpBio;
            _tmpBio = _cursor.getString(_cursorIndexOfBio);
            final String _tmpPrimaryGoal;
            _tmpPrimaryGoal = _cursor.getString(_cursorIndexOfPrimaryGoal);
            final float _tmpDailyTargetHours;
            _tmpDailyTargetHours = _cursor.getFloat(_cursorIndexOfDailyTargetHours);
            final String _tmpAccountabilityPartnerEmail;
            _tmpAccountabilityPartnerEmail = _cursor.getString(_cursorIndexOfAccountabilityPartnerEmail);
            final int _tmpCurrentStreak;
            _tmpCurrentStreak = _cursor.getInt(_cursorIndexOfCurrentStreak);
            final int _tmpLongestStreak;
            _tmpLongestStreak = _cursor.getInt(_cursorIndexOfLongestStreak);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _result = new UserEntity(_tmpId,_tmpEmail,_tmpUsername,_tmpPasswordHash,_tmpProfilePictureUri,_tmpPronouns,_tmpAge,_tmpBio,_tmpPrimaryGoal,_tmpDailyTargetHours,_tmpAccountabilityPartnerEmail,_tmpCurrentStreak,_tmpLongestStreak,_tmpCreatedAt);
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
  public Object getUserByIdentifier(final String identifier,
      final Continuation<? super UserEntity> $completion) {
    final String _sql = "SELECT * FROM users WHERE LOWER(email) = LOWER(?) OR LOWER(username) = LOWER(?) LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, identifier);
    _argIndex = 2;
    _statement.bindString(_argIndex, identifier);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<UserEntity>() {
      @Override
      @Nullable
      public UserEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "email");
          final int _cursorIndexOfUsername = CursorUtil.getColumnIndexOrThrow(_cursor, "username");
          final int _cursorIndexOfPasswordHash = CursorUtil.getColumnIndexOrThrow(_cursor, "passwordHash");
          final int _cursorIndexOfProfilePictureUri = CursorUtil.getColumnIndexOrThrow(_cursor, "profilePictureUri");
          final int _cursorIndexOfPronouns = CursorUtil.getColumnIndexOrThrow(_cursor, "pronouns");
          final int _cursorIndexOfAge = CursorUtil.getColumnIndexOrThrow(_cursor, "age");
          final int _cursorIndexOfBio = CursorUtil.getColumnIndexOrThrow(_cursor, "bio");
          final int _cursorIndexOfPrimaryGoal = CursorUtil.getColumnIndexOrThrow(_cursor, "primaryGoal");
          final int _cursorIndexOfDailyTargetHours = CursorUtil.getColumnIndexOrThrow(_cursor, "dailyTargetHours");
          final int _cursorIndexOfAccountabilityPartnerEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "accountabilityPartnerEmail");
          final int _cursorIndexOfCurrentStreak = CursorUtil.getColumnIndexOrThrow(_cursor, "currentStreak");
          final int _cursorIndexOfLongestStreak = CursorUtil.getColumnIndexOrThrow(_cursor, "longestStreak");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final UserEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpEmail;
            _tmpEmail = _cursor.getString(_cursorIndexOfEmail);
            final String _tmpUsername;
            _tmpUsername = _cursor.getString(_cursorIndexOfUsername);
            final String _tmpPasswordHash;
            _tmpPasswordHash = _cursor.getString(_cursorIndexOfPasswordHash);
            final String _tmpProfilePictureUri;
            if (_cursor.isNull(_cursorIndexOfProfilePictureUri)) {
              _tmpProfilePictureUri = null;
            } else {
              _tmpProfilePictureUri = _cursor.getString(_cursorIndexOfProfilePictureUri);
            }
            final String _tmpPronouns;
            _tmpPronouns = _cursor.getString(_cursorIndexOfPronouns);
            final int _tmpAge;
            _tmpAge = _cursor.getInt(_cursorIndexOfAge);
            final String _tmpBio;
            _tmpBio = _cursor.getString(_cursorIndexOfBio);
            final String _tmpPrimaryGoal;
            _tmpPrimaryGoal = _cursor.getString(_cursorIndexOfPrimaryGoal);
            final float _tmpDailyTargetHours;
            _tmpDailyTargetHours = _cursor.getFloat(_cursorIndexOfDailyTargetHours);
            final String _tmpAccountabilityPartnerEmail;
            _tmpAccountabilityPartnerEmail = _cursor.getString(_cursorIndexOfAccountabilityPartnerEmail);
            final int _tmpCurrentStreak;
            _tmpCurrentStreak = _cursor.getInt(_cursorIndexOfCurrentStreak);
            final int _tmpLongestStreak;
            _tmpLongestStreak = _cursor.getInt(_cursorIndexOfLongestStreak);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _result = new UserEntity(_tmpId,_tmpEmail,_tmpUsername,_tmpPasswordHash,_tmpProfilePictureUri,_tmpPronouns,_tmpAge,_tmpBio,_tmpPrimaryGoal,_tmpDailyTargetHours,_tmpAccountabilityPartnerEmail,_tmpCurrentStreak,_tmpLongestStreak,_tmpCreatedAt);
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
  public Flow<UserEntity> getUserById(final long id) {
    final String _sql = "SELECT * FROM users WHERE id = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"users"}, new Callable<UserEntity>() {
      @Override
      @Nullable
      public UserEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "email");
          final int _cursorIndexOfUsername = CursorUtil.getColumnIndexOrThrow(_cursor, "username");
          final int _cursorIndexOfPasswordHash = CursorUtil.getColumnIndexOrThrow(_cursor, "passwordHash");
          final int _cursorIndexOfProfilePictureUri = CursorUtil.getColumnIndexOrThrow(_cursor, "profilePictureUri");
          final int _cursorIndexOfPronouns = CursorUtil.getColumnIndexOrThrow(_cursor, "pronouns");
          final int _cursorIndexOfAge = CursorUtil.getColumnIndexOrThrow(_cursor, "age");
          final int _cursorIndexOfBio = CursorUtil.getColumnIndexOrThrow(_cursor, "bio");
          final int _cursorIndexOfPrimaryGoal = CursorUtil.getColumnIndexOrThrow(_cursor, "primaryGoal");
          final int _cursorIndexOfDailyTargetHours = CursorUtil.getColumnIndexOrThrow(_cursor, "dailyTargetHours");
          final int _cursorIndexOfAccountabilityPartnerEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "accountabilityPartnerEmail");
          final int _cursorIndexOfCurrentStreak = CursorUtil.getColumnIndexOrThrow(_cursor, "currentStreak");
          final int _cursorIndexOfLongestStreak = CursorUtil.getColumnIndexOrThrow(_cursor, "longestStreak");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final UserEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpEmail;
            _tmpEmail = _cursor.getString(_cursorIndexOfEmail);
            final String _tmpUsername;
            _tmpUsername = _cursor.getString(_cursorIndexOfUsername);
            final String _tmpPasswordHash;
            _tmpPasswordHash = _cursor.getString(_cursorIndexOfPasswordHash);
            final String _tmpProfilePictureUri;
            if (_cursor.isNull(_cursorIndexOfProfilePictureUri)) {
              _tmpProfilePictureUri = null;
            } else {
              _tmpProfilePictureUri = _cursor.getString(_cursorIndexOfProfilePictureUri);
            }
            final String _tmpPronouns;
            _tmpPronouns = _cursor.getString(_cursorIndexOfPronouns);
            final int _tmpAge;
            _tmpAge = _cursor.getInt(_cursorIndexOfAge);
            final String _tmpBio;
            _tmpBio = _cursor.getString(_cursorIndexOfBio);
            final String _tmpPrimaryGoal;
            _tmpPrimaryGoal = _cursor.getString(_cursorIndexOfPrimaryGoal);
            final float _tmpDailyTargetHours;
            _tmpDailyTargetHours = _cursor.getFloat(_cursorIndexOfDailyTargetHours);
            final String _tmpAccountabilityPartnerEmail;
            _tmpAccountabilityPartnerEmail = _cursor.getString(_cursorIndexOfAccountabilityPartnerEmail);
            final int _tmpCurrentStreak;
            _tmpCurrentStreak = _cursor.getInt(_cursorIndexOfCurrentStreak);
            final int _tmpLongestStreak;
            _tmpLongestStreak = _cursor.getInt(_cursorIndexOfLongestStreak);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _result = new UserEntity(_tmpId,_tmpEmail,_tmpUsername,_tmpPasswordHash,_tmpProfilePictureUri,_tmpPronouns,_tmpAge,_tmpBio,_tmpPrimaryGoal,_tmpDailyTargetHours,_tmpAccountabilityPartnerEmail,_tmpCurrentStreak,_tmpLongestStreak,_tmpCreatedAt);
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
  public Object getUserByIdSync(final long id, final Continuation<? super UserEntity> $completion) {
    final String _sql = "SELECT * FROM users WHERE id = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<UserEntity>() {
      @Override
      @Nullable
      public UserEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "email");
          final int _cursorIndexOfUsername = CursorUtil.getColumnIndexOrThrow(_cursor, "username");
          final int _cursorIndexOfPasswordHash = CursorUtil.getColumnIndexOrThrow(_cursor, "passwordHash");
          final int _cursorIndexOfProfilePictureUri = CursorUtil.getColumnIndexOrThrow(_cursor, "profilePictureUri");
          final int _cursorIndexOfPronouns = CursorUtil.getColumnIndexOrThrow(_cursor, "pronouns");
          final int _cursorIndexOfAge = CursorUtil.getColumnIndexOrThrow(_cursor, "age");
          final int _cursorIndexOfBio = CursorUtil.getColumnIndexOrThrow(_cursor, "bio");
          final int _cursorIndexOfPrimaryGoal = CursorUtil.getColumnIndexOrThrow(_cursor, "primaryGoal");
          final int _cursorIndexOfDailyTargetHours = CursorUtil.getColumnIndexOrThrow(_cursor, "dailyTargetHours");
          final int _cursorIndexOfAccountabilityPartnerEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "accountabilityPartnerEmail");
          final int _cursorIndexOfCurrentStreak = CursorUtil.getColumnIndexOrThrow(_cursor, "currentStreak");
          final int _cursorIndexOfLongestStreak = CursorUtil.getColumnIndexOrThrow(_cursor, "longestStreak");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final UserEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpEmail;
            _tmpEmail = _cursor.getString(_cursorIndexOfEmail);
            final String _tmpUsername;
            _tmpUsername = _cursor.getString(_cursorIndexOfUsername);
            final String _tmpPasswordHash;
            _tmpPasswordHash = _cursor.getString(_cursorIndexOfPasswordHash);
            final String _tmpProfilePictureUri;
            if (_cursor.isNull(_cursorIndexOfProfilePictureUri)) {
              _tmpProfilePictureUri = null;
            } else {
              _tmpProfilePictureUri = _cursor.getString(_cursorIndexOfProfilePictureUri);
            }
            final String _tmpPronouns;
            _tmpPronouns = _cursor.getString(_cursorIndexOfPronouns);
            final int _tmpAge;
            _tmpAge = _cursor.getInt(_cursorIndexOfAge);
            final String _tmpBio;
            _tmpBio = _cursor.getString(_cursorIndexOfBio);
            final String _tmpPrimaryGoal;
            _tmpPrimaryGoal = _cursor.getString(_cursorIndexOfPrimaryGoal);
            final float _tmpDailyTargetHours;
            _tmpDailyTargetHours = _cursor.getFloat(_cursorIndexOfDailyTargetHours);
            final String _tmpAccountabilityPartnerEmail;
            _tmpAccountabilityPartnerEmail = _cursor.getString(_cursorIndexOfAccountabilityPartnerEmail);
            final int _tmpCurrentStreak;
            _tmpCurrentStreak = _cursor.getInt(_cursorIndexOfCurrentStreak);
            final int _tmpLongestStreak;
            _tmpLongestStreak = _cursor.getInt(_cursorIndexOfLongestStreak);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _result = new UserEntity(_tmpId,_tmpEmail,_tmpUsername,_tmpPasswordHash,_tmpProfilePictureUri,_tmpPronouns,_tmpAge,_tmpBio,_tmpPrimaryGoal,_tmpDailyTargetHours,_tmpAccountabilityPartnerEmail,_tmpCurrentStreak,_tmpLongestStreak,_tmpCreatedAt);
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
  public Object getFirstUserSync(final Continuation<? super UserEntity> $completion) {
    final String _sql = "SELECT * FROM users ORDER BY id ASC LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<UserEntity>() {
      @Override
      @Nullable
      public UserEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "email");
          final int _cursorIndexOfUsername = CursorUtil.getColumnIndexOrThrow(_cursor, "username");
          final int _cursorIndexOfPasswordHash = CursorUtil.getColumnIndexOrThrow(_cursor, "passwordHash");
          final int _cursorIndexOfProfilePictureUri = CursorUtil.getColumnIndexOrThrow(_cursor, "profilePictureUri");
          final int _cursorIndexOfPronouns = CursorUtil.getColumnIndexOrThrow(_cursor, "pronouns");
          final int _cursorIndexOfAge = CursorUtil.getColumnIndexOrThrow(_cursor, "age");
          final int _cursorIndexOfBio = CursorUtil.getColumnIndexOrThrow(_cursor, "bio");
          final int _cursorIndexOfPrimaryGoal = CursorUtil.getColumnIndexOrThrow(_cursor, "primaryGoal");
          final int _cursorIndexOfDailyTargetHours = CursorUtil.getColumnIndexOrThrow(_cursor, "dailyTargetHours");
          final int _cursorIndexOfAccountabilityPartnerEmail = CursorUtil.getColumnIndexOrThrow(_cursor, "accountabilityPartnerEmail");
          final int _cursorIndexOfCurrentStreak = CursorUtil.getColumnIndexOrThrow(_cursor, "currentStreak");
          final int _cursorIndexOfLongestStreak = CursorUtil.getColumnIndexOrThrow(_cursor, "longestStreak");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final UserEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpEmail;
            _tmpEmail = _cursor.getString(_cursorIndexOfEmail);
            final String _tmpUsername;
            _tmpUsername = _cursor.getString(_cursorIndexOfUsername);
            final String _tmpPasswordHash;
            _tmpPasswordHash = _cursor.getString(_cursorIndexOfPasswordHash);
            final String _tmpProfilePictureUri;
            if (_cursor.isNull(_cursorIndexOfProfilePictureUri)) {
              _tmpProfilePictureUri = null;
            } else {
              _tmpProfilePictureUri = _cursor.getString(_cursorIndexOfProfilePictureUri);
            }
            final String _tmpPronouns;
            _tmpPronouns = _cursor.getString(_cursorIndexOfPronouns);
            final int _tmpAge;
            _tmpAge = _cursor.getInt(_cursorIndexOfAge);
            final String _tmpBio;
            _tmpBio = _cursor.getString(_cursorIndexOfBio);
            final String _tmpPrimaryGoal;
            _tmpPrimaryGoal = _cursor.getString(_cursorIndexOfPrimaryGoal);
            final float _tmpDailyTargetHours;
            _tmpDailyTargetHours = _cursor.getFloat(_cursorIndexOfDailyTargetHours);
            final String _tmpAccountabilityPartnerEmail;
            _tmpAccountabilityPartnerEmail = _cursor.getString(_cursorIndexOfAccountabilityPartnerEmail);
            final int _tmpCurrentStreak;
            _tmpCurrentStreak = _cursor.getInt(_cursorIndexOfCurrentStreak);
            final int _tmpLongestStreak;
            _tmpLongestStreak = _cursor.getInt(_cursorIndexOfLongestStreak);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _result = new UserEntity(_tmpId,_tmpEmail,_tmpUsername,_tmpPasswordHash,_tmpProfilePictureUri,_tmpPronouns,_tmpAge,_tmpBio,_tmpPrimaryGoal,_tmpDailyTargetHours,_tmpAccountabilityPartnerEmail,_tmpCurrentStreak,_tmpLongestStreak,_tmpCreatedAt);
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
  public Object getUserCount(final Continuation<? super Integer> $completion) {
    final String _sql = "SELECT COUNT(*) FROM users";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Integer>() {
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
