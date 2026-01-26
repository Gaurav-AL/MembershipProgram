INSERT INTO plans(plan_type, plan_tier, plan_price) VALUES
('MONTHLY', 'BASIC' , 50),('QUARTERLY', 'BASIC' , 190),('YEARLY', 'BASIC' , 540) , ('MONTHLY', 'PREMIUM', 100),('QUARTERLY', 'PREMIUM',380),('YEARLY', 'PREMIUM' , 1100);

INSERT INTO plan_benefits(plan_id, item_name, discount_percent) VALUES
(1, 'Electronics', 5),
(1, 'Fashion', 10),
(2, 'Groceries', 8),
(3, 'All Items', 15);

INSERT INTO tier_benefits(member_tier, benefit) VALUES
('SILVER', 'Free Delivery'),
('GOLD', '5% Extra Discount'),
('PLATINUM', '10% Extra Discount'),
('PLATINUM', 'Priority Support');

INSERT INTO users (
    id,
    first_name,
    last_name,
    age,
    email,
    contact,
    user_role,
    is_active,
    created_at,
    last_active_date,
    updated_at,
    expired_at
) VALUES
(
    '11111111-1111-1111-1111-111111111111',
    'Gaurav',
    'Chaudhary',
    25,
    'gaurav@example.com',
    '9876543210',
    'INDIVIDUAL',
    true,
    NOW(),
    NOW(),
    NOW(),
    NULL
),
(
    '22222222-2222-2222-2222-222222222222',
    'Riya',
    'Sharma',
    28,
    'riya.sharma@example.com',
    '9876501234',
    'INDIVIDUAL',
    true,
    NOW(),
    NOW(),
    NOW(),
    NULL
),
(
    '33333333-3333-3333-3333-333333333333',
    'Admin',
    'User',
    35,
    'admin@example.com',
    '9000000000',
    'ADMIN',
    true,
    NOW(),
    NOW(),
    NOW(),
    NULL
);



INSERT INTO users (
    id,
    first_name,
    last_name,
    age,
    email,
    contact,
    user_role,
    is_active,
    last_active_date,
    created_at,
    updated_at,
    expired_at
) VALUES
(
    gen_random_uuid(),
    'Neha',
    'Singh',
    31,
    'neha.singh@example.com',
    '+91-9999999999',
    'INDIVIDUAL',
    false,
    now() - interval '90 days',
    now() - interval '1 year',
    now() - interval '90 days',
    current_date - interval '10 days'
);


INSERT INTO users (
    id,
    first_name,
    last_name,
    email,
    contact,
    user_role
) VALUES (
    gen_random_uuid(),
    'Rahul',
    'Mehta',
    'rahul.mehta@example.com',
    '+91-8888888888',
    'INDIVIDUAL'
);


INSERT INTO user_membership_info(id, user_id, member_status, member_tier, plan_tier,plan_type ,expiry_date,last_active)
	VALUES (gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 'NEW_SUBSCRIBER', 'SILVER', 'FREE' ,'MONTHLY',CURRENT_DATE , CURRENT_TIMESTAMP);