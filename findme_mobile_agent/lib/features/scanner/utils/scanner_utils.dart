import 'dart:convert';

class ScannerUtils {
  static String resolveTrackingNumber(String input) {
    String trackingNumber = input;
    try {
      if (input.startsWith('http://') || input.startsWith('https://')) {
        final uri = Uri.parse(input);
        final queryParam = uri.queryParameters['query'];
        if (queryParam != null) {
          trackingNumber = queryParam;
        } else if (uri.pathSegments.isNotEmpty) {
          trackingNumber = uri.pathSegments.last;
        }
      } else if (input.startsWith('{')) {
        final decoded = jsonDecode(input);
        if (decoded['tracking'] != null) {
          trackingNumber = decoded['tracking'];
        }
      }
    } catch (_) {
      // fallback to original input
    }
    return trackingNumber;
  }
}
