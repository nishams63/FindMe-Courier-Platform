import 'package:flutter_test/flutter_test.dart';
import 'package:findme_mobile_agent/core/models/parcel.dart';

void main() {
  test('Parcel.fromJson creates correct object', () {
    final json = {
      'id': '123',
      'trackingNumber': 'FM123',
      'receiverName': 'John Doe',
      'receiverPhone': '9876543210',
      'receiverAddress': '123 Main St',
      'status': 'OUT_FOR_DELIVERY',
      'codAmount': 500,
      'paymentType': 'COD',
    };

    final parcel = Parcel.fromJson(json);

    expect(parcel.id, '123');
    expect(parcel.trackingNumber, 'FM123');
    expect(parcel.receiverName, 'John Doe');
    expect(parcel.codAmount, 500.0);
    expect(parcel.paymentType, 'COD');
  });
}
