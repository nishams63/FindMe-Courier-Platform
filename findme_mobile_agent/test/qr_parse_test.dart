import 'package:flutter_test/flutter_test.dart';
import 'package:findme_mobile_agent/features/scanner/utils/scanner_utils.dart';

void main() {
  group('ScannerUtils.resolveTrackingNumber tests', () {
    test('should resolve raw tracking number', () {
      final result = ScannerUtils.resolveTrackingNumber('FMFME100006');
      expect(result, 'FMFME100006');
    });

    test('should resolve JSON QR payload', () {
      final jsonPayload = '{"tracking":"FMFME100006","ref":"BKG123","cod":2000}';
      final result = ScannerUtils.resolveTrackingNumber(jsonPayload);
      expect(result, 'FMFME100006');
    });

    test('should resolve URL with query parameter', () {
      final urlPayload = 'http://localhost:3000/track?query=FMFME100006';
      final result = ScannerUtils.resolveTrackingNumber(urlPayload);
      expect(result, 'FMFME100006');
    });

    test('should resolve URL with path parameter', () {
      final urlPayload = 'http://localhost:3000/track/FMFME100006';
      final result = ScannerUtils.resolveTrackingNumber(urlPayload);
      expect(result, 'FMFME100006');
    });

    test('should handle invalid input gracefully', () {
      final result = ScannerUtils.resolveTrackingNumber('invalid{json');
      expect(result, 'invalid{json');
    });
  });
}
