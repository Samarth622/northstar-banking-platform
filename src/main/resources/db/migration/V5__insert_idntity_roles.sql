INSERT INTO identity_roles (code, description) VALUES
('CUSTOMER', 'Retail banking customer'),
('OPERATIONS_MAKER', 'Operation staff who prepare controlled actions');

INSERT INTO identity_role_capabilities (role_code, capability) VALUES
('CUSTOMER', 'customer:profile:read:self'),
('OPERATIONS_MAKER', 'product:catalogue:read:all');
