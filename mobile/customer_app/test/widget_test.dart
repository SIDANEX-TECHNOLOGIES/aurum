import 'package:flutter_test/flutter_test.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:customer_app/main.dart';

void main() {
  testWidgets('Customer app displays tenant name and login button', (WidgetTester tester) async {
    await tester.pumpWidget(const ProviderScope(child: AurumCustomerApp()));
    await tester.pumpAndSettle();

    expect(find.text('Demo Jewellers & Co'), findsOneWidget);
    expect(find.text('Get Started with Mobile OTP'), findsOneWidget);
  });
}
