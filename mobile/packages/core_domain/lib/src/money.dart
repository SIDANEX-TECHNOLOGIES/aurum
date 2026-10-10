import 'package:meta/meta.dart';

@immutable
class MoneyPaise {
  final int paise;

  const MoneyPaise(this.paise);

  factory MoneyPaise.fromRupees(double rupees) {
    return MoneyPaise((rupees * 100).round());
  }

  double get inRupees => paise / 100.0;

  String get formattedRupees => '₹${inRupees.toStringAsFixed(2)}';

  MoneyPaise operator +(MoneyPaise other) => MoneyPaise(paise + other.paise);
  MoneyPaise operator -(MoneyPaise other) => MoneyPaise(paise - other.paise);

  @override
  String toString() => formattedRupees;

  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      other is MoneyPaise &&
          runtimeType == other.runtimeType &&
          paise == other.paise;

  @override
  int get hashCode => paise.hashCode;
}

@immutable
class WeightGrams {
  final double grams;

  const WeightGrams(this.grams);

  String get formattedGrams => '${grams.toStringAsFixed(3)} g';

  @override
  String toString() => formattedGrams;

  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      other is WeightGrams &&
          runtimeType == other.runtimeType &&
          grams == other.grams;

  @override
  int get hashCode => grams.hashCode;
}
