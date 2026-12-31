-- ============================================================
-- V9: Fix seeded admin password hash to match "Admin@123456"
-- (Generated and verified with Spring Security BCryptPasswordEncoder)
-- ============================================================

UPDATE users
SET password = '$2a$10$5Mw9OAmUgCGg.K/YNH.Lv.dX59BmdcVEhtTHw2EQknBp2q6.1y0dq'
WHERE email = 'admin@bank.com';
