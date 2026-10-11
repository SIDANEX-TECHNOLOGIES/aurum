import 'package:flutter_test/flutter_test.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:staff_app/main.dart';

void main() {
  testWidgets('Staff app displays tenant name and staff login button', (WidgetTester tester) async {
    await tester.pumpWidget(const ProviderScope(child: AurumStaffApp()));
    await tester.pumpAndSettle();

    expect(find.text('Demo Jewellers & Co'), findsWidgets);
    expect(find.text('Sign In to Counter App'), findsOneWidget);
  });
}
