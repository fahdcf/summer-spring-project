ALTER TABLE carts
    ADD CONSTRAINT uq_carts_organization_owner
        UNIQUE (organization_id, owner_user_id);
