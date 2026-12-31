ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE associations ENABLE ROW LEVEL SECURITY;
ALTER TABLE memberships ENABLE ROW LEVEL SECURITY;
ALTER TABLE association_members ENABLE ROW LEVEL SECURITY;
ALTER TABLE contributions ENABLE ROW LEVEL SECURITY;
ALTER TABLE contribution_assignments ENABLE ROW LEVEL SECURITY;
ALTER TABLE payments ENABLE ROW LEVEL SECURITY;
ALTER TABLE payment_receipts ENABLE ROW LEVEL SECURITY;
ALTER TABLE expense_categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE expenses ENABLE ROW LEVEL SECURITY;
ALTER TABLE notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_logs ENABLE ROW LEVEL SECURITY;

CREATE OR REPLACE FUNCTION user_has_role(target_association UUID, allowed_roles TEXT[])
RETURNS BOOLEAN
LANGUAGE SQL
STABLE
SECURITY DEFINER
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM memberships m
        WHERE m.association_id = target_association
          AND m.profile_id = auth.uid()
          AND m.status = 'ACTIVE'
          AND m.role = ANY(allowed_roles)
    );
$$;

CREATE OR REPLACE FUNCTION is_member_of_association(target_association UUID)
RETURNS BOOLEAN
LANGUAGE SQL
STABLE
SECURITY DEFINER
AS $$
    SELECT user_has_role(target_association, ARRAY['ADMIN', 'TREASURER', 'MEMBER']);
$$;

CREATE POLICY profiles_self_select ON profiles
FOR SELECT USING (
    id = auth.uid()
    OR EXISTS (
        SELECT 1 FROM memberships m1
        JOIN memberships m2 ON m1.association_id = m2.association_id
        WHERE m1.profile_id = auth.uid()
          AND m2.profile_id = profiles.id
          AND m1.status = 'ACTIVE'
          AND m1.role IN ('ADMIN', 'TREASURER')
    )
);

CREATE POLICY profiles_self_update ON profiles
FOR UPDATE USING (id = auth.uid()) WITH CHECK (id = auth.uid());

CREATE POLICY associations_member_select ON associations
FOR SELECT USING (is_member_of_association(id));

CREATE POLICY associations_admin_update ON associations
FOR UPDATE USING (user_has_role(id, ARRAY['ADMIN']))
WITH CHECK (user_has_role(id, ARRAY['ADMIN']));

CREATE POLICY memberships_select ON memberships
FOR SELECT USING (
    profile_id = auth.uid()
    OR user_has_role(association_id, ARRAY['ADMIN', 'TREASURER'])
);

CREATE POLICY memberships_admin_manage ON memberships
FOR ALL USING (user_has_role(association_id, ARRAY['ADMIN']))
WITH CHECK (user_has_role(association_id, ARRAY['ADMIN']));

CREATE POLICY members_select ON association_members
FOR SELECT USING (
    user_has_role(association_id, ARRAY['ADMIN', 'TREASURER'])
    OR profile_id = auth.uid()
);

CREATE POLICY members_admin_manage ON association_members
FOR ALL USING (user_has_role(association_id, ARRAY['ADMIN']))
WITH CHECK (user_has_role(association_id, ARRAY['ADMIN']));

CREATE POLICY contributions_select ON contributions
FOR SELECT USING (is_member_of_association(association_id));

CREATE POLICY contributions_admin_manage ON contributions
FOR ALL USING (user_has_role(association_id, ARRAY['ADMIN']))
WITH CHECK (user_has_role(association_id, ARRAY['ADMIN']));

CREATE POLICY assignments_select ON contribution_assignments
FOR SELECT USING (
    user_has_role(association_id, ARRAY['ADMIN', 'TREASURER'])
    OR EXISTS (
        SELECT 1 FROM association_members am
        WHERE am.id = contribution_assignments.member_id
          AND am.profile_id = auth.uid()
    )
);

CREATE POLICY assignments_admin_manage ON contribution_assignments
FOR ALL USING (user_has_role(association_id, ARRAY['ADMIN']))
WITH CHECK (user_has_role(association_id, ARRAY['ADMIN']));

CREATE POLICY payments_select ON payments
FOR SELECT USING (
    user_has_role(association_id, ARRAY['ADMIN', 'TREASURER'])
    OR EXISTS (
        SELECT 1 FROM association_members am
        WHERE am.id = payments.member_id
          AND am.profile_id = auth.uid()
    )
);

CREATE POLICY payments_finance_insert ON payments
FOR INSERT WITH CHECK (
    user_has_role(association_id, ARRAY['ADMIN', 'TREASURER'])
    AND recorded_by = auth.uid()
);

CREATE POLICY payments_finance_update ON payments
FOR UPDATE USING (user_has_role(association_id, ARRAY['ADMIN', 'TREASURER']))
WITH CHECK (user_has_role(association_id, ARRAY['ADMIN', 'TREASURER']));

CREATE POLICY receipts_select ON payment_receipts
FOR SELECT USING (
    user_has_role(association_id, ARRAY['ADMIN', 'TREASURER'])
    OR EXISTS (
        SELECT 1
        FROM payments p
        JOIN association_members am ON am.id = p.member_id
        WHERE p.id = payment_receipts.payment_id
          AND am.profile_id = auth.uid()
    )
);

CREATE POLICY receipts_finance_insert ON payment_receipts
FOR INSERT WITH CHECK (user_has_role(association_id, ARRAY['ADMIN', 'TREASURER']));

CREATE POLICY expense_categories_select ON expense_categories
FOR SELECT USING (is_member_of_association(association_id));

CREATE POLICY expense_categories_manage ON expense_categories
FOR ALL USING (user_has_role(association_id, ARRAY['ADMIN', 'TREASURER']))
WITH CHECK (user_has_role(association_id, ARRAY['ADMIN', 'TREASURER']));

CREATE POLICY expenses_select ON expenses
FOR SELECT USING (user_has_role(association_id, ARRAY['ADMIN', 'TREASURER']));

CREATE POLICY expenses_manage ON expenses
FOR ALL USING (user_has_role(association_id, ARRAY['ADMIN', 'TREASURER']))
WITH CHECK (user_has_role(association_id, ARRAY['ADMIN', 'TREASURER']));

CREATE POLICY notifications_select ON notifications
FOR SELECT USING (
    is_member_of_association(association_id)
    AND (recipient_profile_id IS NULL OR recipient_profile_id = auth.uid())
);

CREATE POLICY notifications_manage ON notifications
FOR INSERT WITH CHECK (user_has_role(association_id, ARRAY['ADMIN', 'TREASURER']));

CREATE POLICY notifications_read_update ON notifications
FOR UPDATE USING (recipient_profile_id = auth.uid())
WITH CHECK (recipient_profile_id = auth.uid());

CREATE POLICY audit_logs_admin_select ON audit_logs
FOR SELECT USING (user_has_role(association_id, ARRAY['ADMIN']));

CREATE POLICY audit_logs_insert ON audit_logs
FOR INSERT WITH CHECK (is_member_of_association(association_id));
