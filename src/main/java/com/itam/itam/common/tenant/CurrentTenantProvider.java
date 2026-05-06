package com.itam.itam.common.tenant;

import java.util.UUID;

public interface CurrentTenantProvider {

  UUID requireTenantId();
}
