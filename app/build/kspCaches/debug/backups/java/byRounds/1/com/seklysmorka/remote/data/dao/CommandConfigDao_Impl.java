package com.seklysmorka.remote.data.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.seklysmorka.remote.data.Converters;
import com.seklysmorka.remote.data.entities.CommandConfig;
import com.seklysmorka.remote.data.entities.CommandType;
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
public final class CommandConfigDao_Impl implements CommandConfigDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<CommandConfig> __insertionAdapterOfCommandConfig;

  private final Converters __converters = new Converters();

  private final EntityDeletionOrUpdateAdapter<CommandConfig> __updateAdapterOfCommandConfig;

  public CommandConfigDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfCommandConfig = new EntityInsertionAdapter<CommandConfig>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `command_configs` (`id`,`commandType`,`triggerPhrase`,`enabled`) VALUES (nullif(?, 0),?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final CommandConfig entity) {
        statement.bindLong(1, entity.getId());
        final String _tmp = __converters.fromCommandType(entity.getCommandType());
        statement.bindString(2, _tmp);
        statement.bindString(3, entity.getTriggerPhrase());
        final int _tmp_1 = entity.getEnabled() ? 1 : 0;
        statement.bindLong(4, _tmp_1);
      }
    };
    this.__updateAdapterOfCommandConfig = new EntityDeletionOrUpdateAdapter<CommandConfig>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `command_configs` SET `id` = ?,`commandType` = ?,`triggerPhrase` = ?,`enabled` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final CommandConfig entity) {
        statement.bindLong(1, entity.getId());
        final String _tmp = __converters.fromCommandType(entity.getCommandType());
        statement.bindString(2, _tmp);
        statement.bindString(3, entity.getTriggerPhrase());
        final int _tmp_1 = entity.getEnabled() ? 1 : 0;
        statement.bindLong(4, _tmp_1);
        statement.bindLong(5, entity.getId());
      }
    };
  }

  @Override
  public Object insert(final CommandConfig config, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfCommandConfig.insert(config);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final CommandConfig config, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfCommandConfig.handle(config);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<CommandConfig>> getAllFlow() {
    final String _sql = "SELECT * FROM command_configs ORDER BY commandType";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"command_configs"}, new Callable<List<CommandConfig>>() {
      @Override
      @NonNull
      public List<CommandConfig> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfCommandType = CursorUtil.getColumnIndexOrThrow(_cursor, "commandType");
          final int _cursorIndexOfTriggerPhrase = CursorUtil.getColumnIndexOrThrow(_cursor, "triggerPhrase");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final List<CommandConfig> _result = new ArrayList<CommandConfig>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final CommandConfig _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final CommandType _tmpCommandType;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfCommandType);
            _tmpCommandType = __converters.toCommandType(_tmp);
            final String _tmpTriggerPhrase;
            _tmpTriggerPhrase = _cursor.getString(_cursorIndexOfTriggerPhrase);
            final boolean _tmpEnabled;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp_1 != 0;
            _item = new CommandConfig(_tmpId,_tmpCommandType,_tmpTriggerPhrase,_tmpEnabled);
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
  public Object getAll(final Continuation<? super List<CommandConfig>> $completion) {
    final String _sql = "SELECT * FROM command_configs ORDER BY commandType";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<CommandConfig>>() {
      @Override
      @NonNull
      public List<CommandConfig> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfCommandType = CursorUtil.getColumnIndexOrThrow(_cursor, "commandType");
          final int _cursorIndexOfTriggerPhrase = CursorUtil.getColumnIndexOrThrow(_cursor, "triggerPhrase");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final List<CommandConfig> _result = new ArrayList<CommandConfig>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final CommandConfig _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final CommandType _tmpCommandType;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfCommandType);
            _tmpCommandType = __converters.toCommandType(_tmp);
            final String _tmpTriggerPhrase;
            _tmpTriggerPhrase = _cursor.getString(_cursorIndexOfTriggerPhrase);
            final boolean _tmpEnabled;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp_1 != 0;
            _item = new CommandConfig(_tmpId,_tmpCommandType,_tmpTriggerPhrase,_tmpEnabled);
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
  public Object getEnabled(final Continuation<? super List<CommandConfig>> $completion) {
    final String _sql = "SELECT * FROM command_configs WHERE enabled = 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<CommandConfig>>() {
      @Override
      @NonNull
      public List<CommandConfig> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfCommandType = CursorUtil.getColumnIndexOrThrow(_cursor, "commandType");
          final int _cursorIndexOfTriggerPhrase = CursorUtil.getColumnIndexOrThrow(_cursor, "triggerPhrase");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final List<CommandConfig> _result = new ArrayList<CommandConfig>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final CommandConfig _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final CommandType _tmpCommandType;
            final String _tmp;
            _tmp = _cursor.getString(_cursorIndexOfCommandType);
            _tmpCommandType = __converters.toCommandType(_tmp);
            final String _tmpTriggerPhrase;
            _tmpTriggerPhrase = _cursor.getString(_cursorIndexOfTriggerPhrase);
            final boolean _tmpEnabled;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp_1 != 0;
            _item = new CommandConfig(_tmpId,_tmpCommandType,_tmpTriggerPhrase,_tmpEnabled);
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
  public Object getByType(final CommandType type,
      final Continuation<? super CommandConfig> $completion) {
    final String _sql = "SELECT * FROM command_configs WHERE commandType = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    final String _tmp = __converters.fromCommandType(type);
    _statement.bindString(_argIndex, _tmp);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<CommandConfig>() {
      @Override
      @Nullable
      public CommandConfig call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfCommandType = CursorUtil.getColumnIndexOrThrow(_cursor, "commandType");
          final int _cursorIndexOfTriggerPhrase = CursorUtil.getColumnIndexOrThrow(_cursor, "triggerPhrase");
          final int _cursorIndexOfEnabled = CursorUtil.getColumnIndexOrThrow(_cursor, "enabled");
          final CommandConfig _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final CommandType _tmpCommandType;
            final String _tmp_1;
            _tmp_1 = _cursor.getString(_cursorIndexOfCommandType);
            _tmpCommandType = __converters.toCommandType(_tmp_1);
            final String _tmpTriggerPhrase;
            _tmpTriggerPhrase = _cursor.getString(_cursorIndexOfTriggerPhrase);
            final boolean _tmpEnabled;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfEnabled);
            _tmpEnabled = _tmp_2 != 0;
            _result = new CommandConfig(_tmpId,_tmpCommandType,_tmpTriggerPhrase,_tmpEnabled);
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
  public Object count(final Continuation<? super Integer> $completion) {
    final String _sql = "SELECT COUNT(*) FROM command_configs";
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
