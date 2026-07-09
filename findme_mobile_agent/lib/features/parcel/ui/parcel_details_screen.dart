import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:url_launcher/url_launcher.dart';
import '../../../core/models/parcel.dart';
import '../../delivery/ui/delivery_proof_screen.dart';

class ParcelDetailsScreen extends ConsumerWidget {
  final Parcel parcel;

  const ParcelDetailsScreen({super.key, required this.parcel});

  void _openGoogleMaps(String address) async {
    final query = Uri.encodeComponent(address);
    final url = Uri.parse('https://www.google.com/maps/search/?api=1&query=$query');
    if (await canLaunchUrl(url)) {
      await launchUrl(url, mode: LaunchMode.externalApplication);
    } else {
      // Handle error
    }
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return Scaffold(
      appBar: AppBar(title: Text('Parcel: ${parcel.trackingNumber}')),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Card(
              child: ListTile(
                title: const Text('Receiver Details', style: TextStyle(fontWeight: FontWeight.bold)),
                subtitle: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('Name: ${parcel.receiverName}'),
                    Text('Phone: ${parcel.receiverPhone}'),
                    Text('Address: ${parcel.receiverAddress}'),
                  ],
                ),
                trailing: IconButton(
                  icon: const Icon(Icons.directions, color: Colors.blue, size: 32),
                  onPressed: () => _openGoogleMaps(parcel.receiverAddress),
                ),
              ),
            ),
            const SizedBox(height: 16),
            Card(
              child: ListTile(
                title: const Text('Payment Details', style: TextStyle(fontWeight: FontWeight.bold)),
                subtitle: Text('Type: ${parcel.paymentType}\nCOD Amount: ₹${parcel.codAmount}'),
              ),
            ),
            const SizedBox(height: 32),
            SizedBox(
              width: double.infinity,
              child: ElevatedButton.icon(
                icon: const Icon(Icons.check_circle),
                label: const Text('Mark as Delivered'),
                style: ElevatedButton.styleFrom(
                  backgroundColor: Colors.green,
                  foregroundColor: Colors.white,
                  padding: const EdgeInsets.symmetric(vertical: 16),
                ),
                onPressed: () {
                  Navigator.of(context).push(MaterialPageRoute(
                    builder: (_) => DeliveryProofScreen(parcel: parcel),
                  ));
                },
              ),
            ),
            const SizedBox(height: 16),
            SizedBox(
              width: double.infinity,
              child: OutlinedButton.icon(
                icon: const Icon(Icons.cancel),
                label: const Text('Mark as Returned'),
                style: OutlinedButton.styleFrom(
                  foregroundColor: Colors.red,
                  padding: const EdgeInsets.symmetric(vertical: 16),
                ),
                onPressed: () {
                  // Handle return flow
                },
              ),
            ),
          ],
        ),
      ),
    );
  }
}
