package com.seklysmorka.remote.data;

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
import com.seklysmorka.remote.data.dao.CommandConfigDao;
import com.seklysmorka.remote.data.dao.CommandConfigDao_Impl;
import com.seklysmorka.remote.data.dao.CommandLogDao;
import com.seklysmorka.remote.data.dao.CommandLogDao_Impl;
import com.seklysmorka.remote.data.dao.ContactDao;
import com.seklysmorka.remote.data.dao.ContactDao_Impl;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class AppDatabase_Impl extends AppDatabase {
  private volatile ContactDao _contactDao;

  private volatile CommandConfigDao _commandConfigDao;

  private volatile CommandLogDao _commandLogDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(2) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `authorized_contacts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `phoneNumber` TEXT NOT NULL, `canWipe` INTEGER NOT NULL, `enabled` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `command_configs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `commandType` TEXT NOT NULL, `triggerPhrase` TEXT NOT NULL, `enabled` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `command_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `sender` TEXT NOT NULL, `commandType` TEXT NOT NULL, `success` INTEGER NOT NULL, `message` TEXT NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '6aed26da6bbc3be410a340c398281b3b')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `authorized_contacts`");
        db.execSQL("DROP TABLE IF EXISTS `command_configs`");
        db.execSQL("DROP TABLE IF EXISTS `command_log`");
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
        final HashMap<String, TableInfo.Column> _columnsAuthorizedContacts = new HashMap<String, TableInfo.Column>(5);
        _columnsAuthorizedContacts.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAuthorizedContacts.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAuthorizedContacts.put("phoneNumber", new TableInfo.Column("phoneNumber", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAuthorizedContacts.put("canWipe", new TableInfo.Column("canWipe", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsAuthorizedContacts.put("enabled", new TableInfo.Column("enabled", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysAuthorizedContacts = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesAuthorizedContacts = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoAuthorizedContacts = new TableInfo("authorized_contacts", _columnsAuthorizedContacts, _foreignKeysAuthorizedContacts, _indicesAuthorizedContacts);
        final TableInfo _existingAuthorizedContacts = TableInfo.read(db, "authorized_contacts");
        if (!_infoAuthorizedContacts.equals(_existingAuthorizedContacts)) {
          return new RoomOpenHelper.ValidationResult(false, "authorized_contacts(com.seklysmorka.remote.data.entities.AuthorizedContact).\n"
                  + " Expected:\n" + _infoAuthorizedContacts + "\n"
                  + " Found:\n" + _existingAuthorizedContacts);
        }
        final HashMap<String, TableInfo.Column> _columnsCommandConfigs = new HashMap<String, TableInfo.Column>(4);
        _columnsCommandConfigs.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandConfigs.put("commandType", new TableInfo.Column("commandType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandConfigs.put("triggerPhrase", new TableInfo.Column("triggerPhrase", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandConfigs.put("enabled", new TableInfo.Column("enabled", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysCommandConfigs = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesCommandConfigs = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoCommandConfigs = new TableInfo("command_configs", _columnsCommandConfigs, _foreignKeysCommandConfigs, _indicesCommandConfigs);
        final TableInfo _existingCommandConfigs = TableInfo.read(db, "command_configs");
        if (!_infoCommandConfigs.equals(_existingCommandConfigs)) {
          return new RoomOpenHelper.ValidationResult(false, "command_configs(com.seklysmorka.remote.data.entities.CommandConfig).\n"
                  + " Expected:\n" + _infoCommandConfigs + "\n"
                  + " Found:\n" + _existingCommandConfigs);
        }
        final HashMap<String, TableInfo.Column> _columnsCommandLog = new HashMap<String, TableInfo.Column>(6);
        _columnsCommandLog.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandLog.put("timestamp", new TableInfo.Column("timestamp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandLog.put("sender", new TableInfo.Column("sender", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandLog.put("commandType", new TableInfo.Column("commandType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandLog.put("success", new TableInfo.Column("success", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCommandLog.put("message", new TableInfo.Column("message", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysCommandLog = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesCommandLog = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoCommandLog = new TableInfo("command_log", _columnsCommandLog, _foreignKeysCommandLog, _indicesCommandLog);
        final TableInfo _existingCommandLog = TableInfo.read(db, "command_log");
        if (!_infoCommandLog.equals(_existingCommandLog)) {
          return new RoomOpenHelper.ValidationResult(false, "command_log(com.seklysmorka.remote.data.entities.CommandLog).\n"
                  + " Expected:\n" + _infoCommandLog + "\n"
                  + " Found:\n" + _existingCommandLog);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "6aed26da6bbc3be410a340c398281b3b", "913d224cba47f8d2a39525e99e5046b9");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "authorized_contacts","command_configs","command_log");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    try {
      super.beginTransaction();
      _db.execSQL("DELETE FROM `authorized_contacts`");
      _db.execSQL("DELETE FROM `command_configs`");
      _db.execSQL("DELETE FROM `command_log`");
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
    _typeConvertersMap.put(ContactDao.class, ContactDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(CommandConfigDao.class, CommandConfigDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(CommandLogDao.class, CommandLogDao_Impl.getRequiredConverters());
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
  public ContactDao contactDao() {
    if (_contactDao != null) {
      return _contactDao;
    } else {
      synchronized(this) {
        if(_contactDao == null) {
          _contactDao = new ContactDao_Impl(this);
        }
        return _contactDao;
      }
    }
  }

  @Override
  public CommandConfigDao commandConfigDao() {
    if (_commandConfigDao != null) {
      return _commandConfigDao;
    } else {
      synchronized(this) {
        if(_commandConfigDao == null) {
          _commandConfigDao = new CommandConfigDao_Impl(this);
        }
        return _commandConfigDao;
      }
    }
  }

  @Override
  public CommandLogDao commandLogDao() {
    if (_commandLogDao != null) {
      return _commandLogDao;
    } else {
      synchronized(this) {
        if(_commandLogDao == null) {
          _commandLogDao = new CommandLogDao_Impl(this);
        }
        return _commandLogDao;
      }
    }
  }
}
