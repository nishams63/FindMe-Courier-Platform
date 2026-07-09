import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter/foundation.dart';
import '../../../core/models/parcel.dart';
import '../provider/delivery_provider.dart';

class DeliveryProofScreen extends ConsumerStatefulWidget {
  final Parcel parcel;

  const DeliveryProofScreen({super.key, required this.parcel});

  @override
  ConsumerState<DeliveryProofScreen> createState() => _DeliveryProofScreenState();
}

class _DeliveryProofScreenState extends ConsumerState<DeliveryProofScreen> {
  final _otpController = TextEditingController();
  final _formKey = GlobalKey<FormState>();

  void _generateOtp() async {
    await ref.read(deliveryProvider.notifier).generateOtp(widget.parcel.id);
    if (!mounted) return;
    
    final state = ref.read(deliveryProvider);
    if (state.errorMessage != null) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(state.errorMessage!)),
      );
    } else {
      final devOtp = state.generatedOtp;
      if (devOtp != null && devOtp.isNotEmpty && kDebugMode) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('OTP generated (DEV: $devOtp). Sent to receiver!')),
        );
      } else {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('OTP generated and sent to receiver!')),
        );
      }
    }
  }

  void _submitDelivery() async {
    if (_formKey.currentState!.validate()) {
      final success = await ref.read(deliveryProvider.notifier).submitDeliveryProof(
            parcelId: widget.parcel.id,
            otp: _otpController.text.trim(),
            // In a real app we'd capture photo and signature paths here
          );
      
      if (success && mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Parcel marked as delivered!')),
        );
        Navigator.of(context).popUntil((route) => route.isFirst);
      } else if (mounted) {
        final state = ref.read(deliveryProvider);
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text(state.errorMessage ?? 'Failed to submit delivery')),
        );
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final deliveryState = ref.watch(deliveryProvider);

    return Scaffold(
      appBar: AppBar(title: const Text('Delivery Proof')),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(16),
        child: Form(
          key: _formKey,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Text('Deliver to: ${widget.parcel.receiverName}', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
              const SizedBox(height: 16),
              
              if (widget.parcel.paymentType == 'COD') ...[
                Card(
                  color: Colors.red.shade50,
                  child: Padding(
                    padding: const EdgeInsets.all(16.0),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        const Text('Collect COD:', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: Colors.red)),
                        Text('₹${widget.parcel.codAmount}', style: const TextStyle(fontSize: 24, fontWeight: FontWeight.bold, color: Colors.red)),
                      ],
                    ),
                  ),
                ),
                const SizedBox(height: 16),
              ],
              
              ElevatedButton.icon(
                onPressed: deliveryState.isLoading ? null : _generateOtp,
                icon: const Icon(Icons.sms),
                label: const Text('Generate Delivery OTP'),
              ),
              const SizedBox(height: 16),
              
              TextFormField(
                controller: _otpController,
                decoration: const InputDecoration(
                  labelText: 'Enter 6-digit OTP',
                  border: OutlineInputBorder(),
                ),
                keyboardType: TextInputType.number,
                maxLength: 6,
                validator: (val) => (val == null || val.length != 6) ? 'Enter valid OTP' : null,
              ),
              const SizedBox(height: 16),
              
              const ListTile(
                leading: Icon(Icons.camera_alt),
                title: Text('Capture Photo Proof'),
                subtitle: Text('Tap to open camera (mock)'),
              ),
              const ListTile(
                leading: Icon(Icons.draw),
                title: Text('Capture Signature'),
                subtitle: Text('Tap to sign (mock)'),
              ),
              const SizedBox(height: 32),
              
              ElevatedButton(
                onPressed: deliveryState.isLoading ? null : _submitDelivery,
                style: ElevatedButton.styleFrom(
                  backgroundColor: Colors.green,
                  padding: const EdgeInsets.symmetric(vertical: 16),
                ),
                child: deliveryState.isLoading 
                  ? const CircularProgressIndicator(color: Colors.white)
                  : const Text('Complete Delivery', style: TextStyle(color: Colors.white, fontSize: 18)),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
