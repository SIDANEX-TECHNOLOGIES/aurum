import 'package:test/test.dart';
import 'package:core_domain/core_domain.dart';

void main() {
  group('MoneyPaise', () {
    test('calculates correct rupees from paise', () {
      final money = MoneyPaise(105050);
      expect(money.inRupees, equals(1050.50));
      expect(money.formattedRupees, equals('₹1050.50'));
    });

    test('adds paise accurately', () {
      final m1 = MoneyPaise(50000);
      final m2 = MoneyPaise(25000);
      expect((m1 + m2).paise, equals(75000));
    });
  });

  group('WeightGrams', () {
    test('formats milligram precision correctly', () {
      final weight = WeightGrams(8.543);
      expect(weight.formattedGrams, equals('8.543 g'));
    });
  });
}
