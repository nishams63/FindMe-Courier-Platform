import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/api_client.dart';
import '../../dashboard/provider/deliveries_provider.dart';
import '../../../core/storage/database_helper.dart';
import 'dart:convert';

class DeliveryState {
  final bool isLoading;
  final String? errorMessage;
  final String? generatedOtp;

  DeliveryState({this.isLoading = false, this.errorMessage, this.generatedOtp});
}

class DeliveryNotifier extends Notifier<DeliveryState> {
  @override
  DeliveryState build() {
    return DeliveryState();
  }

  Dio get _dio => ref.read(apiClientProvider);

  Future<void> generateOtp(String parcelId) async {
    state = DeliveryState(isLoading: true);
    try {
      final response = await _dio.post('/v1/parcels/$parcelId/generate-otp');
      String? otp;
      if (response.data != null && response.data is Map) {
        otp = response.data['data']?.toString();
      }
      state = DeliveryState(isLoading: false, generatedOtp: otp);
    } catch (e) {
      state = DeliveryState(isLoading: false, errorMessage: 'Failed to generate OTP');
    }
  }

  Future<bool> submitDeliveryProof({
    required String parcelId,
    required String otp,
    String? photoUrl,
    String? signatureUrl,
  }) async {
    state = DeliveryState(isLoading: true);
    try {
      final response = await _dio.put('/v1/parcels/$parcelId/status', data: {
        'status': 'DELIVERED',
        'deliveryOtp': otp,
        'deliveryPhotoUrl': photoUrl,
        'signatureUrl': signatureUrl,
      });

      if (response.statusCode == 200) {
        state = DeliveryState(isLoading: false);
        // Refresh deliveries dashboard
        ref.invalidate(deliveriesProvider);
        return true;
      }
      
      state = DeliveryState(isLoading: false, errorMessage: 'Failed to submit');
      return false;
    } on DioException catch (e) {
      // Check if it's a network error
      if (e.type == DioExceptionType.connectionError || e.type == DioExceptionType.connectionTimeout) {
        // Save to offline queue
        await DatabaseHelper.instance.insertSyncTask(
          '/v1/parcels/$parcelId/status',
          'PUT',
          jsonEncode({
            'status': 'DELIVERED',
            'deliveryOtp': otp,
            'deliveryPhotoUrl': photoUrl,
            'signatureUrl': signatureUrl,
          }),
        );
        state = DeliveryState(isLoading: false);
        ref.invalidate(deliveriesProvider);
        return true;
      }

      String msg = 'Failed to submit delivery';
      if (e.response != null && e.response?.data != null) {
        msg = e.response?.data['message'] ?? msg;
      }
      state = DeliveryState(isLoading: false, errorMessage: msg);
      return false;
    } catch (e) {
      state = DeliveryState(isLoading: false, errorMessage: 'An error occurred');
      return false;
    }
  }
}

final deliveryProvider = NotifierProvider<DeliveryNotifier, DeliveryState>(() {
  return DeliveryNotifier();
});
