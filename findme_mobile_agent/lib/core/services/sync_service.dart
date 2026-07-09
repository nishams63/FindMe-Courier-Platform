import 'dart:convert';
import 'package:flutter/foundation.dart';
import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../storage/database_helper.dart';
import '../api/api_client.dart';

final syncServiceProvider = Provider<SyncService>((ref) {
  return SyncService(ref.watch(apiClientProvider));
});

class SyncService {
  final Dio _dio;

  SyncService(this._dio);

  Future<void> syncOfflineTasks() async {
    final tasks = await DatabaseHelper.instance.getSyncTasks();

    for (final task in tasks) {
      final id = task['id'];
      final endpoint = task['endpoint'];
      final method = task['method'];
      final payload = jsonDecode(task['payload']);

      try {
        Response response;
        if (method == 'POST') {
          response = await _dio.post(endpoint, data: payload);
        } else if (method == 'PUT') {
          response = await _dio.put(endpoint, data: payload);
        } else {
          continue; // Unsupported method
        }

        if (response.statusCode == 200 || response.statusCode == 201) {
          await DatabaseHelper.instance.deleteTask(id);
        }
      } catch (e) {
        // If it fails, keep it in the queue for next time
        debugPrint('Failed to sync task $id: $e');
      }
    }
  }
}
