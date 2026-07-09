import 'package:sqflite/sqflite.dart';
import 'package:path/path.dart';

class DatabaseHelper {
  static final DatabaseHelper instance = DatabaseHelper._init();
  static Database? _database;

  DatabaseHelper._init();

  Future<Database> get database async {
    if (_database != null) return _database!;
    _database = await _initDB('findme_offline.db');
    return _database!;
  }

  Future<Database> _initDB(String filePath) async {
    final dbPath = await getDatabasesPath();
    final path = join(dbPath, filePath);

    return await openDatabase(path, version: 1, onCreate: _createDB);
  }

  Future _createDB(Database db, int version) async {
    await db.execute('''
CREATE TABLE offline_sync (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  endpoint TEXT NOT NULL,
  method TEXT NOT NULL,
  payload TEXT NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
)
''');
  }

  Future<int> insertSyncTask(String endpoint, String method, String payload) async {
    final db = await instance.database;
    return await db.insert('offline_sync', {
      'endpoint': endpoint,
      'method': method,
      'payload': payload,
    });
  }

  Future<List<Map<String, dynamic>>> getSyncTasks() async {
    final db = await instance.database;
    return await db.query('offline_sync', orderBy: 'created_at ASC');
  }

  Future<int> deleteTask(int id) async {
    final db = await instance.database;
    return await db.delete('offline_sync', where: 'id = ?', whereArgs: [id]);
  }
}
