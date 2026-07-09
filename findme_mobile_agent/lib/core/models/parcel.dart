class Parcel {
  final String id;
  final String trackingNumber;
  final String receiverName;
  final String receiverPhone;
  final String receiverAddress;
  final String status;
  final double codAmount;
  final String paymentType;

  Parcel({
    required this.id,
    required this.trackingNumber,
    required this.receiverName,
    required this.receiverPhone,
    required this.receiverAddress,
    required this.status,
    required this.codAmount,
    required this.paymentType,
  });

  factory Parcel.fromJson(Map<String, dynamic> json) {
    return Parcel(
      id: json['id'] ?? '',
      trackingNumber: json['trackingNumber'] ?? '',
      receiverName: json['receiverName'] ?? '',
      receiverPhone: json['receiverPhone'] ?? '',
      receiverAddress: json['receiverAddress'] ?? '',
      status: json['status'] ?? '',
      codAmount: (json['codAmount'] ?? 0).toDouble(),
      paymentType: json['paymentType'] ?? '',
    );
  }
}
