import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../auth/provider/auth_provider.dart';
import '../provider/deliveries_provider.dart';
import '../../scanner/ui/scanner_screen.dart';
import '../../scanner/utils/scanner_utils.dart';
import '../../parcel/ui/parcel_details_screen.dart';
import '../../../core/services/sync_service.dart';

class DashboardScreen extends ConsumerWidget {
  const DashboardScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final deliveriesAsync = ref.watch(deliveriesProvider);

    return Scaffold(
      appBar: AppBar(
        title: const Text('Today\'s Deliveries'),
        actions: [
          IconButton(
            icon: const Icon(Icons.refresh),
            onPressed: () async {
              ref.read(syncServiceProvider).syncOfflineTasks();
              ref.invalidate(deliveriesProvider);
            },
          ),
          IconButton(
            icon: const Icon(Icons.logout),
            onPressed: () {
              ref.read(authProvider.notifier).logout();
            },
          ),
        ],
      ),
      body: deliveriesAsync.when(
        data: (parcels) {
          if (parcels.isEmpty) {
            return const Center(child: Text('No deliveries assigned for today'));
          }
          return ListView.builder(
            itemCount: parcels.length,
            itemBuilder: (context, index) {
              final parcel = parcels[index];
              return Card(
                margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                child: ListTile(
                  leading: const Icon(Icons.local_shipping, color: Colors.blue),
                  title: Text(parcel.trackingNumber, style: const TextStyle(fontWeight: FontWeight.bold)),
                  subtitle: Text('${parcel.receiverName}\n${parcel.receiverAddress}'),
                  trailing: Column(
                     mainAxisAlignment: MainAxisAlignment.center,
                     crossAxisAlignment: CrossAxisAlignment.end,
                     children: [
                       Text(parcel.paymentType, style: TextStyle(color: parcel.paymentType == 'COD' ? Colors.red : Colors.green)),
                       if (parcel.paymentType == 'COD')
                         Text('₹${parcel.codAmount}', style: const TextStyle(fontWeight: FontWeight.bold)),
                     ],
                  ),
                  onTap: () {
                    Navigator.of(context).push(MaterialPageRoute(
                      builder: (_) => ParcelDetailsScreen(parcel: parcel),
                    ));
                  },
                ),
              );
            },
          );
        },
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (err, stack) => Center(
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Text('Error: $err'),
              ElevatedButton(
                onPressed: () => ref.invalidate(deliveriesProvider),
                child: const Text('Retry'),
              )
            ],
          ),
        ),
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () async {
          final result = await Navigator.of(context).push(MaterialPageRoute(
            builder: (_) => const ScannerScreen(),
          ));
          if (result != null && result is String) {
            final trackingNumber = ScannerUtils.resolveTrackingNumber(result);

            // Find parcel from loaded list
            final currentData = ref.read(deliveriesProvider).value;
            if (currentData != null) {
              try {
                final parcel = currentData.firstWhere(
                  (p) => p.trackingNumber == trackingNumber,
                );
                if (!context.mounted) return;
                Navigator.of(context).push(MaterialPageRoute(
                  builder: (_) => ParcelDetailsScreen(parcel: parcel),
                ));
              } catch (e) {
                if (!context.mounted) return;
                ScaffoldMessenger.of(context).showSnackBar(
                  const SnackBar(content: Text('Parcel not found')),
                );
              }
            }
          }
        },
        icon: const Icon(Icons.qr_code_scanner),
        label: const Text('Scan'),
      ),
    );
  }
}

