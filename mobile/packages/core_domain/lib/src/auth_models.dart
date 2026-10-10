import 'package:meta/meta.dart';

@immutable
class AuthUser {
  final String id;
  final String? tenantId;
  final String? phone;
  final String fullName;
  final String userType; // CUSTOMER, STAFF, AGENT
  final String? role; // OWNER, BRANCH_MANAGER, CASHIER, SCHEME_AGENT
  final String? branchId;
  final String? branchName;
  final List<String> permissions;

  const AuthUser({
    required this.id,
    this.tenantId,
    this.phone,
    required this.fullName,
    required this.userType,
    this.role,
    this.branchId,
    this.branchName,
    this.permissions = const [],
  });

  bool get isCustomer => userType == 'CUSTOMER';
  bool get isStaff => userType == 'STAFF';
  bool get isOwner => role == 'OWNER' || role == 'SUPER_ADMIN';
  bool get isBranchManager => role == 'BRANCH_MANAGER';
  bool get isCashier => role == 'CASHIER';

  bool hasPermission(String perm) {
    if (isOwner) return true;
    return permissions.contains(perm);
  }

  factory AuthUser.fromJson(Map<String, dynamic> json) {
    return AuthUser(
      id: (json['id'] ?? json['staffId'] ?? json['customerId'] ?? '').toString(),
      tenantId: json['tenantId']?.toString(),
      phone: json['phone']?.toString(),
      fullName: (json['fullName'] ?? json['name'] ?? 'AURUM User').toString(),
      userType: (json['userType'] ?? (json['role'] != null ? 'STAFF' : 'CUSTOMER')).toString(),
      role: json['role']?.toString(),
      branchId: json['branchId']?.toString(),
      branchName: json['branchName']?.toString(),
      permissions: (json['permissions'] as List<dynamic>?)
              ?.map((e) => e.toString())
              .toList() ??
          const [],
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'id': id,
      'tenantId': tenantId,
      'phone': phone,
      'fullName': fullName,
      'userType': userType,
      'role': role,
      'branchId': branchId,
      'branchName': branchName,
      'permissions': permissions,
    };
  }
}

@immutable
class AuthSession {
  final String accessToken;
  final String refreshToken;
  final int expiresIn;
  final AuthUser user;

  const AuthSession({
    required this.accessToken,
    required this.refreshToken,
    required this.expiresIn,
    required this.user,
  });

  factory AuthSession.fromJson(Map<String, dynamic> json) {
    final userData = json['staff'] ?? json['customer'] ?? json['user'] ?? <String, dynamic>{};
    return AuthSession(
      accessToken: json['accessToken'] as String? ?? '',
      refreshToken: json['refreshToken'] as String? ?? '',
      expiresIn: json['expiresIn'] as int? ?? 900,
      user: AuthUser.fromJson(userData as Map<String, dynamic>),
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'accessToken': accessToken,
      'refreshToken': refreshToken,
      'expiresIn': expiresIn,
      'user': user.toJson(),
    };
  }
}
