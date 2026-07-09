import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../core/api/api_client.dart';
import '../../../core/models/parcel.dart';

final deliveriesProvider = FutureProvider<List<Parcel>>((ref) async {
  final dio = ref.watch(apiClientProvider);
  
  // We fetch parcels that are OUT_FOR_DELIVERY
  // (We assume the backend filters by the logged-in agent implicitly or we can pass agentId if needed)
  final response = await dio.get('/v1/parcels', queryParameters: {
    'status': 'OUT_FOR_DELIVERY',
    'size': 100,
  });

  if (response.statusCode == 200) {
    final data = response.data['data']['content'] as List;
    return data.map((e) => Parcel.fromJson(e)).toList();
  } else {
    throw Exception('Failed to load deliveries');
  }
});
